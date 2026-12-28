package com.campusfind.app.models;

/**
 * Single direct message inside /chats/{chatId}/messages/{messageId}.
 */
public class ChatMessageModel {
    private String messageId;
    private String senderId;
    private String senderName;
    private String text;
    private long createdAt;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public ChatMessageModel() {
    }

    public ChatMessageModel(String messageId, String senderId, String senderName,
                            String text, long createdAt) {
        this.messageId = messageId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String getMessageId() {
        return messageId != null ? messageId : "";
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getSenderId() {
        return senderId != null ? senderId : "";
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName != null ? senderName : "Campus Student";
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getText() {
        return text != null ? text : "";
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
