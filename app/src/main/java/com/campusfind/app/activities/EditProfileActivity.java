package com.campusfind.app.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityEditProfileBinding;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.ImageUtils;
import com.campusfind.app.utils.ValidationUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;

/**
 * Allows the authenticated user to edit their full name, university, phone number,
 * and profile avatar. Keeps private (/users/{uid}) and public (/publicUsers/{uid}) in sync.
 */
public class EditProfileActivity extends AppCompatActivity {

    private ActivityEditProfileBinding binding;
    private AuthRepository authRepository;
    private UserRepository userRepository;

    private UserModel currentUser;
    private Uri selectedAvatarUri;
    private Uri pendingCameraUri;
    private boolean isSaving = false;

    private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        userRepository = new UserRepository(this);

        if (!authRepository.isLoggedIn()) {
            finish();
            return;
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        initLaunchers();

        binding.fabPickAvatar.setOnClickListener(v -> showPhotoSourceDialog());
        binding.ivEditAvatar.setOnClickListener(v -> showPhotoSourceDialog());
        binding.btnSaveProfile.setOnClickListener(v -> attemptSave());

        loadProfile();
    }

    private void initLaunchers() {
        pickMediaLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        selectedAvatarUri = uri;
                        Glide.with(this).load(uri).centerCrop().into(binding.ivEditAvatar);
                    }
                }
        );

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        selectedAvatarUri = pendingCameraUri;
                        Glide.with(this).load(pendingCameraUri).centerCrop().into(binding.ivEditAvatar);
                    } else {
                        pendingCameraUri = null;
                    }
                }
        );

        cameraPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        launchCamera();
                    } else {
                        Snackbar.make(binding.getRoot(), R.string.error_camera_permission, Snackbar.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void showPhotoSourceDialog() {
        String[] options = new String[]{getString(R.string.btn_take_photo), getString(R.string.btn_pick_gallery)};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Update Profile Photo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                                == PackageManager.PERMISSION_GRANTED) {
                            launchCamera();
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
                        }
                    } else {
                        pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    }
                })
                .show();
    }

    private void launchCamera() {
        try {
            pendingCameraUri = ImageUtils.createCameraImageUri(this);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Snackbar.make(binding.getRoot(), R.string.error_image_failed, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void loadProfile() {
        String uid = authRepository.getCurrentUserId();
        userRepository.getUserProfileOnce(uid, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(UserModel user) {
                currentUser = user;
                binding.etEditFullName.setText(user.getFullName());
                binding.etEditUniversity.setText(user.getUniversity());
                binding.etEditPhone.setText(user.getPhone());
                if (!user.getProfileImageUrl().isEmpty()) {
                    Glide.with(EditProfileActivity.this)
                            .load(user.getProfileImageUrl())
                            .centerCrop()
                            .placeholder(R.drawable.ic_person_placeholder)
                            .into(binding.ivEditAvatar);
                }
            }

            @Override
            public void onError(String message) {
                currentUser = new UserModel(
                        uid,
                        "",
                        "",
                        authRepository.getCurrentUserEmail(),
                        "",
                        "",
                        System.currentTimeMillis()
                );
            }
        });
    }

    private void attemptSave() {
        if (isSaving) {
            return;
        }
        binding.tilEditFullName.setError(null);
        binding.tilEditUniversity.setError(null);
        binding.tilEditPhone.setError(null);

        String fullName = binding.etEditFullName.getText() != null
                ? binding.etEditFullName.getText().toString().trim() : "";
        String university = binding.etEditUniversity.getText() != null
                ? binding.etEditUniversity.getText().toString().trim() : "";
        String phone = binding.etEditPhone.getText() != null
                ? binding.etEditPhone.getText().toString().trim() : "";

        boolean valid = true;
        String nameErr = ValidationUtils.validateFullName(fullName);
        if (nameErr != null) {
            binding.tilEditFullName.setError(nameErr);
            valid = false;
        }
        String uniErr = ValidationUtils.validateUniversity(university);
        if (uniErr != null) {
            binding.tilEditUniversity.setError(uniErr);
            valid = false;
        }
        String phoneErr = ValidationUtils.validatePhone(phone, false);
        if (phoneErr != null) {
            binding.tilEditPhone.setError(phoneErr);
            valid = false;
        }
        if (!valid) {
            return;
        }

        if (currentUser == null) {
            currentUser = new UserModel(
                    authRepository.getCurrentUserId(),
                    fullName,
                    university,
                    authRepository.getCurrentUserEmail(),
                    phone,
                    "",
                    System.currentTimeMillis()
            );
        }

        setLoading(true);
        if (selectedAvatarUri != null) {
            userRepository.uploadProfileImage(authRepository.getCurrentUserId(), selectedAvatarUri,
                    new UserRepository.UploadCallback() {
                        @Override
                        public void onSuccess(String downloadUrl) {
                            saveUser(fullName, university, phone, downloadUrl);
                        }

                        @Override
                        public void onError(String message) {
                            setLoading(false);
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.error_storage_upload) + " (" + message + ")",
                                    Snackbar.LENGTH_LONG).show();
                        }
                    });
        } else {
            saveUser(fullName, university, phone, currentUser.getProfileImageUrl());
        }
    }

    private void saveUser(String fullName, String university, String phone, String avatarUrl) {
        currentUser.setFullName(fullName);
        currentUser.setUniversity(university);
        currentUser.setPhone(phone);
        currentUser.setProfileImageUrl(avatarUrl);

        userRepository.saveUserProfile(currentUser, new UserRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                setLoading(false);
                Toast.makeText(EditProfileActivity.this, R.string.profile_updated, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        isSaving = loading;
        binding.btnSaveProfile.setEnabled(!loading);
        binding.btnSaveProfile.setText(loading ? "" : getString(R.string.btn_save_changes));
        binding.progressSaveProfile.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
