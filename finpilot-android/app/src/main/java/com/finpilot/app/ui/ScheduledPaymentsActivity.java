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
import com.finpilot.app.database.ScheduledPaymentEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.TransactionEventType;
import com.finpilot.app.util.CurrencyHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * ScheduledPaymentsActivity: Manages recurring commitments (Rent, EMIs, Bills, Insurance).
 */
public class ScheduledPaymentsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalMonthly, tvCountSubtext, btnAdd;
    private RecyclerView rvPayments;
    private ScheduledAdapter adapter;
    private List<ScheduledPaymentEntity> paymentsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scheduled_payments);

        initViews();
        setupListeners();
        loadPaymentsData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_sched_back);
        tvTotalMonthly = findViewById(R.id.tv_total_scheduled_monthly);
        tvCountSubtext = findViewById(R.id.tv_scheduled_count_subtext);
        btnAdd = findViewById(R.id.btn_add_scheduled_payment);
        rvPayments = findViewById(R.id.rv_scheduled_payments);

        rvPayments.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScheduledAdapter();
        rvPayments.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnAdd.setOnClickListener(v -> showAddPaymentDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPaymentsData();
    }

    private void loadPaymentsData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            List<ScheduledPaymentEntity> list = db.scheduledPaymentDao().getAll();
            double monthly = db.scheduledPaymentDao().getTotalMonthlyCommitments();

            this.paymentsList = (list != null) ? list : new ArrayList<>();

            runOnUiThread(() -> {
                tvTotalMonthly.setText(CurrencyHelper.formatRupee(monthly) + " / month");
                tvCountSubtext.setText(paymentsList.size() + " commitment" + (paymentsList.size() == 1 ? "" : "s") + " scheduled");
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void showAddPaymentDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_scheduled_payment, null);
        EditText etName = dialogView.findViewById(R.id.et_sched_name);
        EditText etAmount = dialogView.findViewById(R.id.et_sched_amount);
        Spinner spinnerFreq = dialogView.findViewById(R.id.spinner_sched_frequency);
        EditText etCategory = dialogView.findViewById(R.id.et_sched_category);
        EditText etNextDue = dialogView.findViewById(R.id.et_sched_next_due_date);
        EditText etNotes = dialogView.findViewById(R.id.et_sched_notes);

        String[] freqs = {"Monthly", "Weekly", "Daily", "Quarterly", "Half-Yearly", "Yearly", "One-Time"};
        ArrayAdapter<String> freqAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, freqs);
        spinnerFreq.setAdapter(freqAdapter);

        // Pre-fill next month default
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        etNextDue.setText(sdf.format(new Date()));

        new AlertDialog.Builder(this)
                .setTitle("Schedule Payment")
                .setView(dialogView)
                .setPositiveButton("Save", (d, w) -> {
                    String name = etName.getText().toString().trim();
                    String amtStr = etAmount.getText().toString().trim();
                    String category = etCategory.getText().toString().trim();
                    String nextDue = etNextDue.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();
                    String frequency = spinnerFreq.getSelectedItem().toString().toUpperCase(Locale.ROOT);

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

                    ScheduledPaymentEntity item = new ScheduledPaymentEntity(
                            name, amount, category.isEmpty() ? "Bills" : category, null,
                            frequency, nextDue.isEmpty() ? sdf.format(new Date()) : nextDue, 1, notes
                    );

                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).scheduledPaymentDao().insert(item);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Scheduled payment created!", Toast.LENGTH_SHORT).show();
                            loadPaymentsData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPaymentOptionsDialog(ScheduledPaymentEntity payment) {
        String[] options = {"Mark as Paid (Record Expense)", payment.isActive ? "Pause Schedule" : "Resume Schedule", "Skip This Month", "Delete"};

        new AlertDialog.Builder(this)
                .setTitle(payment.name)
                .setItems(options, (d, which) -> {
                    if (which == 0) markAsPaid(payment);
                    else if (which == 1) togglePause(payment);
                    else if (which == 2) skipOnce(payment);
                    else if (which == 3) deletePayment(payment);
                })
                .show();
    }

    private void markAsPaid(ScheduledPaymentEntity payment) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);

            // Record canonical completed expense
            String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            TransactionEntity tx = new TransactionEntity();
            tx.title = payment.name;
            tx.amount = payment.amount;
            tx.type = "expense";
            tx.category = payment.category != null ? payment.category : "Bills";
            tx.eventType = TransactionEventType.BILL_PAYMENT.name();
            tx.paymentStatus = "COMPLETED";
            tx.date = todayIso;
            tx.notes = "Marked as paid from Scheduled Payments";
            tx.confidence = 100;
            tx.userConfirmed = true;

            db.transactionDao().insert(tx);

            // Advance next due date
            payment.lastPaidDate = todayIso;
            payment.nextDueDate = payment.calculateNextDueDate();
            payment.updatedAt = System.currentTimeMillis();
            db.scheduledPaymentDao().update(payment);

            runOnUiThread(() -> {
                Toast.makeText(this, "Payment of " + CurrencyHelper.formatRupee(payment.amount) + " recorded!", Toast.LENGTH_SHORT).show();
                loadPaymentsData();
            });
        });
    }

    private void togglePause(ScheduledPaymentEntity payment) {
        Executors.newSingleThreadExecutor().execute(() -> {
            payment.isActive = !payment.isActive;
            payment.updatedAt = System.currentTimeMillis();
            LocalTransactionDatabase.getInstance(this).scheduledPaymentDao().update(payment);
            runOnUiThread(() -> {
                Toast.makeText(this, payment.isActive ? "Schedule resumed" : "Schedule paused", Toast.LENGTH_SHORT).show();
                loadPaymentsData();
            });
        });
    }

    private void skipOnce(ScheduledPaymentEntity payment) {
        Executors.newSingleThreadExecutor().execute(() -> {
            payment.nextDueDate = payment.calculateNextDueDate();
            payment.updatedAt = System.currentTimeMillis();
            LocalTransactionDatabase.getInstance(this).scheduledPaymentDao().update(payment);
            runOnUiThread(() -> {
                Toast.makeText(this, "Skipped to " + payment.nextDueDate, Toast.LENGTH_SHORT).show();
                loadPaymentsData();
            });
        });
    }

    private void deletePayment(ScheduledPaymentEntity payment) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase.getInstance(this).scheduledPaymentDao().delete(payment);
            runOnUiThread(() -> {
                Toast.makeText(this, "Payment schedule removed", Toast.LENGTH_SHORT).show();
                loadPaymentsData();
            });
        });
    }

    private class ScheduledAdapter extends RecyclerView.Adapter<ScheduledAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_scheduled_payment, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ScheduledPaymentEntity item = paymentsList.get(position);
            holder.tvName.setText(item.name);
            holder.tvAmount.setText(CurrencyHelper.formatRupee(item.amount));

            String freq = item.frequency != null ? item.frequency.toLowerCase(Locale.ROOT) : "monthly";
            String dueSubtext = freq + " • Due: " + (item.nextDueDate != null ? item.nextDueDate : "N/A");
            holder.tvFrequencyDue.setText(dueSubtext);

            if (!item.isActive) {
                holder.tvStatusBadge.setText("Paused");
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_card_unselected);
                holder.tvStatusBadge.setTextColor(getColor(R.color.text_secondary));
            } else if (item.isOverdue()) {
                holder.tvStatusBadge.setText("Overdue");
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                holder.tvStatusBadge.setTextColor(getColor(R.color.expense_color));
            } else {
                holder.tvStatusBadge.setText("Active");
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_pill_accent);
                holder.tvStatusBadge.setTextColor(getColor(R.color.primary_dark));
            }

            holder.itemView.setOnClickListener(v -> showPaymentOptionsDialog(item));
        }

        @Override
        public int getItemCount() {
            return paymentsList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvIcon, tvName, tvFrequencyDue, tvAmount, tvStatusBadge;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvIcon = itemView.findViewById(R.id.tv_sched_icon);
                tvName = itemView.findViewById(R.id.tv_sched_name);
                tvFrequencyDue = itemView.findViewById(R.id.tv_sched_frequency_due);
                tvAmount = itemView.findViewById(R.id.tv_sched_amount);
                tvStatusBadge = itemView.findViewById(R.id.tv_sched_status_badge);
            }
        }
    }
}
