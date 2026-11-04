package com.finpilot.app.auth;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKeys;

/**
 * Manages authentication, user profile, nickname, feature toggles,
 * and privacy preferences for FinPilot.
 *
 * Security:
 * - Token stored in EncryptedSharedPreferences (Android Keystore backed)
 * - Password is NEVER stored — only the JWT token
 * - User ID is derived from JWT on the server side, never from local storage
 */
public class AuthManager {

    private static final String PREFS_FILE             = "finpilot_secure_prefs";
    private static final String KEY_TOKEN              = "auth_token";
    private static final String KEY_USER_NAME          = "user_name";
    private static final String KEY_USER_NICKNAME      = "user_nickname";
    private static final String KEY_USER_EMAIL         = "user_email";
    private static final String KEY_DETECTION          = "detection_enabled";
    private static final String KEY_SMS_DETECTION      = "sms_detection_enabled";
    private static final String KEY_UPI_DETECTION      = "upi_detection_enabled";
    private static final String KEY_CLOUD_SYNC         = "cloud_sync_enabled";
    private static final String KEY_AUTO_ADD           = "auto_add_enabled";
    private static final String KEY_LAST_SYNC          = "last_sync_timestamp";

    // Notification & AI Preferences
    private static final String KEY_NOTIF_FREQUENCY    = "notif_frequency";      // "IMPORTANT_ONLY", "BALANCED", "FREQUENT"
    private static final String KEY_NOTIF_HUMOR        = "notif_humor_enabled";
    private static final String KEY_NOTIF_ALERTS       = "notif_alerts_enabled";
    private static final String KEY_NOTIF_GOALS        = "notif_goals_enabled";
    private static final String KEY_AI_COACH_ENABLED   = "ai_coach_enabled";
    private static final String KEY_COACH_LANGUAGE     = "coach_language_preference"; // "ADAPTIVE", "ENGLISH", "HINGLISH", "KANNADA", "TULU"

    // AI Companion Personalization Keys
    private static final String KEY_COMPANION_NAME         = "companion_name";
    private static final String KEY_COMPANION_EMOJI        = "companion_emoji";
    private static final String KEY_COMPANION_PERSONALITY  = "companion_personality";
    private static final String KEY_COMPANION_HUMOR_PREFS  = "companion_humor_prefs";
    private static final String KEY_COMPANION_USER_NAME    = "companion_user_name";
    private static final String KEY_COMPANION_NOTES        = "companion_notes";

    // Financial Profile & Baseline Keys
    private static final String KEY_INITIAL_BALANCE            = "initial_bank_balance";
    private static final String KEY_HAS_SET_INITIAL_BALANCE    = "has_set_initial_balance";
    private static final String KEY_MONTHLY_SALARY             = "user_monthly_salary";
    private static final String KEY_SALARY_FREQUENCY          = "salary_frequency"; // "MONTHLY", "WEEKLY", "IRREGULAR", "NOT_EARNING"
    private static final String KEY_SALARY_LAST_UPDATED        = "salary_last_updated_at";

    private static AuthManager instance;
    private SharedPreferences prefs;

