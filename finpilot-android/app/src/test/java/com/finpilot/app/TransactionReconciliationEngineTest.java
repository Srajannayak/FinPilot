package com.finpilot.app;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;
import com.finpilot.app.notification.PaymentNotificationParser;
import com.finpilot.app.sms.SmsParser;
import com.finpilot.app.sms.SmsTransaction;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Unit Test Suite for TransactionReconciliationEngine.
 * Verifies multi-signal matching, deduplication, enrichment, and non-duplicate safety rules.
 */
public class TransactionReconciliationEngineTest {

    private static final String GPAY_PKG = "com.google.android.apps.nbu.paisa.user";

    // ── Test 1: Real-Device Exact Case: GPay Trisha ₹1.00 + Union Bank Credit SMS ──
    @Test
    public void testRealDevice_TrishaOneRupee_GPayAndUnionBankSms_Reconciliation() {
        long now = System.currentTimeMillis();

        // 1. Parse GPay notification
        TransactionCandidate gpayCandidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "GPay", "TRISHA R PRABHU paid you ₹1.00\nTap to view.", null, now, "key_gpay_1");
        assertNotNull(gpayCandidate);
        assertEquals("income", gpayCandidate.getType());
        assertEquals(1.0, gpayCandidate.getAmount(), 0.001);
        assertEquals("Trisha R Prabhu", gpayCandidate.getNormalizedMerchant());

        // 2. Parse Union Bank SMS
        String sms = "A/c *4406 Credited for Rs:1.00 on 24-08-2026 22:20:32 by Mob Bk ref no 623617395775 ... Union Bank of India";
        SmsTransaction parsedSms = SmsParser.parse("JM-UNIONB-S", sms);
        assertNotNull(parsedSms);
        assertEquals("income", parsedSms.getType());
        assertEquals(1.0, parsedSms.getAmount(), 0.001);
        assertEquals("Bank Transaction", parsedSms.getTitle()); // Must be neutral, not boilerplate

        // Existing entity created by GPay
        TransactionEntity existingGpayEntity = new TransactionEntity();
        existingGpayEntity.id = 1;
        existingGpayEntity.type = gpayCandidate.getType();
        existingGpayEntity.title = gpayCandidate.getNormalizedMerchant();
        existingGpayEntity.amount = gpayCandidate.getAmount();
        existingGpayEntity.category = gpayCandidate.getCategory();
        existingGpayEntity.date = gpayCandidate.getDate();
        existingGpayEntity.detectionSource = TransactionCandidate.SOURCE_UPI_NOTIFICATION;
        existingGpayEntity.appDisplayName = "Google Pay";
        existingGpayEntity.createdAt = now;

        // SMS candidate arrives 3 seconds later
        TransactionCandidate smsCandidate = new TransactionCandidate();
        smsCandidate.setSource(TransactionCandidate.SOURCE_SMS);
        smsCandidate.setAppDisplayName("Bank SMS");
        smsCandidate.setType(parsedSms.getType());
        smsCandidate.setAmount(parsedSms.getAmount());
        smsCandidate.setNormalizedMerchant(parsedSms.getTitle());
        smsCandidate.setCategory(parsedSms.getCategory());
        smsCandidate.setDate(parsedSms.getDate());
        smsCandidate.setReference("623617395775");
        smsCandidate.setTimestamp(now + 3000);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(smsCandidate, Collections.singletonList(existingGpayEntity));

        assertTrue("GPay and Bank SMS must reconcile into one transaction", result.isMatch());

        // Perform merge
        TransactionReconciliationEngine.enrichAndMerge(existingGpayEntity, smsCandidate);

