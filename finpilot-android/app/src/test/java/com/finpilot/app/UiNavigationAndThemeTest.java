package com.finpilot.app;

import com.finpilot.app.intelligence.FinancialInsightsEngine;
import com.finpilot.app.util.CurrencyHelper;
import com.finpilot.app.util.IconHelper;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * UI, Navigation, Calculations, and Design System Unit Tests.
 */
public class UiNavigationAndThemeTest {

    @Test
    public void testCurrencyHelperFormatting() {
        assertEquals("₹0.00", CurrencyHelper.formatRupee(0.0));
        assertEquals("₹220.00", CurrencyHelper.formatRupee(220.0));
        assertEquals("₹1,250.50", CurrencyHelper.formatRupee(1250.5));
    }

    @Test
    public void testCategoryIconMapping() {
        assertEquals(R.drawable.ic_cat_food, IconHelper.getCategoryIconRes("Food & Dining"));
        assertEquals(R.drawable.ic_cat_shopping, IconHelper.getCategoryIconRes("Shopping"));
        assertEquals(R.drawable.ic_cat_transport, IconHelper.getCategoryIconRes("Transport"));
        assertEquals(R.drawable.ic_cat_bills, IconHelper.getCategoryIconRes("Bills & Utilities"));
        assertEquals(R.drawable.ic_cat_salary, IconHelper.getCategoryIconRes("Salary"));
        assertEquals(R.drawable.ic_cat_refund, IconHelper.getCategoryIconRes("Refund"));
        assertEquals(R.drawable.ic_cat_cashback, IconHelper.getCategoryIconRes("Cashback"));
        assertEquals(R.drawable.ic_cat_other, IconHelper.getCategoryIconRes("Unknown Category"));
    }

    @Test
    public void testFinancialHealthScoreCalculation() {
        // High savings rate, positive balance, consistent count
        FinancialInsightsEngine.HealthScoreResult strong =
                FinancialInsightsEngine.calculateHealthScore(50000.0, 15000.0, 20);
        assertTrue(strong.score >= 80);
        assertEquals("Excellent", strong.rating);

        // Heavy spending exceeding income
        FinancialInsightsEngine.HealthScoreResult weak =
                FinancialInsightsEngine.calculateHealthScore(20000.0, 35000.0, 10);
        assertTrue(weak.score < 50);
        assertEquals("Needs Attention", weak.rating);
    }

    @Test
    public void testBudgetPaceCalculation() {
        // ₹10,000 spent out of ₹30,000 budget with 15 days remaining
        FinancialInsightsEngine.BudgetPaceResult pace =
                FinancialInsightsEngine.calculateBudgetPace(30000.0, 10000.0);
        assertNotNull(pace);
        assertTrue(pace.recommendedDailyRate > 0);
    }

    @Test
    public void testSmartInsightsGeneration() {
        List<FinancialInsightsEngine.SmartInsight> insights =
                FinancialInsightsEngine.generateSmartInsights(45000.0, 18000.0, new ArrayList<>(), new ArrayList<>(), "playful");
        assertNotNull(insights);
        assertFalse(insights.isEmpty());
        assertNotNull(insights.get(0).message);
    }
}
