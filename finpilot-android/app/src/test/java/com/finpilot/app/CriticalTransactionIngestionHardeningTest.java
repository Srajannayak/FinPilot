package com.finpilot.app;

import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.finance.AccountBalanceEngine;
import com.finpilot.app.intelligence.Direction;
import com.finpilot.app.intelligence.FinancialEvidenceClassifier;
import com.finpilot.app.intelligence.PaymentStatus;
import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.intelligence.TransactionEventType;
import com.finpilot.app.intelligence.TransactionReconciliationEngine;
import com.finpilot.app.notification.PaymentNotificationParser;
import com.finpilot.app.sms.SmsParser;
import com.finpilot.app.sms.SmsTransaction;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

/**
 * COMPREHENSIVE TEST SUITE FOR FINPILOT CRITICAL TRANSACTION INGESTION HARDENING.
 * Validates real-world Kuku TV Refund, AutoPay vs Mandate, Airtel Promotions vs Recharges,
 * Hard Non-Merge Invariants, Direction-First Semantic Classification, and Net Spending Metrics.
 */
public class CriticalTransactionIngestionHardeningTest {

    private static final String GPAY_PKG = "com.google.android.apps.nbu.paisa.user";
    private static final String PHONEPE_PKG = "com.phonepe.app";
    private static final String AIRTEL_PKG = "com.myairtelapp";

    // ── Test 1: KUKU TV REFUND PARSING & CLASSIFICATION ────────────────────────
    @Test
    public void test01_KukuTvRefundParsingAndClassification() {
        long now = System.currentTimeMillis();
        String notificationText = "Kuku TV refunded ₹699";

        TransactionCandidate candidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", notificationText, null, now, "key_kuku_refund");

        assertNotNull("Candidate should not be null for valid refund notification", candidate);
        assertEquals("Refund must be classified as income/inflow in ledger", "income", candidate.getType());
        assertEquals("Direction must be INFLOW", Direction.INFLOW, candidate.getDirection());
        assertEquals("Event type must be REFUND", TransactionEventType.REFUND.name(), candidate.getEventType());
        assertEquals("Refund amount must be 699.0", 699.0, candidate.getAmount(), 0.001);
        assertEquals("Merchant should be normalized to Kuku Tv", "Kuku Tv", candidate.getNormalizedMerchant());
        assertEquals("Payment status must be COMPLETED", PaymentStatus.COMPLETED.name(), candidate.getPaymentStatus());
        assertTrue("Evidence score must be high (>=80)", candidate.getFinancialEvidenceScore() >= 80);
        assertEquals("Category must be Refund", "Refund", candidate.getCategory());
        assertEquals("Intent must be REFUND", "REFUND", candidate.getTransactionIntent());
    }

    // ── Test 2: EXPENSE FOLLOWED BY REFUND (SEPARATE TRANSACTIONS & NON-MERGE) ──
    @Test
    public void test02_ExpenseFollowedByRefund_SeparateTransactionsAndReconciliation() {
        long day1 = System.currentTimeMillis() - 86400000L; // Yesterday
        long day2 = System.currentTimeMillis();              // Today

        // Original Expense
        TransactionEntity originalExpense = new TransactionEntity();
        originalExpense.id = 101;
        originalExpense.type = "expense";
        originalExpense.eventType = "EXPENSE";
        originalExpense.amount = 699.0;
        originalExpense.title = "Kuku Tv";
        originalExpense.category = "Entertainment";
        originalExpense.paymentStatus = "COMPLETED";
        originalExpense.createdAt = day1;

        // Refund arrives next day
        TransactionCandidate refundCandidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Kuku TV refunded ₹699", null, day2, "key_refund_kuku");

        assertNotNull(refundCandidate);

        // Reconciliation Hard Rule: calculateMatchScore must return 0 (EXPENSE vs REFUND)
        int matchScore = TransactionReconciliationEngine.calculateMatchScore(refundCandidate, originalExpense);
        assertEquals("EXPENSE and REFUND must NEVER merge (match score must be 0)", 0, matchScore);

        // Refund links to original expense via relatedTransactionId
        refundCandidate.setRelatedTransactionId(originalExpense.id);
        assertEquals(Long.valueOf(101), refundCandidate.getRelatedTransactionId());

        // Verify Financial Accounting Metrics
        double grossSpending = AccountBalanceEngine.calculateGrossSpending(originalExpense.amount);
        double totalRefunds = refundCandidate.getAmount();
        double netSpending = AccountBalanceEngine.calculateNetSpending(grossSpending, totalRefunds);
        double netSavings = AccountBalanceEngine.calculateNetSavingsWithRefunds(0.0, totalRefunds, grossSpending);

        assertEquals("Gross spending is ₹699", 699.0, grossSpending, 0.001);
        assertEquals("Total refunds is ₹699", 699.0, totalRefunds, 0.001);
        assertEquals("Net spending is ₹0 after full refund", 0.0, netSpending, 0.001);
        assertEquals("Net savings delta is ₹0", 0.0, netSavings, 0.001);
    }

