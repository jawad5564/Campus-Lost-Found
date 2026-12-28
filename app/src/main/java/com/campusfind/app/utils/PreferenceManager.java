package com.campusfind.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manages lightweight local user preferences using SharedPreferences.
 * Passwords and authentication tokens are NEVER stored here.
 */
public class PreferenceManager {

    private static final String PREF_NAME = "campus_find_prefs";
    private static final String KEY_DARK_MODE = "key_dark_mode";
    private static final String KEY_SHAKE_REFRESH = "key_shake_refresh";
    private static final String KEY_LOCAL_NOTIFICATIONS = "key_local_notifications";
    private static final String KEY_REMEMBER_EMAIL = "key_remember_email";
    private static final String KEY_LAST_EMAIL = "key_last_email";
    private static final String KEY_ONBOARDING_DONE = "key_onboarding_done";
    private static final String KEY_DISMISSED_UPDATE_VERSION = "key_dismissed_update_version";

    private final SharedPreferences prefs;

    public PreferenceManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isDarkModeEnabled() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public boolean isShakeToRefreshEnabled() {
        return prefs.getBoolean(KEY_SHAKE_REFRESH, true);
    }

    public void setShakeToRefreshEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SHAKE_REFRESH, enabled).apply();
    }

    public boolean isLocalNotificationsEnabled() {
        return prefs.getBoolean(KEY_LOCAL_NOTIFICATIONS, true);
    }

    public void setLocalNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_LOCAL_NOTIFICATIONS, enabled).apply();
    }

    public boolean isRememberEmailEnabled() {
        return prefs.getBoolean(KEY_REMEMBER_EMAIL, true);
    }

    public void setRememberEmailEnabled(boolean enabled) {
        SharedPreferences.Editor editor = prefs.edit().putBoolean(KEY_REMEMBER_EMAIL, enabled);
        if (!enabled) {
            editor.remove(KEY_LAST_EMAIL);
        }
        editor.apply();
    }

    public String getLastEmail() {
        return isRememberEmailEnabled() ? prefs.getString(KEY_LAST_EMAIL, "") : "";
    }

    public void setLastEmail(String email) {
        if (isRememberEmailEnabled()) {
            prefs.edit().putString(KEY_LAST_EMAIL, email != null ? email.trim() : "").apply();
        }
    }

    public boolean isOnboardingDone() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public int getDismissedUpdateVersion() {
        return prefs.getInt(KEY_DISMISSED_UPDATE_VERSION, 0);
    }

    public void setDismissedUpdateVersion(int versionCode) {
        prefs.edit().putInt(KEY_DISMISSED_UPDATE_VERSION, versionCode).apply();
    }
}
