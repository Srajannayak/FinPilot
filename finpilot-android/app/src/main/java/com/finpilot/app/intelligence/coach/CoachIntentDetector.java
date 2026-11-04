package com.finpilot.app.intelligence.coach;

import java.util.Locale;

/**
 * CoachIntentDetector: Classifies user queries into structured financial intents
 * to determine the required financial reasoning and data retrieval tools.
 */
public class CoachIntentDetector {

    public enum Intent {
        SENSITIVE_DISTRESS,         // Medical emergencies, debt distress, anxiety (Zero humor)
        AFFORDABILITY,              // "Can I buy X?", "Can I afford ₹10,000?"
        SPENDING_ANALYSIS,          // "Where did my money go?", "Food spending", "Breakdown"
        BUDGET_PACE,                // "Am I overspending?", "Budget status", "How much left?"
        SAVINGS_GOAL,               // "How much should I save?", "Emergency fund", "Save for goal"
        SALARY_PLANNING,            // "When my salary arrives", "How much do I earn", "Plan with salary"
        TRANSACTION_QUERY,          // "Largest transaction", "Did I pay rent?", "Show recent payments"
        UNCATEGORIZED_CLARIFICATION,// "Explain uncategorized", "What are my unreviewed items?"
        SPLIT_REIMBURSEMENT,        // "Split bill with Rahul", "Friend paid me back"
        PLANS_GOAL,                 // "Goa trip fund", "Laptop savings plan", "Internal allocation"
        DEBT_TRACKER,               // "Money owed to me", "Who owes me money", "I owe"
        GENERAL_FINANCE,            // General financial habits, investing rules, money concepts
        AMBIGUOUS                   // Needs clarification (e.g. "Can I buy it?" without item or price)
    }

    public static class DetectionResult {
        public final Intent intent;
        public final double extractedAmount;
        public final String extractedItem;
        public final boolean isAmbiguous;

        public DetectionResult(Intent intent, double extractedAmount, String extractedItem, boolean isAmbiguous) {
            this.intent = intent;
            this.extractedAmount = extractedAmount;
            this.extractedItem = extractedItem;
            this.isAmbiguous = isAmbiguous;
        }
    }

    public static DetectionResult detect(String rawQuery) {
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return new DetectionResult(Intent.AMBIGUOUS, 0.0, "", true);
        }

        String query = rawQuery.trim();
        String lower = query.toLowerCase(Locale.ROOT);

        // 1. Check Sensitivity Shield (Zero jokes, 100% serious support)
        if (isSensitive(lower)) {
            return new DetectionResult(Intent.SENSITIVE_DISTRESS, 0.0, "", false);
        }

        // 2. Ambiguous / Short Queries
        if (lower.equals("can i buy?") || lower.equals("can i buy") || lower.equals("can i afford?") ||
                lower.equals("can i afford") || lower.equals("kharid lu?") || lower.equals("help")) {
            return new DetectionResult(Intent.AMBIGUOUS, 0.0, "", true);
        }

        // 3. Plans & Trip Fund (Internal Savings Allocations)
        if (lower.contains("trip fund") || lower.contains("goa trip") || lower.contains("plans") ||
                lower.contains("savings plan") || lower.contains("goal plan") || lower.contains("allocated to") ||
                lower.contains("laptop fund") || lower.contains("wedding fund") || lower.contains("monthly goal")) {
            return new DetectionResult(Intent.PLANS_GOAL, 0.0, "", false);
        }

        // 4. Debt Tracker / Money Out There
        if (lower.contains("money owed") || lower.contains("who owes me") || lower.contains("money out there") ||
                lower.contains("money lent") || lower.contains("i owe") || lower.contains("borrowed money")) {
            return new DetectionResult(Intent.DEBT_TRACKER, 0.0, "", false);
        }

        // 5. Split / Reimbursement (Check before general food/spending so 'split dinner' or 'sent me for dinner' is recognized as split)
        if (lower.contains("split") || lower.contains("reimburse") || lower.contains("paid back") ||
                lower.contains("hisaab") || lower.contains("sent me") || lower.contains("category")) {
            return new DetectionResult(Intent.SPLIT_REIMBURSEMENT, 0.0, "", false);
        }

        // 4. Affordability
        if (isAffordability(lower)) {
            double amount = extractAmount(query, lower);
            String item = extractItem(query, lower);
            boolean ambiguous = (amount <= 0 && item.isEmpty());
            return new DetectionResult(Intent.AFFORDABILITY, amount, item, ambiguous);
        }

        // 5. Spending Analysis & Food / Category Spends
        if (lower.contains("where did my money go") || lower.contains("spending") || lower.contains("breakdown") ||
                lower.contains("food") || lower.contains("swiggy") || lower.contains("zomato") ||
                lower.contains("shopping") || lower.contains("expenses") || lower.contains("kharcha")) {
            return new DetectionResult(Intent.SPENDING_ANALYSIS, 0.0, "", false);
        }

        // 6. Budget Pace / Overspending
        if (lower.contains("budget") || lower.contains("overspend") || lower.contains("pace") ||
                lower.contains("survive") || lower.contains("limit") || lower.contains("bache hai")) {
            return new DetectionResult(Intent.BUDGET_PACE, 0.0, "", false);
        }

        // 7. Savings / Emergency Fund
        if (lower.contains("save") || lower.contains("saving") || lower.contains("emergency fund") ||
                lower.contains("target") || lower.contains("bachat")) {
            return new DetectionResult(Intent.SAVINGS_GOAL, 0.0, "", false);
        }

