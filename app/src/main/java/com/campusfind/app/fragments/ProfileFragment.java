package com.campusfind.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.activities.EditProfileActivity;
import com.campusfind.app.activities.MainActivity;
import com.campusfind.app.activities.MessagesActivity;
import com.campusfind.app.activities.SettingsActivity;
import com.campusfind.app.databinding.FragmentProfileBinding;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.DateUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Displays the authenticated student's private profile details, live report counts,
 * edit profile shortcut, settings shortcut, and logout confirmation dialog.
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private ReportRepository reportRepository;

    private String currentUid = "";
    private ValueEventListener userListener;
    private Query userReportsQuery;
    private ValueEventListener reportsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        authRepository = new AuthRepository(requireContext());
        userRepository = new UserRepository(requireContext());
        reportRepository = new ReportRepository(requireContext());
        currentUid = authRepository.getCurrentUserId();

        binding.tvProfileEmail.setText(authRepository.getCurrentUserEmail());

        binding.rowMessages.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MessagesActivity.class)));

        View.OnClickListener openEdit = v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class));
        binding.rowEditProfile.setOnClickListener(openEdit);
        binding.fabChangePhoto.setOnClickListener(openEdit);

        binding.rowSettings.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SettingsActivity.class)));

        binding.rowLogout.setOnClickListener(v -> confirmLogout());
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.btn_logout, (dialog, which) -> {
                    authRepository.signOut();
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).redirectToLogin();
                    }
                })
                .show();
    }

    @Override
    public void onStart() {
        super.onStart();
        if (currentUid.isEmpty()) {
            return;
        }
        binding.progressProfile.setVisibility(View.VISIBLE);

        userListener = userRepository.observeUserProfile(currentUid, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(UserModel user) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.progressProfile.setVisibility(View.GONE);
                binding.tvProfileName.setText(
                        user.getFullName().isEmpty() ? "Campus Student" : user.getFullName());
                binding.tvProfileUniversity.setText(user.getUniversity());
                binding.tvProfileEmail.setText(user.getEmail());
                binding.tvProfilePhone.setText(
                        user.getPhone().isEmpty() ? "No phone added" : user.getPhone());
                binding.tvMemberSince.setText(
                        getString(R.string.member_since_format, DateUtils.formatDate(user.getCreatedAt())));

                if (!user.getProfileImageUrl().isEmpty()) {
                    Glide.with(ProfileFragment.this)
                            .load(user.getProfileImageUrl())
                            .centerCrop()
                            .placeholder(R.drawable.ic_person_placeholder)
                            .into(binding.ivProfileAvatar);
                }
            }

            @Override
            public void onError(String message) {
                if (binding == null || !isAdded()) {
                    return;
                }
                binding.progressProfile.setVisibility(View.GONE);
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
            }
        });

        userReportsQuery = reportRepository.getUserReportsQuery(currentUid);
        reportsListener = reportRepository.observeReports(userReportsQuery,
                new ReportRepository.ReportListCallback() {
                    @Override
                    public void onSuccess(List<ReportModel> reports) {
                        if (binding == null || !isAdded()) {
                            return;
                        }
                        int total = reports.size();
                        int resolved = 0;
                        for (ReportModel r : reports) {
                            if (r.isResolved()) {
                                resolved++;
                            }
                        }
                        binding.tvProfileTotalReports.setText(String.valueOf(total));
                        binding.tvProfileResolvedReports.setText(String.valueOf(resolved));
                    }

                    @Override
                    public void onError(String message) {
                        // Keep counters at existing value.
                    }
                });
    }

    @Override
    public void onStop() {
        super.onStop();
        userRepository.detachUserListener(currentUid, userListener);
        userListener = null;
        reportRepository.detachListener(userReportsQuery, reportsListener);
        reportsListener = null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
