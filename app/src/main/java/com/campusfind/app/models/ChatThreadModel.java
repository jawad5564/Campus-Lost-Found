package com.campusfind.app.models;

/**
 * Inbox summary row stored per user at /userChats/{userId}/{chatId}.
 */
public class ChatThreadModel {
    private String chatId;
    private String otherUserId;
    private String otherUserName;
    private String otherUserAvatar;
    private String reportId;
    private String reportTitle;
    private String lastMessage;
    private long lastTimestamp;
    private boolean unread;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public ChatThreadModel() {
    }

    public ChatThreadModel(String chatId, String otherUserId, String otherUserName,
                           String otherUserAvatar, String reportId, String reportTitle,
                           String lastMessage, long lastTimestamp, boolean unread) {
        this.chatId = chatId;
        this.otherUserId = otherUserId;
        this.otherUserName = otherUserName;
        this.otherUserAvatar = otherUserAvatar;
        this.reportId = reportId;
        this.reportTitle = reportTitle;
        this.lastMessage = lastMessage;
        this.lastTimestamp = lastTimestamp;
        this.unread = unread;
    }

    public String getChatId() {
        return chatId != null ? chatId : "";
    }

    public void setChatId(String chatId) {
        this.chatId = chatId;
    }

    public String getOtherUserId() {
        return otherUserId != null ? otherUserId : "";
    }

    public void setOtherUserId(String otherUserId) {
        this.otherUserId = otherUserId;
    }

    public String getOtherUserName() {
        return otherUserName != null ? otherUserName : "Campus Student";
    }

    public void setOtherUserName(String otherUserName) {
        this.otherUserName = otherUserName;
    }

    public String getOtherUserAvatar() {
        return otherUserAvatar != null ? otherUserAvatar : "";
    }

    public void setOtherUserAvatar(String otherUserAvatar) {
        this.otherUserAvatar = otherUserAvatar;
    }

    public String getReportId() {
        return reportId != null ? reportId : "";
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getReportTitle() {
        return reportTitle != null ? reportTitle : "";
    }

    public void setReportTitle(String reportTitle) {
        this.reportTitle = reportTitle;
    }

    public String getLastMessage() {
        return lastMessage != null ? lastMessage : "";
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public long getLastTimestamp() {
        return lastTimestamp;
    }

    public void setLastTimestamp(long lastTimestamp) {
        this.lastTimestamp = lastTimestamp;
    }

    public boolean isUnread() {
        return unread;
    }

    public void setUnread(boolean unread) {
        this.unread = unread;
    }
}
