package com.finpilot.app.notification;

import android.content.Context;

import java.util.List;

/**
 * Backward-compatible wrapper that delegates to PaymentAppPrivacyRegistry.
 */
public class PaymentAppRegistry {

    public static class AppInfo extends PaymentAppPrivacyRegistry.AppInfo {
        public AppInfo(String packageName, String displayName, String shortName, boolean isBankApp) {
            super(packageName, displayName, shortName, isBankApp);
        }
    }

    public static AppInfo getAppInfo(String packageName) {
        PaymentAppPrivacyRegistry.AppInfo info = PaymentAppPrivacyRegistry.getAppInfo(packageName);
        if (info == null) return null;
        return new AppInfo(info.getPackageName(), info.getDisplayName(), info.getShortName(), info.isBankApp());
    }

    public static boolean isKnownPaymentApp(String packageName) {
        return PaymentAppPrivacyRegistry.isAllowedPaymentApp(packageName);
    }

    public static String getAppDisplayName(String packageName) {
        return PaymentAppPrivacyRegistry.getAppDisplayName(packageName);
    }

    public static boolean isAppTrackingEnabled(Context context, String packageName) {
        return PaymentAppPrivacyRegistry.isAppTrackingEnabled(context, packageName);
    }

    public static void setAppTrackingEnabled(Context context, String packageName, boolean enabled) {
        PaymentAppPrivacyRegistry.setAppTrackingEnabled(context, packageName, enabled);
    }

    public static List<PaymentAppPrivacyRegistry.AppInfo> getAllApps() {
        return PaymentAppPrivacyRegistry.getAllAllowedApps();
    }
}
