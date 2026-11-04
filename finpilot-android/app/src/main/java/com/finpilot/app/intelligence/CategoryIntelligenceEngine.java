package com.finpilot.app.intelligence;

import android.content.Context;

import com.finpilot.app.database.LocalTransactionDatabase;
import com.finpilot.app.database.MerchantLearningEntity;

import java.util.Locale;

/**
 * Intelligent layered category classifier for financial transactions.
 *
 * Implements strict hierarchy:
 * 1. User learned corrections (highest priority)
 * 2. Canonical merchant alias registry
 * 3. UPI handle / VPA domain intelligence
 * 4. Contextual domain keywords
 * 5. Unknown personal names safely fallback to "Other" (avoids falsely tagging food)
 */
public class CategoryIntelligenceEngine {

    public static class CategoryResult {
        public final String category;
        public final int confidence;
        public final String reasoning;

        public CategoryResult(String category, int confidence, String reasoning) {
            this.category = category;
            this.confidence = confidence;
            this.reasoning = reasoning;
        }
    }

    /**
     * Classify transaction category using layered offline intelligence.
     */
    public static CategoryResult classify(
            Context context,
            String normalizedMerchant,
            String rawText,
            String type,
            String appOrSender) {

        String lowerMerchant = normalizedMerchant != null ? normalizedMerchant.toLowerCase(Locale.ENGLISH).trim() : "";
        String lowerRawText  = rawText != null ? rawText.toLowerCase(Locale.ENGLISH) : "";

        // ── Income Classification ─────────────────────────────────────────────
        if ("income".equalsIgnoreCase(type)) {
            if (lowerRawText.contains("salary") || lowerRawText.contains("payroll") || lowerRawText.contains("stipend")) {
                return new CategoryResult("Salary", 95, "Salary indicator detected in transaction text");
            }
            if (lowerRawText.contains("refund")) {
                return new CategoryResult("Refund", 90, "Refund indicator detected");
            }
            if (lowerRawText.contains("cashback")) {
                return new CategoryResult("Cashback", 90, "Cashback reward detected");
            }
            if (lowerRawText.contains("interest") || lowerRawText.contains("dividend")) {
                return new CategoryResult("Investment", 85, "Investment/Interest income detected");
            }
            return new CategoryResult("Other", 75, "General income received");
        }

        // ── Priority 1: User Learned Preferences (Local Room DB) ──────────────
        if (context != null && !lowerMerchant.isEmpty()) {
            try {
                LocalTransactionDatabase db = LocalTransactionDatabase.getInstance(context);
                MerchantLearningEntity learned = db.merchantLearningDao().findByKey(lowerMerchant);
                if (learned != null && learned.category != null && !learned.category.isEmpty()) {
                    return new CategoryResult(learned.category, 98, "User learned preference for " + normalizedMerchant);
                }
            } catch (Throwable ignored) {}
        }

        // ── Priority 2: Canonical Merchant Alias Registry ─────────────────────
        MerchantAliasRegistry.MerchantInfo alias = MerchantAliasRegistry.findMatch(normalizedMerchant);
        if (alias != null) {
            return new CategoryResult(alias.getDefaultCategory(), 95, "Matched verified merchant: " + alias.getCanonicalName());
        }

        // ── Priority 3: UPI VPA / Handle Intelligence ─────────────────────────
        if (lowerRawText.contains("@swiggy") || lowerRawText.contains("@zomato") || lowerRawText.contains("@dunzo")) {
            return new CategoryResult("Food & Dining", 90, "Food delivery VPA detected");
        }
        if (lowerRawText.contains("@uber") || lowerRawText.contains("@ola") || lowerRawText.contains("@rapido")) {
            return new CategoryResult("Transport", 90, "Rideshare VPA detected");
        }
        if (lowerRawText.contains("@apl") || lowerRawText.contains("@amazon")) {
            return new CategoryResult("Shopping", 85, "Amazon VPA detected");
        }

        // ── Priority 4: Specific Category Keywords in Merchant or Text ─────────
        // Food & Dining
        if (matchesAny(lowerMerchant, "restaurant", "cafe", "dhaba", "bistro", "bakery", "sweets", "kitchen", "biryani", "canteen", "coffee", "tea", "food", "dining", "pizza", "burger", "bakes", "tiffin")) {
            return new CategoryResult("Food & Dining", 85, "Food keyword matched in merchant name");
        }

        // Healthcare
        if (matchesAny(lowerMerchant, "pharmacy", "medical", "clinic", "hospital", "chemist", "diagnostics", "lab", "dental", "healthcare", "pharma", "care")) {
            return new CategoryResult("Healthcare", 85, "Healthcare keyword matched");
        }

        // Transport
        if (matchesAny(lowerMerchant, "petrol", "fuel", "diesel", "cng", "parking", "toll", "cab", "auto", "travels", "transport", "metro", "railway")) {
            return new CategoryResult("Transport", 85, "Transport keyword matched");
        }

        // Shopping
        if (matchesAny(lowerMerchant, "store", "fashion", "garments", "clothing", "textile", "jewellers", "supermarket", "bazaar", "mart", "footwear", "mobiles", "electronics")) {
            return new CategoryResult("Shopping", 80, "Retail shopping keyword matched");
        }

        // Bills & Utilities
        if (matchesAny(lowerMerchant, "electricity", "broadband", "fibernet", "gas", "water", "recharge", "postpaid", "dth")) {
            return new CategoryResult("Bills & Utilities", 85, "Utility keyword matched");
        }

        // Entertainment
        if (matchesAny(lowerMerchant, "cinemas", "movie", "theatre", "multiplex", "gaming", "amusement")) {
            return new CategoryResult("Entertainment", 85, "Entertainment keyword matched");
        }

        // ── Priority 5: Personal Name / Unknown Payee Safe Fallback ───────────
        // IMPORTANT: Do NOT falsely classify personal names (e.g. "RAHUL KUMAR", "ARUN P") as Food.
        // Default to "Other" with honest confidence score so user can review/edit.
        return new CategoryResult("Other", 65, "Unknown merchant/payee — classified as Other for user review");
    }

    private static boolean matchesAny(String text, String... keywords) {
        if (text == null) return false;
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }
}
