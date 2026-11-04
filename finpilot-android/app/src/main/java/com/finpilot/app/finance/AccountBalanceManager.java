package com.finpilot.app.finance;

import android.content.Context;
import android.util.Log;

import com.finpilot.app.database.AccountDao;
import com.finpilot.app.database.AccountEntity;
import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.Direction;
import com.finpilot.app.intelligence.TransactionEventType;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * AccountBalanceManager: Handles multi-account synchronization, cash wallet tracking,
 * credit card limits, and transfer executions with zero income/expense ledger inflation.
 */
public class AccountBalanceManager {

    private static final String TAG = "FinPilot_AccBalance";

    /**
     * Initializes default accounts (Primary Bank, Cash in Hand, Credit Card) if none exist.
     */
    public static void initializeDefaultAccountsIfEmpty(Context context, LocalTransactionDatabase db) {
        if (db == null) return;
        AccountDao dao = db.accountDao();
        if (dao.count() == 0) {
            AccountEntity bank = new AccountEntity("Primary Bank A/c", "BANK", 25000.0, "🏦", "#10B981");
            AccountEntity cash = new AccountEntity("Cash in Hand", "CASH", 3000.0, "💵", "#F59E0B");
            AccountEntity cc = new AccountEntity("Credit Card", "CREDIT_CARD", 0.0, "💳", "#3B82F6");
            cc.creditLimit = 75000.0;
            cc.statementDate = "15th";
            cc.dueDate = "05th";

            dao.insert(bank);
            dao.insert(cash);
            dao.insert(cc);
            Log.d(TAG, "Seeded default Bank, Cash, and Credit Card accounts.");
        }
    }

    /**
     * Executes a transfer between two user accounts without inflating income or expense totals.
     */
    public static boolean executeTransfer(LocalTransactionDatabase db, long fromAccountId, long toAccountId, double amount, String notes) {
        if (db == null || amount <= 0 || fromAccountId == toAccountId) return false;

        AccountEntity from = db.accountDao().getById(fromAccountId);
        AccountEntity to = db.accountDao().getById(toAccountId);
        if (from == null || to == null) return false;

        // Deduct from source
        from.currentBalance -= amount;
        from.updatedAt = System.currentTimeMillis();
        db.accountDao().update(from);

        // Add to destination (or reduce CC balance if paying credit card)
        if ("CREDIT_CARD".equalsIgnoreCase(to.type)) {
            to.currentBalance = Math.max(0.0, to.currentBalance - amount);
        } else {
            to.currentBalance += amount;
        }
        to.updatedAt = System.currentTimeMillis();
        db.accountDao().update(to);

        // Record a single canonical TRANSFER transaction
        String todayIso = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        TransactionEntity tx = new TransactionEntity();
        tx.title = "Transfer: " + from.name + " ➔ " + to.name;
        tx.amount = amount;
        tx.type = "transfer";
        tx.category = "Transfer";
        tx.eventType = TransactionEventType.TRANSFER.name();
        tx.paymentStatus = "COMPLETED";
        tx.date = todayIso;
        tx.accountId = from.id;
        tx.toAccountId = to.id;
        tx.notes = (notes != null && !notes.isEmpty()) ? notes : "Internal account transfer";
        tx.confidence = 100;
        tx.userConfirmed = true;

        db.transactionDao().insert(tx);
        Log.d(TAG, "Executed transfer of ₹" + amount + " from " + from.name + " to " + to.name);
        return true;
    }

    /**
     * Updates account balance when a transaction is recorded.
     */
    public static void applyTransactionToAccount(LocalTransactionDatabase db, TransactionEntity tx) {
        if (db == null || tx == null || tx.accountId == null) return;

        AccountEntity acc = db.accountDao().getById(tx.accountId);
        if (acc == null) return;

        TransactionEventType eventType = TransactionEventType.fromString(tx.eventType);
        if (eventType == TransactionEventType.TRANSFER) {
            // Already handled via executeTransfer
            return;
        }

        if ("income".equalsIgnoreCase(tx.type) || eventType == TransactionEventType.INCOME) {
            acc.currentBalance += tx.amount;
        } else if ("expense".equalsIgnoreCase(tx.type) || eventType.isPureExpense() || eventType.isSavingsOrInvestment()) {
            if ("CREDIT_CARD".equalsIgnoreCase(acc.type)) {
                acc.currentBalance += tx.amount; // Increases outstanding liability
            } else {
                acc.currentBalance -= tx.amount;
            }
        }
        acc.updatedAt = System.currentTimeMillis();
        db.accountDao().update(acc);
    }
}
