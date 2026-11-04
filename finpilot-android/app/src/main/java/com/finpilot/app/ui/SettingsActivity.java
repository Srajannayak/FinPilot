package com.finpilot.app.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.cardview.widget.CardView;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.notification.NotificationDiagnosticStore;

/**
 * Settings & Preferences Screen:
 * Supports Nickname editing, Privacy Center entry, AI Coach controls,
 * granular notification preferences, and diagnostic telemetry.
 */
public class SettingsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvNickname;
    private TextView btnEditNickname;
    private TextView tvInitialBalance, btnEditInitialBalance;
    private TextView tvMonthlySalary, btnEditMonthlySalary;

    private CardView cardPrivacyCenter, cardDataStorage, cardSettingsAiCompanion;
    private TextView tvPrivacyScore;
    private TextView tvSettingsCompanionEmoji, tvSettingsCompanionName;

    // AI & Notification Preferences
    private SwitchCompat switchAiCoach, switchHumorNotifs, switchGoalNotifs;

    // Ingestion Controls
    private SwitchCompat switchDetection, switchAutoAdd;
    private Button btnNavSources;

    // Diagnostics Telemetry
    private Button btnRefreshDiagnostics, btnClearDiagnostics;
    private TextView tvDiagnosticOutput;

    private AuthManager auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        auth = AuthManager.getInstance(this);

        btnBack                  = findViewById(R.id.btn_settings_back);
        tvNickname               = findViewById(R.id.tv_settings_nickname);
        btnEditNickname          = findViewById(R.id.btn_edit_nickname);

        tvInitialBalance         = findViewById(R.id.tv_settings_initial_balance);
        btnEditInitialBalance    = findViewById(R.id.btn_edit_initial_balance);

        tvMonthlySalary          = findViewById(R.id.tv_settings_monthly_salary);
        btnEditMonthlySalary     = findViewById(R.id.btn_edit_monthly_salary);

        cardSettingsAiCompanion  = findViewById(R.id.card_settings_ai_companion);
        tvSettingsCompanionEmoji = findViewById(R.id.tv_settings_companion_emoji);
        tvSettingsCompanionName  = findViewById(R.id.tv_settings_companion_name);

        cardPrivacyCenter        = findViewById(R.id.card_settings_privacy_center);
        cardDataStorage          = findViewById(R.id.card_settings_data_storage);
        tvPrivacyScore           = findViewById(R.id.tv_settings_privacy_score);

        switchAiCoach            = findViewById(R.id.switch_ai_coach);
        switchHumorNotifs        = findViewById(R.id.switch_humor_notifs);
        switchGoalNotifs         = findViewById(R.id.switch_goal_notifs);

        switchDetection          = findViewById(R.id.switch_detection);
        switchAutoAdd            = findViewById(R.id.switch_auto_add);
        btnNavSources            = findViewById(R.id.btn_settings_nav_sources);

        btnRefreshDiagnostics    = findViewById(R.id.btn_refresh_diagnostics);
        btnClearDiagnostics      = findViewById(R.id.btn_clear_diagnostics);
        tvDiagnosticOutput       = findViewById(R.id.tv_diagnostic_output);

        btnBack.setOnClickListener(v -> finish());
        btnEditNickname.setOnClickListener(v -> showNicknameDialog());
        btnEditInitialBalance.setOnClickListener(v -> showInitialBalanceDialog());
        btnEditMonthlySalary.setOnClickListener(v -> showSalaryDialog());
        if (cardSettingsAiCompanion != null) {
            cardSettingsAiCompanion.setOnClickListener(v -> startActivity(new Intent(this, CompanionSettingsActivity.class)));
        }
        cardPrivacyCenter.setOnClickListener(v -> startActivity(new Intent(this, PrivacyCenterActivity.class)));
        cardDataStorage.setOnClickListener(v -> startActivity(new Intent(this, DataStorageActivity.class)));
        btnNavSources.setOnClickListener(v -> startActivity(new Intent(this, TransactionSourcesActivity.class)));

        loadSettings();
        setupDiagnostics();

        switchAiCoach.setOnCheckedChangeListener((b, isChecked) -> {
            auth.setAiCoachEnabled(isChecked);
            Toast.makeText(this, isChecked ? "AI Coach active" : "AI Coach paused", Toast.LENGTH_SHORT).show();
        });

        switchHumorNotifs.setOnCheckedChangeListener((b, isChecked) -> {
            auth.setHumorNotificationEnabled(isChecked);
            Toast.makeText(this, isChecked ? "Humor notifications on" : "Humor notifications off", Toast.LENGTH_SHORT).show();
        });

        switchGoalNotifs.setOnCheckedChangeListener((b, isChecked) -> {
            auth.setGoalRemindersEnabled(isChecked);
            Toast.makeText(this, isChecked ? "Goal reminders active" : "Goal reminders paused", Toast.LENGTH_SHORT).show();
        });

        switchDetection.setOnCheckedChangeListener((b, isChecked) -> {
            auth.setDetectionEnabled(isChecked);
            switchAutoAdd.setEnabled(isChecked);
            Toast.makeText(this, isChecked ? "Transaction detection enabled" : "Transaction detection paused", Toast.LENGTH_SHORT).show();
        });

        switchAutoAdd.setOnCheckedChangeListener((b, isChecked) -> {
            auth.setAutoAddMode(isChecked);
            Toast.makeText(this, isChecked ? "Auto-add mode active" : "Manual review mode active", Toast.LENGTH_SHORT).show();
        });
    }

    private void showNicknameDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. Rahul, Priya, Alex");
        input.setText(auth.getNickname());
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Change Nickname")
                .setMessage("What should FinPilot call you?")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String nick = input.getText().toString().trim();
                    if (!nick.isEmpty()) {
                        auth.setNickname(nick);
                        tvNickname.setText("Nickname: " + nick);
                        Toast.makeText(this, "Nickname saved!", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showInitialBalanceDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. 5000.00");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setText(String.valueOf(auth.getInitialBalance()));
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Update Starting Bank Balance")
                .setMessage("Enter your baseline starting balance. This does not create a transaction.")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String balStr = input.getText().toString().trim();
                    try {
                        double bal = balStr.isEmpty() ? 0.0 : Math.max(0.0, Double.parseDouble(balStr));
                        auth.setInitialBalance(bal);
                        loadSettings();
                        Toast.makeText(this, "Starting balance updated!", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showSalaryDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. 35000.00");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        Double current = auth.getMonthlySalary();
        if (current != null) {
            input.setText(String.valueOf(current));
        }
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Update Monthly Salary")
                .setMessage("What's your current monthly salary? Used for AI coaching and financial planning.")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String salStr = input.getText().toString().trim();
                    try {
                        if (salStr.isEmpty()) {
                            auth.setMonthlySalary(null);
                        } else {
                            double sal = Math.max(0.0, Double.parseDouble(salStr));
                            auth.setMonthlySalary(sal);
                        }
                        loadSettings();
                        Toast.makeText(this, "Monthly salary updated!", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Clear / Not Earning", (dialog, which) -> {
                    auth.setMonthlySalary(null);
                    loadSettings();
                    Toast.makeText(this, "Salary cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSettings();
        refreshDiagnostics();
    }

    private void loadSettings() {
        tvNickname.setText("Nickname: " + auth.getNickname());
        tvInitialBalance.setText("Starting Balance: " + com.finpilot.app.util.CurrencyHelper.formatRupee(auth.getInitialBalance()));

        Double salary = auth.getMonthlySalary();
        if (salary != null) {
            tvMonthlySalary.setText("Monthly Salary: " + com.finpilot.app.util.CurrencyHelper.formatRupee(salary));
        } else {
            tvMonthlySalary.setText("Monthly Salary: Not specified");
        }

        boolean detectionOn = auth.isDetectionEnabled();
        switchDetection.setChecked(detectionOn);
        switchAutoAdd.setChecked(auth.isAutoAddMode());
        switchAutoAdd.setEnabled(detectionOn);

        switchAiCoach.setChecked(auth.isAiCoachEnabled());
        switchHumorNotifs.setChecked(auth.isHumorNotificationEnabled());
        switchGoalNotifs.setChecked(auth.isGoalRemindersEnabled());

        com.finpilot.app.intelligence.coach.CompanionProfile companion = auth.getCompanionProfile();
        if (tvSettingsCompanionEmoji != null) {
            tvSettingsCompanionEmoji.setText(companion.companionEmoji);
        }
        if (tvSettingsCompanionName != null) {
            tvSettingsCompanionName.setText(companion.companionName + " • " + companion.personalityType.displayName);
        }

        int score = auth.getPrivacyConfigurationScore();
        tvPrivacyScore.setText("Score: " + score + " / 100");
    }

    private void setupDiagnostics() {
        btnRefreshDiagnostics.setOnClickListener(v -> refreshDiagnostics());
        btnClearDiagnostics.setOnClickListener(v -> {
            NotificationDiagnosticStore.clear(this);
            refreshDiagnostics();
            Toast.makeText(this, "Diagnostic telemetry cleared", Toast.LENGTH_SHORT).show();
        });
    }

    private void refreshDiagnostics() {
        String report = NotificationDiagnosticStore.getLastReport(this);
        tvDiagnosticOutput.setText(report != null && !report.isEmpty() ? report : "No diagnostic telemetry recorded yet.");
    }

    /**
     * Check if Android NotificationListenerService is enabled for this app.
     */
    public static boolean isNotificationServiceEnabled(Context context) {
        if (context == null) return false;
        String pkgName = context.getPackageName();
        final String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (!TextUtils.isEmpty(flat)) {
            final String[] names = flat.split(":");
            for (String name : names) {
                final ComponentName cn = ComponentName.unflattenFromString(name);
                if (cn != null && TextUtils.equals(pkgName, cn.getPackageName())) {
                    return true;
                }
            }
        }
        return false;
    }
}
