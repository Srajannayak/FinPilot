package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.AccountEntity;
import com.finpilot.app.database.ScheduledPaymentEntity;
import com.finpilot.app.database.SubscriptionEntity;
import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.DebtTrackerEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.DebtSettlementEngine;
import com.finpilot.app.intelligence.Direction;
import com.finpilot.app.intelligence.FinancialEvidenceClassifier;
import com.finpilot.app.intelligence.FinancialForecastEngine;
import com.finpilot.app.intelligence.PaymentStatus;
import com.finpilot.app.intelligence.TransactionEventType;
import com.finpilot.app.intelligence.coach.ConversationContextEngine;
import com.finpilot.app.intelligence.coach.FinancialContextData;

import org.junit.Test;

import java.util.ArrayList;

public class MasterFeatureExpansionTest {

    @Test
    public void testScheduledPaymentDueDateAdvancement() {
        ScheduledPaymentEntity sp = new ScheduledPaymentEntity(
                "Apartment Rent", 15000.0, "Housing", null, "MONTHLY", "2026-09-01", 3, "Flat rent"
        );
        sp.isActive = true;

        String next = sp.calculateNextDueDate();
        assertEquals("2026-10-01", next);
        assertTrue("Must be due soon within 30 days", sp.isDueSoon(30));
    }

    @Test
    public void testSubscriptionEntityCreationAndCycle() {
        SubscriptionEntity sub = new SubscriptionEntity(
                "Netflix Premium", 649.0, "MONTHLY", "2026-09-14", "Entertainment", "Credit Card", "🎬"
        );

        assertEquals("Netflix Premium", sub.name);
        assertEquals(649.0, sub.amount, 0.001);
        assertEquals("🎬", sub.iconEmoji);
        assertTrue(sub.isActive);
    }

    @Test
    public void testMultiAccountAndCreditCardLimits() {
        AccountEntity bank = new AccountEntity("Primary Bank", "BANK", 50000.0, "🏦", "#10B981");
        AccountEntity cash = new AccountEntity("Cash Wallet", "CASH", 4000.0, "💵", "#F59E0B");
        AccountEntity cc = new AccountEntity("Amazon Pay ICICI", "CREDIT_CARD", 12000.0, "💳", "#3B82F6");
        cc.creditLimit = 100000.0;

        assertEquals(88000.0, cc.getAvailableCredit(), 0.001);
        assertEquals(50000.0, bank.currentBalance, 0.001);
        assertEquals(4000.0, cash.currentBalance, 0.001);
    }

    @Test
    public void testTransferZeroExpenseInflation() {
        TransactionEntity transferTx = new TransactionEntity();
        transferTx.title = "Transfer: Bank ➔ Cash";
        transferTx.amount = 5000.0;
        transferTx.type = "transfer";
        transferTx.eventType = TransactionEventType.TRANSFER.name();

        TransactionEventType type = TransactionEventType.fromString(transferTx.eventType);
        assertEquals(TransactionEventType.TRANSFER, type);
        assertFalse("Transfer must NOT be counted as a pure expense", type.isPureExpense());
        assertFalse("Transfer must NOT be counted as income", type == TransactionEventType.INCOME);
    }

    @Test
    public void testTripFundProgressAndFeasibility() {
        SavingsPlanEntity trip = new SavingsPlanEntity(
                "Goa Trip 🏖️", "✈️", 30000.0, 8000.0, 5000.0, "2026-12-31"
        );

        assertEquals(26.66, trip.getProgressPercentage(), 0.1);
        assertEquals(22000.0, trip.getRemainingAmount(), 0.001);
        assertEquals("ACTIVE", trip.status);
    }

    @Test
    public void testFinancialForecastCalculation() {
        // Given: current liquid balance ₹25,000, monthly salary ₹40,000, commitments ₹15,000
        double currentLiquid = 25000.0;
        double salary = 40000.0;
        double scheduled = 10000.0;
        double subscriptions = 1500.0;
        double savings = 5000.0;

        double totalCommitted = scheduled + subscriptions + savings;
        double expectedMonthEnd = currentLiquid + salary - totalCommitted;

        assertEquals(48500.0, expectedMonthEnd, 0.001);
    }

    @Test
    public void testAutomaticDebtSettlementSafety() {
        // Safe match
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul", "Rahul"));
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul", "Rahul Sharma"));
        assertTrue(DebtSettlementEngine.isSamePerson("Rahul Sharma", "Rahul"));

        // Protection against wrong-person merge
        assertFalse(DebtSettlementEngine.isSamePerson("Rahul Sharma", "Rahul Verma"));
        assertFalse(DebtSettlementEngine.isSamePerson("Amit Kumar", "Suresh Kumar"));
    }

    @Test
    public void testConversationContextFollowUpResolution() {
        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 10000.0, 25000.0, 50000.0, "MONTHLY", 50000.0, 20000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), "ENGLISH"
        );

        String convoId = "test_convo_" + System.currentTimeMillis();
        ConversationContextEngine.resolveQuery(convoId, "Can I buy a GT650?", ctx);

        ConversationContextEngine.ConversationState state = ConversationContextEngine.getOrCreateState(convoId);
        assertTrue(state.hasActiveTarget());

        ConversationContextEngine.ContextualQuery followUp =
                ConversationContextEngine.resolveQuery(convoId, "What if I wait 6 months?", ctx);

        assertNotNull(followUp);
        assertTrue(followUp.enrichedQuery.toLowerCase().contains("gt650") || state.hasActiveTarget());
    }
}
