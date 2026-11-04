package com.finpilot.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;

/**
 * Dedicated Privacy Center fintech dashboard.
 *
 * Displays real-time privacy status, on-device processing guarantees,
 * strict allowlist enforcement, and granular access controls.
 */
public class PrivacyCenterActivity extends AppCompatActivity {

    private TextView tvPrivacyScoreBadge;
    private TextView tvHeroProcessingMode;
    private TextView tvHeroCloudStatus;
    private TextView tvMatrixSms;
    private TextView tvMatrixUpi;

    private CardView cardNavSources;
    private CardView cardNavPaymentApps;
    private CardView cardNavHowItWorks;
    private CardView cardNavPrivacyAudit;
    private CardView cardNavDataStorage;

    private AuthManager auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_center);

        auth = AuthManager.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar_privacy_center);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvPrivacyScoreBadge    = findViewById(R.id.tv_privacy_score_badge);
        tvHeroProcessingMode   = findViewById(R.id.tv_hero_processing_mode);
        tvHeroCloudStatus      = findViewById(R.id.tv_hero_cloud_status);
        tvMatrixSms            = findViewById(R.id.tv_matrix_sms);
        tvMatrixUpi            = findViewById(R.id.tv_matrix_upi);

        cardNavSources         = findViewById(R.id.card_nav_sources);
        cardNavPaymentApps     = findViewById(R.id.card_nav_payment_apps);
        cardNavHowItWorks      = findViewById(R.id.card_nav_how_it_works);
        cardNavPrivacyAudit    = findViewById(R.id.card_nav_privacy_audit);
        cardNavDataStorage     = findViewById(R.id.card_nav_data_storage);

        cardNavSources.setOnClickListener(v -> startActivity(new Intent(this, TransactionSourcesActivity.class)));
        cardNavPaymentApps.setOnClickListener(v -> startActivity(new Intent(this, SupportedPaymentAppsActivity.class)));
        cardNavHowItWorks.setOnClickListener(v -> startActivity(new Intent(this, HowItWorksActivity.class)));
        cardNavPrivacyAudit.setOnClickListener(v -> startActivity(new Intent(this, PrivacyAuditActivity.class)));
        cardNavDataStorage.setOnClickListener(v -> startActivity(new Intent(this, DataStorageActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPrivacyDashboard();
    }

    private void refreshPrivacyDashboard() {
        int score = auth.getPrivacyConfigurationScore();
        tvPrivacyScoreBadge.setText("Score: " + score + " / 100");

        // Cloud status
        boolean cloudSync = auth.isCloudSyncEnabled();
        if (cloudSync) {
            tvHeroCloudStatus.setText("☁ Active (User Enabled)");
            tvHeroCloudStatus.setTextColor(ContextCompat.getColor(this, R.color.accent_light));
        } else {
            tvHeroCloudStatus.setText("🔒 OFF (Local Only)");
            tvHeroCloudStatus.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
        }

        // SMS status
        boolean hasSmsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean smsEnabled = auth.isDetectionEnabled() && auth.isSmsDetectionEnabled() && hasSmsPerm;
        if (smsEnabled) {
            tvMatrixSms.setText("💬 Bank Transaction SMS  •  ✓ Active on Device");
            tvMatrixSms.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else {
            tvMatrixSms.setText("💬 Bank Transaction SMS  •  🔒 Disabled");
            tvMatrixSms.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        // UPI status
        boolean hasNotifAccess = SettingsActivity.isNotificationServiceEnabled(this);
        boolean upiEnabled = auth.isDetectionEnabled() && auth.isUpiDetectionEnabled() && hasNotifAccess;
        if (upiEnabled) {
            tvMatrixUpi.setText("⚡ Supported UPI & Bank App Notifications  •  ✓ Active on Device");
            tvMatrixUpi.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
        } else {
            tvMatrixUpi.setText("⚡ Supported UPI & Bank App Notifications  •  🔒 Disabled");
            tvMatrixUpi.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }
}
