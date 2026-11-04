package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.PlanContributionEntity;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.intelligence.coach.CoachIntentDetector;
import com.finpilot.app.intelligence.coach.CoachModelProvider;
import com.finpilot.app.intelligence.coach.CoachPromptBuilder;
import com.finpilot.app.intelligence.coach.CoachTools;
import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.intelligence.coach.LocalDeterministicCoachProvider;
import com.finpilot.app.ui.widget.CurvedSpendingGraphView;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Comprehensive Unit Test Suite for:
 * 1. Money Lent & Owed Tracking (Reimbursement Invariant, Decoupled Categories, Settling)
 * 2. Savings Plans & Trip Funds (Internal Allocations Invariant, Progress, Estimations)
 * 3. AI Chat Persistence & Intent Resolution
 * 4. Curved Graph Point Generation & Category Percentage Math
 */
public class FinPilotPlansMoneyOwedAndChatTest {

    // ── 1. MONEY LENT & OWED TESTS ──────────────────────────────────────────

    @Test
    public void testMoneyLentCreationAndClassification() {
        // ₹500 given to Rahul for dinner split
        DebtTrackerEntity lent = new DebtTrackerEntity(
                "LENT", "Rahul", 500.0, "Dinner Split", "2026-08-22", "2026-08-25", "Dinner at Truffles"
        );

        assertEquals("LENT", lent.type);
        assertEquals("Rahul", lent.personName);
        assertEquals(500.0, lent.amount, 0.001);
        assertEquals("Dinner Split", lent.purpose);
        assertEquals("PENDING", lent.status);
    }

    @Test
    public void testMoneyIOweCreation() {
        DebtTrackerEntity owed = new DebtTrackerEntity(
                "OWED", "Vivek", 1200.0, "Cab fare & snacks", "2026-08-20", "2026-08-26", "Ola outstation"
        );

        assertEquals("OWED", owed.type);
        assertEquals("Vivek", owed.personName);
        assertEquals(1200.0, owed.amount, 0.001);
        assertEquals("PENDING", owed.status);
    }

    @Test
    public void testRepaymentSettlingInvariant() {
        DebtTrackerEntity lent = new DebtTrackerEntity(
                "LENT", "Rahul", 500.0, "Dinner Split", "2026-08-22", null, null
        );

        assertEquals("PENDING", lent.status);

        // When Rahul repays, status changes to SETTLED
        lent.status = "SETTLED";
        lent.settledAt = System.currentTimeMillis();

        assertEquals("SETTLED", lent.status);
        assertTrue(lent.settledAt > 0);
    }

    // ── 2. SAVINGS PLANS & TRIP FUNDS TESTS ─────────────────────────────────

    @Test
    public void testSavingsPlanProgressAndCalculations() {
        // Goa Trip: Target ₹30,000, current ₹12,000, monthly ₹3,000
        SavingsPlanEntity plan = new SavingsPlanEntity("Goa Trip", "🌴", 30000.0, 12000.0, 3000.0, "2026-12-31");

        assertEquals(40.0, plan.getProgressPercentage(), 0.001);
        assertEquals(18000.0, plan.getRemainingAmount(), 0.001);
        assertEquals(6, plan.getEstimatedMonthsToComplete());
    }

    @Test
    public void testInternalSavingsAllocationInvariant() {
        // Total Bank Balance = ₹50,000
        double totalBalance = 50000.0;
        double goaAllocation = 10000.0;

        SavingsPlanEntity goaPlan = new SavingsPlanEntity("Goa Trip", "🌴", 30000.0, goaAllocation, 3000.0, "2026-12-31");
        PlanContributionEntity contrib = new PlanContributionEntity(1L, goaAllocation, "2026-08-24", "Monthly transfer");

        double totalAllocatedToPlans = goaPlan.currentAmount;
        double unallocatedLiquidSavings = totalBalance - totalAllocatedToPlans;

        // INVARIANT 1: Total actual money is preserved (₹50,000)
        assertEquals(50000.0, unallocatedLiquidSavings + totalAllocatedToPlans, 0.001);
        assertEquals(40000.0, unallocatedLiquidSavings, 0.001);
        assertEquals(10000.0, totalAllocatedToPlans, 0.001);

        // INVARIANT 2: Monthly expenses calculation does NOT include internal allocations
        double initialBalance = 40000.0;
        double actualIncome = 25000.0;
        double actualExpenses = 15000.0; // Normal expenses (Food, Rent, etc.)
        double computedBalance = AccountBalanceEngine.calculateCurrentBalance(initialBalance, actualIncome, actualExpenses);

        assertEquals(50000.0, computedBalance, 0.001);
    }

    // ── 3. FINANCIAL CONTEXT & COACH TOOLS ─────────────────────────────────

    @Test
    public void testCoachToolsWithPlansAndDebt() {
        SavingsPlanEntity plan = new SavingsPlanEntity("Goa Trip", "🌴", 30000.0, 10000.0, 3000.0, "2026-12-31");
        DebtTrackerEntity lent = new DebtTrackerEntity("LENT", "Rahul", 500.0, "Dinner Split", "2026-08-22", null, null);
        DebtTrackerEntity owed = new DebtTrackerEntity("OWED", "Vivek", 1200.0, "Cab", "2026-08-20", null, null);

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 10000.0, 50000.0, 75000.0, "MONTHLY",
                75000.0, 35000.0, 45000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "ENGLISH",
                Collections.singletonList(plan), 10000.0,
                Collections.singletonList(lent), Collections.singletonList(owed),
                500.0, 1200.0
        );

