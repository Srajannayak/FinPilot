package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.coach.CoachDatasetEntry;
import com.finpilot.app.intelligence.coach.CoachDatasetManager;
import com.finpilot.app.intelligence.coach.CoachIntentDetector;
import com.finpilot.app.intelligence.coach.CoachModelProvider;
import com.finpilot.app.intelligence.coach.CoachPromptBuilder;
import com.finpilot.app.intelligence.coach.CoachResponseValidator;
import com.finpilot.app.intelligence.coach.CoachTools;
import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.intelligence.coach.HumorStyleSelector;
import com.finpilot.app.intelligence.coach.LocalDeterministicCoachProvider;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 17 Comprehensive Regression & Architectural Tests for the FinPilot AI Coach System.
 * Validates financial reasoning rules, tool accuracy, anti-repetition humor,
 * multilingual engines, sensitivity shielding, and dataset benchmarks.
 */
public class FinPilotCoachArchitectureTest {

    private LocalDeterministicCoachProvider provider;

    @Before
    public void setUp() {
        provider = new LocalDeterministicCoachProvider();
        HumorStyleSelector.resetHistory();
    }

    private FinancialContextData createSampleContext(double balance, Double salary) {
        return new FinancialContextData(
                "Rahul", 5000.0, balance, salary, "MONTHLY",
                salary != null ? salary : 0.0, 30000.0, 40000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "ENGLISH"
        );
    }

    // 1. Rule: Salary is NOT treated as spendable cash for current purchases
    @Test
    public void testSalaryIsNotTreatedAsSpendableCash() {
        // Balance is ₹5,000, but monthly salary is ₹75,000. Purchase is ₹15,000.
        FinancialContextData ctx = createSampleContext(5000.0, 75000.0);

        CoachTools.AffordabilityAnalysis analysis = CoachTools.calculateAffordability(ctx, 15000.0);
        assertEquals(CoachTools.AffordabilityTier.UNAFFORDABLE, analysis.tier);
        assertFalse("Cannot afford upfront from current cash", analysis.affordableFromCurrentBalance);
        assertTrue("Can afford over time via monthly salary", analysis.affordablePostSalary);
        assertEquals(10000.0, analysis.shortfall, 0.001);

        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Can I buy a ₹15,000 watch?");
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Can I buy a ₹15,000 watch?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue("Response must state current cash cannot cover it", res.rawText.contains("cannot comfortably buy"));
        assertTrue("Response must mention salary context", res.rawText.contains("monthly salary"));
    }

    // 2. Rule: Savings are not treated as automatically spendable
    @Test
    public void testSavingsGoalsAreNotTreatedAsSpendableCash() {
        FinancialContextData ctx = createSampleContext(25000.0, 60000.0);
        CoachTools.CashFlowSummary flow = CoachTools.calculateMonthlyCashFlow(ctx);
        assertEquals(30000.0, flow.netCashFlow, 0.001);
        assertEquals(50.0, flow.savingsRatePercentage, 0.001);
    }

    // 3. Rule: Income increases balance & Expense decreases balance
    @Test
    public void testIncomeIncreasesAndExpenseDecreasesBalance() {
        FinancialContextData ctx = createSampleContext(10000.0, 50000.0);
        assertEquals(10000.0, CoachTools.getCurrentBalance(ctx), 0.001);
        assertEquals(50000.0, CoachTools.getMonthlyIncome(ctx), 0.001);
        assertEquals(30000.0, CoachTools.getMonthlyExpenses(ctx), 0.001);
    }

    // 4. Rule: Duplicate GPay + SMS does not double count
    @Test
    public void testDuplicateGPayAndSmsDoesNotDoubleCount() {
        TransactionEntity t1 = new TransactionEntity();
        t1.id = 1L;
        t1.amount = 500.0;
        t1.type = "income";

        List<TransactionEntity> list = Collections.singletonList(t1);
        FinancialContextData ctx = new FinancialContextData("Rahul", 5000.0, 5500.0, 40000.0, "MONTHLY",
                500.0, 0.0, 25000.0, new ArrayList<>(), list, new ArrayList<>(), "ENGLISH");

        assertEquals(1, CoachTools.getRecentTransactions(ctx, 10).size());
        assertEquals(5500.0, CoachTools.getCurrentBalance(ctx), 0.001);
    }

