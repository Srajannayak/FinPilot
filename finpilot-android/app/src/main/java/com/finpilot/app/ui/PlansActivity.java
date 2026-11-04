package com.finpilot.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.PlanContributionEntity;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.util.CurrencyHelper;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * PlansActivity: Manages Recurring Commitments (RDs, SIPs), Trip Funds & Savings Goals.
 * Invariant: Allocating money to a plan is capital allocation, NOT an expense.
 */
public class PlansActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalAllocated, tvUnallocatedSavings, tvActivePlansCount;
    private RecyclerView rvPlans;
    private LinearLayout layoutEmptyPlans;
    private ExtendedFloatingActionButton fabAddPlan;

    private PlansAdapter adapter;
    private List<SavingsPlanEntity> currentPlans = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plans);

        initViews();
        setupListeners();
        loadPlansData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvTotalAllocated = findViewById(R.id.tv_total_allocated);
        tvUnallocatedSavings = findViewById(R.id.tv_unallocated_savings);
        tvActivePlansCount = findViewById(R.id.tv_active_plans_count);

        rvPlans = findViewById(R.id.rv_plans);
        layoutEmptyPlans = findViewById(R.id.layout_empty_plans);
        fabAddPlan = findViewById(R.id.fab_add_plan);

        rvPlans.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlansAdapter();
        rvPlans.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        fabAddPlan.setOnClickListener(v -> showAddPlanDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPlansData();
    }

    private void loadPlansData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            AuthManager auth = AuthManager.getInstance(this);

            double initialBalance = auth.getInitialBalance();
            double totalIncome = db.transactionDao().getTotalIncome();
            double totalExpense = db.transactionDao().getTotalExpense();
            double totalSavingsAndInvestments = db.transactionDao().getTotalSavingsAndInvestments();
            double currentBankBalance = AccountBalanceEngine.calculateCurrentBalance(
                    initialBalance, totalIncome, totalExpense + totalSavingsAndInvestments
            );

            double totalAllocated = db.savingsPlanDao().getTotalAllocated();
            double unallocatedCash = Math.max(0.0, currentBankBalance);

            List<SavingsPlanEntity> plans = db.savingsPlanDao().getAll();
            currentPlans = (plans != null) ? plans : new ArrayList<>();

            runOnUiThread(() -> {
                tvTotalAllocated.setText(CurrencyHelper.formatRupee(totalAllocated));
                tvUnallocatedSavings.setText(CurrencyHelper.formatRupee(unallocatedCash));
                tvActivePlansCount.setText(currentPlans.size() + " active plan" + (currentPlans.size() == 1 ? "" : "s"));

                if (currentPlans.isEmpty()) {
                    rvPlans.setVisibility(View.GONE);
                    layoutEmptyPlans.setVisibility(View.VISIBLE);
                } else {
                    rvPlans.setVisibility(View.VISIBLE);
                    layoutEmptyPlans.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private void showAddPlanDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_plan, null);

        EditText etEmoji = dialogView.findViewById(R.id.et_plan_emoji);
        EditText etTitle = dialogView.findViewById(R.id.et_plan_title);
        EditText etProvider = dialogView.findViewById(R.id.et_plan_provider);
        EditText etMonthly = dialogView.findViewById(R.id.et_monthly_contribution);
        Spinner spinnerFreq = dialogView.findViewById(R.id.spinner_plan_frequency);
        EditText etTarget = dialogView.findViewById(R.id.et_target_amount);
        EditText etInitial = dialogView.findViewById(R.id.et_initial_allocation);
        EditText etNextDate = dialogView.findViewById(R.id.et_next_contribution_date);
        EditText etTargetDate = dialogView.findViewById(R.id.et_target_date);

        String[] frequencies = {"Monthly", "Weekly", "Quarterly", "Yearly", "Custom"};
        ArrayAdapter<String> freqAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, frequencies);
        spinnerFreq.setAdapter(freqAdapter);

        TextView pillRd = dialogView.findViewById(R.id.pill_type_rd);
        TextView pillSip = dialogView.findViewById(R.id.pill_type_sip);
        TextView pillTrip = dialogView.findViewById(R.id.pill_type_trip);
        TextView pillEmergency = dialogView.findViewById(R.id.pill_type_emergency);
        TextView pillInvestment = dialogView.findViewById(R.id.pill_type_investment);
        TextView pillCustom = dialogView.findViewById(R.id.pill_type_custom);

        final String[] selectedType = {"RD"};

        View.OnClickListener pillListener = v -> {
            TextView[] allPills = {pillRd, pillSip, pillTrip, pillEmergency, pillInvestment, pillCustom};
            for (TextView p : allPills) {
                if (p != null) {
                    p.setBackgroundResource(R.drawable.bg_card_surface);
                    p.setTextColor(getColor(R.color.text_secondary));
                }
            }

            TextView clicked = (TextView) v;
            clicked.setBackgroundResource(R.drawable.bg_pill_accent);
            clicked.setTextColor(getColor(R.color.primary_dark));

            if (v == pillRd) {
                selectedType[0] = "RD";
                etEmoji.setText("🏦");
                etTitle.setHint("e.g. HDFC Recurring Deposit");
                etProvider.setHint("Bank (e.g. HDFC, SBI, ICICI)");
            } else if (v == pillSip) {
                selectedType[0] = "SIP";
                etEmoji.setText("📈");
                etTitle.setHint("e.g. Nifty 50 Index SIP");
                etProvider.setHint("Platform / AMC (e.g. Zerodha, Groww)");
            } else if (v == pillTrip) {
                selectedType[0] = "TRAVEL_FUND";
                etEmoji.setText("✈️");
                etTitle.setHint("e.g. Goa Trip 2026");
                etProvider.setHint("Trip destination / Notes");
            } else if (v == pillEmergency) {
                selectedType[0] = "EMERGENCY_FUND";
                etEmoji.setText("🚨");
                etTitle.setHint("e.g. 6-Month Emergency Cushion");
                etProvider.setHint("Bank account / FD");
            } else if (v == pillInvestment) {
                selectedType[0] = "INVESTMENT";
                etEmoji.setText("💼");
                etTitle.setHint("e.g. Gold ETF / Stocks");
                etProvider.setHint("Broker / AMC");
            } else {
                selectedType[0] = "CUSTOM";
                etEmoji.setText("✨");
                etTitle.setHint("e.g. Custom Savings Goal");
                etProvider.setHint("Provider (optional)");
            }
        };

        if (pillRd != null) pillRd.setOnClickListener(pillListener);
        if (pillSip != null) pillSip.setOnClickListener(pillListener);
        if (pillTrip != null) pillTrip.setOnClickListener(pillListener);
        if (pillEmergency != null) pillEmergency.setOnClickListener(pillListener);
        if (pillInvestment != null) pillInvestment.setOnClickListener(pillListener);
        if (pillCustom != null) pillCustom.setOnClickListener(pillListener);

        new AlertDialog.Builder(this)
                .setTitle("Create Financial Commitment")
                .setView(dialogView)
                .setPositiveButton("Create Plan", (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    String emoji = etEmoji.getText().toString().trim();
                    String provider = etProvider.getText().toString().trim();
                    String targetStr = etTarget.getText().toString().trim();
                    String initialStr = etInitial.getText().toString().trim();
                    String monthlyStr = etMonthly.getText().toString().trim();
                    String nextDateStr = etNextDate.getText().toString().trim();
                    String targetDate = etTargetDate.getText().toString().trim();
                    String frequency = spinnerFreq.getSelectedItem().toString().toUpperCase(Locale.ROOT);

                    if (TextUtils.isEmpty(title)) {
                        Toast.makeText(this, "Plan name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double targetAmount = 0.0;
                    if (!targetStr.isEmpty()) {
                        try { targetAmount = Double.parseDouble(targetStr); } catch (Exception ignored) {}
                    }

                    double initialAlloc = 0.0;
                    if (!initialStr.isEmpty()) {
                        try { initialAlloc = Double.parseDouble(initialStr); } catch (Exception ignored) {}
                    }

                    double monthlyContrib = 0.0;
                    if (!monthlyStr.isEmpty()) {
                        try { monthlyContrib = Double.parseDouble(monthlyStr); } catch (Exception ignored) {}
                    }

                    SavingsPlanEntity plan = new SavingsPlanEntity(
                            title, selectedType[0], provider.isEmpty() ? null : provider,
                            emoji.isEmpty() ? SavingsPlanEntity.getDefaultEmoji(selectedType[0]) : emoji,
                            targetAmount, initialAlloc, monthlyContrib, frequency,
                            nextDateStr.isEmpty() ? null : nextDateStr, targetDate.isEmpty() ? null : targetDate
                    );

                    final double finalInitialAlloc = initialAlloc;
                    Executors.newSingleThreadExecutor().execute(() -> {
                        long planId = LocalTransactionDatabase.getInstance(this).savingsPlanDao().insert(plan);
                        if (finalInitialAlloc > 0) {
                            String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                            LocalTransactionDatabase.getInstance(this).savingsPlanDao().insertContribution(
                                    new PlanContributionEntity(planId, finalInitialAlloc, todayIso, "Initial allocation")
                            );
                        }
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Plan created!", Toast.LENGTH_SHORT).show();
                            loadPlansData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAllocateFundsDialog(SavingsPlanEntity plan) {
        EditText input = new EditText(this);
        input.setHint("Amount to allocate (₹)");
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Allocate Money to " + plan.title)
                .setMessage("Move money from your unallocated savings into this plan (this is an internal transfer, not an expense):")
                .setView(input)
                .setPositiveButton("Allocate", (d, w) -> {
                    String valStr = input.getText().toString().trim();
                    if (valStr.isEmpty()) return;

                    double val;
                    try {
                        val = Double.parseDouble(valStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Executors.newSingleThreadExecutor().execute(() -> {
                        plan.currentAmount += val;
                        String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
                        LocalTransactionDatabase.getInstance(this).savingsPlanDao().update(plan);
                        LocalTransactionDatabase.getInstance(this).savingsPlanDao().insertContribution(
                                new PlanContributionEntity(plan.id, val, todayIso, "Internal allocation")
                        );
                        runOnUiThread(() -> {
                            Toast.makeText(this, CurrencyHelper.formatRupee(val) + " allocated to " + plan.title, Toast.LENGTH_SHORT).show();
                            loadPlansData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPlanOptionsDialog(SavingsPlanEntity plan) {
        String[] options = {"Add Money (Internal Allocation)", "Mark as Completed", "Delete"};

        new AlertDialog.Builder(this)
                .setTitle(plan.iconEmoji + " " + plan.title)
                .setItems(options, (d, which) -> {
                    if (which == 0) showAllocateFundsDialog(plan);
                    else if (which == 1) markPlanCompleted(plan);
                    else if (which == 2) deletePlan(plan);
                })
                .show();
    }

    private void markPlanCompleted(SavingsPlanEntity plan) {
        Executors.newSingleThreadExecutor().execute(() -> {
            plan.status = "COMPLETED";
            LocalTransactionDatabase.getInstance(this).savingsPlanDao().update(plan);
            runOnUiThread(() -> {
                Toast.makeText(this, "Plan marked as completed! 🎉", Toast.LENGTH_SHORT).show();
                loadPlansData();
            });
        });
    }

    private void deletePlan(SavingsPlanEntity plan) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase.getInstance(this).savingsPlanDao().delete(plan);
            runOnUiThread(() -> {
                Toast.makeText(this, "Plan removed", Toast.LENGTH_SHORT).show();
                loadPlansData();
            });
        });
    }

    private class PlansAdapter extends RecyclerView.Adapter<PlansAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_savings_plan, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SavingsPlanEntity plan = currentPlans.get(position);

            holder.tvEmoji.setText(plan.iconEmoji);
            holder.tvTitle.setText(plan.title);

            String subtext = (plan.provider != null && !plan.provider.isEmpty()) ? plan.provider + " • " : "";
            subtext += (plan.frequency != null ? plan.frequency : "Monthly");
            if (plan.monthlyContribution > 0) {
                subtext += " • " + CurrencyHelper.formatRupee(plan.monthlyContribution);
            }
            holder.tvTargetDate.setText(subtext);

            int progress = (int) Math.round(plan.getProgressPercentage());
            holder.tvPercentage.setText(progress + "%");
            holder.progressBar.setProgress(progress);

            if (plan.targetAmount > 0) {
                holder.tvSavedAmount.setText(CurrencyHelper.formatRupee(plan.currentAmount) + " / " + CurrencyHelper.formatRupee(plan.targetAmount));
                holder.tvRemainingAmount.setText(CurrencyHelper.formatRupee(plan.getRemainingAmount()) + " left");
            } else {
                holder.tvSavedAmount.setText(CurrencyHelper.formatRupee(plan.currentAmount) + " accumulated");
                holder.tvRemainingAmount.setText("Active");
            }

            if (plan.isContributionOverdue() && plan.monthlyContribution > 0) {
                holder.layoutPlanAlert.setVisibility(View.VISIBLE);
                holder.tvPlanAlertText.setText("⚠️ " + plan.title + " contribution expected around " + plan.nextContributionDate + " not detected yet");
            } else {
                holder.layoutPlanAlert.setVisibility(View.GONE);
            }

            if (plan.nextContributionDate != null && !plan.nextContributionDate.isEmpty()) {
                holder.tvMonthlyPlanDesc.setText("💡 Next: " + plan.nextContributionDate + " • " + CurrencyHelper.formatRupee(plan.monthlyContribution));
            } else if (plan.monthlyContribution > 0) {
                holder.tvMonthlyPlanDesc.setText("💡 Monthly Plan: " + CurrencyHelper.formatRupee(plan.monthlyContribution) + "/mo");
            } else {
                holder.tvMonthlyPlanDesc.setText("💡 Target: " + (plan.targetDate != null ? plan.targetDate : "Flexible"));
            }

            holder.btnAllocate.setOnClickListener(v -> showAllocateFundsDialog(plan));
            holder.itemView.setOnClickListener(v -> showPlanOptionsDialog(plan));
        }

        @Override
        public int getItemCount() {
            return currentPlans.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvEmoji, tvTitle, tvTargetDate, tvPercentage;
            ProgressBar progressBar;
            TextView tvSavedAmount, tvRemainingAmount;
            TextView tvMonthlyPlanDesc, btnAllocate;
            LinearLayout layoutPlanAlert;
            TextView tvPlanAlertText;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvEmoji = itemView.findViewById(R.id.tv_plan_emoji);
                tvTitle = itemView.findViewById(R.id.tv_plan_title);
                tvTargetDate = itemView.findViewById(R.id.tv_plan_target_date);
                tvPercentage = itemView.findViewById(R.id.tv_plan_percentage);
                progressBar = itemView.findViewById(R.id.progress_plan);
                tvSavedAmount = itemView.findViewById(R.id.tv_saved_amount);
                tvRemainingAmount = itemView.findViewById(R.id.tv_remaining_amount);
                tvMonthlyPlanDesc = itemView.findViewById(R.id.tv_monthly_plan_desc);
                btnAllocate = itemView.findViewById(R.id.btn_allocate_funds);
                layoutPlanAlert = itemView.findViewById(R.id.layout_plan_alert);
                tvPlanAlertText = itemView.findViewById(R.id.tv_plan_alert_text);
            }
        }
    }
}
