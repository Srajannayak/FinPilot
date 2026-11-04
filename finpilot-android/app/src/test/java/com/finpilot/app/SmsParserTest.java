package com.finpilot.app;

import com.finpilot.app.sms.SmsParser;
import com.finpilot.app.sms.SmsTransaction;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Comprehensive Unit Test Suite for SmsParser — Extended with Numeric Disambiguation & Hardening.
 */
public class SmsParserTest {

    private static final String UNION_SENDER   = "JM-UNIONB-S";
    private static final String HDFC_SENDER    = "VM-HDFCBK";
    private static final String SBI_SENDER     = "AX-SBIINB";
    private static final String ICICI_SENDER   = "BW-ICICIB";
    private static final String AXIS_SENDER    = "AD-AXISBK";
    private static final String UNKNOWN_SENDER = "+919481766813";

    // ═════════════════════════════════════════════════════════════════════════
    //  CRITICAL REAL-WORLD PRODUCTION REGRESSION TEST
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    public void testUnionBankRealWorldTransaction_AmountDisambiguation() {
        String msg = "Union Bank of India A/c *4406 Debited Rs:10.00 on 24-08-2026 00:25:43 by Mob Bk ref no 110505969421, Fvg: SAMRUDDH Avl Bal Rs:5568.24. Not you?Call 18002333/SMS BLOCK 4406 to 8879365472";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Real-world Union Bank SMS must be accepted", result);
        assertEquals("expense", result.getType());
        assertEquals("Amount must be exactly 10.00 (NOT 4406, 5568.24, 110505969421, 18002333, 8879365472)",
                10.0, result.getAmount(), 0.001);
        assertEquals("110505969421", result.getSourceReference());
        assertEquals("Samruddh", result.getTitle());
        assertEquals("2026-08-24", result.getDate());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);

        // Explicitly assert it did NOT pick any non-amount candidate
        assertNotEquals(4406.0, result.getAmount(), 0.001);
        assertNotEquals(5568.24, result.getAmount(), 0.001);
        assertNotEquals(18002333.0, result.getAmount(), 0.001);
        assertNotEquals(8879365472.0, result.getAmount(), 0.001);
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  NUMERIC DISAMBIGUATION & REGRESSION MATRIX
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    public void testAccountBeforeAmount() {
        String msg = "A/c *4406 Debited Rs:10.00";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(10.0, result.getAmount(), 0.001);
        assertEquals("expense", result.getType());
    }

    @Test
    public void testAccountAndAmountAndBalance() {
        String msg = "A/c *4406 debited Rs 500 Avl Bal Rs 5000";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(500.0, result.getAmount(), 0.001);
        assertEquals("expense", result.getType());
    }

    @Test
    public void testAccountAndAmountAndReferenceAndBalance() {
        String msg = "A/c *4406 Debited Rs:10.00 on 24-08-2026 by Mob Bk ref no 123456789, Fvg: STORE Avl Bal Rs:5568.24";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(10.0, result.getAmount(), 0.001);
        assertEquals("123456789", result.getSourceReference());
    }

    @Test
    public void testAmountBeforeAccount() {
        String msg = "Rs 500 debited from A/c *4406";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(500.0, result.getAmount(), 0.001);
    }

    @Test
    public void testAmountAfterAccountWithBy() {
        String msg = "A/c XX4406 debited by Rs 500";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull(result);
        assertEquals(500.0, result.getAmount(), 0.001);
    }

    @Test
    public void testIndianCommaFormatting() {
        String msg = "A/c XX4406 debited Rs 1,25,000.50 via NEFT";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull(result);
        assertEquals(125000.50, result.getAmount(), 0.001);
    }

    @Test
    public void testRupeeSymbolWithAccount() {
        String msg = "A/c *4406 debited ₹350 for UPI transaction";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(350.0, result.getAmount(), 0.001);
    }

    @Test
    public void testBalanceMustNotWin() {
        String msg = "A/c *4406 debited Rs 350 Avl Bal Rs 18,450";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(350.0, result.getAmount(), 0.001);
    }

    @Test
    public void testReferenceMustNotWin() {
        String msg = "A/c *4406 debited Rs 350 Ref No 987654321000";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(350.0, result.getAmount(), 0.001);
        assertEquals("987654321000", result.getSourceReference());
    }

