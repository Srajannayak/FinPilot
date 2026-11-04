package com.finpilot.app.sync;

import android.content.Context;
import android.util.Log;

import androidx.work.Constraints;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.network.ApiClient;
import com.finpilot.app.network.TransactionRequest;
import com.finpilot.app.network.TransactionResponse;

import java.io.IOException;
import java.util.List;

import retrofit2.Response;

/**
 * WorkManager-based sync manager for offline-first transaction uploads.
 *
 * Ensures:
 * - Transactions are not lost when offline
 * - No duplicate uploads (SYNCED status check)
 * - JWT token attached to every request
 * - 409 duplicate response from server treated as success (already synced)
 */
public class SyncManager extends Worker {

    private static final String TAG = "FinPilot_SyncManager";

    public SyncManager(Context context, WorkerParameters params) {
        super(context, params);
    }

    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        AuthManager auth = AuthManager.getInstance(context);

        if (!auth.isCloudSyncEnabled()) {
            Log.d(TAG, "Cloud sync is disabled by user — zero network transmission.");
            return Result.success();
        }

        if (!auth.isLoggedIn()) {
            Log.d(TAG, "Not logged in — skipping sync.");
            return Result.failure();
        }

        LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(context);
        List<TransactionEntity> pending = db.transactionDao().getPending();

        if (pending.isEmpty()) {
            Log.d(TAG, "No pending transactions to sync.");
            return Result.success();
        }

        Log.d(TAG, "Syncing " + pending.size() + " pending transactions.");

        boolean allSuccess = true;

        for (TransactionEntity entity : pending) {
            try {
                TransactionRequest request = new TransactionRequest(
                        entity.type,
                        entity.title,
                        entity.amount,
                        entity.category,
                        entity.date,
                        entity.sourceReference
                );

                Response<TransactionResponse> response = ApiClient
                        .transactionApi(context)
                        .createSmsTransaction(request)
                        .execute(); // Synchronous — we're already on a background thread

                if (response.isSuccessful() && response.body() != null) {
                    String remoteId = response.body().id;
                    db.transactionDao().updateStatus(entity.id, "SYNCED", remoteId);
                    Log.d(TAG, "Synced transaction: " + entity.title + " → " + remoteId);

                } else if (response.code() == 409) {
                    // Server says duplicate — treat as synced
                    db.transactionDao().updateStatus(entity.id, "SYNCED", null);
                    Log.d(TAG, "Server duplicate — marked synced: " + entity.sourceReference);

                } else if (response.code() == 401) {
                    // Token expired — stop sync, user needs to re-login
                    Log.w(TAG, "Token expired — stopping sync.");
                    return Result.failure();

                } else {
                    Log.w(TAG, "Sync failed for " + entity.title + ": HTTP " + response.code());
                    db.transactionDao().updateStatus(entity.id, "FAILED", null);
                    allSuccess = false;
                }

            } catch (IOException e) {
                Log.e(TAG, "Network error syncing " + entity.title + ": " + e.getMessage());
                allSuccess = false;
                // Leave as PENDING for retry
            }
        }

        auth.updateLastSync(System.currentTimeMillis());
        return allSuccess ? Result.success() : Result.retry();
    }

    /** Schedule a sync when network becomes available and cloud sync is enabled. */
    public static void schedulePendingSync(Context context) {
        if (context == null) return;
        AuthManager auth = AuthManager.getInstance(context);
        if (!auth.isCloudSyncEnabled()) {
            Log.d(TAG, "Cloud sync is disabled — WorkManager upload not scheduled.");
            return;
        }

        try {
            Constraints constraints = new Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build();

            OneTimeWorkRequest syncRequest = new OneTimeWorkRequest.Builder(SyncManager.class)
                    .setConstraints(constraints)
                    .build();

            WorkManager.getInstance(context).enqueue(syncRequest);
        } catch (Exception e) {
            Log.e(TAG, "Error scheduling pending sync: " + e.getMessage(), e);
        }
    }

    /** Sync a single transaction by local Room ID. */
    public static void syncSingleTransaction(Context context, long localId) {
        // For simplicity, trigger a full pending sync
        // A production app could use Data to pass localId to the worker
        schedulePendingSync(context);
    }
}
