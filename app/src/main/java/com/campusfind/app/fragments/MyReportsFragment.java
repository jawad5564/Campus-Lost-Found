package com.campusfind.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.campusfind.app.R;
import com.campusfind.app.activities.EditReportActivity;
import com.campusfind.app.activities.ItemDetailsActivity;
import com.campusfind.app.adapters.ReportAdapter;
import com.campusfind.app.databinding.FragmentMyReportsBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.utils.Constants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows reports authored by the current authenticated user with filters
 * (All, Lost, Found, Active, Resolved) and quick owner actions (View, Edit, Resolve, Delete).
 */
public class MyReportsFragment extends Fragment {

    private FragmentMyReportsBinding binding;
    private AuthRepository authRepository;
    private ReportRepository reportRepository;
    private ReportAdapter adapter;

    private Query userReportsQuery;
    private ValueEventListener reportsListener;

    private final List<ReportModel> myReports = new ArrayList<>();
    private String selectedFilter = Constants.FILTER_ALL;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMyReportsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());
        reportRepository = new ReportRepository(requireContext());

        adapter = new ReportAdapter(this::openDetails, this::showItemMenu, true);
        binding.rvMyReports.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMyReports.setAdapter(adapter);

        binding.chipGroupMyReports.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chipMyLost) {
                selectedFilter = Constants.TYPE_LOST;
            } else if (id == R.id.chipMyFound) {
                selectedFilter = Constants.TYPE_FOUND;
            } else if (id == R.id.chipMyActive) {
                selectedFilter = Constants.STATUS_ACTIVE;
            } else if (id == R.id.chipMyResolved) {
                selectedFilter = Constants.STATUS_RESOLVED;
            } else {
                selectedFilter = Constants.FILTER_ALL;
            }
            applyFilter();
        });

        binding.swipeRefreshMyReports.setOnRefreshListener(this::refreshOnce);
    }

    private void applyFilter() {
        if (binding == null) {
            return;
        }
        List<ReportModel> filtered = new ArrayList<>();
        for (ReportModel r : myReports) {
            if (Constants.FILTER_ALL.equals(selectedFilter)) {
                filtered.add(r);
            } else if (Constants.TYPE_LOST.equals(selectedFilter) && r.isLost()) {
                filtered.add(r);
            } else if (Constants.TYPE_FOUND.equals(selectedFilter) && !r.isLost()) {
                filtered.add(r);
            } else if (Constants.STATUS_ACTIVE.equals(selectedFilter) && !r.isResolved()) {
                filtered.add(r);
            } else if (Constants.STATUS_RESOLVED.equals(selectedFilter) && r.isResolved()) {
                filtered.add(r);
            }
        }
        adapter.submitList(filtered);
        binding.layoutMyReportsEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showItemMenu(View anchor, ReportModel report) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.menu_report_item, popup.getMenu());
        popup.getMenu().findItem(R.id.action_toggle_status)
                .setTitle(report.isResolved() ? R.string.btn_reopen_report : R.string.btn_mark_resolved);

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_view) {
                openDetails(report);
                return true;
            } else if (id == R.id.action_edit) {
                Intent intent = new Intent(requireContext(), EditReportActivity.class);
                intent.putExtra(Constants.EXTRA_REPORT_ID, report.getReportId());
                startActivity(intent);
                return true;
            } else if (id == R.id.action_toggle_status) {
                String next = report.isResolved() ? Constants.STATUS_ACTIVE : Constants.STATUS_RESOLVED;
                reportRepository.updateStatus(report.getReportId(), next, new ReportRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        if (binding != null && isAdded()) {
                            Snackbar.make(binding.getRoot(),
                                    Constants.STATUS_RESOLVED.equals(next)
                                            ? "Marked as resolved!" : "Report reopened.",
                                    Snackbar.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (binding != null && isAdded()) {
                            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
                return true;
            } else if (id == R.id.action_delete) {
                confirmDelete(report);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void confirmDelete(ReportModel report) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_report_title)
                .setMessage(R.string.delete_report_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.btn_delete, (dialog, which) ->
                        reportRepository.deleteReport(report, new ReportRepository.SimpleCallback() {
                            @Override
                            public void onSuccess() {
                                if (binding != null && isAdded()) {
                                    Snackbar.make(binding.getRoot(), R.string.report_deleted, Snackbar.LENGTH_SHORT).show();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (binding != null && isAdded()) {
                                    Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                                }
                            }
                        }))
                .show();
    }

    private void openDetails(ReportModel report) {
        Intent intent = new Intent(requireContext(), ItemDetailsActivity.class);
        intent.putExtra(Constants.EXTRA_REPORT_ID, report.getReportId());
        startActivity(intent);
    }

    private void refreshOnce() {
        if (userReportsQuery == null) {
            userReportsQuery = reportRepository.getUserReportsQuery(authRepository.getCurrentUserId());
        }
        reportRepository.fetchReportsOnce(userReportsQuery, new ReportRepository.ReportListCallback() {
            @Override
            public void onSuccess(List<ReportModel> reports) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshMyReports.setRefreshing(false);
                myReports.clear();
                myReports.addAll(reports);
                applyFilter();
            }

            @Override
            public void onError(String message) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.swipeRefreshMyReports.setRefreshing(false);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        String uid = authRepository.getCurrentUserId();
        if (uid.isEmpty()) {
            return;
        }
        binding.progressMyReports.setVisibility(View.VISIBLE);
        userReportsQuery = reportRepository.getUserReportsQuery(uid);
        reportsListener = reportRepository.observeReports(userReportsQuery,
                new ReportRepository.ReportListCallback() {
                    @Override
                    public void onSuccess(List<ReportModel> reports) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressMyReports.setVisibility(View.GONE);
                        binding.swipeRefreshMyReports.setRefreshing(false);
                        myReports.clear();
                        myReports.addAll(reports);
                        applyFilter();
                    }

                    @Override
                    public void onError(String message) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        binding.progressMyReports.setVisibility(View.GONE);
                        binding.swipeRefreshMyReports.setRefreshing(false);
                        binding.layoutMyReportsEmpty.setVisibility(View.VISIBLE);
                        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        reportRepository.detachListener(userReportsQuery, reportsListener);
        reportsListener = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
