package com.campusfind.app.models;

/**
 * Public-safe subset of a user profile stored at /publicUsers/{userId}.
 * Intentionally excludes email and phone number to protect student privacy.
 */
public class PublicUserModel {
    private String userId;
    private String fullName;
    private String university;
    private String profileImageUrl;

    /** Required empty constructor for Firebase Realtime Database deserialization. */
    public PublicUserModel() {
    }

    public PublicUserModel(String userId, String fullName, String university, String profileImageUrl) {
        this.userId = userId;
        this.fullName = fullName;
        this.university = university;
        this.profileImageUrl = profileImageUrl;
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

    public String getProfileImageUrl() {
        return profileImageUrl != null ? profileImageUrl : "";
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }
}
