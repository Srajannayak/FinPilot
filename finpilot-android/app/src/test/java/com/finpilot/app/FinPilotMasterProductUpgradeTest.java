package com.finpilot.app;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.DebtSettlementEngine;
import com.finpilot.app.intelligence.RecurringTransactionEngine;
import com.finpilot.app.intelligence.SafeToSpendEngine;
import com.finpilot.app.intelligence.SpendingAnomalyEngine;
import com.finpilot.app.intelligence.coach.CoachIntentDetector;
import com.finpilot.app.intelligence.coach.CoachModelProvider;
import com.finpilot.app.intelligence.coach.CoachPromptBuilder;
import com.finpilot.app.intelligence.coach.CompanionProfile;
import com.finpilot.app.intelligence.coach.ConversationContextEngine;
import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.intelligence.coach.LocalDeterministicCoachProvider;
import com.finpilot.app.ui.EmojiPickerBottomSheet;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Master Product Upgrade Test Suite:
 * Verifies Continuous Conversation Memory, Full Emoji Picker validation,
 * "They Owe Me" automated/partial debt settlements, Safe-to-Spend calculations,
 * and Subscription/Anomaly intelligence.
 */
public class FinPilotMasterProductUpgradeTest {

    private LocalDeterministicCoachProvider provider;

    @Before
    public void setUp() {
        provider = new LocalDeterministicCoachProvider();
    }

    // ── 1. CONTINUOUS CONVERSATION MEMORY (MULTI-TURN RESOLUTION) ──────────

    @Test
    public void testContinuousConversationMemoryMultiTurnFlow() {
        String convoId = "test_convo_gt650";
        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 5000.0, 35000.0, "MONTHLY",
                35000.0, 10000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                new CompanionProfile("Milo", "🔥", CompanionProfile.PersonalityType.SAVAGE, null, "Rahul", "")
        );

        // Turn 1: Initial Purchase Query
        String query1 = "Can I buy a GT650?";
        ConversationContextEngine.ContextualQuery q1 = ConversationContextEngine.resolveQuery(convoId, query1, ctx);
        assertEquals("Royal Enfield GT650", q1.targetItem);
        assertEquals(390000.0, q1.targetPrice, 0.001);

        CoachIntentDetector.DetectionResult d1 = CoachIntentDetector.detect(q1.enrichedQuery);
        CoachPromptBuilder.CoachPrompt p1 = CoachPromptBuilder.build(ctx, q1.enrichedQuery, d1, "ENGLISH");
        CoachModelProvider.ModelResult r1 = provider.generate(p1, ctx);

        assertNotNull(r1.rawText);
        assertTrue(r1.rawText.contains("5,000"));
        assertTrue(r1.rawText.contains("Not currently affordable") || r1.rawText.contains("cannot comfortably buy"));

        // Turn 2: Follow-up "What if I save ₹15,000 every month?"
        String query2 = "What if I save ₹15,000 every month?";
        ConversationContextEngine.ContextualQuery q2 = ConversationContextEngine.resolveQuery(convoId, query2, ctx);
        assertTrue(q2.isFollowUp);
        assertEquals("Royal Enfield GT650", q2.targetItem);
        assertEquals(15000.0, q2.hypotheticalMonthlySavings, 0.001);

        CoachIntentDetector.DetectionResult d2 = CoachIntentDetector.detect(q2.enrichedQuery);
        CoachPromptBuilder.CoachPrompt p2 = CoachPromptBuilder.build(ctx, q2.enrichedQuery, d2, "ENGLISH");
        CoachModelProvider.ModelResult r2 = provider.generate(p2, ctx);

        assertNotNull(r2.rawText);
        assertTrue("Must reference GT650 context", r2.rawText.contains("GT650"));
        assertTrue("Must calculate 15,000 monthly allocation", r2.rawText.contains("15,000"));
        assertTrue("Must calculate timeline (~26 months)", r2.rawText.contains("26 months"));

        // Turn 3: Follow-up "What if I put ₹10,000 as down payment?"
        String query3 = "What if I put ₹10,000 as down payment?";
        ConversationContextEngine.ContextualQuery q3 = ConversationContextEngine.resolveQuery(convoId, query3, ctx);
        assertEquals(10000.0, q3.hypotheticalDownPayment, 0.001);

        CoachIntentDetector.DetectionResult d3 = CoachIntentDetector.detect(q3.enrichedQuery);
        CoachPromptBuilder.CoachPrompt p3 = CoachPromptBuilder.build(ctx, q3.enrichedQuery, d3, "ENGLISH");
        CoachModelProvider.ModelResult r3 = provider.generate(p3, ctx);

