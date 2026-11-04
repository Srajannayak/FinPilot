package com.finpilot.app.intelligence;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Universal Financial Evidence Classifier (Hardening Layer).
 *
 * Implements strict, general transaction classification across Google Pay, PhonePe, Paytm,
 * BHIM, bank SMS, UPI apps, telecom apps, merchants, subscriptions, refunds, mandates,
 * and promotional notifications.
 *
 * Core Decision Logic:
 * A. Is this actually a financial event?
 * B. What is the financial direction? (OUTFLOW vs INFLOW vs NONE)
 * C. What kind of financial event is it? (EXPENSE, INCOME, REFUND, REVERSAL, etc.)
 * D. What is the payment status? (COMPLETED, FAILED, PENDING, INFORMATIONAL, etc.)
 * E. What is the deterministic Financial Evidence Score (0–100)?
 */
public class FinancialEvidenceClassifier {

    public static class ClassificationResult {
        public final TransactionEventType eventType;
        public final Direction direction;
        public final PaymentStatus paymentStatus;
        public final int evidenceScore;
        public final boolean isFinancialMovement;
        public final String primaryReason;

        public ClassificationResult(
                TransactionEventType eventType,
                Direction direction,
                PaymentStatus paymentStatus,
                int evidenceScore,
                boolean isFinancialMovement,
                String primaryReason) {
            this.eventType = eventType;
            this.direction = direction;
            this.paymentStatus = paymentStatus;
            this.evidenceScore = evidenceScore;
            this.isFinancialMovement = isFinancialMovement;
            this.primaryReason = primaryReason;
        }

        @Override
        public String toString() {
            return "ClassificationResult{" +
                    "eventType=" + eventType +
                    ", direction=" + direction +
                    ", paymentStatus=" + paymentStatus +
                    ", score=" + evidenceScore +
                    ", isFinancialMovement=" + isFinancialMovement +
                    ", reason='" + primaryReason + '\'' +
                    '}';
        }
    }

    // ── Negative Context Indicators ──────────────────────────────────────────

    // 1. Promotional & Offer Keywords
    private static final List<String> PROMO_PHRASES = Arrays.asList(
            "recharge plan", "recharge plans", "plan available", "plan starting",
            "get 84 days", "days at ₹", "days at rs", "special offer", "limited offer",
            "limited period offer", "pre-approved loan", "get a loan", "apply for loan",
            "instant loan", "credit card offer", "apply now", "win cashback", "chance to win",
            "scratch card", "spin the wheel", "earn rewards", "refer & earn", "refer and earn",
            "cashback alert", "exclusive offer", "save up to", "enjoy unlimited", "buy now",
            "claim your", "pack at", "offer valid", "congratulations! you have won"
    );

    // 2. AutoPay Setup / Mandate Keywords (Not actual money movement)
    private static final List<String> AUTOPAY_MANDATE_PHRASES = Arrays.asList(
            "autopay setup", "autopay mandate created", "autopay mandate registered",
            "autopay mandate approved", "autopay mandate activated", "autopay mandate",
            "autopay activated", "autopay registered", "autopay enabled", "autopay set up",
            "mandate created", "mandate registered", "mandate approved", "mandate setup",
            "mandate activated", "mandate enabled", "mandate request",
            "recurring payment enabled", "standing instruction created", "standing instruction registered",
            "upi autopay enabled", "upi autopay created", "upi autopay registered",
            "subscription mandate approved", "subscription mandate created", "e-mandate created",
            "e-mandate registered", "emandate registered", "emandate created"
    );

    // 3. Payment Request Phrases (Pending/Unapproved)
    private static final List<String> PAYMENT_REQUEST_PHRASES = Arrays.asList(
            "payment request", "requested money", "requested ₹", "requested rs",
            "request for ₹", "request for rs", "request from", "remind to pay",
            "complete your payment", "is requesting", "has requested"
    );

