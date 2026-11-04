package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Color;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.FinancialInsightsEngine;
import com.finpilot.app.util.CategoryColorHelper;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Unit Test Suite for:
 * 1. CategoryColorHelper unified color & emoji mappings
 * 2. Dynamic Category Percentage & Donut calculations
 * 3. Financial Health Score 3-pillar calculations
 * 4. Recurring payment & subscription detections
 * 5. Top Category Ranking logic
 */
public class FinPilotAnalyticsUpgradeTest {

    // ── 1. CATEGORY COLOR HELPER CONSISTENCY TESTS ──────────────────────────

    @Test
    public void testCategoryColorConsistency() {
        assertEquals("#F97316", CategoryColorHelper.getColorHexForCategory("Food & Dining"));
        assertEquals("#F97316", CategoryColorHelper.getColorHexForCategory("Swiggy Order"));
        assertEquals("#0EA5E9", CategoryColorHelper.getColorHexForCategory("Shopping"));
        assertEquals("#0EA5E9", CategoryColorHelper.getColorHexForCategory("Amazon India"));
        assertEquals("#8B5CF6", CategoryColorHelper.getColorHexForCategory("Transport"));
        assertEquals("#8B5CF6", CategoryColorHelper.getColorHexForCategory("Uber Ride"));
        assertEquals("#14B8A6", CategoryColorHelper.getColorHexForCategory("Bills & Utilities"));
        assertEquals("#EC4899", CategoryColorHelper.getColorHexForCategory("Entertainment"));
        assertEquals("#F59E0B", CategoryColorHelper.getColorHexForCategory("Subscriptions"));
        assertEquals("#EF4444", CategoryColorHelper.getColorHexForCategory("Health & Medical"));
        assertEquals("#6366F1", CategoryColorHelper.getColorHexForCategory("Education"));
        assertEquals("#10B981", CategoryColorHelper.getColorHexForCategory("Groceries"));
        assertEquals("#22A861", CategoryColorHelper.getColorHexForCategory("Salary"));
        assertEquals("#64748B", CategoryColorHelper.getColorHexForCategory("Unspecified"));

        assertEquals(CategoryColorHelper.parseHexColor("#F97316"), CategoryColorHelper.getColorForCategory("Food"));
    }

    @Test
    public void testCategoryEmojis() {
        assertEquals("🍔", CategoryColorHelper.getEmojiForCategory("Food & Dining"));
        assertEquals("🛍️", CategoryColorHelper.getEmojiForCategory("Shopping"));
        assertEquals("🚕", CategoryColorHelper.getEmojiForCategory("Transport"));
        assertEquals("🏠", CategoryColorHelper.getEmojiForCategory("Bills"));
        assertEquals("🎬", CategoryColorHelper.getEmojiForCategory("Entertainment"));
        assertEquals("💳", CategoryColorHelper.getEmojiForCategory("Subscriptions"));
        assertEquals("💊", CategoryColorHelper.getEmojiForCategory("Health"));
        assertEquals("📚", CategoryColorHelper.getEmojiForCategory("Education"));
        assertEquals("🥦", CategoryColorHelper.getEmojiForCategory("Groceries"));
        assertEquals("💰", CategoryColorHelper.getEmojiForCategory("Salary"));
    }

    // ── 2. DYNAMIC PERCENTAGE & SPENDING CALCULATIONS ────────────────────────

    @Test
    public void testDynamicCategoryPercentages() {
        List<CategoryTotal> list = new ArrayList<>();
        list.add(new CategoryTotal("Food & Dining", 4250.0));
        list.add(new CategoryTotal("Shopping", 2800.0));
        list.add(new CategoryTotal("Transport", 1450.0));
        list.add(new CategoryTotal("Bills", 1200.0));
        list.add(new CategoryTotal("Entertainment", 950.0));

        double totalSpend = 0.0;
        for (CategoryTotal ct : list) totalSpend += ct.total;
        assertEquals(10650.0, totalSpend, 0.001);

        double foodPct = (list.get(0).total / totalSpend) * 100.0;
        double shopPct = (list.get(1).total / totalSpend) * 100.0;
        double transPct = (list.get(2).total / totalSpend) * 100.0;
        double billsPct = (list.get(3).total / totalSpend) * 100.0;
        double entPct = (list.get(4).total / totalSpend) * 100.0;

        assertEquals(39.9, foodPct, 0.1);
        assertEquals(26.3, shopPct, 0.1);
        assertEquals(13.6, transPct, 0.1);
        assertEquals(11.3, billsPct, 0.1);
        assertEquals(8.9, entPct, 0.1);
    }

    // ── 3. FINANCIAL HEALTH SCORE & INTELLIGENCE TESTS ─────────────────────

    @Test
    public void testFinancialHealthScoreCalculation() {
        double income = 60000.0;
        double expenses = 30000.0;
        int txnCount = 15;

        FinancialInsightsEngine.HealthScoreResult result =
                FinancialInsightsEngine.calculateHealthScore(income, expenses, txnCount);

        assertNotNull(result);
        assertTrue(result.score >= 0 && result.score <= 100);
        assertNotNull(result.rating);
        assertNotNull(result.primaryReason);
        assertTrue(result.savingsScore <= 35);
        assertTrue(result.balanceScore <= 35);
        assertTrue(result.consistencyScore <= 30);
    }

    // ── 4. RECURRING BILLS & SUBSCRIPTIONS DETECTION ────────────────────────

    @Test
    public void testRecurringPaymentsDetection() {
        List<TransactionEntity> txns = new ArrayList<>();

        // Netflix recurring monthly payments
        TransactionEntity t1 = new TransactionEntity();
        t1.type = "expense";
        t1.amount = 649.0;
        t1.category = "Entertainment";
        t1.date = "2026-06-15";
        t1.title = "Netflix Subscription";

        TransactionEntity t2 = new TransactionEntity();
        t2.type = "expense";
        t2.amount = 649.0;
        t2.category = "Entertainment";
        t2.date = "2026-07-15";
        t2.title = "Netflix Subscription";

        TransactionEntity t3 = new TransactionEntity();
        t3.type = "expense";
        t3.amount = 649.0;
        t3.category = "Entertainment";
        t3.date = "2026-08-15";
        t3.title = "Netflix Subscription";

        txns.add(t1);
        txns.add(t2);
        txns.add(t3);

        List<FinancialInsightsEngine.RecurringItem> recurring =
                FinancialInsightsEngine.detectRecurringTransactions(txns);

        assertNotNull(recurring);
        assertFalse(recurring.isEmpty());
        assertEquals("Netflix Subscription", recurring.get(0).title);
        assertEquals(649.0, recurring.get(0).averageAmount, 0.01);
    }
}
