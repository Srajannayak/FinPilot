package com.finpilot.app.intelligence;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Local deterministic Financial Intelligence & Copilot Engine.
 * Analyzes transaction records to generate:
 * - Explainable Financial Health Score (0-100)
 * - Savings rate & predictive budget pace
 * - Spending anomaly detection (spikes & unusually high transactions)
 * - Recurring payment & subscription detections
 * - Contextual copilot alerts with configurable personality modes
 */
public class FinancialInsightsEngine {

    public static class HealthScoreResult {
        public int score;               // 0 to 100
        public String rating;          // "Excellent", "Good", "Fair", "Needs Attention"
        public String primaryReason;
        public int savingsScore;       // out of 35
        public int balanceScore;       // out of 35
        public int consistencyScore;   // out of 30

        public HealthScoreResult(int score, String rating, String reason, int savings, int balance, int consistency) {
            this.score = score;
            this.rating = rating;
            this.primaryReason = reason;
            this.savingsScore = savings;
            this.balanceScore = balance;
            this.consistencyScore = consistency;
        }
    }

    public static class RecurringItem {
        public String title;
        public String category;
        public double averageAmount;
        public int frequency;
        public String estimatedInterval; // "Monthly", "Weekly", "Frequent"
        public double annualizedCost;

        public RecurringItem(String title, String category, double amount, int frequency, String interval) {
            this.title = title;
            this.category = category;
            this.averageAmount = amount;
            this.frequency = frequency;
            this.estimatedInterval = interval;
            this.annualizedCost = "Weekly".equalsIgnoreCase(interval) ? (amount * 52) : (amount * 12);
        }
    }

    public static class AnomalyItem {
        public TransactionEntity transaction;
        public String reason;
        public double normalAverage;
        public double deviationFactor;

        public AnomalyItem(TransactionEntity transaction, String reason, double normalAverage, double deviationFactor) {
            this.transaction = transaction;
            this.reason = reason;
            this.normalAverage = normalAverage;
            this.deviationFactor = deviationFactor;
        }
    }

    public static class BudgetPaceResult {
        public double monthlyBudget;
        public double totalSpent;
        public double remainingAmount;
        public int daysElapsed;
        public int daysTotalInMonth;
        public int daysRemaining;
        public double dailyAverageBurn;
        public double recommendedDailyRate;
        public double projectedMonthTotal;
        public boolean isOnTrack;
        public double projectedDelta; // positive means over-budget, negative means surplus

        public BudgetPaceResult(double budget, double spent, int dayOfMonth, int totalDays) {
            this.monthlyBudget = budget;
            this.totalSpent = spent;
            this.daysElapsed = Math.max(1, dayOfMonth);
            this.daysTotalInMonth = totalDays;
            this.daysRemaining = Math.max(1, totalDays - dayOfMonth);
            this.remainingAmount = Math.max(0, budget - spent);

            this.dailyAverageBurn = spent / this.daysElapsed;
            this.recommendedDailyRate = this.remainingAmount / this.daysRemaining;
            this.projectedMonthTotal = this.dailyAverageBurn * totalDays;
            this.isOnTrack = this.projectedMonthTotal <= budget;
            this.projectedDelta = this.projectedMonthTotal - budget;
        }
    }

    public static class SmartInsight {
        public String title;
        public String message;
        public String icon; // emoji or category tag
        public boolean isWarning;

        public SmartInsight(String title, String message, String icon, boolean isWarning) {
            this.title = title;
            this.message = message;
            this.icon = icon;
            this.isWarning = isWarning;
        }
    }

