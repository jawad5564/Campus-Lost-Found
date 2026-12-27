package com.campusfind.app.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Date formatting utilities for reports and user profiles.
 */
public final class DateUtils {

    private static final long MINUTE_MS = 60_000L;
    private static final long HOUR_MS = 60L * MINUTE_MS;
    private static final long DAY_MS = 24L * HOUR_MS;

    private DateUtils() {
    }

    public static String formatDate(long epochMillis) {
        if (epochMillis <= 0) {
            return "Unknown date";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        return sdf.format(new Date(epochMillis));
    }

    public static String formatDateTime(long epochMillis) {
        if (epochMillis <= 0) {
            return "Unknown";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        return sdf.format(new Date(epochMillis));
    }

    public static String formatRelative(long epochMillis) {
        if (epochMillis <= 0) {
            return "";
        }
        long diff = System.currentTimeMillis() - epochMillis;
        if (diff < MINUTE_MS) {
            return "Just now";
        } else if (diff < HOUR_MS) {
            return (diff / MINUTE_MS) + "m ago";
        } else if (diff < DAY_MS) {
            return (diff / HOUR_MS) + "h ago";
        } else if (diff < 7L * DAY_MS) {
            return (diff / DAY_MS) + "d ago";
        }
        return formatDate(epochMillis);
    }
}
