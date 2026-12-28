package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.adapters.CommentAdapter;
import com.campusfind.app.databinding.ActivityItemDetailsBinding;
import com.campusfind.app.models.CommentModel;
import com.campusfind.app.models.PublicUserModel;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.CommentRepository;
import com.campusfind.app.repositories.ReportRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.DateUtils;
import com.campusfind.app.utils.ImageUtils;
import com.campusfind.app.utils.IntentUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Displays full details for a single Lost/Found report with live Firebase updates,
 * privacy-safe contact actions (ACTION_DIAL / email), ACTION_SEND share, and
 * owner-only Edit / Resolve / Delete controls.
 */
public class ItemDetailsActivity extends AppCompatActivity {

    private ActivityItemDetailsBinding binding;
    private AuthRepository authRepository;
    private ReportRepository reportRepository;
    private UserRepository userRepository;
    private CommentRepository commentRepository;
    private CommentAdapter commentAdapter;

    private String reportId = "";
    private ReportModel currentReport;
    private ValueEventListener reportListener;
    private ValueEventListener commentsListener;
    private boolean posterProfileLoaded = false;
    private String posterDisplayName = "Campus Student";
    private String posterAvatarUrl = "";
    private String currentUserName = "Campus Student";
    private boolean isPostingComment = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityItemDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        reportRepository = new ReportRepository(this);
        userRepository = new UserRepository(this);
        commentRepository = new CommentRepository(this);

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        reportId = getIntent().getStringExtra(Constants.EXTRA_REPORT_ID);
        if (reportId == null || reportId.trim().isEmpty()) {
            showNotFound();
            return;
        }

        commentAdapter = new CommentAdapter(authRepository.getCurrentUserId(), this::confirmDeleteComment);
        binding.rvComments.setLayoutManager(new LinearLayoutManager(this));
        binding.rvComments.setAdapter(commentAdapter);

