package com.finpilot.app.finance;

import android.content.Context;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;

/**
 * AccountBalanceEngine: Single Source of Truth for FinPilot account balance,
 * initial baseline balance, salary profile tracking, and transactional reconciliation.
 *
 * Invariant:
 * Current Balance = Initial Starting Balance + Sum(Confirmed Income) - Sum(Confirmed Expenses)
 */
public class AccountBalanceEngine {

    /**
     * Calculates the true current balance using local Room transactions and user's starting baseline.
     */
    public static double calculateCurrentBalance(Context context) {
        if (context == null) return 0.0;
        AuthManager auth = AuthManager.getInstance(context);
        LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(context);

        double initial = auth.getInitialBalance();
        double income = db.transactionDao().getTotalIncome();
        double expenses = db.transactionDao().getTotalExpense();

        return calculateCurrentBalance(initial, income, expenses);
    }

    /**
     * Pure balance calculation function for testing and isolated computation.
     */
    public static double calculateCurrentBalance(double initialBalance, double totalIncome, double totalExpense) {
        return initialBalance + totalIncome - totalExpense;
    }

    /**
     * Calculates the net savings generated across all logged transactions.
     */
    public static double calculateNetSavings(double totalIncome, double totalExpense) {
        return totalIncome - totalExpense;
    }

    /**
     * Calculates Gross Spending = Sum of all Expenses.
     */
    public static double calculateGrossSpending(double totalExpenses) {
        return totalExpenses;
    }

    /**
     * Calculates Net Spending = Gross Spending - Total Refunds.
     */
    public static double calculateNetSpending(double grossSpending, double totalRefunds) {
        return Math.max(0.0, grossSpending - totalRefunds);
    }

    /**
     * Calculates Net Savings taking explicit refunds into account.
     */
    public static double calculateNetSavingsWithRefunds(double standardIncome, double totalRefunds, double grossExpense) {
        return (standardIncome + totalRefunds) - grossExpense;
    }

    /**
     * Calculates the immediate balance effect of applying a new confirmed transaction.
     */
    public static double calculateBalanceAfterTransaction(double currentBalance, double amount, String type) {
        if ("income".equalsIgnoreCase(type)) {
            return currentBalance + amount;
        } else {
            return currentBalance - amount;
        }
    }

    /**
     * Calculates the exact delta adjustment when editing an existing transaction's amount or type.
     *
     * Example 1: Expense ₹500 -> Expense ₹300:
     * Reversal: +500, New: -300 -> Delta = +200.
     *
     * Example 2: Expense ₹500 -> Income ₹500:
     * Reversal: +500, New: +500 -> Delta = +1,000.
     */
    public static double calculateBalanceAdjustmentForEdit(double oldAmount, String oldType,
                                                          double newAmount, String newType) {
        double reversal = "income".equalsIgnoreCase(oldType) ? -oldAmount : +oldAmount;
        double application = "income".equalsIgnoreCase(newType) ? +newAmount : -newAmount;
        return reversal + application;
    }

    /**
     * Gets the user's initial starting balance.
     */
    public static double getInitialBalance(Context context) {
        if (context == null) return 0.0;
        return AuthManager.getInstance(context).getInitialBalance();
    }

    /**
     * Sets the user's starting balance. Does NOT create a fake transaction.
     */
    public static void setInitialBalance(Context context, double balance) {
        if (context == null) return;
        AuthManager.getInstance(context).setInitialBalance(balance);
    }

    /**
     * Gets the expected monthly salary planning context. Returns null if skipped.
     */
    public static Double getMonthlySalary(Context context) {
        if (context == null) return null;
        return AuthManager.getInstance(context).getMonthlySalary();
    }

    /**
     * Updates the user's monthly salary profile. Does NOT modify current balance or create fake transactions.
     */
    public static void setMonthlySalary(Context context, Double salary) {
        if (context == null) return;
        AuthManager.getInstance(context).setMonthlySalary(salary);
    }

    /**
     * Gets the salary payment frequency.
     */
    public static String getSalaryFrequency(Context context) {
        if (context == null) return "MONTHLY";
        return AuthManager.getInstance(context).getSalaryFrequency();
    }

    /**
     * Sets the salary payment frequency.
     */
    public static void setSalaryFrequency(Context context, String freq) {
        if (context == null) return;
        AuthManager.getInstance(context).setSalaryFrequency(freq);
    }
}