        assertNotNull(r3.rawText);
        assertTrue(r3.rawText.contains("10,000"));
        assertTrue(r3.rawText.contains("3,80,000") || r3.rawText.contains("380,000"));
    }

    // ── 2. FULL UNICODE EMOJI PICKER VALIDATION ────────────────────────────

    @Test
    public void testUnicodeEmojiValidation() {
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("😎"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("🔥"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("🐼"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("💚"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("🇮🇳"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("💸"));
        assertTrue(EmojiPickerBottomSheet.isValidEmoji("🚀"));
        assertFalse(EmojiPickerBottomSheet.isValidEmoji(""));
        assertFalse(EmojiPickerBottomSheet.isValidEmoji("RandomLongText"));
    }

    // ── 3. "THEY OWE ME" SETTLEMENT & IDENTITY ENGINE ──────────────────────

    @Test
    public void testPersonIdentityMatching() {
        // Same person matches
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul", "Rahul"));
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul Kumar", "Rahul"));
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul", "Rahul Kumar"));
        assertTrue(DebtSettlementEngine.isSamePerson("RAHUL KUMAR", "rahul kumar"));
        assertTrue(DebtSettlementEngine.isSamePerson("Mr. Rahul Kumar", "Rahul Kumar"));

        // Different person protections
        assertFalse("Different last names must not match", DebtSettlementEngine.isSamePerson("Rahul Sharma", "Rahul Kumar"));
        assertFalse("Different people must not match", DebtSettlementEngine.isSamePerson("Shalini", "Rahul"));
        assertFalse("Merchant must not match person", DebtSettlementEngine.isSamePerson("Amazon", "Rahul"));
    }

    @Test
    public void testMerchantRefundDoesNotSettlePersonDebt() {
        TransactionEntity refundTx = new TransactionEntity();
        refundTx.id = 101L;
        refundTx.type = "income";
        refundTx.eventType = "REFUND";
        refundTx.title = "Amazon";
        refundTx.amount = 500.0;

        // DebtSettlementEngine must reject refund events immediately
        DebtSettlementEngine.SettlementResult result = DebtSettlementEngine.evaluateAndSettleIncoming(null, null, refundTx);
        assertFalse("Refund must not settle debt", result.isSettled);
    }

    // ── 4. SAFE TO SPEND ENGINE ────────────────────────────────────────────

    @Test
    public void testSafeToSpendCalculation() {
        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 20000.0, 50000.0, "MONTHLY",
                50000.0, 15000.0, 35000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 5000.0, // 5000 allocated in plans
                new ArrayList<>(), new ArrayList<>(), 0.0, 1000.0 // 1000 debt owed to others
        );

        SafeToSpendEngine.SafeToSpendResult safe = SafeToSpendEngine.calculateSafeToSpend(ctx);
        // Balance: 20000 - Plans (5000) - IOwe (1000) - Reserve Cushion (2000) = 12000
        assertEquals(20000.0, safe.totalBalance, 0.001);
        assertEquals(8000.0, safe.totalDeductions, 0.001);
        assertEquals(12000.0, safe.safeAmount, 0.001);
        assertEquals("COMFORTABLE", safe.healthIndicator);
    }

    // ── 5. RECURRING SUBSCRIPTION & ANOMALY DETECTION ──────────────────────

    @Test
    public void testRecurringSubscriptionDetection() {
        List<TransactionEntity> txns = new ArrayList<>();

        TransactionEntity t1 = new TransactionEntity();
        t1.type = "expense";
        t1.title = "Netflix";
        t1.amount = 649.0;
        t1.date = "2026-07-01";

        TransactionEntity t2 = new TransactionEntity();
        t2.type = "expense";
        t2.title = "Netflix";
        t2.amount = 649.0;
        t2.date = "2026-08-01";

        txns.add(t1);
        txns.add(t2);

        List<RecurringTransactionEngine.RecurringItem> recurring = RecurringTransactionEngine.detectRecurring(txns);
        assertEquals(1, recurring.size());
        assertEquals("Netflix", recurring.get(0).merchantName);
        assertEquals(649.0, recurring.get(0).averageAmount, 0.001);
        assertTrue(recurring.get(0).isSubscription);
    }

    @Test
    public void testSpendingAnomalyDetection() {
        List<CategoryTotal> cats = new ArrayList<>();
        cats.add(new CategoryTotal("Food & Dining", 6200.0));
        cats.add(new CategoryTotal("Shopping", 1800.0));

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 15000.0, 40000.0, "MONTHLY",
                40000.0, 8000.0, 25000.0,
                cats, new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0
        );

        List<SpendingAnomalyEngine.AnomalyAlert> alerts = SpendingAnomalyEngine.detectAnomalies(ctx);
        assertFalse("Must trigger anomaly for high food spending", alerts.isEmpty());
        assertTrue(alerts.get(0).message.contains("Food spending is"));
        assertTrue(alerts.get(0).message.contains("78%"));
    }
}
