package com.campusfind.app.repositories;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.campusfind.app.models.PublicUserModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.FirebaseUtils;
import com.campusfind.app.utils.ImageUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manages private (/users/{uid}) and public (/publicUsers/{uid}) user profiles
 * plus profile avatar uploads to Firebase Storage.
 */
public class UserRepository {

    public interface UserCallback {
        void onSuccess(UserModel user);
        void onError(String message);
    }

    public interface PublicUserCallback {
        void onSuccess(PublicUserModel user);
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
    private final DatabaseReference usersRef;
    private final DatabaseReference publicUsersRef;
    private final StorageReference profileImagesRef;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public UserRepository(Context context) {
        this.appContext = context.getApplicationContext();
        if (FirebaseUtils.isFirebaseConfigured(appContext)) {
            FirebaseDatabase db = FirebaseDatabase.getInstance();
            this.usersRef = db.getReference(Constants.NODE_USERS);
            this.publicUsersRef = db.getReference(Constants.NODE_PUBLIC_USERS);
            this.profileImagesRef = FirebaseStorage.getInstance()
                    .getReference(Constants.STORAGE_PROFILE_IMAGES);
        } else {
            this.usersRef = null;
            this.publicUsersRef = null;
            this.profileImagesRef = null;
        }
    }

    public boolean isConfigured() {
        return usersRef != null;
    }

    /**
     * Atomically writes both private profile (/users/{uid}) and public-safe profile
     * (/publicUsers/{uid}) so email and phone are never exposed publicly.
     */
    public void saveUserProfile(UserModel user, SimpleCallback callback) {
        if (usersRef == null || publicUsersRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        String uid = user.getUserId();
        PublicUserModel publicProfile = new PublicUserModel(
                uid,
                user.getFullName(),
                user.getUniversity(),
                user.getProfileImageUrl()
        );

        Map<String, Object> updates = new HashMap<>();
        updates.put(Constants.NODE_USERS + "/" + uid, user);
        updates.put(Constants.NODE_PUBLIC_USERS + "/" + uid, publicProfile);

        FirebaseDatabase.getInstance().getReference()
                .updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not save profile."
                ));
    }

    public void getUserProfileOnce(String userId, UserCallback callback) {
        if (usersRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        usersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    callback.onSuccess(user);
                } else {
                    callback.onError("User profile not found.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    /** Attaches a live listener to /users/{uid}. Caller must remove using detachUserListener. */
    public ValueEventListener observeUserProfile(String userId, UserCallback callback) {
        if (usersRef == null || userId.isEmpty()) {
            callback.onError("Firebase is not configured yet.");
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserModel user = snapshot.getValue(UserModel.class);
                if (user != null) {
                    callback.onSuccess(user);
                } else {
                    callback.onError("Profile not found.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        usersRef.child(userId).addValueEventListener(listener);
        return listener;
    }

    public void detachUserListener(String userId, ValueEventListener listener) {
        if (usersRef != null && listener != null && !userId.isEmpty()) {
            usersRef.child(userId).removeEventListener(listener);
        }
    }

    public void getPublicUserOnce(String userId, PublicUserCallback callback) {
        if (publicUsersRef == null || userId.isEmpty()) {
            callback.onError("Unavailable");
            return;
        }
        publicUsersRef.child(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                PublicUserModel publicUser = snapshot.getValue(PublicUserModel.class);
                if (publicUser != null) {
                    callback.onSuccess(publicUser);
                } else {
                    callback.onError("User not found.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public void uploadProfileImage(String userId, Uri imageUri, UploadCallback callback) {
        if (profileImagesRef == null) {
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
                StorageReference ref = profileImagesRef.child(userId).child("avatar.jpg");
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
                                e.getMessage() != null ? e.getMessage() : "Profile photo upload failed."
                        )));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError("Could not process selected photo."));
            }
        });
    }
}
