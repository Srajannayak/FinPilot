package com.finpilot.app.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;

/**
 * Real-time Privacy & Permissions Audit screen.
 */
public class PrivacyAuditActivity extends AppCompatActivity {

    private TextView tvScoreHeader;
    private TextView tvScoreSummary;
    private TextView tvAuditSmsPerm;
    private TextView tvAuditNotifAccess;
    private TextView tvAuditCloudSync;

    private AuthManager auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_audit);

        auth = AuthManager.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar_privacy_audit);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvScoreHeader      = findViewById(R.id.tv_audit_score_header);
        tvScoreSummary     = findViewById(R.id.tv_audit_score_summary);
        tvAuditSmsPerm     = findViewById(R.id.tv_audit_sms_perm);
        tvAuditNotifAccess = findViewById(R.id.tv_audit_notif_access);
        tvAuditCloudSync   = findViewById(R.id.tv_audit_cloud_sync);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshAudit();
    }

    private void refreshAudit() {
        int score = auth.getPrivacyConfigurationScore();
        tvScoreHeader.setText("Privacy Score: " + score + " / 100");

        if (score >= 90) {
            tvScoreSummary.setText("Excellent privacy posture. Your financial data is processed 100% locally on this device with zero unnecessary permissions.");
        } else {
            tvScoreSummary.setText("Good configuration. Optional cloud features are active with your explicit permission.");
        }

        // SMS Permission
        boolean hasSmsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        if (hasSmsPerm) {
            tvAuditSmsPerm.setText("✓ Allowed (Financial Only)");
            tvAuditSmsPerm.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else {
            tvAuditSmsPerm.setText("🔒 Not Granted");
            tvAuditSmsPerm.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // Notification Access
        boolean hasNotifAccess = SettingsActivity.isNotificationServiceEnabled(this);
        if (hasNotifAccess) {
            tvAuditNotifAccess.setText("✓ Allowed (Allowlist Only)");
            tvAuditNotifAccess.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else {
            tvAuditNotifAccess.setText("🔒 Not Granted");
            tvAuditNotifAccess.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // Cloud Sync
        boolean cloudEnabled = auth.isCloudSyncEnabled();
        if (cloudEnabled) {
            tvAuditCloudSync.setText("☁ Active (User Enabled)");
            tvAuditCloudSync.setTextColor(ContextCompat.getColor(this, R.color.accent));
        } else {
            tvAuditCloudSync.setText("🔒 OFF (Local Only)");
            tvAuditCloudSync.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        }
    }
}
