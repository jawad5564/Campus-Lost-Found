package com.campusfind.app.utils;

/**
 * Shared constants for Firebase database nodes, report enums, categories, and Intent extras.
 */
public final class Constants {

    private Constants() {
    }

    // Firebase Realtime Database nodes
    public static final String NODE_USERS = "users";
    public static final String NODE_PUBLIC_USERS = "publicUsers";
    public static final String NODE_REPORTS = "reports";
    public static final String NODE_COMMENTS = "comments";
    public static final String NODE_CHATS = "chats";
    public static final String NODE_USER_CHATS = "userChats";

    // Firebase Storage folders
    public static final String STORAGE_REPORT_IMAGES = "report_images";
    public static final String STORAGE_PROFILE_IMAGES = "profile_images";

    // Report types
    public static final String TYPE_LOST = "LOST";
    public static final String TYPE_FOUND = "FOUND";

    // Report statuses
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_RESOLVED = "RESOLVED";

    // Contact preferences
    public static final String CONTACT_NONE = "NONE";
    public static final String CONTACT_PHONE = "PHONE";
    public static final String CONTACT_EMAIL = "EMAIL";
    public static final String CONTACT_BOTH = "BOTH";

    // Categories (must match database.rules.json allowlist)
    public static final String[] CATEGORIES = new String[]{
            "Electronics",
            "ID Cards",
            "Bags",
            "Books",
            "Keys",
            "Wallets",
            "Clothing",
            "Others"
    };

    public static final String FILTER_ALL = "ALL";

    // Intent extra keys
    public static final String EXTRA_REPORT_ID = "extra_report_id";
    public static final String EXTRA_REPORT_TITLE = "extra_report_title";
    public static final String EXTRA_CATEGORY_FILTER = "extra_category_filter";
    public static final String EXTRA_SEARCH_QUERY = "extra_search_query";
    public static final String EXTRA_NAV_TAB = "extra_nav_tab";
    public static final String EXTRA_CHAT_ID = "extra_chat_id";
    public static final String EXTRA_OTHER_USER_ID = "extra_other_user_id";
    public static final String EXTRA_OTHER_USER_NAME = "extra_other_user_name";
    public static final String EXTRA_OTHER_USER_AVATAR = "extra_other_user_avatar";

    // Home recent items limit
    public static final int HOME_RECENT_LIMIT = 10;
}