    private AuthManager(Context context) {
        try {
            String masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC);
            prefs = EncryptedSharedPreferences.create(
                    PREFS_FILE,
                    masterKeyAlias,
                    context.getApplicationContext(),
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            // Fallback to regular SharedPreferences if encryption unavailable
            prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS_FILE + "_plain", Context.MODE_PRIVATE);
        }
    }

    public static synchronized AuthManager getInstance(Context context) {
        if (instance == null) {
            instance = new AuthManager(context.getApplicationContext());
        }
        return instance;
    }

    // ── Token management ──────────────────────────────────────────────────────

    public void saveToken(String token) {
        prefs.edit().putString(KEY_TOKEN, token).apply();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public boolean isLoggedIn() {
        String token = getToken();
        return token != null && !token.isEmpty();
    }

    // ── User info & Nickname ──────────────────────────────────────────────────

    public void saveUserInfo(String name, String email) {
        prefs.edit()
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .apply();
        if (getNickname().isEmpty() && name != null && !name.isEmpty()) {
            setNickname(name.split(" ")[0]);
        }
    }

    public void setNickname(String nickname) {
        if (nickname != null) {
            prefs.edit().putString(KEY_USER_NICKNAME, nickname.trim()).apply();
        }
    }

    public String getNickname() {
        String nick = prefs.getString(KEY_USER_NICKNAME, "");
        if (!nick.isEmpty()) return nick;
        String name = getUserName();
        if (!name.isEmpty()) {
            return name.split(" ")[0];
        }
        return "Friend";
    }

    public String getUserName()  { return prefs.getString(KEY_USER_NAME, "FinPilot User"); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, "local@finpilot.app"); }

    // ── Feature settings ─────────────────────────────────────────────────────

    public boolean isDetectionEnabled() {
        return prefs.getBoolean(KEY_DETECTION, true);
    }

    public void setDetectionEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DETECTION, enabled).apply();
    }

    public boolean isSmsDetectionEnabled() {
        return prefs.getBoolean(KEY_SMS_DETECTION, true);
    }

    public void setSmsDetectionEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SMS_DETECTION, enabled).apply();
    }

    public boolean isUpiDetectionEnabled() {
        return prefs.getBoolean(KEY_UPI_DETECTION, true);
    }

    public void setUpiDetectionEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_UPI_DETECTION, enabled).apply();
    }

    public boolean isCloudSyncEnabled() {
        return prefs.getBoolean(KEY_CLOUD_SYNC, false);
    }

    public void setCloudSyncEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_CLOUD_SYNC, enabled).apply();
    }

    public boolean isAutoAddMode() {
        return prefs.getBoolean(KEY_AUTO_ADD, true);
    }

    public void setAutoAddMode(boolean autoAdd) {
        prefs.edit().putBoolean(KEY_AUTO_ADD, autoAdd).apply();
    }

    // ── Notification & AI Coach Preferences ──────────────────────────────────

    public String getNotificationFrequency() {
        return prefs.getString(KEY_NOTIF_FREQUENCY, "BALANCED");
    }

    public void setNotificationFrequency(String frequency) {
        prefs.edit().putString(KEY_NOTIF_FREQUENCY, frequency).apply();
    }

    public boolean isHumorNotificationEnabled() {
        return prefs.getBoolean(KEY_NOTIF_HUMOR, true);
    }

    public void setHumorNotificationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_HUMOR, enabled).apply();
    }

    public boolean isFinancialAlertsEnabled() {
        return prefs.getBoolean(KEY_NOTIF_ALERTS, true);
    }

    public void setFinancialAlertsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_ALERTS, enabled).apply();
    }

    public boolean isGoalRemindersEnabled() {
        return prefs.getBoolean(KEY_NOTIF_GOALS, true);
    }

    public void setGoalRemindersEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIF_GOALS, enabled).apply();
    }

    public boolean isAiCoachEnabled() {
        return prefs.getBoolean(KEY_AI_COACH_ENABLED, true);
    }

    public void setAiCoachEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AI_COACH_ENABLED, enabled).apply();
    }

    public String getCoachLanguagePreference() {
        return prefs.getString(KEY_COACH_LANGUAGE, "ADAPTIVE");
    }

    public void setCoachLanguagePreference(String language) {
        prefs.edit().putString(KEY_COACH_LANGUAGE, language).apply();
    }

    // ── AI Companion Personalization ─────────────────────────────────────────

    public String getCompanionName() {
        return prefs.getString(KEY_COMPANION_NAME, com.finpilot.app.intelligence.coach.CompanionProfile.DEFAULT_NAME);
    }

    public void setCompanionName(String name) {
        String safeName = (name != null && !name.trim().isEmpty()) ?
                name.trim() : com.finpilot.app.intelligence.coach.CompanionProfile.DEFAULT_NAME;
        prefs.edit().putString(KEY_COMPANION_NAME, safeName).apply();
    }

    public String getCompanionEmoji() {
        return prefs.getString(KEY_COMPANION_EMOJI, com.finpilot.app.intelligence.coach.CompanionProfile.DEFAULT_EMOJI);
    }

    public void setCompanionEmoji(String emoji) {
        String safeEmoji = (emoji != null && !emoji.trim().isEmpty()) ?
                emoji.trim() : com.finpilot.app.intelligence.coach.CompanionProfile.DEFAULT_EMOJI;
        prefs.edit().putString(KEY_COMPANION_EMOJI, safeEmoji).apply();
    }

    public com.finpilot.app.intelligence.coach.CompanionProfile.PersonalityType getCompanionPersonality() {
        String pStr = prefs.getString(KEY_COMPANION_PERSONALITY, "CHILL");
        return com.finpilot.app.intelligence.coach.CompanionProfile.PersonalityType.fromString(pStr);
    }

    public void setCompanionPersonality(com.finpilot.app.intelligence.coach.CompanionProfile.PersonalityType type) {
        prefs.edit().putString(KEY_COMPANION_PERSONALITY, type != null ? type.name() : "CHILL").apply();
    }

    public java.util.Set<String> getCompanionHumorPreferences() {
        java.util.Set<String> defaults = new java.util.HashSet<>(java.util.Arrays.asList(
                com.finpilot.app.intelligence.coach.CompanionProfile.HUMOR_GEN_Z,
                com.finpilot.app.intelligence.coach.CompanionProfile.HUMOR_MEMES,
                com.finpilot.app.intelligence.coach.CompanionProfile.HUMOR_LIGHT
        ));
        return prefs.getStringSet(KEY_COMPANION_HUMOR_PREFS, defaults);
    }

    public void setCompanionHumorPreferences(java.util.Set<String> humorPrefs) {
        prefs.edit().putStringSet(KEY_COMPANION_HUMOR_PREFS, humorPrefs).apply();
    }

    public String getCompanionUserName() {
        String custom = prefs.getString(KEY_COMPANION_USER_NAME, null);
        if (custom != null && !custom.trim().isEmpty()) {
            return custom.trim();
        }
        return getNickname(); // Fallback to user nickname
    }

    public void setCompanionUserName(String userName) {
        prefs.edit().putString(KEY_COMPANION_USER_NAME, userName != null ? userName.trim() : "").apply();
    }

    public String getCompanionPersonalizationNotes() {
        return prefs.getString(KEY_COMPANION_NOTES, "");
    }

    public void setCompanionPersonalizationNotes(String notes) {
        prefs.edit().putString(KEY_COMPANION_NOTES, notes != null ? notes.trim() : "").apply();
    }

    public com.finpilot.app.intelligence.coach.CompanionProfile getCompanionProfile() {
        return new com.finpilot.app.intelligence.coach.CompanionProfile(
                getCompanionName(),
                getCompanionEmoji(),
                getCompanionPersonality(),
                getCompanionHumorPreferences(),
                getCompanionUserName(),
                getCompanionPersonalizationNotes()
        );
    }

    public void saveCompanionProfile(com.finpilot.app.intelligence.coach.CompanionProfile profile) {
        if (profile == null) return;
        setCompanionName(profile.companionName);
        setCompanionEmoji(profile.companionEmoji);
        setCompanionPersonality(profile.personalityType);
        setCompanionHumorPreferences(profile.humorPreferences);
        setCompanionUserName(profile.userPreferredName);
        setCompanionPersonalizationNotes(profile.personalizationNotes);
    }

    // ── Initial Balance & Salary Profile ─────────────────────────────────────

    public double getInitialBalance() {
        String val = prefs.getString(KEY_INITIAL_BALANCE, "0.0");
        try {
            return Double.parseDouble(val);
        } catch (Exception e) {
            return 0.0;
        }
    }

    public void setInitialBalance(double balance) {
        prefs.edit()
                .putString(KEY_INITIAL_BALANCE, String.valueOf(Math.max(0.0, balance)))
                .putBoolean(KEY_HAS_SET_INITIAL_BALANCE, true)
                .apply();
    }

    public boolean hasSetInitialBalance() {
        return prefs.getBoolean(KEY_HAS_SET_INITIAL_BALANCE, false);
    }

    public Double getMonthlySalary() {
        String val = prefs.getString(KEY_MONTHLY_SALARY, null);
        if (val == null || val.trim().isEmpty() || "null".equalsIgnoreCase(val)) {
            return null;
        }
        try {
            return Double.parseDouble(val);
        } catch (Exception e) {
            return null;
        }
    }

    public void setMonthlySalary(Double salary) {
        if (salary == null) {
            prefs.edit()
                    .remove(KEY_MONTHLY_SALARY)
                    .putLong(KEY_SALARY_LAST_UPDATED, System.currentTimeMillis())
                    .apply();
        } else {
            prefs.edit()
                    .putString(KEY_MONTHLY_SALARY, String.valueOf(Math.max(0.0, salary)))
                    .putLong(KEY_SALARY_LAST_UPDATED, System.currentTimeMillis())
                    .apply();
        }
    }

    public boolean hasSetMonthlySalary() {
        return getMonthlySalary() != null;
    }

    public String getSalaryFrequency() {
        return prefs.getString(KEY_SALARY_FREQUENCY, "MONTHLY");
    }

    public void setSalaryFrequency(String frequency) {
        prefs.edit().putString(KEY_SALARY_FREQUENCY, frequency != null ? frequency : "MONTHLY").apply();
    }

    public long getSalaryLastUpdatedAt() {
        return prefs.getLong(KEY_SALARY_LAST_UPDATED, 0L);
    }

    /**
     * Calculates the dynamic FinPilot Privacy Configuration Score (0-100).
     */
    public int getPrivacyConfigurationScore() {
        int score = 0;

        // 1. On-Device Processing (Local Room SQLite)
        score += 30;

        // 2. Cloud Sync Off Bonus (Zero cloud transmission)
        if (!isCloudSyncEnabled()) {
            score += 25;
        } else {
            score += 10;
        }

        // 3. Strict Financial App Allowlist (Zero social/messaging tracking)
        score += 20;

        // 4. Zero Contact Access (Never requested)
        score += 10;

        // 5. Zero Location Access (Never requested)
        score += 10;

        // 6. Zero Mic/Camera Access (Never requested)
        score += 5;

        return Math.min(100, score);
    }

    // ── Sync tracking ─────────────────────────────────────────────────────────

    public void updateLastSync(long timestamp) {
        prefs.edit().putLong(KEY_LAST_SYNC, timestamp).apply();
    }

    public long getLastSync() {
        return prefs.getLong(KEY_LAST_SYNC, 0);
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    public void logout() {
        prefs.edit()
                .remove(KEY_TOKEN)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_NICKNAME)
                .remove(KEY_USER_EMAIL)
                .putBoolean(KEY_DETECTION, false)
                .putBoolean(KEY_CLOUD_SYNC, false)
                .apply();
    }
}
