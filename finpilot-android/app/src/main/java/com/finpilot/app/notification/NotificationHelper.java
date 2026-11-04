package com.finpilot.app.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.finpilot.app.MainActivity;
import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.ui.TransactionDetailActivity;
import com.finpilot.app.util.CurrencyHelper;

import java.util.Locale;

/**
 * Manages privacy-conscious transaction detection, uncategorized prompt,
 * and humorous financial coach notifications.
 */
public class NotificationHelper {

    private static final String CHANNEL_ID_TXN     = "finpilot_transactions";
    private static final String CHANNEL_NAME_TXN   = "Transaction Detection";
    private static final String CHANNEL_ID_COACH   = "finpilot_coach";
    private static final String CHANNEL_NAME_COACH = "FinPilot Coach Insights";
    private static final int    NOTIFICATION_ID_BASE = 2000;
    private static final int    NOTIFICATION_ID_COACH = 3000;

    public static void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                NotificationChannel txnChannel = new NotificationChannel(
                        CHANNEL_ID_TXN,
                        CHANNEL_NAME_TXN,
                        NotificationManager.IMPORTANCE_DEFAULT
                );
                txnChannel.setDescription("FinPilot financial transaction alerts");
                manager.createNotificationChannel(txnChannel);

                NotificationChannel coachChannel = new NotificationChannel(
                        CHANNEL_ID_COACH,
                        CHANNEL_NAME_COACH,
                        NotificationManager.IMPORTANCE_DEFAULT
                );
                coachChannel.setDescription("FinPilot Coach witty financial insights");
                manager.createNotificationChannel(coachChannel);
            }
        }
    }

    /**
     * Dismiss a notification by local ID.
     */
    public static void dismissNotification(Context context, long localId) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_BASE + (int) localId);
        } catch (Exception ignored) {}
    }

    /**
     * Show notification when a real financial transaction is detected.
     */
    public static void showTransactionDetectedNotification(
            Context context, long localId, double amount, String type, String merchantOrPerson) {

        createNotificationChannels(context);

        Intent detailIntent = new Intent(context, TransactionDetailActivity.class);
        detailIntent.putExtra("local_id", localId);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, (int) localId, detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String party = (merchantOrPerson != null && !merchantOrPerson.trim().isEmpty())
                ? merchantOrPerson.trim() : "Bank Transaction";

        String text;
        if ("income".equalsIgnoreCase(type)) {
            text = String.format(Locale.ENGLISH, "💰 +₹%s received from %s", CurrencyHelper.formatRupee(amount), party);
        } else {
            text = String.format(Locale.ENGLISH, "💸 -₹%s paid to %s", CurrencyHelper.formatRupee(amount), party);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_TXN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("FinPilot")
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_BASE + (int) localId, builder.build());
        } catch (SecurityException ignored) {}
    }

    /**
     * Show prompt notification when an unspecified or personal transfer transaction requires category input.
     */
    public static void showUncategorizedTransactionNotification(
            Context context, long localId, double amount, String counterpartyName, String nickname) {

        createNotificationChannels(context);

        String nick = (nickname != null && !nickname.isEmpty()) ? nickname : "there";
        String party = (counterpartyName != null && !counterpartyName.isEmpty()) ? counterpartyName : "someone";

        Intent detailIntent = new Intent(context, TransactionDetailActivity.class);
        detailIntent.putExtra("local_id", localId);
        detailIntent.putExtra("auto_open_category_sheet", true);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, (int) (localId + 5000), detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = "🤔 Quick question, " + nick + "!";
        String text = "We found a ₹" + CurrencyHelper.formatRupee(amount) + " payment to " + party + ". What was it for?";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_TXN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .addAction(R.drawable.ic_cat_other, "Categorize", pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH);

        try {
            NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_BASE + (int) localId, builder.build());
        } catch (SecurityException ignored) {}
    }

    /**
     * Show proactive witty Coach notification (e.g. overspending alerts, budget milestones).
     */
    public static void showHumorousRoastNotification(Context context, String title, String message) {
        AuthManager auth = AuthManager.getInstance(context);
        if (!auth.isHumorNotificationEnabled()) return;

        createNotificationChannels(context);

        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, NOTIFICATION_ID_COACH, mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_COACH)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_COACH, builder.build());
        } catch (SecurityException ignored) {}
    }

    /**
     * Show notification when Bank SMS and UPI Notification are reconciled into a single transaction.
     */
    public static void showTransactionMergedNotification(
            Context context, long localId, double amount, String appDisplayName) {

        createNotificationChannels(context);

        Intent detailIntent = new Intent(context, TransactionDetailActivity.class);
        detailIntent.putExtra("local_id", localId);
        detailIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, (int) (localId + 1000), detailIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String app = (appDisplayName != null && !appDisplayName.isEmpty()) ? appDisplayName : "UPI";
        String title = "FinPilot • Merged Transaction ✓";
        String text = String.format(Locale.ENGLISH, "₹%s reconciled from Bank SMS + %s into one clean record.",
                CurrencyHelper.formatRupee(amount), app);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_TXN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context)
                    .notify(NOTIFICATION_ID_BASE + (int) localId, builder.build());
        } catch (SecurityException ignored) {}
    }

    /**
     * Show general alert notification.
     */
    public static void showNotification(Context context, String title, String message) {
        if (context == null) return;
        createNotificationChannels(context);

        Intent mainIntent = new Intent(context, MainActivity.class);
        mainIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, (int) System.currentTimeMillis(), mainIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID_TXN)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context)
                    .notify((int) (System.currentTimeMillis() % 100000), builder.build());
        } catch (SecurityException ignored) {}
    }
}
