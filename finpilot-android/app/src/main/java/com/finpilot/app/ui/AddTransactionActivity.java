package com.finpilot.app.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.finpilot.app.R;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.sync.SyncManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Allows users to manually add an expense or income transaction offline.
 */
public class AddTransactionActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private RadioGroup rgType;
    private RadioButton rbExpense, rbIncome;
    private TextView tvAmountSymbol;
    private EditText etAmount, etTitle, etDate, etReference;
    private Spinner spinnerCategory;
    private Button btnSave;

    private static final String[] CATEGORIES = {
            "Food & Dining",
            "Shopping",
            "Transport",
            "Bills & Utilities",
            "Salary",
            "Refund",
            "Cashback",
            "Entertainment",
            "Healthcare",
            "Education",
            "Investment",
            "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        btnBack         = findViewById(R.id.btn_add_back);
        rgType          = findViewById(R.id.rg_txn_type);
        rbExpense       = findViewById(R.id.rb_type_expense);
        rbIncome        = findViewById(R.id.rb_type_income);
        tvAmountSymbol  = findViewById(R.id.tv_amount_symbol);
        etAmount        = findViewById(R.id.et_txn_amount);
        etTitle         = findViewById(R.id.et_txn_title);
        etDate          = findViewById(R.id.et_txn_date);
        etReference     = findViewById(R.id.et_txn_reference);
        spinnerCategory = findViewById(R.id.spinner_txn_category);
        btnSave         = findViewById(R.id.btn_save_transaction);

        btnBack.setOnClickListener(v -> finish());

        // Category Spinner setup
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        // Default Date to Today
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        etDate.setText(today);
        etDate.setOnClickListener(v -> showDatePicker());

        // Type Radio Group Toggle styling
        rgType.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isIncome = (checkedId == R.id.rb_type_income);
            if (isIncome) {
                rbIncome.setBackgroundResource(R.drawable.bg_badge_income);
                rbExpense.setBackground(null);
                tvAmountSymbol.setTextColor(ContextCompat.getColor(this, R.color.income_color));
                // Auto switch default category for income
                spinnerCategory.setSelection(4); // Salary
            } else {
                rbExpense.setBackgroundResource(R.drawable.bg_badge_expense);
                rbIncome.setBackground(null);
                tvAmountSymbol.setTextColor(ContextCompat.getColor(this, R.color.expense_color));
                spinnerCategory.setSelection(0); // Food & Dining
            }
        });

        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            etDate.setText(formatted);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveTransaction() {
        String amountStr = etAmount.getText().toString().trim();
        String title     = etTitle.getText().toString().trim();
        String date      = etDate.getText().toString().trim();
        String ref       = etReference.getText().toString().trim();
        String category  = (String) spinnerCategory.getSelectedItem();
        String type      = (rgType.getCheckedRadioButtonId() == R.id.rb_type_income) ? "income" : "expense";

        if (TextUtils.isEmpty(amountStr)) {
            etAmount.setError("Amount required");
            etAmount.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError("Must be greater than 0");
                return;
            }
        } catch (Exception e) {
            etAmount.setError("Invalid number");
            return;
        }

        if (TextUtils.isEmpty(title)) {
            title = category;
        }

        if (TextUtils.isEmpty(date)) {
            date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        }

        TransactionEntity entity = new TransactionEntity();
        entity.type            = type;
        entity.title           = title;
        entity.amount          = amount;
        entity.category        = category;
        entity.date            = date;
        entity.source          = "manual";
        entity.sourceReference = ref.isEmpty() ? ("MANUAL-" + System.currentTimeMillis()) : ref;
        entity.status          = "PENDING";
        entity.confidence      = 100;
        entity.createdAt       = System.currentTimeMillis();

        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            db.transactionDao().insert(entity);

            // Trigger optional background sync
            SyncManager.schedulePendingSync(this);

            runOnUiThread(() -> {
                Toast.makeText(this, "Transaction saved offline ✓", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
