package com.finpilot.app.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;
import android.util.Log;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.intelligence.MerchantNormalizer;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionIngestionEngine;

import java.util.concurrent.Executors;

/**
 * BroadcastReceiver that intercepts incoming SMS messages.
 *
 * PRIVACY: Only eligible financial transaction SMS messages are processed.
 * OTP, promotional, and personal messages are ignored immediately.
 * Raw SMS body is never stored or transmitted — only structured transaction data.
 *
 * Integrates into the unified TransactionIngestionEngine for intelligent deduplication
 * with UPI notifications.
 */
public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "FinPilot_SmsReceiver";
    private static final String SMS_RECEIVED_ACTION = "android.provider.Telephony.SMS_RECEIVED";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        AuthManager authManager = AuthManager.getInstance(context);
        boolean detectionEnabled = authManager.isDetectionEnabled();

        Log.d(TAG, "onReceive entered | Action: " + action + " | DetectionEnabled: " + detectionEnabled);

        if (!SMS_RECEIVED_ACTION.equals(action)) return;

        // Check if automatic detection and SMS detection are enabled by the user
        if (!detectionEnabled || !authManager.isSmsDetectionEnabled()) {
            Log.d(TAG, "Automatic SMS detection is disabled by user — ignoring.");
            return;
        }

        // Extract SMS messages from intent using standard Android Telephony API
        SmsMessage[] messages = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (messages == null || messages.length == 0) {
            Log.d(TAG, "No SMS messages extracted from intent.");
            return;
        }

        Log.d(TAG, "Received SMS with " + messages.length + " part(s).");

        // Process multi-part SMS
        StringBuilder fullBody = new StringBuilder();
        String sender = null;

        for (SmsMessage msg : messages) {
            if (msg == null) continue;
            if (sender == null) {
                sender = msg.getDisplayOriginatingAddress();
            }
            String bodyPart = msg.getMessageBody();
            if (bodyPart != null) {
                fullBody.append(bodyPart);
            }
        }

        if (sender == null || fullBody.length() == 0) {
            Log.d(TAG, "Sender address or message body was empty.");
            return;
        }

        final String finalSender = sender;
        final String finalBody   = fullBody.toString();
        final PendingResult pendingResult = goAsync();

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                processMessage(context, finalSender, finalBody);
            } catch (Exception e) {
                Log.e(TAG, "Exception during asynchronous SMS processing", e);
            } finally {
                if (pendingResult != null) {
                    pendingResult.finish();
                    Log.d(TAG, "Async processing finished (pendingResult finished).");
                }
            }
        });
    }

    /**
     * Parse and process a single SMS.
     * Raw body is processed here and immediately dereferenced afterward.
     * Structured candidate is handed off to the unified TransactionIngestionEngine.
     */
    private void processMessage(Context context, String sender, String body) {
        // Parse — returns null if not a financial SMS
        SmsTransaction parsed = SmsParser.parse(sender, body);

        // Body reference dropped here — raw SMS is no longer needed
        body = null;

        if (parsed == null) {
            Log.d(TAG, "SMS from " + sender + " is not a financial transaction — ignored by parser.");
            return;
        }

        Log.d(TAG, "Financial SMS detected: type=" + parsed.getType() + ", amount=" + parsed.getAmount() + ", category=" + parsed.getCategory());

        // Create unified TransactionCandidate
        TransactionCandidate candidate = new TransactionCandidate();
        candidate.setSource(TransactionCandidate.SOURCE_SMS);
        candidate.setAppDisplayName("Bank SMS");
        candidate.setType(parsed.getType());
        candidate.setEventType(parsed.getEventType());
        candidate.setPaymentStatus(parsed.getPaymentStatus());
        candidate.setFinancialEvidenceScore(parsed.getFinancialEvidenceScore());
        candidate.setDirection(com.finpilot.app.intelligence.Direction.fromLedgerType(parsed.getType()));
        candidate.setAmount(parsed.getAmount());
        candidate.setRawMerchant(parsed.getTitle());
        candidate.setNormalizedMerchant(MerchantNormalizer.normalize(parsed.getTitle()));
        candidate.setCategory(parsed.getCategory());
        if ("REFUND".equalsIgnoreCase(parsed.getEventType()) || "REVERSAL".equalsIgnoreCase(parsed.getEventType())) {
            candidate.setTransactionIntent(parsed.getEventType());
        }
        candidate.setDate(parsed.getDate());
        candidate.setReference(parsed.getSourceReference());
        candidate.setFingerprint(parsed.getSourceReference());
        candidate.setConfidence(parsed.getConfidence());
        candidate.setStatus(TransactionCandidate.STATUS_SUCCESS);
        candidate.setTimestamp(System.currentTimeMillis());

        parsed = null; // Dereference for GC

        // Ingest into unified engine for deduplication, reconciliation, and Room storage
        TransactionIngestionEngine.ingest(context, candidate);
    }
}
