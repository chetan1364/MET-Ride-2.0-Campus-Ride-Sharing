package com.metbkc.metride.util;

import android.text.TextUtils;
import android.text.format.DateUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Utility for parsing backend ISO timestamps and formatting
 * them for user-facing ride cards and notifications.
 */
public final class TimeUtils {

    private static final String[] ISO_PATTERNS = new String[]{
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSSSS",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss"
    };

    private TimeUtils() {}

    /**
     * Parses an ISO timestamp string into a Date object.
     */
    public static Date parseIso(String isoString) {
        if (TextUtils.isEmpty(isoString)) {
            return null;
        }

        String cleaned = isoString.trim();
        for (String pattern : ISO_PATTERNS) {
            try {
                SimpleDateFormat parser = new SimpleDateFormat(pattern, Locale.US);
                if (pattern.endsWith("'Z'") || pattern.contains("'T'")) {
                    parser.setTimeZone(TimeZone.getTimeZone("UTC"));
                }
                return parser.parse(cleaned);
            } catch (ParseException ignored) {
                // Try next pattern
            }
        }
        return null;
    }

    /**
     * Formats an ISO timestamp as "dd MMM, hh:mm a" (e.g. "25 Oct, 08:00 AM"),
     * falling back to the raw string if parsing fails.
     */
    public static String formatIsoTime(String isoString) {
        if (TextUtils.isEmpty(isoString)) {
            return "";
        }
        Date date = parseIso(isoString);
        if (date == null) {
            return isoString;
        }
        SimpleDateFormat outFormat = new SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault());
        return outFormat.format(date);
    }

    /**
     * Returns a human-friendly relative time string (e.g. "5 min ago", "2 hours ago"),
     * falling back to "dd MMM, hh:mm a" or the raw string.
     */
    public static String getRelativeTime(String isoString) {
        if (TextUtils.isEmpty(isoString)) {
            return "";
        }
        Date date = parseIso(isoString);
        if (date == null) {
            return isoString;
        }
        long now = System.currentTimeMillis();
        long time = date.getTime();
        long diff = now - time;

        if (diff < 60 * 1000 && diff >= 0) {
            return "Just now";
        }
        CharSequence relative = DateUtils.getRelativeTimeSpanString(
                time,
                now,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
        );
        return relative.toString();
    }
}
