package com.finpilot.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.finpilot.app.database.SavingsPlanEntity;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.intelligence.Direction;
import com.finpilot.app.intelligence.FinancialEvidenceClassifier;
import com.finpilot.app.intelligence.FinancialEvidenceClassifier.ClassificationResult;
import com.finpilot.app.intelligence.SavingsPlanEngine;
import com.finpilot.app.intelligence.TransactionEventType;
import com.finpilot.app.sms.SmsParser;
import com.finpilot.app.sms.SmsTransaction;

import org.junit.Test;

/**
 * Unit Test Suite for Savings Plans & Recurring Commitments System.
 * Invariant tested: Money leaving bank for RDs/SIPs/Savings is capital allocation, NOT consumption spending.
 */
public class SavingsAndRecurringCommitmentsTest {

    @Test
    public void testRdDebitClassification() {
        String sms = "Your A/c *4406 is debited Rs. 2,000.00 on 05-Sep-26 towards RD installment. Ref 990182.";
        SmsTransaction candidate = SmsParser.parse("VM-HDFCBK", sms);

        assertNotNull("Candidate should be parsed", candidate);
        assertEquals("Amount must be 2000.0", 2000.0, candidate.getAmount(), 0.01);

        ClassificationResult classification = FinancialEvidenceClassifier.classify(sms, "com.finpilot.app");
        assertEquals("Must be classified as RD_CONTRIBUTION", TransactionEventType.RD_CONTRIBUTION, classification.eventType);
        assertEquals("Direction must be OUTFLOW", Direction.OUTFLOW, classification.direction);
        assertTrue("Must be genuine financial movement", classification.eventType.isFinancialMovement());
        assertTrue("Must be identified as savings or investment", classification.eventType.isSavingsOrInvestment());
        assertFalse("MUST NOT be classified as pure consumption expense", classification.eventType.isPureExpense());
    }

    @Test
    public void testSipDebitClassification() {
        String sms = "SIP payment of ₹5,000 to Zerodha Coin for Nifty 50 Index Fund was successful. UTR 482019.";
        SmsTransaction candidate = SmsParser.parse("VM-ZERODHA", sms);

        assertNotNull("Candidate should be parsed", candidate);
        assertEquals("Amount must be 5000.0", 5000.0, candidate.getAmount(), 0.01);

        ClassificationResult classification = FinancialEvidenceClassifier.classify(sms, "com.finpilot.app");
        assertEquals("Must be classified as SIP_CONTRIBUTION", TransactionEventType.SIP_CONTRIBUTION, classification.eventType);
        assertTrue("Must be identified as savings or investment", classification.eventType.isSavingsOrInvestment());
        assertFalse("MUST NOT be classified as pure consumption expense", classification.eventType.isPureExpense());
    }

    @Test
    public void testInvestmentDebitClassification() {
        String sms = "Rs 10,000.00 debited from account for investment in SBI Mutual Fund. Ref 884729";
        SmsTransaction candidate = SmsParser.parse("AX-SBIINB", sms);

        assertNotNull("Candidate should be parsed", candidate);
        assertEquals(10000.0, candidate.getAmount(), 0.01);

        ClassificationResult classification = FinancialEvidenceClassifier.classify(sms, "com.finpilot.app");
        assertTrue("Must be classified as investment contribution",
                classification.eventType == TransactionEventType.INVESTMENT_CONTRIBUTION ||
                        classification.eventType == TransactionEventType.SIP_CONTRIBUTION);
        assertFalse("MUST NOT be classified as pure consumption expense", classification.eventType.isPureExpense());
    }

    @Test
    public void testInternalTransferClassification() {
        String sms = "INR 15,000.00 transferred to your other a/c XX1049 successfully.";
        SmsTransaction candidate = SmsParser.parse("BW-ICICIB", sms);

        assertNotNull(candidate);
        assertEquals(15000.0, candidate.getAmount(), 0.01);

        ClassificationResult classification = FinancialEvidenceClassifier.classify(sms, "com.finpilot.app");
        assertEquals("Must be classified as INTERNAL_TRANSFER", TransactionEventType.INTERNAL_TRANSFER, classification.eventType);
        assertFalse("MUST NOT be pure expense", classification.eventType.isPureExpense());
        assertTrue("Must be savings/investment/transfer type", classification.eventType.isSavingsOrInvestment());
    }

