package com.campusfind.app.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.campusfind.app.R;
import com.campusfind.app.models.CommentModel;
import com.campusfind.app.utils.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying live comments under a Lost/Found report.
 * Only the comment author sees the delete button.
 */
public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    public interface OnDeleteCommentListener {
        void onDeleteComment(CommentModel comment);
    }

    private final List<CommentModel> items = new ArrayList<>();
    private final String currentUserId;
    private final OnDeleteCommentListener deleteListener;

    public CommentAdapter(String currentUserId, OnDeleteCommentListener deleteListener) {
        this.currentUserId = currentUserId != null ? currentUserId : "";
        this.deleteListener = deleteListener;
    }

    public void submitList(List<CommentModel> newList) {
        items.clear();
        if (newList != null) {
            items.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_comment, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        CommentModel comment = items.get(position);
        holder.tvAuthor.setText(comment.getAuthorName());
        holder.tvTime.setText(DateUtils.formatRelative(comment.getCreatedAt()));
        holder.tvText.setText(comment.getText());

        boolean isAuthor = !currentUserId.isEmpty() && currentUserId.equals(comment.getUserId());
        holder.btnDelete.setVisibility(isAuthor ? View.VISIBLE : View.GONE);
        holder.btnDelete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDeleteComment(comment);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAuthor;
        final TextView tvTime;
        final TextView tvText;
        final ImageButton btnDelete;

        CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvAuthor = itemView.findViewById(R.id.tvCommentAuthor);
            tvTime = itemView.findViewById(R.id.tvCommentTime);
            tvText = itemView.findViewById(R.id.tvCommentText);
            btnDelete = itemView.findViewById(R.id.btnDeleteComment);
        }
    }
}
