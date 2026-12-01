package com.metbkc.metride.util;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

/**
 * Diagnostic crash reporting utility.
 * Intercepts uncaught exceptions, writes them to filesDir/last_crash.txt,
 * and surfaces an AlertDialog on next launch with a 1-tap "Copy error" action.
 */
public final class CrashReporter {

    private static final String TAG = "CrashReporter";
    private static final String CRASH_FILE_NAME = "last_crash.txt";

    private CrashReporter() {}

    /**
     * Installs a default UncaughtExceptionHandler in the application.
     */
    public static void init(Context context) {
        final Context appContext = context.getApplicationContext();
        final Thread.UncaughtExceptionHandler previousHandler = Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                StringWriter sw = new StringWriter();
                PrintWriter pw = new PrintWriter(sw);
                throwable.printStackTrace(pw);
                pw.flush();
                String trace = sw.toString();

                File crashFile = new File(appContext.getFilesDir(), CRASH_FILE_NAME);
                try (FileOutputStream fos = new FileOutputStream(crashFile, false)) {
                    fos.write(trace.getBytes(StandardCharsets.UTF_8));
                    fos.flush();
                }
                Log.e(TAG, "Uncaught crash captured to " + crashFile.getAbsolutePath() + ":\n" + trace);
            } catch (Throwable t) {
                Log.e(TAG, "Failed writing crash trace to file", t);
            } finally {
                if (previousHandler != null) {
                    previousHandler.uncaughtException(thread, throwable);
                }
            }
        });
    }

    /**
     * Checks if a previous crash log exists in filesDir, presents an AlertDialog with
     * the trace and a "Copy error" clipboard button, then deletes the file.
     */
    public static void showLastCrashIfAny(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }

        File crashFile = new File(activity.getFilesDir(), CRASH_FILE_NAME);
        if (!crashFile.exists() || crashFile.length() == 0) {
            return;
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(crashFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed reading crash log file", e);
            return;
        }

        final String crashTrace = sb.toString().trim();
        if (crashTrace.isEmpty()) {
            crashFile.delete();
            return;
        }

        // Prepare scrollable text view for readability
        TextView textView = new TextView(activity);
        textView.setText(crashTrace);
        textView.setTextSize(12f);
        textView.setPadding(32, 24, 32, 24);
        textView.setTextIsSelectable(true);

        ScrollView scrollView = new ScrollView(activity);
        scrollView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollView.addView(textView);

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Last App Crash Detected")
                .setView(scrollView)
                .setCancelable(false)
                .setPositiveButton("Copy error", (dialog, which) -> {
                    ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        ClipData clip = ClipData.newPlainText("Crash Trace", crashTrace);
                        clipboard.setPrimaryClip(clip);
                        Toast.makeText(activity, "Crash trace copied to clipboard", Toast.LENGTH_SHORT).show();
                    }
                    deleteCrashFile(crashFile);
                })
                .setNegativeButton("Dismiss", (dialog, which) -> {
                    deleteCrashFile(crashFile);
                })
                .show();
    }

    private static void deleteCrashFile(File crashFile) {
        try {
            if (crashFile.exists()) {
                crashFile.delete();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed deleting crash log file", e);
        }
    }
}
