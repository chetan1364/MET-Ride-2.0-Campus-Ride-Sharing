package com.metbkc.metride.util;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.inputmethod.InputMethodManager;

import com.google.android.material.snackbar.Snackbar;
import com.metbkc.metride.R;

/**
 * Static helpers for common UI operations.
 */
public final class ViewUtils {

    private ViewUtils() {}

    /** Show a standard Snackbar at the bottom of the given root view. */
    public static void showSnackbar(View rootView, String message) {
        if (rootView == null) return;
        Snackbar snackbar = Snackbar.make(rootView, message != null ? message : "", Snackbar.LENGTH_LONG);
        snackbar.setBackgroundTint(rootView.getContext().getColor(R.color.text_primary));
        snackbar.setTextColor(rootView.getContext().getColor(R.color.alabaster_surface));
        try {
            snackbar.setTextMaxLines(3);
        } catch (Throwable ignored) {
            View sbView = snackbar.getView();
            android.widget.TextView tv = sbView.findViewById(com.google.android.material.R.id.snackbar_text);
            if (tv != null) tv.setMaxLines(3);
        }
        snackbar.show();
    }

    /** Show an error Snackbar (dark surface with Alabaster text, long duration, max 3 lines). */
    public static void showErrorSnackbar(View rootView, String message) {
        if (rootView == null) return;
        Snackbar snackbar = Snackbar.make(rootView, message != null ? message : "An error occurred", Snackbar.LENGTH_LONG);
        snackbar.setBackgroundTint(rootView.getContext().getColor(R.color.cherry_dark));
        snackbar.setTextColor(rootView.getContext().getColor(R.color.alabaster_surface));
        try {
            snackbar.setTextMaxLines(3);
        } catch (Throwable ignored) {
            View sbView = snackbar.getView();
            android.widget.TextView tv = sbView.findViewById(com.google.android.material.R.id.snackbar_text);
            if (tv != null) tv.setMaxLines(3);
        }
        snackbar.show();
    }

    /** Show a success Snackbar (green surface with Alabaster text, long duration, max 3 lines). */
    public static void showSuccessSnackbar(View rootView, String message) {
        if (rootView == null) return;
        Snackbar snackbar = Snackbar.make(rootView, message != null ? message : "Success", Snackbar.LENGTH_LONG);
        snackbar.setBackgroundTint(rootView.getContext().getColor(R.color.success_color));
        snackbar.setTextColor(rootView.getContext().getColor(R.color.alabaster_surface));
        try {
            snackbar.setTextMaxLines(3);
        } catch (Throwable ignored) {
            View sbView = snackbar.getView();
            android.widget.TextView tv = sbView.findViewById(com.google.android.material.R.id.snackbar_text);
            if (tv != null) tv.setMaxLines(3);
        }
        snackbar.show();
    }

    /** Hide the soft keyboard. */
    public static void hideKeyboard(Activity activity) {
        View view = activity.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager)
                    activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    /** Validate an MET BKC college email address. */
    public static boolean isValidCollegeEmail(String email) {
        return email != null
                && email.trim().toLowerCase().endsWith("@bkc.met.edu")
                && email.trim().contains("@");
    }

    /** Validate an MET BKC institutional email address. */
    public static boolean isValidInstitutionalEmail(String email) {
        return isValidCollegeEmail(email);
    }

    /**
     * Validate client-side password rule matching server:
     * 8+ characters, at least one letter, and at least one number.
     */
    public static boolean isValidPassword(String password) {
        if (password == null || password.length() < 8) return false;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            else if (Character.isDigit(c)) hasDigit = true;
            if (hasLetter && hasDigit) return true;
        }
        return false;
    }

    /**
     * Computes live password strength hint for user feedback:
     * - Too short (<8 chars)
     * - Needs at least one letter
     * - Needs at least one number
     * - Good / Strong password
     */
    public static String getPasswordStrengthHint(String password) {
        if (password == null || password.isEmpty()) return "";
        if (password.length() < 8) {
            return "Too short (at least 8 characters required)";
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        boolean hasSpecialOrUpper = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
                if (Character.isUpperCase(c)) hasSpecialOrUpper = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            } else {
                hasSpecialOrUpper = true;
            }
        }
        if (!hasLetter) return "Add at least one letter (a-z, A-Z)";
        if (!hasDigit) return "Add at least one number (0-9)";
        if (password.length() >= 10 && hasSpecialOrUpper) {
            return "Strong password";
        }
        return "Good password";
    }

    /** Convert dp to pixels. */
    public static int dpToPx(Context context, float dp) {
        return (int) (dp * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** Format a rating to one decimal place. */
    public static String formatRating(double rating) {
        if (rating <= 0) return "—";
        return String.format("%.1f", rating);
    }

    /** Get a first name from a full name. */
    public static String getFirstName(String fullName) {
        if (fullName == null || fullName.isEmpty()) return "";
        String[] parts = fullName.trim().split("\\s+");
        return parts[0];
    }

    /**
     * Computes the dynamic copyright string with current year:
     * "© <current year> MET BKC · MET RIDE. All rights reserved."
     */
    public static String getCopyrightText() {
        int year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        return "© " + year + " MET BKC · MET RIDE. All rights reserved.";
    }

    /**
     * Attaches consistent navigation and content description to the MET RIDE logo:
     * - Signed in -> Dashboard (MainActivity)
     * - Signed out -> WelcomeActivity
     */
    public static void setupClickableLogo(View logoView, Context context, com.metbkc.metride.data.local.TokenPrefs tokenPrefs) {
        if (logoView == null || context == null) return;
        logoView.setContentDescription("MET RIDE Logo");
        logoView.setClickable(true);
        logoView.setFocusable(true);
        logoView.setOnClickListener(v -> {
            boolean signedIn = tokenPrefs != null && tokenPrefs.hasAccessToken();
            if (signedIn && !tokenPrefs.isBlocked()) {
                android.content.Intent intent = new android.content.Intent(context, com.metbkc.metride.MainActivity.class);
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(intent);
            } else {
                android.content.Intent intent = new android.content.Intent(context, com.metbkc.metride.WelcomeActivity.class);
                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(intent);
            }
        });
    }
}
