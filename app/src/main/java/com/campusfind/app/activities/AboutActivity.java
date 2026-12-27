package com.campusfind.app.activities;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.campusfind.app.BuildConfig;
import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityAboutBinding;
import com.campusfind.app.utils.IntentUtils;

/**
 * Displays Campus Find version info, description, team placeholder, privacy summary,
 * and a safe ACTION_VIEW external documentation link.
 */
public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityAboutBinding binding = ActivityAboutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.tvAppVersion.setText(getString(R.string.about_version_format, BuildConfig.VERSION_NAME));
        binding.btnOpenGuide.setOnClickListener(v ->
                IntentUtils.openWebUrl(this, getString(R.string.firebase_docs_url)));
    }
}
