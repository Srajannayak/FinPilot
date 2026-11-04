package com.finpilot.app.intelligence;

import android.content.Context;
import android.util.Log;

import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.PlanContributionEntity;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.notification.NotificationHelper;
import com.finpilot.app.util.CurrencyHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * SavingsPlanEngine: Manages intelligent matching, contribution accumulation,
 * schedule advancement, and non-expense validation for Savings Plans, RDs, SIPs, and Goals.
 */
public class SavingsPlanEngine {

    private static final String TAG = "FinPilot_SavingsPlan";

    public static class MatchingResult {
        public final boolean isMatched;
        public final SavingsPlanEntity plan;
        public final String notificationMessage;

        public MatchingResult(boolean isMatched, SavingsPlanEntity plan, String notificationMessage) {
            this.isMatched = isMatched;
            this.plan = plan;
            this.notificationMessage = notificationMessage;
        }
    }

    /**
     * Evaluates whether an incoming transaction corresponds to an active Savings / RD / SIP plan.
     */
    public static MatchingResult evaluateAndMatchPlan(Context context, LocalTransactionDatabase db, TransactionEntity tx) {
        if (tx == null || db == null) {
            return new MatchingResult(false, null, null);
        }

        TransactionEventType eventType = TransactionEventType.fromString(tx.eventType);

        // 1. Guard: Only evaluate if the transaction is classified as a savings, investment, or transfer event
        boolean isSavingsSignal = eventType.isSavingsOrInvestment() ||
                "Savings".equalsIgnoreCase(tx.category) ||
                "Investments".equalsIgnoreCase(tx.category) ||
                "SAVINGS".equalsIgnoreCase(tx.transactionIntent) ||
                "INVESTMENT".equalsIgnoreCase(tx.transactionIntent);

        if (!isSavingsSignal) {
            return new MatchingResult(false, null, null);
        }

        List<SavingsPlanEntity> activePlans = db.savingsPlanDao().getActive();
        if (activePlans == null || activePlans.isEmpty()) {
            return new MatchingResult(false, null, null);
        }

        SavingsPlanEntity matchedPlan = findBestMatchingPlan(tx, activePlans);
        if (matchedPlan != null) {
            // Link transaction
            tx.savingsPlanId = matchedPlan.id;
            db.transactionDao().update(tx);

            // Increment plan accumulated amount
            matchedPlan.currentAmount += tx.amount;
            matchedPlan.nextContributionDate = matchedPlan.calculateNextCycleDate();
            matchedPlan.updatedAt = System.currentTimeMillis();

            if (matchedPlan.targetAmount > 0 && matchedPlan.currentAmount >= matchedPlan.targetAmount) {
                matchedPlan.status = "COMPLETED";
            }
            db.savingsPlanDao().update(matchedPlan);

            // Record contribution history
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
            String date = (tx.date != null && !tx.date.isEmpty()) ? tx.date : today;
            PlanContributionEntity contribution = new PlanContributionEntity(
                    matchedPlan.id, tx.id, tx.amount, date, "Detected from " + (tx.title != null ? tx.title : "Bank")
            );
            db.savingsPlanDao().insertContribution(contribution);

            String msg = "💰 " + CurrencyHelper.formatRupee(tx.amount) + " added to " + matchedPlan.title +
                    ". Total accumulated: " + CurrencyHelper.formatRupee(matchedPlan.currentAmount);

            Log.d(TAG, "✅ Matched plan '" + matchedPlan.title + "' for txId=" + tx.id + " (amount=" + tx.amount + ")");

            if (context != null) {
                NotificationHelper.showNotification(context, "Savings Contribution Detected", msg);
            }

            return new MatchingResult(true, matchedPlan, msg);
        }

        return new MatchingResult(false, null, null);
    }

