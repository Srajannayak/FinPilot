package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.TransactionEventType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * TransactionSearchActivity: Global transaction search and filtering across
 * merchant/person, amount, category, account, and event types (Expense, Income, Refund, Transfer, Savings).
 */
public class TransactionSearchActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private EditText etQuery;
    private TextView tvCount;
    private TextView chipAll, chipExpense, chipIncome, chipRefund, chipTransfer, chipSavings;
    private RecyclerView rvResults;
    private TransactionAdapter adapter;

    private List<TransactionEntity> allTransactions = new ArrayList<>();
    private List<TransactionEntity> displayedList = new ArrayList<>();
    private String currentFilter = "ALL";
    private String currentQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_search);

        initViews();
        setupListeners();
        loadTransactions();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_search_back);
        etQuery = findViewById(R.id.et_search_query);
        tvCount = findViewById(R.id.tv_search_results_count);
        chipAll = findViewById(R.id.chip_filter_all);
        chipExpense = findViewById(R.id.chip_filter_expense);
        chipIncome = findViewById(R.id.chip_filter_income);
        chipRefund = findViewById(R.id.chip_filter_refund);
        chipTransfer = findViewById(R.id.chip_filter_transfer);
        chipSavings = findViewById(R.id.chip_filter_savings);
        rvResults = findViewById(R.id.rv_search_results);

        rvResults.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(txn -> {
            Intent intent = new Intent(this, TransactionDetailActivity.class);
            intent.putExtra("local_id", txn.id);
            startActivity(intent);
        });
        rvResults.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        etQuery.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilterAndSearch();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipAll.setOnClickListener(v -> selectFilter("ALL", chipAll));
        chipExpense.setOnClickListener(v -> selectFilter("EXPENSE", chipExpense));
        chipIncome.setOnClickListener(v -> selectFilter("INCOME", chipIncome));
        chipRefund.setOnClickListener(v -> selectFilter("REFUND", chipRefund));
        chipTransfer.setOnClickListener(v -> selectFilter("TRANSFER", chipTransfer));
        chipSavings.setOnClickListener(v -> selectFilter("SAVINGS", chipSavings));
    }

    private void selectFilter(String filter, TextView activeChip) {
        currentFilter = filter;
        resetChips();
        activeChip.setBackgroundResource(R.drawable.bg_pill_accent);
        activeChip.setTextColor(getColor(R.color.primary_dark));
        applyFilterAndSearch();
    }

    private void resetChips() {
        TextView[] chips = {chipAll, chipExpense, chipIncome, chipRefund, chipTransfer, chipSavings};
        for (TextView c : chips) {
            c.setBackgroundResource(R.drawable.bg_card_unselected);
            c.setTextColor(getColor(R.color.text_secondary));
        }
    }

    private void loadTransactions() {
        Executors.newSingleThreadExecutor().execute(() -> {
            allTransactions = LocalTransactionDatabase.getInstance(this).transactionDao().getAll();
            if (allTransactions == null) allTransactions = new ArrayList<>();
            runOnUiThread(this::applyFilterAndSearch);
        });
    }

    private void applyFilterAndSearch() {
        displayedList.clear();

        for (TransactionEntity t : allTransactions) {
            // Check Type / Category Filter
            boolean matchesType = true;
            TransactionEventType eventType = TransactionEventType.fromString(t.eventType);

            switch (currentFilter) {
                case "EXPENSE":
                    matchesType = "expense".equalsIgnoreCase(t.type) || eventType.isPureExpense();
                    break;
                case "INCOME":
                    matchesType = "income".equalsIgnoreCase(t.type) || eventType == TransactionEventType.INCOME;
                    break;
                case "REFUND":
                    matchesType = eventType == TransactionEventType.REFUND || eventType == TransactionEventType.REVERSAL || "Refund".equalsIgnoreCase(t.category);
                    break;
                case "TRANSFER":
                    matchesType = eventType == TransactionEventType.TRANSFER || eventType == TransactionEventType.INTERNAL_TRANSFER || "transfer".equalsIgnoreCase(t.type);
                    break;
                case "SAVINGS":
                    matchesType = eventType.isSavingsOrInvestment() || t.savingsPlanId != null;
                    break;
                case "ALL":
                default:
                    matchesType = true;
                    break;
            }

            if (!matchesType) continue;

            // Check Query Match
            if (!currentQuery.isEmpty()) {
                String title = (t.title != null ? t.title : "").toLowerCase(Locale.ROOT);
                String cp = (t.counterpartyName != null ? t.counterpartyName : "").toLowerCase(Locale.ROOT);
                String cat = (t.category != null ? t.category : "").toLowerCase(Locale.ROOT);
                String notes = (t.notes != null ? t.notes : "").toLowerCase(Locale.ROOT);
                String amtStr = String.valueOf(t.amount);

                boolean matchesQuery = title.contains(currentQuery) ||
                        cp.contains(currentQuery) ||
                        cat.contains(currentQuery) ||
                        notes.contains(currentQuery) ||
                        amtStr.contains(currentQuery);

                if (!matchesQuery) continue;
            }

            displayedList.add(t);
        }

        tvCount.setText("Found " + displayedList.size() + " transaction" + (displayedList.size() == 1 ? "" : "s"));
        adapter.setTransactions(displayedList);
    }
}
