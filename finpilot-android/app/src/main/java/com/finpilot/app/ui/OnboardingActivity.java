package com.finpilot.app.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ViewFlipper;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.finpilot.app.MainActivity;
import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.util.CurrencyHelper;

/**
 * 5-page Privacy-First Onboarding flow:
 * 1. Nickname Capture
 * 2. Starting Bank Balance (User-entered baseline, no bank login required)
 * 3. Monthly Salary (Optional planning variable, can skip)
 * 4. Data & Permissions (SMS, UPI)
 * 5. All Set Confirmation
 */
public class OnboardingActivity extends AppCompatActivity {

    private ViewFlipper flipper;
    private Button btnNext, btnPrev, btnSkip;
    private TextView tvPageIndicator;

    // Step 1
    private EditText etNickname;
    private TextView tvWelcomeMsg;

    // Step 2
    private EditText etBalance;

    // Step 3
    private EditText etSalary;
    private Button btnSalarySkip;

    // Step 4
    private SwitchCompat switchSms, switchUpi, switchCloud;

    // Step 5
    private TextView tvSummary;

    private int currentPage = 0;
    private static final int TOTAL_PAGES = 5;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        flipper         = findViewById(R.id.flipper_onboarding);
        btnNext         = findViewById(R.id.btn_onboard_next);
        btnPrev         = findViewById(R.id.btn_onboard_prev);
        btnSkip         = findViewById(R.id.btn_onboard_skip);
        tvPageIndicator = findViewById(R.id.tv_onboard_page_indicator);

        // Step 1
        etNickname      = findViewById(R.id.et_onboard_nickname);
        tvWelcomeMsg    = findViewById(R.id.tv_onboard_welcome_msg);

        // Step 2
        etBalance       = findViewById(R.id.et_onboard_balance);

        // Step 3
        etSalary        = findViewById(R.id.et_onboard_salary);
        btnSalarySkip   = findViewById(R.id.btn_onboard_salary_skip);

        // Step 4
        switchSms       = findViewById(R.id.switch_onboard_sms);
        switchUpi       = findViewById(R.id.switch_onboard_upi);
        switchCloud     = findViewById(R.id.switch_onboard_cloud);

        // Step 5
        tvSummary       = findViewById(R.id.tv_onboard_summary);

        btnSkip.setOnClickListener(v -> finishOnboarding());

        btnSalarySkip.setOnClickListener(v -> {
            etSalary.setText("");
            advancePage();
        });

        btnNext.setOnClickListener(v -> {
            if (validateCurrentPage()) {
                if (currentPage < TOTAL_PAGES - 1) {
                    advancePage();
                } else {
                    finishOnboarding();
                }
            }
        });

        btnPrev.setOnClickListener(v -> {
            if (currentPage > 0) {
                currentPage--;
                flipper.setDisplayedChild(currentPage);
                updateNavigationState();
            }
        });

        etNickname.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String nick = s.toString().trim();
                if (!TextUtils.isEmpty(nick)) {
                    tvWelcomeMsg.setText("Nice to meet you, " + nick + "! 👋");
                } else {
                    tvWelcomeMsg.setText("Nice to meet you! 👋");
                }
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        updateNavigationState();
    }

    private boolean validateCurrentPage() {
        if (currentPage == 1) {
            // Validate Balance input >= 0
            String balStr = etBalance.getText().toString().trim();
            if (!balStr.isEmpty()) {
                try {
                    double b = Double.parseDouble(balStr);
                    if (b < 0) {
                        Toast.makeText(this, "Balance must be 0 or greater", Toast.LENGTH_SHORT).show();
                        return false;
                    }
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Please enter a valid amount", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        }
        return true;
    }

    private void advancePage() {
        currentPage++;
        flipper.setDisplayedChild(currentPage);
        if (currentPage == TOTAL_PAGES - 1) {
            updateSummaryPage();
        }
        updateNavigationState();
    }

    private void updateSummaryPage() {
        double bal = parseBalance();
        tvSummary.setText("FinPilot will start tracking from your " + CurrencyHelper.formatRupee(bal) + " starting balance.");
    }

    private double parseBalance() {
        String balStr = etBalance.getText().toString().trim();
        if (balStr.isEmpty()) return 0.0;
        try {
            return Math.max(0.0, Double.parseDouble(balStr));
        } catch (Exception e) {
            return 0.0;
        }
    }

    private Double parseSalary() {
        String salStr = etSalary.getText().toString().trim();
        if (salStr.isEmpty()) return null;
        try {
            return Math.max(0.0, Double.parseDouble(salStr));
        } catch (Exception e) {
            return null;
        }
    }

    private void updateNavigationState() {
        tvPageIndicator.setText((currentPage + 1) + " of " + TOTAL_PAGES);
        btnPrev.setVisibility(currentPage > 0 ? View.VISIBLE : View.INVISIBLE);
        btnSkip.setVisibility(currentPage < TOTAL_PAGES - 1 ? View.VISIBLE : View.GONE);
        btnNext.setText(currentPage == TOTAL_PAGES - 1 ? "Start FinPilot 🚀" : "Continue →");
    }

    private void finishOnboarding() {
        SharedPreferences prefs = getSharedPreferences("finpilot_onboarding_prefs", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_completed", true).apply();

        AuthManager auth = AuthManager.getInstance(this);
        auth.setDetectionEnabled(true);
        auth.setAutoAddMode(true);
        auth.setSmsDetectionEnabled(switchSms != null ? switchSms.isChecked() : true);
        auth.setUpiDetectionEnabled(switchUpi != null ? switchUpi.isChecked() : true);
        auth.setCloudSyncEnabled(switchCloud != null ? switchCloud.isChecked() : false);

        // Nickname
        String nickname = etNickname.getText().toString().trim();
        if (!TextUtils.isEmpty(nickname)) {
            auth.setNickname(nickname);
            auth.saveUserInfo(nickname, "local@finpilot.app");
        } else if (auth.getNickname().isEmpty() || "Friend".equals(auth.getNickname())) {
            auth.setNickname("Rahul");
            auth.saveUserInfo("Rahul", "local@finpilot.app");
        }

        // Starting Bank Balance
        double initialBal = parseBalance();
        AccountBalanceEngine.setInitialBalance(this, initialBal);

        // Monthly Salary (Nullable if skipped)
        Double salary = parseSalary();
        AccountBalanceEngine.setMonthlySalary(this, salary);

        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