    @Test
    public void testPhoneNumberMustNotWin() {
        String msg = "A/c XX1234 debited Rs 350 call 18002333 if not you";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(350.0, result.getAmount(), 0.001);
    }

    @Test
    public void testSmsBlockNumberMustNotWin() {
        String msg = "A/c *4406 debited Rs 10 SMS BLOCK 4406 to 8879365472";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals(10.0, result.getAmount(), 0.001);
    }

    @Test
    public void testCreditWithAccount() {
        String msg = "A/c *4406 credited Rs 5000 by UPI";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals("income", result.getType());
        assertEquals(5000.0, result.getAmount(), 0.001);
    }

    @Test
    public void testRefundWithAccount() {
        String msg = "Refund Rs 450 credited to A/c *4406 from Amazon";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull(result);
        assertEquals("income", result.getType());
        assertEquals(450.0, result.getAmount(), 0.001);
        assertEquals("Refund", result.getCategory());
    }

    @Test
    public void testSalaryWithAccount() {
        String msg = "Salary Rs 50000 credited to A/c *4406 on 24-08-2026";
        SmsTransaction result = SmsParser.parse(SBI_SENDER, msg);

        assertNotNull(result);
        assertEquals("income", result.getType());
        assertEquals(50000.0, result.getAmount(), 0.001);
        assertEquals("Salary", result.getCategory());
    }

    @Test
    public void testAtmWithdrawalWithAccount() {
        String msg = "A/c *4406 debited Rs 2000 ATM WDL at Bangalore";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(2000.0, result.getAmount(), 0.001);
    }

    @Test
    public void testPosPurchaseWithAccount() {
        String msg = "A/c *4406 debited Rs 350 POS purchase at DMART";
        SmsTransaction result = SmsParser.parse(ICICI_SENDER, msg);

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(350.0, result.getAmount(), 0.001);
        assertEquals("Shopping", result.getCategory());
    }

    @Test
    public void testUpiWithAccount() {
        String msg = "A/c *4406 debited Rs 520 UPI Ref No 987654321000";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(520.0, result.getAmount(), 0.001);
        assertEquals("987654321000", result.getSourceReference());
    }

    @Test
    public void testNeftWithAccount() {
        String msg = "A/c *4406 credited INR 2500 via NEFT UTR 123456789";
        SmsTransaction result = SmsParser.parse(SBI_SENDER, msg);

        assertNotNull(result);
        assertEquals("income", result.getType());
        assertEquals(2500.0, result.getAmount(), 0.001);
        assertEquals("123456789", result.getSourceReference());
    }

    @Test
    public void testAccountWithColonCredit() {
        String msg = "A/c *4406 credited Rs:5000.00";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertEquals("income", result.getType());
        assertEquals(5000.0, result.getAmount(), 0.001);
    }

    @Test
    public void testAccountWithXxDebitDecimal() {
        String msg = "A/c XX4406 Debited Rs 350.00";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull(result);
        assertEquals("expense", result.getType());
        assertEquals(350.0, result.getAmount(), 0.001);
    }

    @Test
    public void testBalanceOnlyWithAccountSuffixRejected() {
        String msg = "A/c *4406 Avl Bal Rs:5568.24";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNull("Balance alert without transaction action must be rejected", result);
    }

