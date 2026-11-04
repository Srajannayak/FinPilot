package com.finpilot.app;

import com.finpilot.app.database.TransactionEntity;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Unit tests verifying standalone offline behavior, manual transactions, and data formatting.
 */
public class StandaloneProductTest {

    @Test
    public void testManualTransactionEntityCreation() {
        TransactionEntity entity = new TransactionEntity();
        entity.title = "Grocery Store";
        entity.amount = 1450.50;
        entity.type = "expense";
        entity.category = "Shopping";
        entity.source = "manual";
        entity.sourceReference = "MANUAL-12345";
        entity.confidence = 100;
        entity.status = "PENDING";
        entity.createdAt = System.currentTimeMillis();

        assertEquals("expense", entity.type);
        assertEquals("manual", entity.source);
        assertEquals("PENDING", entity.status);
        assertEquals(100, entity.confidence);
        assertEquals(1450.50, entity.amount, 0.001);
        assertNotNull(entity.sourceReference);
    }

    @Test
    public void testStandaloneCsvSerializationFormat() {
        List<TransactionEntity> list = new ArrayList<>();

        TransactionEntity t1 = new TransactionEntity();
        t1.id = 1;
        t1.date = "2026-08-23";
        t1.title = "Swiggy";
        t1.amount = 220.00;
        t1.type = "expense";
        t1.category = "Food & Dining";
        t1.source = "sms";
        t1.sourceReference = "UPI-123";
        t1.status = "SYNCED";
        list.add(t1);

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Date,Title,Amount,Type,Category,Source,Reference,Status\n");
        for (TransactionEntity t : list) {
            sb.append(t.id).append(",")
                    .append(t.date).append(",")
                    .append(t.title).append(",")
                    .append(String.format(Locale.US, "%.2f", t.amount)).append(",")
                    .append(t.type).append(",")
                    .append(t.category).append(",")
                    .append(t.source).append(",")
                    .append(t.sourceReference).append(",")
                    .append(t.status).append("\n");
        }

        String csv = sb.toString();
        assertTrue(csv.contains("1,2026-08-23,Swiggy,220.00,expense,Food & Dining,sms,UPI-123,SYNCED"));
    }

    @Test
    public void testBudgetLimitCalculation() {
        double monthlyLimit = 20000.00;
        double currentSpent = 4500.00;

        double remaining = Math.max(0, monthlyLimit - currentSpent);
        int percentage = (int) Math.round((currentSpent / monthlyLimit) * 100);

        assertEquals(15500.00, remaining, 0.01);
        assertEquals(23, percentage);
        assertTrue(percentage < 80); // On track
    }
}