    /**
     * Calculates an explainable Financial Health Score (0-100) based on actual income vs expense.
     */
    public static HealthScoreResult calculateHealthScore(double totalIncome, double totalExpense, int transactionCount) {
        if (transactionCount == 0 || (totalIncome == 0 && totalExpense == 0)) {
            return new HealthScoreResult(75, "Neutral", "Start adding transactions to build your personalized score.", 25, 25, 25);
        }

        // 1. Balance & Cashflow component (35 pts max)
        int balanceScore;
        double net = totalIncome - totalExpense;
        if (totalIncome <= 0) {
            balanceScore = 15; // only expenses recorded
        } else if (net >= 0) {
            double ratio = Math.min(1.0, net / totalIncome);
            balanceScore = (int) (20 + ratio * 15);
        } else {
            balanceScore = Math.max(5, (int) (20 - (Math.abs(net) / totalExpense) * 15));
        }

        // 2. Savings Rate component (35 pts max)
        int savingsScore;
        if (totalIncome > 0) {
            double savingsRate = (totalIncome - totalExpense) / totalIncome;
            if (savingsRate >= 0.40) savingsScore = 35;
            else if (savingsRate >= 0.20) savingsScore = 28;
            else if (savingsRate >= 0.05) savingsScore = 20;
            else if (savingsRate >= 0) savingsScore = 15;
            else savingsScore = Math.max(0, (int) (15 + savingsRate * 15));
        } else {
            savingsScore = 15;
        }

        // 3. Activity & Consistency component (30 pts max)
        int consistencyScore = Math.min(30, 15 + transactionCount * 3);

        int totalScore = Math.max(10, Math.min(100, balanceScore + savingsScore + consistencyScore));

        String rating;
        String reason;
        if (totalScore >= 85) {
            rating = "Excellent";
            reason = "High savings rate and positive cash flow.";
        } else if (totalScore >= 70) {
            rating = "Good";
            reason = "Balanced spending within healthy limits.";
        } else if (totalScore >= 50) {
            rating = "Fair";
            reason = "Spending is near income; watch discretionary expenses.";
        } else {
            rating = "Needs Attention";
            reason = "Expenses exceed income for this period.";
        }

        return new HealthScoreResult(totalScore, rating, reason, savingsScore, balanceScore, consistencyScore);
    }

    /**
     * Calculates predictive monthly budget pace.
     */
    public static BudgetPaceResult calculateBudgetPace(double monthlyBudget, double totalExpense) {
        Calendar cal = Calendar.getInstance();
        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
        int totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        return new BudgetPaceResult(monthlyBudget, totalExpense, dayOfMonth, totalDays);
    }

    /**
     * Generates copilot insights from real transactions with configurable personality.
     * Personalities: "calm", "friendly", "playful", "serious".
     */
    public static List<SmartInsight> generateSmartInsights(
            double totalIncome, double totalExpense,
            List<CategoryTotal> categoryTotals,
            List<TransactionEntity> transactions,
            String personalityMode) {

        List<SmartInsight> insights = new ArrayList<>();
        String mode = (personalityMode != null) ? personalityMode.toLowerCase(Locale.ENGLISH) : "playful";

        if (transactions == null || transactions.isEmpty()) {
            insights.add(new SmartInsight(
                    "FinPilot Ready",
                    "Automatic SMS tracking is active. As transactions occur, FinPilot will automatically analyze your cash flow.",
                    "✈️", false));
            return insights;
        }

        // 1. Food & Dining threshold check
        if (categoryTotals != null && !categoryTotals.isEmpty()) {
            for (CategoryTotal ct : categoryTotals) {
                if (totalExpense > 0 && "Food & Dining".equalsIgnoreCase(ct.category)) {
                    double foodRatio = ct.total / totalExpense;
                    if (foodRatio >= 0.30) {
                        int pct = (int) Math.round(foodRatio * 100);
                        String msg;
                        if ("playful".equals(mode)) {
                            msg = "🍔 Your wallet would like a salad. Food & Dining is " + pct + "% (" + CurrencyHelper.formatRupee(ct.total) + ") of your spending.";
                        } else if ("calm".equals(mode)) {
                            msg = "Food & Dining represents " + pct + "% of total expenses this month.";
                        } else {
                            msg = "Food & Dining is your highest expense area at " + pct + "% (" + CurrencyHelper.formatRupee(ct.total) + ").";
                        }
                        insights.add(new SmartInsight("Food & Dining Alert", msg, "🍔", true));
                    }
                } else if (totalExpense > 0 && "Shopping".equalsIgnoreCase(ct.category)) {
                    double shopRatio = ct.total / totalExpense;
                    if (shopRatio >= 0.25) {
                        int pct = (int) Math.round(shopRatio * 100);
                        String msg;
                        if ("playful".equals(mode)) {
                            msg = "🛍️ Shopping is getting a little too comfortable (" + pct + "% of spending).";
                        } else {
                            msg = "Shopping accounts for " + pct + "% (" + CurrencyHelper.formatRupee(ct.total) + ") of total expenses.";
                        }
                        insights.add(new SmartInsight("Shopping Alert", msg, "🛍️", true));
                    }
                }
            }
        }

        // 2. Spending vs Income ratio check
        if (totalIncome > 0) {
            double spendRatio = totalExpense / totalIncome;
            if (spendRatio >= 1.0) {
                String msg = "playful".equals(mode)
                        ? "🚨 Expenses exceed income this period (" + CurrencyHelper.formatRupee(totalExpense) + " spent vs " + CurrencyHelper.formatRupee(totalIncome) + " earned)."
                        : "Expenses have exceeded recorded income for this period.";
                insights.add(new SmartInsight("Cashflow Deficit", msg, "⚠️", true));
            } else if (spendRatio >= 0.75) {
                String msg = "playful".equals(mode)
                        ? "⚠️ You've used 75% of your income. Future-you is watching."
                        : "75% of recorded income has been utilized.";
                insights.add(new SmartInsight("High Income Utilization", msg, "⚠️", true));
            } else if (spendRatio <= 0.40) {
                String msg = "playful".equals(mode)
                        ? "💚 Look at you. Spending less and saving more (over " + (int) ((1.0 - spendRatio) * 100) + "% saved)."
                        : "Strong savings rate of " + (int) ((1.0 - spendRatio) * 100) + "% maintained.";
                insights.add(new SmartInsight("Healthy Savings Rate", msg, "🎉", false));
            }
        }

        // 3. Top Category Insight
        if (categoryTotals != null && !categoryTotals.isEmpty()) {
            CategoryTotal top = categoryTotals.get(0);
            int pct = totalExpense > 0 ? (int) Math.round((top.total / totalExpense) * 100) : 0;
            insights.add(new SmartInsight(
                    "Top Spending Category",
                    top.category + " is currently your largest expense area at " + CurrencyHelper.formatRupee(top.total) + " (" + pct + "%).",
                    "📊", false));
        }

        // 4. Automation achievement
        insights.add(new SmartInsight(
                "Offline-First Tracking",
                transactions.size() + " transactions organized safely on-device with zero cloud dependency.",
                "⚡", false));

        return insights;
    }

