package com.campusfind.app.models;

/**
 * Private user profile stored at /users/{userId}.
 * Readable and writable ONLY by the owning authenticated user.
 */
public class UserModel {
    private String userId;
    private String fullName;
    private String university;
    private String email;
    private String phone;
    private String profileImageUrl;
    private long createdAt;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public UserModel() {
    }

    public UserModel(String userId, String fullName, String university,
                     String email, String phone, String profileImageUrl, long createdAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.university = university;
        this.email = email;
        this.phone = phone;
        this.profileImageUrl = profileImageUrl;
        this.createdAt = createdAt;
    }

    public String getUserId() {
        return userId != null ? userId : "";
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName != null ? fullName : "";
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUniversity() {
        return university != null ? university : "";
    }

    public void setUniversity(String university) {
        this.university = university;
    }

    public String getEmail() {
        return email != null ? email : "";
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone != null ? phone : "";
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getProfileImageUrl() {
        return profileImageUrl != null ? profileImageUrl : "";
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
