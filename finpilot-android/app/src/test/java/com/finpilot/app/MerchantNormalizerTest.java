package com.finpilot.app;

import com.finpilot.app.intelligence.CategoryIntelligenceEngine;
import com.finpilot.app.intelligence.MerchantAliasRegistry;
import com.finpilot.app.intelligence.MerchantNormalizer;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Unit Test Suite for MerchantNormalizer and CategoryIntelligenceEngine.
 * Verifies canonicalization, UPI handle stripping, food intelligence, and unknown personal name handling.
 */
public class MerchantNormalizerTest {

    // ── Test P: Merchant Normalization ────────────────────────────────────────
    @Test
    public void testUpiHandleStripping() {
        assertEquals("Swiggy", MerchantNormalizer.normalize("SWIGGY@ICICI"));
        assertEquals("Swiggy", MerchantNormalizer.normalize("swiggy@okhdfcbank"));
        assertEquals("Zomato", MerchantNormalizer.normalize("zomato@paytm"));
        assertEquals("Amazon", MerchantNormalizer.normalize("amazon@apl"));
        assertEquals("Uber", MerchantNormalizer.normalize("uber.india@axisbank"));
    }

    @Test
    public void testCorporateSuffixStripping() {
        assertEquals("Swiggy", MerchantNormalizer.normalize("SWIGGY PVT LTD"));
        assertEquals("Swiggy", MerchantNormalizer.normalize("Swiggy Private Limited"));
        assertEquals("Zomato", MerchantNormalizer.normalize("ZOMATO LIMITED"));
        assertEquals("BigBasket", MerchantNormalizer.normalize("Innovative Retail Technologies"));
        assertEquals("Ola", MerchantNormalizer.normalize("ANI Technologies Pvt Ltd"));
        assertEquals("Amazon", MerchantNormalizer.normalize("AMZN Mktp India"));
        assertEquals("Reliance Retail", MerchantNormalizer.normalize("RELIANCE RETAIL LIMITED"));
    }

    @Test
    public void testStoreIdNumberStripping() {
        assertEquals("Swiggy", MerchantNormalizer.normalize("SWIGGY 54321"));
        assertEquals("DMart", MerchantNormalizer.normalize("DMART#405"));
        assertEquals("McDonald's", MerchantNormalizer.normalize("MCDONALD STORE 1029"));
    }

    // ── Test Q: Personal-Name Merchant Handling ───────────────────────────────
    @Test
    public void testPersonalNameNormalization() {
        assertEquals("Rahul Kumar", MerchantNormalizer.normalize("RAHUL KUMAR"));
        assertEquals("Arun P", MerchantNormalizer.normalize("ARUN P"));
        assertEquals("Suresh", MerchantNormalizer.normalize("SURESH"));
        assertEquals("Samruddh", MerchantNormalizer.normalize("SAMRUDDH"));
    }

    // ── Test R: Food Merchant Classification ──────────────────────────────────
    @Test
    public void testFoodMerchantClassification() {
        CategoryIntelligenceEngine.CategoryResult r1 =
                CategoryIntelligenceEngine.classify(null, "Swiggy", "Paid ₹220 to Swiggy", "expense", "Google Pay");
        assertEquals("Food & Dining", r1.category);
        assertTrue(r1.confidence >= 90);

        CategoryIntelligenceEngine.CategoryResult r2 =
                CategoryIntelligenceEngine.classify(null, "Zomato", "Paid ₹450 to Zomato", "expense", "PhonePe");
        assertEquals("Food & Dining", r2.category);

        CategoryIntelligenceEngine.CategoryResult r3 =
                CategoryIntelligenceEngine.classify(null, "Domino's Pizza", "Paid ₹599 to Dominos", "expense", "Paytm");
        assertEquals("Food & Dining", r3.category);

        CategoryIntelligenceEngine.CategoryResult r4 =
                CategoryIntelligenceEngine.classify(null, "Blinkit", "Paid ₹340 to Blinkit", "expense", "Google Pay");
        assertEquals("Food & Dining", r4.category);

        CategoryIntelligenceEngine.CategoryResult r5 =
                CategoryIntelligenceEngine.classify(null, "Zepto", "Paid ₹190 to Zepto", "expense", "Google Pay");
        assertEquals("Food & Dining", r5.category);
    }

    // ── Test S: Unknown Merchant Fallback (Does NOT falsely label as Food) ─────
    @Test
    public void testUnknownPersonalNameDoesNotDefaultToFood() {
        CategoryIntelligenceEngine.CategoryResult result =
                CategoryIntelligenceEngine.classify(null, "Rahul Kumar", "Paid ₹500 to Rahul Kumar", "expense", "Google Pay");

        assertEquals("Unknown personal name must default to Other (NOT Food & Dining)",
                "Other", result.category);
        assertTrue("Confidence should be reasonable", result.confidence <= 75);
    }

    @Test
    public void testHealthcareClassification() {
        CategoryIntelligenceEngine.CategoryResult result =
                CategoryIntelligenceEngine.classify(null, "Apollo Pharmacy", "Paid ₹250 to Apollo Pharmacy", "expense", "Google Pay");
        assertEquals("Healthcare", result.category);
    }

    @Test
    public void testTransportClassification() {
        CategoryIntelligenceEngine.CategoryResult result =
                CategoryIntelligenceEngine.classify(null, "Uber", "Paid ₹180 to Uber", "expense", "Google Pay");
        assertEquals("Transport", result.category);
    }

    @Test
    public void testShoppingClassification() {
        CategoryIntelligenceEngine.CategoryResult result =
                CategoryIntelligenceEngine.classify(null, "Amazon", "Paid ₹1299 to Amazon", "expense", "Google Pay");
        assertEquals("Shopping", result.category);
    }

    @Test
    public void testBillsClassification() {
        CategoryIntelligenceEngine.CategoryResult result =
                CategoryIntelligenceEngine.classify(null, "Airtel", "Paid ₹479 to Airtel Prepaid", "expense", "PhonePe");
        assertEquals("Bills & Utilities", result.category);
    }
}
