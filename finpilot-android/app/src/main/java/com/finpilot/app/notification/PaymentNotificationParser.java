package com.finpilot.app.notification;

import android.content.Context;
import android.util.Log;

import com.finpilot.app.intelligence.CategoryIntelligenceEngine;
import com.finpilot.app.intelligence.Direction;
import com.finpilot.app.intelligence.FinancialEvidenceClassifier;
import com.finpilot.app.intelligence.MerchantAliasRegistry;
import com.finpilot.app.intelligence.MerchantNormalizer;
import com.finpilot.app.intelligence.PaymentStatus;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionEventType;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Production parser for UPI and Payment App notifications.
 *
 * Dynamically extracts actual financial transactions (amount, direction, merchant/person, reference)
 * from real-device notifications without any synthetic data or hardcoded fallbacks.
 */
public class PaymentNotificationParser {

    public static final String DEBUG_TAG = "FinPilot_UPI_DEBUG";
    private static final String TAG = "FinPilot_NotifParser";

    public enum RejectionReason {
        NONE,
        NULL_OR_EMPTY,
        OTP_OR_SECURITY,
        PROMOTIONAL_OR_OFFER,
        FAILED_OR_CANCELLED,
        PENDING_REQUEST,
        BALANCE_INQUIRY,
        NO_PAYMENT_SIGNAL,
        NO_VALID_AMOUNT,
        LOW_CONFIDENCE
    }

    // ── Directional Extraction Patterns ────────────────────────────────────────

