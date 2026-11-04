package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class TransactionHistoryActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalCount, tvEmptyTitle, tvEmptySubtitle;
    private EditText etSearch;
    private TextView chipAll, chipAttention, chipIncome, chipExpense, chipUpi, chipSms;
    private RecyclerView rvTransactions;
    private LinearLayout layoutEmptyState;

    private TransactionAdapter adapter;
    private List<TransactionEntity> allTransactions = new ArrayList<>();
    private String currentFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        btnBack          = findViewById(R.id.btn_back);
        tvTotalCount     = findViewById(R.id.tv_total_count);
        tvEmptyTitle     = findViewById(R.id.tv_empty_title);
        tvEmptySubtitle  = findViewById(R.id.tv_empty_subtitle);
        etSearch         = findViewById(R.id.et_search);
        chipAll          = findViewById(R.id.chip_filter_all);
        chipAttention    = findViewById(R.id.chip_filter_attention);
        chipIncome       = findViewById(R.id.chip_filter_income);
        chipExpense      = findViewById(R.id.chip_filter_expense);
        chipUpi          = findViewById(R.id.chip_filter_upi);
        chipSms          = findViewById(R.id.chip_filter_sms);
        rvTransactions   = findViewById(R.id.rv_transactions);
        layoutEmptyState = findViewById(R.id.layout_empty_state);

        btnBack.setOnClickListener(v -> finish());

        setupFilterChips();

        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(this::onTransactionClicked);
        rvTransactions.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { applyFilters(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterChips() {
        chipAll.setOnClickListener(v -> setFilter("ALL", chipAll));
        chipAttention.setOnClickListener(v -> setFilter("ATTENTION", chipAttention));
        chipExpense.setOnClickListener(v -> setFilter("EXPENSE", chipExpense));
        chipIncome.setOnClickListener(v -> setFilter("INCOME", chipIncome));
        chipUpi.setOnClickListener(v -> setFilter("UPI", chipUpi));
        chipSms.setOnClickListener(v -> setFilter("SMS", chipSms));
    }

    private void setFilter(String filter, TextView activeChip) {
        currentFilter = filter;
        resetChip(chipAll);
        resetChip(chipAttention);
        resetChip(chipIncome);
        resetChip(chipExpense);
        resetChip(chipUpi);
        resetChip(chipSms);

        activeChip.setBackgroundResource(R.drawable.bg_button_primary);
        activeChip.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
        applyFilters();
    }

    private void resetChip(TextView chip) {
        if (chip == chipAttention) {
            chip.setBackgroundResource(R.drawable.bg_badge_pending);
            chip.setTextColor(ContextCompat.getColor(this, R.color.gold_intelligence));
        } else {
            chip.setBackgroundResource(R.drawable.bg_button_secondary);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTransactions();
    }

    private void loadTransactions() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            List<TransactionEntity> list = db.transactionDao().getAll();

            runOnUiThread(() -> {
                allTransactions = list != null ? list : new ArrayList<>();
                tvTotalCount.setText(allTransactions.size() + " total");
                applyFilters();
            });
        });
    }

    private void applyFilters() {
        String query = etSearch.getText().toString().trim().toLowerCase(Locale.ENGLISH);
        List<TransactionEntity> filtered = new ArrayList<>();

        for (TransactionEntity txn : allTransactions) {
            // Filter by type or attention
            if ("ATTENTION".equals(currentFilter) && !txn.needsReview && !"Uncategorized".equalsIgnoreCase(txn.category)) continue;
            if ("INCOME".equals(currentFilter) && !"income".equalsIgnoreCase(txn.type)) continue;
            if ("EXPENSE".equals(currentFilter) && !"expense".equalsIgnoreCase(txn.type)) continue;
            if ("UPI".equals(currentFilter) && !"UPI_NOTIFICATION".equalsIgnoreCase(txn.detectionSource) && !"SMS_AND_UPI".equalsIgnoreCase(txn.detectionSource)) continue;
            if ("SMS".equals(currentFilter) && !"SMS".equalsIgnoreCase(txn.detectionSource) && !"SMS_AND_UPI".equalsIgnoreCase(txn.detectionSource)) continue;

            // Search query matching
            if (!query.isEmpty()) {
                String title = txn.title != null ? txn.title.toLowerCase(Locale.ENGLISH) : "";
                String category = txn.category != null ? txn.category.toLowerCase(Locale.ENGLISH) : "";
                String cp = txn.counterpartyName != null ? txn.counterpartyName.toLowerCase(Locale.ENGLISH) : "";
                String ref = txn.sourceReference != null ? txn.sourceReference.toLowerCase(Locale.ENGLISH) : "";
                String amountStr = String.valueOf(txn.amount);

                if (!title.contains(query) && !category.contains(query) && !cp.contains(query) && !ref.contains(query) && !amountStr.contains(query)) {
                    continue;
                }
            }

            filtered.add(txn);
        }

        adapter.submitList(filtered);

        if (filtered.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            if (!query.isEmpty()) {
                tvEmptyTitle.setText("No matching results");
                tvEmptySubtitle.setText("We couldn't find anything matching \"" + query + "\".");
            } else if ("ATTENTION".equals(currentFilter)) {
                tvEmptyTitle.setText("You're all caught up ✓");
                tvEmptySubtitle.setText("No transactions currently need review or categorization.");
            } else {
                tvEmptyTitle.setText("No transactions found");
                tvEmptySubtitle.setText("Your UPI and SMS transactions will appear here.");
            }
        } else {
            layoutEmptyState.setVisibility(View.GONE);
        }
    }

    private void onTransactionClicked(TransactionEntity transaction) {
        Intent intent = new Intent(this, TransactionDetailActivity.class);
        intent.putExtra("local_id", transaction.id);
        startActivity(intent);
    }
}
