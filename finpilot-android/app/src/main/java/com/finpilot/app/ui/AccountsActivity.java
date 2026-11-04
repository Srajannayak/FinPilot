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
import com.finpilot.app.database.AccountEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.finance.AccountBalanceManager;
import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * AccountsActivity: Multi-Account Management (Bank, Cash, UPI, Credit Cards, Transfers).
 */
public class AccountsActivity extends AppCompatActivity {

    private ImageButton btnBack;
    private TextView tvTotalLiquid, tvCashSummary, tvCcOutstanding, btnTransfer, btnAddAccount;
    private RecyclerView rvAccounts;
    private AccountsAdapter adapter;
    private List<AccountEntity> accountsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_accounts);

        initViews();
        setupListeners();
        loadAccountsData();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_accounts_back);
        tvTotalLiquid = findViewById(R.id.tv_total_liquid_balance);
        tvCashSummary = findViewById(R.id.tv_cash_summary);
        tvCcOutstanding = findViewById(R.id.tv_cc_outstanding_summary);
        btnTransfer = findViewById(R.id.btn_transfer_action);
        btnAddAccount = findViewById(R.id.btn_add_account);
        rvAccounts = findViewById(R.id.rv_accounts);

        rvAccounts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AccountsAdapter();
        rvAccounts.setAdapter(adapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        btnTransfer.setOnClickListener(v -> showTransferDialog());
        btnAddAccount.setOnClickListener(v -> showAddAccountDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAccountsData();
    }

    private void loadAccountsData() {
        Executors.newSingleThreadExecutor().execute(() -> {
            LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
            AccountBalanceManager.initializeDefaultAccountsIfEmpty(this, db);

            List<AccountEntity> list = db.accountDao().getActive();
            double liquid = db.accountDao().getTotalLiquidBalance();
            double cash = db.accountDao().getCashBalance();
            double cc = db.accountDao().getTotalCreditCardOutstanding();

            this.accountsList = (list != null) ? list : new ArrayList<>();

            runOnUiThread(() -> {
                tvTotalLiquid.setText(CurrencyHelper.formatRupee(liquid));
                tvCashSummary.setText(CurrencyHelper.formatRupee(cash));
                tvCcOutstanding.setText(CurrencyHelper.formatRupee(cc));
                adapter.notifyDataSetChanged();
            });
        });
    }

    private void showTransferDialog() {
        if (accountsList.size() < 2) {
            Toast.makeText(this, "You need at least 2 accounts to make a transfer", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_transfer_funds, null);
        Spinner spinnerFrom = dialogView.findViewById(R.id.spinner_transfer_from);
        Spinner spinnerTo = dialogView.findViewById(R.id.spinner_transfer_to);
        EditText etAmount = dialogView.findViewById(R.id.et_transfer_amount);
        EditText etNotes = dialogView.findViewById(R.id.et_transfer_notes);

        List<String> names = new ArrayList<>();
        for (AccountEntity a : accountsList) {
            names.add(a.iconEmoji + " " + a.name + " (" + CurrencyHelper.formatRupee(a.currentBalance) + ")");
        }

        ArrayAdapter<String> adapterFrom = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        ArrayAdapter<String> adapterTo = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        spinnerFrom.setAdapter(adapterFrom);
        spinnerTo.setAdapter(adapterTo);
        if (names.size() > 1) {
            spinnerTo.setSelection(1);
        }

        new AlertDialog.Builder(this)
                .setTitle("Transfer Funds")
                .setView(dialogView)
                .setPositiveButton("Transfer", (d, w) -> {
                    int fromIdx = spinnerFrom.getSelectedItemPosition();
                    int toIdx = spinnerTo.getSelectedItemPosition();

                    if (fromIdx == toIdx) {
                        Toast.makeText(this, "Source and destination accounts must be different", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String amtStr = etAmount.getText().toString().trim();
                    if (TextUtils.isEmpty(amtStr)) {
                        Toast.makeText(this, "Amount is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    double amount;
                    try {
                        amount = Double.parseDouble(amtStr);
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    long fromId = accountsList.get(fromIdx).id;
                    long toId = accountsList.get(toIdx).id;
                    String notes = etNotes.getText().toString().trim();

                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(this);
                        boolean success = AccountBalanceManager.executeTransfer(db, fromId, toId, amount, notes);
                        runOnUiThread(() -> {
                            if (success) {
                                Toast.makeText(this, "Transfer of " + CurrencyHelper.formatRupee(amount) + " complete! ↔️", Toast.LENGTH_SHORT).show();
                                loadAccountsData();
                            } else {
                                Toast.makeText(this, "Transfer failed", Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddAccountDialog() {
        EditText inputName = new EditText(this);
        inputName.setHint("Account Name (e.g. ICICI Bank, Amazon Pay CC)");
        inputName.setPadding(40, 30, 40, 30);

        String[] types = {"BANK", "CASH", "CREDIT_CARD", "SAVINGS", "UPI", "WALLET"};
        new AlertDialog.Builder(this)
                .setTitle("Create Financial Account")
                .setSingleChoiceItems(types, 0, null)
                .setView(inputName)
                .setPositiveButton("Create", (d, w) -> {
                    String name = inputName.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, "Account name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int selectedPos = ((AlertDialog) d).getListView().getCheckedItemPosition();
                    String selectedType = types[Math.max(0, selectedPos)];

                    AccountEntity acc = new AccountEntity(name, selectedType, 0.0, AccountEntity.getDefaultEmoji(selectedType), "#10B981");
                    Executors.newSingleThreadExecutor().execute(() -> {
                        LocalTransactionDatabase.getInstance(this).accountDao().insert(acc);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Account added!", Toast.LENGTH_SHORT).show();
                            loadAccountsData();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private class AccountsAdapter extends RecyclerView.Adapter<AccountsAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_account, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            AccountEntity acc = accountsList.get(position);
            holder.tvEmoji.setText(acc.iconEmoji);
            holder.tvName.setText(acc.name);

            boolean isCreditCard = "CREDIT_CARD".equalsIgnoreCase(acc.type);
            holder.tvSubtext.setText(isCreditCard ? "Credit Card • Due: " + (acc.dueDate != null ? acc.dueDate : "N/A") : acc.type + " Account");
            holder.tvBalance.setText(CurrencyHelper.formatRupee(acc.currentBalance));
            holder.tvBalance.setTextColor(getColor(isCreditCard && acc.currentBalance > 0 ? R.color.expense_color : R.color.primary_dark));
            holder.tvExtra.setText(isCreditCard ? "Limit: " + CurrencyHelper.formatRupee(acc.creditLimit) : "Active");
        }

        @Override
        public int getItemCount() {
            return accountsList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvEmoji, tvName, tvSubtext, tvBalance, tvExtra;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvEmoji = itemView.findViewById(R.id.tv_acc_emoji);
                tvName = itemView.findViewById(R.id.tv_acc_name);
                tvSubtext = itemView.findViewById(R.id.tv_acc_subtext);
                tvBalance = itemView.findViewById(R.id.tv_acc_balance);
                tvExtra = itemView.findViewById(R.id.tv_acc_extra_info);
            }
        }
    }
}
