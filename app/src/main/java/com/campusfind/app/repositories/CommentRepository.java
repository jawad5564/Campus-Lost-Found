package com.campusfind.app.repositories;

import android.content.Context;

import androidx.annotation.NonNull;

import com.campusfind.app.models.CommentModel;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Manages live comments stored at /comments/{reportId}/{commentId}.
 */
public class CommentRepository {

    public interface CommentListCallback {
        void onSuccess(List<CommentModel> comments);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private final Context appContext;
    private final DatabaseReference commentsRef;

    public CommentRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.commentsRef = FirebaseUtils.isFirebaseConfigured(appContext)
                ? FirebaseDatabase.getInstance().getReference(Constants.NODE_COMMENTS)
                : null;
    }

    public ValueEventListener observeComments(String reportId, CommentListCallback callback) {
        if (commentsRef == null || reportId == null || reportId.isEmpty()) {
            callback.onError("Firebase is not configured yet.");
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<CommentModel> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CommentModel model = child.getValue(CommentModel.class);
                    if (model != null) {
                        if (model.getCommentId().isEmpty() && child.getKey() != null) {
                            model.setCommentId(child.getKey());
                        }
                        list.add(model);
                    }
                }
                // Oldest first so conversation reads naturally top to bottom.
                Collections.sort(list, (a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        commentsRef.child(reportId).orderByChild("createdAt").addValueEventListener(listener);
        return listener;
    }

    public void detachListener(String reportId, ValueEventListener listener) {
        if (commentsRef != null && reportId != null && !reportId.isEmpty() && listener != null) {
            commentsRef.child(reportId).removeEventListener(listener);
        }
    }

    public void addComment(String reportId, String userId, String authorName,
                           String text, SimpleCallback callback) {
        if (commentsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please check your network and try again.");
            return;
        }
        String commentId = commentsRef.child(reportId).push().getKey();
        if (commentId == null || commentId.isEmpty()) {
            callback.onError("Could not generate comment ID.");
            return;
        }
        String safeName = (authorName == null || authorName.trim().isEmpty())
                ? "Campus Student" : authorName.trim();
        CommentModel comment = new CommentModel(
                commentId,
                reportId,
                userId,
                safeName,
                text.trim(),
                System.currentTimeMillis()
        );
        commentsRef.child(reportId).child(commentId)
                .setValue(comment)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not post comment."
                ));
    }

    public void deleteComment(String reportId, String commentId, SimpleCallback callback) {
        if (commentsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        commentsRef.child(reportId).child(commentId)
                .removeValue()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not delete comment."
                ));
    }
}
