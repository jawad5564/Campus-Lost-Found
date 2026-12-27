package com.campusfind.app.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityAddReportBinding;
import com.campusfind.app.databinding.ActivityReportFormBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.DateUtils;
import com.campusfind.app.utils.ImageUtils;
import com.campusfind.app.utils.ValidationUtils;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;

/**
 * Allows an authenticated user to create a new Lost or Found report with optional photo
 * (Camera via FileProvider or Gallery via modern Photo Picker), date picker, validation,
 * and privacy-respecting contact preferences.
 */
public class AddReportActivity extends AppCompatActivity {

    private ActivityReportFormBinding form;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private ReportRepository reportRepository;

    private long selectedDateMillis = System.currentTimeMillis();
    private Uri selectedImageUri = null;
    private Uri pendingCameraUri = null;
    private String currentUserName = "Campus Student";
    private String currentUserPhone = "";
    private String currentUserEmail = "";
    private String selectedContactPref = Constants.CONTACT_NONE;
    private boolean isSubmitting = false;

    private String[] contactLabels;
    private final String[] contactValues = new String[]{
            Constants.CONTACT_NONE,
            Constants.CONTACT_PHONE,
            Constants.CONTACT_EMAIL,
            Constants.CONTACT_BOTH
    };

    private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> cameraPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityAddReportBinding rootBinding = ActivityAddReportBinding.inflate(getLayoutInflater());
        setContentView(rootBinding.getRoot());
        form = rootBinding.form;

        authRepository = new AuthRepository(this);
        userRepository = new UserRepository(this);
        reportRepository = new ReportRepository(this);

        if (!authRepository.isLoggedIn()) {
            finish();
            return;
        }

        currentUserEmail = authRepository.getCurrentUserEmail();