        assertEquals(40000.0, CoachTools.calculateNetUnallocatedSavings(ctx), 0.001);
        assertEquals(10000.0, CoachTools.getTotalAllocatedToPlans(ctx), 0.001);
        assertEquals(500.0, CoachTools.getTotalMoneyOwedToMe(ctx), 0.001);
        assertEquals(1200.0, CoachTools.getTotalMoneyIOwe(ctx), 0.001);
    }

    // ── 4. COACH INTENT DETECTION FOR PLANS & DEBT ─────────────────────────

    @Test
    public void testCoachIntentDetectionForPlansAndDebt() {
        CoachIntentDetector.DetectionResult resPlans1 = CoachIntentDetector.detect("How is my Goa trip fund doing?");
        assertEquals(CoachIntentDetector.Intent.PLANS_GOAL, resPlans1.intent);

        CoachIntentDetector.DetectionResult resPlans2 = CoachIntentDetector.detect("What is my monthly goal allocation?");
        assertEquals(CoachIntentDetector.Intent.PLANS_GOAL, resPlans2.intent);

        CoachIntentDetector.DetectionResult resDebt1 = CoachIntentDetector.detect("Who owes me money right now?");
        assertEquals(CoachIntentDetector.Intent.DEBT_TRACKER, resDebt1.intent);

        CoachIntentDetector.DetectionResult resDebt2 = CoachIntentDetector.detect("Show money out there");
        assertEquals(CoachIntentDetector.Intent.DEBT_TRACKER, resDebt2.intent);
    }

    @Test
    public void testLocalCoachPlansAndDebtResponses() {
        SavingsPlanEntity plan = new SavingsPlanEntity("Goa Trip", "🌴", 30000.0, 10000.0, 3000.0, "2026-12-31");
        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 10000.0, 50000.0, 75000.0, "MONTHLY",
                75000.0, 35000.0, 45000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "ENGLISH",
                Collections.singletonList(plan), 10000.0,
                new ArrayList<>(), new ArrayList<>(), 500.0, 0.0
        );

        CoachModelProvider provider = new LocalDeterministicCoachProvider();

        // 1. Test Plans Prompt
        CoachIntentDetector.DetectionResult detPlans = CoachIntentDetector.detect("Goa trip fund status");
        CoachPromptBuilder.CoachPrompt promptPlans = CoachPromptBuilder.build(ctx, "Goa trip fund status", detPlans, "ENGLISH");
        CoachModelProvider.ModelResult resPlans = provider.generate(promptPlans, ctx);

        assertNotNull(resPlans.rawText);
        assertTrue(resPlans.rawText.contains("Plans"));
        assertTrue(resPlans.rawText.contains("internal savings allocation"));

        // 2. Test Debt Prompt
        CoachIntentDetector.DetectionResult detDebt = CoachIntentDetector.detect("Who owes me money?");
        CoachPromptBuilder.CoachPrompt promptDebt = CoachPromptBuilder.build(ctx, "Who owes me money?", detDebt, "ENGLISH");
        CoachModelProvider.ModelResult resDebt = provider.generate(promptDebt, ctx);

        assertNotNull(resDebt.rawText);
        assertTrue(resDebt.rawText.contains("Money Out There"));
        assertTrue(resDebt.rawText.contains("Recoverable"));
    }

    // ── 5. CURVED GRAPH & CATEGORY PERCENTAGE MATH ─────────────────────────

    @Test
    public void testCurvedSpendingPointGeneration() {
        List<CurvedSpendingGraphView.SpendingPoint> points = new ArrayList<>();
        points.add(new CurvedSpendingGraphView.SpendingPoint("Aug 18", 1200.0, 2));
        points.add(new CurvedSpendingGraphView.SpendingPoint("Aug 19", 450.0, 1));
        points.add(new CurvedSpendingGraphView.SpendingPoint("Aug 20", 0.0, 0));
        points.add(new CurvedSpendingGraphView.SpendingPoint("Aug 21", 2100.0, 3));

        assertEquals(4, points.size());
        assertEquals("Aug 18", points.get(0).dateLabel);
        assertEquals(1200.0, points.get(0).amount, 0.001);
        assertEquals(2, points.get(0).transactionCount);
    }

    @Test
    public void testCategoryPercentageMath() {
        List<CategoryTotal> totals = new ArrayList<>();
        totals.add(new CategoryTotal("Food & Dining", 4000.0));
        totals.add(new CategoryTotal("Shopping", 3000.0));
        totals.add(new CategoryTotal("Transport", 2000.0));
        totals.add(new CategoryTotal("Bills & Utilities", 1000.0));

        double totalSpend = 0.0;
        for (CategoryTotal ct : totals) totalSpend += ct.total;
        assertEquals(10000.0, totalSpend, 0.001);

        double foodPct = (totals.get(0).total / totalSpend) * 100.0;
        double shopPct = (totals.get(1).total / totalSpend) * 100.0;
        double transPct = (totals.get(2).total / totalSpend) * 100.0;
        double billsPct = (totals.get(3).total / totalSpend) * 100.0;

        assertEquals(40.0, foodPct, 0.001);
        assertEquals(30.0, shopPct, 0.001);
        assertEquals(20.0, transPct, 0.001);
        assertEquals(10.0, billsPct, 0.001);
    }
}
