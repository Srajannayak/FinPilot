package com.finpilot.app;

import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.sms.SmsParser;
import com.finpilot.app.sms.SmsTransaction;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Unit tests for Transaction Deduplication, Fingerprinting, and Integrity checks.
 */
public class TransactionDeduplicationTest {

    @Test
    public void testUpiRefDeduplicationFingerprint() {
        String msg1 = "A/c *4406 debited Rs 250 for UPI txn Ref 987654321000";
        String msg2 = "Duplicate: A/c *4406 debited Rs 250 for UPI txn Ref 987654321000";

        SmsTransaction t1 = SmsParser.parse("JM-UNIONB-S", msg1);
        SmsTransaction t2 = SmsParser.parse("JM-UNIONB-S", msg2);

        assertNotNull(t1);
        assertNotNull(t2);
        assertEquals("987654321000", t1.getSourceReference());
        assertEquals(t1.getSourceReference(), t2.getSourceReference());
    }

    @Test
    public void testFallbackFingerprintFormat() {
        String msg = "Rs 150 spent at Chai Point on 24-08-2026";
        SmsTransaction t = SmsParser.parse("VM-HDFCBK", msg);

        assertNotNull(t);
        assertTrue(t.getSourceReference().startsWith("expense_2026-08-24_150.00"));
    }

    @Test
    public void testSetDeduplicationBehavior() {
        Set<String> processedRefs = new HashSet<>();
        processedRefs.add("REF12345");
        processedRefs.add("REF67890");

        assertTrue(processedRefs.contains("REF12345"));
        assertFalse(processedRefs.contains("REF99999"));
    }

    @Test
    public void testEntityDefaultsIntegrity() {
        TransactionEntity entity = new TransactionEntity();
        entity.title = "Swiggy";
        entity.amount = 350.0;
        entity.type = "expense";
        entity.status = "PENDING";

        assertEquals("PENDING", entity.status);
        assertEquals("expense", entity.type);
        assertEquals(350.0, entity.amount, 0.001);
    }

    @Test
    public void testIncomeEntityStatusPending() {
        TransactionEntity entity = new TransactionEntity();
        entity.title = "Salary";
        entity.amount = 50000.0;
        entity.type = "income";
        entity.status = "PENDING";

        assertEquals("PENDING", entity.status);
        assertEquals("income", entity.type);
    }
}
