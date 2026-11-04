package com.finpilot.app.intelligence.coach;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CoachTools: Dedicated deterministic financial computation layer.
 * All mathematical conclusions (affordability, cash flow, budget status, projections)
 * are computed here to guarantee 100% financial accuracy with zero AI hallucination.
 */
public class CoachTools {

    public enum AffordabilityTier {
        COMFORTABLE,  // Current balance >= amount * 1.5
        POSSIBLE,      // Current balance >= amount
        RISKY,         // Current balance >= amount * 0.7
        UNAFFORDABLE   // Current balance < amount * 0.7
    }

    public static class AffordabilityAnalysis {
        public final double amount;
        public final double currentBalance;
        public final Double monthlySalary;
        public final AffordabilityTier tier;
        public final double shortfall;
        public final boolean affordableFromCurrentBalance;
        public final boolean affordablePostSalary;
        public final double recommendedMonthlySavings;
        public final int monthsToSave;

        public AffordabilityAnalysis(double amount, double currentBalance, Double monthlySalary,
                                     AffordabilityTier tier, double shortfall,
                                     boolean affordableFromCurrentBalance, boolean affordablePostSalary,
                                     double recommendedMonthlySavings, int monthsToSave) {
            this.amount = amount;
            this.currentBalance = currentBalance;
            this.monthlySalary = monthlySalary;
            this.tier = tier;
            this.shortfall = shortfall;
            this.affordableFromCurrentBalance = affordableFromCurrentBalance;
            this.affordablePostSalary = affordablePostSalary;
            this.recommendedMonthlySavings = recommendedMonthlySavings;
            this.monthsToSave = monthsToSave;
        }
    }

    public static class BudgetStatus {
        public final double monthlyBudget;
        public final double totalExpenses;
        public final double remainingBudget;
        public final double percentageUsed;
        public final boolean isOverBudget;

        public BudgetStatus(double monthlyBudget, double totalExpenses) {
            this.monthlyBudget = monthlyBudget;
            this.totalExpenses = totalExpenses;
            this.remainingBudget = Math.max(0.0, monthlyBudget - totalExpenses);
            this.percentageUsed = monthlyBudget > 0 ? (totalExpenses / monthlyBudget) * 100.0 : 0.0;
            this.isOverBudget = totalExpenses > monthlyBudget;
        }
    }

    public static class CashFlowSummary {
        public final double monthlyIncome;
        public final double monthlyExpenses;
        public final double netCashFlow;
        public final double savingsRatePercentage;

        public CashFlowSummary(double monthlyIncome, double monthlyExpenses) {
            this.monthlyIncome = monthlyIncome;
            this.monthlyExpenses = monthlyExpenses;
            this.netCashFlow = monthlyIncome - monthlyExpenses;
            this.savingsRatePercentage = monthlyIncome > 0 ? (Math.max(0.0, netCashFlow) / monthlyIncome) * 100.0 : 0.0;
        }
    }

    public static double getCurrentBalance(FinancialContextData ctx) {
        return ctx != null ? ctx.currentBalance : 0.0;
    }

    public static double getInitialBalance(FinancialContextData ctx) {
        return ctx != null ? ctx.initialBalance : 0.0;
    }

    public static Double getMonthlySalary(FinancialContextData ctx) {
        return ctx != null ? ctx.monthlySalary : null;
    }

    public static double getMonthlyIncome(FinancialContextData ctx) {
        return ctx != null ? ctx.monthlyIncome : 0.0;
    }

    public static double getMonthlyExpenses(FinancialContextData ctx) {
        return ctx != null ? ctx.monthlyExpenses : 0.0;
    }

    public static double getCategorySpending(FinancialContextData ctx, String category) {
        if (ctx == null || ctx.categorySpending == null || category == null) return 0.0;
        for (CategoryTotal ct : ctx.categorySpending) {
            if (category.equalsIgnoreCase(ct.category) ||
                    (ct.category != null && ct.category.toLowerCase(Locale.ROOT).contains(category.toLowerCase(Locale.ROOT)))) {
                return ct.total;
            }
        }
        return 0.0;
    }

