package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.campusfind.app.R;
import com.campusfind.app.databinding.ActivityMainBinding;
import com.campusfind.app.fragments.ExploreFragment;
import com.campusfind.app.fragments.HomeFragment;
import com.campusfind.app.fragments.MyReportsFragment;
import com.campusfind.app.fragments.ProfileFragment;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.utils.PreferenceManager;
import com.campusfind.app.utils.ShakeDetector;
import com.campusfind.app.utils.UpdateChecker;
import com.google.android.material.snackbar.Snackbar;

/**
 * Main container Activity hosting Home, Explore, My Reports, and Profile fragments
 * with BottomNavigationView, FloatingActionButton, and Accelerometer shake-to-refresh.
 */
public class MainActivity extends AppCompatActivity {

    public interface RefreshableFragment {
        void onRefreshRequested();
    }

    private static final String KEY_ACTIVE_TAB = "active_tab_id";

    private ActivityMainBinding binding;
    private AuthRepository authRepository;
    private PreferenceManager prefs;
    private ShakeDetector shakeDetector;
    private int currentTabId = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authRepository = new AuthRepository(this);
        if (!authRepository.isLoggedIn()) {
            redirectToLogin();
            return;
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = new PreferenceManager(this);

        if (savedInstanceState != null) {
            currentTabId = savedInstanceState.getInt(KEY_ACTIVE_TAB, R.id.nav_home);
        }

        setupShakeDetector();
        setupNavigation();

        binding.fabAddReport.setOnClickListener(v -> openAddReport());

        if (savedInstanceState == null) {
            switchToFragment(R.id.nav_home, new HomeFragment());
            UpdateChecker.checkForUpdate(this, binding.mainCoordinator, false);
        } else {
            updateFabVisibility(currentTabId);
        }
    }

    private void setupShakeDetector() {
        shakeDetector = new ShakeDetector(this, () -> {
            if (!prefs.isShakeToRefreshEnabled()) {
                return;
            }
            if (currentTabId == R.id.nav_home || currentTabId == R.id.nav_explore) {
                Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragmentContainer);
                if (current instanceof RefreshableFragment) {
                    ((RefreshableFragment) current).onRefreshRequested();
                    Snackbar.make(binding.mainCoordinator, R.string.reports_refreshed, Snackbar.LENGTH_SHORT)
                            .setAnchorView(binding.bottomNav)
                            .show();
                }
            }
        });
    }

    private void setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_add) {
                openAddReport();
                return false; // Keep current tab selected when opening modal activity.
            }
            if (id == currentTabId && getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) != null) {
                return true;
            }
            if (id == R.id.nav_home) {
                switchToFragment(id, new HomeFragment());
            } else if (id == R.id.nav_explore) {
                switchToFragment(id, new ExploreFragment());
            } else if (id == R.id.nav_my_reports) {
                switchToFragment(id, new MyReportsFragment());
            } else if (id == R.id.nav_profile) {
                switchToFragment(id, new ProfileFragment());
            }
            return true;
        });
    }

    private void switchToFragment(int tabId, Fragment fragment) {
        currentTabId = tabId;
        updateFabVisibility(tabId);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void updateFabVisibility(int tabId) {
        if (tabId == R.id.nav_profile) {
            binding.fabAddReport.setVisibility(View.GONE);
        } else {
            binding.fabAddReport.setVisibility(View.VISIBLE);
        }
    }

    /** Public helper allowing HomeFragment to jump straight into Explore with optional filters. */
    public void navigateToExplore(String searchQuery, String categoryFilter) {
        ExploreFragment fragment = ExploreFragment.newInstance(searchQuery, categoryFilter);
        currentTabId = R.id.nav_explore;
        binding.bottomNav.setSelectedItemId(R.id.nav_explore);
        updateFabVisibility(R.id.nav_explore);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    public void navigateToProfileTab() {
        binding.bottomNav.setSelectedItemId(R.id.nav_profile);
    }

    public void openAddReport() {
        startActivity(new Intent(this, AddReportActivity.class));
    }

    public void redirectToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (authRepository != null && !authRepository.isLoggedIn()) {
            redirectToLogin();
            return;
        }
        if (shakeDetector != null && prefs != null && prefs.isShakeToRefreshEnabled()) {
            shakeDetector.register();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (shakeDetector != null) {
            shakeDetector.unregister();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ACTIVE_TAB, currentTabId);
    }
}