    // ── Test 3: AUTOPAY MANDATE SETUP REJECTION ───────────────────────────────
    @Test
    public void test03_AutoPayMandateSetupRejection() {
        long now = System.currentTimeMillis();

        String[] mandateMessages = {
                "AutoPay mandate created for Netflix ₹649/month",
                "Mandate approved for ₹499 per month for Hotstar",
                "AutoPay set up successfully for Spotify ₹119",
                "E-mandate created for ₹1,500 towards SIP"
        };

        for (String msg : mandateMessages) {
            TransactionCandidate candidate = PaymentNotificationParser.parse(
                    null, GPAY_PKG, "Google Pay", msg, null, now, "key_mandate");
            assertNull("AutoPay mandate setup must NOT create a transaction: " + msg, candidate);

            FinancialEvidenceClassifier.ClassificationResult result =
                    FinancialEvidenceClassifier.classify(msg, GPAY_PKG);
            assertFalse("Mandate creation is not a financial movement", result.isFinancialMovement);
            assertEquals("Event type must be AUTOPAY_MANDATE", TransactionEventType.AUTOPAY_MANDATE, result.eventType);
        }
    }

    // ── Test 4: AUTOPAY EXECUTION ACCEPTANCE ──────────────────────────────────
    @Test
    public void test04_AutoPayExecutionAcceptance() {
        long now = System.currentTimeMillis();

        String[] executionMessages = {
                "AutoPay payment of ₹699 was debited for Netflix",
                "AutoPay executed: ₹499 debited for Hotstar",
                "AutoPay payment of ₹119 to Spotify successful"
        };

        for (String msg : executionMessages) {
            TransactionCandidate candidate = PaymentNotificationParser.parse(
                    null, GPAY_PKG, "Google Pay", msg, null, now, "key_autopay_exec");
            assertNotNull("AutoPay execution MUST create a transaction: " + msg, candidate);
            assertEquals("expense", candidate.getType());
            assertEquals(PaymentStatus.COMPLETED.name(), candidate.getPaymentStatus());
            assertTrue(candidate.getAmount() > 0);
            assertTrue(candidate.getFinancialEvidenceScore() >= 80);
        }
    }

    // ── Test 5: AIRTEL PROMOTIONAL NOTIFICATION REJECTION ─────────────────────
    @Test
    public void test05_AirtelPromotionalNotificationRejection() {
        long now = System.currentTimeMillis();

        String[] promoNotifications = {
                "Airtel: Recharge with ₹399 plan and get unlimited 5G data for 28 days",
                "Special offer: Get ₹50 cashback on recharge of ₹299",
                "Pre-approved personal loan of ₹2,00,000 available at 10.5% interest. Apply now!",
                "Get flat ₹100 off on your next Swiggy order using Airtel Payments Bank"
        };

        for (String promo : promoNotifications) {
            TransactionCandidate candidate = PaymentNotificationParser.parse(
                    null, AIRTEL_PKG, "Airtel Thanks", promo, null, now, "key_airtel_promo");
            assertNull("Promotional notification must be rejected: " + promo, candidate);

            FinancialEvidenceClassifier.ClassificationResult result =
                    FinancialEvidenceClassifier.classify(promo, AIRTEL_PKG);
            assertFalse("Promotion is not a financial movement", result.isFinancialMovement);
        }

        // Also verify bank SMS promotional rejection
        SmsTransaction smsPromo = SmsParser.parse("AD-AIRTEL", "Airtel: Recharge with Rs. 399 plan and get unlimited 5G data for 28 days");
        assertNull("Promotional SMS must be rejected", smsPromo);
    }

