package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;
import com.finpilot.app.util.IconHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Detailed breakdown of spending for a specific category.
 */
public class CategoryDetailActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvHeaderTitle, tvCatTitle, tvCatPercentage, tvCatTotalSpent;
    private TextView tvCatCount, tvCatAvg, tvCatLargest, tvNoCatTxns;
    private ImageView ivCatIcon;
    private RecyclerView rvCatTransactions;
    private TransactionAdapter adapter;

    private String categoryName = "Food & Dining";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category_detail);

        if (getIntent().hasExtra("category")) {
            categoryName = getIntent().getStringExtra("category");
        }

        btnBack             = findViewById(R.id.btn_category_back);
        tvHeaderTitle       = findViewById(R.id.tv_category_header_title);
        tvCatTitle          = findViewById(R.id.tv_cat_title);
        tvCatPercentage     = findViewById(R.id.tv_cat_percentage);
        tvCatTotalSpent     = findViewById(R.id.tv_cat_total_spent);
        tvCatCount          = findViewById(R.id.tv_cat_count);
        tvCatAvg            = findViewById(R.id.tv_cat_avg);
        tvCatLargest        = findViewById(R.id.tv_cat_largest);
        tvNoCatTxns         = findViewById(R.id.tv_no_cat_txns);
        ivCatIcon           = findViewById(R.id.iv_category_icon);
        rvCatTransactions   = findViewById(R.id.rv_cat_transactions);

        tvHeaderTitle.setText(categoryName);
        tvCatTitle.setText(categoryName);
        ivCatIcon.setImageResource(IconHelper.getCategoryIconRes(categoryName));

        btnBack.setOnClickListener(v -> finish());

        rvCatTransactions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(txn -> {
            Intent intent = new Intent(this, TransactionDetailActivity.class);
            intent.putExtra("local_id", txn.id);
            startActivity(intent);
        });
        rvCatTransactions.setAdapter(adapter);

        loadCategoryData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCategoryData();
    }

    private void loadCategoryData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            double overallExpense = db.transactionDao().getTotalExpense();
            List<TransactionEntity> allTxns = db.transactionDao().getAll();

            List<TransactionEntity> matched = new ArrayList<>();
            double totalSpent = 0;
            double largest = 0;

            if (allTxns != null) {
                for (TransactionEntity txn : allTxns) {
                    if (categoryName.equalsIgnoreCase(txn.category)) {
                        matched.add(txn);
                        totalSpent += txn.amount;
                        if (txn.amount > largest) {
                            largest = txn.amount;
                        }
                    }
                }
            }

            int count = matched.size();
            double avg = count > 0 ? (totalSpent / count) : 0;
            int pct = overallExpense > 0 ? (int) Math.round((totalSpent / overallExpense) * 100) : 0;

            double finalTotalSpent = totalSpent;
            double finalLargest = largest;

            runOnUiThread(() -> {
                tvCatTotalSpent.setText(CurrencyHelper.formatRupee(finalTotalSpent));
                tvCatPercentage.setText(pct + "% of total expenses");
                tvCatCount.setText(String.valueOf(count));
                tvCatAvg.setText(CurrencyHelper.formatRupee(avg));
                tvCatLargest.setText(CurrencyHelper.formatRupee(finalLargest));

                if (matched.isEmpty()) {
                    tvNoCatTxns.setVisibility(View.VISIBLE);
                    adapter.setTransactions(new ArrayList<>());
                } else {
                    tvNoCatTxns.setVisibility(View.GONE);
                    adapter.setTransactions(matched);
                }
            });
        });
    }
}