        initLaunchers();
        setupUI();
        loadCurrentUserProfile();
    }

    private void initLaunchers() {
        pickMediaLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        showPreview(uri);
                    }
                }
        );

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        showPreview(pendingCameraUri);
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
                        Snackbar.make(form.getRoot(), R.string.error_camera_permission, Snackbar.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void setupUI() {
        form.toolbar.setTitle(R.string.add_report_title);
        form.toolbar.setNavigationOnClickListener(v -> finish());
        form.layoutStatusSection.setVisibility(View.GONE);
        form.btnSubmitReport.setText(R.string.btn_submit_report);

        // Category dropdown
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, Constants.CATEGORIES);
        form.actvCategory.setAdapter(categoryAdapter);
        form.actvCategory.setText(Constants.CATEGORIES[0], false);

        // Contact preference dropdown
        contactLabels = new String[]{
                getString(R.string.contact_pref_none),
                getString(R.string.contact_pref_phone),
                getString(R.string.contact_pref_email),
                getString(R.string.contact_pref_both)
        };
        ArrayAdapter<String> contactAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, contactLabels);
        form.actvContactPref.setAdapter(contactAdapter);
        form.actvContactPref.setText(contactLabels[0], false);
        form.actvContactPref.setOnItemClickListener((parent, view, position, id) -> {
            selectedContactPref = contactValues[position];
            updateContactFieldsVisibility();
        });
        updateContactFieldsVisibility();

        // Date picker
        form.etDate.setText(DateUtils.formatDate(selectedDateMillis));
        form.etDate.setOnClickListener(v -> showDatePicker());

        // Photo buttons
        form.btnTakePhoto.setOnClickListener(v -> checkCameraAndCapture());
        form.btnPickGallery.setOnClickListener(v ->
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        form.btnRemovePhoto.setOnClickListener(v -> clearPreview());

        form.btnSubmitReport.setOnClickListener(v -> attemptSubmit());
    }

    private void loadCurrentUserProfile() {
        String uid = authRepository.getCurrentUserId();
        userRepository.getUserProfileOnce(uid, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(UserModel user) {
                currentUserName = user.getFullName().isEmpty() ? "Campus Student" : user.getFullName();
                currentUserPhone = user.getPhone();
                if (!user.getEmail().isEmpty()) {
                    currentUserEmail = user.getEmail();
                }
                if (form.etContactPhone.getText() == null || form.etContactPhone.getText().toString().isEmpty()) {
                    form.etContactPhone.setText(currentUserPhone);
                }
                if (form.etContactEmail.getText() == null || form.etContactEmail.getText().toString().isEmpty()) {
                    form.etContactEmail.setText(currentUserEmail);
                }
            }

            @Override
            public void onError(String message) {
                // Keep defaults from FirebaseUser email.
                form.etContactEmail.setText(currentUserEmail);
            }
        });
    }

    private void checkCameraAndCapture() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            pendingCameraUri = ImageUtils.createCameraImageUri(this);
            takePictureLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            Snackbar.make(form.getRoot(), R.string.error_image_failed, Snackbar.LENGTH_SHORT).show();
        }
    }

    private void showPreview(Uri uri) {
        selectedImageUri = uri;
        form.layoutPhotoPlaceholder.setVisibility(View.GONE);
        form.ivReportPreview.setVisibility(View.VISIBLE);
        form.btnRemovePhoto.setVisibility(View.VISIBLE);
        Glide.with(this).load(uri).centerCrop().into(form.ivReportPreview);
    }

    private void clearPreview() {
        selectedImageUri = null;
        pendingCameraUri = null;
        form.ivReportPreview.setVisibility(View.GONE);
        form.layoutPhotoPlaceholder.setVisibility(View.VISIBLE);
        form.btnRemovePhoto.setVisibility(View.GONE);
    }

    private void showDatePicker() {
        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setValidator(DateValidatorPointBackward.now())
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_event_date)
                .setSelection(selectedDateMillis)
                .setCalendarConstraints(constraints)
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            selectedDateMillis = selection;
            form.etDate.setText(DateUtils.formatDate(selectedDateMillis));
        });
        picker.show(getSupportFragmentManager(), "date_picker");
    }

    private void updateContactFieldsVisibility() {
        boolean showPhone = Constants.CONTACT_PHONE.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        boolean showEmail = Constants.CONTACT_EMAIL.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        form.tilContactPhone.setVisibility(showPhone ? View.VISIBLE : View.GONE);
        form.tilContactEmail.setVisibility(showEmail ? View.VISIBLE : View.GONE);
    }

    private void attemptSubmit() {
        if (isSubmitting) {
            return;
        }
        clearErrors();

        String reportType = form.toggleReportType.getCheckedButtonId() == R.id.btnTypeFound
                ? Constants.TYPE_FOUND : Constants.TYPE_LOST;
        String title = getText(form.etTitle);
        String category = form.actvCategory.getText() != null
                ? form.actvCategory.getText().toString().trim() : "";
        String description = getText(form.etDescription);
        String location = getText(form.etLocation);

        boolean sharePhone = Constants.CONTACT_PHONE.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        boolean shareEmail = Constants.CONTACT_EMAIL.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        String contactPhone = sharePhone ? getText(form.etContactPhone) : "";
        String contactEmail = shareEmail ? getText(form.etContactEmail) : "";

        boolean valid = true;

        String titleErr = ValidationUtils.validateReportTitle(title);
        if (titleErr != null) {
            form.tilTitle.setError(titleErr);
            valid = false;
        }
        String catErr = ValidationUtils.validateCategory(category);
        if (catErr != null) {
            form.tilCategory.setError(catErr);
            valid = false;
        }
        String descErr = ValidationUtils.validateReportDescription(description);
        if (descErr != null) {
            form.tilDescription.setError(descErr);
            valid = false;
        }
        String locErr = ValidationUtils.validateLocation(location);
        if (locErr != null) {
            form.tilLocation.setError(locErr);
            valid = false;
        }
        if (sharePhone) {
            String phoneErr = ValidationUtils.validatePhone(contactPhone, true);
            if (phoneErr != null) {
                form.tilContactPhone.setError(phoneErr);
                valid = false;
            }
        }
        if (shareEmail) {
            String emailErr = ValidationUtils.validateEmail(contactEmail);
            if (emailErr != null) {
                form.tilContactEmail.setError(emailErr);
                valid = false;
            }
        }

        if (!valid) {
            return;
        }

        String reportId = reportRepository.generateReportId();
        if (reportId.isEmpty()) {
            Snackbar.make(form.getRoot(), R.string.firebase_not_configured_msg, Snackbar.LENGTH_LONG).show();
            return;
        }

        String uid = authRepository.getCurrentUserId();
        long now = System.currentTimeMillis();

        setSubmitting(true, selectedImageUri != null);

        if (selectedImageUri != null) {
            reportRepository.uploadReportImage(uid, reportId, selectedImageUri,
                    new ReportRepository.UploadCallback() {
                        @Override
                        public void onSuccess(String downloadUrl) {
                            saveReportRecord(reportId, uid, title, description, category,
                                    reportType, location, downloadUrl, contactPhone, contactEmail, now);
                        }

                        @Override
                        public void onError(String message) {
                            setSubmitting(false, false);
                            Snackbar.make(form.getRoot(),
                                    getString(R.string.error_storage_upload) + " (" + message + ")",
                                    Snackbar.LENGTH_LONG).show();
                        }
                    });
        } else {
            saveReportRecord(reportId, uid, title, description, category,
                    reportType, location, "", contactPhone, contactEmail, now);
        }
    }

    private void saveReportRecord(String reportId, String uid, String title, String description,
                                  String category, String reportType, String location,
                                  String imageUrl, String contactPhone, String contactEmail, long now) {
        form.tvUploadStatus.setVisibility(View.GONE);
        ReportModel report = new ReportModel(
                reportId,
                uid,
                currentUserName,
                title,
                description,
                category,
                reportType,
                location,
                selectedDateMillis,
                imageUrl,
                Constants.STATUS_ACTIVE,
                selectedContactPref,
                contactPhone,
                contactEmail,
                now,
                now
        );

        reportRepository.createReport(report, new ReportRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                setSubmitting(false, false);
                Toast.makeText(AddReportActivity.this, R.string.report_created, Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                setSubmitting(false, false);
                Snackbar.make(form.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private void clearErrors() {
        form.tilTitle.setError(null);
        form.tilCategory.setError(null);
        form.tilDescription.setError(null);
        form.tilLocation.setError(null);
        form.tilContactPhone.setError(null);
        form.tilContactEmail.setError(null);
    }

    private void setSubmitting(boolean loading, boolean uploadingImage) {
        isSubmitting = loading;
        form.btnSubmitReport.setEnabled(!loading);
        form.btnSubmitReport.setText(loading ? "" : getString(R.string.btn_submit_report));
        form.progressSubmit.setVisibility(loading ? View.VISIBLE : View.GONE);
        form.tvUploadStatus.setVisibility(uploadingImage ? View.VISIBLE : View.GONE);
    }

    private String getText(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
