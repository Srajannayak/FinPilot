package com.finpilot.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.database.AccountEntity;
import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.CounterpartyProfileEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.ScheduledPaymentEntity;
import com.finpilot.app.database.SubscriptionEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.ui.AccountsActivity;
import com.finpilot.app.ui.AddTransactionActivity;
import com.finpilot.app.ui.AnalyticsActivity;
import com.finpilot.app.ui.AssistantActivity;
import com.finpilot.app.ui.BudgetActivity;
import com.finpilot.app.ui.MoneyOutThereActivity;
import com.finpilot.app.ui.OnboardingActivity;
import com.finpilot.app.ui.PlansActivity;
import com.finpilot.app.ui.QuickAddBottomSheet;
import com.finpilot.app.ui.ScheduledPaymentsActivity;
import com.finpilot.app.ui.SettingsActivity;
import com.finpilot.app.ui.SubscriptionsActivity;
import com.finpilot.app.ui.TransactionDetailActivity;
import com.finpilot.app.ui.TransactionHistoryActivity;
import com.finpilot.app.ui.TransactionSearchActivity;
import com.finpilot.app.ui.widget.SpendingTrendChartView;
import com.finpilot.app.util.CurrencyHelper;
import com.finpilot.app.util.IconHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Command Center Home Dashboard (White + Light Green Theme).
 */
public class MainActivity extends AppCompatActivity {

    private TextView tvGreeting, tvSubtitle, tvPrivacyBadge;
    private ImageButton btnSettings;

    private CardView cardAttentionHero, cardAllCaughtUp;
    private TextView tvAttentionCount, tvAttentionDesc;
    private Button btnAttentionChooseCat;

    private TextView tvBalance, tvHealthTag, tvSavings, tvIncome, tvExpenses, tvNetSavings;

    private TextView chip7d, chip30d, chip3m;
    private SpendingTrendChartView chartSpending;
    private int currentTrendDays = 7;

    private LinearLayout layoutCategories;
    private TextView tvNoCategories, btnViewAllCategories;

    private TextView btnViewAll;
    private LinearLayout layoutRecentTxns;

    // Plans & Money Out Shortcuts
    private CardView cardHomePlans, cardHomeMoneyOut;
    private TextView tvHomePlansSummary, tvHomeMoneyOutSummary;

    // Accounts, Scheduled & Subscriptions Shortcuts
    private CardView cardHomeAccounts, cardHomeScheduled, cardHomeSubscriptions;
    private TextView tvHomeAccountsSummary, tvHomeScheduledSummary, tvHomeSubscriptionsSummary;

    // Coming Up Section
    private CardView cardComingUp;
    private LinearLayout containerComingUpItems;
    private TextView btnSeeAllComingUp;

    // Safe-To-Spend & Anomaly Alerts
    private LinearLayout cardSafeToSpend, cardSpendingAnomaly;
    private TextView tvSafeToSpendValue, tvAnomalyText;
    private com.finpilot.app.intelligence.SafeToSpendEngine.SafeToSpendResult currentSafeToSpend;

    // Bottom Navigation
    private LinearLayout navTabHome, navTabTransactions, navTabAnalytics, navTabAssistant;
    private FrameLayout navTabAdd;

