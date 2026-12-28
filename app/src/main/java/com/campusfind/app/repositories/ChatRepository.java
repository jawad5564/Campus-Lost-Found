package com.campusfind.app.repositories;

import android.content.Context;

import androidx.annotation.NonNull;

import com.campusfind.app.models.ChatMessageModel;
import com.campusfind.app.models.ChatThreadModel;
import com.campusfind.app.utils.Constants;
import com.campusfind.app.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles 1-to-1 in-app direct messaging and inbox previews in Firebase Realtime Database.
 * Keeps messages private to participants only via /chats/{chatId}/participants rules.
 */
public class ChatRepository {

    public interface MessageListCallback {
        void onSuccess(List<ChatMessageModel> messages);
        void onError(String message);
    }

    public interface ThreadListCallback {
        void onSuccess(List<ChatThreadModel> threads);
        void onError(String message);
    }

    public interface UnreadCallback {
        void onUnreadCount(int count);
    }

    public interface SimpleCallback {
        void onSuccess();
        void onError(String message);
    }

    private final Context appContext;
    private final DatabaseReference rootRef;
    private final DatabaseReference chatsRef;
    private final DatabaseReference userChatsRef;

    public ChatRepository(Context context) {
        this.appContext = context.getApplicationContext();
        if (FirebaseUtils.isFirebaseConfigured(appContext)) {
            FirebaseDatabase db = FirebaseDatabase.getInstance();
            this.rootRef = db.getReference();
            this.chatsRef = db.getReference(Constants.NODE_CHATS);
            this.userChatsRef = db.getReference(Constants.NODE_USER_CHATS);
        } else {
            this.rootRef = null;
            this.chatsRef = null;
            this.userChatsRef = null;
        }
    }

    /** Deterministic chat thread ID scoped to two users and a report. */
    public static String buildChatId(String uidA, String uidB, String reportId) {
        String first = uidA.compareTo(uidB) < 0 ? uidA : uidB;
        String second = uidA.compareTo(uidB) < 0 ? uidB : uidA;
        String safeReport = (reportId == null || reportId.trim().isEmpty()) ? "general" : reportId.trim();
        return first + "_" + second + "_" + safeReport;
    }

    public ValueEventListener observeMessages(String chatId, MessageListCallback callback) {
        if (chatsRef == null || chatId == null || chatId.isEmpty()) {
            callback.onError("Firebase is not configured yet.");
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatMessageModel> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatMessageModel msg = child.getValue(ChatMessageModel.class);
                    if (msg != null) {
                        if (msg.getMessageId().isEmpty() && child.getKey() != null) {
                            msg.setMessageId(child.getKey());
                        }
                        list.add(msg);
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        chatsRef.child(chatId).child("messages").orderByChild("createdAt")
                .addValueEventListener(listener);
        return listener;
    }

    public void detachMessagesListener(String chatId, ValueEventListener listener) {
        if (chatsRef != null && chatId != null && !chatId.isEmpty() && listener != null) {
            chatsRef.child(chatId).child("messages").removeEventListener(listener);
        }
    }

    public ValueEventListener observeUserThreads(String userId, ThreadListCallback callback) {
        if (userChatsRef == null || userId == null || userId.isEmpty()) {
            callback.onError("Firebase is not configured yet.");
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatThreadModel> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatThreadModel thread = child.getValue(ChatThreadModel.class);
                    if (thread != null) {
                        if (thread.getChatId().isEmpty() && child.getKey() != null) {
                            thread.setChatId(child.getKey());
                        }
                        list.add(thread);
                    }
                }
                // Newest conversations first
                Collections.sort(list, (a, b) -> Long.compare(b.getLastTimestamp(), a.getLastTimestamp()));
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        };
        userChatsRef.child(userId).orderByChild("lastTimestamp").addValueEventListener(listener);
        return listener;
    }

    public ValueEventListener observeUnreadCount(String userId, UnreadCallback callback) {
        if (userChatsRef == null || userId == null || userId.isEmpty()) {
            return null;
        }
        ValueEventListener listener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int count = 0;
                for (DataSnapshot child : snapshot.getChildren()) {
                    Boolean unread = child.child("unread").getValue(Boolean.class);
                    if (Boolean.TRUE.equals(unread)) {
                        count++;
                    }
                }
                callback.onUnreadCount(count);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // Keep quiet on badge errors.
            }
        };
        userChatsRef.child(userId).addValueEventListener(listener);
        return listener;
    }

    public void detachUserThreadsListener(String userId, ValueEventListener listener) {
        if (userChatsRef != null && userId != null && !userId.isEmpty() && listener != null) {
            userChatsRef.child(userId).removeEventListener(listener);
        }
    }

    /**
     * Atomically creates participants (if first message), appends the message, and
     * updates both users' inbox previews.
     */
    public void sendMessage(String chatId,
                            String senderId,
                            String senderName,
                            String senderAvatar,
                            String recipientId,
                            String recipientName,
                            String recipientAvatar,
                            String reportId,
                            String reportTitle,
                            String text,
                            SimpleCallback callback) {
        if (rootRef == null || chatsRef == null) {
            callback.onError("Firebase is not configured yet.");
            return;
        }
        if (!FirebaseUtils.isNetworkAvailable(appContext)) {
            callback.onError("No internet connection. Please check your network and try again.");
            return;
        }
        String messageId = chatsRef.child(chatId).child("messages").push().getKey();
        if (messageId == null || messageId.isEmpty()) {
            callback.onError("Could not send message.");
            return;
        }

        long now = System.currentTimeMillis();
        String trimmed = text.trim();
        String safeSenderName = (senderName == null || senderName.trim().isEmpty())
                ? "Campus Student" : senderName.trim();
        String safeRecipientName = (recipientName == null || recipientName.trim().isEmpty())
                ? "Campus Student" : recipientName.trim();
        String safeSenderAvatar = senderAvatar != null ? senderAvatar : "";
        String safeRecipientAvatar = recipientAvatar != null ? recipientAvatar : "";
        String safeReportId = reportId != null ? reportId : "";
        String safeReportTitle = reportTitle != null ? reportTitle : "";

        ChatMessageModel message = new ChatMessageModel(
                messageId, senderId, safeSenderName, trimmed, now
        );

        ChatThreadModel senderThread = new ChatThreadModel(
                chatId, recipientId, safeRecipientName, safeRecipientAvatar,
                safeReportId, safeReportTitle, trimmed, now, false
        );

        ChatThreadModel recipientThread = new ChatThreadModel(
                chatId, senderId, safeSenderName, safeSenderAvatar,
                safeReportId, safeReportTitle, trimmed, now, true
        );

        Map<String, Object> updates = new HashMap<>();
        updates.put(Constants.NODE_CHATS + "/" + chatId + "/participants/" + senderId, true);
        updates.put(Constants.NODE_CHATS + "/" + chatId + "/participants/" + recipientId, true);
        updates.put(Constants.NODE_CHATS + "/" + chatId + "/messages/" + messageId, message);
        updates.put(Constants.NODE_USER_CHATS + "/" + senderId + "/" + chatId, senderThread);
        updates.put(Constants.NODE_USER_CHATS + "/" + recipientId + "/" + chatId, recipientThread);

        rootRef.updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(
                        e.getMessage() != null ? e.getMessage() : "Could not send message."
                ));
    }

    public void markThreadRead(String userId, String chatId) {
        if (userChatsRef != null && !userId.isEmpty() && !chatId.isEmpty()) {
            userChatsRef.child(userId).child(chatId).child("unread").setValue(false);
        }
    }
}
