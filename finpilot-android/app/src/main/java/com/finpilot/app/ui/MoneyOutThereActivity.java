package com.finpilot.app.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.finpilot.app.R;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.intelligence.DebtSettlementEngine;
import com.finpilot.app.util.CurrencyHelper;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * MoneyOutThereActivity: Tracks Money Lent (Owed to Me) & Money Owed (I Owe).
 * Invariant: Money lent is a recoverable asset/reimbursement, NOT an expense.
 */
public class MoneyOutThereActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalOwedToMe, tvTotalIOwe, tvOverdueBadge;
    private TextView tabOwedToMe, tabIOwe;
    private RecyclerView rvDebtItems;
    private LinearLayout layoutEmptyState;
    private TextView tvEmptyTitle;
    private ExtendedFloatingActionButton fabAdd;

    private boolean isViewingOwedToMe = true;
    private DebtAdapter adapter;
    private List<DebtTrackerEntity> currentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_money_out_there);

        initViews();
        setupListeners();
        loadData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvTotalOwedToMe = findViewById(R.id.tv_total_owed_to_me);
        tvTotalIOwe = findViewById(R.id.tv_total_i_owe);
        tvOverdueBadge = findViewById(R.id.tv_overdue_badge);

        tabOwedToMe = findViewById(R.id.tab_owed_to_me);
        tabIOwe = findViewById(R.id.tab_i_owe);

        rvDebtItems = findViewById(R.id.rv_debt_items);
        layoutEmptyState = findViewById(R.id.layout_empty_state);
        tvEmptyTitle = findViewById(R.id.tv_empty_title);
        fabAdd = findViewById(R.id.fab_add_debt);

        rvDebtItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new DebtAdapter();
        rvDebtItems.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        tabOwedToMe.setOnClickListener(v -> {
            isViewingOwedToMe = true;
            updateTabStyles();
            loadData();
        });

        tabIOwe.setOnClickListener(v -> {
            isViewingOwedToMe = false;
            updateTabStyles();
            loadData();
        });

        fabAdd.setOnClickListener(v -> showAddEntryDialog());
    }

    private void updateTabStyles() {
        if (isViewingOwedToMe) {
            tabOwedToMe.setBackgroundResource(R.drawable.bg_pill_accent);
            tabOwedToMe.setTextColor(getColor(R.color.primary_dark));
            tabIOwe.setBackgroundResource(R.drawable.bg_card_surface);
            tabIOwe.setTextColor(getColor(R.color.text_secondary));
            tvEmptyTitle.setText("No money owed to you right now");
        } else {
            tabIOwe.setBackgroundResource(R.drawable.bg_pill_accent);
            tabIOwe.setTextColor(getColor(R.color.primary_dark));
            tabOwedToMe.setBackgroundResource(R.drawable.bg_card_surface);
            tabOwedToMe.setTextColor(getColor(R.color.text_secondary));
            tvEmptyTitle.setText("You don't owe anyone money right now");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            double totalOwedToMe = db.debtTrackerDao().getTotalOwedToMe();
            double totalIOwe = db.debtTrackerDao().getTotalIOwe();
            String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            int overdueCount = db.debtTrackerDao().getOverdueCount(todayIso);

            List<DebtTrackerEntity> list = isViewingOwedToMe
                    ? db.debtTrackerDao().getMoneyOwedToMe()
                    : db.debtTrackerDao().getMoneyIOwe();

            this.currentList = list;

            runOnUiThread(() -> {
                tvTotalOwedToMe.setText(CurrencyHelper.formatRupee(totalOwedToMe));
                tvTotalIOwe.setText(CurrencyHelper.formatRupee(totalIOwe));

                if (overdueCount > 0) {
                    tvOverdueBadge.setText("🔔 " + overdueCount + " overdue");
                    tvOverdueBadge.setTextColor(getColor(R.color.error));
                } else {
                    tvOverdueBadge.setText("All on track");
                    tvOverdueBadge.setTextColor(getColor(R.color.text_secondary));
                }

                if (list == null || list.isEmpty()) {
                    rvDebtItems.setVisibility(View.GONE);
                    layoutEmptyState.setVisibility(View.VISIBLE);
                } else {
                    rvDebtItems.setVisibility(View.VISIBLE);
                    layoutEmptyState.setVisibility(View.GONE);
                    adapter.notifyDataSetChanged();
                }
            });
        });
    }

    private void showAddEntryDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_debt, null);

        RadioGroup rgType = dialogView.findViewById(R.id.rg_debt_type);
        EditText etPerson = dialogView.findViewById(R.id.et_person_name);
        EditText etAmount = dialogView.findViewById(R.id.et_amount);
        EditText etPurpose = dialogView.findViewById(R.id.et_purpose);
        EditText etDueDate = dialogView.findViewById(R.id.et_due_date);
        EditText etNotes = dialogView.findViewById(R.id.et_notes);

        if (!isViewingOwedToMe) {
            rgType.check(R.id.rb_i_owe);
        }

        new AlertDialog.Builder(this)
                .setTitle("Add Money Entry")
                .setView(dialogView)
                .setPositiveButton("Save Entry", (d, w) -> {
                    String person = etPerson.getText().toString().trim();
                    String amtStr = etAmount.getText().toString().trim();
                    String purpose = etPurpose.getText().toString().trim();
                    String dueDate = etDueDate.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();

                    if (TextUtils.isEmpty(person) || TextUtils.isEmpty(amtStr)) {
                        Toast.makeText(this, "Person name and amount are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double amount;
                    try {
                        amount = Double.parseDouble(amtStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String type = (rgType.getCheckedRadioButtonId() == R.id.rb_i_owe) ? "OWED" : "LENT";
                    String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

                    DebtTrackerEntity entity = new DebtTrackerEntity(type, person, amount,
                            purpose.isEmpty() ? "General Split" : purpose,
                            todayIso, dueDate.isEmpty() ? null : dueDate, notes);

                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).debtTrackerDao().insert(entity);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Entry added", Toast.LENGTH_SHORT).show();
                            loadData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showItemOptionsDialog(DebtTrackerEntity item) {
        String[] options = "SETTLED".equalsIgnoreCase(item.status)
                ? new String[]{"Undo Settlement / Restore", "Delete"}
                : new String[]{"Record Payment (Partial / Full)", "Mark as Fully Settled", "Delete"};

        new AlertDialog.Builder(this)
                .setTitle(item.personName + " — " + CurrencyHelper.formatRupee(item.amount) + " outstanding")
                .setItems(options, (dialog, which) -> {
                    if ("SETTLED".equalsIgnoreCase(item.status)) {
                        if (which == 0) {
                            Executors.newSingleThreadExecutor().execute(() -> {
                                DebtSettlementEngine.undoSettlement(LocalTransactionDatabase.getInstance(this), item.id);
                                runOnUiThread(() -> {
                                    Toast.makeText(this, "Settlement restored", Toast.LENGTH_SHORT).show();
                                    loadData();
                                });
                            });
                        } else if (which == 1) {
                            deleteEntry(item);
                        }
                    } else {
                        if (which == 0) {
                            showRecordPaymentDialog(item);
                        } else if (which == 1) {
                            updateStatus(item, "SETTLED");
                        } else if (which == 2) {
                            deleteEntry(item);
                        }
                    }
                })
                .show();
    }

    private void showRecordPaymentDialog(DebtTrackerEntity item) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_debt, null);
        EditText etAmount = dialogView.findViewById(R.id.et_amount);
        EditText etPerson = dialogView.findViewById(R.id.et_person_name);
        EditText etPurpose = dialogView.findViewById(R.id.et_purpose);
        EditText etNotes = dialogView.findViewById(R.id.et_notes);
        RadioGroup rgType = dialogView.findViewById(R.id.rg_debt_type);
        if (rgType != null) rgType.setVisibility(View.GONE);

        etPerson.setText(item.personName);
        etPerson.setEnabled(false);
        etPurpose.setText("Repayment");
        etAmount.setHint("Payment Amount (Outstanding: ₹" + (int)item.amount + ")");

        new AlertDialog.Builder(this)
                .setTitle("Record Payment from " + item.personName)
                .setView(dialogView)
                .setPositiveButton("Record", (dialog, which) -> {
                    String amtStr = etAmount.getText().toString().trim();
                    if (TextUtils.isEmpty(amtStr)) return;
                    double amt = Double.parseDouble(amtStr);
                    String note = etNotes.getText().toString().trim();

                    Executors.newSingleThreadExecutor().execute(() -> {
                        DebtSettlementEngine.recordManualPayment(LocalTransactionDatabase.getInstance(this), item.id, amt, note);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Payment of " + CurrencyHelper.formatRupee(amt) + " recorded", Toast.LENGTH_SHORT).show();
                            loadData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateStatus(DebtTrackerEntity item, String newStatus) {
        Executors.newSingleThreadExecutor().execute(() -> {
            item.status = newStatus;
            if ("SETTLED".equalsIgnoreCase(newStatus)) {
                item.settledAt = System.currentTimeMillis();
                item.paidAmount += item.amount;
                item.amount = 0.0;
            }
            LocalTransactionDatabase.getInstance(this).debtTrackerDao().update(item);
            runOnUiThread(() -> {
                Toast.makeText(this, "Status updated to " + newStatus, Toast.LENGTH_SHORT).show();
                loadData();
            });
        });
    }

    private void deleteEntry(DebtTrackerEntity item) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase.getInstance(this).debtTrackerDao().delete(item);
            runOnUiThread(() -> {
                Toast.makeText(this, "Entry deleted", Toast.LENGTH_SHORT).show();
                loadData();
            });
        });
    }

    private class DebtAdapter extends RecyclerView.Adapter<DebtAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_debt_tracker, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            DebtTrackerEntity item = currentList.get(position);

            holder.tvPersonName.setText(item.personName);
            holder.tvDebtAmount.setText(CurrencyHelper.formatRupee(item.amount));

            String purpose = (item.purpose != null && !item.purpose.isEmpty()) ? item.purpose : "Split";
            String subtext = purpose + " • " + (item.dateGiven != null ? item.dateGiven : "Recent");
            if (item.isPartiallyPaid()) {
                subtext += " (Paid: " + CurrencyHelper.formatRupee(item.paidAmount) + ")";
            }
            holder.tvReasonAndDate.setText(subtext);
            holder.tvPurposeEmoji.setText(getEmojiForPurpose(purpose));

            String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            boolean isOverdue = "PENDING".equalsIgnoreCase(item.status) && item.dueDate != null && item.dueDate.compareTo(todayIso) <= 0;

            if ("SETTLED".equalsIgnoreCase(item.status)) {
                holder.tvStatusBadge.setText("🟢 Settled");
                holder.tvStatusBadge.setTextColor(getColor(R.color.primary_dark));
                holder.layoutDueReminder.setVisibility(View.GONE);
            } else if (item.isPartiallyPaid()) {
                holder.tvStatusBadge.setText("🟠 Partial (" + CurrencyHelper.formatRupee(item.paidAmount) + " paid)");
                holder.tvStatusBadge.setTextColor(Color.parseColor("#EA580C"));
                holder.layoutDueReminder.setVisibility(View.VISIBLE);
                holder.tvDueReminderText.setText("Remaining to receive: " + CurrencyHelper.formatRupee(item.amount));
            } else if (isOverdue) {
                holder.tvStatusBadge.setText("🔴 Overdue");
                holder.tvStatusBadge.setTextColor(getColor(R.color.error));
                holder.layoutDueReminder.setVisibility(View.VISIBLE);
                holder.tvDueReminderText.setText("👀 " + item.personName + "'s " + CurrencyHelper.formatRupee(item.amount) + " is due!");
            } else {
                holder.tvStatusBadge.setText("🟡 Pending");
                holder.tvStatusBadge.setTextColor(Color.parseColor("#D97706"));
                if (item.dueDate != null) {
                    holder.layoutDueReminder.setVisibility(View.VISIBLE);
                    holder.tvDueReminderText.setText("Expected by: " + item.dueDate);
                } else {
                    holder.layoutDueReminder.setVisibility(View.GONE);
                }
            }

            holder.btnQuickSettle.setOnClickListener(v -> updateStatus(item, "SETTLED"));
            holder.itemView.setOnClickListener(v -> showItemOptionsDialog(item));
        }

        @Override
        public int getItemCount() {
            return currentList.size();
        }

        private String getEmojiForPurpose(String p) {
            String lower = p.toLowerCase(Locale.ROOT);
            if (lower.contains("food") || lower.contains("dinner") || lower.contains("lunch") || lower.contains("swiggy")) return "🍔";
            if (lower.contains("travel") || lower.contains("trip") || lower.contains("flight") || lower.contains("cab")) return "✈️";
            if (lower.contains("movie") || lower.contains("cinema") || lower.contains("tickets")) return "🍿";
            if (lower.contains("rent") || lower.contains("flat") || lower.contains("room")) return "🏠";
            if (lower.contains("shopping") || lower.contains("clothes") || lower.contains("mall")) return "🛍️";
            return "💸";
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvPurposeEmoji, tvPersonName, tvReasonAndDate, tvDebtAmount, tvStatusBadge;
            LinearLayout layoutDueReminder;
            TextView tvDueReminderText, btnQuickSettle;

            ViewHolder(View itemView) {
                super(itemView);
                tvPurposeEmoji = itemView.findViewById(R.id.tv_purpose_emoji);
                tvPersonName = itemView.findViewById(R.id.tv_person_name);
                tvReasonAndDate = itemView.findViewById(R.id.tv_reason_and_date);
                tvDebtAmount = itemView.findViewById(R.id.tv_debt_amount);
                tvStatusBadge = itemView.findViewById(R.id.tv_status_badge);
                layoutDueReminder = itemView.findViewById(R.id.layout_due_reminder);
                tvDueReminderText = itemView.findViewById(R.id.tv_due_reminder_text);
                btnQuickSettle = itemView.findViewById(R.id.btn_quick_settle);
            }
        }
    }
}
