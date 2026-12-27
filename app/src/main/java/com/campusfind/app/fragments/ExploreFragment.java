package com.campusfind.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.campusfind.app.R;
import com.campusfind.app.activities.ItemDetailsActivity;
import com.campusfind.app.activities.MainActivity;
import com.campusfind.app.adapters.ReportAdapter;
import com.campusfind.app.databinding.FragmentExploreBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.utils.Constants;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays all Lost & Found reports with real-time Firebase sync, responsive search
 * (title, description, category, location), type/status/category filters, pull-to-refresh,
 * and shake-to-refresh support.
 */
public class ExploreFragment extends Fragment implements MainActivity.RefreshableFragment {

    private FragmentExploreBinding binding;
    private ReportRepository reportRepository;
    private ReportAdapter adapter;

    private Query allReportsQuery;
    private ValueEventListener reportsListener;

    private final List<ReportModel> allReports = new ArrayList<>();
    private String searchQuery = "";
    private String typeFilter = Constants.FILTER_ALL;
    private String statusFilter = Constants.FILTER_ALL;
    private String categoryFilter = Constants.FILTER_ALL;

    public static ExploreFragment newInstance(String initialSearch, String initialCategory) {
        ExploreFragment fragment = new ExploreFragment();
        Bundle args = new Bundle();
        args.putString(Constants.EXTRA_SEARCH_QUERY, initialSearch != null ? initialSearch : "");
        args.putString(Constants.EXTRA_CATEGORY_FILTER,
                initialCategory != null ? initialCategory : Constants.FILTER_ALL);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            searchQuery = getArguments().getString(Constants.EXTRA_SEARCH_QUERY, "");
            categoryFilter = getArguments().getString(Constants.EXTRA_CATEGORY_FILTER, Constants.FILTER_ALL);
        }

        reportRepository = new ReportRepository(requireContext());
        adapter = new ReportAdapter(this::openReportDetails);

        binding.rvExplore.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvExplore.setAdapter(adapter);

        setupCategoryChips();
        setupFilters();
        setupSearch();

        if (!searchQuery.isEmpty()) {
            binding.etExploreSearch.setText(searchQuery);
        }

        binding.swipeRefreshExplore.setOnRefreshListener(this::refreshOnce);
    }

    private void setupCategoryChips() {
        binding.chipGroupExploreCategories.removeAllViews();

        Chip allChip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_filter_chip, binding.chipGroupExploreCategories, false);
        allChip.setId(View.generateViewId());
        allChip.setText(R.string.cat_all);
        allChip.setTag(Constants.FILTER_ALL);
        allChip.setChecked(Constants.FILTER_ALL.equals(categoryFilter));
        binding.chipGroupExploreCategories.addView(allChip);

        for (String cat : Constants.CATEGORIES) {
            Chip chip = (Chip) LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_filter_chip, binding.chipGroupExploreCategories, false);
            chip.setId(View.generateViewId());
            chip.setText(cat);
            chip.setTag(cat);
            chip.setChecked(cat.equals(categoryFilter));
            binding.chipGroupExploreCategories.addView(chip);
        }

        binding.chipGroupExploreCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                View selected = group.findViewById(checkedIds.get(0));
                if (selected != null && selected.getTag() instanceof String) {
                    categoryFilter = (String) selected.getTag();
                    applyFilters();
                }
            }
        });
    }

    private void setupFilters() {
        binding.chipGroupType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipTypeLost) {
                typeFilter = Constants.TYPE_LOST;
            } else if (id == R.id.chipTypeFound) {
                typeFilter = Constants.TYPE_FOUND;
            } else {
                typeFilter = Constants.FILTER_ALL;
            }
            applyFilters();
        });

        binding.chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipStatusActive) {
                statusFilter = Constants.STATUS_ACTIVE;
            } else if (id == R.id.chipStatusResolved) {
                statusFilter = Constants.STATUS_RESOLVED;
            } else {
                statusFilter = Constants.FILTER_ALL;
            }
            applyFilters();
        });
    }

    private void setupSearch() {
        binding.etExploreSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim() : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void applyFilters() {
        if (binding == null) {
            return;
        }
        String q = searchQuery.toLowerCase(Locale.getDefault());
        List<ReportModel> filtered = new ArrayList<>();

        for (ReportModel r : allReports) {
            if (!Constants.FILTER_ALL.equals(typeFilter) && !typeFilter.equalsIgnoreCase(r.getReportType())) {
                continue;
            }
            if (!Constants.FILTER_ALL.equals(statusFilter) && !statusFilter.equalsIgnoreCase(r.getStatus())) {
                continue;
            }
            if (!Constants.FILTER_ALL.equals(categoryFilter) && !categoryFilter.equalsIgnoreCase(r.getCategory())) {
                continue;
            }
            if (!q.isEmpty()) {
                boolean matches = r.getTitle().toLowerCase(Locale.getDefault()).contains(q)
                        || r.getDescription().toLowerCase(Locale.getDefault()).contains(q)
                        || r.getCategory().toLowerCase(Locale.getDefault()).contains(q)
                        || r.getLocation().toLowerCase(Locale.getDefault()).contains(q);
                if (!matches) {
                    continue;
                }
            }
            filtered.add(r);
        }

        adapter.submitList(filtered);
        binding.tvResultCount.setText("Showing " + filtered.size()
                + (filtered.size() == 1 ? " report" : " reports"));
        binding.layoutExploreEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void openReportDetails(ReportModel report) {
        Intent intent = new Intent(requireContext(), ItemDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_REPORT_ID, report.getReportId());
        startActivity(intent);
    }

    private void refreshOnce() {
        if (allReportsQuery == null) {
            allReportsQuery = reportRepository.getAllReportsQuery();
        }
        reportRepository.fetchReportsOnce(allReportsQuery, new ReportRepository.ReportListCallback() {
            @Override
            public void onSuccess(List<ReportModel> reports) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshExplore.setRefreshing(false);
                allReports.clear();
                allReports.addAll(reports);
                applyFilters();
            }

            @Override
            public void onError(String message) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshExplore.setRefreshing(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRefreshRequested() {
        if (binding != null && isAdded()) {
            binding.swipeRefreshExplore.setRefreshing(true);
            refreshOnce();
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        binding.progressExplore.setVisibility(View.VISIBLE);
        allReportsQuery = reportRepository.getAllReportsQuery();
        reportsListener = reportRepository.observeReports(allReportsQuery,
                new ReportRepository.ReportListCallback() {
                    @Override
                    public void onSuccess(List<ReportModel> reports) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressExplore.setVisibility(View.GONE);
                        binding.swipeRefreshExplore.setRefreshing(false);
                        allReports.clear();
                        allReports.addAll(reports);
                        applyFilters();
                    }

                    @Override
                    public void onError(String message) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressExplore.setVisibility(View.GONE);
                        binding.swipeRefreshExplore.setRefreshing(false);
                        binding.layoutExploreEmpty.setVisibility(View.VISIBLE);
                        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        reportRepository.detachListener(allReportsQuery, reportsListener);
        reportsListener = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
