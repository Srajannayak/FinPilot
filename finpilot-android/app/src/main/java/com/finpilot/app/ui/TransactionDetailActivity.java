package com.finpilot.app.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.finpilot.app.R;
import com.finpilot.app.database.CounterpartyProfileEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;

import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Detailed view of a single transaction receipt with Category, Purpose (WHO vs WHAT),
 * Source, Reference, and inline editing.
 */
public class TransactionDetailActivity extends AppCompatActivity {

    private ImageButton btnBack, btnDelete;
    private TextView tvAmount, tvTitle, tvTypeBadge, tvCpTypeBadge;
    private TextView tvCategory, tvPurpose, tvDate, tvSource, tvRef, tvNotes;
    private TextView btnEditCategory, btnEditPurpose, btnEditNotes;
    private Button btnChangeCategory, btnEditDetails;

    private long localId = -1;
    private TransactionEntity currentTxn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_detail);

        localId = getIntent().getLongExtra("local_id", -1);
        if (localId <= 0) {
            Toast.makeText(this, "Invalid transaction", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnBack            = findViewById(R.id.btn_back);
        btnDelete          = findViewById(R.id.btn_delete);
        tvAmount           = findViewById(R.id.tv_detail_amount);
        tvTitle            = findViewById(R.id.tv_detail_title);
        tvTypeBadge        = findViewById(R.id.tv_detail_type_badge);
        tvCpTypeBadge      = findViewById(R.id.tv_detail_cp_type_badge);

        tvCategory         = findViewById(R.id.tv_detail_category);
        tvPurpose          = findViewById(R.id.tv_detail_purpose);
        tvDate             = findViewById(R.id.tv_detail_date);
        tvSource           = findViewById(R.id.tv_detail_source);
        tvRef              = findViewById(R.id.tv_detail_ref);
        tvNotes            = findViewById(R.id.tv_detail_notes);

        btnEditCategory    = findViewById(R.id.btn_edit_category);
        btnEditPurpose     = findViewById(R.id.btn_edit_purpose);
        btnEditNotes       = findViewById(R.id.btn_edit_notes);

        btnChangeCategory  = findViewById(R.id.btn_change_category);
        btnEditDetails     = findViewById(R.id.btn_edit_details);

        btnBack.setOnClickListener(v -> finish());
        btnDelete.setOnClickListener(v -> confirmDelete());

        View.OnClickListener openCatPicker = v -> showCategoryBottomSheet();
        tvCategory.setOnClickListener(openCatPicker);
        btnEditCategory.setOnClickListener(openCatPicker);
        btnChangeCategory.setOnClickListener(openCatPicker);

        btnEditPurpose.setOnClickListener(v -> showPurposeDialog());
        btnEditNotes.setOnClickListener(v -> showNotesDialog());
        btnEditDetails.setOnClickListener(v -> showEditDetailsDialog());

        loadTransaction();
    }

    private void loadTransaction() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            currentTxn = db.transactionDao().getById(localId);

            runOnUiThread(() -> {
                if (currentTxn == null) {
                    Toast.makeText(this, "Transaction not found", Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }

                boolean isIncome = "income".equalsIgnoreCase(currentTxn.type);
                tvAmount.setText((isIncome ? "+" : "-") + CurrencyHelper.formatRupee(currentTxn.amount));

                String cpName = currentTxn.counterpartyName != null && !currentTxn.counterpartyName.isEmpty()
                        ? currentTxn.counterpartyName : (currentTxn.title != null ? currentTxn.title : "Bank Transaction");
                tvTitle.setText(cpName);

                String cpType = currentTxn.counterpartyType != null ? currentTxn.counterpartyType : "UNKNOWN";
                String category = currentTxn.category != null ? currentTxn.category : "Uncategorized";

                // Income / Expense / Refund Badge
                boolean isRefund = "REFUND".equalsIgnoreCase(currentTxn.eventType) || "REVERSAL".equalsIgnoreCase(currentTxn.eventType) || "Refund".equalsIgnoreCase(category);
                if (isRefund) {
                    tvTypeBadge.setText("REFUND ↩️");
                    tvTypeBadge.setTextColor(ContextCompat.getColor(this, R.color.income_color));
                    tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_income);
                } else if (isIncome) {
                    tvTypeBadge.setText("INCOME");
                    tvTypeBadge.setTextColor(ContextCompat.getColor(this, R.color.income_color));
                    tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_income);
                } else {
                    tvTypeBadge.setText("EXPENSE");
                    tvTypeBadge.setTextColor(ContextCompat.getColor(this, R.color.expense_color));
                    tvTypeBadge.setBackgroundResource(R.drawable.bg_badge_expense);
                }

                // Counterparty Type Badge
                if ("PERSON".equalsIgnoreCase(cpType)) {
                    tvCpTypeBadge.setText("👤 Person");
                    tvCpTypeBadge.setVisibility(View.VISIBLE);
                } else if ("MERCHANT".equalsIgnoreCase(cpType)) {
                    tvCpTypeBadge.setText("🏪 Merchant");
                    tvCpTypeBadge.setVisibility(View.VISIBLE);
                } else if ("BANK".equalsIgnoreCase(cpType)) {
                    tvCpTypeBadge.setText("🏦 Bank");
                    tvCpTypeBadge.setVisibility(View.VISIBLE);
                } else {
                    tvCpTypeBadge.setVisibility(View.GONE);
                }

                tvCategory.setText(category);

                // Purpose
                if (!TextUtils.isEmpty(currentTxn.subcategory)) {
                    tvPurpose.setText(currentTxn.subcategory);
                    tvPurpose.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                } else if (currentTxn.isReimbursement) {
                    tvPurpose.setText("Reimbursement / Split");
                    tvPurpose.setTextColor(ContextCompat.getColor(this, R.color.primary_dark));
                } else {
                    tvPurpose.setText("None added (tap to add)");
                    tvPurpose.setTextColor(ContextCompat.getColor(this, R.color.text_tertiary));
                }

                // Date
                tvDate.setText(currentTxn.date != null ? currentTxn.date : "Recent");

                // Source
                String detectionSrc = currentTxn.detectionSource != null ? currentTxn.detectionSource : "SMS";
                String appName = currentTxn.appDisplayName != null && !currentTxn.appDisplayName.isEmpty()
                        ? currentTxn.appDisplayName : "Bank SMS";

                if ("SMS_AND_UPI".equalsIgnoreCase(detectionSrc)) {
                    tvSource.setText("✓ Bank SMS + " + appName);
                } else if ("UPI_NOTIFICATION".equalsIgnoreCase(detectionSrc)) {
                    tvSource.setText("✓ " + appName);
                } else if ("MANUAL".equalsIgnoreCase(detectionSrc)) {
                    tvSource.setText("Manual Entry");
                } else {
                    tvSource.setText("✓ Bank SMS");
                }

                // Reference & Notes
                tvRef.setText(currentTxn.sourceReference != null && !currentTxn.sourceReference.isEmpty()
                        ? currentTxn.sourceReference : "None");
                tvNotes.setText(!TextUtils.isEmpty(currentTxn.notes) ? currentTxn.notes : "None added");
            });
        });
    }

    private void showCategoryBottomSheet() {
        if (currentTxn == null) return;

        BottomSheetDialog bottomSheet = new BottomSheetDialog(this);
        View sheetView = LayoutInflater.from(this).inflate(R.layout.bottom_sheet_choose_category, null);
        bottomSheet.setContentView(sheetView);

        TextView tvSubtitle = sheetView.findViewById(R.id.tv_sheet_subtitle);
        GridLayout grid = sheetView.findViewById(R.id.grid_categories);
        Button btnCreate = sheetView.findViewById(R.id.btn_create_category);

        String cp = currentTxn.counterpartyName != null ? currentTxn.counterpartyName : currentTxn.title;
        tvSubtitle.setText("₹" + CurrencyHelper.formatRupee(currentTxn.amount) + " • " + cp);

        final String[][] categories = {
                {"🍔", "Food & Dining"},
                {"🛒", "Shopping"},
                {"🚗", "Transport"},
                {"🏠", "Bills & Utilities"},
                {"🎬", "Entertainment"},
                {"💊", "Health"},
                {"✈", "Travel"},
                {"📚", "Education"},
                {"💰", "Income"},
                {"👥", "Personal Transfer"},
                {"💳", "Fees & Charges"},
                {"📦", "Other"}
        };

        LayoutInflater inflater = LayoutInflater.from(this);
        for (String[] cat : categories) {
            View itemView = inflater.inflate(R.layout.item_category_choice, grid, false);
            TextView tvIcon = itemView.findViewById(R.id.tv_choice_icon);
            TextView tvName = itemView.findViewById(R.id.tv_choice_name);

            tvIcon.setText(cat[0]);
            tvName.setText(cat[1]);

            itemView.setOnClickListener(v -> {
                saveCategory(cat[1]);
                bottomSheet.dismiss();
            });

            grid.addView(itemView);
        }

        btnCreate.setOnClickListener(v -> {
            bottomSheet.dismiss();
            showCustomCategoryDialog();
        });

        bottomSheet.show();
    }

    private void showCustomCategoryDialog() {
        EditText input = new EditText(this);
        input.setHint("e.g. Freelance, Investment, Gym");
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Create Custom Category")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String custom = input.getText().toString().trim();
                    if (!custom.isEmpty()) {
                        saveCategory(custom);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void saveCategory(String category) {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            currentTxn.category = category;
            currentTxn.userConfirmed = true;
            currentTxn.needsReview = false;
            currentTxn.classificationSource = "USER_CONFIRMED";

            if ("Personal Transfer".equalsIgnoreCase(category)) {
                currentTxn.transactionIntent = "PERSONAL_TRANSFER";
            }

            db.transactionDao().update(currentTxn);

            String cp = currentTxn.counterpartyName != null ? currentTxn.counterpartyName : currentTxn.title;
            if (cp != null && "PERSON".equalsIgnoreCase(currentTxn.counterpartyType)) {
                db.counterpartyProfileDao().saveProfile(new CounterpartyProfileEntity(
                        cp.toLowerCase(Locale.ROOT).trim(), cp, "PERSON", 100, System.currentTimeMillis()
                ));
            }

            runOnUiThread(() -> {
                Toast.makeText(this, "Updated category to " + category, Toast.LENGTH_SHORT).show();
                loadTransaction();
            });
        });
    }

    private void showPurposeDialog() {
        if (currentTxn == null) return;

        EditText input = new EditText(this);
        input.setHint("e.g. Hotel meal split, Flight booking, Rent");
        if (currentTxn.subcategory != null) input.setText(currentTxn.subcategory);
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Edit Purpose")
                .setMessage("Specify what this money was actually spent on (optional):")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String purpose = input.getText().toString().trim();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        currentTxn.subcategory = purpose;
                        if (!purpose.isEmpty() && purpose.toLowerCase(Locale.ROOT).contains("split")) {
                            currentTxn.isReimbursement = true;
                        }
                        LocalTransactionDatabase.getInstance(this).transactionDao().update(currentTxn);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Purpose updated", Toast.LENGTH_SHORT).show();
                            loadTransaction();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showNotesDialog() {
        if (currentTxn == null) return;

        EditText input = new EditText(this);
        input.setHint("Add notes or receipt tags...");
        if (currentTxn.notes != null) input.setText(currentTxn.notes);
        input.setPadding(40, 30, 40, 30);

        new AlertDialog.Builder(this)
                .setTitle("Transaction Notes")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String notes = input.getText().toString().trim();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        currentTxn.notes = notes;
                        LocalTransactionDatabase.getInstance(this).transactionDao().update(currentTxn);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Notes saved", Toast.LENGTH_SHORT).show();
                            loadTransaction();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDetailsDialog() {
        if (currentTxn == null) return;

        View dialogView = LayoutInflater.from(this).inflate(R.layout.activity_confirmation, null);

        EditText etTitle = dialogView.findViewById(R.id.et_title);
        EditText etAmount = dialogView.findViewById(R.id.et_amount);
        Button btnAdd = dialogView.findViewById(R.id.btn_add);
        Button btnIgnore = dialogView.findViewById(R.id.btn_ignore);

        btnAdd.setText("Save Changes");
        btnIgnore.setText("Cancel");

        etTitle.setText(currentTxn.title);
        etAmount.setText(String.valueOf((int) currentTxn.amount));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Edit Title & Amount")
                .setView(dialogView)
                .create();

        btnIgnore.setOnClickListener(v -> dialog.dismiss());

        btnAdd.setOnClickListener(v -> {
            String newTitle = etTitle.getText().toString().trim();
            String newAmountStr = etAmount.getText().toString().trim();

            if (newTitle.isEmpty() || newAmountStr.isEmpty()) {
                Toast.makeText(this, "Title and amount cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            double newAmount = Double.parseDouble(newAmountStr);

            Executors.newSingleThreadExecutor().execute(() -> {
                LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                currentTxn.title = newTitle;
                currentTxn.amount = newAmount;
                currentTxn.userConfirmed = true;
                db.transactionDao().update(currentTxn);

                runOnUiThread(() -> {
                    dialog.dismiss();
                    Toast.makeText(this, "Transaction updated", Toast.LENGTH_SHORT).show();
                    loadTransaction();
                });
            });
        });

        dialog.show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to remove this transaction from your history?")
                .setPositiveButton("Delete", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).transactionDao().deleteById(localId);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Transaction deleted", Toast.LENGTH_SHORT).show();
                            finish();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