    /**
     * Detects potential recurring transactions / subscriptions by merchant occurrence.
     */
    public static List<RecurringItem> detectRecurringTransactions(List<TransactionEntity> transactions) {
        if (transactions == null || transactions.size() < 2) {
            return Collections.emptyList();
        }

        Map<String, List<TransactionEntity>> merchantMap = new HashMap<>();
        for (TransactionEntity txn : transactions) {
            String title = txn.title != null ? txn.title.trim() : "Bank Transaction";
            String key = title.toLowerCase(Locale.ENGLISH);

            if (!merchantMap.containsKey(key)) {
                merchantMap.put(key, new ArrayList<>());
            }
            merchantMap.get(key).add(txn);
        }

        List<RecurringItem> recurring = new ArrayList<>();
        for (Map.Entry<String, List<TransactionEntity>> entry : merchantMap.entrySet()) {
            List<TransactionEntity> list = entry.getValue();
            if (list.size() >= 2) {
                TransactionEntity sample = list.get(0);
                double total = 0;
                for (TransactionEntity t : list) total += t.amount;
                double avg = total / list.size();

                String interval = list.size() >= 4 ? "Weekly" : "Monthly";
                recurring.add(new RecurringItem(sample.title, sample.category, avg, list.size(), interval));
            }
        }

        return recurring;
    }

    /**
     * Detects unusual spending spikes / anomaly transactions compared to normal baseline.
     */
    public static List<AnomalyItem> detectSpendingAnomalies(List<TransactionEntity> transactions) {
        if (transactions == null || transactions.size() < 4) {
            return Collections.emptyList();
        }

        // Calculate average expense
        double sum = 0;
        int count = 0;
        for (TransactionEntity t : transactions) {
            if ("expense".equalsIgnoreCase(t.type)) {
                sum += t.amount;
                count++;
            }
        }
        if (count == 0) return Collections.emptyList();

        double avg = sum / count;
        double threshold = Math.max(1000.0, avg * 2.5); // 2.5x normal or >= 1000

        List<AnomalyItem> anomalies = new ArrayList<>();
        for (TransactionEntity t : transactions) {
            if ("expense".equalsIgnoreCase(t.type) && t.amount >= threshold) {
                double factor = Math.round((t.amount / Math.max(1.0, avg)) * 10.0) / 10.0;
                String reason = "This purchase of " + CurrencyHelper.formatRupee(t.amount) +
                        " is " + factor + "× higher than your average spend of " + CurrencyHelper.formatRupee(avg) + ".";
                anomalies.add(new AnomalyItem(t, reason, avg, factor));
            }
        }

        return anomalies;
    }
}
