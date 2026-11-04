package com.finpilot.app.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.SubscriptionEntity;
import com.finpilot.app.util.CurrencyHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * SubscriptionsActivity: Manages recurring subscriptions (Netflix, Spotify, Gym, Cloud).
 */
public class SubscriptionsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalCost, tvCountSubtext, btnAdd;
    private RecyclerView rvSubscriptions;
    private SubscriptionsAdapter adapter;
    private List<SubscriptionEntity> subList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_subscriptions);

        initViews();
        setupListeners();
        loadSubscriptionsData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_sub_back);
        tvTotalCost = findViewById(R.id.tv_total_subscriptions_cost);
        tvCountSubtext = findViewById(R.id.tv_subscriptions_count_subtext);
        btnAdd = findViewById(R.id.btn_add_subscription);
        rvSubscriptions = findViewById(R.id.rv_subscriptions);

        rvSubscriptions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SubscriptionsAdapter();
        rvSubscriptions.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnAdd.setOnClickListener(v -> showAddSubscriptionDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSubscriptionsData();
    }

    private void loadSubscriptionsData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            List<SubscriptionEntity> list = db.subscriptionDao().getAll();
            double totalMonthly = db.subscriptionDao().getTotalMonthlySubscriptions();

            this.subList = (list != null) ? list : new ArrayList<>();

            runOnUiThread(() -> {
                tvTotalCost.setText(CurrencyHelper.formatRupee(totalMonthly) + " / month");
                tvCountSubtext.setText(subList.size() + " active subscription" + (subList.size() == 1 ? "" : "s"));
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void showAddSubscriptionDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_subscription, null);
        EditText etEmoji = dialogView.findViewById(R.id.et_sub_emoji);
        EditText etName = dialogView.findViewById(R.id.et_sub_name);
        EditText etAmount = dialogView.findViewById(R.id.et_sub_amount);
        Spinner spinnerCycle = dialogView.findViewById(R.id.spinner_sub_cycle);
        EditText etNextDate = dialogView.findViewById(R.id.et_sub_next_date);
        EditText etCategory = dialogView.findViewById(R.id.et_sub_category);

        String[] cycles = {"Monthly", "Yearly", "Quarterly", "Weekly"};
        ArrayAdapter<String> cycleAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cycles);
        spinnerCycle.setAdapter(cycleAdapter);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        etNextDate.setText(sdf.format(new Date()));

        new AlertDialog.Builder(this)
                .setTitle("Add Subscription")
                .setView(dialogView)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String emoji = etEmoji.getText().toString().trim();
                    String amtStr = etAmount.getText().toString().trim();
                    String nextDate = etNextDate.getText().toString().trim();
                    String category = etCategory.getText().toString().trim();
                    String cycle = spinnerCycle.getSelectedItem().toString().toUpperCase(Locale.ROOT);

                    if (TextUtils.isEmpty(name) || TextUtils.isEmpty(amtStr)) {
                        Toast.makeText(this, "Name and amount are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double amount;
                    try {
                        amount = Double.parseDouble(amtStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    SubscriptionEntity sub = new SubscriptionEntity(
                            name, amount, cycle, nextDate.isEmpty() ? sdf.format(new Date()) : nextDate,
                            category.isEmpty() ? "Entertainment" : category, "Default Account",
                            emoji.isEmpty() ? SubscriptionEntity.getDefaultEmoji(name) : emoji
                    );

                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).subscriptionDao().insert(sub);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Subscription added!", Toast.LENGTH_SHORT).show();
                            loadSubscriptionsData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showSubscriptionOptions(SubscriptionEntity sub) {
        String[] options = {sub.isActive ? "Pause Subscription" : "Resume Subscription", "Delete"};

        new AlertDialog.Builder(this)
                .setTitle(sub.name)
                .setItems(options, (d, which) -> {
                    if (which == 0) togglePause(sub);
                    else if (which == 1) deleteSub(sub);
                })
                .show();
    }

    private void togglePause(SubscriptionEntity sub) {
        Executors.newSingleThreadExecutor().execute(() -> {
            sub.isActive = !sub.isActive;
            sub.updatedAt = System.currentTimeMillis();
            LocalTransactionDatabase.getInstance(this).subscriptionDao().update(sub);
            runOnUiThread(() -> {
                Toast.makeText(this, sub.isActive ? "Subscription active" : "Subscription paused", Toast.LENGTH_SHORT).show();
                loadSubscriptionsData();
            });
        });
    }

    private void deleteSub(SubscriptionEntity sub) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase.getInstance(this).subscriptionDao().delete(sub);
            runOnUiThread(() -> {
                Toast.makeText(this, "Subscription deleted", Toast.LENGTH_SHORT).show();
                loadSubscriptionsData();
            });
        });
    }

    private class SubscriptionsAdapter extends RecyclerView.Adapter<SubscriptionsAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_subscription, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            SubscriptionEntity sub = subList.get(position);
            holder.tvIcon.setText(sub.iconEmoji != null ? sub.iconEmoji : "🎬");
            holder.tvName.setText(sub.name);
            holder.tvAmount.setText(CurrencyHelper.formatRupee(sub.amount));

            String cycle = sub.billingCycle != null ? sub.billingCycle.toLowerCase(Locale.ROOT) : "monthly";
            holder.tvBillingDate.setText(cycle + " • Next: " + (sub.nextBillingDate != null ? sub.nextBillingDate : "N/A"));

            if (!sub.isActive) {
                holder.tvStatus.setText("Paused");
                holder.tvStatus.setBackgroundResource(R.drawable.bg_card_unselected);
                holder.tvStatus.setTextColor(getColor(R.color.text_secondary));
            } else {
                holder.tvStatus.setText("Active");
                holder.tvStatus.setBackgroundResource(R.drawable.bg_pill_accent);
                holder.tvStatus.setTextColor(getColor(R.color.primary_dark));
            }

            holder.itemView.setOnClickListener(v -> showSubscriptionOptions(sub));
        }

        @Override
        public int getItemCount() {
            return subList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvIcon, tvName, tvBillingDate, tvAmount, tvStatus;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvIcon = itemView.findViewById(R.id.tv_sub_icon);
                tvName = itemView.findViewById(R.id.tv_sub_name);
                tvBillingDate = itemView.findViewById(R.id.tv_sub_billing_date);
                tvAmount = itemView.findViewById(R.id.tv_sub_amount);
                tvStatus = itemView.findViewById(R.id.tv_sub_status);
            }
        }
    }
}
