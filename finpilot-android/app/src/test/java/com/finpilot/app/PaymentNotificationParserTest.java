package com.finpilot.app;

import com.finpilot.app.intelligence.TransactionCandidate;
import com.finpilot.app.notification.PaymentNotificationParser;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit Test Suite for PaymentNotificationParser.
 * Tests financial notification extraction across Google Pay, PhonePe, Paytm, BHIM,
 * and robust rejection of OTPs, promos, failed transactions, and malformed inputs.
 */
public class PaymentNotificationParserTest {

    private static final String GPAY_PKG    = "com.google.android.apps.nbu.paisa.user";
    private static final String PHONEPE_PKG = "com.phonepe.app";
    private static final String PAYTM_PKG   = "net.one97.paytm";
    private static final String BHIM_PKG    = "in.org.npci.upiapp";
    private static final String UNKNOWN_PKG = "com.random.app";

    // ── Test A: UPI Expense Notification ──────────────────────────────────────
    @Test
    public void testUpiExpenseNotification_Generic() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, BHIM_PKG, "BHIM UPI", "Paid ₹350.00 to Chai Point successfully. UPI Ref: 987654321000",
                null, 1724450000000L, "key_1");

        assertNotNull("UPI expense notification must be parsed", result);
        assertEquals("expense", result.getType());
        assertEquals(350.0, result.getAmount(), 0.001);
        assertEquals("Chai Point", result.getNormalizedMerchant());
        assertEquals("Food & Dining", result.getCategory());
        assertEquals("987654321000", result.getReference());
        assertTrue(result.getConfidence() >= 80);
    }

    // ── Test B: UPI Income Notification ───────────────────────────────────────
    @Test
    public void testUpiIncomeNotification() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Received ₹1,500.00 from Rahul Kumar. Ref No: 112233445566",
                null, 1724450000000L, "key_2");

        assertNotNull("UPI income notification must be parsed", result);
        assertEquals("income", result.getType());
        assertEquals(1500.0, result.getAmount(), 0.001);
        assertEquals("Rahul Kumar", result.getNormalizedMerchant());
        assertEquals("112233445566", result.getReference());
    }

    // ── Test C: Google Pay Notification ───────────────────────────────────────
    @Test
    public void testGooglePayNotification_Swiggy() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid ₹220 to Swiggy",
                null, 1724450000000L, "key_gpay_1");

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(220.0, result.getAmount(), 0.001);
        assertEquals("Swiggy", result.getNormalizedMerchant());
        assertEquals("Food & Dining", result.getCategory());
        assertEquals("Google Pay", result.getAppDisplayName());
    }

    // ── Test D: PhonePe Notification ──────────────────────────────────────────
    @Test
    public void testPhonePeNotification_Uber() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, PHONEPE_PKG, "PhonePe", "Payment of ₹185 to Uber India successful. Txn ID: T24082412345",
                null, 1724450000000L, "key_phonepe_1");

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(185.0, result.getAmount(), 0.001);
        assertEquals("Uber", result.getNormalizedMerchant());
        assertEquals("Transport", result.getCategory());
        assertEquals("T24082412345", result.getReference());
        assertEquals("PhonePe", result.getAppDisplayName());
    }

    // ── Test E: Paytm Notification ────────────────────────────────────────────
    @Test
    public void testPaytmNotification_ApolloPharmacy() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, PAYTM_PKG, "Paytm", "Money sent to Apollo Pharmacy ₹450.00 UPI Ref: 334455667788",
                null, 1724450000000L, "key_paytm_1");

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(450.0, result.getAmount(), 0.001);
        assertEquals("Apollo Pharmacy", result.getNormalizedMerchant());
        assertEquals("Healthcare", result.getCategory());
        assertEquals("334455667788", result.getReference());
        assertEquals("Paytm", result.getAppDisplayName());
    }

    // ── Test T: OTP Notification Rejection ────────────────────────────────────
    @Test
    public void testOtpNotificationRejection() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Your OTP for login is 481920. Do not share with anyone.",
                null, 1724450000000L, "key_otp");

        assertNull("OTP notification must be rejected", result);
    }

    // ── Test U: Promotional Notification Rejection ────────────────────────────
    @Test
    public void testPromotionalNotificationRejection() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, PHONEPE_PKG, "Special Offer", "Get pre-approved loan up to ₹5,00,000 instantly! Apply now.",
                null, 1724450000000L, "key_promo_1");

        assertNull("Loan offer notification must be rejected", result);

        TransactionCandidate result2 = PaymentNotificationParser.parse(
                null, PAYTM_PKG, "Cashback Alert", "Recharge now and get up to ₹50 cashback! Limited period offer.",
                null, 1724450000000L, "key_promo_2");

        assertNull("Promotional recharge offer must be rejected", result2);
    }

    // ── Test V: Cashback Advertisement Rejection ──────────────────────────────
    @Test
    public void testCashbackAdRejection() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay Rewards", "Win cashback up to ₹500 on your next electricity bill payment.",
                null, 1724450000000L, "key_cashback_ad");

        assertNull("Cashback advertisement must be rejected", result);
    }

    // ── Test W: Failed Payment Rejection ──────────────────────────────────────
    @Test
    public void testFailedPaymentRejection() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Payment failed for ₹500 to Zomato. Money was not debited.",
                null, 1724450000000L, "key_failed");

        assertNull("Failed payment must be rejected", result);
    }

    // ── Test X: Pending Request Rejection ─────────────────────────────────────
    @Test
    public void testPendingRequestRejection() {
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, PHONEPE_PKG, "PhonePe", "Rahul Kumar requested ₹200. Complete your payment.",
                null, 1724450000000L, "key_req");

        assertNull("Incomplete request to pay must be rejected", result);
    }

    // ── Test Y: Notification Evolution / Update ───────────────────────────────
    @Test
    public void testNotificationEvolution() {
        // Initial state: Processing / request
        TransactionCandidate step1 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Payment processing for ₹300...",
                null, 1724450000000L, "evolve_key_1");
        // May be null or candidate with no amount

        // Final state: Payment successful
        TransactionCandidate step2 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Payment of ₹300 to Domino's Pizza successful. Ref: 9988776655",
                null, 1724450005000L, "evolve_key_1");

        assertNotNull(step2);
        assertEquals(300.0, step2.getAmount(), 0.001);
        assertEquals("Domino's Pizza", step2.getNormalizedMerchant());
        assertEquals("Food & Dining", step2.getCategory());
        assertEquals("9988776655", step2.getReference());
    }

    // ── Test Z: Duplicate Notification Delivery ───────────────────────────────
    @Test
    public void testDuplicateNotificationDelivery() {
        TransactionCandidate t1 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid ₹120 to Chai Point. UPI Ref: 123456789012",
                null, 1724450000000L, "dup_key");

        TransactionCandidate t2 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Google Pay", "Paid ₹120 to Chai Point. UPI Ref: 123456789012",
                null, 1724450000000L, "dup_key");

        assertNotNull(t1);
        assertNotNull(t2);
        assertEquals(t1.getReference(), t2.getReference());
        assertEquals(t1.getFingerprint(), t2.getFingerprint());
    }

    // ── Test AD: Unsupported / Non-payment Package ────────────────────────────
    @Test
    public void testContentBasedParsingFallback() {
        // Non-registered package but containing strong payment content
        TransactionCandidate result = PaymentNotificationParser.parse(
                null, UNKNOWN_PKG, "Bank Alert", "Paid ₹750 to DMart Store. Ref: 445566778899",
                null, 1724450000000L, "unknown_pkg_key");

        assertNotNull(result);
        assertEquals(750.0, result.getAmount(), 0.001);
        assertEquals("DMart", result.getNormalizedMerchant());
        assertEquals("Shopping", result.getCategory());
    }

    // ── Test AE: Null Notification Inputs ─────────────────────────────────────
    @Test
    public void testNullInputs() {
        TransactionCandidate r1 = PaymentNotificationParser.parse(null, null, null, null, null, 0, null);
        assertNull(r1);

        TransactionCandidate r2 = PaymentNotificationParser.parse(null, GPAY_PKG, "", "   ", "", 0, "");
        assertNull(r2);
    }

    // ── Test AF: Malformed Notification ───────────────────────────────────────
    @Test
    public void testMalformedContent() {
        TransactionCandidate r1 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Just numbers", "12345 67890", null, 0, "k1");
        assertNull(r1);

        TransactionCandidate r2 = PaymentNotificationParser.parse(
                null, GPAY_PKG, "Random characters", "@@##!! ₹ -- invalid", null, 0, "k2");
        assertNull(r2);
    }
}
