package com.campusfind.app.repositories;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.campusfind.app.models.ReportModel;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.FirebaseUtils;
import com.campusfind.app.utils.ImageUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Handles all CRUD operations, real-time queries, and Firebase Storage photo uploads
 * for Campus Find reports (/reports/{reportId}).
 */
public class ReportRepository {

    public interface ReportListCallback {
        void onSuccess(List<ReportModel> reports);
        void onError(String message);
    }

    public interface SingleReportCallback {
        void onSuccess(ReportModel report);
        void onNotFound();
        void onError(String message);
    }

    public interface UploadCallback {
        void onSuccess(String downloadUrl);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private final Context appContext;
    private final DatabaseReference reportsRef;
    private final StorageReference reportImagesRef;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ReportRepository(Context context) {
        this.appContext = context.getApplicationContext();
        if (FirebaseUtils.isFirebaseConfigured(appContext)) {
            this.reportsRef = FirebaseDatabase.getInstance().getReference(Constants.NODE_REPORTS);
            this.reportImagesRef = FirebaseStorage.getInstance()
                    .getReference(Constants.STORAGE_REPORT_IMAGES);
        } else {
            this.reportsRef = null;
            this.reportImagesRef = null;
        }
    }

    public boolean isConfigured() {
        return reportsRef != null;
    }

    public String generateReportId() {
        if (reportsRef == null) {
            return "";
        }
        String key = reportsRef.push().getKey();
        return key != null ? key : "";
    }

    /**
     * Subscribes to all reports sorted by newest creation timestamp first.
     * Caller MUST detach the returned listener via {@link #detachListener(Query, ValueEventListener)}.
     */
    public Query getAllReportsQuery() {
        return reportsRef != null ? reportsRef.orderByChild("createdAt") : null;
    }

    public Query getUserReportsQuery(String userId) {
        return reportsRef != null ? reportsRef.orderByChild("userId").equalTo(userId) : null;
    }

    public ValueEventListener observeReports(Query query, ReportListCallback callback) {
        if (query == null) {
            callback.onError("Firebase is not configured yet. Add google-services.json to app/.");
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ReportModel> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ReportModel model = child.getValue(ReportModel.class);
                    if (model != null) {
                        if (model.getReportId().isEmpty() && child.getKey() != null) {
                            model.setReportId(child.getKey());
                        }
                        list.add(model);
                    }
                }
                // Sort newest first by createdAt timestamp
                Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        query.addValueEventListener(listener);
        return listener;
    }

    public void fetchReportsOnce(Query query, ReportListCallback callback) {
        if (query == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ReportModel> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ReportModel model = child.getValue(ReportModel.class);
                    if (model != null) {
                        if (model.getReportId().isEmpty() && child.getKey() != null) {
                            model.setReportId(child.getKey());
                        }
                        list.add(model);
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public ValueEventListener observeReportById(String reportId, SingleReportCallback callback) {
        if (reportsRef == null || reportId == null || reportId.isEmpty()) {
            callback.onNotFound();
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    callback.onNotFound();
                    return;
                }
                ReportModel model = snapshot.getValue(ReportModel.class);
                if (model != null) {
                    if (model.getReportId().isEmpty() && snapshot.getKey() != null) {
                        model.setReportId(snapshot.getKey());
                    }
                    callback.onSuccess(model);
                } else {
                    callback.onNotFound();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        reportsRef.child(reportId).addValueEventListener(listener);
        return listener;
    }

    public void detachListener(Query query, ValueEventListener listener) {
        if (query != null && listener != null) {
            query.removeEventListener(listener);
        }
    }

    public void detachReportListener(String reportId, ValueEventListener listener) {
        if (reportsRef != null && reportId != null && !reportId.isEmpty() && listener != null) {
            reportsRef.child(reportId).removeEventListener(listener);
        }
    }

    public void createReport(ReportModel report, SimpleCallback callback) {
        if (reportsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please connect and try again.");
            return;
        }
        enforceContactPrivacy(report);
        reportsRef.child(report.getReportId())
                .setValue(report)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not publish report."
                ));
    }

    public void updateReport(ReportModel report, SimpleCallback callback) {
        if (reportsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please connect and try again.");
            return;
        }
        enforceContactPrivacy(report);
        report.setUpdatedAt(System.currentTimeMillis());

        reportsRef.child(report.getReportId())
                .setValue(report)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not update report."
                ));
    }

    public void updateStatus(String reportId, String newStatus, SimpleCallback callback) {
        if (reportsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("updatedAt", System.currentTimeMillis());
        reportsRef.child(reportId)
                .updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not update status."
                ));
    }

    public void deleteReport(ReportModel report, SimpleCallback callback) {
        if (reportsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        String reportId = report.getReportId();
        String userId = report.getUserId();
        boolean hadImage = !report.getImageUrl().isEmpty();

        reportsRef.child(reportId)
                .removeValue()
                .addOnSuccessListener(unused -> {
                    // Best-effort cleanup of stored photo so orphaned files aren't left behind.
                    if (hadImage && reportImagesRef != null && !userId.isEmpty()) {
                        reportImagesRef.child(userId).child(reportId + ".jpg").delete();
                    }
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not delete report."
                ));
    }

    public void uploadReportImage(String userId, String reportId, Uri imageUri, UploadCallback callback) {
        if (reportImagesRef == null) {
            callback.onError("Firebase Storage is not configured yet.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please connect and try again.");
            return;
        }
        executor.execute(() -> {
            try {
                byte[] jpegBytes = ImageUtils.compressImage(appContext, imageUri);
                StorageReference ref = reportImagesRef.child(userId).child(reportId + ".jpg");
                StorageMetadata metadata = new StorageMetadata.Builder()
                        .setContentType("image/jpeg")
                        .build();

                ref.putBytes(jpegBytes, metadata)
                        .continueWithTask(task -> {
                            if (!task.isSuccessful() && task.getException() != null) {
                                throw task.getException();
                            }
                            return ref.getDownloadUrl();
                        })
                        .addOnSuccessListener(uri -> mainHandler.post(() -> callback.onSuccess(uri.toString())))
                        .addOnFailureListener(e -> mainHandler.post(() -> callback.onError(
                                e.getMessage() != null
                                        ? e.getMessage()
                                        : "Photo upload failed. Check Firebase Storage setup."
                        )));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError("Could not process selected photo."));
            }
        });
    }

    /**
     * Guarantees private contact fields are blanked out whenever the poster does not
     * explicitly opt in. Matches the server-side check in database.rules.json.
     */
    private void enforceContactPrivacy(ReportModel report) {
        String pref = report.getContactPreference();
        boolean sharePhone = Constants.CONTACT_PHONE.equals(pref) || Constants.CONTACT_BOTH.equals(pref);
        boolean shareEmail = Constants.CONTACT_EMAIL.equals(pref) || Constants.CONTACT_BOTH.equals(pref);
        if (!sharePhone) {
            report.setContactPhone("");
        }
        if (!shareEmail) {
            report.setContactEmail("");
        }
    }
}
