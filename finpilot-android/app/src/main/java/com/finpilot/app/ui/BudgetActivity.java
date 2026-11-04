package com.finpilot.app.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.finpilot.app.R;
import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.util.CurrencyHelper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Budgeting & Spending Targets Activity for FinPilot with Copilot Coach Alerts.
 */
public class BudgetActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private Button btnEditBudget;
    private TextView tvBudgetBadge, tvBudgetSpentMain, tvBudgetLimitText, tvBudgetRemainingText;
    private TextView tvAlertTitle, tvAlertIcon, tvAlertMessage;
    private ProgressBar pbOverallBudget;
    private LinearLayout layoutCategoryBudgets;

    private SharedPreferences prefs;
    private double monthlyBudget = 25000.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        prefs = getSharedPreferences("finpilot_budget_prefs", Context.MODE_PRIVATE);
        monthlyBudget = prefs.getFloat("monthly_limit", 25000.0f);

        btnBack                = findViewById(R.id.btn_budget_back);
        btnEditBudget          = findViewById(R.id.btn_edit_budget);
        tvBudgetBadge          = findViewById(R.id.tv_budget_badge);
        tvBudgetSpentMain      = findViewById(R.id.tv_budget_spent_main);
        tvBudgetLimitText      = findViewById(R.id.tv_budget_limit_text);
        tvBudgetRemainingText  = findViewById(R.id.tv_budget_remaining_text);
        tvAlertTitle           = findViewById(R.id.tv_alert_title);
        tvAlertIcon            = findViewById(R.id.tv_alert_icon);
        tvAlertMessage         = findViewById(R.id.tv_alert_message);
        pbOverallBudget        = findViewById(R.id.pb_overall_budget);
        layoutCategoryBudgets  = findViewById(R.id.layout_category_budgets);

        btnBack.setOnClickListener(v -> finish());
        btnEditBudget.setOnClickListener(v -> showEditBudgetDialog());

        loadBudgetData();
    }

    private void showEditBudgetDialog() {
        EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setHint("e.g. 25000");
        input.setText(String.valueOf((int) monthlyBudget));

        new AlertDialog.Builder(this)
                .setTitle("Set Monthly Spending Limit")
                .setMessage("Enter your target monthly budget in Rupees:")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    String str = input.getText().toString().trim();
                    try {
                        double val = Double.parseDouble(str);
                        if (val > 0) {
                            monthlyBudget = val;
                            prefs.edit().putFloat("monthly_limit", (float) val).apply();
                            loadBudgetData();
                            Toast.makeText(this, "Budget updated to " + CurrencyHelper.formatRupee(val), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadBudgetData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            double totalExpense = db.transactionDao().getTotalExpense();
            List<CategoryTotal> categoryTotals = db.transactionDao().getCategorySpending();

            double remaining = Math.max(0, monthlyBudget - totalExpense);
            int progress = (int) Math.min(100, Math.round((totalExpense / monthlyBudget) * 100));

            runOnUiThread(() -> {
                tvBudgetSpentMain.setText(CurrencyHelper.formatRupee(totalExpense));
                tvBudgetLimitText.setText("Target Limit: " + CurrencyHelper.formatRupee(monthlyBudget));
                pbOverallBudget.setProgress(progress);

                if (totalExpense > monthlyBudget) {
                    tvBudgetBadge.setText("Exceeded");
                    tvBudgetBadge.setTextColor(ContextCompat.getColor(this, R.color.expense_dark));
                    tvBudgetBadge.setBackgroundResource(R.drawable.bg_badge_expense);
                    tvBudgetRemainingText.setText("Exceeded by " + CurrencyHelper.formatRupee(totalExpense - monthlyBudget));
                    tvBudgetRemainingText.setTextColor(ContextCompat.getColor(this, R.color.expense_color));

                    tvAlertIcon.setText("🚨");
                    tvAlertTitle.setText("Budget Limit Exceeded");
                    tvAlertMessage.setText("Your budget has officially left the chat. Consider slowing discretionary purchases until next month.");
                } else if (progress >= 80) {
                    tvBudgetBadge.setText("Near Limit");
                    tvBudgetBadge.setTextColor(ContextCompat.getColor(this, R.color.warning));
                    tvBudgetBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                    tvBudgetRemainingText.setText(CurrencyHelper.formatRupee(remaining) + " left");
                    tvBudgetRemainingText.setTextColor(ContextCompat.getColor(this, R.color.warning));

                    tvAlertIcon.setText("⚠️");
                    tvAlertTitle.setText("Budget Getting Nervous");
                    tvAlertMessage.setText("You've used " + progress + "% of your limit. Only " + CurrencyHelper.formatRupee(remaining) + " remaining for the month.");
                } else {
                    tvBudgetBadge.setText("On Track");
                    tvBudgetBadge.setTextColor(ContextCompat.getColor(this, R.color.income_dark));
                    tvBudgetBadge.setBackgroundResource(R.drawable.bg_badge_income);
                    tvBudgetRemainingText.setText(CurrencyHelper.formatRupee(remaining) + " left");
                    tvBudgetRemainingText.setTextColor(ContextCompat.getColor(this, R.color.income_color));

                    tvAlertIcon.setText("🟢");
                    tvAlertTitle.setText("Wallet Breathing Peacefully");
                    tvAlertMessage.setText("Nice! You are on pace to finish comfortably under budget. Future-you says thanks.");
                }

                renderCategoryBudgets(categoryTotals);
            });
        });
    }

    private void renderCategoryBudgets(List<CategoryTotal> categoryTotals) {
        layoutCategoryBudgets.removeAllViews();
        if (categoryTotals == null || categoryTotals.isEmpty()) return;

        LayoutInflater inflater = LayoutInflater.from(this);
        Map<String, Double> defaultLimits = new HashMap<>();
        defaultLimits.put("Food & Dining", monthlyBudget * 0.30);
        defaultLimits.put("Shopping", monthlyBudget * 0.25);
        defaultLimits.put("Transport", monthlyBudget * 0.15);
        defaultLimits.put("Bills & Utilities", monthlyBudget * 0.20);
        defaultLimits.put("Other", monthlyBudget * 0.10);

        for (CategoryTotal ct : categoryTotals) {
            View itemView = inflater.inflate(R.layout.item_budget_category, layoutCategoryBudgets, false);

            TextView tvCat   = itemView.findViewById(R.id.tv_item_budget_cat);
            TextView tvSpent = itemView.findViewById(R.id.tv_item_budget_spent);
            ProgressBar pb   = itemView.findViewById(R.id.pb_item_budget_bar);
            TextView tvPct   = itemView.findViewById(R.id.tv_item_budget_percent);
            TextView tvLeft  = itemView.findViewById(R.id.tv_item_budget_remaining);

            double catLimit = defaultLimits.containsKey(ct.category) ? defaultLimits.get(ct.category) : (monthlyBudget * 0.15);
            int pct = (int) Math.min(100, Math.round((ct.total / catLimit) * 100));
            double left = Math.max(0, catLimit - ct.total);

            tvCat.setText(ct.category);
            tvSpent.setText(CurrencyHelper.formatRupee(ct.total) + " / " + CurrencyHelper.formatRupee(catLimit));
            pb.setProgress(pct);
            tvPct.setText(pct + "% used");
            tvLeft.setText(CurrencyHelper.formatRupee(left) + " left");

            if (ct.total > catLimit) {
                tvLeft.setText("Over by " + CurrencyHelper.formatRupee(ct.total - catLimit));
                tvLeft.setTextColor(ContextCompat.getColor(this, R.color.expense_color));
                pb.setProgressTintList(ContextCompat.getColorStateList(this, R.color.expense_color));
            } else if (pct >= 75) {
                tvLeft.setTextColor(ContextCompat.getColor(this, R.color.warning));
                pb.setProgressTintList(ContextCompat.getColorStateList(this, R.color.warning));
            } else {
                tvLeft.setTextColor(ContextCompat.getColor(this, R.color.income_color));
                pb.setProgressTintList(ContextCompat.getColorStateList(this, R.color.primary));
            }

            itemView.setOnClickListener(v -> {
                android.content.Intent intent = new android.content.Intent(this, CategoryDetailActivity.class);
                intent.putExtra("category", ct.category);
                startActivity(intent);
            });

            layoutCategoryBudgets.addView(itemView);
        }
    }
}
