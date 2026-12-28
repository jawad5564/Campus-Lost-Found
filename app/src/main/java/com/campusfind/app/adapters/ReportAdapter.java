package com.campusfind.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.models.ReportModel;
import com.campusfind.app.utils.DateUtils;
import com.campusfind.app.utils.ImageUtils;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * RecyclerView adapter displaying Lost & Found report cards across Home, Explore,
 * and My Reports screens. Optionally reveals an owner action menu button.
 */
public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {

    public interface OnReportClickListener {
        void onReportClick(ReportModel report);
    }

    public interface OnReportMenuClickListener {
        void onMenuClick(View anchor, ReportModel report);
    }

    private final List<ReportModel> items = new ArrayList<>();
    private final OnReportClickListener clickListener;
    private final OnReportMenuClickListener menuListener;
    private final boolean showMenuButton;

    public ReportAdapter(OnReportClickListener clickListener) {
        this(clickListener, null, false);
    }

    public ReportAdapter(OnReportClickListener clickListener,
                         OnReportMenuClickListener menuListener,
                         boolean showMenuButton) {
        this.clickListener = clickListener;
        this.menuListener = menuListener;
        this.showMenuButton = showMenuButton;
    }

    public void submitList(List<ReportModel> newList) {
        List<ReportModel> safeNew = newList != null ? new ArrayList<>(newList) : new ArrayList<>();
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return items.size();
            }

            @Override
            public int getNewListSize() {
                return safeNew.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return items.get(oldPos).getReportId().equals(safeNew.get(newPos).getReportId());
            }

            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                ReportModel a = items.get(oldPos);
                ReportModel b = safeNew.get(newPos);
                return a.getUpdatedAt() == b.getUpdatedAt()
                        && Objects.equals(a.getStatus(), b.getStatus())
                        && Objects.equals(a.getTitle(), b.getTitle())
                        && Objects.equals(a.getLocation(), b.getLocation())
                        && Objects.equals(a.getCategory(), b.getCategory())
                        && Objects.equals(a.getReportType(), b.getReportType())
                        && Objects.equals(a.getImageData(), b.getImageData())
                        && Objects.equals(a.getImageUrl(), b.getImageUrl());
            }
        });
        items.clear();
        items.addAll(safeNew);
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report_card, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        holder.bind(items.get(position), clickListener, menuListener, showMenuButton);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        final ShapeableImageView ivThumb;
        final TextView tvTypeBadge;
        final TextView tvStatusBadge;
        final TextView tvTitle;
        final TextView tvCategory;
        final TextView tvLocation;
        final TextView tvDate;
        final ImageButton btnMore;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivReportThumb);
            tvTypeBadge = itemView.findViewById(R.id.tvTypeBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvTitle = itemView.findViewById(R.id.tvReportTitle);
            tvCategory = itemView.findViewById(R.id.tvReportCategory);
            tvLocation = itemView.findViewById(R.id.tvReportLocation);
            tvDate = itemView.findViewById(R.id.tvReportDate);
            btnMore = itemView.findViewById(R.id.btnReportMore);
        }

        void bind(ReportModel report,
                  OnReportClickListener clickListener,
                  OnReportMenuClickListener menuListener,
                  boolean showMenuButton) {

            tvTitle.setText(report.getTitle());
            tvCategory.setText(report.getCategory());
            tvLocation.setText(report.getLocation());
            tvDate.setText(DateUtils.formatDate(report.getEventDate()));

            // Lost / Found badge styling
            if (report.isLost()) {
                tvTypeBadge.setText(R.string.type_lost);
                tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_lost);
                tvTypeBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.lost_color));
            } else {
                tvTypeBadge.setText(R.string.type_found);
                tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_found);
                tvTypeBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.found_color));
            }

            // Active / Resolved badge styling
            if (report.isResolved()) {
                tvStatusBadge.setText(R.string.status_resolved);
                tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_resolved);
                tvStatusBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.resolved_color));
                tvStatusBadge.setVisibility(View.VISIBLE);
            } else {
                tvStatusBadge.setText(R.string.status_active);
                tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_neutral);
                tvStatusBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
                tvStatusBadge.setVisibility(View.VISIBLE);
            }

            // Remote image via Glide with clean placeholder fallback
            String imageSource = ImageUtils.getReportImageSource(
                    report.getImageData(), report.getImageUrl());
            if (!imageSource.isEmpty()) {
                ivThumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                Glide.with(ivThumb.getContext())
                        .load(imageSource)
                        .centerCrop()
                        .placeholder(R.drawable.ic_image_placeholder)
                        .error(R.drawable.ic_image_placeholder)
                        .into(ivThumb);
            } else {
                Glide.with(ivThumb.getContext()).clear(ivThumb);
                ivThumb.setImageResource(R.drawable.ic_image_placeholder);
                ivThumb.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
            }

            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onReportClick(report);
                }
            });

            if (showMenuButton && menuListener != null) {
                btnMore.setVisibility(View.VISIBLE);
                btnMore.setOnClickListener(v -> menuListener.onMenuClick(v, report));
            } else {
                btnMore.setVisibility(View.GONE);
            }
        }
    }
}