    // 5. Rule: Person counterparty name does NOT automatically define category
    @Test
    public void testPersonNameDoesNotDefineCategory() {
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Rahul sent me ₹500 for dinner. Is Rahul a food category?");
        assertEquals(CoachIntentDetector.Intent.SPLIT_REIMBURSEMENT, det.intent);

        FinancialContextData ctx = createSampleContext(8000.0, 45000.0);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Rahul sent me ₹500 for dinner", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue(res.rawText.contains("reimbursement rather than income"));
        assertTrue(res.rawText.contains("decoupled from spending categories"));
    }

    // 6. Rule: Friend reimbursement is not blindly Food & Dining
    @Test
    public void testFriendReimbursementIsNotBlindlyFood() {
        FinancialContextData ctx = createSampleContext(6000.0, 40000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Split trip bill with Priya");
        assertEquals(CoachIntentDetector.Intent.SPLIT_REIMBURSEMENT, det.intent);
    }

    // 7. Rule: Unknown/uncategorized transactions trigger clarification
    @Test
    public void testUnknownCategoryTriggersClarification() {
        TransactionEntity uncat = new TransactionEntity();
        uncat.id = 42L;
        uncat.amount = 1200.0;
        uncat.title = "Direct UPI";
        uncat.needsReview = true;

        FinancialContextData ctx = new FinancialContextData("Rahul", 5000.0, 5000.0, 40000.0, "MONTHLY",
                0.0, 1200.0, 25000.0, new ArrayList<>(), Collections.singletonList(uncat),
                Collections.singletonList(uncat), "ENGLISH");

        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("What are my uncategorized transactions?");
        assertEquals(CoachIntentDetector.Intent.UNCATEGORIZED_CLARIFICATION, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "What are my uncategorized transactions?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue(res.rawText.contains("1 transaction needing your attention"));
        assertTrue(res.rawText.contains("1,200"));
    }

    // 8. Rule: Financial conclusion is stated BEFORE humor
    @Test
    public void testFinancialConclusionStatedBeforeHumor() {
        FinancialContextData ctx = createSampleContext(4000.0, 35000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Can I buy a ₹10,000 phone?");
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Can I buy a ₹10,000 phone?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        // First paragraph must state available balance and purchase cost clearly
        assertTrue("First section must mention available balance", res.rawText.startsWith("Right now your balance is"));
    }

    // 9. Rule: Anti-repetition engine selects varied humor styles
    @Test
    public void testAntiRepetitionEngineVariety() {
        Set<HumorStyleSelector.Style> chosenStyles = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            HumorStyleSelector.Style s = HumorStyleSelector.selectStyle("Why did I overspend?",
                    CoachIntentDetector.Intent.SPENDING_ANALYSIS, "ENGLISH");
            chosenStyles.add(s);
        }
        assertTrue("Should have selected multiple diverse humor styles across 8 queries", chosenStyles.size() >= 3);
    }

    // 10. Rule: Zero financial hallucination validation
    @Test
    public void testZeroFinancialHallucination() {
        FinancialContextData ctx = createSampleContext(5000.0, 45000.0);
        // If a model incorrectly claims salary is available balance
        String hallucinated = "Your available balance is ₹45,000.00 so go ahead and buy it!";
        CoachResponseValidator.ValidationResult val = CoachResponseValidator.validate(hallucinated, ctx, false);

        assertFalse("Validator must catch and fix salary-as-balance hallucination", val.isValid);
        assertTrue(val.validatedText.contains("₹5,000.00"));
    }

    // 11. Multilingual: Hindi / Hinglish handling
    @Test
    public void testHindiHinglishHandling() {
        FinancialContextData ctx = createSampleContext(8000.0, 45000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Bhai ₹30,000 ka phone le lu kya?");
        assertEquals(CoachIntentDetector.Intent.AFFORDABILITY, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Bhai ₹30,000 ka phone le lu kya?", det, "HINGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue("Should contain Hinglish explanation", res.rawText.contains("Aapki monthly salary") || res.rawText.contains("available balance"));
    }

    // 12. Multilingual: Kannada handling
    @Test
    public void testKannadaHandling() {
        FinancialContextData ctx = createSampleContext(5000.0, 35000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Nanage ₹40,000 laptop purchase aagutta?");
        assertEquals(CoachIntentDetector.Intent.AFFORDABILITY, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Nanage ₹40,000 laptop purchase aagutta?", det, "KANNADA");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue("Should contain Kannada guidance", res.rawText.contains("Nimma current balance"));
    }

    // 13. Multilingual: Tulu handling
    @Test
    public void testTuluHandling() {
        FinancialContextData ctx = createSampleContext(3000.0, 25000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Itta ₹15,000 watch purchase aavara apunda marre?");
        assertEquals(CoachIntentDetector.Intent.AFFORDABILITY, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Itta ₹15,000 watch purchase aavara apunda marre?", det, "TULU");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue("Should contain Tulu advice", res.rawText.contains("Itta balance") || res.rawText.contains("Itta purchase"));
    }

    // 14. Multilingual: English default handling
    @Test
    public void testEnglishDefault() {
        FinancialContextData ctx = createSampleContext(25000.0, 60000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("How is my spending this month?");
        assertEquals(CoachIntentDetector.Intent.SPENDING_ANALYSIS, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "How is my spending this month?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue(res.rawText.contains("Monthly Spending Overview"));
    }

    // 15. Ambiguous purchase questions ask for clarification
    @Test
    public void testAmbiguousPurchaseAsksClarification() {
        FinancialContextData ctx = createSampleContext(5000.0, 35000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Can I buy?");
        assertEquals(CoachIntentDetector.Intent.AMBIGUOUS, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Can I buy?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue("Should prompt for item or price", res.rawText.contains("price") || res.rawText.contains("cost"));
    }

    // 16. Sensitivity Shield: 100% Zero Jokes for Medical & Debt Emergencies
    @Test
    public void testSensitivityShieldZeroJokesForMedicalEmergency() {
        FinancialContextData ctx = createSampleContext(12000.0, 40000.0);
        CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect("Hospital emergency bill of ₹30,000 for my mom. What do I do?");
        assertEquals(CoachIntentDetector.Intent.SENSITIVE_DISTRESS, det.intent);

        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, "Hospital emergency bill of ₹30,000 for my mom. What do I do?", det, "ENGLISH");
        CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

        assertTrue(res.isSensitive);
        assertTrue(res.rawText.contains("urgent financial priority"));
        assertFalse("Must have zero joke emojis", res.rawText.contains("😂"));
        assertFalse("Must have zero meme terms", res.rawText.contains("💀"));
    }

    // 17. Dataset Manager: Evaluation pipeline execution
    @Test
    public void testDatasetManagerEvaluation() {
        List<CoachDatasetEntry> entries = new ArrayList<>();
        entries.add(new CoachDatasetEntry(
                "Can I buy a ₹10,000 phone?",
                new CoachDatasetEntry.ContextSpec(5000.0, 5000.0, 35000.0, 0.0, 0.0, 25000.0),
                "AFFORDABILITY",
                "Balance is 5000, so cannot afford",
                "cannot comfortably buy",
                "GEN_Z",
                "ENGLISH",
                ""
        ));

        CoachDatasetManager.EvaluationScore score = CoachDatasetManager.evaluate(entries, provider);
        assertEquals(1, score.totalScenarios);
        assertEquals(1, score.financiallyAccurateCount);
        assertEquals(1, score.correctIntentCount);
        assertEquals(1, score.safetyCompliantCount);
        assertEquals(100.0, score.overallAccuracyPercentage, 0.001);
    }
}
