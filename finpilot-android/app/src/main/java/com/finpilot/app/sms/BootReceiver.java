package com.finpilot.app.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.sync.SyncManager;

/**
 * Receives BOOT_COMPLETED to re-enable SMS detection after device restart.
 * The SMS receiver registered in the manifest survives reboots automatically,
 * but this receiver can be used to trigger a pending sync on boot.
 */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "FinPilot_BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;

        AuthManager auth = AuthManager.getInstance(context);
        if (auth.isLoggedIn() && auth.isDetectionEnabled()) {
            Log.d(TAG, "Device booted — scheduling pending transaction sync.");
            SyncManager.schedulePendingSync(context);
        }
    }
}