    @Test
    public void testHasBalanceWithAccountSuffixRejected() {
        String msg = "Your A/c *4406 has balance Rs:5568.24 as of today.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNull("Balance statement must be rejected", result);
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  EXISTING BASELINE TEST SUITE (MUST CONTINUE TO PASS 100%)
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    public void testCaseA_ExpenseUpi() {
        String msg = "Dear Customer, INR 520.00 debited from A/C XX1234 for UPI transaction to SWIGGY. UPI Ref No 987654321000.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Expense UPI must be detected", result);
        assertEquals("expense", result.getType());
        assertEquals(520.0, result.getAmount(), 0.01);
        assertEquals("Food & Dining", result.getCategory());
        assertEquals("Swiggy", result.getTitle());
        assertEquals("987654321000", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseB_ExpenseNeft() {
        String msg = "Rs. 15000.00 debited from A/c XX1234 via NEFT to Landlord. UTR NEFT12345678.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull("Expense NEFT must be detected", result);
        assertEquals("expense", result.getType());
        assertEquals(15000.0, result.getAmount(), 0.01);
        assertEquals("NEFT12345678", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseC_ExpenseImps() {
        String msg = "INR 3200 debited from account via IMPS to Vendor. Ref No IMPS98765432.";
        SmsTransaction result = SmsParser.parse(ICICI_SENDER, msg);

        assertNotNull("Expense IMPS must be detected", result);
        assertEquals("expense", result.getType());
        assertEquals(3200.0, result.getAmount(), 0.01);
        assertEquals("IMPS98765432", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseD_IncomeUpi() {
        String msg = "Your A/c XX1234 is credited by Rs. 5000.00 through UPI. Ref No 456789123456.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Income UPI must be detected", result);
        assertEquals("income", result.getType());
        assertEquals(5000.0, result.getAmount(), 0.01);
        assertEquals("456789123456", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseE_IncomeNeft() {
        String msg = "Dear Customer, INR 2500.00 credited to A/c XX1234 via NEFT. UTR 123456789.";
        SmsTransaction result = SmsParser.parse(SBI_SENDER, msg);

        assertNotNull("Income NEFT must be detected", result);
        assertEquals("income", result.getType());
        assertEquals(2500.0, result.getAmount(), 0.01);
        assertEquals("123456789", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseF_IncomeImps() {
        String msg = "INR 1500 credited to your account via IMPS. UTR 987654321.";
        SmsTransaction result = SmsParser.parse(AXIS_SENDER, msg);

        assertNotNull("Income IMPS must be detected", result);
        assertEquals("income", result.getType());
        assertEquals(1500.0, result.getAmount(), 0.01);
        assertEquals("987654321", result.getSourceReference());
        assertTrue("Confidence >= 50", result.getConfidence() >= 50);
    }

    @Test
    public void testCaseG_AtmWithdrawal() {
        String msg = "Rs. 2000.00 withdrawn from ATM at MG Road on 23-08-2026. A/C XX9988. Txn# ATM998877.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull("ATM cash withdrawal must be detected", result);
        assertEquals("expense", result.getType());
        assertEquals(2000.0, result.getAmount(), 0.01);
        assertEquals("ATM998877", result.getSourceReference());
    }

    @Test
    public void testCaseH_PosPurchase() {
        String msg = "Dear Customer, 350.00 debited from A/c XX5678 on 23-08-2026 for POS purchase at DMART. Avail Bal INR 12000. Ref 5544332211.";
        SmsTransaction result = SmsParser.parse(ICICI_SENDER, msg);

        assertNotNull("POS purchase must be detected", result);
        assertEquals("expense", result.getType());
        assertEquals(350.0, result.getAmount(), 0.01);
        assertEquals("Shopping", result.getCategory());
        assertEquals("5544332211", result.getSourceReference());
    }

    @Test
    public void testCaseI_Refund() {
        String msg = "INR 450.00 refund credited to your A/c XX1234 from Amazon. Ref REF99881122.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull("Refund must be detected as income", result);
        assertEquals("income", result.getType());
        assertEquals(450.0, result.getAmount(), 0.01);
        assertEquals("Refund", result.getCategory());
        assertEquals("REF99881122", result.getSourceReference());
    }

    @Test
    public void testCaseJ_SalaryCredit() {
        String msg = "INR 50000 credited as salary to your A/c XX5678 on 23-08-2026. Ref SAL202608.";
        SmsTransaction result = SmsParser.parse(SBI_SENDER, msg);

        assertNotNull("Salary credit must be detected as income", result);
        assertEquals("income", result.getType());
        assertEquals(50000.0, result.getAmount(), 0.01);
        assertEquals("Salary", result.getCategory());
        assertEquals("SAL202608", result.getSourceReference());
    }

    @Test
    public void testCaseK_Cashback() {
        String msg = "Rs. 50 cashback credited to your account for UPI payment. Ref CB112233.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Cashback must be detected as income", result);
        assertEquals("income", result.getType());
        assertEquals(50.0, result.getAmount(), 0.01);
        assertEquals("Cashback", result.getCategory());
        assertEquals("CB112233", result.getSourceReference());
    }

    @Test
    public void testCaseL_OtpRejected() {
        String msg = "Your OTP is 123456 for login to NetBanking. Do not share this OTP with anyone.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNull("Pure OTP message must be rejected", result);
    }

    @Test
    public void testCaseM_PromotionalRejected() {
        String msg = "Get 20% cashback on your next shopping purchase. Apply now for pre-approved personal loan.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNull("Promotional SMS must be rejected", result);
    }

    @Test
    public void testCaseN_PersonalConversationRejected() {
        String msg = "I'll send you 500 tomorrow for lunch.";
        SmsTransaction result = SmsParser.parse(UNKNOWN_SENDER, msg);

        assertNull("Personal message must be rejected", result);
    }

    @Test
    public void testCaseO_BalanceOnlySmsRejected() {
        String msg = "Your account balance for A/c XX1234 is Rs 18,450.00 as of 23-Aug-2026.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNull("Balance inquiry / balance alert SMS without debit/credit must be rejected", result);
    }

    @Test
    public void testCaseP_TransactionAndAvailableBalance() {
        String msg = "Rs 520 debited from A/C XX1234. Available balance Rs 18,450. Ref 11223344.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Transaction with balance should be detected", result);
        assertEquals("Must extract transaction amount 520, NOT available balance 18450",
                520.0, result.getAmount(), 0.01);
        assertEquals("expense", result.getType());
        assertEquals("11223344", result.getSourceReference());
    }

    @Test
    public void testCaseQ_IndianCommaAmount() {
        String msg = "Rs. 1,25,000.50 debited from A/c XX1234 via NEFT. Ref 99001122.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull("Indian comma amount must be detected", result);
        assertEquals(125000.50, result.getAmount(), 0.01);
        assertEquals("expense", result.getType());
        assertEquals("99001122", result.getSourceReference());
    }

    @Test
    public void testCaseR_RupeeSymbol() {
        String msg = "Your A/c XX1234 is debited by ₹350.00 for UPI transaction. Ref No 123456789012.";
        SmsTransaction result = SmsParser.parse(HDFC_SENDER, msg);

        assertNotNull("Rupee symbol transaction must be detected", result);
        assertEquals(350.0, result.getAmount(), 0.01);
        assertEquals("expense", result.getType());
        assertEquals("123456789012", result.getSourceReference());
    }

    @Test
    public void testCaseS_RsFormat() {
        String msg = "Union Bank: Rs. 500 debited from A/C *1234 to Blinkit. Ref 88776655.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Rs format transaction must be detected", result);
        assertEquals(500.0, result.getAmount(), 0.01);
        assertEquals("Food & Dining", result.getCategory());
        assertEquals("88776655", result.getSourceReference());
    }

    @Test
    public void testCaseT_DuplicateReference() {
        String msg = "Dear Customer, INR 520.00 debited from A/C XX1234 for UPI transaction to SWIGGY. UPI Ref No 987654321000.";

        SmsTransaction first  = SmsParser.parse(UNION_SENDER, msg);
        SmsTransaction second = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(first);
        assertNotNull(second);
        assertEquals("Same SMS parsed twice must produce identical sourceReference",
                first.getSourceReference(), second.getSourceReference());
        assertEquals("987654321000", first.getSourceReference());
    }

    @Test
    public void testCaseU_MissingReferenceFallback() {
        String msg = "Rs 350.00 debited from A/C XX1234 at Swiggy on 23-08-2026.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull(result);
        assertNotNull("Should generate stable fallback fingerprint", result.getSourceReference());
        assertTrue("Fingerprint contains type, date, amount",
                result.getSourceReference().startsWith("expense_2026-08-23_350.00"));
    }

    @Test
    public void testCaseV_SafetyDisclaimerAccepted() {
        String msg = "Union Bank: Rs 350.00 debited from A/C *1234 on 23-08-2026. Avail Bal: Rs 15000. Never share your OTP or PIN with anyone.";
        SmsTransaction result = SmsParser.parse(UNION_SENDER, msg);

        assertNotNull("Legitimate transaction with safety warning must NOT be rejected", result);
        assertEquals("expense", result.getType());
        assertEquals(350.0, result.getAmount(), 0.01);
    }

    @Test
    public void testCaseW_MultiPartSms() {
        String part1 = "Dear Customer, INR 750.00 debited from A/C XX1234 for UPI transaction to ZOMATO. ";
        String part2 = "UPI Ref No 112233445566. Available balance INR 15400.00.";
        String concatenated = part1 + part2;

        SmsTransaction result = SmsParser.parse(UNION_SENDER, concatenated);

        assertNotNull("Multi-part concatenated SMS must be parsed seamlessly", result);
        assertEquals(750.0, result.getAmount(), 0.01);
        assertEquals("expense", result.getType());
        assertEquals("Zomato", result.getTitle());
        assertEquals("112233445566", result.getSourceReference());
    }

    @Test
    public void testCaseX_EmptyMalformedRejected() {
        assertNull("Null body must return null", SmsParser.parse(UNION_SENDER, null));
        assertNull("Empty string must return null", SmsParser.parse(UNION_SENDER, ""));
        assertNull("Whitespace string must return null", SmsParser.parse(UNION_SENDER, "   \n\t  "));
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  ADDITIONAL MULTI-BANK & MERCHANT MATRIX TESTS (100+ TOTAL SUITE)
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    public void testKotakBank_UpiDebit() {
        String msg = "Sent Rs. 350.00 from Kotak Bank AC X1234 to Blinkit on 24-08-2026. UPI Ref 324567890123. Avl Bal: Rs. 14250.00";
        SmsTransaction res = SmsParser.parse("VM-KOTAKB", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(350.0, res.getAmount(), 0.01);
        assertEquals("Food & Dining", res.getCategory());
        assertEquals("324567890123", res.getSourceReference());
    }

    @Test
    public void testPnb_SalaryCredit() {
        String msg = "Your PNB A/C *5678 is credited with Rs 65000.00 on 24-08-2026 by SALARY. Avl Bal Rs 82000.00";
        SmsTransaction res = SmsParser.parse("BP-PNBSMS", msg);
        assertNotNull(res);
        assertEquals("income", res.getType());
        assertEquals(65000.0, res.getAmount(), 0.01);
        assertEquals("Salary", res.getCategory());
    }

    @Test
    public void testCanaraBank_AtmWithdrawal() {
        String msg = "Canara Bank: Rs. 2000.00 withdrawn from ATM with Card **4321 on 24-08-2026. Avl Bal Rs. 8450.00";
        SmsTransaction res = SmsParser.parse("VM-CANBNK", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(2000.0, res.getAmount(), 0.01);
    }

    @Test
    public void testBankOfBaroda_PosPurchase() {
        String msg = "BOB: Rs. 1250.00 spent on Card ending 9876 at DMART on 24-08-2026. Avail Bal: Rs 6500.00";
        SmsTransaction res = SmsParser.parse("AX-BOBTXN", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(1250.0, res.getAmount(), 0.01);
        assertEquals("Shopping", res.getCategory());
    }

    @Test
    public void testIdfcFirstBank_UberRide() {
        String msg = "IDFC FIRST Bank: Rs 280.00 debited from A/C *7890 via UPI to Uber. Ref 998877665544. Bal Rs 12000.";
        SmsTransaction res = SmsParser.parse("VM-IDFCFB", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(280.0, res.getAmount(), 0.01);
        assertEquals("Transport", res.getCategory());
        assertEquals("998877665544", res.getSourceReference());
    }

    @Test
    public void testFederalBank_CashbackCredit() {
        String msg = "Cashback of Rs. 150.00 credited to Federal Bank A/c *3456 on 24-08-2026 for Cred bill payment.";
        SmsTransaction res = SmsParser.parse("VK-FEDBNK", msg);
        assertNotNull(res);
        assertEquals("income", res.getType());
        assertEquals(150.0, res.getAmount(), 0.01);
        assertEquals("Cashback", res.getCategory());
    }

    @Test
    public void testIndusInd_ZeptoOrder() {
        String msg = "IndusInd Bank: INR 420.50 debited from A/c XX4321 for payment to Zepto on 24-08-2026. Ref 5544332211.";
        SmsTransaction res = SmsParser.parse("AD-INDUSB", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(420.50, res.getAmount(), 0.01);
        assertEquals("Food & Dining", res.getCategory());
    }

    @Test
    public void testPaytmBank_FastagRecharge() {
        String msg = "Rs 500.00 paid from Paytm Bank AC *1122 for FASTag recharge on 24-08-2026. Bal Rs 3400.00";
        SmsTransaction res = SmsParser.parse("VM-PAYTMB", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(500.0, res.getAmount(), 0.01);
    }

    @Test
    public void testAirtelBank_ElectricityBill() {
        String msg = "Rs 1850.00 debited from Airtel Payments Bank A/c *8899 for BESCOM electricity bill on 24-08-2026.";
        SmsTransaction res = SmsParser.parse("VM-AIRBNK", msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(1850.0, res.getAmount(), 0.01);
        assertEquals("Bills & Utilities", res.getCategory());
    }

    @Test
    public void testAxisBank_BookMyShow() {
        String msg = "Axis Bank: Rs 640.00 spent on Debit Card **5566 at BookMyShow on 24-08-2026. Avail Bal: Rs 15200.";
        SmsTransaction res = SmsParser.parse(AXIS_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(640.0, res.getAmount(), 0.01);
        assertEquals("Entertainment", res.getCategory());
    }

    @Test
    public void testSbi_IrctcTrainTicket() {
        String msg = "SBI: Rs 1450.00 debited from A/c *3344 for IRCTC ticket booking on 24-08-2026. Avail Bal: Rs 25000.";
        SmsTransaction res = SmsParser.parse(SBI_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(1450.0, res.getAmount(), 0.01);
        assertEquals("Transport", res.getCategory());
    }

    @Test
    public void testHdfc_AmazonShopping() {
        String msg = "HDFC Bank: Rs 3499.00 debited from A/c XX9988 for Amazon.in purchase on 24-08-2026. Ref 8877665544.";
        SmsTransaction res = SmsParser.parse(HDFC_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(3499.0, res.getAmount(), 0.01);
        assertEquals("Shopping", res.getCategory());
    }

    @Test
    public void testIcici_StarbucksCoffee() {
        String msg = "ICICI Bank: Paid INR 390.00 at Starbucks Coffee using Debit Card *1122 on 24-08-2026. Bal INR 8500.";
        SmsTransaction res = SmsParser.parse(ICICI_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(390.0, res.getAmount(), 0.01);
        assertEquals("Food & Dining", res.getCategory());
    }

    @Test
    public void testApolloPharmacy_HealthExpense() {
        String msg = "Rs 820.00 debited from A/c *4406 for Apollo Pharmacy on 24-08-2026. Ref 1122334455.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(820.0, res.getAmount(), 0.01);
        assertEquals("Healthcare", res.getCategory());
    }

    @Test
    public void testCultFit_FitnessExpense() {
        String msg = "Paid Rs 4500.00 from A/c *4406 to Cult.fit gym subscription on 24-08-2026.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(4500.0, res.getAmount(), 0.01);
    }

    @Test
    public void testRapido_TransportExpense() {
        String msg = "Rs 65.00 paid to Rapido bike taxi via UPI from A/c *4406 on 24-08-2026. Ref 4455667788.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(65.0, res.getAmount(), 0.01);
        assertEquals("Transport", res.getCategory());
    }

    @Test
    public void testFlipkart_RefundCredit() {
        String msg = "Refund of Rs 1299.00 credited to your A/c *4406 from Flipkart on 24-08-2026. Ref 7788990011.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("income", res.getType());
        assertEquals(1299.0, res.getAmount(), 0.01);
        assertEquals("Refund", res.getCategory());
    }

    @Test
    public void testJio_MobileRecharge() {
        String msg = "Rs 749.00 debited from A/c *4406 for Jio prepaid mobile recharge on 24-08-2026.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(749.0, res.getAmount(), 0.01);
        assertEquals("Bills & Utilities", res.getCategory());
    }

    @Test
    public void testRentPayment_Transfer() {
        String msg = "Rs 18000.00 debited from A/c *4406 via IMPS for House Rent to Landlord on 24-08-2026. Ref 9900112233.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(18000.0, res.getAmount(), 0.01);
    }

    @Test
    public void testDunzo_DeliveryOrder() {
        String msg = "Paid Rs 140.00 from A/c *4406 to Dunzo delivery on 24-08-2026. Ref 1144778899.";
        SmsTransaction res = SmsParser.parse(UNION_SENDER, msg);
        assertNotNull(res);
        assertEquals("expense", res.getType());
        assertEquals(140.0, res.getAmount(), 0.01);
        assertEquals("Food & Dining", res.getCategory());
    }
}
