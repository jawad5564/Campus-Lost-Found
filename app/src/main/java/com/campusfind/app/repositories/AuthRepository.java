package com.campusfind.app.repositories;

import android.content.Context;

import com.campusfind.app.utils.FirebaseUtils;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;

/**
 * Repository encapsulating all Firebase Authentication operations.
 * Keeps Activities clean and maps Firebase errors to readable messages.
 */
public class AuthRepository {

    public interface AuthCallback {
        void onSuccess(FirebaseUser user);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private final Context appContext;
    private final FirebaseAuth auth;

    public AuthRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.auth = FirebaseUtils.isFirebaseConfigured(appContext)
                ? FirebaseAuth.getInstance()
                : null;
    }

    public boolean isConfigured() {
        return auth != null;
    }

    public FirebaseUser getCurrentUser() {
        return auth != null ? auth.getCurrentUser() : null;
    }

    public boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    public String getCurrentUserId() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : "";
    }

    public String getCurrentUserEmail() {
        FirebaseUser user = getCurrentUser();
        return user != null && user.getEmail() != null ? user.getEmail() : "";
    }

    public void signIn(String email, String password, AuthCallback callback) {
        if (auth == null) {
            callback.onError("Firebase is not configured yet. Add google-services.json to app/.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please check your network and try again.");
            return;
        }
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null) {
                        callback.onSuccess(user);
                    } else {
                        callback.onError("Sign in failed. Please try again.");
                    }
                })
                .addOnFailureListener(e -> callback.onError(mapAuthError(e)));
    }

    public void register(String email, String password, AuthCallback callback) {
        if (auth == null) {
            callback.onError("Firebase is not configured yet. Add google-services.json to app/.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please check your network and try again.");
            return;
        }
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user != null) {
                        callback.onSuccess(user);
                    } else {
                        callback.onError("Registration failed. Please try again.");
                    }
                })
                .addOnFailureListener(e -> callback.onError(mapAuthError(e)));
    }

    public void sendPasswordReset(String email, SimpleCallback callback) {
        if (auth == null) {
            callback.onError("Firebase is not configured yet. Add google-services.json to app/.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please check your network and try again.");
            return;
        }
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(mapAuthError(e)));
    }

    public void signOut() {
        if (auth != null) {
            auth.signOut();
        }
    }

    private String mapAuthError(Exception e) {
        if (e instanceof FirebaseNetworkException) {
            return "Network error. Please check your internet connection.";
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Password is too weak. Please use at least 6 characters.";
        } else if (e instanceof FirebaseAuthUserCollisionException) {
            return "An account with this email already exists.";
        } else if (e instanceof FirebaseAuthInvalidUserException) {
            return "No account found with this email address.";
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Incorrect email or password. Please check and try again.";
        }
        String msg = e.getMessage();
        return (msg != null && !msg.isEmpty()) ? msg : "Authentication failed. Please try again.";
    }
}