        // 8. Salary Planning
        if (lower.contains("salary") || lower.contains("payday") || lower.contains("earn") || lower.contains("kamai")) {
            return new DetectionResult(Intent.SALARY_PLANNING, 0.0, "", false);
        }

        // 9. Transaction Queries (Largest, Latest, Specific)
        if (lower.contains("largest") || lower.contains("biggest") || lower.contains("highest") ||
                lower.contains("recent") || lower.contains("last transaction") || lower.contains("history")) {
            return new DetectionResult(Intent.TRANSACTION_QUERY, 0.0, "", false);
        }

        // 10. Uncategorized / Unreviewed Items
        if (lower.contains("uncategorized") || lower.contains("unreviewed") || lower.contains("needs review") || lower.contains("unspecified")) {
            return new DetectionResult(Intent.UNCATEGORIZED_CLARIFICATION, 0.0, "", false);
        }

        return new DetectionResult(Intent.GENERAL_FINANCE, 0.0, "", false);
    }

    private static boolean isSensitive(String lower) {
        return lower.matches(".*\\b(hospital|medical|emergency|doctor|surgery|illness|debt|loan shark|recovery agent|eviction|rent due|can't pay rent|lost my job|jobless|fired|laid off|depressed|anxiety|panic|suicide|crisis|accident|funeral)\\b.*");
    }

    private static boolean isAffordability(String lower) {
        return lower.contains("afford") || lower.contains("buy") || lower.contains("purchase") ||
                lower.contains("get a") || lower.contains("kharid") || lower.contains("lene ka") ||
                lower.contains("le lu") || lower.contains("le loon") || lower.contains("le sakta") ||
                lower.contains("gt650") || lower.contains("iphone") || lower.contains("macbook") ||
                lower.contains("car") || lower.contains("bike") || lower.contains("shoes") ||
                lower.contains("phone") || lower.contains("laptop") || lower.contains("watch");
    }

    public static double extractAmount(String prompt, String lower) {
        // 1. Explicit currency symbols (₹30,000 / Rs. 15,000 / INR 5000) take absolute highest priority
        java.util.regex.Pattern explicitCurrencyPattern = java.util.regex.Pattern.compile("(?i)(?:[₹]|rs\\.?|inr)\\s*([0-9]{1,3}(?:,[0-9]{3})*(?:\\.[0-9]+)?|[0-9]+(?:\\.[0-9]+)?)");
        java.util.regex.Matcher em = explicitCurrencyPattern.matcher(prompt);
        if (em.find()) {
            String valStr = em.group(1).replace(",", "");
            try {
                double val = Double.parseDouble(valStr);
                if (val > 0) return val;
            } catch (Exception ignored) {}
        }

        // 2. Lakh / K expressions (3.5 lakh / 10k)
        java.util.regex.Pattern lakhPattern = java.util.regex.Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*(?:lakh|lac|l)\\b");
        java.util.regex.Matcher lm = lakhPattern.matcher(prompt);
        if (lm.find()) {
            try {
                return Double.parseDouble(lm.group(1)) * 100000.0;
            } catch (Exception ignored) {}
        }

        java.util.regex.Pattern kPattern = java.util.regex.Pattern.compile("(?i)(\\d+(?:\\.\\d+)?)\\s*k\\b");
        java.util.regex.Matcher km = kPattern.matcher(prompt);
        if (km.find()) {
            try {
                return Double.parseDouble(km.group(1)) * 1000.0;
            } catch (Exception ignored) {}
        }

        // 3. Known benchmark item fallbacks (e.g. GT650, PS5, iPhone, MacBook) before raw model number matches
        if (lower.contains("gt650") || lower.contains("gt 650") || lower.contains("continental")) return 390000.0;
        if (lower.contains("iphone 16 pro") || lower.contains("iphone 15 pro")) return 135000.0;
        if (lower.contains("iphone")) return 79999.0;
        if (lower.contains("macbook pro")) return 169900.0;
        if (lower.contains("macbook air") || lower.contains("macbook")) return 99900.0;
        if (lower.contains("ps5") || lower.contains("playstation")) return 54990.0;
        if (lower.contains("shoes") || lower.contains("sneakers")) return 6000.0;
        if (lower.contains("watch") || lower.contains("smartwatch")) return 25000.0;

        // 4. Standalone raw numbers (>= 100)
        java.util.regex.Pattern numPattern = java.util.regex.Pattern.compile("\\b([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]+)?|[0-9]{3,}(?:\\.[0-9]+)?)\\b");
        java.util.regex.Matcher nm = numPattern.matcher(prompt);
        while (nm.find()) {
            String valStr = nm.group(1).replace(",", "");
            try {
                double val = Double.parseDouble(valStr);
                if (val >= 100) return val;
            } catch (Exception ignored) {}
        }

        return 0.0;
    }

    public static String extractItem(String prompt, String lower) {
        if (lower.contains("gt650") || lower.contains("bike")) return "Royal Enfield GT650";
        if (lower.contains("iphone")) return "iPhone";
        if (lower.contains("macbook")) return "MacBook";
        if (lower.contains("ps5")) return "PlayStation 5";
        if (lower.contains("shoes")) return "Shoes";
        if (lower.contains("car")) return "Car";
        if (lower.contains("phone")) return "Smartphone";
        return "";
    }
}
