package com.finpilot.app.intelligence;

import android.content.Context;

import com.finpilot.app.database.CounterpartyProfileEntity;
import com.finpilot.app.database.LocalTransactionDatabase;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Counterparty Intelligence Engine:
 * Strictly decouples "WHO" (Counterparty identity & type) from "WHAT" (Spending Category).
 *
 * Evaluates:
 * - Known merchant registry (Swiggy, Amazon, Uber, Blinkit, etc.)
 * - Known bank entities (HDFC, SBI, Union Bank, ICICI, etc.)
 * - Known utility & subscription services (BESCOM, Netflix, Spotify, etc.)
 * - Personal-name heuristic patterns (First + Last names, Indian honorifics/initials)
 * - Saved user counterparty profiles from Room DB
 *
 * CRITICAL RULE:
 * Names like "Rahul Kumar", "Trisha R Prabhu", "Amit Sharma" are classified as PERSON (never merchant, never category).
 */
public class CounterpartyIntelligenceEngine {

    public static final String TYPE_MERCHANT             = "MERCHANT";
    public static final String TYPE_PERSON               = "PERSON";
    public static final String TYPE_BANK                 = "BANK";
    public static final String TYPE_UTILITY_PROVIDER     = "UTILITY_PROVIDER";
    public static final String TYPE_SUBSCRIPTION_SERVICE = "SUBSCRIPTION_SERVICE";
    public static final String TYPE_GOVERNMENT           = "GOVERNMENT";
    public static final String TYPE_EMPLOYER             = "EMPLOYER";
    public static final String TYPE_UNKNOWN              = "UNKNOWN";

    public static class CounterpartyResult {
        public final String name;
        public final String type;
        public final int confidence;
        public final String source;

        public CounterpartyResult(String name, String type, int confidence, String source) {
            this.name = name != null ? name.trim() : "Unknown";
            this.type = type != null ? type : TYPE_UNKNOWN;
            this.confidence = confidence;
            this.source = source != null ? source : "HEURISTIC";
        }
    }

    // Curated known merchants
    private static final Set<String> KNOWN_MERCHANTS = new HashSet<>(Arrays.asList(
            "swiggy", "zomato", "blinkit", "zepto", "instamart", "bigbasket", "dunzo",
            "amazon", "flipkart", "myntra", "ajio", "nykaa", "tata cliq", "tata neu", "meesho",
            "uber", "ola", "rapido", "irctc", "makemytrip", "goibibo", "redbus", "yatra", "cleartrip",
            "dmart", "reliance fresh", "reliance retail", "reliance digital", "croma", "ikea", "decathlon",
            "starbucks", "mcdonalds", "kfc", "dominos", "pizza hut", "burger king", "subway", "barbeque nation",
            "bookmyshow", "pvr", "inox", "cinepolis", "cultfit", "curefit", "urban company",
            "apollo pharmacy", "1mg", "pharmeasy", "netmeds", "medplus"
    ));

    // Curated known banks
    private static final Set<String> KNOWN_BANKS = new HashSet<>(Arrays.asList(
            "union bank", "union bank of india", "hdfc", "hdfc bank", "icici", "icici bank",
            "sbi", "state bank of india", "axis", "axis bank", "kotak", "kotak mahindra bank",
            "punjab national bank", "pnb", "bank of baroda", "bob", "canara bank", "indusind",
            "idfc", "idfc first", "idfc first bank", "yes bank", "federal bank", "rbl bank",
            "central bank of india", "indian bank", "uco bank", "bank of india"
    ));

    // Curated known utilities
    private static final Set<String> KNOWN_UTILITIES = new HashSet<>(Arrays.asList(
            "bescom", "tsspdcl", "msedcl", "tneb", "cesc", "adani electricity", "tata power",
            "adani gas", "igl", "mahanagar gas", "gujarat gas", "bwssb", "djb", "jal board",
            "airtel", "jio", "vi", "vodafone idea", "bsnl", "act fibernet", "tata play", "dish tv", "sun direct"
    ));

    // Curated known subscriptions
    private static final Set<String> KNOWN_SUBSCRIPTIONS = new HashSet<>(Arrays.asList(
            "netflix", "spotify", "youtube", "youtube premium", "hotstar", "disney+ hotstar",
            "amazon prime", "apple", "apple services", "google one", "google storage", "chatgpt",
            "openai", "icloud", "microsoft 365", "playstation network", "xbox game pass"
    ));

    // Curated known investment platforms
    private static final Set<String> KNOWN_INVESTMENTS = new HashSet<>(Arrays.asList(
            "zerodha", "groww", "upstox", "kuvera", "indmoney", "coin", "etmoney", "angel one",
            "5paisa", "motilal oswal", "sharekhan", "nippon india", "mirae asset", "hdfc mf", "sbi mf"
    ));

    // Common personal names & honorific patterns
    private static final Pattern PERSON_NAME_PATTERN = Pattern.compile(
            "^[A-Z][a-z]+(\\s+[A-Z]\\.?)*(\\s+[A-Z][a-z]+)+$", Pattern.CASE_INSENSITIVE
    );

    private static final Set<String> COMMON_INDIAN_FIRST_NAMES = new HashSet<>(Arrays.asList(
            "rahul", "trisha", "amit", "arun", "priya", "ankit", "neha", "siddharth", "rohit",
            "sneha", "vikram", "pooja", "deepak", "ananya", "suresh", "ramesh", "rajesh", "sunil",
            "manoj", "vijay", "ajay", "kiran", "shweta", "radhika", "varun", "kavita", "gaurav",
            "aditya", "sanjay", "ashish", "divya", "karthik", "harish", "megha", "tanvi", "nikhil",
            "pranav", "swati", "abhishek", "aakash", "vineet", "vishal", "rohan", "alok", "preeti"
    ));

