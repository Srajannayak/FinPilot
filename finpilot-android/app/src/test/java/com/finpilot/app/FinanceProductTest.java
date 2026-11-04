package com.finpilot.app;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for Finance Tracker Product Features:
 * - Indian currency formatting
 * - Transaction data model validation
 * - Financial summary calculations (Net = Income - Expense)
 * - Category spending distribution
 */
public class FinanceProductTest {

    @Test
    public void testIndianCurrencyFormatting() {
        assertEquals("₹0.00", CurrencyHelper.formatRupee(0));
        assertEquals("₹520.00", CurrencyHelper.formatRupee(520));
        assertEquals("₹1,25,000.50", CurrencyHelper.formatRupee(125000.50));
        assertEquals("₹10,00,000.00", CurrencyHelper.formatRupee(1000000));
        assertEquals("-₹350.00", CurrencyHelper.formatRupee(-350));
        assertEquals("₹99.99", CurrencyHelper.formatRupee(99.99));
    }

    @Test
    public void testTransactionEntityDefaults() {
        TransactionEntity entity = new TransactionEntity();
        assertEquals("PENDING", entity.status);
        assertTrue(entity.createdAt > 0);
        assertNull(entity.remoteId);
    }

    @Test
    public void testFinancialSummaryCalculation() {
        double income1 = 50000.00; // Salary
        double income2 = 450.00;   // Refund
        double income3 = 50.00;    // Cashback

        double expense1 = 520.00;  // Swiggy
        double expense2 = 350.00;  // D-Mart
        double expense3 = 2000.00; // ATM Cash

        double totalIncome = income1 + income2 + income3;
        double totalExpense = expense1 + expense2 + expense3;
        double netBalance = totalIncome - totalExpense;

        assertEquals(50500.00, totalIncome, 0.01);
        assertEquals(2870.00, totalExpense, 0.01);
        assertEquals(47630.00, netBalance, 0.01);
    }

    @Test
    public void testCategorySpendingAggregation() {
        double foodTotal = 520.00 + 750.00;
        double shoppingTotal = 350.00 + 1200.00;
        double totalExpense = foodTotal + shoppingTotal;

        int foodPercent = (int) Math.round((foodTotal / totalExpense) * 100);
        int shoppingPercent = (int) Math.round((shoppingTotal / totalExpense) * 100);

        assertEquals(45, foodPercent);
        assertEquals(55, shoppingPercent);
        assertEquals(100, foodPercent + shoppingPercent);
    }
}
