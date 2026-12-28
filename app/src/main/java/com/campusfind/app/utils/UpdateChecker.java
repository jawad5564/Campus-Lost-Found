package com.campusfind.app.utils;

import android.app.Activity;
import android.view.View;

import androidx.annotation.NonNull;

import com.campusfind.app.BuildConfig;
import com.campusfind.app.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

/**
 * Checks /appConfig/latestVersion in Firebase Realtime Database for newer APK releases
 * hosted on GitHub Releases and shows an in-app update dialog.
 */
public final class UpdateChecker {

    private static final String NODE_APP_CONFIG = "appConfig";
    private static final String NODE_LATEST_VERSION = "latestVersion";

    private UpdateChecker() {
    }

    /**
     * @param activity    Host activity used to display the dialog or feedback Snackbar.
     * @param anchorView  View for Snackbars when manualCheck is true (may be null).
     * @param manualCheck When true, shows feedback if already up-to-date or offline, and
     *                    ignores any previously dismissed version.
     */
    public static void checkForUpdate(Activity activity, View anchorView, boolean manualCheck) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (!FirebaseUtils.isFirebaseConfigured(activity)) {
            if (manualCheck) {
                showMessage(activity, anchorView, activity.getString(R.string.update_check_failed));
            }
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(activity)) {
            if (manualCheck) {
                showMessage(activity, anchorView, activity.getString(R.string.error_no_internet));
            }
            return;
        }

        DatabaseReference ref = FirebaseDatabase.getInstance()
                .getReference(NODE_APP_CONFIG)
                .child(NODE_LATEST_VERSION);

        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                if (!snapshot.exists()) {
                    if (manualCheck) {
                        showMessage(activity, anchorView, activity.getString(R.string.update_up_to_date));
                    }
                    return;
                }

                Long remoteCodeObj = snapshot.child("versionCode").getValue(Long.class);
                String remoteName = snapshot.child("versionName").getValue(String.class);
                String apkUrl = snapshot.child("apkUrl").getValue(String.class);
                String notes = snapshot.child("notes").getValue(String.class);
                Boolean forceObj = snapshot.child("forceUpdate").getValue(Boolean.class);

                int remoteCode = remoteCodeObj != null ? remoteCodeObj.intValue() : 0;
                boolean forceUpdate = Boolean.TRUE.equals(forceObj);
                String safeName = (remoteName != null && !remoteName.trim().isEmpty())
                        ? remoteName.trim() : ("v" + remoteCode);
                String safeUrl = apkUrl != null ? apkUrl.trim() : "";

                if (remoteCode <= BuildConfig.VERSION_CODE || !safeUrl.startsWith("https://")) {
                    if (manualCheck) {
                        showMessage(activity, anchorView, activity.getString(R.string.update_up_to_date));
                    }
                    return;
                }

                PreferenceManager prefs = new PreferenceManager(activity);
                if (!manualCheck && !forceUpdate && prefs.getDismissedUpdateVersion() >= remoteCode) {
                    return;
                }

                showUpdateDialog(activity, safeName, safeUrl, notes, forceUpdate, remoteCode, prefs);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (manualCheck && !activity.isFinishing() && !activity.isDestroyed()) {
                    showMessage(activity, anchorView, activity.getString(R.string.update_check_failed));
                }
            }
        });
    }

    private static void showUpdateDialog(Activity activity,
                                         String remoteName,
                                         String apkUrl,
                                         String notes,
                                         boolean forceUpdate,
                                         int remoteCode,
                                         PreferenceManager prefs) {
        StringBuilder message = new StringBuilder();
        message.append("Version ").append(remoteName)
                .append(" is available (you have ").append(BuildConfig.VERSION_NAME).append(").");
        if (notes != null && !notes.trim().isEmpty()) {
            message.append("\n\nWhat's new:\n").append(notes.trim());
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.update_available_title)
                .setMessage(message.toString())
                .setCancelable(!forceUpdate)
                .setPositiveButton(R.string.btn_update_now, (dialog, which) ->
                        IntentUtils.openWebUrl(activity, apkUrl));

        if (!forceUpdate) {
            builder.setNegativeButton(R.string.btn_later, (dialog, which) ->
                    prefs.setDismissedUpdateVersion(remoteCode));
        }

        builder.show();
    }

    private static void showMessage(Activity activity, View anchorView, String message) {
        View target = anchorView != null ? anchorView : activity.findViewById(android.R.id.content);
        if (target != null) {
            Snackbar.make(target, message, Snackbar.LENGTH_SHORT).show();
        }
    }
}
