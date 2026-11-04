package com.finpilot.app.intelligence.coach;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.TransactionEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Structured, privacy-safe financial context data passed to the AI Coach.
 * Holds only aggregated metrics and anonymized summaries —
 * NEVER raw PII, full phone numbers, OTPs, or bank account numbers.
 */
public class FinancialContextData {

    public final String nickname;
    public final double initialBalance;
    public final double currentBalance;
    public final Double monthlySalary; // Nullable if skipped
    public final String salaryFrequency;
    public final double monthlyIncome;
    public final double monthlyExpenses;
    public final double monthlyBudget;
    public final double netSavings;
    public final List<CategoryTotal> categorySpending;
    public final List<TransactionEntity> recentTransactions;
    public final List<TransactionEntity> uncategorizedTransactions;
    public final String languagePreference;

    // Plans & Debt Tracker Context
    public final List<SavingsPlanEntity> activePlans;
    public final double totalPlansAllocated;
    public final double unallocatedSavings;
    public final List<DebtTrackerEntity> moneyOwedToMe;
    public final List<DebtTrackerEntity> moneyIOwe;
    public final double totalOwedToMe;
    public final double totalIOwe;

    // Multi-Account, Scheduled Commitments & Forecast
    public final double cashBalance;
    public final double creditCardOutstanding;
    public final double totalScheduledMonthly;
    public final double totalSubscriptionsMonthly;
    public final double projectedMonthEnd;

    // AI Companion Personalization
    public final CompanionProfile companionProfile;

    public FinancialContextData(String nickname, double initialBalance, double currentBalance,
                                Double monthlySalary, String salaryFrequency, double monthlyIncome,
                                double monthlyExpenses, double monthlyBudget,
                                List<CategoryTotal> categorySpending,
                                List<TransactionEntity> recentTransactions,
                                List<TransactionEntity> uncategorizedTransactions,
                                String languagePreference,
                                List<SavingsPlanEntity> activePlans,
                                double totalPlansAllocated,
                                List<DebtTrackerEntity> moneyOwedToMe,
                                List<DebtTrackerEntity> moneyIOwe,
                                double totalOwedToMe,
                                double totalIOwe,
                                double cashBalance,
                                double creditCardOutstanding,
                                double totalScheduledMonthly,
                                double totalSubscriptionsMonthly,
                                double projectedMonthEnd,
                                CompanionProfile companionProfile) {
        this.nickname = (nickname != null && !nickname.trim().isEmpty()) ? nickname.trim() : "Rahul";
        this.initialBalance = Math.max(0.0, initialBalance);
        this.currentBalance = currentBalance;
        this.monthlySalary = monthlySalary;
        this.salaryFrequency = (salaryFrequency != null) ? salaryFrequency : "MONTHLY";
        this.monthlyIncome = Math.max(0.0, monthlyIncome);
        this.monthlyExpenses = Math.max(0.0, monthlyExpenses);
        this.monthlyBudget = monthlyBudget > 0 ? monthlyBudget : (monthlySalary != null ? monthlySalary * 0.7 : 25000.0);
        this.netSavings = monthlyIncome - monthlyExpenses;
        this.categorySpending = (categorySpending != null) ? categorySpending : new ArrayList<>();
        this.recentTransactions = (recentTransactions != null) ? recentTransactions : new ArrayList<>();
        this.uncategorizedTransactions = (uncategorizedTransactions != null) ? uncategorizedTransactions : new ArrayList<>();
        this.languagePreference = (languagePreference != null) ? languagePreference : "ADAPTIVE";

        this.activePlans = (activePlans != null) ? activePlans : new ArrayList<>();
        this.totalPlansAllocated = totalPlansAllocated;
        this.unallocatedSavings = Math.max(0.0, currentBalance - totalPlansAllocated);
        this.moneyOwedToMe = (moneyOwedToMe != null) ? moneyOwedToMe : new ArrayList<>();
        this.moneyIOwe = (moneyIOwe != null) ? moneyIOwe : new ArrayList<>();
        this.totalOwedToMe = totalOwedToMe;
        this.totalIOwe = totalIOwe;

        this.cashBalance = cashBalance;
        this.creditCardOutstanding = creditCardOutstanding;
        this.totalScheduledMonthly = totalScheduledMonthly;
        this.totalSubscriptionsMonthly = totalSubscriptionsMonthly;
        this.projectedMonthEnd = projectedMonthEnd;

        this.companionProfile = (companionProfile != null) ? companionProfile : new CompanionProfile();
    }

    public FinancialContextData(String nickname, double initialBalance, double currentBalance,
                                Double monthlySalary, String salaryFrequency, double monthlyIncome,
                                double monthlyExpenses, double monthlyBudget,
                                List<CategoryTotal> categorySpending,
                                List<TransactionEntity> recentTransactions,
                                List<TransactionEntity> uncategorizedTransactions,
                                String languagePreference,
                                List<SavingsPlanEntity> activePlans,
                                double totalPlansAllocated,
                                List<DebtTrackerEntity> moneyOwedToMe,
                                List<DebtTrackerEntity> moneyIOwe,
                                double totalOwedToMe,
                                double totalIOwe,
                                CompanionProfile companionProfile) {
        this(nickname, initialBalance, currentBalance, monthlySalary, salaryFrequency,
                monthlyIncome, monthlyExpenses, monthlyBudget, categorySpending,
                recentTransactions, uncategorizedTransactions, languagePreference,
                activePlans, totalPlansAllocated, moneyOwedToMe, moneyIOwe,
                totalOwedToMe, totalIOwe, 0.0, 0.0, 0.0, 0.0, currentBalance, companionProfile);
    }

    public FinancialContextData(String nickname, double initialBalance, double currentBalance,
                                Double monthlySalary, String salaryFrequency, double monthlyIncome,
                                double monthlyExpenses, double monthlyBudget,
                                List<CategoryTotal> categorySpending,
                                List<TransactionEntity> recentTransactions,
                                List<TransactionEntity> uncategorizedTransactions,
                                String languagePreference,
                                List<SavingsPlanEntity> activePlans,
                                double totalPlansAllocated,
                                List<DebtTrackerEntity> moneyOwedToMe,
                                List<DebtTrackerEntity> moneyIOwe,
                                double totalOwedToMe,
                                double totalIOwe) {
        this(nickname, initialBalance, currentBalance, monthlySalary, salaryFrequency,
                monthlyIncome, monthlyExpenses, monthlyBudget, categorySpending,
                recentTransactions, uncategorizedTransactions, languagePreference,
                activePlans, totalPlansAllocated, moneyOwedToMe, moneyIOwe,
                totalOwedToMe, totalIOwe, 0.0, 0.0, 0.0, 0.0, currentBalance, new CompanionProfile());
    }

    // Overload for backward compatibility with existing tests
    public FinancialContextData(String nickname, double initialBalance, double currentBalance,
                                Double monthlySalary, String salaryFrequency, double monthlyIncome,
                                double monthlyExpenses, double monthlyBudget,
                                List<CategoryTotal> categorySpending,
                                List<TransactionEntity> recentTransactions,
                                List<TransactionEntity> uncategorizedTransactions,
                                String languagePreference) {
        this(nickname, initialBalance, currentBalance, monthlySalary, salaryFrequency,
                monthlyIncome, monthlyExpenses, monthlyBudget, categorySpending,
                recentTransactions, uncategorizedTransactions, languagePreference,
                new ArrayList<>(), 0.0, new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                0.0, 0.0, 0.0, 0.0, currentBalance, new CompanionProfile());
    }

    public boolean hasSalary() {
        return monthlySalary != null && monthlySalary > 0;
    }
}
