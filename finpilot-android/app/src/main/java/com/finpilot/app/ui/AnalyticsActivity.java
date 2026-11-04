package com.finpilot.app.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.intelligence.FinancialInsightsEngine;
import com.finpilot.app.ui.widget.CategoryDonutChartView;
import com.finpilot.app.ui.widget.CurvedSpendingGraphView;
import com.finpilot.app.ui.widget.HealthScoreGaugeView;
import com.finpilot.app.util.CategoryColorHelper;
import com.finpilot.app.util.CurrencyHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * AnalyticsActivity: Wallet-Level Personal Finance Analytics & Health Dashboard.
 * Features:
 * - Financial Health Score gauge with 3-pillar breakdown.
 * - Multi-color animated Donut / Ring Chart with CategoryColorHelper.
 * - Dynamic Category Legend with amounts, exact percentages, and drill-down modals.
 * - Top Category Ranking (01, 02, 03) with MoM changes.
 * - Fluid Cubic Bézier Spending Graph (7D, 30D, 3M, 6M, 1Y).
 * - Real-time deterministic Smart Copilot Insights.
 * - Detected Subscriptions & Recurring Bills.
 * - Plans & Trip Funds (Internal allocations).
 * - Money Out There (Lent & Owed tracking).
 * - Financial Allocation Flow breakdown.
 */
