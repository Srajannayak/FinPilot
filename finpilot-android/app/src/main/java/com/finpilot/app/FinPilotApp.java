package com.finpilot.app;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * FinPilot Application class.
 * Enforces the light fintech theme across the entire application process.
 */
public class FinPilotApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Strictly enforce Light Mode globally to ensure clean White + Light Green theme
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }
}
