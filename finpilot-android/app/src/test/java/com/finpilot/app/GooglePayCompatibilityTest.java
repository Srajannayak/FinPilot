package com.finpilot.app;

import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.notification.NotificationEvent;
import com.finpilot.app.notification.PaymentNotificationParser;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

/**
 * Exhaustive test suite for Google Pay notification parsing and real-world edge cases.
 */
public class GooglePayCompatibilityTest {

    private static final String GPAY_PKG = "com.google.android.apps.nbu.paisa.user";

    // ── 1. EXACT Real-World Test: "TRISHA R PRABHU paid you ₹1.00" ───────────
    @Test
    public void testGPay_ExactRealWorld_TrishaPaidYouOneRupee() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "GPay", "TRISHA R PRABHU paid you ₹1.00\nTap to view.", null, 1724500000000L, "gpay_trisha_1");

        assertNotNull("Real GPay payment notification must be parsed", c);
        assertEquals("Direction must be INCOME", "income", c.getType());
        assertEquals("Amount must be exactly 1.00", 1.00, c.getAmount(), 0.001);
        assertEquals("Sender name must be Trisha R Prabhu", "Trisha R Prabhu", c.getNormalizedMerchant());
        assertEquals("Google Pay", c.getAppDisplayName());
        assertNull("Reference must be null when GPay notification does not include one", c.getReference());
        assertNotEquals("Must NOT falsely guess Food for personal name", "Food & Dining", c.getCategory());
        assertNotEquals("Must NOT produce hardcoded 500", 500.0, c.getAmount(), 0.001);
        assertNotEquals("Must NOT produce hardcoded Rahul Kumar", "Rahul Kumar", c.getNormalizedMerchant());
    }

    // ── 2. "Rahul Kumar sent you ₹500" ───────────────────────────────────────
    @Test
    public void testGPay_RahulKumarSentYou500() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Rahul Kumar sent you ₹500", null, 1724500000000L, "gpay_rahul_500");

        assertNotNull(c);
        assertEquals("income", c.getType());
        assertEquals(500.0, c.getAmount(), 0.001);
        assertEquals("Rahul Kumar", c.getNormalizedMerchant());
    }

    // ── 3. "₹1,000 received from Amit" ───────────────────────────────────────
    @Test
    public void testGPay_ReceivedFromAmit() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "₹1,000 received from Amit", null, 1724500000000L, "gpay_amit_1000");

        assertNotNull(c);
        assertEquals("income", c.getType());
        assertEquals(1000.0, c.getAmount(), 0.001);
        assertEquals("Amit", c.getNormalizedMerchant());
    }

    // ── 4. "You paid ₹220 to Swiggy" ─────────────────────────────────────────
    @Test
    public void testGPay_YouPaidToSwiggy() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "You paid ₹220 to Swiggy", null, 1724500000000L, "gpay_swiggy_220");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(220.0, c.getAmount(), 0.001);
        assertEquals("Swiggy", c.getNormalizedMerchant());
        assertEquals("Food & Dining", c.getCategory());
    }

    // ── 5. "Paid ₹500 to Amazon" ─────────────────────────────────────────────
    @Test
    public void testGPay_PaidToAmazon() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid ₹500 to Amazon", null, 1724500000000L, "gpay_amazon_500");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(500.0, c.getAmount(), 0.001);
        assertEquals("Amazon", c.getNormalizedMerchant());
        assertEquals("Shopping", c.getCategory());
    }

    // ── 6. "₹300 paid to Rahul" ──────────────────────────────────────────────
    @Test
    public void testGPay_AmountPaidToRahul() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "₹300 paid to Rahul", null, 1724500000000L, "gpay_rahul_300");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(300.0, c.getAmount(), 0.001);
        assertEquals("Rahul", c.getNormalizedMerchant());
    }

    // ── 7. "Paid ₹1 to Test Merchant" ────────────────────────────────────────
    @Test
    public void testGPay_SmallAmount_OneRupee() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid ₹1 to Test Merchant", null, 1724500000000L, "gpay_small_1");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(1.0, c.getAmount(), 0.001);
        assertEquals("Test Merchant", c.getNormalizedMerchant());
    }

    // ── 8. "₹1,25,000.50 paid to merchant" ───────────────────────────────────
    @Test
    public void testGPay_IndianCommaLargeAmount() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "₹1,25,000.50 paid to Reliance Retail", null, 1724500000000L, "gpay_large");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(125000.50, c.getAmount(), 0.001);
        assertEquals("Reliance Retail", c.getNormalizedMerchant());
        assertEquals("Shopping", c.getCategory());
    }

    // ── 9. "Paid Rs. 220 to Chai Point" ──────────────────────────────────────
    @Test
    public void testGPay_RsFormat() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid Rs. 220 to Chai Point", null, 1724500000000L, "gpay_rs_220");

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(220.0, c.getAmount(), 0.001);
        assertEquals("Chai Point", c.getNormalizedMerchant());
    }

    // ── 10. Multi-field extras (Title="Swiggy", Text="Paid ₹220") ───────────
    @Test
    public void testGPay_MultiFieldExtras() {
        NotificationEvent event = new NotificationEvent(
                GPAY_PKG,
                "Swiggy",
                "Paid ₹220",
                "Paid ₹220 using HDFC Bank account **4406. Ref: 110505969421",
                "Google Pay",
                null,
                null,
                "Paid ₹220 to Swiggy",
                Arrays.asList("Paid ₹220", "Completed"),
                "gpay_payment_channel",
                "event",
                1724500000000L,
                "notif_multi_1"
        );

        TransactionCandidate c = PaymentNotificationParser.parse(null, event);

        assertNotNull(c);
        assertEquals("expense", c.getType());
        assertEquals(220.0, c.getAmount(), 0.001);
        assertEquals("Swiggy", c.getNormalizedMerchant());
        assertEquals("Food & Dining", c.getCategory());
        assertEquals("110505969421", c.getReference());
    }

    // ── Negative Tests: Rejections ────────────────────────────────────────────

    @Test
    public void testGPay_Reject_Otp() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "OTP ₹500 for login code 847291. Do not share.", null, 1724500000000L, "rej_otp");
        assertNull("OTP message must be rejected", c);
    }

    @Test
    public void testGPay_Reject_Promo() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay Rewards", "Win cashback up to ₹500 on your next electricity bill!", null, 1724500000000L, "rej_promo");
        assertNull("Promo message must be rejected", c);
    }

    @Test
    public void testGPay_Reject_FailedPayment() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Payment failed ₹500 to Swiggy. Amount was not debited.", null, 1724500000000L, "rej_failed");
        assertNull("Failed payment must be rejected", c);
    }

    @Test
    public void testGPay_Reject_BalanceInquiry() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Your account balance is ₹500", null, 1724500000000L, "rej_bal");
        assertNull("Balance inquiry must be rejected", c);
    }

    @Test
    public void testGPay_Reject_PaymentRequest() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Rahul requested ₹200. Complete your payment.", null, 1724500000000L, "rej_req");
        assertNull("Payment request must be rejected", c);
    }

    @Test
    public void testGPay_Reject_NonFinancialChat() {
        TransactionCandidate c = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Rahul Kumar", "Hey, are you free this evening?", null, 1724500000000L, "rej_chat");
        assertNull("Non-financial chat must be rejected", c);
    }
}