    public static List<TransactionEntity> getRecentTransactions(FinancialContextData ctx, int limit) {
        if (ctx == null || ctx.recentTransactions == null) return new ArrayList<>();
        int count = Math.min(limit, ctx.recentTransactions.size());
        return ctx.recentTransactions.subList(0, count);
    }

    public static BudgetStatus getBudgetStatus(FinancialContextData ctx) {
        if (ctx == null) return new BudgetStatus(25000.0, 0.0);
        return new BudgetStatus(ctx.monthlyBudget, ctx.monthlyExpenses);
    }

    public static List<TransactionEntity> getUncategorizedTransactions(FinancialContextData ctx) {
        return ctx != null ? ctx.uncategorizedTransactions : new ArrayList<>();
    }

    public static CashFlowSummary calculateMonthlyCashFlow(FinancialContextData ctx) {
        if (ctx == null) return new CashFlowSummary(0.0, 0.0);
        return new CashFlowSummary(ctx.monthlyIncome, ctx.monthlyExpenses);
    }

    public static AffordabilityAnalysis calculateAffordability(FinancialContextData ctx, double purchaseAmount) {
        double balance = (ctx != null) ? ctx.currentBalance : 0.0;
        Double salary = (ctx != null) ? ctx.monthlySalary : null;

        AffordabilityTier tier;
        if (purchaseAmount <= 0) {
            tier = AffordabilityTier.COMFORTABLE;
        } else if (balance >= purchaseAmount * 1.5) {
            tier = AffordabilityTier.COMFORTABLE;
        } else if (balance >= purchaseAmount) {
            tier = AffordabilityTier.POSSIBLE;
        } else if (balance >= purchaseAmount * 0.7) {
            tier = AffordabilityTier.RISKY;
        } else {
            tier = AffordabilityTier.UNAFFORDABLE;
        }

        double shortfall = Math.max(0.0, purchaseAmount - balance);
        boolean affordableFromCurrentBalance = balance >= purchaseAmount && purchaseAmount > 0;
        boolean affordablePostSalary = salary != null && salary >= purchaseAmount;

        int months = 12;
        double recommendedSavings = shortfall > 0 ? Math.round(shortfall / (double) months) : 0.0;

        return new AffordabilityAnalysis(purchaseAmount, balance, salary, tier, shortfall,
                affordableFromCurrentBalance, affordablePostSalary, recommendedSavings, months);
    }

    public static double calculateSavingsProjection(FinancialContextData ctx, double targetAmount, double monthlySavingsRate) {
        if (targetAmount <= 0) return 0.0;
        double effectiveRate = monthlySavingsRate > 0 ? monthlySavingsRate : (ctx != null && ctx.hasSalary() ? ctx.monthlySalary * 0.2 : 2000.0);
        return Math.ceil(targetAmount / effectiveRate);
    }

    public static double calculateProjectedBalance(FinancialContextData ctx, int daysRemainingInMonth) {
        if (ctx == null) return 0.0;
        double dailyBurnRate = ctx.monthlyExpenses > 0 ? (ctx.monthlyExpenses / 30.0) : 0.0;
        double projectedAdditionalBurn = dailyBurnRate * Math.max(0, daysRemainingInMonth);
        return ctx.currentBalance - projectedAdditionalBurn;
    }

    public static TransactionEntity getTransaction(FinancialContextData ctx, long transactionId) {
        if (ctx == null || ctx.recentTransactions == null) return null;
        for (TransactionEntity t : ctx.recentTransactions) {
            if (t.id == transactionId) return t;
        }
        return null;
    }

    public static double calculateNetUnallocatedSavings(FinancialContextData ctx) {
        if (ctx == null) return 0.0;
        return Math.max(0.0, ctx.currentBalance - ctx.totalPlansAllocated);
    }

    public static double getTotalAllocatedToPlans(FinancialContextData ctx) {
        return ctx != null ? ctx.totalPlansAllocated : 0.0;
    }

    public static double getTotalMoneyOwedToMe(FinancialContextData ctx) {
        return ctx != null ? ctx.totalOwedToMe : 0.0;
    }

    public static double getTotalMoneyIOwe(FinancialContextData ctx) {
        return ctx != null ? ctx.totalIOwe : 0.0;
    }
}
