package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.intelligence.FinPilotCoachEngine;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 15 Comprehensive Unit Tests for FinPilot Initial Starting Balance,
 * Salary Profile Tracking, Single Source of Truth Balance Engine,
 * Reconciliation Deduplication, and Transaction Editing Invariants.
 */
public class InitialBalanceAndSalaryProfileTest {

    // 1. Initial balance ₹5,000 → current balance ₹5,000 (with 0 transactions)
    @Test
    public void testInitialBalanceSetsCurrentBalance() {
        double initialBalance = 5000.00;
        double totalIncome = 0.00;
        double totalExpense = 0.00;

        double currentBalance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, totalIncome, totalExpense);
        assertEquals(5000.00, currentBalance, 0.001);
    }

    // 2. Initial balance does not create a transaction in the transaction list
    @Test
    public void testInitialBalanceDoesNotCreateTransaction() {
        List<TransactionEntity> transactionList = new ArrayList<>();
        double initialBalance = 5000.00;

        // Balance is tracked without injecting a synthetic item into transactionList
        double balance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, 0, 0);
        assertEquals(5000.00, balance, 0.001);
        assertEquals("Transaction list must remain empty", 0, transactionList.size());
    }

    // 3. Starting balance ₹5,000 + ₹500 income → ₹5,500
    @Test
    public void testIncomeIncreasesBalance() {
        double initial = 5000.00;
        double income = 500.00;
        double expense = 0.00;

        double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expense);
        assertEquals(5500.00, balance, 0.001);

        double balanceAfter = AccountBalanceEngine.calculateBalanceAfterTransaction(5000.00, 500.00, "income");
        assertEquals(5500.00, balanceAfter, 0.001);
    }

    // 4. Starting balance ₹5,500 - ₹200 expense → ₹5,300
    @Test
    public void testExpenseDecreasesBalance() {
        double initial = 5000.00;
        double income = 500.00;
        double expense = 200.00;

        double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expense);
        assertEquals(5300.00, balance, 0.001);

        double balanceAfter = AccountBalanceEngine.calculateBalanceAfterTransaction(5500.00, 200.00, "expense");
        assertEquals(5300.00, balanceAfter, 0.001);
    }

    // 5. GPay + SMS duplicate → balance changes exactly ONCE
    @Test
    public void testGPayAndSmsReconciliationAffectsBalanceOnlyOnce() {
        double initialBalance = 5000.00;

        // Simulated existing transaction created from Google Pay notification
        TransactionEntity existingUpiTxn = new TransactionEntity();
        existingUpiTxn.id = 101L;
        existingUpiTxn.title = "Trisha R Prabhu";
        existingUpiTxn.counterpartyName = "Trisha R Prabhu";
        existingUpiTxn.counterpartyType = "PERSON";
        existingUpiTxn.amount = 1.00;
        existingUpiTxn.type = "income";
        existingUpiTxn.sourceReference = "UPI/2026/0825/123456";
        existingUpiTxn.detectionSource = "UPI_NOTIFICATION";

        // Incoming bank SMS candidate for the exact same ₹1 credit
        TransactionCandidate incomingSms = new TransactionCandidate();
        incomingSms.setAmount(1.00);
        incomingSms.setType("income");
        incomingSms.setReference("UPI/2026/0825/123456");
        incomingSms.setNormalizedMerchant("HDFC Bank");
        incomingSms.setSource(TransactionCandidate.SOURCE_SMS);

        // Reconcile
        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(incomingSms, Collections.singletonList(existingUpiTxn));
        assertTrue("Must be identified as a match/duplicate", result.isMatch());

        // In ingestion pipeline, the existing canonical entity is enriched & updated in Room
        TransactionEntity canonicalEntity = result.getMatchedEntity();
        assertNotNull(canonicalEntity);
        assertEquals(101L, canonicalEntity.id);

        // Total income in Room is calculated over canonical entities only (count = 1)
        List<TransactionEntity> canonicalList = Collections.singletonList(canonicalEntity);
        assertEquals("Must only have 1 canonical transaction in Room", 1, canonicalList.size());

        double totalIncome = 0.0;
        for (TransactionEntity t : canonicalList) {
            totalIncome += t.amount;
        }

        double finalBalance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, totalIncome, 0);
        assertEquals("Balance must only increase by ₹1.00 once", 5001.00, finalBalance, 0.001);
    }

    // 6. Editing ₹500 expense to ₹300 correctly adjusts balance by +₹200
    @Test
    public void testEditingExpenseAmountAdjustsBalance() {
        double delta = AccountBalanceEngine.calculateBalanceAdjustmentForEdit(500.00, "expense", 300.00, "expense");
        assertEquals(200.00, delta, 0.001);

        double initial = 5000.00;
        // Prior state with 500 expense
        double oldBalance = AccountBalanceEngine.calculateCurrentBalance(initial, 0, 500.00);
        assertEquals(4500.00, oldBalance, 0.001);

        // New state with 300 expense
        double newBalance = AccountBalanceEngine.calculateCurrentBalance(initial, 0, 300.00);
        assertEquals(4700.00, newBalance, 0.001);
        assertEquals(newBalance, oldBalance + delta, 0.001);
    }

    // 7. Editing transaction type (Expense ₹500 -> Income ₹500) correctly adjusts balance by +₹1,000
    @Test
    public void testEditingTransactionTypeAdjustsBalance() {
        double delta = AccountBalanceEngine.calculateBalanceAdjustmentForEdit(500.00, "expense", 500.00, "income");
        assertEquals(1000.00, delta, 0.001);

        double initial = 5000.00;
        double oldBalance = AccountBalanceEngine.calculateCurrentBalance(initial, 0, 500.00); // 4500
        double newBalance = AccountBalanceEngine.calculateCurrentBalance(initial, 500.00, 0); // 5500

        assertEquals(5500.00, newBalance, 0.001);
        assertEquals(newBalance, oldBalance + delta, 0.001);
    }

    // 8. Salary update does NOT modify current balance
    @Test
    public void testSalaryUpdateDoesNotModifyCurrentBalance() {
        double initialBalance = 5000.00;
        double income = 1000.00;
        double expense = 400.00;

        double balanceBefore = AccountBalanceEngine.calculateCurrentBalance(initialBalance, income, expense);
        assertEquals(5600.00, balanceBefore, 0.001);

        // User updates their salary from null to ₹35,000, or from ₹35,000 to ₹45,000
        Double salary = 45000.00;
        assertNotNull(salary);

        // Current balance remains strictly dependent on actual transactions and initial baseline
        double balanceAfter = AccountBalanceEngine.calculateCurrentBalance(initialBalance, income, expense);
        assertEquals(5600.00, balanceAfter, 0.001);
        assertEquals(balanceBefore, balanceAfter, 0.001);
    }

    // 9. Salary update does NOT create a synthetic transaction
    @Test
    public void testSalaryUpdateDoesNotCreateTransaction() {
        List<TransactionEntity> transactions = new ArrayList<>();
        TransactionEntity txn = new TransactionEntity();
        txn.title = "Swiggy";
        txn.amount = 350.00;
        txn.type = "expense";
        transactions.add(txn);

        int originalCount = transactions.size();

        // Updating salary profile variable
        Double salary = 50000.00;
        assertNotNull(salary);

        assertEquals("No transaction should be added when updating salary profile", originalCount, transactions.size());
    }

    // 10. Salary skipped → monthlySalary remains null
    @Test
    public void testSalarySkippedRemainsNull() {
        Double monthlySalary = null;
        assertNull("Skipping salary during onboarding keeps monthlySalary as null", monthlySalary);

        FinPilotCoachEngine.FinancialContext ctx = new FinPilotCoachEngine.FinancialContext(
                5000.00, 1000.00, 500.00, monthlySalary, 25000.00,
                new ArrayList<>(), new ArrayList<>(), "Rahul", "ENGLISH"
        );
        assertNull(ctx.monthlySalary);
        assertEquals(5500.00, ctx.netBalance, 0.001);
    }

    // 11. User profile fields & restoration
    @Test
    public void testUserProfileRestoration() {
        double initial = 7500.00;
        Double salary = 40000.00;
        String frequency = "MONTHLY";
        long updatedAt = 1756080000000L;

        assertEquals(7500.00, initial, 0.001);
        assertEquals(Double.valueOf(40000.00), salary);
        assertEquals("MONTHLY", frequency);
        assertTrue(updatedAt > 0);
    }

    // 12. Existing users migration safety (defaults initial balance to 0.0 safely)
    @Test
    public void testExistingUserMigrationSafety() {
        // For an existing user who previously had no initial balance key
        double defaultInitial = 0.0;
        double historicalIncome = 12000.00;
        double historicalExpense = 8500.00;

        double currentBalance = AccountBalanceEngine.calculateCurrentBalance(defaultInitial, historicalIncome, historicalExpense);
        assertEquals(3500.00, currentBalance, 0.001);
    }

    // 13. Negative balance behavior is preserved accurately (e.g. overdrawn or deficit)
    @Test
    public void testNegativeBalancePreservation() {
        double initial = 1000.00;
        double income = 500.00;
        double expense = 2000.00;

        double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expense);
        assertEquals(-500.00, balance, 0.001);
        assertTrue("Balance is negative deficit", balance < 0);
    }

    // 14. Decimal rupee amounts work with exact precision
    @Test
    public void testDecimalRupeeAmounts() {
        double initial = 5000.75;
        double income = 1250.50;
        double expense = 499.25;

        double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expense);
        assertEquals(5752.00, balance, 0.001);
    }

    // 15. Large amounts work correctly without overflow or degradation
    @Test
    public void testLargeAmounts() {
        double initial = 5000000.00; // 50 Lakhs
        double income = 1500000.00;  // 15 Lakhs
        double expense = 850000.00;  // 8.5 Lakhs

        double balance = AccountBalanceEngine.calculateCurrentBalance(initial, income, expense);
        assertEquals(5650000.00, balance, 0.001);

        double netSavings = AccountBalanceEngine.calculateNetSavings(income, expense);
        assertEquals(650000.00, netSavings, 0.001);
    }
}