    @Test
    public void testStandardExpenseRemainsExpense() {
        String sms = "Paid ₹420.00 to Swiggy on 05-Sep-26 via UPI. Ref 104928.";
        SmsTransaction candidate = SmsParser.parse("VM-HDFCBK", sms);

        assertNotNull(candidate);
        assertEquals(420.0, candidate.getAmount(), 0.01);

        ClassificationResult classification = FinancialEvidenceClassifier.classify(sms, "com.finpilot.app");
        assertEquals("Must be classified as EXPENSE", TransactionEventType.EXPENSE, classification.eventType);
        assertTrue("Must be pure expense", classification.eventType.isPureExpense());
        assertFalse("Must NOT be savings or investment", classification.eventType.isSavingsOrInvestment());
    }

    @Test
    public void testSavingsPlanEntityCycleAndProgress() {
        SavingsPlanEntity plan = new SavingsPlanEntity(
                "HDFC Recurring Deposit", "RD", "HDFC Bank", "🏦",
                24000.0, 2000.0, 2000.0, "MONTHLY", "2026-09-05", "2027-08-05"
        );

        assertEquals("Progress should be 8.33%", 8.333, plan.getProgressPercentage(), 0.01);
        assertEquals("Remaining should be 22000", 22000.0, plan.getRemainingAmount(), 0.01);
        assertEquals("Months to complete should be 11", 11, plan.getEstimatedMonthsToComplete());

        String nextCycle = plan.calculateNextCycleDate();
        assertEquals("Next cycle should be 2026-10-05", "2026-10-05", nextCycle);
    }

    @Test
    public void testOverdueAndMissedContributionAlerts() {
        SavingsPlanEntity overduePlan = new SavingsPlanEntity(
                "HDFC RD", "RD", "HDFC", "🏦",
                24000.0, 2000.0, 2000.0, "MONTHLY", "2020-01-01", "2021-01-01"
        );
        assertTrue("Past contribution date should be overdue", overduePlan.isContributionOverdue());

        SavingsPlanEntity futurePlan = new SavingsPlanEntity(
                "Zerodha SIP", "SIP", "Zerodha", "📈",
                50000.0, 5000.0, 5000.0, "MONTHLY", "2099-12-31", "2100-12-31"
        );
        assertFalse("Future contribution date should NOT be overdue", futurePlan.isContributionOverdue());
    }

    @Test
    public void testLedgerExpenseIsolationSemantics() {
        // Invariant: RD, SIP, Investments, and Internal Transfers must never count as pure expense
        TransactionEventType[] savingsTypes = {
                TransactionEventType.RD_CONTRIBUTION,
                TransactionEventType.SIP_CONTRIBUTION,
                TransactionEventType.INVESTMENT_CONTRIBUTION,
                TransactionEventType.SAVINGS_CONTRIBUTION,
                TransactionEventType.SAVINGS_TRANSFER,
                TransactionEventType.INTERNAL_TRANSFER
        };

        for (TransactionEventType type : savingsTypes) {
            assertTrue("Type " + type.name() + " must be financial movement", type.isFinancialMovement());
            assertTrue("Type " + type.name() + " must be savings or investment", type.isSavingsOrInvestment());
            assertFalse("Type " + type.name() + " MUST NOT be pure consumption expense", type.isPureExpense());
        }

        TransactionEventType[] expenseTypes = {
                TransactionEventType.EXPENSE,
                TransactionEventType.BILL_PAYMENT,
                TransactionEventType.RECHARGE,
                TransactionEventType.CASH_WITHDRAWAL
        };

        for (TransactionEventType type : expenseTypes) {
            assertTrue("Type " + type.name() + " must be pure consumption expense", type.isPureExpense());
            assertFalse("Type " + type.name() + " MUST NOT be savings or investment", type.isSavingsOrInvestment());
        }
    }
}
