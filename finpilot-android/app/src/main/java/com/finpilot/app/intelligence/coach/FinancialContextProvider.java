package com.finpilot.app.intelligence.coach;

import android.content.Context;
import android.content.SharedPreferences;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.intelligence.FinancialForecastEngine;

import java.util.ArrayList;
import java.util.List;

/**
 * FinancialContextProvider: Safely extracts and structures user's local financial data
 * into an immutable, privacy-minimized FinancialContextData snapshot.
 */
public class FinancialContextProvider {

    public static FinancialContextData buildContext(Context context) {
        if (context == null) {
            return new FinancialContextData("Friend", 0.0, 0.0, null, "MONTHLY", 0.0, 0.0, 25000.0,
                    new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "ENGLISH");
        }

        AuthManager auth = AuthManager.getInstance(context);
        LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(context);

        String nickname = auth.getNickname();
        double initialBalance = auth.getInitialBalance();
        Double salary = auth.getMonthlySalary();
        String salaryFreq = auth.getSalaryFrequency();
        String langPref = auth.getCoachLanguagePreference();

        double totalIncome = db.transactionDao().getTotalIncome();
        double totalExpense = db.transactionDao().getTotalExpense();
        double currentBalance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, totalIncome, totalExpense);

        SharedPreferences budgetPrefs = context.getSharedPreferences("finpilot_budget_prefs", Context.MODE_PRIVATE);
        double monthlyBudget = budgetPrefs.getFloat("monthly_budget", 25000f);

        List<CategoryTotal> categoryTotals = db.transactionDao().getCategorySpending();
        List<TransactionEntity> allTxns = db.transactionDao().getAll();

        List<TransactionEntity> recentTxns = new ArrayList<>();
        List<TransactionEntity> uncategorized = new ArrayList<>();

        if (allTxns != null) {
            int recentLimit = Math.min(10, allTxns.size());
            recentTxns = new ArrayList<>(allTxns.subList(0, recentLimit));

            for (TransactionEntity t : allTxns) {
                if (t.needsReview || "Uncategorized".equalsIgnoreCase(t.category) || "UNSPECIFIED".equalsIgnoreCase(t.category)) {
                    uncategorized.add(t);
                }
            }
        }

        // Plans & Debt Tracker Context
        List<SavingsPlanEntity> activePlans = db.savingsPlanDao().getActive();
        double totalPlansAllocated = db.savingsPlanDao().getTotalAllocated();

        List<DebtTrackerEntity> owedToMe = db.debtTrackerDao().getMoneyOwedToMe();
        List<DebtTrackerEntity> iOwe = db.debtTrackerDao().getMoneyIOwe();
        double totalOwedToMe = db.debtTrackerDao().getTotalOwedToMe();
        double totalIOwe = db.debtTrackerDao().getTotalIOwe();

        // Multi-Account, Scheduled Commitments & Forecast
        double cashBalance = db.accountDao().getCashBalance();
        double creditCardOutstanding = db.accountDao().getTotalCreditCardOutstanding();
        double totalScheduledMonthly = db.scheduledPaymentDao().getTotalMonthlyCommitments();
        double totalSubscriptionsMonthly = db.subscriptionDao().getTotalMonthlySubscriptions();

        FinancialForecastEngine.ForecastResult forecast = FinancialForecastEngine.computeForecast(db, currentBalance, salary);
        double projectedMonthEnd = forecast.projectedMonthEndBalance;

        CompanionProfile companionProfile = auth.getCompanionProfile();

        return new FinancialContextData(
                nickname, initialBalance, currentBalance, salary, salaryFreq,
                totalIncome, totalExpense, monthlyBudget,
                categoryTotals, recentTxns, uncategorized, langPref,
                activePlans, totalPlansAllocated, owedToMe, iOwe,
                totalOwedToMe, totalIOwe,
                cashBalance, creditCardOutstanding, totalScheduledMonthly, totalSubscriptionsMonthly, projectedMonthEnd,
                companionProfile
        );
    }
}