    // ── Test 6: AIRTEL ACTUAL RECHARGE ACCEPTANCE ─────────────────────────────
    @Test
    public void test06_AirtelActualRechargeAcceptance() {
        long now = System.currentTimeMillis();

        String[] rechargeMessages = {
                "Recharge of ₹399 successful for Airtel mobile 9876543210",
                "Payment of ₹399 for Airtel Prepaid successful",
                "You paid ₹399 to Airtel for mobile recharge"
        };

        for (String msg : rechargeMessages) {
            TransactionCandidate candidate = PaymentNotificationParser.parse(
                    null, AIRTEL_PKG, "Airtel Thanks", msg, null, now, "key_airtel_recharge");
            assertNotNull("Actual recharge MUST be accepted: " + msg, candidate);
            assertEquals("expense", candidate.getType());
            assertEquals(399.0, candidate.getAmount(), 0.001);
            assertEquals("Bills & Utilities", candidate.getCategory());
            assertEquals(PaymentStatus.COMPLETED.name(), candidate.getPaymentStatus());
        }
    }

    // ── Test 7: GOOGLE PAY + BANK SMS RECONCILIATION (TRUE DUPLICATE) ─────────
    @Test
    public void test07_GooglePayPlusBankSmsReconciliation_TrueDuplicate() {
        long now = System.currentTimeMillis();

        // 1. Google Pay Notification: "You paid ₹220 to Swiggy"
        TransactionCandidate gpayCandidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "You paid ₹220 to Swiggy", null, now, "key_swiggy_gpay");
        assertNotNull(gpayCandidate);
        assertEquals("expense", gpayCandidate.getType());
        assertEquals(220.0, gpayCandidate.getAmount(), 0.001);
        assertEquals("Swiggy", gpayCandidate.getNormalizedMerchant());

        // Existing entity created from GPay
        TransactionEntity existing = new TransactionEntity();
        existing.id = 501;
        existing.type = gpayCandidate.getType();
        existing.eventType = "EXPENSE";
        existing.paymentStatus = "COMPLETED";
        existing.title = gpayCandidate.getNormalizedMerchant();
        existing.amount = gpayCandidate.getAmount();
        existing.category = gpayCandidate.getCategory();
        existing.date = gpayCandidate.getDate();
        existing.detectionSource = TransactionCandidate.SOURCE_UPI_NOTIFICATION;
        existing.appDisplayName = "Google Pay";
        existing.createdAt = now;

        // 2. Bank SMS arrives 10 seconds later:
        String sms = "A/C *1234 debited by Rs 220.00 on 24-Aug-24. UPI Ref 423819283123. Fvg: SWIGGY";
        SmsTransaction smsTxn = SmsParser.parse("JM-HDFCBK", sms);
        assertNotNull(smsTxn);

        TransactionCandidate smsCandidate = new TransactionCandidate();
        smsCandidate.setSource(TransactionCandidate.SOURCE_SMS);
        smsCandidate.setAppDisplayName("Bank SMS");
        smsCandidate.setType(smsTxn.getType());
        smsCandidate.setEventType(smsTxn.getEventType());
        smsCandidate.setPaymentStatus(smsTxn.getPaymentStatus());
        smsCandidate.setAmount(smsTxn.getAmount());
        smsCandidate.setRawMerchant(smsTxn.getTitle());
        smsCandidate.setNormalizedMerchant(smsTxn.getTitle());
        smsCandidate.setReference("423819283123");
        smsCandidate.setTimestamp(now + 10000);

        // Check match score
        int matchScore = TransactionReconciliationEngine.calculateMatchScore(smsCandidate, existing);
        assertTrue("True duplicate must achieve high match score (>=80), got: " + matchScore, matchScore >= 80);

