package com.finpilot.app;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.FinancialInsightsEngine;
import com.finpilot.app.util.CurrencyHelper;
import com.finpilot.app.util.IconHelper;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Additional Unit Tests for FinPilot V2 Personal Finance Features.
 */
public class FinanceProductV2Test {

    @Test
    public void testRupeeFormatter_Standard() {
        assertEquals("₹250.00", CurrencyHelper.formatRupee(250.0));
        assertEquals("₹1,500.50", CurrencyHelper.formatRupee(1500.50));
        assertEquals("₹0.00", CurrencyHelper.formatRupee(0.0));
    }

    @Test
    public void testRupeeFormatter_LakhsAndCrores() {
        assertEquals("₹1,25,000.00", CurrencyHelper.formatRupee(125000.0));
        assertEquals("₹10,50,000.75", CurrencyHelper.formatRupee(1050000.75));
    }

    @Test
    public void testCategoryIcons_Food() {
        int icon = IconHelper.getCategoryIconRes("Food & Dining");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Shopping() {
        int icon = IconHelper.getCategoryIconRes("Shopping");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Transport() {
        int icon = IconHelper.getCategoryIconRes("Transportation");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Bills() {
        int icon = IconHelper.getCategoryIconRes("Bills & Utilities");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Salary() {
        int icon = IconHelper.getCategoryIconRes("Salary");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Refund() {
        int icon = IconHelper.getCategoryIconRes("Refund");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_Cashback() {
        int icon = IconHelper.getCategoryIconRes("Cashback");
        assertTrue(icon != 0);
    }

    @Test
    public void testCategoryIcons_FallbackOther() {
        int icon = IconHelper.getCategoryIconRes("UnknownCategory");
        assertTrue(icon != 0);
    }

    @Test
    public void testHealthScoreFactors_ConsistencyWeight() {
        FinancialInsightsEngine.HealthScoreResult res1 =
                FinancialInsightsEngine.calculateHealthScore(50000, 20000, 2);
        FinancialInsightsEngine.HealthScoreResult res2 =
                FinancialInsightsEngine.calculateHealthScore(50000, 20000, 10);

        assertTrue(res2.consistencyScore > res1.consistencyScore);
    }

    @Test
    public void testHealthScoreFactors_SavingsWeight() {
        FinancialInsightsEngine.HealthScoreResult highSave =
                FinancialInsightsEngine.calculateHealthScore(100000, 30000, 5);
        FinancialInsightsEngine.HealthScoreResult lowSave =
                FinancialInsightsEngine.calculateHealthScore(100000, 95000, 5);

        assertTrue(highSave.savingsScore > lowSave.savingsScore);
        assertTrue(highSave.score > lowSave.score);
    }

    @Test
    public void testEmptyTransactionInsights() {
        List<FinancialInsightsEngine.SmartInsight> insights =
                FinancialInsightsEngine.generateSmartInsights(0, 0, new ArrayList<>(), new ArrayList<>(), "playful");

        assertNotNull(insights);
        assertEquals(1, insights.size());
        assertEquals("FinPilot Ready", insights.get(0).title);
    }

    @Test
    public void testSingleCategory100Percent() {
        List<CategoryTotal> totals = new ArrayList<>();
        totals.add(new CategoryTotal("Food & Dining", 5000));

        List<TransactionEntity> list = new ArrayList<>();
        TransactionEntity t = new TransactionEntity();
        t.title = "Restaurant";
        t.amount = 5000;
        t.category = "Food & Dining";
        list.add(t);

        List<FinancialInsightsEngine.SmartInsight> insights =
                FinancialInsightsEngine.generateSmartInsights(10000, 5000, totals, list, "friendly");

        assertNotNull(insights);
        assertTrue(insights.size() >= 2);
    }

    @Test
    public void testBudgetBurnRateRemainingDays() {
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(30000, 15000, 15, 30);

        assertEquals(15, pace.daysRemaining);
        assertEquals(15, pace.daysElapsed);
        assertEquals(1000.0, pace.recommendedDailyRate, 0.01);
    }

    @Test
    public void testAnomalyDetection_MultipleSpikes() {
        List<TransactionEntity> txns = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            TransactionEntity t = new TransactionEntity();
            t.type = "expense";
            t.amount = 100.0;
            txns.add(t);
        }

        TransactionEntity spike1 = new TransactionEntity();
        spike1.type = "expense";
        spike1.amount = 2500.0;
        txns.add(spike1);

        TransactionEntity spike2 = new TransactionEntity();
        spike2.type = "expense";
        spike2.amount = 4000.0;
        txns.add(spike2);

        List<FinancialInsightsEngine.AnomalyItem> anomalies =
                FinancialInsightsEngine.detectSpendingAnomalies(txns);

        assertEquals(2, anomalies.size());
    }

    @Test
    public void testAnomalyDetection_IncomeExcluded() {
        List<TransactionEntity> txns = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            TransactionEntity t = new TransactionEntity();
            t.type = "expense";
            t.amount = 100.0;
            txns.add(t);
        }

        TransactionEntity bigSalary = new TransactionEntity();
        bigSalary.type = "income";
        bigSalary.amount = 150000.0;
        txns.add(bigSalary);

        List<FinancialInsightsEngine.AnomalyItem> anomalies =
                FinancialInsightsEngine.detectSpendingAnomalies(txns);

        assertEquals(0, anomalies.size()); // Income is never flagged as a spending anomaly
    }
}
