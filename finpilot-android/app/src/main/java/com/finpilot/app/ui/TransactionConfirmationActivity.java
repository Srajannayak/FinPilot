package com.finpilot.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.network.ApiClient;
import com.finpilot.app.network.TransactionRequest;
import com.finpilot.app.network.TransactionResponse;
import com.finpilot.app.notification.NotificationHelper;

import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Confirmation screen shown when a financial SMS is detected.
 *
 * The user can review and edit the parsed transaction before adding it.
 * Provides: Add Transaction | Edit | Ignore options.
 */
public class TransactionConfirmationActivity extends AppCompatActivity {

    private static final String[] CATEGORIES = {
            "Food & Dining", "Transport", "Shopping", "Bills & Utilities",
            "Healthcare", "Entertainment", "Education", "Salary", "Business",
            "Investment", "Other"
    };

    private static final String[] TYPES = { "expense", "income" };

    private EditText  etTitle, etAmount;
    private Spinner   spinnerCategory, spinnerType;
    private TextView  tvDate, tvConfidence;
    private Button    btnAdd, btnIgnore;
    private ProgressBar progressBar;

    private long localId = -1;
    private TransactionEntity entity;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_confirmation);

        etTitle         = findViewById(R.id.et_title);
        etAmount        = findViewById(R.id.et_amount);
        spinnerCategory = findViewById(R.id.spinner_category);
        spinnerType     = findViewById(R.id.spinner_type);
        tvDate          = findViewById(R.id.tv_date);
        tvConfidence    = findViewById(R.id.tv_confidence);
        btnAdd          = findViewById(R.id.btn_add);
        btnIgnore       = findViewById(R.id.btn_ignore);
        progressBar     = findViewById(R.id.progress_bar);

        // Category spinner
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        // Type spinner
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, TYPES);
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerType.setAdapter(typeAdapter);

        localId = getIntent().getLongExtra("local_id", -1);
        if (localId < 0) { finish(); return; }

        loadTransaction();

        btnAdd.setOnClickListener(v -> addTransaction());
        btnIgnore.setOnClickListener(v -> ignoreTransaction());
    }

    private void loadTransaction() {
        Executors.newSingleThreadExecutor().execute(() -> {
            entity = LocalTransactionDatabase.getInstance(this)
                    .transactionDao().findById(localId);

            if (entity == null) { finish(); return; }

            runOnUiThread(() -> {
                etTitle.setText(entity.title);
                etAmount.setText(String.valueOf((int) entity.amount));
                tvDate.setText("Date: " + entity.date);
                tvConfidence.setText("Confidence: " + entity.confidence + "%");

                // Set spinner selections
                for (int i = 0; i < CATEGORIES.length; i++) {
                    if (CATEGORIES[i].equals(entity.category)) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
                for (int i = 0; i < TYPES.length; i++) {
                    if (TYPES[i].equals(entity.type)) {
                        spinnerType.setSelection(i);
                        break;
                    }
                }
            });
        });
    }

    private void addTransaction() {
        if (entity == null) return;

        String title    = etTitle.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();
        String category = (String) spinnerCategory.getSelectedItem();
        String type     = (String) spinnerType.getSelectedItem();

        if (title.isEmpty() || amountStr.isEmpty()) {
            Toast.makeText(this, "Please fill in title and amount.", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        // Update local entity with user edits
        entity.title    = title;
        entity.amount   = amount;
        entity.category = category;
        entity.type     = type;

        TransactionRequest request = new TransactionRequest(
                entity.type, entity.title, entity.amount,
                entity.category, entity.date, entity.sourceReference);

        ApiClient.transactionApi(this)
                .createSmsTransaction(request)
                .enqueue(new Callback<TransactionResponse>() {
                    @Override
                    public void onResponse(Call<TransactionResponse> call,
                                           Response<TransactionResponse> response) {
                        setLoading(false);
                        if (response.isSuccessful() && response.body() != null) {
                            String remoteId = response.body().id;
                            updateLocalStatus("SYNCED", remoteId);
                            Toast.makeText(TransactionConfirmationActivity.this,
                                    "Transaction added!", Toast.LENGTH_SHORT).show();
                            NotificationHelper.dismissNotification(
                                    TransactionConfirmationActivity.this, localId);
                            finish();

                        } else if (response.code() == 409) {
                            // Already synced
                            updateLocalStatus("SYNCED", null);
                            Toast.makeText(TransactionConfirmationActivity.this,
                                    "Transaction already added.", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            // Save locally for later retry
                            updateLocalStatus("PENDING", null);
                            Toast.makeText(TransactionConfirmationActivity.this,
                                    "Saved offline — will sync when connected.", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }

                    @Override
                    public void onFailure(Call<TransactionResponse> call, Throwable t) {
                        setLoading(false);
                        updateLocalStatus("PENDING", null);
                        Toast.makeText(TransactionConfirmationActivity.this,
                                "Offline — saved locally.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
    }

    private void ignoreTransaction() {
        Executors.newSingleThreadExecutor().execute(() -> {
            if (entity != null) {
                // Mark as SYNCED with null remoteId — prevents re-processing
                LocalTransactionDatabase.getInstance(this)
                        .transactionDao().updateStatus(localId, "SYNCED", null);
            }
        });
        NotificationHelper.dismissNotification(this, localId);
        finish();
    }

    private void updateLocalStatus(String status, String remoteId) {
        Executors.newSingleThreadExecutor().execute(() ->
                LocalTransactionDatabase.getInstance(this)
                        .transactionDao().updateStatus(localId, status, remoteId)
        );
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnAdd.setEnabled(!loading);
        btnIgnore.setEnabled(!loading);
    }
}
