package com.finpilot.app.sms;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.finpilot.app.sync.SyncManager;

/**
 * Receives local sync intents triggered by SmsReceiver for auto-add mode.
 */
public class SyncReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        long localId = intent.getLongExtra("local_id", -1);
        if (localId >= 0) {
            SyncManager.syncSingleTransaction(context, localId);
        }
    }
}