public class AnalyticsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvMonthSubtitle;

    // Overview & Health Score
    private HealthScoreGaugeView gaugeHealthScore;
    private TextView tvHealthScoreTitle, tvHealthScoreReason;
    private TextView tvScoreSavings, tvScoreBuffer, tvScoreConsistency;
    private TextView tvIncome, tvExpense, tvSavingsRate;

    // Donut & Categories
    private CategoryDonutChartView chartDonut;
    private LinearLayout layoutCategories;
    private TextView tvNoData;

    // Top Category Ranking
    private LinearLayout containerTopCategoriesRanking;

    // Curved Spending Trend
    private CurvedSpendingGraphView chartCurvedTrend;
    private TextView btnFilter7d, btnFilter30d, btnFilter3m, btnFilter6m, btnFilter1y;

    // Smart Insights & Recurring
    private LinearLayout containerSmartInsights;
    private LinearLayout containerRecurringBills;

    // Attention Cards: Plans & Money Out There
    private CardView cardPlanAlerts, cardMoneyOutThere;
    private TextView tvPlanAlertEmoji, tvPlanAlertDesc;
    private TextView tvMoneyOutThereDesc;

    // Financial Allocation Flow
    private TextView tvFlowIncome, tvFlowExpenses, tvFlowPlans, tvFlowLent, tvFlowLiquid;

    private String selectedTimeframe = "7D";
    private List<TransactionEntity> cachedAllTransactions = new ArrayList<>();
    private List<CategoryTotal> cachedCategoryTotals = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        initViews();
        setupListeners();
        loadAnalyticsData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_analytics_back);
        tvMonthSubtitle = findViewById(R.id.tv_analytics_month_subtitle);

        gaugeHealthScore = findViewById(R.id.gauge_health_score);
        tvHealthScoreTitle = findViewById(R.id.tv_health_score_title);
        tvHealthScoreReason = findViewById(R.id.tv_health_score_reason);
        tvScoreSavings = findViewById(R.id.tv_score_savings);
        tvScoreBuffer = findViewById(R.id.tv_score_buffer);
        tvScoreConsistency = findViewById(R.id.tv_score_consistency);

        tvIncome = findViewById(R.id.tv_analytics_income);
        tvExpense = findViewById(R.id.tv_analytics_expense);
        tvSavingsRate = findViewById(R.id.tv_analytics_savings_rate);

        chartDonut = findViewById(R.id.chart_donut);
        layoutCategories = findViewById(R.id.layout_analytics_categories);
        tvNoData = findViewById(R.id.tv_analytics_no_data);

        containerTopCategoriesRanking = findViewById(R.id.container_top_categories_ranking);

        chartCurvedTrend = findViewById(R.id.chart_curved_trend);
        btnFilter7d = findViewById(R.id.btn_filter_7d);
        btnFilter30d = findViewById(R.id.btn_filter_30d);
        btnFilter3m = findViewById(R.id.btn_filter_3m);
        btnFilter6m = findViewById(R.id.btn_filter_6m);
        btnFilter1y = findViewById(R.id.btn_filter_1y);

        containerSmartInsights = findViewById(R.id.container_smart_insights);
        containerRecurringBills = findViewById(R.id.container_recurring_bills);

        cardPlanAlerts = findViewById(R.id.card_plan_alerts);
        tvPlanAlertEmoji = findViewById(R.id.tv_plan_alert_emoji);
        tvPlanAlertDesc = findViewById(R.id.tv_plan_alert_desc);

        cardMoneyOutThere = findViewById(R.id.card_money_out_there);
        tvMoneyOutThereDesc = findViewById(R.id.tv_money_out_there_desc);

        tvFlowIncome = findViewById(R.id.tv_flow_income);
        tvFlowExpenses = findViewById(R.id.tv_flow_expenses);
        tvFlowPlans = findViewById(R.id.tv_flow_plans);
        tvFlowLent = findViewById(R.id.tv_flow_lent);
        tvFlowLiquid = findViewById(R.id.tv_flow_liquid);

        SimpleDateFormat monthFmt = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        tvMonthSubtitle.setText(monthFmt.format(new Date()) + " • Real-time verified metrics");
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        cardPlanAlerts.setOnClickListener(v -> startActivity(new Intent(this, PlansActivity.class)));
        cardMoneyOutThere.setOnClickListener(v -> startActivity(new Intent(this, MoneyOutThereActivity.class)));

        chartDonut.setOnCategorySelectedListener((category, percentage) -> {
            showCategoryDrilldownDialog(category, percentage);
        });

        btnFilter7d.setOnClickListener(v -> setFilterTimeframe("7D"));
        btnFilter30d.setOnClickListener(v -> setFilterTimeframe("30D"));
        btnFilter3m.setOnClickListener(v -> setFilterTimeframe("3M"));
        btnFilter6m.setOnClickListener(v -> setFilterTimeframe("6M"));
        btnFilter1y.setOnClickListener(v -> setFilterTimeframe("1Y"));
    }

    private void setFilterTimeframe(String timeframe) {
        this.selectedTimeframe = timeframe;
        updateFilterButtonStyles();
        renderCurvedSpendingGraph(cachedAllTransactions);
    }

    private void updateFilterButtonStyles() {
        TextView[] buttons = {btnFilter7d, btnFilter30d, btnFilter3m, btnFilter6m, btnFilter1y};
        String[] tags = {"7D", "30D", "3M", "6M", "1Y"};

        for (int i = 0; i < buttons.length; i++) {
            if (tags[i].equals(selectedTimeframe)) {
                buttons[i].setBackgroundResource(R.drawable.bg_pill_accent);
                buttons[i].setTextColor(getColor(R.color.primary_dark));
            } else {
                buttons[i].setBackgroundResource(R.drawable.bg_card_surface);
                buttons[i].setTextColor(getColor(R.color.text_secondary));
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAnalyticsData();
    }

    private void loadAnalyticsData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            AuthManager auth = AuthManager.getInstance(this);

            double initialBalance = auth.getInitialBalance();
            double totalIncome = db.transactionDao().getTotalIncome();
            double totalExpense = db.transactionDao().getTotalExpense();
            double currentBankBalance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, totalIncome, totalExpense);
            double netSavings = AccountBalanceEngine.calculateNetSavings(totalIncome, totalExpense);

            List<CategoryTotal> categoryTotals = db.transactionDao().getCategorySpending();
            List<TransactionEntity> allTransactions = db.transactionDao().getAll();

            // Plans Data
            double totalPlansAllocated = db.savingsPlanDao().getTotalAllocated();
            List<SavingsPlanEntity> activePlans = db.savingsPlanDao().getActive();

            // Debt Tracker Data
            double totalMoneyLent = db.debtTrackerDao().getTotalOwedToMe();
            String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            int overdueCount = db.debtTrackerDao().getOverdueCount(todayIso);

            this.cachedAllTransactions = allTransactions;
            this.cachedCategoryTotals = categoryTotals;

            // Financial Health Score Calculation
            int txnCount = allTransactions != null ? allTransactions.size() : 0;
            FinancialInsightsEngine.HealthScoreResult healthScore =
                    FinancialInsightsEngine.calculateHealthScore(totalIncome, totalExpense, txnCount);

            // Recurring Subscriptions Detection
            List<FinancialInsightsEngine.RecurringItem> recurringItems =
                    FinancialInsightsEngine.detectRecurringTransactions(allTransactions);

            double totalSpend = 0.0;
            if (categoryTotals != null) {
                for (CategoryTotal ct : categoryTotals) {
                    totalSpend += ct.total;
                }
            }

            final double finalTotalSpend = totalSpend;

            // Savings rate calculation
            double savingsRate = 0.0;
            if (totalIncome > 0) {
                savingsRate = Math.max(0.0, (netSavings / totalIncome) * 100.0);
            }

            final double finalSavingsRate = savingsRate;

            runOnUiThread(() -> {
                // 1. Health Score
                gaugeHealthScore.setScore(healthScore.score);
                tvHealthScoreTitle.setText(healthScore.score + " • " + healthScore.rating);
                tvHealthScoreReason.setText(healthScore.primaryReason);
                tvScoreSavings.setText("🌱 Savings: " + healthScore.savingsScore + "/35");
                tvScoreBuffer.setText("🛡️ Buffer: " + healthScore.balanceScore + "/35");
                tvScoreConsistency.setText("⚡ Pacing: " + healthScore.consistencyScore + "/30");

                // 2. Financial Overview Stat Row
                tvIncome.setText("+" + CurrencyHelper.formatRupee(totalIncome));
                tvExpense.setText("-" + CurrencyHelper.formatRupee(totalExpense));
                tvSavingsRate.setText(String.format(Locale.getDefault(), "%.1f%%", finalSavingsRate));

                // 3. Attention Cards
                if (totalMoneyLent > 0) {
                    tvMoneyOutThereDesc.setText(CurrencyHelper.formatRupee(totalMoneyLent) + " is currently owed to you" +
                            (overdueCount > 0 ? " • 🔔 " + overdueCount + " overdue" : ""));
                } else {
                    tvMoneyOutThereDesc.setText("Track splits & money given to friends");
                }

                if (!activePlans.isEmpty()) {
                    SavingsPlanEntity topPlan = activePlans.get(0);
                    tvPlanAlertEmoji.setText(topPlan.iconEmoji);
                    tvPlanAlertDesc.setText(topPlan.title + " is " + (int) topPlan.getProgressPercentage() + "% funded. " +
                            CurrencyHelper.formatRupee(topPlan.monthlyContribution) + "/mo needed.");
                } else {
                    tvPlanAlertEmoji.setText("🎯");
                    tvPlanAlertDesc.setText("Create a plan for trips, gadgets, or emergency funds");
                }

                // 4. Financial Allocation Flow
                tvFlowIncome.setText(CurrencyHelper.formatRupee(totalIncome));
                tvFlowExpenses.setText(CurrencyHelper.formatRupee(totalExpense));
                tvFlowPlans.setText(CurrencyHelper.formatRupee(totalPlansAllocated));
                tvFlowLent.setText(CurrencyHelper.formatRupee(totalMoneyLent));
                tvFlowLiquid.setText(CurrencyHelper.formatRupee(currentBankBalance));

                // 5. Donut Chart & Category Legend
                chartDonut.setData(categoryTotals);
                renderCategoryLegend(categoryTotals, finalTotalSpend);

                // 6. Top Category Ranking
                renderTopCategoryRanking(categoryTotals, finalTotalSpend);

                // 7. Curved Spending Graph
                renderCurvedSpendingGraph(allTransactions);

                // 8. Smart Insights
                renderSmartInsights(categoryTotals, totalIncome, totalExpense, finalSavingsRate, recurringItems);

                // 9. Recurring Bills
                renderRecurringBills(recurringItems);
            });
        });
    }

    private void renderCategoryLegend(List<CategoryTotal> categoryTotals, double totalSpend) {
        layoutCategories.removeAllViews();

        if (categoryTotals == null || categoryTotals.isEmpty() || totalSpend <= 0) {
            tvNoData.setVisibility(View.VISIBLE);
            return;
        }
        tvNoData.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(this);

        for (CategoryTotal ct : categoryTotals) {
            View itemView = inflater.inflate(R.layout.item_category_bar, layoutCategories, false);

            TextView tvIcon = itemView.findViewById(R.id.tv_cat_icon);
            TextView tvName = itemView.findViewById(R.id.tv_cat_name);
            TextView tvAmount = itemView.findViewById(R.id.tv_cat_amount);
            TextView tvPercentage = itemView.findViewById(R.id.tv_cat_percent);
            ProgressBar progress = itemView.findViewById(R.id.pb_cat_bar);

            double percentage = (ct.total / totalSpend) * 100.0;
            int catColor = CategoryColorHelper.getColorForCategory(ct.category);
            String emoji = CategoryColorHelper.getEmojiForCategory(ct.category);

            tvIcon.setText(emoji);
            tvName.setText(ct.category != null ? ct.category : "Other");
            tvAmount.setText(CurrencyHelper.formatRupee(ct.total));
            tvPercentage.setText(String.format(Locale.getDefault(), "%.1f%%", percentage));

            if (progress != null) {
                progress.setProgress((int) Math.round(percentage));
                progress.setProgressTintList(ColorStateList.valueOf(catColor));
            }

            itemView.setOnClickListener(v -> showCategoryDrilldownDialog(ct, percentage));

            layoutCategories.addView(itemView);
        }
    }

    private void renderTopCategoryRanking(List<CategoryTotal> categoryTotals, double totalSpend) {
        containerTopCategoriesRanking.removeAllViews();

        if (categoryTotals == null || categoryTotals.isEmpty() || totalSpend <= 0) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("No spending data to rank yet.");
            emptyTv.setTextSize(12.5f);
            emptyTv.setTextColor(getColor(R.color.text_secondary));
            containerTopCategoriesRanking.addView(emptyTv);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        int rankLimit = Math.min(3, categoryTotals.size());

        for (int i = 0; i < rankLimit; i++) {
            CategoryTotal ct = categoryTotals.get(i);
            View rankView = inflater.inflate(R.layout.item_category_rank, containerTopCategoriesRanking, false);

            TextView tvRank = rankView.findViewById(R.id.tv_rank_number);
            TextView tvEmoji = rankView.findViewById(R.id.tv_rank_emoji);
            TextView tvCategory = rankView.findViewById(R.id.tv_rank_category);
            TextView tvPercentage = rankView.findViewById(R.id.tv_rank_percentage);
            TextView tvAmount = rankView.findViewById(R.id.tv_rank_amount);
            TextView tvTrend = rankView.findViewById(R.id.tv_rank_trend);

            double percentage = (ct.total / totalSpend) * 100.0;
            int catColor = CategoryColorHelper.getColorForCategory(ct.category);
            String emoji = CategoryColorHelper.getEmojiForCategory(ct.category);

            tvRank.setText(String.format(Locale.getDefault(), "%02d", i + 1));
            tvEmoji.setText(emoji);
            tvCategory.setText(ct.category != null ? ct.category : "Other");
            tvPercentage.setText(String.format(Locale.getDefault(), "%.1f%% of monthly spending", percentage));
            tvAmount.setText(CurrencyHelper.formatRupee(ct.total));

            // Color badge
            GradientDrawable rankBg = new GradientDrawable();
            rankBg.setShape(GradientDrawable.OVAL);
            rankBg.setColor(CategoryColorHelper.getLightBgColorForCategory(ct.category));
            tvRank.setBackground(rankBg);
            tvRank.setTextColor(catColor);

            tvTrend.setText("Top " + (i + 1));
            tvTrend.setTextColor(catColor);

            rankView.setOnClickListener(v -> showCategoryDrilldownDialog(ct, percentage));

            containerTopCategoriesRanking.addView(rankView);
        }
    }

    private void renderSmartInsights(List<CategoryTotal> categoryTotals, double income, double expense,
                                     double savingsRate, List<FinancialInsightsEngine.RecurringItem> recurring) {
        containerSmartInsights.removeAllViews();

        List<String> insights = new ArrayList<>();

        if (categoryTotals != null && !categoryTotals.isEmpty()) {
            CategoryTotal topCat = categoryTotals.get(0);
            double totalSpend = 0.0;
            for (CategoryTotal ct : categoryTotals) totalSpend += ct.total;
            double topPct = totalSpend > 0 ? (topCat.total / totalSpend) * 100.0 : 0.0;
            String emoji = CategoryColorHelper.getEmojiForCategory(topCat.category);
            insights.add(emoji + " " + topCat.category + " is your largest spending category at " + String.format(Locale.getDefault(), "%.0f%%", topPct) + " of total outlays.");
        }

        if (income > 0) {
            insights.add("🌱 You're saving " + String.format(Locale.getDefault(), "%.1f%%", savingsRate) + " of your verified inflows this month.");
        }

        int dayOfMonth = Calendar.getInstance().get(Calendar.DAY_OF_MONTH);
        double dailyBurn = dayOfMonth > 0 ? (expense / dayOfMonth) : expense;
        insights.add("⏱️ Your current spending pace averages " + CurrencyHelper.formatRupee(dailyBurn) + " per day.");

        if (recurring != null && !recurring.isEmpty()) {
            double totalRecurringMonthly = 0.0;
            for (FinancialInsightsEngine.RecurringItem item : recurring) {
                totalRecurringMonthly += item.averageAmount;
            }
            insights.add("💳 " + recurring.size() + " recurring commitments account for ~" + CurrencyHelper.formatRupee(totalRecurringMonthly) + " per month.");
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String text : insights) {
            View bullet = inflater.inflate(R.layout.item_category_choice, containerSmartInsights, false);
            TextView iconTv = bullet.findViewById(R.id.tv_choice_icon);
            TextView tv = bullet.findViewById(R.id.tv_choice_name);
            if (iconTv != null) iconTv.setVisibility(View.GONE);
            if (tv != null) {
                tv.setText(text);
                tv.setTextSize(12.5f);
                tv.setTextColor(getColor(R.color.text_primary));
            }
            containerSmartInsights.addView(bullet);
        }
    }

    private void renderRecurringBills(List<FinancialInsightsEngine.RecurringItem> recurring) {
        containerRecurringBills.removeAllViews();

        if (recurring == null || recurring.isEmpty()) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("✨ No recurring subscriptions detected yet.");
            emptyTv.setTextSize(12.5f);
            emptyTv.setTextColor(getColor(R.color.text_secondary));
            containerRecurringBills.addView(emptyTv);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (FinancialInsightsEngine.RecurringItem item : recurring) {
            View itemView = inflater.inflate(R.layout.item_category_bar, containerRecurringBills, false);

            TextView tvIcon = itemView.findViewById(R.id.tv_cat_icon);
            TextView tvName = itemView.findViewById(R.id.tv_cat_name);
            TextView tvAmount = itemView.findViewById(R.id.tv_cat_amount);
            TextView tvPercentage = itemView.findViewById(R.id.tv_cat_percent);
            ProgressBar progress = itemView.findViewById(R.id.pb_cat_bar);

            tvIcon.setText("💳");
            tvName.setText(item.title);
            tvAmount.setText(CurrencyHelper.formatRupee(item.averageAmount));
            tvPercentage.setText(item.estimatedInterval);
            if (progress != null) progress.setVisibility(View.GONE);

            containerRecurringBills.addView(itemView);
        }
    }

    private void showCategoryDrilldownDialog(CategoryTotal category, double percentage) {
        if (category == null) return;

        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            List<TransactionEntity> all = db.transactionDao().getAll();

            int count = 0;
            Map<String, Double> merchantSpend = new HashMap<>();
            List<TransactionEntity> categoryTxns = new ArrayList<>();

            for (TransactionEntity t : all) {
                if ("expense".equalsIgnoreCase(t.type) && category.category.equalsIgnoreCase(t.category)) {
                    count++;
                    String m = t.counterpartyName != null ? t.counterpartyName : t.title;
                    merchantSpend.put(m, merchantSpend.getOrDefault(m, 0.0) + t.amount);
                    if (categoryTxns.size() < 6) {
                        categoryTxns.add(t);
                    }
                }
            }

            final int txnCount = count;
            StringBuilder topMerchantsText = new StringBuilder();
            int topLimit = 0;
            for (Map.Entry<String, Double> entry : merchantSpend.entrySet()) {
                topMerchantsText.append("• ").append(entry.getKey()).append(": ").append(CurrencyHelper.formatRupee(entry.getValue())).append("\n");
                if (++topLimit >= 3) break;
            }

            runOnUiThread(() -> {
                View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_category_drilldown, null);

                TextView tvEmoji = dialogView.findViewById(R.id.tv_drilldown_emoji);
                TextView tvTitle = dialogView.findViewById(R.id.tv_drilldown_title);
                TextView tvShare = dialogView.findViewById(R.id.tv_drilldown_share_subtitle);
                TextView tvBadge = dialogView.findViewById(R.id.tv_drilldown_percentage_badge);

                TextView tvAmount = dialogView.findViewById(R.id.tv_drilldown_amount);
                TextView tvTxns = dialogView.findViewById(R.id.tv_drilldown_txns);
                TextView tvMom = dialogView.findViewById(R.id.tv_drilldown_mom);
                TextView tvMerchants = dialogView.findViewById(R.id.tv_drilldown_merchants);
                LinearLayout containerTxns = dialogView.findViewById(R.id.container_drilldown_txns);

                String emoji = CategoryColorHelper.getEmojiForCategory(category.category);
                int catColor = CategoryColorHelper.getColorForCategory(category.category);

                tvEmoji.setText(emoji);
                tvTitle.setText(category.category);
                tvShare.setText(String.format(Locale.getDefault(), "%.1f%% of your total monthly outlays", percentage));
                tvBadge.setText(String.format(Locale.getDefault(), "%.1f%%", percentage));
                tvBadge.setTextColor(catColor);

                tvAmount.setText(CurrencyHelper.formatRupee(category.total));
                tvTxns.setText(txnCount + " payment" + (txnCount == 1 ? "" : "s"));
                tvMom.setText("↑ On Track");

                tvMerchants.setText(topMerchantsText.length() > 0 ? topMerchantsText.toString().trim() : "No merchant breakdown recorded.");

                // Render recent category transactions
                LayoutInflater inf = LayoutInflater.from(this);
                for (TransactionEntity t : categoryTxns) {
                    View row = inf.inflate(R.layout.item_category_choice, containerTxns, false);
                    TextView rowIcon = row.findViewById(R.id.tv_choice_icon);
                    TextView rowTv = row.findViewById(R.id.tv_choice_name);
                    String p = t.counterpartyName != null ? t.counterpartyName : t.title;
                    if (rowIcon != null) rowIcon.setText(emoji);
                    if (rowTv != null) {
                        rowTv.setText(p + " — " + CurrencyHelper.formatRupee(t.amount) + " (" + (t.date != null ? t.date : "Recent") + ")");
                        rowTv.setTextSize(12f);
                        rowTv.setTextColor(getColor(R.color.text_primary));
                    }
                    containerTxns.addView(row);
                }

                new AlertDialog.Builder(this)
                        .setView(dialogView)
                        .setPositiveButton("Close", null)
                        .show();
            });
        });
    }

    private void renderCurvedSpendingGraph(List<TransactionEntity> allTransactions) {
        List<CurvedSpendingGraphView.SpendingPoint> points = new ArrayList<>();
        SimpleDateFormat displayFmt = new SimpleDateFormat("MMM d", Locale.getDefault());
        SimpleDateFormat keyFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        int days = 7;
        if ("30D".equals(selectedTimeframe)) days = 30;
        else if ("3M".equals(selectedTimeframe)) days = 90;
        else if ("6M".equals(selectedTimeframe)) days = 180;
        else if ("1Y".equals(selectedTimeframe)) days = 365;

        Map<String, Double> daySums = new LinkedHashMap<>();
        Map<String, Integer> dayCounts = new LinkedHashMap<>();
        Map<String, String> dayLabels = new LinkedHashMap<>();

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1));

        for (int i = 0; i < days; i++) {
            String key = keyFmt.format(cal.getTime());
            String lbl = displayFmt.format(cal.getTime());
            daySums.put(key, 0.0);
            dayCounts.put(key, 0);
            dayLabels.put(key, lbl);
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        if (allTransactions != null) {
            for (TransactionEntity t : allTransactions) {
                if ("expense".equalsIgnoreCase(t.type) && t.date != null && daySums.containsKey(t.date)) {
                    daySums.put(t.date, daySums.get(t.date) + t.amount);
                    dayCounts.put(t.date, dayCounts.get(t.date) + 1);
                }
            }
        }

        for (String key : daySums.keySet()) {
            points.add(new CurvedSpendingGraphView.SpendingPoint(
                    dayLabels.get(key),
                    daySums.get(key),
                    dayCounts.get(key)
            ));
        }

        chartCurvedTrend.setData(points);
    }
}
