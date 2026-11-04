package com.finpilot.app.notification;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionIngestionEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android NotificationListenerService for real-time payment notification ingestion.
 *
 * Captures status bar notifications, extracts all extra fields, passes them to
 * PaymentNotificationParser, and routes valid candidates into TransactionIngestionEngine.
 */
public class PaymentNotificationListenerService extends NotificationListenerService {

    public static final String DEBUG_TAG = "FinPilot_UPI_DEBUG";
    private static final String TAG = "FinPilot_NotifService";

    private static volatile boolean isConnected = false;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static boolean isServiceConnected() {
        return isConnected;
    }

    /**
     * Attempts to force Android to rebind the NotificationListenerService.
     */
    public static void requestRebindService(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && context != null) {
            try {
                requestRebind(new ComponentName(context, PaymentNotificationListenerService.class));
                Log.d(DEBUG_TAG, "NotificationListenerService rebind requested.");
            } catch (Throwable t) {
                Log.w(DEBUG_TAG, "requestRebind failed: " + t.getMessage());
            }
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        isConnected = true;
        Log.i(DEBUG_TAG, "🟢 onListenerConnected: PaymentNotificationListenerService connected and listening.");
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        isConnected = false;
        Log.w(DEBUG_TAG, "🔴 onListenerDisconnected: PaymentNotificationListenerService disconnected.");
        // Try auto-rebind on disconnect
        requestRebindService(getApplicationContext());
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;

        try {
            Context context = getApplicationContext();
            AuthManager auth = AuthManager.getInstance(context);

            final String packageName = sbn.getPackageName();
            if (packageName == null) return;

            // 1. Ignore FinPilot's own transaction alerts to prevent self-triggering loops
            if (packageName.equals(context.getPackageName())) {
                return;
            }

            // 2. STRICT ALLOWLIST CHECK (ZERO-TRUST PRIVACY PRINCIPLE)
            // If the application is not an approved financial payment or banking application,
            // DROP IMMEDIATELY with zero processing, zero extraction, zero storage, and zero logging.
            if (!PaymentAppPrivacyRegistry.isAllowedPaymentApp(packageName)) {
                return; // Silently ignore WhatsApp, Gmail, Telegram, Instagram, and all non-financial apps
            }

            // 3. Check if global transaction detection and UPI notification detection are enabled
            if (!auth.isDetectionEnabled() || !auth.isUpiDetectionEnabled()) {
                return;
            }

            // 4. Check if tracking for this specific payment app is enabled in user settings
            if (!PaymentAppPrivacyRegistry.isAppTrackingEnabled(context, packageName)) {
                return;
            }

            final String channelId = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && sbn.getNotification() != null)
                    ? sbn.getNotification().getChannelId() : "";

            Log.d(DEBUG_TAG, "==> Verified financial notification from [" + packageName + "] (channel=" + channelId + ")");

            Notification notification = sbn.getNotification();
            if (notification == null) {
                Log.d(DEBUG_TAG, "Notification object is null.");
                return;
            }

            Bundle extras = notification.extras;
            String title = null;
            String text = null;
            String bigText = null;
            String subText = null;
            String titleBig = null;
            String summaryText = null;
            String ticker = notification.tickerText != null ? notification.tickerText.toString() : null;
            String category = notification.category != null ? notification.category : "";
            List<String> textLines = new ArrayList<>();

            if (extras != null) {
                CharSequence tSeq = extras.getCharSequence(Notification.EXTRA_TITLE);
                if (tSeq != null) title = tSeq.toString();

                CharSequence txtSeq = extras.getCharSequence(Notification.EXTRA_TEXT);
                if (txtSeq != null) text = txtSeq.toString();

                CharSequence btSeq = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
                if (btSeq != null) bigText = btSeq.toString();

                CharSequence stSeq = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
                if (stSeq != null) subText = stSeq.toString();

                CharSequence tbSeq = extras.getCharSequence(Notification.EXTRA_TITLE_BIG);
                if (tbSeq != null) titleBig = tbSeq.toString();

                CharSequence sumSeq = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT);
                if (sumSeq != null) summaryText = sumSeq.toString();

                CharSequence[] lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
                if (lines != null) {
                    for (CharSequence line : lines) {
                        if (line != null) textLines.add(line.toString());
                    }
                }
            }

            final NotificationEvent event = new NotificationEvent(
                    packageName,
                    title,
                    text,
                    bigText,
                    subText,
                    titleBig,
                    summaryText,
                    ticker,
                    textLines,
                    channelId,
                    category,
                    sbn.getPostTime(),
                    sbn.getKey()
            );

            // Execute parsing and ingestion on background executor
            executor.execute(() -> {
                try {
                    Log.d(DEBUG_TAG, "Processing event on background thread: " + event.getSanitizedDiagnosticString());

                    TransactionCandidate candidate = PaymentNotificationParser.parse(context, event);
                    if (candidate != null) {
                        Log.i(DEBUG_TAG, "✅ Parsed Candidate: " + candidate);
                        TransactionIngestionEngine.ingest(context, candidate);
                    } else {
                        Log.d(DEBUG_TAG, "Parser returned null (non-financial or rejected notification).");
                    }
                } catch (Throwable t) {
                    Log.e(DEBUG_TAG, "Error in notification parsing/ingestion worker", t);
                }
            });

        } catch (Throwable t) {
            Log.e(DEBUG_TAG, "Exception in onNotificationPosted", t);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        // Dismissed by user — no action required
    }
}
