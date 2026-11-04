package com.finpilot.app.notification;

import android.content.Context;
import android.content.SharedPreferences;

import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * In-memory & persistent store for the last captured real notification
 * to facilitate real-device debugging and diagnostics.
 */
public class NotificationDiagnosticStore {

    private static final String PREFS_NAME = "finpilot_notif_diagnostics";

    public static class DiagnosticEntry {
        public String timestamp;
        public String packageName;
        public String appDisplayName;
        public String title;
        public String text;
        public String bigText;
        public String subText;
        public String ticker;
        public String parsedType;
        public double parsedAmount;
        public String parsedMerchant;
        public String parsedCategory;
        public String parsedReference;
        public int confidence;
        public String ingestionAction;
        public long roomId;
        public String rejectionReason;
        public String identityQuality;
        public String reconciliationReason;

        // Diagnostic Hardening (v5)
        public String eventType;
        public String direction;
        public String paymentStatus;
        public int financialEvidenceScore;

        public String toFormattedReport() {
            StringBuilder sb = new StringBuilder();
            sb.append("═══ LAST CAPTURED NOTIFICATION ═══\n");
            sb.append("Time: ").append(timestamp).append("\n");
            sb.append("App: ").append(appDisplayName).append(" (").append(packageName).append(")\n");
            sb.append("Title: ").append(title).append("\n");
            sb.append("Text: ").append(text).append("\n");
            if (bigText != null && !bigText.isEmpty() && !bigText.equals(text)) {
                sb.append("BigText: ").append(bigText).append("\n");
            }
            if (subText != null && !subText.isEmpty()) {
                sb.append("SubText: ").append(subText).append("\n");
            }
            if (ticker != null && !ticker.isEmpty() && !ticker.equals(text)) {
                sb.append("Ticker: ").append(ticker).append("\n");
            }
            sb.append("───────────────────────────────────\n");
            if (eventType != null) {
                sb.append("Event: ").append(eventType).append("\n");
            }
            if (direction != null) {
                sb.append("Direction: ").append(direction).append("\n");
            }
            if (paymentStatus != null) {
                sb.append("Payment Status: ").append(paymentStatus).append("\n");
            }
            if (financialEvidenceScore > 0) {
                sb.append("Evidence Score: ").append(financialEvidenceScore).append(" / 100\n");
            }
            sb.append("───────────────────────────────────\n");

            if (ingestionAction != null && ingestionAction.startsWith("REJECTED")) {
                sb.append("Decision: REJECTED\n");
                sb.append("Reason: ").append(rejectionReason != null ? rejectionReason : "N/A").append("\n");
            } else {
                sb.append("Decision: ").append(ingestionAction != null ? ingestionAction : "PROCESSED").append("\n");
                sb.append("Parsed Amount: ₹").append(String.format(Locale.ENGLISH, "%.2f", parsedAmount)).append("\n");
                sb.append("Person/Merchant: ").append(parsedMerchant != null ? parsedMerchant : "N/A").append("\n");
                sb.append("Identity Quality: ").append(identityQuality != null ? identityQuality : "UNKNOWN").append("\n");
                sb.append("Category: ").append(parsedCategory != null ? parsedCategory : "N/A").append("\n");
                sb.append("Reference: ").append(parsedReference != null ? parsedReference : "None").append("\n");
                sb.append("Confidence: ").append(confidence).append("%\n");
                if (reconciliationReason != null && !reconciliationReason.isEmpty()) {
                    sb.append("Reconciliation Reason: ").append(reconciliationReason).append("\n");
                }
                if (roomId > 0) {
                    sb.append("Room ID: ").append(roomId).append("\n");
                }
            }
            sb.append("═══════════════════════════════════");
            return sb.toString();
        }
    }

    private static volatile DiagnosticEntry lastEntry = null;

    public static synchronized void recordNotification(
            Context context,
            NotificationEvent event,
            String parsedType,
            double parsedAmount,
            String parsedMerchant,
            String parsedCategory,
            String parsedReference,
            int confidence,
            String ingestionAction,
            long roomId,
            String rejectionReason) {

        recordNotification(context, event, parsedType, parsedAmount, parsedMerchant,
                parsedCategory, parsedReference, confidence, ingestionAction, roomId,
                rejectionReason, null, null, null, confidence);
    }

    public static synchronized void recordNotification(
            Context context,
            NotificationEvent event,
            String parsedType,
            double parsedAmount,
            String parsedMerchant,
            String parsedCategory,
            String parsedReference,
            int confidence,
            String ingestionAction,
            long roomId,
            String rejectionReason,
            String eventType,
            String direction,
            String paymentStatus,
            int financialEvidenceScore) {

        DiagnosticEntry entry = new DiagnosticEntry();
        entry.timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH).format(new Date());
        entry.packageName = event != null ? event.getPackageName() : "unknown";
        entry.appDisplayName = PaymentAppRegistry.getAppDisplayName(entry.packageName);
        entry.title = event != null ? event.getTitle() : "";
        entry.text = event != null ? event.getText() : "";
        entry.bigText = event != null ? event.getBigText() : "";
        entry.subText = event != null ? event.getSubText() : "";
        entry.ticker = event != null ? event.getTicker() : "";
        entry.parsedType = parsedType;
        entry.parsedAmount = parsedAmount;
        entry.parsedMerchant = parsedMerchant;
        entry.parsedCategory = parsedCategory;
        entry.parsedReference = parsedReference;
        entry.confidence = confidence;
        entry.ingestionAction = ingestionAction;
        entry.roomId = roomId;
        entry.rejectionReason = rejectionReason;

        entry.eventType = eventType;
        entry.direction = direction;
        entry.paymentStatus = paymentStatus;
        entry.financialEvidenceScore = financialEvidenceScore;

        if (parsedMerchant != null) {
            TransactionCandidate.IdentityQuality q = TransactionReconciliationEngine.evaluateIdentityQuality(
                    parsedMerchant, event != null ? TransactionCandidate.SOURCE_UPI_NOTIFICATION : TransactionCandidate.SOURCE_SMS);
            entry.identityQuality = q.name();
        }

        lastEntry = entry;

        if (context != null) {
            try {
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit().putString("last_report", entry.toFormattedReport()).apply();
            } catch (Throwable ignored) {}
        }
    }

    public static synchronized String getLastReport(Context context) {
        if (lastEntry != null) {
            return lastEntry.toFormattedReport();
        }
        if (context != null) {
            try {
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                return prefs.getString("last_report", "No notification captured yet.\nMake or receive a payment in Google Pay/UPI to capture live telemetry.");
            } catch (Throwable ignored) {}
        }
        return "No notification captured yet.";
    }

    public static synchronized void clear(Context context) {
        lastEntry = null;
        if (context != null) {
            try {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply();
            } catch (Throwable ignored) {}
        }
    }
}
