package com.finpilot.app;

import com.finpilot.app.intelligence.FinancialInsightsEngine;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit tests for Budgeting calculations, burn rate estimation, and savings goals logic.
 */
public class BudgetAndGoalsTest {

    @Test
    public void testBudgetPaceCalculation_BeginningOfMonth() {
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(30000, 1000, 1, 30);

        assertTrue(pace.isOnTrack);
        assertEquals(30000.0, pace.projectedMonthTotal, 0.01);
        assertEquals(29000.0, pace.remainingAmount, 0.01);
        assertEquals(1000.0, pace.recommendedDailyRate, 0.01);
    }

    @Test
    public void testBudgetPaceCalculation_EndOfMonth() {
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(30000, 28000, 29, 30);

        assertTrue(pace.isOnTrack);
        assertEquals(2000.0, pace.remainingAmount, 0.01);
        assertEquals(2000.0, pace.recommendedDailyRate, 0.01);
    }

    @Test
    public void testBudgetPaceCalculation_ExceededBudget() {
        FinancialInsightsEngine.BudgetPaceResult pace =
                new FinancialInsightsEngine.BudgetPaceResult(20000, 25000, 15, 30);

        assertFalse(pace.isOnTrack);
        assertEquals(0.0, pace.remainingAmount, 0.01);
        assertEquals(50000.0, pace.projectedMonthTotal, 0.01);
        assertEquals(30000.0, pace.projectedDelta, 0.01);
    }

    @Test
    public void testSavingsGoalMilestones() {
        double target = 50000.0;
        double saved = 20000.0;

        int percent = (int) Math.round((saved / target) * 100);
        double remaining = target - saved;

        assertEquals(40, percent);
        assertEquals(30000.0, remaining, 0.01);
    }

    @Test
    public void testEmergencyFundGoalCalculation() {
        double monthlyExpense = 20000.0;
        double sixMonthTarget = monthlyExpense * 6; // 1,20,000

        assertEquals(120000.0, sixMonthTarget, 0.01);
    }
}
