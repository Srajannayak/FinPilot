package com.finpilot.app.intelligence;

import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.ScheduledPaymentEntity;
import com.finpilot.app.database.SubscriptionEntity;
import com.finpilot.app.util.CurrencyHelper;

import java.util.Calendar;
import java.util.List;

/**
 * FinancialForecastEngine: Computes intelligent, privacy-first month-end forecasts and cash flow estimates.
 * Invariant: Clearly labels predictions as estimates, not guaranteed facts.
 */
public class FinancialForecastEngine {

    public static class ForecastResult {
        public final double currentLiquidBalance;
        public final double expectedSalary;
        public final double scheduledOutflows;
        public final double subscriptionsCost;
        public final double savingsCommitments;
        public final double projectedMonthEndBalance;
        public final String summaryExplanation;

        public ForecastResult(double currentLiquidBalance, double expectedSalary, double scheduledOutflows,
                              double subscriptionsCost, double savingsCommitments,
                              double projectedMonthEndBalance, String summaryExplanation) {
            this.currentLiquidBalance = currentLiquidBalance;
            this.expectedSalary = expectedSalary;
            this.scheduledOutflows = scheduledOutflows;
            this.subscriptionsCost = subscriptionsCost;
            this.savingsCommitments = savingsCommitments;
            this.projectedMonthEndBalance = projectedMonthEndBalance;
            this.summaryExplanation = summaryExplanation;
        }
    }

    public static ForecastResult computeForecast(LocalTransactionDatabase db, double currentLiquidBalance, Double monthlySalary) {
        double salary = (monthlySalary != null && monthlySalary > 0) ? monthlySalary : 0.0;
        double scheduled = 0.0;
        double subscriptions = 0.0;
        double savings = 0.0;

        if (db != null) {
            scheduled = db.scheduledPaymentDao().getTotalMonthlyCommitments();
            subscriptions = db.subscriptionDao().getTotalMonthlySubscriptions();

            List<SavingsPlanEntity> plans = db.savingsPlanDao().getActive();
            if (plans != null) {
                for (SavingsPlanEntity p : plans) {
                    savings += p.monthlyContribution;
                }
            }
        }

        double totalCommitted = scheduled + subscriptions + savings;
        double projected = Math.max(0.0, currentLiquidBalance + salary - totalCommitted);

        String explanation = "Estimated month-end liquid cash: ~" + CurrencyHelper.formatRupee(projected) +
                " based on current balance (" + CurrencyHelper.formatRupee(currentLiquidBalance) + ")" +
                (salary > 0 ? " + salary (" + CurrencyHelper.formatRupee(salary) + ")" : "") +
                " - upcoming commitments (" + CurrencyHelper.formatRupee(totalCommitted) + ").";

        return new ForecastResult(currentLiquidBalance, salary, scheduled, subscriptions, savings, projected, explanation);
    }
}
