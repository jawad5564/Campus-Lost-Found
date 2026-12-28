package com.campusfind.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.activities.ItemDetailsActivity;
import com.campusfind.app.activities.MainActivity;
import com.campusfind.app.activities.MessagesActivity;
import com.campusfind.app.adapters.ReportAdapter;
import com.campusfind.app.databinding.FragmentHomeBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ChatRepository;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.Constants;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Home dashboard showing personalized greeting, quick search, live Lost/Found/Resolved
 * counters, category shortcuts, and the most recent reports from Firebase Realtime Database.
 */
public class HomeFragment extends Fragment implements MainActivity.RefreshableFragment {

    private FragmentHomeBinding binding;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private ReportRepository reportRepository;
    private ChatRepository chatRepository;
    private ReportAdapter adapter;

    private Query allReportsQuery;
    private ValueEventListener reportsListener;
    private ValueEventListener userListener;
    private ValueEventListener unreadListener;
    private String currentUid = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());
        userRepository = new UserRepository(requireContext());
        reportRepository = new ReportRepository(requireContext());
        chatRepository = new ChatRepository(requireContext());
        currentUid = authRepository.getCurrentUserId();

        adapter = new ReportAdapter(this::openReportDetails);
        binding.rvHomeRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHomeRecent.setAdapter(adapter);

        setupCategoryChips();
        setupListeners();
    }

    private void setupCategoryChips() {
        binding.chipGroupHomeCategories.removeAllViews();
        for (String category : Constants.CATEGORIES) {
            Chip chip = (Chip) LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_filter_chip, binding.chipGroupHomeCategories, false);
            chip.setText(category);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).navigateToExplore("", category);
                }
            });
            binding.chipGroupHomeCategories.addView(chip);
        }
    }

    private void setupListeners() {
        binding.ivHomeAvatar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToProfileTab();
            }
        });

        binding.btnHomeMessages.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MessagesActivity.class)));

        binding.btnHomeSearchIcon.setOnClickListener(v -> triggerExploreSearch());

        binding.etHomeSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                triggerExploreSearch();
                return true;
            }
            return false;
        });

        binding.btnBannerPost.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openAddReport();
            }
        });

        binding.tvSeeAll.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToExplore("", Constants.FILTER_ALL);
            }
        });

        binding.swipeRefreshHome.setOnRefreshListener(this::refreshReportsOnce);
    }

    private void triggerExploreSearch() {
        if (binding == null) {
            return;
        }
        String query = binding.etHomeSearch.getText() != null
                ? binding.etHomeSearch.getText().toString().trim() : "";
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).navigateToExplore(query, Constants.FILTER_ALL);
        }
    }

    private void openReportDetails(ReportModel report) {
        Intent intent = new Intent(requireContext(), ItemDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_REPORT_ID, report.getReportId());
        startActivity(intent);
    }

    private void attachFirebaseListeners() {
        if (!currentUid.isEmpty()) {
            userListener = userRepository.observeUserProfile(currentUid, new UserRepository.UserCallback() {
                @Override
                public void onSuccess(UserModel user) {
                    if (binding == null || !isAdded()) {
                        return;
                    }
                    String firstName = extractFirstName(user.getFullName());
                    binding.tvGreeting.setText(getString(R.string.greeting_format, firstName));
                    if (!user.getProfileImageUrl().isEmpty()) {
                        Glide.with(HomeFragment.this)
                                .load(user.getProfileImageUrl())
                                .centerCrop()
                                .placeholder(R.drawable.ic_person_placeholder)
                                .into(binding.ivHomeAvatar);
                    }
                }

                @Override
                public void onError(String message) {
                    // Keep default greeting.
                }
            });

            unreadListener = chatRepository.observeUnreadCount(currentUid, count -> {
                if (binding != null && isAdded()) {
                    binding.viewHomeUnreadDot.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
                }
            });
        }

        binding.progressHome.setVisibility(View.VISIBLE);
        allReportsQuery = reportRepository.getAllReportsQuery();
        reportsListener = reportRepository.observeReports(allReportsQuery,
                new ReportRepository.ReportListCallback() {
                    @Override
                    public void onSuccess(List<ReportModel> reports) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressHome.setVisibility(View.GONE);
                        binding.swipeRefreshHome.setRefreshing(false);
                        renderDashboard(reports);
                    }

                    @Override
                    public void onError(String message) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressHome.setVisibility(View.GONE);
                        binding.swipeRefreshHome.setRefreshing(false);
                        binding.layoutHomeEmpty.setVisibility(View.VISIBLE);
                        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void renderDashboard(List<ReportModel> reports) {
        int lostCount = 0;
        int foundCount = 0;
        int resolvedCount = 0;

        for (ReportModel r : reports) {
            if (r.isResolved()) {
                resolvedCount++;
            } else if (r.isLost()) {
                lostCount++;
            } else {
                foundCount++;
            }
        }

        binding.tvStatLost.setText(String.valueOf(lostCount));
        binding.tvStatFound.setText(String.valueOf(foundCount));
        binding.tvStatResolved.setText(String.valueOf(resolvedCount));

        int limit = Math.min(reports.size(), Constants.HOME_RECENT_LIMIT);
        List<ReportModel> recent = new ArrayList<>(reports.subList(0, limit));
        adapter.submitList(recent);
        binding.layoutHomeEmpty.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void refreshReportsOnce() {
        if (allReportsQuery == null) {
            allReportsQuery = reportRepository.getAllReportsQuery();
        }
        reportRepository.fetchReportsOnce(allReportsQuery, new ReportRepository.ReportListCallback() {
            @Override
            public void onSuccess(List<ReportModel> reports) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshHome.setRefreshing(false);
                renderDashboard(reports);
            }

            @Override
            public void onError(String message) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshHome.setRefreshing(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRefreshRequested() {
        if (binding != null && isAdded()) {
            binding.swipeRefreshHome.setRefreshing(true);
            refreshReportsOnce();
        }
    }

    private String extractFirstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "Student";
        }
        String trimmed = fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    @Override
    public void onStart() {
        super.onStart();
        attachFirebaseListeners();
    }

    @Override
    public void onStop() {
        super.onStop();
        reportRepository.detachListener(allReportsQuery, reportsListener);
        reportsListener = null;
        userRepository.detachUserListener(currentUid, userListener);
        userListener = null;
        chatRepository.detachUserThreadsListener(currentUid, unreadListener);
        unreadListener = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
