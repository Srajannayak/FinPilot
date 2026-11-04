package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.FinPilotCoachEngine;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Unit Test Suite for FinPilot AI Coach Personality, Gen-Z Humor, Memes & Multilingual Intelligence.
 * Covers all 20 required specifications.
 */
public class AiCoachPersonalityAndMultilingualTest {

    private FinPilotCoachEngine.FinancialContext sampleContext;
    private List<CategoryTotal> categoryTotals;
    private List<TransactionEntity> transactions;

    @Before
    public void setUp() {
        categoryTotals = new ArrayList<>();
        CategoryTotal food = new CategoryTotal();
        food.category = "Food & Dining";
        food.total = 4800.0;
        categoryTotals.add(food);

        CategoryTotal shopping = new CategoryTotal();
        shopping.category = "Shopping";
        shopping.total = 2000.0;
        categoryTotals.add(shopping);

        transactions = new ArrayList<>();
        TransactionEntity t1 = new TransactionEntity();
        t1.amount = 4800.0;
        t1.category = "Food & Dining";
        t1.counterpartyName = "Swiggy";
        t1.type = "expense";
        transactions.add(t1);

        sampleContext = new FinPilotCoachEngine.FinancialContext(
                50000.0,  // totalIncome
                6800.0,   // totalExpense
                20000.0,  // monthlyBudget
                categoryTotals,
                transactions,
                "Rahul",
                FinPilotCoachEngine.LANG_ADAPTIVE
        );
    }

