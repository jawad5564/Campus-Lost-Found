package com.campusfind.app.adapters;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.campusfind.app.R;
import com.campusfind.app.models.ChatThreadModel;
import com.campusfind.app.utils.DateUtils;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying conversation previews in the Messages inbox.
 */
public class ChatThreadAdapter extends RecyclerView.Adapter<ChatThreadAdapter.ThreadViewHolder> {

    public interface OnThreadClickListener {
        void onThreadClick(ChatThreadModel thread);
    }

    private final List<ChatThreadModel> items = new ArrayList<>();
    private final OnThreadClickListener listener;

    public ChatThreadAdapter(OnThreadClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<ChatThreadModel> newList) {
        items.clear();
        if (newList != null) {
            items.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ThreadViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_thread, parent, false);
        return new ThreadViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ThreadViewHolder holder, int position) {
        ChatThreadModel thread = items.get(position);
        holder.tvName.setText(thread.getOtherUserName());
        holder.tvTime.setText(DateUtils.formatRelative(thread.getLastTimestamp()));
        holder.tvLastMsg.setText(thread.getLastMessage());
        holder.tvLastMsg.setTypeface(null, thread.isUnread() ? Typeface.BOLD : Typeface.NORMAL);
        holder.viewUnreadDot.setVisibility(thread.isUnread() ? View.VISIBLE : View.GONE);

        if (!thread.getReportTitle().isEmpty()) {
            holder.tvReportTitle.setVisibility(View.VISIBLE);
            holder.tvReportTitle.setText(holder.itemView.getContext()
                    .getString(R.string.chat_about_format, thread.getReportTitle()));
        } else {
            holder.tvReportTitle.setVisibility(View.GONE);
        }

        if (!thread.getOtherUserAvatar().isEmpty()) {
            Glide.with(holder.ivAvatar.getContext())
                    .load(thread.getOtherUserAvatar())
                    .centerCrop()
                    .placeholder(R.drawable.ic_person_placeholder)
                    .into(holder.ivAvatar);
        } else {
            Glide.with(holder.ivAvatar.getContext()).clear(holder.ivAvatar);
            holder.ivAvatar.setImageResource(R.drawable.ic_person_placeholder);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onThreadClick(thread);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ThreadViewHolder extends RecyclerView.ViewHolder {
        final ShapeableImageView ivAvatar;
        final TextView tvName;
        final TextView tvTime;
        final TextView tvReportTitle;
        final TextView tvLastMsg;
        final View viewUnreadDot;

        ThreadViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivThreadAvatar);
            tvName = itemView.findViewById(R.id.tvThreadName);
            tvTime = itemView.findViewById(R.id.tvThreadTime);
            tvReportTitle = itemView.findViewById(R.id.tvThreadReportTitle);
            tvLastMsg = itemView.findViewById(R.id.tvThreadLastMsg);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }
    }
}
