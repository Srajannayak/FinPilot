package com.finpilot.app.intelligence;

import android.content.Context;
import android.util.Log;

import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.notification.NotificationHelper;
import com.finpilot.app.util.CurrencyHelper;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * DebtSettlementEngine: Intelligent matching and automated settlement of "They Owe Me" debts.
 * Handles exact repayments, partial repayments, person identity normalization,
 * merchant refund protection, and ledger balance integrity (zero duplicate transactions).
 */
public class DebtSettlementEngine {

    private static final String TAG = "FinPilot_DebtSettlement";

    private static final Set<String> KNOWN_MERCHANTS = new HashSet<>(Arrays.asList(
            "amazon", "flipkart", "swiggy", "zomato", "uber", "ola", "netflix",
            "spotify", "kuku tv", "hotstar", "airtel", "jio", "vi", "tataplay",
            "cred", "paytm", "phonepe", "google", "apple", "blinkit", "zepto",
            "myntra", "ajio", "nykaa", "hdfc", "sbi", "icici", "axis", "kotak"
    ));

    public static class SettlementResult {
        public final boolean isSettled;
        public final boolean isPartial;
        public final DebtTrackerEntity debt;
        public final String notificationMessage;

        public SettlementResult(boolean isSettled, boolean isPartial, DebtTrackerEntity debt, String notificationMessage) {
            this.isSettled = isSettled;
            this.isPartial = isPartial;
            this.debt = debt;
            this.notificationMessage = notificationMessage;
        }
    }

    /**
     * Evaluates whether an incoming transaction corresponds to a repayment for an active "They Owe Me" record.
     */
    public static SettlementResult evaluateAndSettleIncoming(Context context, LocalTransactionDatabase db, TransactionEntity tx) {
        if (tx == null || db == null) {
            return new SettlementResult(false, false, null, null);
        }

        // 1. Guard: Only genuine incoming payments from people (not refunds or merchant credits)
        if (!"income".equalsIgnoreCase(tx.type) && !"INCOME".equalsIgnoreCase(tx.eventType)) {
            return new SettlementResult(false, false, null, null);
        }

        if ("REFUND".equalsIgnoreCase(tx.eventType) || "REVERSAL".equalsIgnoreCase(tx.eventType) || "Refund".equalsIgnoreCase(tx.category)) {
            Log.d(TAG, "Skipping debt settlement: Transaction is a merchant refund (" + tx.title + ")");
            return new SettlementResult(false, false, null, null);
        }

        String senderName = tx.counterpartyName != null && !tx.counterpartyName.isEmpty() ? tx.counterpartyName : tx.title;
        if (isKnownMerchant(senderName)) {
            Log.d(TAG, "Skipping debt settlement: Sender is a known merchant (" + senderName + ")");
            return new SettlementResult(false, false, null, null);
        }

        // 2. Query active debts where money was lent
        List<DebtTrackerEntity> activeDebts = db.debtTrackerDao().getActiveMoneyOwedToMe();
        if (activeDebts == null || activeDebts.isEmpty()) {
            return new SettlementResult(false, false, null, null);
        }

        for (DebtTrackerEntity debt : activeDebts) {
            // 3. Person Identity Matching (Strict person-level confidence check)
            if (isSamePerson(senderName, debt.personName)) {
                double incomingAmount = tx.amount;
                double remaining = debt.amount;

                if (incomingAmount >= remaining) {
                    // Full Settlement
                    debt.paidAmount += remaining;
                    debt.amount = 0.0;
                    debt.status = "SETTLED";
                    debt.settledAt = System.currentTimeMillis();
                    debt.linkedTransactionId = tx.id;
                    db.debtTrackerDao().update(debt);

                    String msg = "💚 " + debt.personName + " paid you " + CurrencyHelper.formatRupee(incomingAmount) +
                            ". I've marked the amount they owed you as settled.";
                    Log.d(TAG, "✅ FULL SETTLEMENT for " + debt.personName + " (debtId=" + debt.id + ", txId=" + tx.id + ")");

                    if (context != null) {
                        NotificationHelper.showNotification(context, "Settlement Recorded", msg);
                    }
                    return new SettlementResult(true, false, debt, msg);

                } else if (incomingAmount > 0) {
                    // Partial Settlement
                    debt.paidAmount += incomingAmount;
                    debt.amount = remaining - incomingAmount;
                    debt.status = "PARTIALLY_PAID";
                    debt.linkedTransactionId = tx.id;
                    db.debtTrackerDao().update(debt);

                    String msg = "💸 " + debt.personName + " paid you " + CurrencyHelper.formatRupee(incomingAmount) +
                            ". " + CurrencyHelper.formatRupee(debt.amount) + " is still outstanding.";
                    Log.d(TAG, "⚠️ PARTIAL SETTLEMENT for " + debt.personName + " (debtId=" + debt.id + ", paid=" + incomingAmount + ", remaining=" + debt.amount + ")");

                    if (context != null) {
                        NotificationHelper.showNotification(context, "Partial Payment Received", msg);
                    }
                    return new SettlementResult(false, true, debt, msg);
                }
            }
        }

        return new SettlementResult(false, false, null, null);
    }