        // Enrich and Merge
        TransactionReconciliationEngine.enrichAndMerge(existing, smsCandidate);
        assertEquals("Detection source must be merged", TransactionCandidate.SOURCE_SMS_AND_UPI, existing.detectionSource);
        assertEquals("High-quality merchant name preserved", "Swiggy", existing.title);
        assertEquals("Reference extracted and preserved", "423819283123", existing.sourceReference);
    }

    // ── Test 8: HARD NON-MERGE: EXPENSE VS REFUND ─────────────────────────────
    @Test
    public void test08_HardNonMerge_ExpenseVsRefund() {
        TransactionEntity existingExpense = new TransactionEntity();
        existingExpense.id = 601;
        existingExpense.type = "expense";
        existingExpense.eventType = "EXPENSE";
        existingExpense.paymentStatus = "COMPLETED";
        existingExpense.amount = 500.0;
        existingExpense.title = "Amazon";
        existingExpense.createdAt = System.currentTimeMillis();

        TransactionCandidate refundCandidate = new TransactionCandidate();
        refundCandidate.setType("income");
        refundCandidate.setEventType("REFUND");
        refundCandidate.setDirection(Direction.INFLOW);
        refundCandidate.setPaymentStatus("COMPLETED");
        refundCandidate.setAmount(500.0);
        refundCandidate.setNormalizedMerchant("Amazon");
        refundCandidate.setTimestamp(System.currentTimeMillis() + 1000);

        int score = TransactionReconciliationEngine.calculateMatchScore(refundCandidate, existingExpense);
        assertEquals("EXPENSE and REFUND must return 0 match score", 0, score);
    }

    // ── Test 9: HARD NON-MERGE: DIFFERENT PERSONS / MERCHANTS ─────────────────
    @Test
    public void test09_HardNonMerge_DifferentPersonsOrMerchants() {
        long now = System.currentTimeMillis();

        TransactionEntity swiggyExpense = new TransactionEntity();
        swiggyExpense.id = 701;
        swiggyExpense.type = "expense";
        swiggyExpense.eventType = "EXPENSE";
        swiggyExpense.amount = 100.0;
        swiggyExpense.title = "Swiggy";
        swiggyExpense.createdAt = now;

        TransactionCandidate zomatoCandidate = new TransactionCandidate();
        zomatoCandidate.setType("expense");
        zomatoCandidate.setEventType("EXPENSE");
        zomatoCandidate.setAmount(100.0);
        zomatoCandidate.setNormalizedMerchant("Zomato");
        zomatoCandidate.setTimestamp(now + 2000); // 2s later

        int score = TransactionReconciliationEngine.calculateMatchScore(zomatoCandidate, swiggyExpense);
        assertEquals("Different specific merchants must NEVER merge", 0, score);
    }

    // ── Test 10: HARD NON-MERGE: FAILED VS COMPLETED ──────────────────────────
    @Test
    public void test10_HardNonMerge_FailedVsCompleted() {
        long now = System.currentTimeMillis();

        String failedNotif = "Payment of ₹500 to Swiggy failed due to bank server issue";
        TransactionCandidate failedCandidate = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", failedNotif, null, now, "key_failed");

        assertNull("Failed payments must not produce completed candidates", failedCandidate);

        FinancialEvidenceClassifier.ClassificationResult result =
                FinancialEvidenceClassifier.classify(failedNotif, GPAY_PKG);
        assertEquals("Payment status must be FAILED", PaymentStatus.FAILED, result.paymentStatus);
        assertFalse("Failed payment is not an active financial movement", result.isFinancialMovement);
    }

    // ── Test 11: PERSON-TO-PERSON INFLOW VS OUTFLOW ───────────────────────────
    @Test
    public void test11_PersonToPersonInflowVsOutflow() {
        long now = System.currentTimeMillis();

        // Inflow
        TransactionCandidate inflow = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Trisha R Prabhu paid you ₹500", null, now, "key_inflow");
        assertNotNull(inflow);
        assertEquals("income", inflow.getType());
        assertEquals(Direction.INFLOW, inflow.getDirection());
        assertEquals(500.0, inflow.getAmount(), 0.001);
        assertEquals("Trisha R Prabhu", inflow.getNormalizedMerchant());

        // Outflow
        TransactionCandidate outflow = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "You paid ₹500 to Trisha R Prabhu", null, now + 1000, "key_outflow");
        assertNotNull(outflow);
        assertEquals("expense", outflow.getType());
        assertEquals(Direction.OUTFLOW, outflow.getDirection());
        assertEquals(500.0, outflow.getAmount(), 0.001);
        assertEquals("Trisha R Prabhu", outflow.getNormalizedMerchant());

        // Inflow and Outflow cannot merge
        TransactionEntity existingInflow = new TransactionEntity();
        existingInflow.type = "income";
        existingInflow.amount = 500.0;
        existingInflow.title = "Trisha R Prabhu";
        existingInflow.createdAt = now;

        int score = TransactionReconciliationEngine.calculateMatchScore(outflow, existingInflow);
        assertEquals("Opposite directions must NEVER merge", 0, score);
    }

    // ── Test 12: BANK SMS BOILERPLATE NEVER BECOMES TITLE ─────────────────────
    @Test
    public void test12_BankSmsBoilerplateNeverBecomesTitle() {
        String[] boilerplateSms = {
                "Your A/C ending 4567 is credited for Rs 1,000 on 24-Aug-24 by UPI/523912984123",
                "A/c *4406 Credited for Rs:1.00 on 24-08-2026 22:20:32 by Mob Bk ref no 623617395775 ... Union Bank of India",
                "A/c 1234 debited by Rs 500.00 on 24-Aug-24 via UPI Ref 123456789012"
        };

        for (String sms : boilerplateSms) {
            SmsTransaction txn = SmsParser.parse("JM-UNIONB-S", sms);
            assertNotNull(txn);
            String title = txn.getTitle();
            assertFalse("Title must not start with A/C: " + title, title.toLowerCase().startsWith("a/c"));
            assertFalse("Title must not start with Credited For: " + title, title.toLowerCase().startsWith("credited"));
            assertFalse("Title must not start with Debited For: " + title, title.toLowerCase().startsWith("debited"));
            assertTrue("Title should be neutral Bank Transaction or specific merchant",
                    title.equals("Bank Transaction") || title.equals("UPI Transaction"));
        }
    }

    // ── Test 13: DIRECTION EVALUATED BEFORE PARSING ───────────────────────────
    @Test
    public void test13_DirectionEvaluatedBeforeParsing() {
        FinancialEvidenceClassifier.ClassificationResult r1 =
                FinancialEvidenceClassifier.classify("Received ₹1,000 from Dad for rent", GPAY_PKG);
        assertEquals(Direction.INFLOW, r1.direction);
        assertTrue(r1.isFinancialMovement);

        FinancialEvidenceClassifier.ClassificationResult r2 =
                FinancialEvidenceClassifier.classify("₹699 credited back by merchant", GPAY_PKG);
        assertEquals(Direction.INFLOW, r2.direction);
        assertEquals(TransactionEventType.REFUND, r2.eventType);
        assertTrue(r2.isFinancialMovement);

        FinancialEvidenceClassifier.ClassificationResult r3 =
                FinancialEvidenceClassifier.classify("Debited with ₹250 for Uber ride", GPAY_PKG);
        assertEquals(Direction.OUTFLOW, r3.direction);
        assertEquals(TransactionEventType.EXPENSE, r3.eventType);
        assertTrue(r3.isFinancialMovement);

        FinancialEvidenceClassifier.ClassificationResult r4 =
                FinancialEvidenceClassifier.classify("Check your available balance of ₹15,000", GPAY_PKG);
        assertFalse("Balance check must not be financial movement", r4.isFinancialMovement);
        assertEquals(Direction.NONE, r4.direction);
    }

    // ── Test 14: NET SPENDING & FINANCIAL METRICS INTEGRITY ────────────────────
    @Test
    public void test14_NetSpendingAndFinancialMetricsIntegrity() {
        double initialBalance = 10_000.0;
        double salaryIncome = 5_000.0;
        double shoppingExpense = 2_000.0;
        double shoppingRefund = 500.0;

        // Current Bank Balance = Initial + Total Income (including refund) - Total Expenses
        double currentBalance = AccountBalanceEngine.calculateCurrentBalance(
                initialBalance, salaryIncome + shoppingRefund, shoppingExpense);
        assertEquals("Current balance is ₹13,500", 13_500.0, currentBalance, 0.001);

        // Gross Spending = ₹2,000
        double grossSpending = AccountBalanceEngine.calculateGrossSpending(shoppingExpense);
        assertEquals("Gross spending is ₹2,000", 2_000.0, grossSpending, 0.001);

        // Net Spending = Gross Spending - Total Refunds = ₹1,500
        double netSpending = AccountBalanceEngine.calculateNetSpending(grossSpending, shoppingRefund);
        assertEquals("Net spending is ₹1,500", 1_500.0, netSpending, 0.001);

        // Net Savings = (Salary + Refund) - Gross Expense = ₹3,500
        double netSavings = AccountBalanceEngine.calculateNetSavingsWithRefunds(salaryIncome, shoppingRefund, shoppingExpense);
        assertEquals("Net savings is ₹3,500", 3_500.0, netSavings, 0.001);
    }

    // ── Test 15: DATABASE SCHEMA V5 ENTITY DEFAULTS ───────────────────────────
    @Test
    public void test15_DatabaseSchemaV5EntityDefaults() {
        TransactionEntity entity = new TransactionEntity();
        assertEquals("Default eventType must be EXPENSE", "EXPENSE", entity.eventType);
        assertEquals("Default paymentStatus must be COMPLETED", "COMPLETED", entity.paymentStatus);
        assertEquals("Default financialEvidenceScore must be 80", 80, entity.financialEvidenceScore);

        // Verify MIGRATION_4_5 is instantiated and configured
        assertNotNull("MIGRATION_4_5 must exist", LocalTransactionDatabase.MIGRATION_4_5);
        assertEquals("Migration start version 4", 4, LocalTransactionDatabase.MIGRATION_4_5.startVersion);
        assertEquals("Migration end version 5", 5, LocalTransactionDatabase.MIGRATION_4_5.endVersion);
    }
}
