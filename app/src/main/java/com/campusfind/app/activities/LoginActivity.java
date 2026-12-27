package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityLoginBinding;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.utils.PreferenceManager;
import com.campusfind.app.utils.ValidationUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseUser;

/**
 * Handles user login, email persistence preference, and password reset dialog
 * backed by Firebase Authentication.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthRepository authRepository;
    private PreferenceManager prefs;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        prefs = new PreferenceManager(this);

        if (!authRepository.isConfigured()) {
            binding.cardFirebaseWarning.setVisibility(View.VISIBLE);
        }

        // Pre-fill remembered email only (never passwords or tokens).
        binding.cbRememberEmail.setChecked(prefs.isRememberEmailEnabled());
        String savedEmail = prefs.getLastEmail();
        if (!savedEmail.isEmpty()) {
            binding.etEmail.setText(savedEmail);
        }

        binding.cbRememberEmail.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.setRememberEmailEnabled(isChecked));

        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.tvForgotPassword.setOnClickListener(v -> showForgotPasswordDialog());
        binding.tvGoToRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        if (isSubmitting) {
            return;
        }
        String email = getText(binding.etEmail);
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";

        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        String emailErr = ValidationUtils.validateEmail(email);
        String passErr = ValidationUtils.validatePassword(password);

        if (emailErr != null) {
            binding.tilEmail.setError(emailErr);
            binding.etEmail.requestFocus();
            return;
        }
        if (passErr != null) {
            binding.tilPassword.setError(passErr);
            binding.etPassword.requestFocus();
            return;
        }

        setLoading(true);
        authRepository.signIn(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser user) {
                prefs.setRememberEmailEnabled(binding.cbRememberEmail.isChecked());
                prefs.setLastEmail(email);
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Welcome back!", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void showForgotPasswordDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_forgot_password, null);
        TextInputLayout tilResetEmail = dialogView.findViewById(R.id.tilResetEmail);
        TextInputEditText etResetEmail = dialogView.findViewById(R.id.etResetEmail);

        String currentEmail = getText(binding.etEmail);
        if (!currentEmail.isEmpty()) {
            etResetEmail.setText(currentEmail);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_password_title)
                .setView(dialogView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.send_reset_link, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String email = etResetEmail.getText() != null ? etResetEmail.getText().toString().trim() : "";
            String err = ValidationUtils.validateEmail(email);
            if (err != null) {
                tilResetEmail.setError(err);
                return;
            }
            tilResetEmail.setError(null);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

            authRepository.sendPasswordReset(email, new AuthRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    dialog.dismiss();
                    Snackbar.make(binding.getRoot(), R.string.reset_email_sent, Snackbar.LENGTH_LONG).show();
                }

                @Override
                public void onError(String message) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    tilResetEmail.setError(message);
                }
            });
        }));

        dialog.show();
    }

    private void setLoading(boolean loading) {
        isSubmitting = loading;
        binding.btnLogin.setEnabled(!loading);
        binding.btnLogin.setText(loading ? "" : getString(R.string.btn_login));
        binding.progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