    private List<TransactionEntity> unreviewedTxns = new ArrayList<>();
    private List<TransactionEntity> recentTxns = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);

        // Check Onboarding
        SharedPreferences onboardPrefs = getSharedPreferences("finpilot_onboarding_prefs", Context.MODE_PRIVATE);
        if (!onboardPrefs.getBoolean("onboarding_completed", false)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        bindViews();
        setupListeners();
    }

    private void bindViews() {
        tvGreeting             = findViewById(R.id.tv_home_greeting);
        tvSubtitle             = findViewById(R.id.tv_home_subtitle);
        tvPrivacyBadge         = findViewById(R.id.tv_home_privacy_badge);
        btnSettings            = findViewById(R.id.btn_home_settings);

        cardHomePlans          = findViewById(R.id.card_home_plans);
        cardHomeMoneyOut       = findViewById(R.id.card_home_money_out);
        tvHomePlansSummary     = findViewById(R.id.tv_home_plans_summary);
        tvHomeMoneyOutSummary  = findViewById(R.id.tv_home_money_out_summary);

        cardHomeAccounts       = findViewById(R.id.card_home_accounts);
        cardHomeScheduled      = findViewById(R.id.card_home_scheduled);
        cardHomeSubscriptions  = findViewById(R.id.card_home_subscriptions);
        tvHomeAccountsSummary  = findViewById(R.id.tv_home_accounts_summary);
        tvHomeScheduledSummary = findViewById(R.id.tv_home_scheduled_summary);
        tvHomeSubscriptionsSummary = findViewById(R.id.tv_home_subscriptions_summary);

        cardComingUp           = findViewById(R.id.card_coming_up);
        containerComingUpItems = findViewById(R.id.container_coming_up_items);
        btnSeeAllComingUp      = findViewById(R.id.btn_see_all_coming_up);

        cardAttentionHero      = findViewById(R.id.card_attention_hero);
        cardAllCaughtUp        = findViewById(R.id.card_all_caught_up);
        tvAttentionCount       = findViewById(R.id.tv_attention_count);
        tvAttentionDesc        = findViewById(R.id.tv_attention_desc);
        btnAttentionChooseCat  = findViewById(R.id.btn_attention_choose_category);

        tvBalance              = findViewById(R.id.tv_home_balance);
        tvHealthTag            = findViewById(R.id.tv_home_health_tag);
        tvSavings              = findViewById(R.id.tv_home_savings);
        tvIncome               = findViewById(R.id.tv_home_income);
        tvExpenses             = findViewById(R.id.tv_home_expenses);
        tvNetSavings           = findViewById(R.id.tv_home_net_savings);

        cardSafeToSpend        = findViewById(R.id.card_safe_to_spend);
        tvSafeToSpendValue     = findViewById(R.id.tv_safe_to_spend_value);
        cardSpendingAnomaly    = findViewById(R.id.card_spending_anomaly);
        tvAnomalyText          = findViewById(R.id.tv_anomaly_text);

        chip7d                 = findViewById(R.id.chip_trend_7d);
        chip30d                = findViewById(R.id.chip_trend_30d);
        chip3m                 = findViewById(R.id.chip_trend_3m);
        chartSpending          = findViewById(R.id.chart_home_spending_trend);

        layoutCategories       = findViewById(R.id.container_home_category_breakdown);
        tvNoCategories         = findViewById(R.id.tv_home_no_categories);
        btnViewAllCategories   = findViewById(R.id.btn_home_view_all_categories);

        btnViewAll             = findViewById(R.id.btn_home_see_all_txns);
        layoutRecentTxns       = findViewById(R.id.container_home_recent_txns);

        navTabHome             = findViewById(R.id.nav_tab_home);
        navTabTransactions     = findViewById(R.id.nav_tab_transactions);
        navTabAdd              = findViewById(R.id.nav_tab_add);
        navTabAnalytics        = findViewById(R.id.nav_tab_analytics);
        navTabAssistant        = findViewById(R.id.nav_tab_assistant);
    }

    private void setupListeners() {
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        if (cardHomePlans != null) {
            cardHomePlans.setOnClickListener(v -> startActivity(new Intent(this, PlansActivity.class)));
        }
        if (cardHomeMoneyOut != null) {
            cardHomeMoneyOut.setOnClickListener(v -> startActivity(new Intent(this, MoneyOutThereActivity.class)));
        }
        if (cardHomeAccounts != null) {
            cardHomeAccounts.setOnClickListener(v -> startActivity(new Intent(this, AccountsActivity.class)));
        }
        if (cardHomeScheduled != null) {
            cardHomeScheduled.setOnClickListener(v -> startActivity(new Intent(this, ScheduledPaymentsActivity.class)));
        }
        if (cardHomeSubscriptions != null) {
            cardHomeSubscriptions.setOnClickListener(v -> startActivity(new Intent(this, SubscriptionsActivity.class)));
        }
        if (btnSeeAllComingUp != null) {
            btnSeeAllComingUp.setOnClickListener(v -> startActivity(new Intent(this, ScheduledPaymentsActivity.class)));
        }
        if (cardSafeToSpend != null) {
            cardSafeToSpend.setOnClickListener(v -> showSafeToSpendBreakdownDialog());
        }

        View.OnClickListener openAttentionFlow = v -> {
            if (!unreviewedTxns.isEmpty()) {
                showCategoryBottomSheet(unreviewedTxns.get(0));
            } else {
                startActivity(new Intent(this, TransactionHistoryActivity.class));
            }
        };
        btnAttentionChooseCat.setOnClickListener(openAttentionFlow);

        if (btnViewAllCategories != null) {
            btnViewAllCategories.setOnClickListener(v -> startActivity(new Intent(this, AnalyticsActivity.class)));
        }

        btnViewAll.setOnClickListener(v -> startActivity(new Intent(this, TransactionHistoryActivity.class)));

        // Trend filter chips
        chip7d.setOnClickListener(v -> setTrendFilter(7, chip7d));
        chip30d.setOnClickListener(v -> setTrendFilter(30, chip30d));
        chip3m.setOnClickListener(v -> setTrendFilter(90, chip3m));

        // Bottom Navigation Bar
        navTabTransactions.setOnClickListener(v -> startActivity(new Intent(this, TransactionHistoryActivity.class)));
        navTabAdd.setOnClickListener(v -> new QuickAddBottomSheet().show(getSupportFragmentManager(), "quick_add"));
        navTabAnalytics.setOnClickListener(v -> startActivity(new Intent(this, AnalyticsActivity.class)));
        navTabAssistant.setOnClickListener(v -> startActivity(new Intent(this, AssistantActivity.class)));
    }

    private void setTrendFilter(int days, TextView activeChip) {
        currentTrendDays = days;
        resetChip(chip7d);
        resetChip(chip30d);
        resetChip(chip3m);

        activeChip.setBackgroundResource(R.drawable.bg_button_primary);
        activeChip.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));

        loadDashboardData();
    }

    private void resetChip(TextView chip) {
        chip.setBackgroundResource(R.drawable.bg_button_secondary);
        chip.setTextColor(ContextCompat.getColor(this, R.color.primary));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreeting();
        loadDashboardData();
    }

    private void updateGreeting() {
        AuthManager auth = AuthManager.getInstance(this);
        String nickname = auth.getNickname();

        Calendar cal = Calendar.getInstance();
        int hour = cal.get(Calendar.HOUR_OF_DAY);
        String timeGreeting;
        if (hour >= 4 && hour < 12) {
            timeGreeting = "👋 Good morning";
        } else if (hour >= 12 && hour < 17) {
            timeGreeting = "👋 Good afternoon";
        } else {
            timeGreeting = "👋 Good evening";
        }

        tvGreeting.setText(timeGreeting + ", " + nickname);
        tvSubtitle.setText("✨ Your money looks healthy today");

        if (auth.isCloudSyncEnabled()) {
            tvPrivacyBadge.setText("Cloud Sync Active ✓");
            tvPrivacyBadge.setTextColor(ContextCompat.getColor(this, R.color.primary));
        } else {
            tvPrivacyBadge.setText("🔒 100% Offline");
            tvPrivacyBadge.setTextColor(ContextCompat.getColor(this, R.color.primary));
        }

        TextView tvNavCoach = findViewById(R.id.tv_nav_coach);
        if (tvNavCoach != null) {
            tvNavCoach.setText(auth.getCompanionName());
        }
    }

    private void loadDashboardData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            double initial = AccountBalanceEngine.getInitialBalance(this);
            double income = db.transactionDao().getTotalIncome();
            double expenses = db.transactionDao().getTotalExpense();
            double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expenses);
            double savings = AccountBalanceEngine.calculateNetSavings(income, expenses);

            List<CategoryTotal> categoryTotals = db.transactionDao().getCategorySpending();
            List<TransactionEntity> allTxns = db.transactionDao().getAll();

            // Unreviewed / Uncategorized items
            unreviewedTxns = new ArrayList<>();
            if (allTxns != null) {
                for (TransactionEntity t : allTxns) {
                    if (t.needsReview || "Uncategorized".equalsIgnoreCase(t.category) || "UNSPECIFIED".equalsIgnoreCase(t.category)) {
                        unreviewedTxns.add(t);
                    }
                }
            }

            recentTxns = (allTxns != null && allTxns.size() > 5)
                    ? allTxns.subList(0, 5) : (allTxns != null ? allTxns : new ArrayList<>());

            // Build Spending Trend Bars for the selected period
            List<SpendingTrendChartView.BarItem> trendBars = buildTrendBars(allTxns, currentTrendDays);

            // Plans & Money Out Data
            double plansAllocated = db.savingsPlanDao().getTotalAllocated();
            int activePlansCount = db.savingsPlanDao().getActive().size();
            double owedToMe = db.debtTrackerDao().getTotalOwedToMe();

            // Accounts, Scheduled & Subscriptions Data
            int accountsCount = db.accountDao().getActive().size();
            double cashBalance = db.accountDao().getCashBalance();
            int scheduledCount = db.scheduledPaymentDao().countActive();
            double monthlyScheduled = db.scheduledPaymentDao().getTotalMonthlyCommitments();
            int subsCount = db.subscriptionDao().countActive();
            double monthlySubs = db.subscriptionDao().getTotalMonthlySubscriptions();
            List<ScheduledPaymentEntity> upcomingScheduled = db.scheduledPaymentDao().getActive();
            List<SubscriptionEntity> activeSubs = db.subscriptionDao().getActive();

            // Safe to Spend & Spending Anomaly Computation
            com.finpilot.app.intelligence.coach.FinancialContextData finCtx =
                    com.finpilot.app.intelligence.coach.FinancialContextProvider.buildContext(this);
            com.finpilot.app.intelligence.SafeToSpendEngine.SafeToSpendResult safeRes =
                    com.finpilot.app.intelligence.SafeToSpendEngine.calculateSafeToSpend(finCtx);
            currentSafeToSpend = safeRes;

            List<com.finpilot.app.intelligence.SpendingAnomalyEngine.AnomalyAlert> anomalies =
                    com.finpilot.app.intelligence.SpendingAnomalyEngine.detectAnomalies(finCtx);

            runOnUiThread(() -> {
                // Accounts, Scheduled & Subscriptions Shortcut Summaries
                if (tvHomeAccountsSummary != null) {
                    tvHomeAccountsSummary.setText(accountsCount > 0 ? accountsCount + " accounts" : "Add Bank/Cash");
                }
                if (tvHomeScheduledSummary != null) {
                    tvHomeScheduledSummary.setText(scheduledCount > 0 ? CurrencyHelper.formatRupee(monthlyScheduled) + "/mo" : "Rent & EMIs");
                }
                if (tvHomeSubscriptionsSummary != null) {
                    tvHomeSubscriptionsSummary.setText(subsCount > 0 ? CurrencyHelper.formatRupee(monthlySubs) + "/mo" : "Netflix & Gym");
                }

                // Populate Coming Up Card
                populateComingUpSection(upcomingScheduled, activeSubs);
                // Plans & Money Out Summary
                if (tvHomePlansSummary != null) {
                    if (activePlansCount > 0) {
                        tvHomePlansSummary.setText(CurrencyHelper.formatRupee(plansAllocated) + " in " + activePlansCount + " plan" + (activePlansCount == 1 ? "" : "s"));
                    } else {
                        tvHomePlansSummary.setText("Create a trip or goal");
                    }
                }
                if (tvHomeMoneyOutSummary != null) {
                    if (owedToMe > 0) {
                        tvHomeMoneyOutSummary.setText(CurrencyHelper.formatRupee(owedToMe) + " owed to you");
                    } else {
                        tvHomeMoneyOutSummary.setText("Track splits & debt");
                    }
                }
                // 1. Hero Balance & Stat Cards
                if (tvBalance != null) tvBalance.setText(CurrencyHelper.formatRupee(balance));
                if (tvIncome != null) tvIncome.setText("+" + CurrencyHelper.formatRupee(income));
                if (tvExpenses != null) tvExpenses.setText("-" + CurrencyHelper.formatRupee(expenses));
                if (tvNetSavings != null) tvNetSavings.setText(CurrencyHelper.formatRupee(Math.max(0, savings)));

                // Safe to Spend Banner
                if (tvSafeToSpendValue != null) {
                    tvSafeToSpendValue.setText(CurrencyHelper.formatRupee(safeRes.safeAmount));
                }

                // Spending Anomaly Banner
                if (cardSpendingAnomaly != null && tvAnomalyText != null) {
                    if (anomalies != null && !anomalies.isEmpty()) {
                        cardSpendingAnomaly.setVisibility(View.VISIBLE);
                        tvAnomalyText.setText(anomalies.get(0).message);
                    } else {
                        cardSpendingAnomaly.setVisibility(View.GONE);
                    }
                }

                if (tvHealthTag != null && tvSavings != null) {
                    if (savings >= 0) {
                        tvHealthTag.setText("+8.4% this month");
                        tvHealthTag.setTextColor(ContextCompat.getColor(this, R.color.income_color));
                        tvHealthTag.setBackgroundResource(R.drawable.bg_badge_income);
                        tvSavings.setText("+" + CurrencyHelper.formatRupee(savings) + " saved this month");
                    } else {
                        tvHealthTag.setText("Deficit This Month");
                        tvHealthTag.setTextColor(ContextCompat.getColor(this, R.color.expense_color));
                        tvHealthTag.setBackgroundResource(R.drawable.bg_badge_expense);
                        tvSavings.setText("Deficit of " + CurrencyHelper.formatRupee(Math.abs(savings)));
                    }
                }

                // 2. Attention Alert System
                int needCount = unreviewedTxns.size();
                if (needCount > 0) {
                    if (cardAttentionHero != null) cardAttentionHero.setVisibility(View.VISIBLE);
                    if (cardAllCaughtUp != null) cardAllCaughtUp.setVisibility(View.GONE);

                    if (tvAttentionCount != null) {
                        tvAttentionCount.setText("⚠️ " + needCount + (needCount == 1 ? " transaction needs your attention" : " transactions need your attention"));
                    }

                    TransactionEntity topPending = unreviewedTxns.get(0);
                    String party = topPending.counterpartyName != null ? topPending.counterpartyName : topPending.title;
                    if (tvAttentionDesc != null) {
                        tvAttentionDesc.setText("Help FinPilot categorize ₹" + CurrencyHelper.formatRupee(topPending.amount) + " to " + party);
                    }
                } else {
                    if (cardAttentionHero != null) cardAttentionHero.setVisibility(View.GONE);
                    if (cardAllCaughtUp != null) cardAllCaughtUp.setVisibility(View.VISIBLE);
                }

                // 3. Spending Chart
                if (chartSpending != null) chartSpending.setData(trendBars);

                // 4. Category Breakdown
                populateCategoryBreakdown(categoryTotals, expenses);

                // 5. Recent Transactions
                populateRecentTransactions(recentTxns);
            });
        });
    }

    private List<SpendingTrendChartView.BarItem> buildTrendBars(List<TransactionEntity> allTxns, int daysCount) {
        List<SpendingTrendChartView.BarItem> list = new ArrayList<>();
        if (allTxns == null) return list;

        SimpleDateFormat dayFormat = new SimpleDateFormat("dd MMM", Locale.ENGLISH);
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        Calendar cal = Calendar.getInstance();

        int slots = Math.min(daysCount, 7);
        for (int i = slots - 1; i >= 0; i--) {
            Calendar c = (Calendar) cal.clone();
            c.add(Calendar.DAY_OF_YEAR, -i);
            String label = (i == 0) ? "Today" : dayFormat.format(c.getTime());
            String key = keyFormat.format(c.getTime());

            double dayTotal = 0;
            for (TransactionEntity t : allTxns) {
                if ("expense".equalsIgnoreCase(t.type) && t.date != null && t.date.startsWith(key)) {
                    dayTotal += t.amount;
                }
            }
            list.add(new SpendingTrendChartView.BarItem(label, dayTotal));
        }
        return list;
    }

    private void populateCategoryBreakdown(List<CategoryTotal> categoryTotals, double totalExpenses) {
        if (layoutCategories == null) return;
        layoutCategories.removeAllViews();

        if (categoryTotals == null || categoryTotals.isEmpty() || totalExpenses <= 0) {
            if (tvNoCategories != null) tvNoCategories.setVisibility(View.VISIBLE);
            return;
        }

        if (tvNoCategories != null) tvNoCategories.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(this);

        int limit = Math.min(categoryTotals.size(), 4);
        for (int i = 0; i < limit; i++) {
            CategoryTotal ct = categoryTotals.get(i);
            View row = inflater.inflate(R.layout.item_category_bar, layoutCategories, false);

            TextView tvIcon = row.findViewById(R.id.tv_cat_icon);
            TextView tvName = row.findViewById(R.id.tv_cat_name);
            TextView tvPercent = row.findViewById(R.id.tv_cat_percent);
            TextView tvAmount = row.findViewById(R.id.tv_cat_amount);
            ProgressBar pbBar = row.findViewById(R.id.pb_cat_bar);

            if (tvIcon != null) tvIcon.setText(getEmojiForCategory(ct.category));
            if (tvName != null) tvName.setText(ct.category != null ? ct.category : "Other");

            int percent = (int) Math.round((ct.total / totalExpenses) * 100);
            if (tvPercent != null) tvPercent.setText(percent + "%");
            if (tvAmount != null) tvAmount.setText(CurrencyHelper.formatRupee(ct.total));

            if (pbBar != null) pbBar.setProgress(Math.min(100, Math.max(5, percent)));

            layoutCategories.addView(row);
        }
    }

    private void populateRecentTransactions(List<TransactionEntity> txns) {
        if (layoutRecentTxns == null) return;
        layoutRecentTxns.removeAllViews();

        if (txns == null || txns.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("No transactions recorded yet. Bank SMS or UPI payments will appear here automatically.");
            empty.setTextSize(12.5f);
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setPadding(30, 40, 30, 40);
            empty.setGravity(android.view.Gravity.CENTER);
            empty.setBackgroundResource(R.drawable.bg_card_surface);
            layoutRecentTxns.addView(empty);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);

        for (TransactionEntity txn : txns) {
            View itemView = inflater.inflate(R.layout.item_transaction, layoutRecentTxns, false);

            TextView tvTitle = itemView.findViewById(R.id.tv_item_title);
            TextView tvSubtitle = itemView.findViewById(R.id.tv_item_subtitle);
            TextView tvNeedsCat = itemView.findViewById(R.id.tv_item_needs_category);
            TextView tvAmount = itemView.findViewById(R.id.tv_item_amount);
            TextView tvStatus = itemView.findViewById(R.id.tv_item_status);
            ImageView ivCatIcon = itemView.findViewById(R.id.iv_cat_icon);
            FrameLayout iconContainer = itemView.findViewById(R.id.layout_icon_container);

            String cp = txn.counterpartyName != null && !txn.counterpartyName.isEmpty() ? txn.counterpartyName : txn.title;
            tvTitle.setText(cp != null && !cp.isEmpty() ? cp : "Bank Transaction");

            String category = txn.category != null ? txn.category : "Uncategorized";
            String date = txn.date != null ? txn.date : "";
            tvSubtitle.setText(category + (date.isEmpty() ? "" : " • " + date));

            boolean isUnreviewed = txn.needsReview || "Uncategorized".equalsIgnoreCase(category) || "UNSPECIFIED".equalsIgnoreCase(category);
            tvNeedsCat.setVisibility(isUnreviewed ? View.VISIBLE : View.GONE);

            boolean isIncome = "income".equalsIgnoreCase(txn.type);
            tvAmount.setText((isIncome ? "+" : "-") + CurrencyHelper.formatRupee(txn.amount));
            tvAmount.setTextColor(ContextCompat.getColor(this, isIncome ? R.color.income_color : R.color.expense_color));

            ivCatIcon.setImageResource(IconHelper.getCategoryIconRes(category));
            if (isIncome) {
                ivCatIcon.setColorFilter(ContextCompat.getColor(this, R.color.primary_dark));
                iconContainer.setBackgroundResource(R.drawable.bg_badge_income);
            } else {
                ivCatIcon.setColorFilter(ContextCompat.getColor(this, R.color.primary_dark));
                iconContainer.setBackgroundResource(R.drawable.bg_badge_synced);
            }

            if (isUnreviewed) {
                tvStatus.setText("Review ✍️");
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.gold_intelligence));
                tvStatus.setBackgroundResource(R.drawable.bg_badge_pending);
            } else {
                tvStatus.setText("Saved Local");
                tvStatus.setTextColor(ContextCompat.getColor(this, R.color.dark_heading));
                tvStatus.setBackgroundResource(R.drawable.bg_badge_synced);
            }

            itemView.setOnClickListener(v -> {
                if (isUnreviewed) {
                    showCategoryBottomSheet(txn);
                } else {
                    Intent intent = new Intent(this, TransactionDetailActivity.class);
                    intent.putExtra("local_id", txn.id);
                    startActivity(intent);
                }
            });

            layoutRecentTxns.addView(itemView);
        }
    }

    private void showCategoryBottomSheet(TransactionEntity txn) {
        if (txn == null) return;

        BottomSheetDialog bottomSheet = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_choose_category, null);
        bottomSheet.setContentView(sheetView);

        TextView tvSubtitle = sheetView.findViewById(R.id.tv_sheet_subtitle);
        GridLayout grid = sheetView.findViewById(R.id.grid_categories);
        Button btnNotSure = sheetView.findViewById(R.id.btn_not_sure_category);
        Button btnCreate = sheetView.findViewById(R.id.btn_create_category);

        String cp = txn.counterpartyName != null ? txn.counterpartyName : txn.title;
        tvSubtitle.setText(CurrencyHelper.formatRupee(txn.amount) + " • " + cp);

        final String[][] categories = {
                {"🍔", "Food"},
                {"🛍", "Shopping"},
                {"🚗", "Travel"},
                {"💳", "Bills"},
                {"👥", "Split/Shared"},
                {"📦", "Other"}
        };

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String[] cat : categories) {
            View itemView = inflater.inflate(R.layout.item_category_choice, grid, false);
            TextView tvIcon = itemView.findViewById(R.id.tv_choice_icon);
            TextView tvName = itemView.findViewById(R.id.tv_choice_name);

            tvIcon.setText(cat[0]);
            tvName.setText(cat[1]);

            itemView.setOnClickListener(v -> {
                saveCategoryChoice(txn, cat[1]);
                bottomSheet.dismiss();
            });

            grid.addView(itemView);
        }

        if (btnNotSure != null) {
            btnNotSure.setOnClickListener(v -> {
                // Mark as reviewed with Other to clear attention prompt
                saveCategoryChoice(txn, "Other");
                bottomSheet.dismiss();
            });
        }

        btnCreate.setOnClickListener(v -> {
            bottomSheet.dismiss();
            showCustomCategoryDialog(txn);
        });

        bottomSheet.show();
    }

    private void showCustomCategoryDialog(TransactionEntity txn) {
        EditText input = new EditText(this);
        input.setHint("e.g. Freelance, Investment, Gym");
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Create Custom Category")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String custom = input.getText().toString().trim();
                    if (!custom.isEmpty()) {
                        saveCategoryChoice(txn, custom);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveCategoryChoice(TransactionEntity txn, String category) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            txn.category = category;
            txn.userConfirmed = true;
            txn.needsReview = false;
            txn.classificationSource = "USER_CONFIRMED";

            if ("Personal Transfer".equalsIgnoreCase(category)) {
                txn.transactionIntent = "PERSONAL_TRANSFER";
            } else if ("Shared Expense".equalsIgnoreCase(category)) {
                txn.transactionIntent = "REIMBURSEMENT";
                txn.isReimbursement = true;
            }

            db.transactionDao().update(txn);

            String cp = txn.counterpartyName != null ? txn.counterpartyName : txn.title;
            if (cp != null && "PERSON".equalsIgnoreCase(txn.counterpartyType)) {
                db.counterpartyProfileDao().saveProfile(new CounterpartyProfileEntity(
                        cp.toLowerCase(Locale.ROOT).trim(), cp, "PERSON", 100, System.currentTimeMillis()
                ));
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Categorized as " + category, Toast.LENGTH_SHORT).show();
                loadDashboardData();
            });
        });
    }

    private void showSafeToSpendBreakdownDialog() {
        if (currentSafeToSpend == null) {
            com.finpilot.app.intelligence.coach.FinancialContextData finCtx =
                    com.finpilot.app.intelligence.coach.FinancialContextProvider.buildContext(this);
            currentSafeToSpend = com.finpilot.app.intelligence.SafeToSpendEngine.calculateSafeToSpend(finCtx);
        }

        StringBuilder msg = new StringBuilder();
        msg.append("🛡️ Safe to Spend: ").append(CurrencyHelper.formatRupee(currentSafeToSpend.safeAmount)).append("\n\n");
        msg.append(currentSafeToSpend.summaryText).append("\n\n");
        msg.append("Calculation Breakdown:\n");

        for (com.finpilot.app.intelligence.SafeToSpendEngine.BreakdownItem item : currentSafeToSpend.breakdown) {
            msg.append(item.isDeduction ? "  - " : "  • ");
            msg.append(item.title).append(": ");
            msg.append(CurrencyHelper.formatRupee(item.amount));
            msg.append(" (").append(item.note).append(")\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("Safe To Spend Runway")
                .setMessage(msg.toString())
                .setPositiveButton("Got It", null)
                .show();
    }

    private void populateComingUpSection(List<ScheduledPaymentEntity> scheduledList, List<SubscriptionEntity> subList) {
        if (containerComingUpItems == null) return;
        containerComingUpItems.removeAllViews();

        int count = 0;
        LayoutInflater inflater = LayoutInflater.from(this);

        if (scheduledList != null) {
            for (ScheduledPaymentEntity sp : scheduledList) {
                if (count >= 3) break;
                View row = inflater.inflate(R.layout.item_scheduled_payment, containerComingUpItems, false);
                TextView tvName = row.findViewById(R.id.tv_sched_name);
                TextView tvFreq = row.findViewById(R.id.tv_sched_frequency_due);
                TextView tvAmt = row.findViewById(R.id.tv_sched_amount);
                TextView tvBadge = row.findViewById(R.id.tv_sched_status_badge);

                tvName.setText(sp.name);
                tvAmt.setText(CurrencyHelper.formatRupee(sp.amount));
                tvFreq.setText("Scheduled • Due: " + (sp.nextDueDate != null ? sp.nextDueDate : "Soon"));
                tvBadge.setText("Upcoming");
                row.setOnClickListener(v -> startActivity(new Intent(this, ScheduledPaymentsActivity.class)));
                containerComingUpItems.addView(row);
                count++;
            }
        }

        if (subList != null && count < 3) {
            for (SubscriptionEntity sub : subList) {
                if (count >= 3) break;
                View row = inflater.inflate(R.layout.item_subscription, containerComingUpItems, false);
                TextView tvName = row.findViewById(R.id.tv_sub_name);
                TextView tvBilling = row.findViewById(R.id.tv_sub_billing_date);
                TextView tvAmt = row.findViewById(R.id.tv_sub_amount);
                TextView tvStatus = row.findViewById(R.id.tv_sub_status);

                tvName.setText(sub.name);
                tvAmt.setText(CurrencyHelper.formatRupee(sub.amount));
                tvBilling.setText("Subscription • Next: " + (sub.nextBillingDate != null ? sub.nextBillingDate : "Soon"));
                tvStatus.setText("Active");
                row.setOnClickListener(v -> startActivity(new Intent(this, SubscriptionsActivity.class)));
                containerComingUpItems.addView(row);
                count++;
            }
        }

        if (count == 0) {
            TextView empty = new TextView(this);
            empty.setText("✨ No immediate upcoming payments or bills due.");
            empty.setTextSize(12.5f);
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setPadding(0, 10, 0, 10);
            containerComingUpItems.addView(empty);
        }
    }

    private String getEmojiForCategory(String category) {
        if (category == null) return "📦";
        switch (category) {
            case "Food & Dining": return "🍔";
            case "Shared Expense": return "👥";
            case "Personal Transfer": return "💸";
            case "Shopping": return "🛍";
            case "Transport": return "🚗";
            case "Bills & Utilities": return "🏠";
            case "Entertainment": return "🎬";
            case "Health": return "💊";
            case "Travel": return "✈";
            case "Education": return "📚";
            case "Income": return "💰";
            default: return "📦";
        }
    }
}
