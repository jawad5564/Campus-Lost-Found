package com.campusfind.app.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.google.firebase.FirebaseApp;

/**
 * Helper methods for checking Firebase configuration and modern network connectivity.
 */
public final class FirebaseUtils {

    private FirebaseUtils() {
    }

    /**
     * Returns true only when FirebaseApp has been initialized (i.e., google-services.json
     * is present in app/). Prevents crashes when the project is built before Firebase setup.
     */
    public static boolean isFirebaseConfigured(Context context) {
        if (context == null) {
            return false;
        }
        return !FirebaseApp.getApps(context.getApplicationContext()).isEmpty();
    }

    /**
     * Checks active internet connectivity using modern NetworkCapabilities (API 24+).
     */
    public static boolean isNetworkAvailable(Context context) {
        if (context == null) {
            return false;
        }
        ConnectivityManager cm = (ConnectivityManager)
                context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) {
            return false;
        }
        Network activeNetwork = cm.getActiveNetwork();
        if (activeNetwork == null) {
            return false;
        }
        NetworkCapabilities caps = cm.getNetworkCapabilities(activeNetwork);
        if (caps == null) {
            return false;
        }
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
    }
}