    // Refund 1: "[MERCHANT] refunded ₹[AMOUNT]"
    // e.g. "Kuku TV refunded ₹699", "Amazon refunded ₹120.50"
    private static final Pattern REFUND_FROM_PATTERN = Pattern.compile(
            "(?:(?:Google Pay|GPay|PhonePe|Paytm|BHIM|Amazon Pay|CRED)\\s+)?([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)\\s+refunded\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // Refund 2: "₹[AMOUNT] refunded by [MERCHANT]"
    // e.g. "₹699 refunded by Kuku TV", "Rs. 250 refunded by Swiggy"
    private static final Pattern AMOUNT_REFUNDED_BY_PATTERN = Pattern.compile(
            "(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+refunded\\s+by\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+(?:via|using|on|ref|txn|upi)|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // Refund 3: "₹[AMOUNT] credited back" / "₹[AMOUNT] has been credited back"
    // e.g. "₹699 credited back", "₹699 has been credited back by Kuku TV"
    private static final Pattern AMOUNT_CREDITED_BACK_PATTERN = Pattern.compile(
            "(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+(?:has\\s+been\\s+)?credited\\s+back(?:\\s+by\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*))?(?:\\s+(?:via|using|on|ref|txn|upi)|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // 1. Income: "[PERSON] paid you ₹[AMOUNT]" / "[PERSON] has paid you ₹[AMOUNT]"
    // e.g. "TRISHA R PRABHU paid you ₹1.00", "Amit has paid you Rs. 500"
    private static final Pattern SENDER_PAID_YOU_PATTERN = Pattern.compile(
            "(?:(?:Google Pay|GPay|PhonePe|Paytm|BHIM|Amazon Pay|CRED)\\s+)?([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)\\s+(?:has\\s+)?paid\\s+you\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // 2. Income: "[PERSON] sent you ₹[AMOUNT]" / "[PERSON] has sent you ₹[AMOUNT]"
    // e.g. "Rahul Kumar sent you ₹500", "Rahul sent you ₹50.00"
    private static final Pattern SENDER_SENT_YOU_PATTERN = Pattern.compile(
            "(?:(?:Google Pay|GPay|PhonePe|Paytm|BHIM|Amazon Pay|CRED)\\s+)?([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)\\s+(?:has\\s+)?sent\\s+you\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // 3. Income: "Received ₹[AMOUNT] from [PERSON]" / "Credited by [PERSON]"
    // e.g. "Received ₹500 from Rahul Kumar", "Payment received of ₹1,000 from Amit"
    private static final Pattern RECEIVED_FROM_PATTERN = Pattern.compile(
            "(?:received(?:\\s+payment(?:\\s+of)?)?|credited|money received|payment received)\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)?\\s*from\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+(?:via|using|on|ref|txn|upi)|\\s+[₹RsINR0-9.,]+|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // 4. Income: "₹[AMOUNT] received from [PERSON]"
    // e.g. "₹1,000 received from Amit", "Rs. 500 received from Rahul"
    private static final Pattern AMOUNT_RECEIVED_FROM_PATTERN = Pattern.compile(
            "(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+received\\s+from\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+(?:via|using|on|ref|txn|upi)|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // 5. Expense: "[You] paid/sent ₹[AMOUNT] to [MERCHANT]"
    // e.g. "You paid ₹220 to Swiggy", "Paid ₹500 to Amazon", "Payment of ₹185 to Uber successful"
    private static final Pattern PAID_TO_PATTERN = Pattern.compile(
            "(?:you\\s+)?(?:paid(?:\\s+(?:Rs[.:]?|INR[.:]?|₹[:.]?)?\\s*[0-9,.]+)?\\s+to|sent(?:\\s+(?:Rs[.:]?|INR[.:]?|₹[:.]?)?\\s*[0-9,.]+)?\\s+to|transferred(?:\\s+(?:Rs[.:]?|INR[.:]?|₹[:.]?)?\\s*[0-9,.]+)?\\s+to|payment(?:\\s+of\\s+(?:Rs[.:]?|INR[.:]?|₹[:.]?)?\\s*[0-9,.]+)?\\s+to|payment(?:\\s+of\\s+(?:Rs[.:]?|INR[.:]?|₹[:.]?)?\\s*[0-9,.]+)?\\s+for|paid at|spent at|money sent to|payment to)\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+(?:successful|completed|via|using|on|ref|txn|upi|for)|\\s+[₹RsINR0-9.,]+|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // 6. Expense: "₹[AMOUNT] paid to [MERCHANT]" / "₹[AMOUNT] sent to [MERCHANT]"
    // e.g. "₹300 paid to Rahul", "₹220 paid to Swiggy", "₹1,25,000.50 paid to Reliance Retail"
    private static final Pattern AMOUNT_PAID_TO_PATTERN = Pattern.compile(
            "(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+(?:paid|sent|transferred|debited)\\s+to\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+(?:successful|completed|via|using|on|ref|txn|upi)|[.,;!|]|$)",
            Pattern.CASE_INSENSITIVE
    );

    // 7. Recharge: "Recharge of ₹399 successful for Airtel mobile"
    private static final Pattern RECHARGE_PATTERN = Pattern.compile(
            "recharge(?:\\s+of)?\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s+(?:was\\s+)?successful(?:\\s+for\\s+([A-Za-z0-9&'_-]+(?:\\s+[A-Za-z0-9&'_-]+)*)(?:\\s+mobile|\\s+[0-9]{10}|[.,;!|]|$))?",
            Pattern.CASE_INSENSITIVE
    );

    // ── Generic Amount Fallback Patterns ───────────────────────────────────────
    private static final Pattern CURRENCY_PREFIX_AMOUNT_PATTERN = Pattern.compile(
            "(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern ACTION_AMOUNT_PATTERN = Pattern.compile(
            "\\b(?:paid|sent|transferred|debited|received|credited|payment of|refund of|cashback of|recharge of)\\s+(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹[:.]?)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern AMOUNT_SUFFIX_PATTERN = Pattern.compile(
            "\\b([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s*(?:(?<![a-zA-Z])(?:Rs[.:]?|INR[.:]?)|₹|paid|sent|debited|transferred|credited|received)\\b",
            Pattern.CASE_INSENSITIVE
    );

    // ── Reference / UTR Patterns (Strictly Optional) ──────────────────────────
    private static final Pattern REF_PATTERN = Pattern.compile(
            "(?:UPI\\s*Ref(?:erence)?|Ref(?:erence)?|Txn\\s*(?:ID|#|Ref)?|Transaction\\s*(?:ID|#|Ref)?|UTR|RRN|UPI\\s*ID|Ref\\s*No)\\s*[:=#.]?\\s*([A-Za-z0-9_-]{6,25})",
            Pattern.CASE_INSENSITIVE
    );

    // ── Noise / Rejection Keywords ────────────────────────────────────────────
    private static final List<String> BALANCE_KEYWORDS = Arrays.asList(
            "your account balance is", "available balance in your", "avl bal is", "balance check",
            "check your balance", "current balance:"
    );

    /**
     * Primary parsing method taking a unified NotificationEvent.
     */
    public static TransactionCandidate parse(Context context, NotificationEvent event) {
        if (event == null) {
            logForensic("Rejected: NotificationEvent is null");
            return null;
        }

        String packageName = event.getPackageName();
        String fullContent = event.getCombinedContent();
        String lowerContent = fullContent.toLowerCase(Locale.ENGLISH);

        logForensic("╔══════════════════════════════════════════════════════════");
        logForensic("║ INCOMING NOTIFICATION EVENT:");
        logForensic("║ App: " + PaymentAppRegistry.getAppDisplayName(packageName) + " [" + packageName + "]");
        logForensic("║ Title: " + event.getTitle());
        logForensic("║ Text: " + event.getText());
        if (!event.getBigText().isEmpty()) logForensic("║ BigText: " + event.getBigText());
        if (!event.getSubText().isEmpty()) logForensic("║ SubText: " + event.getSubText());
        if (!event.getTicker().isEmpty())  logForensic("║ Ticker: " + event.getTicker());
        logForensic("║ Combined: \"" + maskForLogs(fullContent) + "\"");
        logForensic("╠──────────────────────────────────────────────────────────");

        if (fullContent.trim().isEmpty()) {
            recordAndReject(context, event, RejectionReason.NULL_OR_EMPTY, "Notification content is empty", null);
            return null;
        }

        // ── Filter: Balance Inquiries ─────────────────────────────────────────
        for (String kw : BALANCE_KEYWORDS) {
            if (lowerContent.contains(kw) && !hasExplicitFinancialMovement(lowerContent)) {
                recordAndReject(context, event, RejectionReason.BALANCE_INQUIRY, "Pure balance inquiry", null);
                return null;
            }
        }

        // ── Comprehensive Financial Evidence & Classification ────────────────
        FinancialEvidenceClassifier.ClassificationResult evidence =
                FinancialEvidenceClassifier.classify(fullContent, packageName);

        logForensic("║ EVIDENCE CLASSIFICATION: " + evidence);

        if (!evidence.isFinancialMovement) {
            RejectionReason rReason = RejectionReason.LOW_CONFIDENCE;
            if (evidence.eventType == TransactionEventType.OTP || evidence.eventType == TransactionEventType.SECURITY_ALERT) {
                rReason = RejectionReason.OTP_OR_SECURITY;
            } else if (evidence.eventType == TransactionEventType.PROMOTION || evidence.eventType == TransactionEventType.OFFER) {
                rReason = RejectionReason.PROMOTIONAL_OR_OFFER;
            } else if (evidence.paymentStatus == PaymentStatus.FAILED || evidence.paymentStatus == PaymentStatus.DECLINED || evidence.paymentStatus == PaymentStatus.CANCELLED) {
                rReason = RejectionReason.FAILED_OR_CANCELLED;
            } else if (evidence.paymentStatus == PaymentStatus.PENDING || evidence.paymentStatus == PaymentStatus.REQUESTED || evidence.eventType == TransactionEventType.PAYMENT_REQUEST) {
                rReason = RejectionReason.PENDING_REQUEST;
            } else if (evidence.eventType == TransactionEventType.AUTOPAY_MANDATE || evidence.eventType == TransactionEventType.AUTOPAY_SCHEDULED) {
                rReason = RejectionReason.NO_PAYMENT_SIGNAL;
            }

            recordAndReject(context, event, rReason, evidence.primaryReason, evidence);
            return null;
        }

        // ── Step: Grammatical Direction & Person/Merchant Extraction ──────────
        String type = evidence.direction.getLedgerType();
        double amount = 0;
        String rawMerchant = null;

        // Refund Pattern 1: "[MERCHANT] refunded ₹[AMOUNT]" (e.g. "Kuku TV refunded ₹699")
        if (evidence.eventType == TransactionEventType.REFUND || evidence.eventType == TransactionEventType.REVERSAL) {
            Matcher mRefFrom = REFUND_FROM_PATTERN.matcher(fullContent);
            if (mRefFrom.find()) {
                rawMerchant = mRefFrom.group(1).trim();
                amount = parseNumericAmount(mRefFrom.group(2));
                type = "income";
                logForensic("║ Matched REFUND_FROM: Merchant=" + rawMerchant + ", Amount=" + amount);
            }

            if (rawMerchant == null) {
                Matcher mAmtRefBy = AMOUNT_REFUNDED_BY_PATTERN.matcher(fullContent);
                if (mAmtRefBy.find()) {
                    amount = parseNumericAmount(mAmtRefBy.group(1));
                    rawMerchant = mAmtRefBy.group(2).trim();
                    type = "income";
                    logForensic("║ Matched AMOUNT_REFUNDED_BY: Merchant=" + rawMerchant + ", Amount=" + amount);
                }
            }

            if (rawMerchant == null) {
                Matcher mAmtCredBack = AMOUNT_CREDITED_BACK_PATTERN.matcher(fullContent);
                if (mAmtCredBack.find()) {
                    amount = parseNumericAmount(mAmtCredBack.group(1));
                    if (mAmtCredBack.group(2) != null) {
                        rawMerchant = mAmtCredBack.group(2).trim();
                    }
                    type = "income";
                    logForensic("║ Matched AMOUNT_CREDITED_BACK: Merchant=" + rawMerchant + ", Amount=" + amount);
                }
            }
        }

        // Pattern 1: "[PERSON] paid you ₹[AMOUNT]" -> INCOME
        if (rawMerchant == null) {
            Matcher mPaidYou = SENDER_PAID_YOU_PATTERN.matcher(fullContent);
            if (mPaidYou.find()) {
                rawMerchant = mPaidYou.group(1).trim();
                amount = parseNumericAmount(mPaidYou.group(2));
                type = "income";
                logForensic("║ Matched SENDER_PAID_YOU: Sender=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Pattern 2: "[PERSON] sent you ₹[AMOUNT]" -> INCOME
        if (rawMerchant == null) {
            Matcher mSentYou = SENDER_SENT_YOU_PATTERN.matcher(fullContent);
            if (mSentYou.find()) {
                rawMerchant = mSentYou.group(1).trim();
                amount = parseNumericAmount(mSentYou.group(2));
                type = "income";
                logForensic("║ Matched SENDER_SENT_YOU: Sender=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Pattern 3: "Received ₹[AMOUNT] from [PERSON]" -> INCOME
        if (rawMerchant == null) {
            Matcher mRec = RECEIVED_FROM_PATTERN.matcher(fullContent);
            if (mRec.find()) {
                if (mRec.group(1) != null) {
                    amount = parseNumericAmount(mRec.group(1));
                }
                rawMerchant = mRec.group(2).trim();
                type = "income";
                logForensic("║ Matched RECEIVED_FROM: Sender=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Pattern 4: "₹[AMOUNT] received from [PERSON]" -> INCOME
        if (rawMerchant == null) {
            Matcher mAmtRec = AMOUNT_RECEIVED_FROM_PATTERN.matcher(fullContent);
            if (mAmtRec.find()) {
                amount = parseNumericAmount(mAmtRec.group(1));
                rawMerchant = mAmtRec.group(2).trim();
                type = "income";
                logForensic("║ Matched AMOUNT_RECEIVED_FROM: Sender=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Pattern 5: "₹[AMOUNT] paid to [MERCHANT]" -> EXPENSE
        if (rawMerchant == null) {
            Matcher mAmtPaid = AMOUNT_PAID_TO_PATTERN.matcher(fullContent);
            if (mAmtPaid.find()) {
                amount = parseNumericAmount(mAmtPaid.group(1));
                rawMerchant = mAmtPaid.group(2).trim();
                type = "expense";
                logForensic("║ Matched AMOUNT_PAID_TO: Recipient=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Pattern 6: "[You] paid/sent ₹[AMOUNT] to [MERCHANT]" -> EXPENSE
        if (rawMerchant == null) {
            Matcher mPaidTo = PAID_TO_PATTERN.matcher(fullContent);
            if (mPaidTo.find()) {
                rawMerchant = mPaidTo.group(1).trim();
                type = "expense";
                logForensic("║ Matched PAID_TO: Recipient=" + rawMerchant);
            }
        }

        // Pattern 7: "Recharge of ₹[AMOUNT] successful for [MERCHANT]" -> EXPENSE
        if (rawMerchant == null) {
            Matcher mRecharge = RECHARGE_PATTERN.matcher(fullContent);
            if (mRecharge.find()) {
                amount = parseNumericAmount(mRecharge.group(1));
                if (mRecharge.group(2) != null && !mRecharge.group(2).trim().isEmpty()) {
                    rawMerchant = mRecharge.group(2).trim();
                } else if (packageName.contains("airtel") || lowerContent.contains("airtel")) {
                    rawMerchant = "Airtel";
                } else if (packageName.contains("jio") || lowerContent.contains("jio")) {
                    rawMerchant = "Jio";
                } else if (packageName.contains("vi") || lowerContent.contains("vodafone") || lowerContent.contains("idea")) {
                    rawMerchant = "Vi";
                } else if (packageName.contains("bsnl") || lowerContent.contains("bsnl")) {
                    rawMerchant = "BSNL";
                }
                type = "expense";
                logForensic("║ Matched RECHARGE_PATTERN: Merchant=" + rawMerchant + ", Amount=" + amount);
            }
        }

        // Extract Amount if not already extracted by directional patterns
        if (amount <= 0) {
            amount = extractAmount(fullContent);
        }

        if (amount <= 0) {
            recordAndReject(context, event, RejectionReason.NO_VALID_AMOUNT, "Could not extract valid positive amount", evidence);
            return null;
        }

        // Extract Merchant / Person if not already extracted
        if (rawMerchant == null || rawMerchant.trim().isEmpty() || isGenericAppTitle(rawMerchant)) {
            rawMerchant = extractRawMerchantFallback(fullContent, event.getTitle(), event.getText(), type);
        }

        String normalizedMerchant = MerchantNormalizer.normalize(rawMerchant);
        String reference = extractReference(fullContent); // Optional, null if not present

        long timestamp = event.getPostTime();
        String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date(timestamp));
        String appDisplayName = PaymentAppRegistry.getAppDisplayName(packageName);

        String category;
        String transactionIntent;
        if (evidence.eventType == TransactionEventType.REFUND) {
            category = "Refund";
            transactionIntent = "REFUND";
        } else if (evidence.eventType == TransactionEventType.REVERSAL) {
            category = "Refund";
            transactionIntent = "REVERSAL";
        } else if (evidence.eventType == TransactionEventType.RECHARGE || lowerContent.contains("recharge")) {
            category = "Bills & Utilities";
            transactionIntent = "BILL_PAYMENT";
        } else {
            CategoryIntelligenceEngine.CategoryResult catResult = CategoryIntelligenceEngine.classify(
                    context, normalizedMerchant, fullContent, type, appDisplayName);
            category = catResult.category;
            transactionIntent = "income".equalsIgnoreCase(type) ? "PERSONAL_TRANSFER" : "PURCHASE";
        }

        int confidence = calculateConfidence(packageName, reference, evidence.evidenceScore);

        String fingerprint = (reference != null && !reference.isEmpty())
                ? reference
        : String.format(Locale.ENGLISH, "%s_%s_%s_%.2f_%s",
                evidence.eventType.name(), type, dateStr, amount, normalizedMerchant.toLowerCase(Locale.ENGLISH));

        // Assemble Candidate
        TransactionCandidate candidate = new TransactionCandidate();
        candidate.setSource(TransactionCandidate.SOURCE_UPI_NOTIFICATION);
        candidate.setSourcePackage(packageName);
        candidate.setAppDisplayName(appDisplayName);
        candidate.setSourceNotificationKey(event.getNotificationKey());
        candidate.setType(type);
        candidate.setDirection(evidence.direction);
        candidate.setEventType(evidence.eventType.name());
        candidate.setPaymentStatus(evidence.paymentStatus.name());
        candidate.setFinancialEvidenceScore(evidence.evidenceScore);
        candidate.setAmount(amount);
        candidate.setRawMerchant(rawMerchant);
        candidate.setNormalizedMerchant(normalizedMerchant);
        candidate.setCategory(category);
        candidate.setTransactionIntent(transactionIntent);
        candidate.setTimestamp(timestamp);
        candidate.setDate(dateStr);
        candidate.setReference(reference);
        candidate.setConfidence(confidence);
        candidate.setStatus(TransactionCandidate.STATUS_SUCCESS);
        candidate.setFingerprint(fingerprint);

        logForensic("║ PARSED CANDIDATE:");
        logForensic("║ • EventType: " + candidate.getEventType());
        logForensic("║ • Direction: " + candidate.getDirection());
        logForensic("║ • Type: " + type.toUpperCase(Locale.ENGLISH));
        logForensic("║ • Amount: ₹" + String.format(Locale.ENGLISH, "%.2f", amount));
        logForensic("║ • Person/Merchant: " + normalizedMerchant + " (raw: \"" + rawMerchant + "\")");
        logForensic("║ • Category: " + category);
        logForensic("║ • Reference: " + (reference != null ? reference : "None"));
        logForensic("║ • Evidence Score: " + candidate.getFinancialEvidenceScore() + "/100");
        logForensic("║ • Confidence: " + confidence + "%");
        logForensic("╚══════════════════════════════════════════════════════════");

        return candidate;
    }

    /**
     * Backward-compatible overload for string arguments.
     */
    public static TransactionCandidate parse(
            Context context,
            String packageName,
            String title,
            String text,
            String bigText,
            long postTime,
            String notificationKey) {
        NotificationEvent event = new NotificationEvent(
                packageName, title, text, bigText, null, null, null, null, null, null, null, postTime, notificationKey);
        return parse(context, event);
    }

    /**
     * Extract monetary amount from notification text.
     */
    public static double extractAmount(String text) {
        if (text == null || text.trim().isEmpty()) return 0;

        // 1. Currency prefix pattern: "₹220", "₹ 1.00", "Rs. 220.00", "INR 1,200", "₹1"
        Matcher mPrefix = CURRENCY_PREFIX_AMOUNT_PATTERN.matcher(text);
        if (mPrefix.find()) {
            double amt = parseNumericAmount(mPrefix.group(1));
            if (amt > 0) return amt;
        }

        // 2. Action amount pattern: "paid 220", "sent 500"
        Matcher mAction = ACTION_AMOUNT_PATTERN.matcher(text);
        if (mAction.find()) {
            double amt = parseNumericAmount(mAction.group(1));
            if (amt > 0) return amt;
        }

        // 3. Amount suffix pattern: "220 paid"
        Matcher mSuffix = AMOUNT_SUFFIX_PATTERN.matcher(text);
        if (mSuffix.find()) {
            double amt = parseNumericAmount(mSuffix.group(1));
            if (amt > 0) return amt;
        }

        return 0;
    }

    /**
     * Fallback merchant extraction.
     */
    private static String extractRawMerchantFallback(String fullContent, String title, String text, String type) {
        String lower = fullContent.toLowerCase(Locale.ENGLISH);

        // 1. Check known canonical merchants in full text first
        for (String key : MerchantAliasRegistry.getAllAliases().keySet()) {
            if (lower.matches(".*\\b" + Pattern.quote(key) + "\\b.*")) {
                MerchantAliasRegistry.MerchantInfo info = MerchantAliasRegistry.getAllAliases().get(key);
                if (info != null) return info.getCanonicalName();
            }
        }

        // 2. If title has the merchant name (e.g. Title: "Swiggy", Text: "Paid ₹220")
        if (title != null && !isGenericAppTitle(title) && title.trim().length() >= 2) {
            return title.trim();
        }

        return "income".equalsIgnoreCase(type) ? "Personal Transfer" : "UPI Transaction";
    }

    /**
     * Extract UPI reference / UTR from notification text. Returns null if none present.
     */
    public static String extractReference(String text) {
        if (text == null) return null;
        Matcher m = REF_PATTERN.matcher(text);
        if (m.find()) {
            return m.group(1).toUpperCase(Locale.ENGLISH);
        }
        return null;
    }

    private static int calculateConfidence(String packageName, String reference, int baseCategoryConfidence) {
        int score = 85; // High baseline for valid parsed notification

        if (PaymentAppRegistry.isKnownPaymentApp(packageName)) {
            score += 10; // Known payment app bonus
        }

        if (reference != null && !reference.isEmpty()) {
            score += 5; // Reference ID bonus
        }

        return Math.min(100, score);
    }

    private static boolean hasExplicitFinancialMovement(String lower) {
        return lower.contains("paid") || lower.contains("sent") || lower.contains("received") ||
                lower.contains("debited") || lower.contains("credited") || lower.contains("payment of");
    }

    private static boolean hasWord(String text, String word) {
        return text.matches(".*\\b" + Pattern.quote(word) + "\\b.*");
    }

    private static boolean isGenericAppTitle(String title) {
        if (title == null) return true;
        String lower = title.toLowerCase(Locale.ENGLISH).trim();
        return lower.equals("google pay") || lower.equals("gpay") || lower.equals("phonepe") ||
                lower.equals("paytm") || lower.equals("bhim") || lower.equals("bhim upi") ||
                lower.equals("payment") || lower.equals("payment alert") || lower.equals("bank alert") ||
                lower.equals("payment successful") || lower.equals("payment completed") || lower.equals("paid") ||
                lower.equals("tap to view") || lower.equals("tap to view.");
    }

    private static double parseNumericAmount(String raw) {
        if (raw == null) return 0;
        try {
            return Double.parseDouble(raw.replace(",", "").trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static void recordAndReject(Context context, NotificationEvent event, RejectionReason reason, String details, FinancialEvidenceClassifier.ClassificationResult evidence) {
        logForensic("❌ REJECTED [" + (event != null ? event.getPackageName() : "unknown") + "]: Reason=" + reason.name() + " (" + details + ")");
        logForensic("╚══════════════════════════════════════════════════════════");
        String evType = evidence != null ? evidence.eventType.name() : null;
        String dir = evidence != null ? evidence.direction.name() : null;
        String status = evidence != null ? evidence.paymentStatus.name() : null;
        int score = evidence != null ? evidence.evidenceScore : 0;

        NotificationDiagnosticStore.recordNotification(
                context, event, null, 0, null, null, null, score,
                "REJECTED", -1, reason.name() + ": " + details, evType, dir, status, score);
    }

    private static void recordAndReject(Context context, NotificationEvent event, RejectionReason reason, String details) {
        recordAndReject(context, event, reason, details, null);
    }

    private static void logForensic(String msg) {
        try { Log.d(DEBUG_TAG, msg); } catch (Throwable ignored) {}
        try { Log.d(TAG, msg); } catch (Throwable ignored) {}
    }

    private static String maskForLogs(String s) {
        if (s == null) return "";
        return s.replaceAll("\\b\\d{4,}\\b", "****");
    }
}
