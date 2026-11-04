package com.finpilot.app.intelligence;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Contextual Category & Intent Reasoning Engine.
 *
 * Implements strict separation between:
 * - WHO: Counterparty Name & Type
 * - WHY: Transaction Intent (PURCHASE, PERSONAL_TRANSFER, REIMBURSEMENT, SALARY, etc.)
 * - WHAT: Spending / Income Category (Food & Dining, Shopping, etc.)
 *
 * NEVER stereotypes a person as a spending category (e.g. Rahul != Food).
 */
public class ContextualCategoryEngine {

    public static final String INTENT_PURCHASE           = "PURCHASE";
    public static final String INTENT_PERSONAL_TRANSFER   = "PERSONAL_TRANSFER";
    public static final String INTENT_REIMBURSEMENT      = "REIMBURSEMENT";
    public static final String INTENT_BILL_PAYMENT       = "BILL_PAYMENT";
    public static final String INTENT_SUBSCRIPTION       = "SUBSCRIPTION";
    public static final String INTENT_SALARY             = "SALARY";
    public static final String INTENT_GIFT               = "GIFT";
    public static final String INTENT_LOAN               = "LOAN";
    public static final String INTENT_LOAN_REPAYMENT     = "LOAN_REPAYMENT";
    public static final String INTENT_REFUND             = "REFUND";
    public static final String INTENT_CASH_WITHDRAWAL    = "CASH_WITHDRAWAL";
    public static final String INTENT_CASH_DEPOSIT       = "CASH_DEPOSIT";
    public static final String INTENT_INVESTMENT         = "INVESTMENT";
    public static final String INTENT_SAVINGS            = "SAVINGS";
    public static final String INTENT_FEE                = "FEE";
    public static final String INTENT_OTHER              = "OTHER";

    public static class CategoryResult {
        public final String category;
        public final String subcategory;
        public final String transactionIntent;
        public final int categoryConfidence;
        public final int intentConfidence;
        public final boolean isReimbursement;
        public final boolean needsReview;
        public final String classificationSource;
        public final String explanation;

        public CategoryResult(String category, String subcategory, String intent,
                              int catConf, int intentConf, boolean isReimb,
                              boolean needsReview, String source, String explanation) {
            this.category             = category != null ? category : "Other";
            this.subcategory          = subcategory;
            this.transactionIntent    = intent != null ? intent : INTENT_OTHER;
            this.categoryConfidence   = catConf;
            this.intentConfidence     = intentConf;
            this.isReimbursement      = isReimb;
            this.needsReview          = needsReview;
            this.classificationSource = source != null ? source : "SYSTEM_RULE";
            this.explanation          = explanation != null ? explanation : "";
        }
    }

    private static final Set<String> REIMBURSEMENT_KEYWORDS = new HashSet<>(Arrays.asList(
            "my share", "dinner", "lunch", "breakfast", "split", "split bill",
            "reimburse", "reimbursement", "your share", "settling", "settle",
            "paid you back", "paying you back", "group dinner", "group meal",
            "hotel bill", "restaurant bill", "bill split", "chai split", "food share"
    ));

    private static final Set<String> FOOD_MERCHANTS = new HashSet<>(Arrays.asList(
            "swiggy", "zomato", "blinkit", "zepto", "instamart", "bigbasket", "dunzo",
            "starbucks", "mcdonalds", "kfc", "dominos", "pizza hut", "burger king",
            "subway", "barbeque nation", "cafe", "restaurant", "bakery", "sweets", "dhaba"
    ));

    private static final Set<String> SHOPPING_MERCHANTS = new HashSet<>(Arrays.asList(
            "amazon", "flipkart", "myntra", "ajio", "nykaa", "tata cliq", "tata neu", "meesho",
            "dmart", "reliance fresh", "reliance retail", "croma", "ikea", "decathlon", "supermarket"
    ));

    private static final Set<String> TRANSPORT_MERCHANTS = new HashSet<>(Arrays.asList(
            "uber", "ola", "rapido", "irctc", "makemytrip", "goibibo", "redbus", "yatra", "cleartrip", "metro", "fuel", "petrol"
    ));

    private static final Set<String> HEALTHCARE_MERCHANTS = new HashSet<>(Arrays.asList(
            "apollo pharmacy", "1mg", "pharmeasy", "netmeds", "medplus", "hospital", "clinic", "pharmacy", "diagnostic"
    ));

    private static final Set<String> ENTERTAINMENT_MERCHANTS = new HashSet<>(Arrays.asList(
            "bookmyshow", "pvr", "inox", "cinepolis", "cultfit", "curefit", "netflix", "spotify", "youtube", "hotstar"
    ));