        assertEquals("Title must remain Trisha R Prabhu", "Trisha R Prabhu", existingGpayEntity.title);
        assertEquals(TransactionCandidate.SOURCE_SMS_AND_UPI, existingGpayEntity.detectionSource);
        assertEquals("623617395775", existingGpayEntity.sourceReference);
    }

    // ── Test 2: Bank SMS Arrives First, Then GPay Arrives ─────────────────────
    @Test
    public void testRealDevice_SmsArrivingFirst_ThenGPay_Reconciliation() {
        long now = System.currentTimeMillis();

        // 1. Existing entity created from Bank SMS
        TransactionEntity existingSmsEntity = new TransactionEntity();
        existingSmsEntity.id = 2;
        existingSmsEntity.type = "income";
        existingSmsEntity.title = "Bank Transaction";
        existingSmsEntity.amount = 1.0;
        existingSmsEntity.category = "Other";
        existingSmsEntity.date = "2026-08-24";
        existingSmsEntity.sourceReference = "623617395775";
        existingSmsEntity.detectionSource = TransactionCandidate.SOURCE_SMS;
        existingSmsEntity.appDisplayName = "Bank SMS";
        existingSmsEntity.createdAt = now;

        // 2. Incoming GPay candidate
        TransactionCandidate gpayCandidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "GPay", "TRISHA R PRABHU paid you ₹1.00", null, now + 2000, "key_gpay_2");
        assertNotNull(gpayCandidate);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(gpayCandidate, Collections.singletonList(existingSmsEntity));

        assertTrue("GPay arriving after Bank SMS must match", result.isMatch());

        // Perform merge
        TransactionReconciliationEngine.enrichAndMerge(existingSmsEntity, gpayCandidate);

        assertEquals("Title must be upgraded to Trisha R Prabhu", "Trisha R Prabhu", existingSmsEntity.title);
        assertEquals(TransactionCandidate.SOURCE_SMS_AND_UPI, existingSmsEntity.detectionSource);
    }

    // ── Test 3: Bank SMS Boilerplate is NOT extracted as merchant ─────────────
    @Test
    public void testBankSmsBoilerplate_NeverBecomesMerchantName() {
        String sms = "A/c *4406 Credited for Rs:1.00 on 24-08-2026 22:20:32 by Mob Bk ref no 623617395775 ... Union Bank of India";
        SmsTransaction parsed = SmsParser.parse("JM-UNIONB-S", sms);
        assertNotNull(parsed);
        assertEquals("Bank Transaction", parsed.getTitle());
        assertNotEquals("A C Credited For Rs 1.00.", parsed.getTitle());
        assertNotEquals("Rs:1.00", parsed.getTitle());
        assertNotEquals("Mob Bk", parsed.getTitle());
    }

    // ── Test 4: Different Persons with Same Amount (MUST NOT MERGE) ───────────
    @Test
    public void testDifferentPersonsSameAmount_MustNotMerge() {
        long now = System.currentTimeMillis();

        TransactionEntity trishaTxn = new TransactionEntity();
        trishaTxn.id = 3;
        trishaTxn.type = "income";
        trishaTxn.title = "Trisha R Prabhu";
        trishaTxn.amount = 1.0;
        trishaTxn.createdAt = now;

        TransactionCandidate shaliniCandidate = new TransactionCandidate();
        shaliniCandidate.setSource(TransactionCandidate.SOURCE_UPI_NOTIFICATION);
        shaliniCandidate.setType("income");
        shaliniCandidate.setAmount(1.0);
        shaliniCandidate.setNormalizedMerchant("Shalini");
        shaliniCandidate.setTimestamp(now + 2000);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(shaliniCandidate, Collections.singletonList(trishaTxn));

        assertFalse("Different people with same amount must NOT be merged", result.isMatch());
    }

    // ── Test 5: Same Person + Same Amount + 10 Minutes Apart (MUST NOT MERGE) ─
    @Test
    public void testSamePersonSameAmountTenMinutesApart_MustNotMerge() {
        long t1 = System.currentTimeMillis();
        long t2 = t1 + (10 * 60 * 1000); // 10 minutes later

        TransactionEntity txn1 = new TransactionEntity();
        txn1.id = 4;
        txn1.type = "income";
        txn1.title = "Trisha R Prabhu";
        txn1.amount = 1.0;
        txn1.createdAt = t1;

        TransactionCandidate txn2 = new TransactionCandidate();
        txn2.setSource(TransactionCandidate.SOURCE_UPI_NOTIFICATION);
        txn2.setType("income");
        txn2.setAmount(1.0);
        txn2.setNormalizedMerchant("Trisha R Prabhu");
        txn2.setTimestamp(t2);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(txn2, Collections.singletonList(txn1));

        assertFalse("Two transactions 10 minutes apart without ref must remain separate", result.isMatch());
    }

    // ── Test 6: Swiggy and Amazon with Same Amount (MUST NOT MERGE) ───────────
    @Test
    public void testSwiggyAndAmazonSameAmount_MustNotMerge() {
        long now = System.currentTimeMillis();

        TransactionEntity swiggyTxn = new TransactionEntity();
        swiggyTxn.id = 5;
        swiggyTxn.type = "expense";
        swiggyTxn.title = "Swiggy";
        swiggyTxn.amount = 500.0;
        swiggyTxn.category = "Food & Dining";
        swiggyTxn.createdAt = now;

        TransactionCandidate amazonCandidate = new TransactionCandidate();
        amazonCandidate.setType("expense");
        amazonCandidate.setAmount(500.0);
        amazonCandidate.setNormalizedMerchant("Amazon");
        amazonCandidate.setCategory("Shopping");
        amazonCandidate.setTimestamp(now + 2000);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(amazonCandidate, Collections.singletonList(swiggyTxn));

        assertFalse("Swiggy and Amazon with same amount must NOT be merged", result.isMatch());
    }

    // ── Test 7: Exact Reference Matching ─────────────────────────────────────
    @Test
    public void testExactReferenceMatching() {
        long now = System.currentTimeMillis();

        TransactionEntity existing = new TransactionEntity();
        existing.id = 6;
        existing.type = "expense";
        existing.title = "Swiggy";
        existing.amount = 220.0;
        existing.sourceReference = "110505969421";
        existing.createdAt = now;

        TransactionCandidate incoming = new TransactionCandidate();
        incoming.setType("expense");
        incoming.setAmount(220.0);
        incoming.setNormalizedMerchant("Swiggy");
        incoming.setReference("110505969421");
        incoming.setTimestamp(now + 1000);

        TransactionReconciliationEngine.ReconciliationResult result =
                TransactionReconciliationEngine.reconcile(incoming, Collections.singletonList(existing));

        assertTrue("Exact reference match must succeed", result.isMatch());
        assertEquals(100, result.getMatchScore());
    }
}
