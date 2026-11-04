package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.ContextualCategoryEngine;
import com.finpilot.app.intelligence.CounterpartyIntelligenceEngine;
import com.finpilot.app.intelligence.FinancialInsightsEngine;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;
import com.finpilot.app.util.CurrencyHelper;

import org.junit.Test;

import java.util.Collections;

public class CompleteProductUpgradeTest {

    @Test
    public void testCurrencyRupeeFormatting() {
        assertEquals("₹1,250.00", CurrencyHelper.formatRupee(1250.00));
        assertEquals("₹24,500.00", CurrencyHelper.formatRupee(24500.00));
        assertEquals("₹1.00", CurrencyHelper.formatRupee(1.00));
    }

    @Test
    public void testMerchantVsPersonCategorization() {
        // 1. Swiggy is a merchant -> Food & Dining
        CounterpartyIntelligenceEngine.CounterpartyResult cpSwiggy =
                CounterpartyIntelligenceEngine.classifyCounterparty("Swiggy", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_MERCHANT, cpSwiggy.type);

        ContextualCategoryEngine.CategoryResult catSwiggy =
                ContextualCategoryEngine.resolveSemantics(cpSwiggy, "expense", "Food order", "");
        assertEquals("Food & Dining", catSwiggy.category);
        assertFalse(catSwiggy.needsReview);

        // 2. Rahul is a PERSON -> NOT automatically Food & Dining! Marked as Personal Transfer and needs review
        CounterpartyIntelligenceEngine.CounterpartyResult cpRahul =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cpRahul.type);

        ContextualCategoryEngine.CategoryResult catRahul =
                ContextualCategoryEngine.resolveSemantics(cpRahul, "expense", "", "");
        assertNotEquals("Food & Dining", catRahul.category);
        assertTrue(catRahul.needsReview);
        assertEquals(ContextualCategoryEngine.INTENT_PERSONAL_TRANSFER, catRahul.transactionIntent);
    }

    @Test
    public void testReimbursementSplitKeywords() {
        // Friend paid with split keyword
        CounterpartyIntelligenceEngine.CounterpartyResult cpRahul =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);

        ContextualCategoryEngine.CategoryResult catSplit =
                ContextualCategoryEngine.resolveSemantics(cpRahul, "expense", "dinner split share", "");
        assertEquals(ContextualCategoryEngine.INTENT_REIMBURSEMENT, catSplit.transactionIntent);
        assertTrue(catSplit.isReimbursement);
    }

    @Test
    public void testFinancialHealthScoreCalculation() {
        // Positive cash flow and savings
        FinancialInsightsEngine.HealthScoreResult healthGood =
                FinancialInsightsEngine.calculateHealthScore(50000.0, 20000.0, 15);
        assertTrue(healthGood.score >= 75);
        assertEquals("Excellent", healthGood.rating);

        // Deficit spending
        FinancialInsightsEngine.HealthScoreResult healthBad =
                FinancialInsightsEngine.calculateHealthScore(10000.0, 25000.0, 15);
        assertTrue(healthBad.score < 50);
        assertEquals("Needs Attention", healthBad.rating);
    }

    @Test
    public void testBudgetPaceCalculation() {
        FinancialInsightsEngine.BudgetPaceResult pace =
                FinancialInsightsEngine.calculateBudgetPace(25000.0, 5000.0);
        assertNotNull(pace);
        assertTrue(pace.remainingAmount > 0);
    }

    @Test
    public void testUpiAndSmsReconciliationIntegrity() {
        long now = System.currentTimeMillis();

        TransactionEntity existingGpayEntity = new TransactionEntity();
        existingGpayEntity.id = 1;
        existingGpayEntity.type = "income";
        existingGpayEntity.title = "Trisha R Prabhu";
        existingGpayEntity.amount = 1.00;
        existingGpayEntity.category = "Income";
        existingGpayEntity.detectionSource = TransactionCandidate.SOURCE_UPI_NOTIFICATION;
        existingGpayEntity.appDisplayName = "Google Pay";
        existingGpayEntity.createdAt = now;

        TransactionCandidate smsCandidate = new TransactionCandidate();
        smsCandidate.setSource(TransactionCandidate.SOURCE_SMS);
        smsCandidate.setAppDisplayName("Bank SMS");
        smsCandidate.setType("income");
        smsCandidate.setAmount(1.00);
        smsCandidate.setNormalizedMerchant("Bank Transaction");
        smsCandidate.setReference("623617395775");
        smsCandidate.setTimestamp(now + 2000);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(smsCandidate, Collections.singletonList(existingGpayEntity));

        assertTrue(result.isMatch());
        TransactionReconciliationEngine.enrichAndMerge(existingGpayEntity, smsCandidate);

        assertEquals(TransactionCandidate.SOURCE_SMS_AND_UPI, existingGpayEntity.detectionSource);
        assertEquals("Trisha R Prabhu", existingGpayEntity.title);
        assertEquals("623617395775", existingGpayEntity.sourceReference);
    }
}