    /**
     * Resolves multi-dimensional semantics:
     * WHO: Counterparty Result (PERSON, MERCHANT, BANK, etc.)
     * WHY: Transaction Intent (PURCHASE, PERSONAL_TRANSFER, REIMBURSEMENT, SALARY, etc.)
     * WHAT: Category (Food, Shopping, etc.)
     */
    public static CategoryResult resolveSemantics(
            CounterpartyIntelligenceEngine.CounterpartyResult counterparty,
            String type,
            String contextNotes,
            String rawReference) {

        boolean isIncome = "income".equalsIgnoreCase(type);
        String counterpartyName = counterparty != null ? counterparty.name : "Unknown";
        String counterpartyType = counterparty != null ? counterparty.type : CounterpartyIntelligenceEngine.TYPE_UNKNOWN;
        String normalizedContext = (contextNotes != null ? contextNotes : "").toLowerCase(Locale.ROOT);
        String normalizedName = counterpartyName.toLowerCase(Locale.ROOT);

        // 1. REIMBURSEMENT / SPLIT SIGNALS (applicable to person transfers)
        boolean hasReimbursementSignal = false;
        for (String kw : REIMBURSEMENT_KEYWORDS) {
            if (normalizedContext.contains(kw) || normalizedName.contains(kw)) {
                hasReimbursementSignal = true;
                break;
            }
        }

        // ── SCENARIO A: COUNTERPARTY IS A PERSON ──
        if (CounterpartyIntelligenceEngine.TYPE_PERSON.equals(counterpartyType)) {
            if (hasReimbursementSignal) {
                // If explicit food words present in note
                boolean isFoodContext = normalizedContext.contains("dinner") || normalizedContext.contains("lunch") ||
                        normalizedContext.contains("food") || normalizedContext.contains("restaurant") ||
                        normalizedContext.contains("hotel") || normalizedContext.contains("meal");
                String cat = isFoodContext ? "Food & Dining" : "Other";
                return new CategoryResult(
                        cat,
                        "Split / Reimbursement",
                        INTENT_REIMBURSEMENT,
                        80,
                        90,
                        true,
                        false,
                        "REIMBURSEMENT_HEURISTIC",
                        "Identified as reimbursement with " + counterpartyName + " (" + (isFoodContext ? "Food & Dining" : "General") + ")."
                );
            } else if (isIncome) {
                return new CategoryResult(
                        "Other",
                        "Personal Income",
                        INTENT_PERSONAL_TRANSFER,
                        50,
                        80,
                        false,
                        true,
                        "PERSON_INCOME_UNREVIEWED",
                        "Received money from " + counterpartyName + ". What was this for?"
                );
            } else {
                return new CategoryResult(
                        "Other",
                        "Personal Transfer",
                        INTENT_PERSONAL_TRANSFER,
                        50,
                        85,
                        false,
                        true,
                        "PERSON_EXPENSE_UNREVIEWED",
                        counterpartyName + " is a person. FinPilot did not guess a spending category."
                );
            }
        }

        // ── SCENARIO B: INCOME INTENTS (Salary, Refund, Cashback) ──
        if (isIncome) {
            if (normalizedContext.contains("salary") || normalizedContext.contains("payroll") ||
                normalizedContext.contains("stipend") || normalizedContext.contains("wages") ||
                normalizedName.contains("salary") || normalizedName.contains("payroll")) {
                return new CategoryResult(
                        "Salary",
                        "Monthly Payroll",
                        INTENT_SALARY,
                        95,
                        95,
                        false,
                        false,
                        "SALARY_HEURISTIC",
                        "Identified salary credit from payroll description."
                );
            } else if (normalizedContext.contains("refund") || normalizedContext.contains("reversal") ||
                       normalizedName.contains("refund") || normalizedName.contains("reversal")) {
                return new CategoryResult(
                        "Refund",
                        "Payment Refund",
                        INTENT_REFUND,
                        95,
                        95,
                        false,
                        false,
                        "REFUND_HEURISTIC",
                        "Identified transaction refund/reversal."
                );
            } else if (normalizedContext.contains("cashback") || normalizedContext.contains("reward") ||
                       normalizedName.contains("cashback") || normalizedName.contains("reward")) {
                return new CategoryResult(
                        "Cashback",
                        "UPI Reward",
                        INTENT_GIFT,
                        95,
                        90,
                        false,
                        false,
                        "CASHBACK_HEURISTIC",
                        "Identified merchant reward / cashback."
                );
            }
        }

        // ── SCENARIO C: UTILITY & SUBSCRIPTION INTENTS ──
        if (CounterpartyIntelligenceEngine.TYPE_UTILITY_PROVIDER.equals(counterpartyType)) {
            return new CategoryResult(
                    "Bills & Utilities",
                    "Utility Bill",
                    INTENT_BILL_PAYMENT,
                    95,
                    95,
                    false,
                    false,
                    "UTILITY_REGISTRY",
                    "Utility bill payment to " + counterpartyName + "."
            );
        }

        if (CounterpartyIntelligenceEngine.TYPE_SUBSCRIPTION_SERVICE.equals(counterpartyType)) {
            return new CategoryResult(
                    "Bills & Utilities",
                    "Digital Subscription",
                    INTENT_SUBSCRIPTION,
                    95,
                    95,
                    false,
                    false,
                    "SUBSCRIPTION_REGISTRY",
                    "Recurring subscription service (" + counterpartyName + ")."
            );
        }

        // ── SCENARIO D: KNOWN MERCHANTS ──
        for (String f : FOOD_MERCHANTS) {
            if (normalizedName.contains(f)) {
                return new CategoryResult(
                        "Food & Dining",
                        "Merchant Purchase",
                        INTENT_PURCHASE,
                        95,
                        95,
                        false,
                        false,
                        "MERCHANT_REGISTRY",
                        "Food & Dining purchase at " + counterpartyName + "."
                );
            }
        }

        for (String s : SHOPPING_MERCHANTS) {
            if (normalizedName.contains(s)) {
                return new CategoryResult(
                        "Shopping",
                        "E-Commerce & Retail",
                        INTENT_PURCHASE,
                        95,
                        95,
                        false,
                        false,
                        "MERCHANT_REGISTRY",
                        "Shopping purchase at " + counterpartyName + "."
                );
            }
        }

        for (String t : TRANSPORT_MERCHANTS) {
            if (normalizedName.contains(t)) {
                return new CategoryResult(
                        "Transport",
                        "Travel & Rides",
                        INTENT_PURCHASE,
                        95,
                        95,
                        false,
                        false,
                        "MERCHANT_REGISTRY",
                        "Travel/transport payment to " + counterpartyName + "."
                );
            }
        }

        for (String h : HEALTHCARE_MERCHANTS) {
            if (normalizedName.contains(h)) {
                return new CategoryResult(
                        "Healthcare",
                        "Pharmacy & Medical",
                        INTENT_PURCHASE,
                        90,
                        90,
                        false,
                        false,
                        "MERCHANT_REGISTRY",
                        "Healthcare expense at " + counterpartyName + "."
                );
            }
        }

        for (String e : ENTERTAINMENT_MERCHANTS) {
            if (normalizedName.contains(e)) {
                return new CategoryResult(
                        "Entertainment",
                        "Movies & Recreation",
                        INTENT_PURCHASE,
                        90,
                        90,
                        false,
                        false,
                        "MERCHANT_REGISTRY",
                        "Entertainment spend at " + counterpartyName + "."
                );
            }
        }

        // ── SCENARIO E: BANK FEES / ATM ──
        if (CounterpartyIntelligenceEngine.TYPE_BANK.equals(counterpartyType)) {
            if (normalizedContext.contains("atm") || normalizedContext.contains("cash wdl") || normalizedContext.contains("withdrawal")) {
                return new CategoryResult(
                        "Other",
                        "Cash Withdrawal",
                        INTENT_CASH_WITHDRAWAL,
                        90,
                        90,
                        false,
                        false,
                        "BANK_ATM_HEURISTIC",
                        "ATM cash withdrawal at " + counterpartyName + "."
                );
            } else if (normalizedContext.contains("charge") || normalizedContext.contains("fee") || normalizedContext.contains("interest")) {
                return new CategoryResult(
                        "Bills & Utilities",
                        "Bank Fee",
                        INTENT_FEE,
                        90,
                        90,
                        false,
                        false,
                        "BANK_FEE_HEURISTIC",
                        "Bank service charge / fee."
                );
            }
        }

        // ── SCENARIO F: DEFAULT FALLBACK ──
        return new CategoryResult(
                isIncome ? "Salary" : "Other",
                "General",
                isIncome ? INTENT_SALARY : INTENT_PURCHASE,
                60,
                60,
                false,
                false,
                "DEFAULT_FALLBACK",
                "Categorized based on default rules."
        );
    }
}
