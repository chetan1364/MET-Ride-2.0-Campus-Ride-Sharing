package com.metbkc.metride;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import dagger.hilt.android.HiltAndroidApp;

/**
 * Application class — triggers Hilt component generation.
 * Enforces light theme across the entire application.
 */
@HiltAndroidApp
public class METRideApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Install crash reporter to catch and persist any unhandled crash trace
        com.metbkc.metride.util.CrashReporter.init(this);
        // Initialize osmdroid configuration safely
        com.metbkc.metride.util.OsmMapHelper.initializeConfiguration(this);

        // Enforce light theme only (Cherry & Alabaster) so colors never flip
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
