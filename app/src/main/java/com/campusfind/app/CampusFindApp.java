package com.campusfind.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.campusfind.app.utils.PreferenceManager;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.FirebaseDatabase;

/**
 * Custom Application class that applies saved theme preferences and
 * enables Firebase offline disk persistence when Firebase is configured.
 */
public class CampusFindApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Apply persisted Light/Dark theme before any Activity renders.
        PreferenceManager preferences = new PreferenceManager(this);
        AppCompatDelegate.setDefaultNightMode(
                preferences.isDarkModeEnabled()
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );

        // Enable Realtime Database disk persistence safely when google-services.json is present.
        if (!FirebaseApp.getApps(this).isEmpty()) {
            try {
                FirebaseDatabase.getInstance().setPersistenceEnabled(true);
            } catch (Exception ignored) {
                // Persistence may already be enabled if process was re-initialized.
            }
        }
    }
}
