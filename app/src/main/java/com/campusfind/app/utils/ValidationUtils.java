package com.campusfind.app.utils;

import android.util.Patterns;

/**
 * Pure Java input validation helpers returning human-readable error strings,
 * or {@code null} when the input is valid.
 */
public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static String validateFullName(String name) {
        String trimmed = safeTrim(name);
        if (trimmed.isEmpty()) {
            return "Full name is required.";
        }
        if (trimmed.length() < 2) {
            return "Name must be at least 2 characters.";
        }
        if (trimmed.length() > 100) {
            return "Name cannot exceed 100 characters.";
        }
        return null;
    }

    public static String validateUniversity(String university) {
        String trimmed = safeTrim(university);
        if (trimmed.isEmpty()) {
            return "University name is required.";
        }
        if (trimmed.length() < 2) {
            return "Enter a valid university name.";
        }
        if (trimmed.length() > 120) {
            return "University name cannot exceed 120 characters.";
        }
        return null;
    }

    public static String validateEmail(String email) {
        String trimmed = safeTrim(email);
        if (trimmed.isEmpty()) {
            return "Email address is required.";
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            return "Enter a valid email address.";
        }
        if (trimmed.length() > 150) {
            return "Email address is too long.";
        }
        return null;
    }

    public static String validatePhone(String phone, boolean required) {
        String trimmed = safeTrim(phone);
        if (trimmed.isEmpty()) {
            return required ? "Phone number is required." : null;
        }
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (digits.length() < 7 || digits.length() > 15 || trimmed.length() > 25) {
            return "Enter a valid phone number (7–15 digits).";
        }
        return null;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return "Password is required.";
        }
        if (password.length() < 6) {
            return "Password must be at least 6 characters.";
        }
        return null;
    }

    public static String validateConfirmPassword(String password, String confirmPassword) {
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Please confirm your password.";
        }
        if (!confirmPassword.equals(password)) {
            return "Passwords do not match.";
        }
        return null;
    }

    public static String validateReportTitle(String title) {
        String trimmed = safeTrim(title);
        if (trimmed.isEmpty()) {
            return "Item title is required.";
        }
        if (trimmed.length() < 3) {
            return "Title must be at least 3 characters.";
        }
        if (trimmed.length() > 100) {
            return "Title cannot exceed 100 characters.";
        }
        return null;
    }

    public static String validateReportDescription(String description) {
        String trimmed = safeTrim(description);
        if (trimmed.isEmpty()) {
            return "Description is required.";
        }
        if (trimmed.length() < 10) {
            return "Please provide at least 10 characters of detail.";
        }
        if (trimmed.length() > 1500) {
            return "Description cannot exceed 1500 characters.";
        }
        return null;
    }

    public static String validateLocation(String location) {
        String trimmed = safeTrim(location);
        if (trimmed.isEmpty()) {
            return "Campus location is required.";
        }
        if (trimmed.length() < 2) {
            return "Enter a clearer campus location.";
        }
        if (trimmed.length() > 150) {
            return "Location cannot exceed 150 characters.";
        }
        return null;
    }

    public static String validateCategory(String category) {
        String trimmed = safeTrim(category);
        for (String allowed : Constants.CATEGORIES) {
            if (allowed.equals(trimmed)) {
                return null;
            }
        }
        return "Please select a valid category.";
    }

    public static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
