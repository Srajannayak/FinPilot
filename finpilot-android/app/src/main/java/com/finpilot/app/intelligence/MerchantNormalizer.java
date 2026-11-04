package com.finpilot.app.intelligence;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalizes noisy raw merchant text and UPI payment handles into clean,
 * human-readable canonical merchant names.
 *
 * Examples:
 * - "SWIGGY PVT LTD" -> "Swiggy"
 * - "swiggy@icici" -> "Swiggy"
 * - "AMZN Mktp" -> "Amazon"
 * - "RAHUL KUMAR" -> "Rahul Kumar"
 * - "ZOMATO RESTAURANT" -> "Zomato"
 */
public class MerchantNormalizer {

    // Common corporate and legal suffix patterns to remove
    private static final List<Pattern> LEGAL_SUFFIX_PATTERNS = Arrays.asList(
            Pattern.compile("(?i)\\b(?:private limited|pvt\\.?\\s*ltd\\.?|pvt\\.?|ltd\\.?|limited)\\b"),
            Pattern.compile("(?i)\\b(?:llp|llc|inc\\.?|corp\\.?|corporation)\\b"),
            Pattern.compile("(?i)\\b(?:india|bharat|services|solutions|technologies|enterprises|ventures|ventures india)\\b"),
            Pattern.compile("(?i)\\b(?:retail|stores?|mart|supermart|pos\\s*purchase|pos|mktp|marketplace)\\b"),
            Pattern.compile("(?i)\\b(?:payment|payments|gateway|pg|upi|vpa)\\b")
    );

    // UPI handles suffix pattern: e.g. @okaxis, @okhdfcbank, @ybl, @paytm, @icici, @upi, @axl, @ibl, @apl
    private static final Pattern UPI_HANDLE_PATTERN = Pattern.compile("(?i)@[a-zA-Z0-9._\\-]+$");

    // Trailing digits / store codes: e.g. "Swiggy 123", "Store#405"
    private static final Pattern TRAILING_CODES_PATTERN = Pattern.compile("[#\\-_/]?\\s*\\d{3,}\\b");

    /**
     * Normalizes a raw merchant name or payee identifier into canonical form.
     */
    public static String normalize(String rawMerchant) {
        if (rawMerchant == null || rawMerchant.trim().isEmpty()) {
            return "Bank Transaction";
        }

        String cleaned = rawMerchant.trim();

        // 1. Remove UPI handle (@upi, @okaxis, etc.)
        cleaned = UPI_HANDLE_PATTERN.matcher(cleaned).replaceAll("");

        // 2. Remove common transaction prefixes like "to ", "at ", "for ", "towards ", "fvg: ", "fav: "
        cleaned = cleaned.replaceAll("(?i)^(?:to|at|for|towards|fvg:?|fav:?|favouring:?|paid to|sent to)\\s+", "");

        // If the cleaned text is pure bank boilerplate, return neutral "Bank Transaction"
        if (isBankBoilerplate(cleaned)) {
            return "Bank Transaction";
        }

        // Check alias registry directly first (e.g. "ANI Technologies Pvt Ltd", "Innovative Retail Technologies")
        MerchantAliasRegistry.MerchantInfo directMatch = MerchantAliasRegistry.findMatch(cleaned);
        if (directMatch != null) {
            return directMatch.getCanonicalName();
        }

        // 3. Remove corporate / legal suffixes
        for (Pattern p : LEGAL_SUFFIX_PATTERNS) {
            cleaned = p.matcher(cleaned).replaceAll(" ");
        }

        // 4. Remove trailing store IDs / numeric codes
        cleaned = TRAILING_CODES_PATTERN.matcher(cleaned).replaceAll(" ");

        // 5. Clean punctuation and multiple whitespace
        cleaned = cleaned.replaceAll("[^a-zA-Z0-9\\s&'.-]", " ");
        cleaned = cleaned.replaceAll("\\s+", " ").trim();

        if (cleaned.isEmpty()) {
            return capitalise(rawMerchant.trim());
        }

        // 6. Check canonical alias dictionary on stripped string
        MerchantAliasRegistry.MerchantInfo aliasMatch = MerchantAliasRegistry.findMatch(cleaned);
        if (aliasMatch != null) {
            return aliasMatch.getCanonicalName();
        }

        // 7. Format with clean title-casing
        return capitalise(cleaned);
    }

    /**
     * Converts a string to Title Case while keeping short acronyms or contractions intact.
     */
    public static String capitalise(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] words = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                if (w.length() == 1) {
                    sb.append(Character.toUpperCase(w.charAt(0)));
                } else if (w.equalsIgnoreCase("and") || w.equals("&")) {
                    sb.append("&");
                } else {
                    sb.append(Character.toUpperCase(w.charAt(0)));
                    sb.append(w.substring(1).toLowerCase(Locale.ENGLISH));
                }
                sb.append(' ');
            }
        }
        return sb.toString().trim();
    }

    public static boolean isBankBoilerplate(String s) {
        if (s == null) return true;
        String clean = s.trim().toLowerCase(Locale.ENGLISH);
        if (clean.isEmpty() || clean.length() < 2) return true;

        // Currency markers & pure numbers
        if (clean.startsWith("rs") || clean.startsWith("inr") || clean.startsWith("₹") ||
                clean.matches("^(?:rs[.:]?|inr|₹)\\s*[0-9,.]+.*") || clean.matches("^[0-9,.]+$")) {
            return true;
        }

        // Account & Banking keywords
        if (clean.startsWith("a/c") || clean.startsWith("a c ") || clean.startsWith("acct") ||
                clean.startsWith("account") || clean.startsWith("card") || clean.startsWith("ending") ||
                clean.startsWith("your a/c") || clean.startsWith("your account")) {
            return true;
        }

        // Action verbs & transaction rails & security warnings
        if (clean.equals("credited") || clean.equals("debited") || clean.equals("spent") ||
                clean.equals("withdrawn") || clean.equals("deposited") || clean.equals("transferred") ||
                clean.startsWith("credited for") || clean.startsWith("debited for") ||
                clean.startsWith("credited by") || clean.startsWith("debited by") ||
                clean.startsWith("credited with") || clean.startsWith("debited with") ||
                clean.startsWith("mob bk") || clean.startsWith("mobile banking") ||
                clean.startsWith("net banking") || clean.startsWith("internet banking") ||
                clean.startsWith("avl bal") || clean.startsWith("avail bal") || clean.startsWith("available balance") ||
                clean.startsWith("bal") || clean.startsWith("balance") ||
                clean.startsWith("ref no") || clean.startsWith("ref") || clean.startsWith("rrn") || clean.startsWith("utr") ||
                clean.startsWith("never share") || clean.startsWith("otp") || clean.startsWith("pin") || clean.startsWith("cvv") ||
                clean.equals("upi") || clean.equals("vpa") || clean.equals("imps") || clean.equals("neft") ||
                clean.equals("transaction") || clean.equals("upi transaction") || clean.equals("bank transaction") ||
                clean.equals("pos") || clean.equals("pos purchase") || clean.equals("atm") || clean.equals("atm wdl")) {
            return true;
        }

        return false;
    }
}
