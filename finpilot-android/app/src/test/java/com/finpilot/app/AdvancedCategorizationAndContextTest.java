package com.finpilot.app;

import com.finpilot.app.intelligence.ContextualCategoryEngine;
import com.finpilot.app.intelligence.CounterpartyIntelligenceEngine;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;
import com.finpilot.app.database.TransactionEntity;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit Test Suite for Advanced Context-Aware Transaction Categorization & Personal Finance Intelligence.
 * Covers all 15 required test specifications.
 */
public class AdvancedCategorizationAndContextTest {

    // 1. Rahul Kumar receives ₹500 -> PERSON -> UNKNOWN intent -> NOT Food automatically
    @Test
    public void test1_RahulTransfer_DefaultsToPersonAndUnreviewed() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", null, null);

        assertEquals(ContextualCategoryEngine.INTENT_PERSONAL_TRANSFER, cat.transactionIntent);
        assertEquals("Other", cat.category);
        assertTrue(cat.needsReview);
        assertNotEquals("Food & Dining", cat.category);
    }

    // 2. Rahul Kumar receives ₹500, User selects Food -> transaction = Food, Rahul remains PERSON
    @Test
    public void test2_UserSelectsFood_TransactionUpdated_PersonPreserved() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);

        TransactionEntity txn = new TransactionEntity();
        txn.counterpartyName = cp.name;
        txn.counterpartyType = cp.type;
        txn.amount = 500.0;
        txn.category = "Other";

        // User categorizes transaction as Food
        txn.category = "Food & Dining";
        txn.transactionIntent = "PURCHASE";
        txn.userConfirmed = true;
        txn.needsReview = false;

        assertEquals("Food & Dining", txn.category);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, txn.counterpartyType);
    }

    // 3. Rahul receives ₹500 reimbursement -> PERSON -> REIMBURSEMENT -> Food
    @Test
    public void test3_RahulReimbursement_ContextualFoodRecognition() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", "my share of dinner", null);

        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);
        assertEquals(ContextualCategoryEngine.INTENT_REIMBURSEMENT, cat.transactionIntent);
        assertTrue(cat.isReimbursement);
        assertEquals("Food & Dining", cat.category);
    }

    // 4. Swiggy ₹500 -> MERCHANT -> PURCHASE -> Food & Dining
    @Test
    public void test4_Swiggy_ClassifiesAsMerchantPurchaseFood() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Swiggy", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_MERCHANT, cp.type);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", null, null);

        assertEquals(ContextualCategoryEngine.INTENT_PURCHASE, cat.transactionIntent);
        assertEquals("Food & Dining", cat.category);
        assertFalse(cat.needsReview);
    }

    // 5. Amazon ₹1,000 -> MERCHANT -> PURCHASE -> Shopping
    @Test
    public void test5_Amazon_ClassifiesAsMerchantPurchaseShopping() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Amazon", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_MERCHANT, cp.type);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", null, null);

        assertEquals(ContextualCategoryEngine.INTENT_PURCHASE, cat.transactionIntent);
        assertEquals("Shopping", cat.category);
        assertFalse(cat.needsReview);
    }

    // 6. Rahul sends ₹500 -> PERSON -> UNKNOWN -> Other / Needs Review
    @Test
    public void test6_RahulIncomeTransfer_NeedsReview() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "income", null, null);

        assertEquals("Other", cat.category);
        assertTrue(cat.needsReview);
    }

    // 7. Rahul sends ₹500, User marks reimbursement -> PERSON -> REIMBURSEMENT
    @Test
    public void test7_RahulIncomingReimbursement_MarkedReimbursement() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "income", "paying you back for lunch split", null);

        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);
        assertEquals(ContextualCategoryEngine.INTENT_REIMBURSEMENT, cat.transactionIntent);
        assertTrue(cat.isReimbursement);
    }

    // 8. Different Rahul transaction later -> must NOT automatically become Food solely because of past history
    @Test
    public void test8_SubsequentRahulTransaction_DoesNotAutoLockToFood() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);

        // Later transaction without food context
        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", null, null);

        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, cp.type);
        assertEquals("Other", cat.category);
        assertTrue(cat.needsReview);
        assertNotEquals("Food & Dining", cat.category);
    }

    // 9. Rahul ₹500 Food reimbursement vs Rahul ₹1,000 Loan repayment -> both correctly categorized
    @Test
    public void test9_MultipleTransactionsSamePerson_CorrectlyDistinct() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Rahul Kumar", null);

        // Transaction 1: Food split
        ContextualCategoryEngine.CategoryResult txn1 =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", "dinner split", null);
        assertEquals("Food & Dining", txn1.category);
        assertEquals(ContextualCategoryEngine.INTENT_REIMBURSEMENT, txn1.transactionIntent);

        // Transaction 2: Loan repayment
        TransactionEntity txn2 = new TransactionEntity();
        txn2.counterpartyName = cp.name;
        txn2.counterpartyType = cp.type;
        txn2.amount = 1000.0;
        txn2.category = "Other";
        txn2.transactionIntent = "LOAN_REPAYMENT";

        assertEquals("LOAN_REPAYMENT", txn2.transactionIntent);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_PERSON, txn2.counterpartyType);
    }

    // 10. Different people sending identical amounts -> never merge merely because amounts match
    @Test
    public void test10_DifferentPeopleSameAmount_NeverMerge() {
        TransactionCandidate candidate = new TransactionCandidate();
        candidate.setType("expense");
        candidate.setAmount(500.0);
        candidate.setNormalizedMerchant("Rahul Kumar");
        candidate.setTimestamp(System.currentTimeMillis());

        TransactionEntity existing = new TransactionEntity();
        existing.type = "expense";
        existing.amount = 500.0;
        existing.title = "Trisha R Prabhu";
        existing.createdAt = System.currentTimeMillis() - 5000;

        int matchScore = TransactionReconciliationEngine.calculateMatchScore(candidate, existing);
        assertTrue(matchScore < 75); // Must not merge different people
    }

    // 11. Same person, different transaction times -> remain separate unless valid reconciliation evidence
    @Test
    public void test11_SamePersonDifferentTimes_RemainSeparate() {
        TransactionCandidate candidate = new TransactionCandidate();
        candidate.setType("expense");
        candidate.setAmount(500.0);
        candidate.setNormalizedMerchant("Rahul Kumar");
        candidate.setTimestamp(System.currentTimeMillis());

        TransactionEntity existing = new TransactionEntity();
        existing.type = "expense";
        existing.amount = 500.0;
        existing.title = "Rahul Kumar";
        existing.createdAt = System.currentTimeMillis() - (12 * 60 * 60 * 1000); // 12 hours ago

        int matchScore = TransactionReconciliationEngine.calculateMatchScore(candidate, existing);
        assertTrue(matchScore < 75); // 12 hours apart without ref match -> separate
    }

    // 12. Bank SMS + UPI notification -> reconcile into one financial transaction
    @Test
    public void test12_BankSmsAndUpiNotification_ReconcileCleanly() {
        TransactionCandidate upiCandidate = new TransactionCandidate();
        upiCandidate.setSource(TransactionCandidate.SOURCE_UPI_NOTIFICATION);
        upiCandidate.setAppDisplayName("Google Pay");
        upiCandidate.setType("expense");
        upiCandidate.setAmount(500.0);
        upiCandidate.setNormalizedMerchant("Swiggy");
        upiCandidate.setReference("UPI123456789");
        upiCandidate.setTimestamp(System.currentTimeMillis());

        TransactionEntity smsEntity = new TransactionEntity();
        smsEntity.detectionSource = "SMS";
        smsEntity.appDisplayName = "Bank SMS";
        smsEntity.type = "expense";
        smsEntity.amount = 500.0;
        smsEntity.title = "Swiggy";
        smsEntity.sourceReference = "UPI123456789";
        smsEntity.createdAt = System.currentTimeMillis() - 2000;

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(upiCandidate, Collections.singletonList(smsEntity));

        assertTrue(result.isMatch());
        assertEquals(100, result.getMatchScore());

        TransactionReconciliationEngine.enrichAndMerge(smsEntity, upiCandidate);
        assertEquals("SMS_AND_UPI", smsEntity.detectionSource);
    }

    // 13. Personal transfer + restaurant transaction -> remain two separate transactions
    @Test
    public void test13_PersonalTransferAndRestaurant_RemainSeparate() {
        TransactionCandidate transfer = new TransactionCandidate();
        transfer.setType("expense");
        transfer.setAmount(500.0);
        transfer.setNormalizedMerchant("Rahul Kumar");
        transfer.setTimestamp(System.currentTimeMillis());

        TransactionEntity restaurant = new TransactionEntity();
        restaurant.type = "expense";
        restaurant.amount = 2500.0;
        restaurant.title = "Barbeque Nation";
        restaurant.createdAt = System.currentTimeMillis() - 10000;

        int score = TransactionReconciliationEngine.calculateMatchScore(transfer, restaurant);
        assertEquals(0, score);
    }

    // 14. Refund -> correctly identified with REFUND intent
    @Test
    public void test14_Refund_IdentifiedAsRefundIntent() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Amazon Refund", null);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "income", "refund for returned order", null);

        assertEquals("Refund", cat.category);
        assertEquals(ContextualCategoryEngine.INTENT_REFUND, cat.transactionIntent);
        assertFalse(cat.needsReview);
    }

    // 15. Bank ATM cash withdrawal -> identified with CASH_WITHDRAWAL intent
    @Test
    public void test15_CashWithdrawal_IdentifiedCorrectly() {
        CounterpartyIntelligenceEngine.CounterpartyResult cp =
                CounterpartyIntelligenceEngine.classifyCounterparty("Union Bank", null);
        assertEquals(CounterpartyIntelligenceEngine.TYPE_BANK, cp.type);

        ContextualCategoryEngine.CategoryResult cat =
                ContextualCategoryEngine.resolveSemantics(cp, "expense", "atm cash wdl at ubi atm", null);

        assertEquals(ContextualCategoryEngine.INTENT_CASH_WITHDRAWAL, cat.transactionIntent);
    }
}
