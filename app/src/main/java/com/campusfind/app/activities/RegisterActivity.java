package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityRegisterBinding;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.PreferenceManager;
import com.campusfind.app.utils.ValidationUtils;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;

/**
 * Registers a new user via Firebase Authentication and creates both private
 * (/users/{uid}) and public-safe (/publicUsers/{uid}) database profiles.
 */
public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private PreferenceManager prefs;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        userRepository = new UserRepository(this);
        prefs = new PreferenceManager(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvGoToLogin.setOnClickListener(v -> finish());
        binding.btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        if (isSubmitting) {
            return;
        }
        clearErrors();

        String fullName = getText(binding.etFullName);
        String university = getText(binding.etUniversity);
        String email = getText(binding.etEmail);
        String phone = getText(binding.etPhone);
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        boolean valid = true;

        String nameErr = ValidationUtils.validateFullName(fullName);
        if (nameErr != null) {
            binding.tilFullName.setError(nameErr);
            valid = false;
        }
        String uniErr = ValidationUtils.validateUniversity(university);
        if (uniErr != null) {
            binding.tilUniversity.setError(uniErr);
            valid = false;
        }
        String emailErr = ValidationUtils.validateEmail(email);
        if (emailErr != null) {
            binding.tilEmail.setError(emailErr);
            valid = false;
        }
        String phoneErr = ValidationUtils.validatePhone(phone, true);
        if (phoneErr != null) {
            binding.tilPhone.setError(phoneErr);
            valid = false;
        }
        String passErr = ValidationUtils.validatePassword(password);
        if (passErr != null) {
            binding.tilPassword.setError(passErr);
            valid = false;
        }
        String confirmErr = ValidationUtils.validateConfirmPassword(password, confirmPassword);
        if (confirmErr != null) {
            binding.tilConfirmPassword.setError(confirmErr);
            valid = false;
        }

        if (!valid) {
            return;
        }

        setLoading(true);
        authRepository.register(email, password, new AuthRepository.AuthCallback() {
            @Override
            public void onSuccess(FirebaseUser firebaseUser) {
                UserModel user = new UserModel(
                        firebaseUser.getUid(),
                        fullName,
                        university,
                        email,
                        phone,
                        "",
                        System.currentTimeMillis()
                );

                userRepository.saveUserProfile(user, new UserRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        prefs.setLastEmail(email);
                        setLoading(false);
                        Toast.makeText(RegisterActivity.this,
                                "Account created successfully!", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(RegisterActivity.this, MainActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        Snackbar.make(binding.getRoot(),
                                "Account created, but profile save failed: " + message,
                                Snackbar.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void clearErrors() {
        binding.tilFullName.setError(null);
        binding.tilUniversity.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPhone.setError(null);
        binding.tilPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
    }

    private void setLoading(boolean loading) {
        isSubmitting = loading;
        binding.btnRegister.setEnabled(!loading);
        binding.btnRegister.setText(loading ? "" : getString(R.string.btn_register));
        binding.progressRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
