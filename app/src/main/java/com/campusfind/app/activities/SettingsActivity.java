package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.campusfind.app.BuildConfig;
import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivitySettingsBinding;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.utils.IntentUtils;
import com.campusfind.app.utils.PreferenceManager;
import com.campusfind.app.utils.ShakeDetector;
import com.campusfind.app.utils.UpdateChecker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * Manages persisted user preferences via SharedPreferences:
 * Dark mode, shake-to-refresh toggle, local notification preference, About link, and Logout.
 */
public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private PreferenceManager prefs;
    private AuthRepository authRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceManager(this);
        authRepository = new AuthRepository(this);

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        // Initialize toggle states from SharedPreferences
        binding.switchDarkMode.setChecked(prefs.isDarkModeEnabled());
        binding.switchShakeRefresh.setChecked(prefs.isShakeToRefreshEnabled());
        binding.switchNotifications.setChecked(prefs.isLocalNotificationsEnabled());

        binding.switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setDarkModeEnabled(isChecked);
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
            );
        });

        binding.switchShakeRefresh.setOnCheckedChangeListener((buttonView, isChecked) -> {
            ShakeDetector detector = new ShakeDetector(this, null);
            if (isChecked && !detector.isSensorAvailable()) {
                buttonView.setChecked(false);
                Snackbar.make(binding.getRoot(), R.string.error_no_accelerometer, Snackbar.LENGTH_SHORT).show();
                return;
            }
            prefs.setShakeToRefreshEnabled(isChecked);
        });

        binding.switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setLocalNotificationsEnabled(isChecked);
            Snackbar.make(binding.getRoot(),
                    isChecked ? "Local notification preference enabled." : "Local notification preference disabled.",
                    Snackbar.LENGTH_SHORT).show();
        });

        binding.tvCurrentVersion.setText(getString(R.string.about_version_format, BuildConfig.VERSION_NAME));
        binding.rowCheckUpdates.setOnClickListener(v ->
                UpdateChecker.checkForUpdate(this, binding.getRoot(), true));

        binding.rowAbout.setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class)));

        binding.rowDocsLink.setOnClickListener(v ->
                IntentUtils.openWebUrl(this, getString(R.string.firebase_docs_url)));

        binding.btnSettingsLogout.setOnClickListener(v -> confirmLogout());
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.btn_logout, (dialog, which) -> {
                    authRepository.signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .show();
    }
}