    private static final Set<String> COMMON_INDIAN_SURNAMES = new HashSet<>(Arrays.asList(
            "kumar", "sharma", "singh", "verma", "patel", "prabhu", "gupta", "mehta", "shukla",
            "nair", "reddy", "rao", "iyer", "iyengar", "joshi", "kulkarni", "mishra", "pandey",
            "kapoor", "bhat", "shetty", "das", "banerjee", "chatterjee", "sen", "ghosh", "mukherjee",
            "agarwal", "jain", "bose", "deshmukh", "chavan", "patil", "mali", "kamat", "hegde"
    ));

    /**
     * Classifies counterparty name into a typed entity (PERSON, MERCHANT, BANK, etc.)
     */
    public static CounterpartyResult classifyCounterparty(String rawName, Context context) {
        if (rawName == null || rawName.trim().isEmpty()) {
            return new CounterpartyResult("Unknown", TYPE_UNKNOWN, 10, "DEFAULT");
        }

        String name = rawName.trim();
        String normalized = name.toLowerCase(Locale.ROOT);

        // 1. Check persistent user profile in Room DB if context is available
        if (context != null) {
            try {
                CounterpartyProfileEntity profile = LocalTransactionDatabase.getInstance(context)
                        .counterpartyProfileDao().getByKey(normalized);
                if (profile != null) {
                    return new CounterpartyResult(
                            (profile.displayName != null && !profile.displayName.trim().isEmpty()) ? profile.displayName : name,
                            profile.counterpartyType,
                            profile.confidence,
                            "SAVED_PROFILE"
                    );
                }
            } catch (Exception ignored) {}
        }

        // 2. Check Known Banks
        for (String bank : KNOWN_BANKS) {
            if (normalized.equals(bank) || normalized.contains(bank)) {
                return new CounterpartyResult(name, TYPE_BANK, 95, "KNOWN_BANK_REGISTRY");
            }
        }

        // 3. Check Known Utilities
        for (String utility : KNOWN_UTILITIES) {
            if (normalized.equals(utility) || normalized.contains(utility)) {
                return new CounterpartyResult(name, TYPE_UTILITY_PROVIDER, 95, "KNOWN_UTILITY_REGISTRY");
            }
        }

        // 4. Check Known Merchants
        for (String merchant : KNOWN_MERCHANTS) {
            if (normalized.equals(merchant) || normalized.contains(merchant)) {
                return new CounterpartyResult(name, TYPE_MERCHANT, 95, "KNOWN_MERCHANT_REGISTRY");
            }
        }

        // 5. Check Known Subscriptions
        for (String sub : KNOWN_SUBSCRIPTIONS) {
            if (normalized.equals(sub) || normalized.contains(sub)) {
                return new CounterpartyResult(name, TYPE_SUBSCRIPTION_SERVICE, 95, "KNOWN_SUBSCRIPTION_REGISTRY");
            }
        }

        // 6. Check Known Investment platforms
        for (String inv : KNOWN_INVESTMENTS) {
            if (normalized.equals(inv) || normalized.contains(inv)) {
                return new CounterpartyResult(name, TYPE_MERCHANT, 95, "KNOWN_INVESTMENT_REGISTRY");
            }
        }

        // 7. Check for Corporate / Merchant Indicators (Pvt Ltd, LLC, Inc, Store, Mart, Cafe, Restaurant, Foods)
        if (normalized.contains("pvt ltd") || normalized.contains("private limited") ||
            normalized.contains("limited") || normalized.contains("ltd") ||
            normalized.contains("store") || normalized.contains("mart") ||
            normalized.contains("supermarket") || normalized.contains("bakery") ||
            normalized.contains("cafe") || normalized.contains("restaurant") ||
            normalized.contains("foods") || normalized.contains("enterprises") ||
            normalized.contains("agency") || normalized.contains("traders") ||
            normalized.contains("solutions") || normalized.contains("technologies")) {
            return new CounterpartyResult(name, TYPE_MERCHANT, 90, "MERCHANT_CORPORATE_SUFFIX");
        }

        // 8. Check for Person Name Indicators (First Name + Last Name matching human names)
        String[] tokens = normalized.split("\\s+");
        if (tokens.length >= 2) {
            boolean hasFirstName = COMMON_INDIAN_FIRST_NAMES.contains(tokens[0]);
            boolean hasSurname = COMMON_INDIAN_SURNAMES.contains(tokens[tokens.length - 1]);
            if (hasFirstName || hasSurname) {
                return new CounterpartyResult(name, TYPE_PERSON, 90, "PERSON_NAME_DICTIONARY");
            }
        } else if (tokens.length == 1) {
            if (COMMON_INDIAN_FIRST_NAMES.contains(tokens[0])) {
                return new CounterpartyResult(name, TYPE_PERSON, 85, "PERSON_SINGLE_NAME");
            }
        }

        // 9. Heuristic Pattern: Matches 2-3 capitalized human name tokens (e.g. "Trisha R Prabhu", "Rahul Kumar", "Arun P")
        if (PERSON_NAME_PATTERN.matcher(name).matches()) {
            return new CounterpartyResult(name, TYPE_PERSON, 80, "PERSON_NAME_PATTERN");
        }

        // 10. Fallback: If 2-3 simple words without merchant keywords, lean toward PERSON with review flag
        if (tokens.length >= 2 && tokens.length <= 4 && !normalized.contains("bank") && !normalized.contains("upi") && !normalized.contains("txn")) {
            return new CounterpartyResult(name, TYPE_PERSON, 70, "HEURISTIC_PERSON_DEFAULT");
        }

        return new CounterpartyResult(name, TYPE_UNKNOWN, 50, "FALLBACK_UNKNOWN");
    }
}
