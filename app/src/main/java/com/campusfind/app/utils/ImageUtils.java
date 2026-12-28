package com.campusfind.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Helpers for camera capture URIs (via FileProvider) and image resizing/compression
 * before uploading to Firebase Storage.
 */
public final class ImageUtils {

    private static final int MAX_DIMENSION_PX = 1080;
    private static final int MAX_BYTES = 450 * 1024; // ~450 KB max upload size

    private ImageUtils() {
    }

    public static String getReportImageSource(String imageData, String legacyImageUrl) {
        if (imageData != null && !imageData.isEmpty()) {
            return imageData;
        }
        return legacyImageUrl != null ? legacyImageUrl : "";
    }

    /**
     * Creates a temporary JPEG file inside cache/camera_photos/ and returns a secure
     * content:// Uri backed by FileProvider.
     */
    public static Uri createCameraImageUri(Context context) throws IOException {
        File photoDir = new File(context.getCacheDir(), "camera_photos");
        if (!photoDir.exists() && !photoDir.mkdirs()) {
            throw new IOException("Unable to create camera cache directory.");
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File imageFile = File.createTempFile("CF_" + timestamp + "_", ".jpg", photoDir);
        String authority = context.getPackageName() + ".fileprovider";
        return FileProvider.getUriForFile(context, authority, imageFile);
    }

    /**
     * Decodes, EXIF-rotates, scales down, and compresses an image Uri into a JPEG byte array
     * suitable for fast Firebase Storage upload. Call from a background thread.
     */
    public static byte[] compressImage(Context context, Uri uri) throws IOException {
        BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
        boundsOptions.inJustDecodeBounds = true;

        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Cannot open selected image.");
            }
            BitmapFactory.decodeStream(is, null, boundsOptions);
        }

        if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) {
            throw new IOException("Invalid image format.");
        }

        int sampleSize = calculateInSampleSize(boundsOptions.outWidth, boundsOptions.outHeight);
        BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
        decodeOptions.inSampleSize = sampleSize;

        Bitmap bitmap;
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Cannot read selected image.");
            }
            bitmap = BitmapFactory.decodeStream(is, null, decodeOptions);
        }

        if (bitmap == null) {
            throw new IOException("Failed to decode image.");
        }

        Bitmap rotated = rotateByExif(context, uri, bitmap);
        if (rotated != bitmap) {
            bitmap.recycle();
        }

        Bitmap scaled = scaleDownIfNeeded(rotated);
        if (scaled != rotated) {
            rotated.recycle();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int quality = 85;
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos);
        while (baos.size() > MAX_BYTES && quality > 40) {
            baos.reset();
            quality -= 10;
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos);
        }

        byte[] result = baos.toByteArray();
        scaled.recycle();
        if (result.length > MAX_BYTES) {
            throw new IOException("Compressed photo exceeds the size limit.");
        }
        return result;
    }

    private static int calculateInSampleSize(int width, int height) {
        int inSampleSize = 1;
        while ((width / inSampleSize) > MAX_DIMENSION_PX * 2
                || (height / inSampleSize) > MAX_DIMENSION_PX * 2) {
            inSampleSize *= 2;
        }
        return inSampleSize;
    }

    private static Bitmap rotateByExif(Context context, Uri uri, Bitmap bitmap) {
        try (InputStream is = context.getContentResolver().openInputStream(uri)) {
            if (is == null) {
                return bitmap;
            }
            ExifInterface exif = new ExifInterface(is);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
            );
            float degrees = 0f;
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) {
                degrees = 90f;
            } else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) {
                degrees = 180f;
            } else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) {
                degrees = 270f;
            }
            if (degrees == 0f) {
                return bitmap;
            }
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (Exception ignored) {
            return bitmap;
        }
    }

    private static Bitmap scaleDownIfNeeded(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int maxSide = Math.max(width, height);
        if (maxSide <= MAX_DIMENSION_PX) {
            return bitmap;
        }
        float ratio = (float) MAX_DIMENSION_PX / maxSide;
        int newWidth = Math.max(1, Math.round(width * ratio));
        int newHeight = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }
}