    private static SavingsPlanEntity findBestMatchingPlan(TransactionEntity tx, List<SavingsPlanEntity> plans) {
        String txTitle = (tx.title != null ? tx.title : "").toLowerCase(Locale.ENGLISH);
        String counterparty = (tx.counterpartyName != null ? tx.counterpartyName : "").toLowerCase(Locale.ENGLISH);
        String eventTypeStr = tx.eventType != null ? tx.eventType.toUpperCase(Locale.ROOT) : "";

        // 1. Strict match: Same type + Same provider/title + Matching amount
        for (SavingsPlanEntity p : plans) {
            boolean typeMatches = isTypeMatch(eventTypeStr, p.planType);
            boolean providerMatches = isProviderMatch(p.provider, txTitle, counterparty);
            boolean amountMatches = Math.abs(p.monthlyContribution - tx.amount) < 1.0;

            if (typeMatches && (providerMatches || isTitleMatch(p.title, txTitle)) && (amountMatches || p.monthlyContribution <= 0)) {
                return p;
            }
        }

        // 2. Secondary match: Type match + Amount match
        for (SavingsPlanEntity p : plans) {
            boolean typeMatches = isTypeMatch(eventTypeStr, p.planType);
            boolean amountMatches = Math.abs(p.monthlyContribution - tx.amount) < 1.0;

            if (typeMatches && amountMatches && p.monthlyContribution > 0) {
                return p;
            }
        }

        // 3. Title fuzzy match (e.g. "Goa Trip" matches "Goa Trip Fund")
        for (SavingsPlanEntity p : plans) {
            if (isTitleMatch(p.title, txTitle) || isTitleMatch(p.title, counterparty)) {
                return p;
            }
        }

        return null;
    }

    private static boolean isTypeMatch(String eventType, String planType) {
        if (eventType == null || planType == null) return false;
        String e = eventType.toUpperCase(Locale.ROOT);
        String p = planType.toUpperCase(Locale.ROOT);

        if (e.contains("RD") && (p.contains("RD") || p.contains("FIXED_DEPOSIT"))) return true;
        if (e.contains("SIP") && (p.contains("SIP") || p.contains("INVESTMENT"))) return true;
        if (e.contains("INVESTMENT") && (p.contains("INVESTMENT") || p.contains("SIP"))) return true;
        if (e.contains("SAVINGS") && (p.contains("SAVINGS") || p.contains("FUND") || p.contains("CUSTOM"))) return true;
        if (e.contains("INTERNAL_TRANSFER") && (p.contains("SAVINGS") || p.contains("CUSTOM"))) return true;

        return false;
    }

    private static boolean isProviderMatch(String provider, String title, String counterparty) {
        if (provider == null || provider.trim().isEmpty()) return false;
        String p = provider.toLowerCase(Locale.ENGLISH).trim();
        return title.contains(p) || counterparty.contains(p);
    }

    private static boolean isTitleMatch(String planTitle, String txText) {
        if (planTitle == null || planTitle.trim().isEmpty() || txText == null || txText.trim().isEmpty()) return false;
        String p = planTitle.toLowerCase(Locale.ENGLISH).trim();
        return txText.contains(p);
    }

    /**
     * Finds active plans that have missed / overdue expected contributions.
     */
    public static List<String> getMissedContributionAlerts(LocalTransactionDatabase db) {
        List<String> alerts = new ArrayList<>();
        if (db == null) return alerts;

        List<SavingsPlanEntity> active = db.savingsPlanDao().getActive();
        if (active == null) return alerts;

        for (SavingsPlanEntity plan : active) {
            if (plan.isContributionOverdue() && plan.monthlyContribution > 0) {
                String warning = "⚠️ " + plan.title + " contribution not detected. Your " +
                        CurrencyHelper.formatRupee(plan.monthlyContribution) +
                        " contribution was expected around " + plan.nextContributionDate +
                        ", but FinPilot hasn't detected it yet.";
                alerts.add(warning);
            }
        }

        return alerts;
    }

    /**
     * Manually links a transaction to a savings plan and records the contribution.
     */
    public static void manuallyLinkTransaction(LocalTransactionDatabase db, long transactionId, long planId) {
        if (db == null) return;
        TransactionEntity tx = db.transactionDao().getById(transactionId);
        SavingsPlanEntity plan = db.savingsPlanDao().getById(planId);
        if (tx == null || plan == null) return;

        tx.savingsPlanId = plan.id;
        if (!TransactionEventType.fromString(tx.eventType).isSavingsOrInvestment()) {
            tx.eventType = "SAVINGS_CONTRIBUTION";
        }
        db.transactionDao().update(tx);

        plan.currentAmount += tx.amount;
        plan.updatedAt = System.currentTimeMillis();
        db.savingsPlanDao().update(plan);

        String date = tx.date != null ? tx.date : new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        PlanContributionEntity contribution = new PlanContributionEntity(
                plan.id, tx.id, tx.amount, date, "Manually linked"
        );
        db.savingsPlanDao().insertContribution(contribution);
    }
}
