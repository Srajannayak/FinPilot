package com.finpilot.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.sync.SyncManager;

/**
 * Granular transaction source controls.
 *
 * Allows users to enable/disable Bank SMS detection, UPI Notification detection,
 * and optional Cloud Sync with transparent pre-permission explanations.
 */
public class TransactionSourcesActivity extends AppCompatActivity {

    private static final int REQ_SMS = 101;

    private SwitchCompat switchSms, switchUpi, switchCloud;
    private TextView tvStatusSms, tvStatusUpi, tvStatusCloud;
    private Button btnExplainSms, btnExplainNotif, btnManageApps;

    private AuthManager auth;
    private boolean isUpdatingSwitches = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_sources);

        auth = AuthManager.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar_transaction_sources);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        switchSms     = findViewById(R.id.switch_source_sms);
        switchUpi     = findViewById(R.id.switch_source_upi);
        switchCloud   = findViewById(R.id.switch_source_cloud);

        tvStatusSms   = findViewById(R.id.tv_status_sms_source);
        tvStatusUpi   = findViewById(R.id.tv_status_upi_source);
        tvStatusCloud = findViewById(R.id.tv_status_cloud_source);

        btnExplainSms   = findViewById(R.id.btn_explain_sms_perm);
        btnExplainNotif = findViewById(R.id.btn_explain_notif_access);
        btnManageApps   = findViewById(R.id.btn_configure_payment_apps);

        btnExplainSms.setOnClickListener(v -> showSmsExplanationDialog(false));
        btnExplainNotif.setOnClickListener(v -> showNotificationExplanationDialog(false));
        btnManageApps.setOnClickListener(v -> startActivity(new Intent(this, SupportedPaymentAppsActivity.class)));

        setupSwitches();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSourceStates();
    }

    private void setupSwitches() {
        switchSms.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isUpdatingSwitches) return;

            if (isChecked) {
                boolean hasPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
                if (!hasPerm) {
                    showSmsExplanationDialog(true);
                } else {
                    auth.setSmsDetectionEnabled(true);
                    refreshSourceStates();
                    Toast.makeText(this, "Bank SMS detection enabled", Toast.LENGTH_SHORT).show();
                }
            } else {
                auth.setSmsDetectionEnabled(false);
                refreshSourceStates();
                Toast.makeText(this, "Bank SMS detection paused", Toast.LENGTH_SHORT).show();
            }
        });

        switchUpi.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isUpdatingSwitches) return;

            if (isChecked) {
                boolean hasAccess = SettingsActivity.isNotificationServiceEnabled(this);
                if (!hasAccess) {
                    showNotificationExplanationDialog(true);
                } else {
                    auth.setUpiDetectionEnabled(true);
                    refreshSourceStates();
                    Toast.makeText(this, "UPI notification detection enabled", Toast.LENGTH_SHORT).show();
                }
            } else {
                auth.setUpiDetectionEnabled(false);
                refreshSourceStates();
                Toast.makeText(this, "UPI notification detection paused", Toast.LENGTH_SHORT).show();
            }
        });

        switchCloud.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isUpdatingSwitches) return;

            if (isChecked) {
                showCloudSyncConfirmationDialog();
            } else {
                auth.setCloudSyncEnabled(false);
                refreshSourceStates();
                Toast.makeText(this, "Cloud sync disabled — data remains on this phone", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void refreshSourceStates() {
        isUpdatingSwitches = true;

        // SMS State
        boolean hasSmsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean smsActive = auth.isSmsDetectionEnabled() && hasSmsPerm;
        switchSms.setChecked(auth.isSmsDetectionEnabled());
        if (smsActive) {
            tvStatusSms.setText("● Active on Device");
            tvStatusSms.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else if (!hasSmsPerm && auth.isSmsDetectionEnabled()) {
            tvStatusSms.setText("⚠️ Permission Needed");
            tvStatusSms.setTextColor(ContextCompat.getColor(this, R.color.warning));
        } else {
            tvStatusSms.setText("○ Disabled");
            tvStatusSms.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // UPI State
        boolean hasNotifAccess = SettingsActivity.isNotificationServiceEnabled(this);
        boolean upiActive = auth.isUpiDetectionEnabled() && hasNotifAccess;
        switchUpi.setChecked(auth.isUpiDetectionEnabled());
        if (upiActive) {
            tvStatusUpi.setText("● Active on Device");
            tvStatusUpi.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else if (!hasNotifAccess && auth.isUpiDetectionEnabled()) {
            tvStatusUpi.setText("⚠️ Access Needed in Settings");
            tvStatusUpi.setTextColor(ContextCompat.getColor(this, R.color.warning));
        } else {
            tvStatusUpi.setText("○ Disabled");
            tvStatusUpi.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // Cloud State
        boolean cloudEnabled = auth.isCloudSyncEnabled();
        switchCloud.setChecked(cloudEnabled);
        if (cloudEnabled) {
            tvStatusCloud.setText("☁ Active (User Enabled)");
            tvStatusCloud.setTextColor(ContextCompat.getColor(this, R.color.accent));
        } else {
            tvStatusCloud.setText("🔒 OFF (Stored Only on Device)");
            tvStatusCloud.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        }

        isUpdatingSwitches = false;
    }

    private void showSmsExplanationDialog(boolean triggerPermissionRequest) {
        new AlertDialog.Builder(this)
                .setTitle("Why Does FinPilot Need SMS Access?")
                .setMessage(
                        "FinPilot uses SMS access strictly to detect bank transaction alerts in real-time.\n\n" +
                        "• Only financial transaction messages are processed.\n" +
                        "• Personal messages and chats are ignored.\n" +
                        "• OTPs, passwords, and PINs are dropped immediately.\n" +
                        "• Raw SMS content is NEVER stored or uploaded.\n" +
                        "• Processing happens 100% locally on your phone."
                )
                .setPositiveButton(triggerPermissionRequest ? "Continue" : "Got It", (d, w) -> {
                    if (triggerPermissionRequest) {
                        ActivityCompat.requestPermissions(
                                this,
                                new String[]{Manifest.permission.RECEIVE_SMS},
                                REQ_SMS
                        );
                    }
                })
                .setNegativeButton("Cancel", (d, w) -> refreshSourceStates())
                .show();
    }

    private void showNotificationExplanationDialog(boolean triggerSettingsRedirect) {
        new AlertDialog.Builder(this)
                .setTitle("Why Does FinPilot Need Notification Access?")
                .setMessage(
                        "FinPilot uses Notification Access to catch UPI payment notifications from supported apps (Google Pay, PhonePe, Paytm, etc.) in real-time.\n\n" +
                        "• Only supported financial apps are processed.\n" +
                        "• FinPilot does NOT read WhatsApp, Gmail, social media, or personal notifications.\n" +
                        "• OTPs, login codes, and promo offers are rejected.\n" +
                        "• Raw notification text is NEVER permanently stored.\n" +
                        "• Processing happens 100% locally on your phone."
                )
                .setPositiveButton(triggerSettingsRedirect ? "Open Settings" : "Got It", (d, w) -> {
                    if (triggerSettingsRedirect) {
                        try {
                            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                        } catch (Exception e) {
                            Toast.makeText(this, "Please open Android Notification Access settings", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", (d, w) -> refreshSourceStates())
                .show();
    }

    private void showCloudSyncConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Enable Optional Cloud Backup & Sync?")
                .setMessage(
                        "Before you continue:\n\n" +
                        "• FinPilot will sync only structured transaction records (amount, merchant, category, date) to your account.\n" +
                        "• Your original SMS and notification content is NEVER uploaded.\n" +
                        "• Transactions remain available offline on your device at all times.\n" +
                        "• You can turn off cloud sync anytime."
                )
                .setPositiveButton("Enable Sync", (d, w) -> {
                    auth.setCloudSyncEnabled(true);
                    SyncManager.schedulePendingSync(this);
                    refreshSourceStates();
                    Toast.makeText(this, "Cloud backup & sync enabled", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", (d, w) -> {
                    auth.setCloudSyncEnabled(false);
                    refreshSourceStates();
                })
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_SMS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                auth.setSmsDetectionEnabled(true);
                Toast.makeText(this, "Bank SMS detection permission granted", Toast.LENGTH_SHORT).show();
            } else {
                auth.setSmsDetectionEnabled(false);
                Toast.makeText(this, "FinPilot doesn't currently have SMS access.", Toast.LENGTH_SHORT).show();
            }
            refreshSourceStates();
        }
    }
}
