package com.campusfind.app.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.campusfind.app.R;
import com.campusfind.app.models.ReportModel;

/**
 * Safe implicit Intent launchers (ACTION_DIAL, ACTION_SEND, ACTION_VIEW, email).
 * Always verifies that an app can handle the Intent to prevent crashes.
 */
public final class IntentUtils {

    private IntentUtils() {
    }

    public static void dialPhone(Context context, String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            Toast.makeText(context, R.string.no_contact_shared, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + phoneNumber.trim()));
        launchSafely(context, intent);
    }

    public static void sendEmail(Context context, String email, String subject) {
        if (email == null || email.trim().isEmpty()) {
            Toast.makeText(context, R.string.no_contact_shared, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SENDTO);
        intent.setData(Uri.parse("mailto:" + email.trim()));
        intent.putExtra(Intent.EXTRA_SUBJECT, subject != null ? subject : "Campus Find Inquiry");
        launchSafely(context, intent);
    }

    public static void shareReport(Context context, ReportModel report) {
        if (report == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(report.isLost() ? "[LOST ITEM] " : "[FOUND ITEM] ")
                .append(report.getTitle()).append("\n")
                .append("Category: ").append(report.getCategory()).append("\n")
                .append("Location: ").append(report.getLocation()).append("\n")
                .append("Date: ").append(DateUtils.formatDate(report.getEventDate())).append("\n")
                .append("Status: ").append(report.getStatus()).append("\n\n")
                .append(report.getDescription()).append("\n\n")
                .append("Shared via Campus Find");

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "Campus Find: " + report.getTitle());
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());

        Intent chooser = Intent.createChooser(sendIntent, "Share Report");
        launchSafely(context, chooser);
    }

    public static void openWebUrl(Context context, String url) {
        if (url == null || url.trim().isEmpty()) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
        launchSafely(context, intent);
    }

    private static void launchSafely(Context context, Intent intent) {
        if (intent.resolveActivity(context.getPackageManager()) != null) {
            try {
                context.startActivity(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(context, R.string.error_no_app_found, Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(context, R.string.error_no_app_found, Toast.LENGTH_SHORT).show();
        }
    }
}
