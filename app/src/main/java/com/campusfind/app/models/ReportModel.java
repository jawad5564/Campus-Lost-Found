package com.campusfind.app.models;

/**
 * Lost or Found item report stored at /reports/{reportId}.
 * Contact phone and email are only stored when the poster explicitly opts in
 * via {@code contactPreference}.
 */
public class ReportModel {
    private String reportId;
    private String userId;
    private String posterName;
    private String title;
    private String description;
    private String category;
    private String reportType;        // "LOST" or "FOUND"
    private String location;
    private long eventDate;           // Epoch millis when lost or found
    private String imageUrl;          // Firebase Storage download URL (or "")
    private String status;            // "ACTIVE" or "RESOLVED"
    private String contactPreference; // "NONE", "PHONE", "EMAIL", "BOTH"
    private String contactPhone;      // "" unless preference is PHONE or BOTH
    private String contactEmail;      // "" unless preference is EMAIL or BOTH
    private long createdAt;
    private long updatedAt;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public ReportModel() {
    }

    public ReportModel(String reportId, String userId, String posterName,
                       String title, String description, String category,
                       String reportType, String location, long eventDate,
                       String imageUrl, String status, String contactPreference,
                       String contactPhone, String contactEmail,
                       long createdAt, long updatedAt) {
        this.reportId = reportId;
        this.userId = userId;
        this.posterName = posterName;
        this.title = title;
        this.description = description;
        this.category = category;
        this.reportType = reportType;
        this.location = location;
        this.eventDate = eventDate;
        this.imageUrl = imageUrl;
        this.status = status;
        this.contactPreference = contactPreference;
        this.contactPhone = contactPhone;
        this.contactEmail = contactEmail;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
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

    public String getPosterName() {
        return posterName != null ? posterName : "Campus Student";
    }

    public void setPosterName(String posterName) {
        this.posterName = posterName;
    }

    public String getTitle() {
        return title != null ? title : "";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category != null ? category : "Others";
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getReportType() {
        return reportType != null ? reportType : "LOST";
    }

    public void setReportType(String reportType) {
        this.reportType = reportType;
    }

    public String getLocation() {
        return location != null ? location : "";
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public long getEventDate() {
        return eventDate;
    }

    public void setEventDate(long eventDate) {
        this.eventDate = eventDate;
    }

    public String getImageUrl() {
        return imageUrl != null ? imageUrl : "";
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getStatus() {
        return status != null ? status : "ACTIVE";
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getContactPreference() {
        return contactPreference != null ? contactPreference : "NONE";
    }

    public void setContactPreference(String contactPreference) {
        this.contactPreference = contactPreference;
    }

    public String getContactPhone() {
        return contactPhone != null ? contactPhone : "";
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getContactEmail() {
        return contactEmail != null ? contactEmail : "";
    }

    public void setContactEmail(String contactEmail) {
        this.contactEmail = contactEmail;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isLost() {
        return "LOST".equalsIgnoreCase(reportType);
    }

    public boolean isResolved() {
        return "RESOLVED".equalsIgnoreCase(status);
    }
}