    // 1. Normal financial question
    @Test
    public void test1_NormalFinancialQuestion() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "What is my total income and expense?");
        assertNotNull(res);
        assertTrue(res.text.contains("50,000") || res.text.contains("6,800"));
        assertFalse(res.isSensitive);
    }

    // 2. Overspending question
    @Test
    public void test2_OverspendingQuestion() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Why did I overspend on food?");
        assertNotNull(res);
        assertTrue(res.text.contains("4,800") || res.text.contains("Food"));
        assertTrue(res.text.contains("Swiggy") || res.text.contains("Zomato") || res.text.contains("comeback arc"));
    }

    // 3. Affordability calculation
    @Test
    public void test3_AffordabilityCalculation_GT650_Unaffordable() {
        FinPilotCoachEngine.FinancialContext lowBalanceContext = new FinPilotCoachEngine.FinancialContext(
                5000.0, 0.0, 10000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_ADAPTIVE
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(lowBalanceContext, "Can I buy a GT650? I have 5000 rs");
        assertEquals("UNAFFORDABLE", res.verdictTier);
        assertTrue(res.text.contains("5,000"));
        assertTrue(res.text.contains("3,50,000") || res.text.contains("3,45,000"));
    }

    // 4. Hindi response preference
    @Test
    public void test4_HindiResponsePreference() {
        FinPilotCoachEngine.FinancialContext hindiContext = new FinPilotCoachEngine.FinancialContext(
                5000.0, 0.0, 10000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_HINGLISH
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(hindiContext, "Can I buy a GT650?");
        assertEquals(FinPilotCoachEngine.LANG_HINGLISH, res.effectiveLanguage);
        assertTrue(res.text.contains("bhai") || res.text.contains("sapne") || res.text.contains("budget"));
    }

    // 5. Kannada response preference
    @Test
    public void test5_KannadaResponsePreference() {
        FinPilotCoachEngine.FinancialContext kannadaContext = new FinPilotCoachEngine.FinancialContext(
                5000.0, 0.0, 10000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_KANNADA
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(kannadaContext, "Can I buy a GT650?");
        assertEquals(FinPilotCoachEngine.LANG_KANNADA, res.effectiveLanguage);
        assertTrue(res.text.contains("balance") || res.text.contains("maadona") || res.text.contains("Aase"));
    }

    // 6. Adaptive language mode
    @Test
    public void test6_AdaptiveLanguageMode() {
        // User asks in Hinglish
        FinPilotCoachEngine.CoachResponse resHindi =
                FinPilotCoachEngine.generateResponse(sampleContext, "bhai can I afford this?");
        assertEquals(FinPilotCoachEngine.LANG_HINGLISH, resHindi.effectiveLanguage);

        // User asks in Kannada
        FinPilotCoachEngine.CoachResponse resKannada =
                FinPilotCoachEngine.generateResponse(sampleContext, "nanage idu afford aagutta?");
        assertEquals(FinPilotCoachEngine.LANG_KANNADA, resKannada.effectiveLanguage);

        // User asks in English
        FinPilotCoachEngine.CoachResponse resEnglish =
                FinPilotCoachEngine.generateResponse(sampleContext, "Can I afford to purchase a laptop?");
        assertEquals(FinPilotCoachEngine.LANG_ENGLISH, resEnglish.effectiveLanguage);
    }

    // 7. Tulu fallback behavior
    @Test
    public void test7_TuluFallbackBehavior() {
        FinPilotCoachEngine.FinancialContext tuluContext = new FinPilotCoachEngine.FinancialContext(
                5000.0, 0.0, 10000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_TULU
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(tuluContext, "enk afford aavara?");
        assertNotNull(res);
        assertEquals(FinPilotCoachEngine.LANG_TULU, res.effectiveLanguage);
        assertTrue(res.text.contains("Panavu") || res.text.contains("balance") || res.text.contains("savings"));
    }

    // 8. Meme response generation
    @Test
    public void test8_MemeResponseGeneration() {
        FinPilotCoachEngine.FinancialContext lowBal = new FinPilotCoachEngine.FinancialContext(
                5000.0, 0.0, 10000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_ENGLISH
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(lowBal, "Can I buy a GT650?");
        assertTrue(res.text.contains("Dreams: 📈") || res.text.contains("Bank balance: 📉") || res.text.contains("Mathematics: 💀"));
    }

    // 9. Humor suppression during financial hardship/medical emergency
    @Test
    public void test9_HumorSuppressionDuringMedicalEmergency() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "I have a hospital emergency surgery bill and debt");
        assertTrue(res.isSensitive);
        assertEquals("SENSITIVE", res.verdictTier);
        assertFalse(res.text.contains("💀"));
        assertFalse(res.text.contains("😂"));
        assertFalse(res.text.contains("Swiggy"));
        assertTrue(res.text.contains("emergency") || res.text.contains("essential"));
    }

    // 10. Nickname personalization
    @Test
    public void test10_NicknamePersonalization() {
        FinPilotCoachEngine.FinancialContext namedCtx = new FinPilotCoachEngine.FinancialContext(
                50000.0, 10000.0, 20000.0, Collections.emptyList(), Collections.emptyList(), "Priya", FinPilotCoachEngine.LANG_ENGLISH
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(namedCtx, "How am I doing this month?");
        assertTrue(res.text.contains("Priya"));
    }

    // 11. Humor never changing financial numbers
    @Test
    public void test11_HumorNeverChangingFinancialNumbers() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Where did my money go?");
        assertTrue(res.text.contains("4,800.00") || res.text.contains("4,800"));
        assertTrue(res.text.contains("6,800.00") || res.text.contains("6,800"));
    }

    // 12. No sensitive data exposure
    @Test
    public void test12_NoSensitiveDataExposure() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Show my financial overview");
        assertFalse(res.text.contains("OTP"));
        assertFalse(res.text.contains("CVV"));
        assertFalse(res.text.contains("PIN"));
        assertFalse(res.text.contains("Password"));
    }

    // 13. Offline AI Coach behavior
    @Test
    public void test13_OfflineAiCoachBehavior() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Give me a savings tip");
        assertNotNull(res.text);
        assertTrue(res.text.contains("24-Hour") || res.text.contains("Emergency"));
    }

    // 14. Empty transaction database
    @Test
    public void test14_EmptyTransactionDatabase() {
        FinPilotCoachEngine.FinancialContext emptyCtx = new FinPilotCoachEngine.FinancialContext(
                0.0, 0.0, 20000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_ENGLISH
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(emptyCtx, "Where did my money go?");
        assertNotNull(res.text);
        assertTrue(res.text.contains("No food transactions") || res.text.contains("surviving on photosynthesis"));
    }

    // 15. Missing financial data handling
    @Test
    public void test15_MissingFinancialDataHandling() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(null, "Can I buy this?");
        assertNotNull(res);
        assertTrue(res.text.contains("context"));
    }

    // 16. Large purchase analysis (Comfortable tier)
    @Test
    public void test16_LargePurchaseAnalysis_Comfortable() {
        FinPilotCoachEngine.FinancialContext richCtx = new FinPilotCoachEngine.FinancialContext(
                500000.0, 20000.0, 50000.0, Collections.emptyList(), Collections.emptyList(), "Rahul", FinPilotCoachEngine.LANG_ENGLISH
        );

        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(richCtx, "Can I afford to buy an iPhone?");
        assertEquals("COMFORTABLE", res.verdictTier);
        assertTrue(res.text.contains("🟢 Verdict: Comfortable"));
    }

    // 17. Savings goal discussion
    @Test
    public void test17_SavingsGoalDiscussion() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Help me save for next month");
        assertNotNull(res.text);
        assertTrue(res.text.contains("Emergency") || res.text.contains("24-Hour"));
    }

    // 18. Split / reimbursement discussion
    @Test
    public void test18_SplitReimbursementDiscussion() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "My friend paid me for dinner split");
        assertNotNull(res.text);
        assertTrue(res.text.contains("Split") || res.text.contains("reimburse"));
    }

    // 19. Unspecified category discussion
    @Test
    public void test19_UnspecifiedCategoryDiscussion() {
        FinPilotCoachEngine.CoachResponse res =
                FinPilotCoachEngine.generateResponse(sampleContext, "Explain this unspecified transaction");
        assertNotNull(res.text);
        assertTrue(res.text.contains("Uncategorized") || res.text.contains("Attention"));
    }

    // 20. Context-aware humor intensity
    @Test
    public void test20_ContextAwareHumorIntensity() {
        // Overspend has playful humor
        FinPilotCoachEngine.CoachResponse overspendRes =
                FinPilotCoachEngine.generateResponse(sampleContext, "Check my budget pace");
        assertFalse(overspendRes.isSensitive);

        // Distress has 0 humor
        FinPilotCoachEngine.CoachResponse distressRes =
                FinPilotCoachEngine.generateResponse(sampleContext, "I lost my job and have rent due emergency");
        assertTrue(distressRes.isSensitive);
        assertFalse(distressRes.text.contains("😂"));
    }
}
