package com.campusfind.app.models;

/**
 * Comment posted under a Lost/Found report at /comments/{reportId}/{commentId}.
 */
public class CommentModel {
    private String commentId;
    private String reportId;
    private String userId;
    private String authorName;
    private String text;
    private long createdAt;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public CommentModel() {
    }

    public CommentModel(String commentId, String reportId, String userId,
                        String authorName, String text, long createdAt) {
        this.commentId = commentId;
        this.reportId = reportId;
        this.userId = userId;
        this.authorName = authorName;
        this.text = text;
        this.createdAt = createdAt;
    }

    public String getCommentId() {
        return commentId != null ? commentId : "";
    }

    public void setCommentId(String commentId) {
        this.commentId = commentId;
    }

    public String getReportId() {
        return reportId != null ? reportId : "";
    }

    public void setReportId(String reportId) {
        this.reportId = reportId;
    }

    public String getUserId() {
        return userId != null ? userId : "";
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getAuthorName() {
        return authorName != null ? authorName : "Campus Student";
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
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