        loadCurrentUserName();
        setupActions();
    }

    private void setupActions() {
        binding.btnShareReport.setOnClickListener(v -> {
            if (currentReport != null) {
                IntentUtils.shareReport(this, currentReport);
            }
        });

        binding.btnMessagePoster.setOnClickListener(v -> {
            if (currentReport == null || isOwner()) {
                return;
            }
            if (!authRepository.isLoggedIn()) {
                Snackbar.make(binding.detailsCoordinator, "Please sign in to send messages.", Snackbar.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, ChatActivity.class);
            intent.putExtra(Constants.EXTRA_OTHER_USER_ID, currentReport.getUserId());
            intent.putExtra(Constants.EXTRA_OTHER_USER_NAME, posterDisplayName);
            intent.putExtra(Constants.EXTRA_OTHER_USER_AVATAR, posterAvatarUrl);
            intent.putExtra(Constants.EXTRA_REPORT_ID, reportId);
            intent.putExtra(Constants.EXTRA_REPORT_TITLE, currentReport.getTitle());
            startActivity(intent);
        });

        binding.btnPostComment.setOnClickListener(v -> submitComment());

        binding.btnCallPoster.setOnClickListener(v -> {
            if (currentReport != null) {
                IntentUtils.dialPhone(this, currentReport.getContactPhone());
            }
        });

        binding.btnEmailPoster.setOnClickListener(v -> {
            if (currentReport != null) {
                IntentUtils.sendEmail(
                        this,
                        currentReport.getContactEmail(),
                        "Campus Find: " + currentReport.getTitle()
                );
            }
        });

        binding.btnToggleResolved.setOnClickListener(v -> {
            if (currentReport == null || !isOwner()) {
                return;
            }
            String nextStatus = currentReport.isResolved()
                    ? Constants.STATUS_ACTIVE : Constants.STATUS_RESOLVED;
            reportRepository.updateStatus(reportId, nextStatus, new ReportRepository.SimpleCallback() {
                @Override
                public void onSuccess() {
                    String msg = Constants.STATUS_RESOLVED.equals(nextStatus)
                            ? "Report marked as resolved!" : "Report reopened.";
                    Snackbar.make(binding.detailsCoordinator, msg, Snackbar.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String message) {
                    Snackbar.make(binding.detailsCoordinator, message, Snackbar.LENGTH_LONG).show();
                }
            });
        });

        binding.btnEditReport.setOnClickListener(v -> {
            if (currentReport == null || !isOwner()) {
                return;
            }
            Intent intent = new Intent(this, EditReportActivity.class);
            intent.putExtra(Constants.EXTRA_REPORT_ID, reportId);
            startActivity(intent);
        });

        binding.btnDeleteReport.setOnClickListener(v -> {
            if (currentReport == null || !isOwner()) {
                return;
            }
            confirmDelete();
        });
    }

    private void bindReport(ReportModel report) {
        currentReport = report;
        binding.progressDetails.setVisibility(View.GONE);
        binding.layoutNotFound.setVisibility(View.GONE);
        binding.scrollDetails.setVisibility(View.VISIBLE);

        // Hero image
        String reportImageSource = ImageUtils.getReportImageSource(
                report.getImageData(), report.getImageUrl());
        if (!reportImageSource.isEmpty()) {
            binding.ivDetailImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(this)
                    .load(reportImageSource)
                    .centerCrop()
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .into(binding.ivDetailImage);
        } else {
            binding.ivDetailImage.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            binding.ivDetailImage.setImageResource(R.drawable.ic_image_placeholder);
        }

        // Badges
        if (report.isLost()) {
            binding.tvDetailTypeBadge.setText(R.string.type_lost);
            binding.tvDetailTypeBadge.setBackgroundResource(R.drawable.bg_badge_lost);
            binding.tvDetailTypeBadge.setTextColor(ContextCompat.getColor(this, R.color.lost_color));
        } else {
            binding.tvDetailTypeBadge.setText(R.string.type_found);
            binding.tvDetailTypeBadge.setBackgroundResource(R.drawable.bg_badge_found);
            binding.tvDetailTypeBadge.setTextColor(ContextCompat.getColor(this, R.color.found_color));
        }

        if (report.isResolved()) {
            binding.tvDetailStatusBadge.setText(R.string.status_resolved);
            binding.tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_resolved);
            binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.resolved_color));
        } else {
            binding.tvDetailStatusBadge.setText(R.string.status_active);
            binding.tvDetailStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
            binding.tvDetailStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        binding.tvDetailCategoryBadge.setText(report.getCategory());
        binding.tvDetailTitle.setText(report.getTitle());
        binding.tvDetailPostedTime.setText("Reported " + DateUtils.formatRelative(report.getCreatedAt()));
        binding.tvDetailLocation.setText(report.getLocation());
        binding.tvDetailEventDate.setText(DateUtils.formatDate(report.getEventDate()));
        binding.tvDetailDescription.setText(report.getDescription());
        posterDisplayName = report.getPosterName();
        binding.tvDetailPosterName.setText(getString(R.string.posted_by_format, posterDisplayName));

        // Load public-safe poster info (name, university, avatar only)
        if (!posterProfileLoaded && !report.getUserId().isEmpty()) {
            posterProfileLoaded = true;
            userRepository.getPublicUserOnce(report.getUserId(), new UserRepository.PublicUserCallback() {
                @Override
                public void onSuccess(PublicUserModel user) {
                    if (!user.getFullName().isEmpty()) {
                        posterDisplayName = user.getFullName();
                        binding.tvDetailPosterName.setText(
                                getString(R.string.posted_by_format, posterDisplayName));
                    }
                    posterAvatarUrl = user.getProfileImageUrl();
                    binding.tvDetailPosterUniversity.setText(user.getUniversity());
                    if (!posterAvatarUrl.isEmpty()) {
                        Glide.with(ItemDetailsActivity.this)
                                .load(posterAvatarUrl)
                                .centerCrop()
                                .placeholder(R.drawable.ic_person_placeholder)
                                .into(binding.ivPosterAvatar);
                    }
                }

                @Override
                public void onError(String message) {
                    binding.tvDetailPosterUniversity.setVisibility(View.GONE);
                }
            });
        }

        // In-app Message button visible to non-owners so students can always contact privately
        binding.btnMessagePoster.setVisibility(!isOwner() && !report.getUserId().isEmpty()
                ? View.VISIBLE : View.GONE);

        // Privacy-respecting contact buttons
        String pref = report.getContactPreference();
        boolean canCall = (Constants.CONTACT_PHONE.equals(pref) || Constants.CONTACT_BOTH.equals(pref))
                && !report.getContactPhone().isEmpty();
        boolean canEmail = (Constants.CONTACT_EMAIL.equals(pref) || Constants.CONTACT_BOTH.equals(pref))
                && !report.getContactEmail().isEmpty();

        binding.btnCallPoster.setVisibility(canCall ? View.VISIBLE : View.GONE);
        binding.btnEmailPoster.setVisibility(canEmail ? View.VISIBLE : View.GONE);
        binding.tvNoContactShared.setVisibility((!canCall && !canEmail) ? View.VISIBLE : View.GONE);

        // Owner controls
        if (isOwner()) {
            binding.layoutOwnerActions.setVisibility(View.VISIBLE);
            binding.btnToggleResolved.setText(
                    report.isResolved() ? R.string.btn_reopen_report : R.string.btn_mark_resolved);
        } else {
            binding.layoutOwnerActions.setVisibility(View.GONE);
        }
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_report_title)
                .setMessage(R.string.delete_report_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.btn_delete, (dialog, which) ->
                        reportRepository.deleteReport(currentReport, new ReportRepository.SimpleCallback() {
                            @Override
                            public void onSuccess() {
                                Toast.makeText(ItemDetailsActivity.this,
                                        R.string.report_deleted, Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                Snackbar.make(binding.detailsCoordinator, message, Snackbar.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }

    private void showNotFound() {
        binding.progressDetails.setVisibility(View.GONE);
        binding.scrollDetails.setVisibility(View.GONE);
        binding.layoutNotFound.setVisibility(View.VISIBLE);
    }

    private boolean isOwner() {
        String currentUid = authRepository.getCurrentUserId();
        return currentReport != null && !currentUid.isEmpty()
                && currentUid.equals(currentReport.getUserId());
    }

    private void loadCurrentUserName() {
        String uid = authRepository.getCurrentUserId();
        if (uid.isEmpty()) {
            return;
        }
        userRepository.getUserProfileOnce(uid, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(UserModel user) {
                if (!user.getFullName().isEmpty()) {
                    currentUserName = user.getFullName();
                }
            }

            @Override
            public void onError(String message) {
                // Keep default.
            }
        });
    }

    private void submitComment() {
        if (isPostingComment) {
            return;
        }
        String uid = authRepository.getCurrentUserId();
        if (uid.isEmpty()) {
            Snackbar.make(binding.detailsCoordinator, "Please sign in to post a comment.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        String text = binding.etCommentInput.getText() != null
                ? binding.etCommentInput.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }
        isPostingComment = true;
        binding.btnPostComment.setEnabled(false);

        commentRepository.addComment(reportId, uid, currentUserName, text,
                new CommentRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        isPostingComment = false;
                        binding.btnPostComment.setEnabled(true);
                        binding.etCommentInput.setText("");
                    }

                    @Override
                    public void onError(String message) {
                        isPostingComment = false;
                        binding.btnPostComment.setEnabled(true);
                        Snackbar.make(binding.detailsCoordinator, message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    private void confirmDeleteComment(CommentModel comment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_comment_title)
                .setMessage(R.string.delete_comment_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.btn_delete, (dialog, which) ->
                        commentRepository.deleteComment(reportId, comment.getCommentId(),
                                new CommentRepository.SimpleCallback() {
                                    @Override
                                    public void onSuccess() {
                                        Snackbar.make(binding.detailsCoordinator,
                                                R.string.comment_deleted, Snackbar.LENGTH_SHORT).show();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        Snackbar.make(binding.detailsCoordinator, message, Snackbar.LENGTH_LONG).show();
                                    }
                                }))
                .show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!reportId.isEmpty()) {
            binding.progressDetails.setVisibility(View.VISIBLE);
            reportListener = reportRepository.observeReportById(reportId,
                    new ReportRepository.SingleReportCallback() {
                        @Override
                        public void onSuccess(ReportModel report) {
                            bindReport(report);
                        }

                        @Override
                        public void onNotFound() {
                            showNotFound();
                        }

                        @Override
                        public void onError(String message) {
                            binding.progressDetails.setVisibility(View.GONE);
                            Snackbar.make(binding.detailsCoordinator, message, Snackbar.LENGTH_LONG).show();
                        }
                    });

            commentsListener = commentRepository.observeComments(reportId,
                    new CommentRepository.CommentListCallback() {
                        @Override
                        public void onSuccess(List<CommentModel> comments) {
                            commentAdapter.submitList(comments);
                            binding.tvCommentCount.setText(String.valueOf(comments.size()));
                            binding.tvNoComments.setVisibility(
                                    comments.isEmpty() ? View.VISIBLE : View.GONE);
                        }

                        @Override
                        public void onError(String message) {
                            // Keep empty state quiet if rules aren't updated yet.
                        }
                    });
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (reportListener != null) {
            reportRepository.detachReportListener(reportId, reportListener);
            reportListener = null;
        }
        if (commentsListener != null) {
            commentRepository.detachListener(reportId, commentsListener);
            commentsListener = null;
        }
    }
}