    // 4. Failed / Declined Phrases
    private static final List<String> FAILED_PHRASES = Arrays.asList(
            "failed", "declined", "cancelled", "unsuccessful", "timed out",
            "could not complete", "txn failed", "payment failed", "transaction failed",
            "payment declined", "transaction declined", "payment cancelled", "transaction cancelled"
    );

    // 5. Pending / Processing Phrases
    private static final List<String> PENDING_PHRASES = Arrays.asList(
            "payment pending", "transaction pending", "payment processing", "processing your payment",
            "payment initiated", "transaction in progress", "pending confirmation"
    );

    // 6. OTP & Security Phrases
    private static final List<String> OTP_PHRASES = Arrays.asList(
            "otp is", "is your otp", "one time password", "one-time password",
            "verification code", "security code", "passcode is", "secret code",
            "do not share", "never share", "login alert", "temporary password"
    );

    // Reference ID Pattern
    private static final Pattern REF_PATTERN = Pattern.compile(
            "\\b(?:UPI\\s*Ref|Ref(?:erence)?|Txn\\s*(?:ID|#)|UTR|RRN|IMPS\\s*Ref)\\s*[:=#.]?\\s*([A-Za-z0-9_-]{6,25})\\b",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * Evaluates text content and returns a comprehensive classification result.
     */
    public static ClassificationResult classify(String text, String packageName) {
        if (text == null || text.trim().isEmpty()) {
            return new ClassificationResult(
                    TransactionEventType.UNKNOWN,
                    Direction.NONE,
                    PaymentStatus.INFORMATIONAL,
                    0,
                    false,
                    "Null or empty content"
            );
        }

        String lower = text.toLowerCase(Locale.ENGLISH).trim();

        // ── Phase 1: High-Priority Negative / Filter Checks ───────────────────

        // 1. Failed / Declined Payments
        for (String phrase : FAILED_PHRASES) {
            if (lower.contains(phrase)) {
                return new ClassificationResult(
                        TransactionEventType.UNKNOWN,
                        Direction.OUTFLOW,
                        PaymentStatus.FAILED,
                        20,
                        false,
                        "Payment failed or declined: " + phrase
                );
            }
        }

        // 2. OTP / Security Alert
        for (String phrase : OTP_PHRASES) {
            if (lower.contains(phrase) && !hasStrongDebitCreditAction(lower)) {
                return new ClassificationResult(
                        TransactionEventType.OTP,
                        Direction.NONE,
                        PaymentStatus.INFORMATIONAL,
                        10,
                        false,
                        "OTP or security verification alert: " + phrase
                );
            }
        }

        // 3. Payment Requests (Unapproved incoming or outgoing requests)
        for (String phrase : PAYMENT_REQUEST_PHRASES) {
            if (lower.contains(phrase) && !hasExplicitPastPayment(lower)) {
                return new ClassificationResult(
                        TransactionEventType.PAYMENT_REQUEST,
                        Direction.NONE,
                        PaymentStatus.REQUESTED,
                        25,
                        false,
                        "Payment request / reminder: " + phrase
                );
            }
        }

        // 4. AutoPay / Mandate Setup vs Execution Disambiguation
        boolean isAutopayMandatePhrase = false;
        String matchedMandatePhrase = null;
        for (String phrase : AUTOPAY_MANDATE_PHRASES) {
            if (lower.contains(phrase)) {
                isAutopayMandatePhrase = true;
                matchedMandatePhrase = phrase;
                break;
            }
        }

        if (isAutopayMandatePhrase) {
            // Check if there is explicit past debit execution: e.g. "AutoPay payment of ₹699 was debited"
            boolean hasActualDebitExecution = lower.contains("was debited") || lower.contains("debited") ||
                    lower.contains("payment of") && lower.contains("debited");

            if (!hasActualDebitExecution || lower.contains("mandate created") || lower.contains("mandate registered") ||
                    lower.contains("mandate approved") || lower.contains("setup") || lower.contains("activated") || lower.contains("enabled")) {
                return new ClassificationResult(
                        TransactionEventType.AUTOPAY_MANDATE,
                        Direction.NONE,
                        PaymentStatus.INFORMATIONAL,
                        30,
                        false,
                        "AutoPay/Mandate registration event: " + matchedMandatePhrase
                );
            }
        }

        // 5. Promotional / Telecom Offer vs Real Recharge Disambiguation
        boolean isPromoHit = false;
        String matchedPromo = null;
        for (String promo : PROMO_PHRASES) {
            if (lower.contains(promo)) {
                isPromoHit = true;
                matchedPromo = promo;
                break;
            }
        }

        if (isPromoHit) {
            // Check if there is explicit evidence that money was actually debited/recharged
            boolean hasExplicitRechargeSuccess = (lower.contains("recharge") && (lower.contains("was successful") || lower.contains("successful") || lower.contains("completed"))) ||
                    ((lower.contains("debited") || lower.contains("paid") || lower.contains("payment")) && (lower.contains("recharge") || lower.contains("successful") || lower.contains("airtel") || lower.contains("jio") || lower.contains("vi")));

            if (!hasExplicitRechargeSuccess) {
                return new ClassificationResult(
                        TransactionEventType.PROMOTION,
                        Direction.NONE,
                        PaymentStatus.INFORMATIONAL,
                        15,
                        false,
                        "Promotional / telecom plan offer: " + matchedPromo
                );
            }
        }

        // 6. Pending / Processing Status
        for (String phrase : PENDING_PHRASES) {
            if (lower.contains(phrase)) {
                return new ClassificationResult(
                        TransactionEventType.EXPENSE,
                        Direction.OUTFLOW,
                        PaymentStatus.PENDING,
                        40,
                        false,
                        "Payment pending / processing: " + phrase
                );
            }
        }

        // ── Phase 2: Direction & Event Type Classification ───────────────────

        // 1. Check for Refund / Reversal semantics FIRST
        if (hasRefundSemantics(lower)) {
            boolean isReversal = lower.contains("reversed") || lower.contains("reversal");
            TransactionEventType eventType = isReversal ? TransactionEventType.REVERSAL : TransactionEventType.REFUND;
            int score = calculateEvidenceScore(lower, true, true);
            return new ClassificationResult(
                    eventType,
                    Direction.INFLOW,
                    PaymentStatus.COMPLETED,
                    score,
                    true,
                    "Explicit refund / reversal detected"
            );
        }

        // 2. Check Internal Transfer between user's own accounts
        if (isInternalTransfer(lower)) {
            int score = calculateEvidenceScore(lower, false, false);
            return new ClassificationResult(
                    TransactionEventType.INTERNAL_TRANSFER,
                    Direction.OUTFLOW,
                    PaymentStatus.COMPLETED,
                    score,
                    true,
                    "Internal transfer between user's own accounts detected"
            );
        }

        // 3. Check Inflow / Credit semantics (e.g. "Rahul paid you ₹500", "₹500 received from Rahul", "A/c credited")
        if (hasInflowSemantics(lower)) {
            int score = calculateEvidenceScore(lower, true, false);
            return new ClassificationResult(
                    TransactionEventType.INCOME,
                    Direction.INFLOW,
                    PaymentStatus.COMPLETED,
                    score,
                    true,
                    "Inflow / credit event verified"
            );
        }

        // 3. Check Outflow / Debit semantics (e.g. "Paid ₹699 to Kuku TV", "Payment of ₹185 to Uber successful", "A/c debited")
        if (hasOutflowSemantics(lower)) {
            TransactionEventType eventType = TransactionEventType.EXPENSE;
            String reason = "Outflow / expense debit event verified";

            if (isRecurringDeposit(lower)) {
                eventType = TransactionEventType.RD_CONTRIBUTION;
                reason = "Recurring Deposit (RD) contribution detected";
            } else if (isSipInvestment(lower)) {
                eventType = TransactionEventType.SIP_CONTRIBUTION;
                reason = "SIP investment contribution detected";
            } else if (isInvestmentContribution(lower)) {
                eventType = TransactionEventType.INVESTMENT_CONTRIBUTION;
                reason = "Investment contribution / mutual fund purchase detected";
            } else if (isInternalTransfer(lower)) {
                eventType = TransactionEventType.INTERNAL_TRANSFER;
                reason = "Internal transfer between user's own accounts detected";
            } else if (isSavingsTransfer(lower)) {
                eventType = TransactionEventType.SAVINGS_CONTRIBUTION;
                reason = "Savings allocation / goal transfer detected";
            } else if (lower.contains("recharge")) {
                eventType = TransactionEventType.RECHARGE;
            } else if (lower.contains("bill paid") || lower.contains("electricity") || lower.contains("water bill")) {
                eventType = TransactionEventType.BILL_PAYMENT;
            } else if (lower.contains("atm wdl") || lower.contains("atm withdrawal")) {
                eventType = TransactionEventType.CASH_WITHDRAWAL;
            }

            int score = calculateEvidenceScore(lower, false, false);
            return new ClassificationResult(
                    eventType,
                    Direction.OUTFLOW,
                    PaymentStatus.COMPLETED,
                    score,
                    true,
                    reason
            );
        }

        // Fallback: If amount exists but NO financial movement action is found
        return new ClassificationResult(
                TransactionEventType.UNKNOWN,
                Direction.NONE,
                PaymentStatus.INFORMATIONAL,
                20,
                false,
                "No explicit money movement action or direction found"
        );
    }

    /**
     * Determines whether text contains clear Refund signals.
     */
    public static boolean hasRefundSemantics(String lower) {
        return lower.contains("refunded") || lower.contains("refund") ||
                lower.contains("credited back") || lower.contains("reversed") ||
                lower.contains("reversal") || lower.contains("payment reversed") ||
                lower.contains("amount reversed") || lower.contains("refund processed") ||
                lower.contains("refund initiated");
    }

    /**
     * Determines whether text contains clear Inflow signals.
     */
    public static boolean hasInflowSemantics(String lower) {
        if (hasRefundSemantics(lower)) return true;

        if (lower.contains("paid you") || lower.contains("sent you") ||
                lower.contains("received") || lower.contains("credited") ||
                lower.contains("credit") || lower.contains("money received") ||
                lower.contains("cashback received") || lower.contains("transferred to your") ||
                lower.contains("amount credited") || lower.contains("deposited in your") ||
                lower.contains("deposited") || lower.contains("salary") || lower.contains("payroll")) {
            return true;
        }

        return false;
    }

    /**
     * Determines whether text contains clear Outflow signals.
     */
    public static boolean hasOutflowSemantics(String lower) {
        if (hasRefundSemantics(lower)) return false;

        if (lower.contains("paid") || lower.contains("debited") || lower.contains("debit") ||
                lower.contains("spent") || lower.contains("charged") || lower.contains("withdrawn") ||
                lower.contains("withdrawal") || lower.contains("deducted") || lower.contains("amount deducted") ||
                lower.contains("payment to") || lower.contains("payment for") || lower.contains("payment made") ||
                lower.contains("payment of") || lower.contains("payment successful") || lower.contains("payment completed") ||
                lower.contains("successfully paid") || lower.contains("recharge successful") ||
                lower.contains("recharge of") || lower.contains("recharged") ||
                lower.contains("money sent") || lower.contains("sent to") ||
                lower.contains("sent rs") || lower.contains("sent inr") || lower.contains("sent ₹") ||
                (lower.contains("sent") && (lower.contains("from") || lower.contains("to"))) ||
                lower.contains("pos purchase") || lower.contains("pos txn") ||
                lower.contains("autopay payment") || lower.contains("bill paid")) {
            return true;
        }

        return false;
    }

    private static boolean hasStrongDebitCreditAction(String lower) {
        return lower.contains("debited") || lower.contains("credited") ||
                lower.contains("paid to") || lower.contains("paid you") ||
                lower.contains("refund") || lower.contains("refunded");
    }

    private static boolean hasExplicitPastPayment(String lower) {
        return lower.contains("successfully paid") || lower.contains("paid to") ||
                lower.contains("debited") || lower.contains("payment successful") ||
                lower.contains("payment of");
    }

    /**
     * Calculates the deterministic Financial Evidence Score (0–100).
     */
    public static int calculateEvidenceScore(String lower, boolean isInflow, boolean isRefund) {
        int score = 75; // Strong base score for verified financial grammar

        if (isRefund || lower.contains("refund") || lower.contains("refunded")) {
            score += 15;
        }

        if (lower.contains("debited") || lower.contains("credited") ||
                lower.contains("paid you") || lower.contains("paid to") ||
                lower.contains("sent you") || lower.contains("payment of")) {
            score += 10;
        }

        if (lower.contains("successful") || lower.contains("completed") || lower.contains("success")) {
            score += 10;
        }

        if (REF_PATTERN.matcher(lower).find() || lower.contains("ref no") || lower.contains("utr") || lower.contains("rrn") || lower.contains("txn id")) {
            score += 10;
        }

        if (lower.contains("a/c") || lower.contains("account") || lower.contains("xx") || lower.contains("ending")) {
            score += 5;
        }

        return Math.min(100, Math.max(80, score));
    }

    public static boolean isRecurringDeposit(String lower) {
        if (lower == null) return false;
        return lower.contains("recurring deposit") || lower.contains("towards rd") ||
                lower.contains("rd installment") || lower.contains("rd a/c") ||
                lower.contains("rd account") || lower.contains("rd debit") ||
                lower.contains("rd contribution") || lower.contains("towards recurring deposit");
    }

    public static boolean isSipInvestment(String lower) {
        if (lower == null) return false;
        return lower.contains("sip payment") || lower.contains("sip installment") ||
                lower.contains("sip debited") || lower.contains("mutual fund sip") ||
                lower.contains("towards sip") || lower.contains("sip purchase") ||
                lower.contains("sip of rs") || lower.contains("sip of inr") ||
                lower.contains("sip of ₹") || lower.contains("sip successful") ||
                (lower.contains("sip") && (lower.contains("successful") || lower.contains("debited") || lower.contains("executed")));
    }

    public static boolean isInvestmentContribution(String lower) {
        if (lower == null) return false;
        boolean hasPlatform = lower.contains("zerodha") || lower.contains("groww") ||
                lower.contains("kuvera") || lower.contains("etmoney") || lower.contains("coin by zerodha") ||
                lower.contains("uti mutual fund") || lower.contains("hdfc mutual fund") ||
                lower.contains("sbi mutual fund") || lower.contains("icici prudential") ||
                lower.contains("nippon india") || lower.contains("axis mutual fund") ||
                lower.contains("mirae asset") || lower.contains("parag parikh") ||
                lower.contains("investment account") || lower.contains("towards investment") ||
                lower.contains("mutual fund");

        return hasPlatform && (lower.contains("debited") || lower.contains("paid") ||
                lower.contains("transferred") || lower.contains("invest") || lower.contains("units"));
    }

    public static boolean isInternalTransfer(String lower) {
        if (lower == null) return false;
        return lower.contains("transferred to my") || lower.contains("transferred to self") ||
                lower.contains("transfer to self") || lower.contains("own account") ||
                lower.contains("self transfer") || lower.contains("internal transfer") ||
                lower.contains("transferred to your other a/c") ||
                lower.contains("savings a/c to current a/c") || lower.contains("current a/c to savings a/c");
    }

    public static boolean isSavingsTransfer(String lower) {
        if (lower == null) return false;
        return lower.contains("savings goal") || lower.contains("savings plan") ||
                lower.contains("trip fund") || lower.contains("emergency fund") ||
                lower.contains("transferred to savings");
    }
}