    /**
     * Determines whether two person name representations refer to the same individual.
     */
    public static boolean isSamePerson(String nameA, String nameB) {
        if (nameA == null || nameB == null) return false;
        String a = normalizeName(nameA);
        String b = normalizeName(nameB);
        if (a.isEmpty() || b.isEmpty()) return false;

        // Exact normalized match
        if (a.equals(b)) return true;

        // One is a single first name and matches the start of full name (e.g. "Rahul" vs "Rahul Kumar")
        String[] tokensA = a.split("\\s+");
        String[] tokensB = b.split("\\s+");

        if (tokensA.length == 1 && tokensB.length >= 1 && tokensA[0].equals(tokensB[0])) {
            return true;
        }
        if (tokensB.length == 1 && tokensA.length >= 1 && tokensB[0].equals(tokensA[0])) {
            return true;
        }

        // Both have multiple tokens: If first name matches and last name is different, they are DIFFERENT people
        if (tokensA.length >= 2 && tokensB.length >= 2) {
            if (tokensA[0].equals(tokensB[0]) && !tokensA[tokensA.length - 1].equals(tokensB[tokensB.length - 1])) {
                return false; // e.g. "Rahul Sharma" != "Rahul Kumar"
            }
            if (tokensA[0].equals(tokensB[0]) && tokensA[tokensA.length - 1].equals(tokensB[tokensB.length - 1])) {
                return true; // e.g. "Rahul S Kumar" == "Rahul Kumar"
            }
        }

        return false;
    }

    public static boolean isKnownMerchant(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        for (String m : KNOWN_MERCHANTS) {
            if (lower.contains(m)) return true;
        }
        return false;
    }

    private static String normalizeName(String raw) {
        if (raw == null) return "";
        String s = raw.toLowerCase(Locale.ROOT).trim();
        s = s.replaceAll("^(mr\\.?|mrs\\.?|ms\\.?|dr\\.?)\\s+", "");
        s = s.replaceAll("[^a-z0-9\\s]", " ");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    /**
     * Manually records a payment against a debt.
     */
    public static void recordManualPayment(LocalTransactionDatabase db, long debtId, double paymentAmount, String note) {
        if (db == null || paymentAmount <= 0) return;
        DebtTrackerEntity debt = db.debtTrackerDao().getById(debtId);
        if (debt == null) return;

        if (debt.originalAmount <= 0) {
            debt.originalAmount = debt.amount + debt.paidAmount;
        }

        debt.paidAmount += paymentAmount;
        debt.amount = Math.max(0.0, debt.amount - paymentAmount);
        if (debt.amount <= 0.001) {
            debt.status = "SETTLED";
            debt.settledAt = System.currentTimeMillis();
        } else {
            debt.status = "PARTIALLY_PAID";
        }
        if (note != null && !note.isEmpty()) {
            debt.notes = (debt.notes != null ? debt.notes + "\n" : "") + "Paid ₹" + paymentAmount + ": " + note;
        }
        db.debtTrackerDao().update(debt);
    }

    /**
     * Reverts a settlement, restoring the original balance.
     */
    public static void undoSettlement(LocalTransactionDatabase db, long debtId) {
        if (db == null) return;
        DebtTrackerEntity debt = db.debtTrackerDao().getById(debtId);
        if (debt == null) return;

        if (debt.originalAmount > 0) {
            debt.amount = debt.originalAmount;
        } else {
            debt.amount += debt.paidAmount;
        }
        debt.paidAmount = 0.0;
        debt.status = "PENDING";
        debt.settledAt = 0;
        debt.linkedTransactionId = null;
        db.debtTrackerDao().update(debt);
    }
}
