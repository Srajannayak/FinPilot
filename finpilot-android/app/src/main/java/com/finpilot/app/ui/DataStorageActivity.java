package com.finpilot.app.ui;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.notification.NotificationDiagnosticStore;
import com.finpilot.app.util.CsvExportHelper;

import java.util.List;
import java.util.concurrent.Executors;

/**
 * Data and Storage Control screen for FinPilot.
 *
 * Provides users transparent inspection and full ownership over their locally stored data,
 * including CSV exports, merchant learning rule resets, and total application resets.
 */
public class DataStorageActivity extends AppCompatActivity {

    private TextView tvTxnCount, tvCloudStatus;
    private Button btnExportCsv, btnClearLearning, btnDeleteAllTxns, btnResetApp;

    private AuthManager auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data_storage);

        auth = AuthManager.getInstance(this);

        Toolbar toolbar = findViewById(R.id.toolbar_data_storage);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tvTxnCount        = findViewById(R.id.tv_storage_txn_count);
        tvCloudStatus     = findViewById(R.id.tv_storage_cloud_status);
        btnExportCsv      = findViewById(R.id.btn_storage_export_csv);
        btnClearLearning  = findViewById(R.id.btn_storage_clear_learning);
        btnDeleteAllTxns  = findViewById(R.id.btn_storage_delete_all_txns);
        btnResetApp       = findViewById(R.id.btn_storage_reset_app);

        setupActionButtons();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStorageCounts();
    }

    private void refreshStorageCounts() {
        boolean cloudSync = auth.isCloudSyncEnabled();
        tvCloudStatus.setText(cloudSync ? "☁ Active (User Enabled)" : "🔒 OFF (Local Only)");

        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            int count = db.transactionDao().countTotal();
            runOnUiThread(() -> tvTxnCount.setText(String.valueOf(count)));
        });
    }

    private void setupActionButtons() {
        btnExportCsv.setOnClickListener(v -> {
            Executors.newSingleThreadExecutor().execute(() -> {
                LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                List<TransactionEntity> all = db.transactionDao().getAll();
                runOnUiThread(() -> {
                    if (all.isEmpty()) {
                        Toast.makeText(this, "No transactions to export", Toast.LENGTH_SHORT).show();
                    } else {
                        CsvExportHelper.exportAndShareCsv(this, all);
                    }
                });
            });
        });

        btnClearLearning.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Clear Learned Categories?")
                    .setMessage("FinPilot will forget your custom merchant categorizations and return to default category rules.\n\nYour stored transactions will not be deleted.")
                    .setPositiveButton("Clear Rules", (d, w) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                            db.merchantLearningDao().deleteAll();
                            runOnUiThread(() -> Toast.makeText(this, "Merchant learning rules cleared", Toast.LENGTH_SHORT).show());
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnDeleteAllTxns.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Delete All Stored Transactions?")
                    .setMessage("This permanently deletes all transaction records stored inside FinPilot.\n\n• Your original Bank SMS messages are NOT deleted.\n• Your Android payment app notifications are NOT deleted.\n• This action cannot be undone.")
                    .setPositiveButton("Delete All", (d, w) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                            db.transactionDao().deleteAll();
                            runOnUiThread(() -> {
                                refreshStorageCounts();
                                Toast.makeText(this, "All transactions deleted from FinPilot", Toast.LENGTH_SHORT).show();
                            });
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnResetApp.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Reset FinPilot Data?")
                    .setMessage("This will permanently erase all local transactions, merchant learning, and preferences inside FinPilot.\n\nYour phone's native SMS messages and notifications will NOT be affected.")
                    .setPositiveButton("Reset Everything", (d, w) -> {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                            db.transactionDao().deleteAll();
                            db.merchantLearningDao().deleteAll();
                            NotificationDiagnosticStore.clear(this);
                            auth.setCloudSyncEnabled(false);
                            auth.setSmsDetectionEnabled(true);
                            auth.setUpiDetectionEnabled(true);

                            runOnUiThread(() -> {
                                refreshStorageCounts();
                                Toast.makeText(this, "FinPilot has been reset to defaults", Toast.LENGTH_SHORT).show();
                            });
                        });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
}
