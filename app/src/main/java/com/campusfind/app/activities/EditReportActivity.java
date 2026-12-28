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
import com.campusfind.app.databinding.ActivityEditReportBinding;
import com.campusfind.app.databinding.ActivityReportFormBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ReportRepository;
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
 * Allows the report OWNER to edit an existing report's fields, photo, contact preference,
 * and status (ACTIVE / RESOLVED). Rejects unauthorized users cleanly.
 */
public class EditReportActivity extends AppCompatActivity {

    private ActivityReportFormBinding form;
    private AuthRepository authRepository;
    private ReportRepository reportRepository;

    private String reportId = "";
    private ReportModel existingReport;
    private com.google.firebase.database.ValueEventListener initialLoadListener;
    private long selectedDateMillis = System.currentTimeMillis();
    private Uri newImageUri = null;
    private Uri pendingCameraUri = null;
    private boolean removeExistingImage = false;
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
        ActivityEditReportBinding rootBinding = ActivityEditReportBinding.inflate(getLayoutInflater());
        setContentView(rootBinding.getRoot());
        form = rootBinding.form;

        authRepository = new AuthRepository(this);
        reportRepository = new ReportRepository(this);

        if (!authRepository.isLoggedIn()) {
            finish();
            return;
        }

        reportId = getIntent().getStringExtra(Constants.EXTRA_REPORT_ID);
        if (reportId == null || reportId.trim().isEmpty()) {
            Toast.makeText(this, R.string.report_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initLaunchers();
        setupUI();
        loadExistingReport();
    }

    private void initLaunchers() {
        pickMediaLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        newImageUri = uri;
                        removeExistingImage = false;
                        showPreview(uri);
                    }
                }
        );

        takePictureLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && pendingCameraUri != null) {
                        newImageUri = pendingCameraUri;
                        removeExistingImage = false;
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
        form.toolbar.setTitle(R.string.edit_report_title);
        form.toolbar.setNavigationOnClickListener(v -> finish());
        form.layoutStatusSection.setVisibility(View.VISIBLE);
        form.btnSubmitReport.setText(R.string.btn_save_changes);
        form.btnSubmitReport.setEnabled(false);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, Constants.CATEGORIES);
        form.actvCategory.setAdapter(categoryAdapter);

        contactLabels = new String[]{
                getString(R.string.contact_pref_none),
                getString(R.string.contact_pref_phone),
                getString(R.string.contact_pref_email),
                getString(R.string.contact_pref_both)
        };
        ArrayAdapter<String> contactAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, contactLabels);
        form.actvContactPref.setAdapter(contactAdapter);
        form.actvContactPref.setOnItemClickListener((parent, view, position, id) -> {
            selectedContactPref = contactValues[position];
            updateContactFieldsVisibility();
        });

        form.etDate.setOnClickListener(v -> showDatePicker());
        form.btnTakePhoto.setOnClickListener(v -> checkCameraAndCapture());
        form.btnPickGallery.setOnClickListener(v ->
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        form.btnRemovePhoto.setOnClickListener(v -> {
            newImageUri = null;
            removeExistingImage = true;
            form.ivReportPreview.setVisibility(View.GONE);
            form.layoutPhotoPlaceholder.setVisibility(View.VISIBLE);
            form.btnRemovePhoto.setVisibility(View.GONE);
        });

        form.btnSubmitReport.setOnClickListener(v -> attemptSave());
    }

    private void loadExistingReport() {
        initialLoadListener = reportRepository.observeReportById(reportId,
                new ReportRepository.SingleReportCallback() {
                    @Override
                    public void onSuccess(ReportModel report) {
                        detachInitialListener();
                        if (!report.getUserId().equals(authRepository.getCurrentUserId())) {
                            Toast.makeText(EditReportActivity.this, R.string.unauthorized_edit, Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }
                        if (existingReport == null) {
                            existingReport = report;
                            populateForm(report);
                            form.btnSubmitReport.setEnabled(true);
                        }
                    }

                    @Override
                    public void onNotFound() {
                        detachInitialListener();
                        Toast.makeText(EditReportActivity.this, R.string.report_not_found, Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        detachInitialListener();
                        Snackbar.make(form.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void detachInitialListener() {
        if (initialLoadListener != null) {
            reportRepository.detachReportListener(reportId, initialLoadListener);
            initialLoadListener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        detachInitialListener();
    }

    private void populateForm(ReportModel report) {
        form.toggleReportType.check(report.isLost() ? R.id.btnTypeLost : R.id.btnTypeFound);
        form.toggleStatus.check(report.isResolved() ? R.id.btnStatusResolved : R.id.btnStatusActive);

        form.etTitle.setText(report.getTitle());
        form.actvCategory.setText(report.getCategory(), false);
        form.etDescription.setText(report.getDescription());
        form.etLocation.setText(report.getLocation());

        selectedDateMillis = report.getEventDate() > 0 ? report.getEventDate() : System.currentTimeMillis();
        form.etDate.setText(DateUtils.formatDate(selectedDateMillis));

        selectedContactPref = report.getContactPreference();
        int prefIdx = 0;
        for (int i = 0; i < contactValues.length; i++) {
            if (contactValues[i].equals(selectedContactPref)) {
                prefIdx = i;
                break;
            }
        }
        form.actvContactPref.setText(contactLabels[prefIdx], false);
        form.etContactPhone.setText(report.getContactPhone());
        form.etContactEmail.setText(report.getContactEmail());
        updateContactFieldsVisibility();

        String reportImageSource = ImageUtils.getReportImageSource(
                report.getImageData(), report.getImageUrl());
        if (!reportImageSource.isEmpty()) {
            form.layoutPhotoPlaceholder.setVisibility(View.GONE);
            form.ivReportPreview.setVisibility(View.VISIBLE);
            form.btnRemovePhoto.setVisibility(View.VISIBLE);
            Glide.with(this).load(reportImageSource).centerCrop().into(form.ivReportPreview);
        }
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
        form.layoutPhotoPlaceholder.setVisibility(View.GONE);
        form.ivReportPreview.setVisibility(View.VISIBLE);
        form.btnRemovePhoto.setVisibility(View.VISIBLE);
        Glide.with(this).load(uri).centerCrop().into(form.ivReportPreview);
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
        picker.show(getSupportFragmentManager(), "edit_date_picker");
    }

    private void updateContactFieldsVisibility() {
        boolean showPhone = Constants.CONTACT_PHONE.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        boolean showEmail = Constants.CONTACT_EMAIL.equals(selectedContactPref)
                || Constants.CONTACT_BOTH.equals(selectedContactPref);
        form.tilContactPhone.setVisibility(showPhone ? View.VISIBLE : View.GONE);
        form.tilContactEmail.setVisibility(showEmail ? View.VISIBLE : View.GONE);
    }

    private void attemptSave() {
        if (isSubmitting || existingReport == null) {
            return;
        }
        clearErrors();

        String reportType = form.toggleReportType.getCheckedButtonId() == R.id.btnTypeFound
                ? Constants.TYPE_FOUND : Constants.TYPE_LOST;
        String status = form.toggleStatus.getCheckedButtonId() == R.id.btnStatusResolved
                ? Constants.STATUS_RESOLVED : Constants.STATUS_ACTIVE;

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

        setSubmitting(true, newImageUri != null);

        if (newImageUri != null) {
            reportRepository.prepareReportImage(
                    newImageUri,
                    new ReportRepository.UploadCallback() {
                        @Override
                        public void onSuccess(String imageData) {
                            existingReport.setImageData(imageData);
                            existingReport.setImageUrl("");
                            persistChanges(title, description, category, reportType, status,
                                    location, contactPhone, contactEmail);
                        }

                        @Override
                        public void onError(String message) {
                            setSubmitting(false, false);
                            Snackbar.make(form.getRoot(), message, Snackbar.LENGTH_LONG).show();
                        }
                    });
        } else {
            if (removeExistingImage) {
                existingReport.setImageData("");
                existingReport.setImageUrl("");
            }
            persistChanges(title, description, category, reportType, status,
                    location, contactPhone, contactEmail);
        }
    }

    private void persistChanges(String title, String description, String category,
                                String reportType, String status, String location,
                                String contactPhone, String contactEmail) {
        form.tvUploadStatus.setVisibility(View.GONE);

        existingReport.setTitle(title);
        existingReport.setDescription(description);
        existingReport.setCategory(category);
        existingReport.setReportType(reportType);
        existingReport.setStatus(status);
        existingReport.setLocation(location);
        existingReport.setEventDate(selectedDateMillis);
        existingReport.setContactPreference(selectedContactPref);
        existingReport.setContactPhone(contactPhone);
        existingReport.setContactEmail(contactEmail);

        reportRepository.updateReport(existingReport, new ReportRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                setSubmitting(false, false);
                Toast.makeText(EditReportActivity.this, R.string.report_updated, Toast.LENGTH_SHORT).show();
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

    private void setSubmitting(boolean loading, boolean uploading) {
        isSubmitting = loading;
        form.btnSubmitReport.setEnabled(!loading);
        form.btnSubmitReport.setText(loading ? "" : getString(R.string.btn_save_changes));
        form.progressSubmit.setVisibility(loading ? View.VISIBLE : View.GONE);
        form.tvUploadStatus.setVisibility(uploading ? View.VISIBLE : View.GONE);
    }

    private String getText(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
