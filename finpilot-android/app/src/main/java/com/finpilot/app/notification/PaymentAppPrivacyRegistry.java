package com.finpilot.app.notification;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Centralized strict privacy registry of approved financial payment and banking applications.
 *
 * Enforces ZERO-TRUST default:
 * Notifications from any application NOT in this allowlist (e.g. WhatsApp, Telegram,
 * Gmail, Instagram, SMS apps, Chrome, YouTube, etc.) are IMMEDIATELY DROPPED
 * without any text parsing, extraction, storage, or transmission.
 */
public class PaymentAppPrivacyRegistry {

    private static final String PREFS_NAME = "finpilot_payment_apps_prefs";

    public static class AppInfo {
        private final String packageName;
        private final String displayName;
        private final String shortName;
        private final String category; // "UPI App" or "Bank App"
        private final boolean isBankApp;

        public AppInfo(String packageName, String displayName, String shortName, boolean isBankApp) {
            this.packageName = packageName;
            this.displayName = displayName;
            this.shortName = shortName;
            this.isBankApp = isBankApp;
            this.category = isBankApp ? "Bank App" : "UPI & Payment App";
        }

        public String getPackageName() { return packageName; }
        public String getDisplayName() { return displayName; }
        public String getShortName() { return shortName; }
        public String getCategory() { return category; }
        public boolean isBankApp() { return isBankApp; }
    }

    private static final Map<String, AppInfo> ALLOWLIST = new LinkedHashMap<>();

    static {
        // ── 1. Core UPI & Payment Apps ─────────────────────────────────────────
        register("com.google.android.apps.nbu.paisa.user",  "Google Pay",  "GPay", false);
        register("com.google.android.apps.walletnfcrel",   "Google Pay",  "GPay", false);
        register("com.phonepe.app",                         "PhonePe",     "PhonePe", false);
        register("net.one97.paytm",                          "Paytm",       "Paytm", false);
        register("in.org.npci.upiapp",                       "BHIM UPI",    "BHIM", false);
        register("in.amazon.mShop.android.shopping",         "Amazon Pay",  "Amazon Pay", false);
        register("com.amazon.mpay.android.app",              "Amazon Pay",  "Amazon Pay", false);
        register("com.dreamplug.androidapp",                 "CRED",        "CRED", false);
        register("com.naviapp",                              "Navi UPI",    "Navi", false);
        register("com.mobikwik_new",                         "MobiKwik",    "MobiKwik", false);
        register("com.freecharge.android",                   "Freecharge",  "Freecharge", false);
        register("com.fpay.jupiter",                         "Jupiter Money", "Jupiter", false);
        register("money.fi.app",                             "Fi Money",    "Fi", false);
        register("indwin.c3.shareapp",                       "Slice",       "Slice", false);
        register("com.myairtelapp",                          "Airtel Thanks", "Airtel Pay", false);

        // ── 2. Major Indian Banking Applications ──────────────────────────────
        register("com.snapwork.hdfc",                        "HDFC Bank MobileBanking", "HDFC Bank", true);
        register("com.hdfcbank.payzapp",                     "HDFC PayZapp", "PayZapp", true);
        register("com.csam.icici.bank.imobile",              "ICICI iMobile Pay", "ICICI Bank", true);
        register("com.sbi.upi",                              "SBI BHIM Pay", "SBI Bank", true);
        register("com.sbi.lotusintouch",                     "SBI YONO", "SBI YONO", true);
        register("com.sbi.SBIFreedomPlus",                   "SBI YONO Lite", "SBI Lite", true);
        register("com.axis.mobile",                          "Axis Mobile", "Axis Bank", true);
        register("com.msf.kbank.mobile",                     "Kotak Mobile Banking", "Kotak Bank", true);
        register("com.infrasofttech.uboi",                   "Union Bank Vyom", "Union Bank", true);
        register("com.unionbank.ecommerce.mobile.android",   "Union Bank Mobile", "Union Bank", true);
        register("com.pnb.pnbone",                           "PNB ONE", "PNB", true);
        register("com.bankofbaroda.mconnect",                "bob World", "Bank of Baroda", true);
        register("com.canarabank.ai1",                       "Canara ai1", "Canara Bank", true);
        register("com.canarabank.mobility",                  "Canara Bank Mobile", "Canara Bank", true);
        register("com.idfcfirstbank.optimus",                "IDFC FIRST Mobile", "IDFC Bank", true);
        register("com.indusind.indusmobile",                 "IndusMobile", "IndusInd Bank", true);
        register("com.rblbank.mobank",                       "RBL MoBank", "RBL Bank", true);
        register("com.boi.mobile",                           "BOI Mobile", "Bank of India", true);
        register("com.federalbank.fedmobile",                "Federal Bank FedMobile", "Federal Bank", true);
    }

    private static void register(String pkg, String name, String shortName, boolean isBank) {
        ALLOWLIST.put(pkg.toLowerCase(Locale.ENGLISH), new AppInfo(pkg, name, shortName, isBank));
    }

    /**
     * Strict check: Returns true ONLY if the package is in our verified financial allowlist.
     * All communication, social media, email, and arbitrary apps return FALSE.
     */
    public static boolean isAllowedPaymentApp(String packageName) {
        if (packageName == null) return false;
        return ALLOWLIST.containsKey(packageName.toLowerCase(Locale.ENGLISH));
    }

    /**
     * Backward-compatible alias for isAllowedPaymentApp.
     */
    public static boolean isKnownPaymentApp(String packageName) {
        return isAllowedPaymentApp(packageName);
    }

    /**
     * Look up registered app info by package name.
     */
    public static AppInfo getAppInfo(String packageName) {
        if (packageName == null) return null;
        return ALLOWLIST.get(packageName.toLowerCase(Locale.ENGLISH));
    }

    /**
     * Returns the human-readable display name for an app package.
     */
    public static String getAppDisplayName(String packageName) {
        AppInfo info = getAppInfo(packageName);
        if (info != null) return info.getDisplayName();
        return "UPI App";
    }

    /**
     * Check if tracking for a given payment app is enabled by the user. Defaults to true.
     */
    public static boolean isAppTrackingEnabled(Context context, String packageName) {
        if (context == null || packageName == null) return true;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean("pkg_" + packageName.toLowerCase(Locale.ENGLISH), true);
    }

    /**
     * Toggle tracking for a payment app.
     */
    public static void setAppTrackingEnabled(Context context, String packageName, boolean enabled) {
        if (context == null || packageName == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean("pkg_" + packageName.toLowerCase(Locale.ENGLISH), enabled).apply();
    }

    /**
     * Get list of all registered applications for Settings / Privacy Center UI.
     */
    public static List<AppInfo> getAllAllowedApps() {
        return Collections.unmodifiableList(new ArrayList<>(ALLOWLIST.values()));
    }
}
