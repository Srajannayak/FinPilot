package com.finpilot.app;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.FinancialInsightsEngine;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit tests for FinPilot V2 Financial Insights, Health Score, Anomaly & Recurring Engines.
 */
public class FinancialInsightsTest {

    @Test
    public void testHealthScoreCalculation_HighSavings() {
        // High savings: Income 50,000, Expense 15,000 (70% saved)
        FinancialInsightsEngine.HealthScoreResult res =
                FinancialInsightsEngine.calculateHealthScore(50000, 15000, 10);

        assertTrue(res.score >= 80);
        assertEquals("Excellent", res.rating);
        assertTrue(res.savingsScore >= 30);
    }

    @Test
    public void testHealthScoreCalculation_Deficit() {
        // Deficit: Income 10,000, Expense 18,000 (negative cashflow)
        FinancialInsightsEngine.HealthScoreResult res =
                FinancialInsightsEngine.calculateHealthScore(10000, 18000, 5);

        assertTrue(res.score <= 50);
        assertEquals("Needs Attention", res.rating);
    }

    @Test
    public void testHealthScoreCalculation_ZeroTransactions() {
        FinancialInsightsEngine.HealthScoreResult res =
                FinancialInsightsEngine.calculateHealthScore(0, 0, 0);

        assertEquals(75, res.score);
        assertEquals("Neutral", res.rating);
    }

    @Test
    public void testSmartCopilotInsights_FoodThreshold() {
        List<CategoryTotal> catTotals = new ArrayList<>();
        catTotals.add(new CategoryTotal("Food & Dining", 3500));
        catTotals.add(new CategoryTotal("Shopping", 1000));

        List<TransactionEntity> txns = new ArrayList<>();
        TransactionEntity t1 = new TransactionEntity();
        t1.amount = 3500;
        t1.category = "Food & Dining";
        txns.add(t1);

        // 3500 out of 4500 is ~77% (Food > 30% alert should trigger)
        List<FinancialInsightsEngine.SmartInsight> insights =
                FinancialInsightsEngine.generateSmartInsights(10000, 4500, catTotals, txns, "playful");

        assertNotNull(insights);
        assertFalse(insights.isEmpty());

        boolean hasFoodAlert = false;
        for (FinancialInsightsEngine.SmartInsight item : insights) {
            if (item.title.contains("Food")) {
                hasFoodAlert = true;
                assertTrue(item.message.contains("Food") || item.message.contains("food") || item.message.contains("salad"));
            }
        }
        assertTrue(hasFoodAlert);
    }

    @Test
    public void testSmartCopilotInsights_CalmPersonality() {
        List<CategoryTotal> catTotals = new ArrayList<>();
        catTotals.add(new CategoryTotal("Food & Dining", 4000));

        List<TransactionEntity> txns = new ArrayList<>();
        TransactionEntity t1 = new TransactionEntity();
        t1.amount = 4000;
        t1.category = "Food & Dining";
        txns.add(t1);

        List<FinancialInsightsEngine.SmartInsight> insights =
                FinancialInsightsEngine.generateSmartInsights(10000, 4000, catTotals, txns, "calm");

        assertNotNull(insights);
        assertFalse(insights.isEmpty());
        assertFalse(insights.get(0).message.contains("salad")); // Calm mode does not use food humor
    }

    @Test
    public void testRecurringPaymentDetection() {
        List<TransactionEntity> txns = new ArrayList<>();

        TransactionEntity t1 = new TransactionEntity();
        t1.title = "Netflix";
        t1.category = "Entertainment";
        t1.amount = 649.0;
        txns.add(t1);

        TransactionEntity t2 = new TransactionEntity();
        t2.title = "Netflix";
        t2.category = "Entertainment";
        t2.amount = 649.0;
        txns.add(t2);

        TransactionEntity t3 = new TransactionEntity();
        t3.title = "Swiggy";
        t3.category = "Food & Dining";
        t3.amount = 220.0;
        txns.add(t3);

        List<FinancialInsightsEngine.RecurringItem> recurring =
                FinancialInsightsEngine.detectRecurringTransactions(txns);

        assertNotNull(recurring);
        assertEquals(1, recurring.size());
        assertEquals("Netflix", recurring.get(0).title);
        assertEquals(649.0, recurring.get(0).averageAmount, 0.01);
        assertEquals(2, recurring.get(0).frequency);
        assertEquals(649.0 * 12, recurring.get(0).annualizedCost, 0.01);
    }

    @Test
    public void testSpendingAnomalyDetection() {
        List<TransactionEntity> txns = new ArrayList<>();

        // 4 small expenses around ~200
        for (int i = 0; i < 4; i++) {
            TransactionEntity t = new TransactionEntity();
            t.title = "Coffee";
            t.type = "expense";
            t.amount = 200.0;
            txns.add(t);
        }

        // 1 big spike expense
        TransactionEntity spike = new TransactionEntity();
        spike.title = "Electronics Store";
        spike.type = "expense";
        spike.amount = 6500.0;
        txns.add(spike);

        List<FinancialInsightsEngine.AnomalyItem> anomalies =
                FinancialInsightsEngine.detectSpendingAnomalies(txns);

        assertNotNull(anomalies);
        assertEquals(1, anomalies.size());
        assertEquals("Electronics Store", anomalies.get(0).transaction.title);
        assertTrue(anomalies.get(0).deviationFactor >= 2.5);
    }

    @Test
    public void testBudgetPaceCalculation_OnTrack() {
        // Day 10 of 30, spent 5000 out of 25000 budget
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(25000, 5000, 10, 30);

        assertTrue(pace.isOnTrack);
        assertEquals(500.0, pace.dailyAverageBurn, 0.01);
        assertEquals(15000.0, pace.projectedMonthTotal, 0.01);
        assertEquals(20000.0, pace.remainingAmount, 0.01);
        assertEquals(1000.0, pace.recommendedDailyRate, 0.01);
    }

    @Test
    public void testBudgetPaceCalculation_OverBudgetPace() {
        // Day 10 of 30, spent 15000 out of 25000 budget (burning 1500/day -> projected 45000)
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(25000, 15000, 10, 30);

        assertFalse(pace.isOnTrack);
        assertEquals(1500.0, pace.dailyAverageBurn, 0.01);
        assertEquals(45000.0, pace.projectedMonthTotal, 0.01);
        assertEquals(20000.0, pace.projectedDelta, 0.01); // 20k over budget
    }
}
