package com.finpilot.app.intelligence;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.database.TransactionEntity;
import com.finpilot.app.util.CurrencyHelper;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FinPilot AI Coach Engine:
 * Generates natural Gen-Z, meme-styled, culturally relevant (Indian/UPI/Swiggy),
 * and multilingual (English, Hinglish, Kannada, Tulu) financial advice on top of deterministic Room data.
 */
public class FinPilotCoachEngine {

    public static final String LANG_ADAPTIVE = "ADAPTIVE";
    public static final String LANG_ENGLISH  = "ENGLISH";
    public static final String LANG_HINGLISH = "HINGLISH";
    public static final String LANG_KANNADA  = "KANNADA";
    public static final String LANG_TULU     = "TULU";

    public static class FinancialContext {
        public double initialBalance;
        public double totalIncome;
        public double totalExpense;
        public double netBalance;
        public Double monthlySalary;
        public String salaryFrequency;
        public double monthlyBudget;
        public List<CategoryTotal> categoryTotals;
        public List<TransactionEntity> allTransactions;
        public String nickname;
        public String languagePreference;
        public com.finpilot.app.intelligence.coach.CompanionProfile companionProfile;

        public FinancialContext(double initialBalance, double totalIncome, double totalExpense, Double monthlySalary,
                                double monthlyBudget, List<CategoryTotal> categoryTotals,
                                List<TransactionEntity> allTransactions, String nickname, String languagePreference,
                                com.finpilot.app.intelligence.coach.CompanionProfile companionProfile) {
            this.initialBalance = initialBalance;
            this.totalIncome = totalIncome;
            this.totalExpense = totalExpense;
            this.netBalance = initialBalance + totalIncome - totalExpense;
            this.monthlySalary = monthlySalary;
            this.salaryFrequency = "MONTHLY";
            this.monthlyBudget = monthlyBudget > 0 ? monthlyBudget : (monthlySalary != null ? monthlySalary * 0.7 : 25000.0);
            this.categoryTotals = categoryTotals;
            this.allTransactions = allTransactions;
            this.nickname = (nickname != null && !nickname.trim().isEmpty()) ? nickname.trim() : "Rahul";
            this.languagePreference = (languagePreference != null) ? languagePreference : LANG_ADAPTIVE;
            this.companionProfile = (companionProfile != null) ? companionProfile : new com.finpilot.app.intelligence.coach.CompanionProfile();
        }

        public FinancialContext(double initialBalance, double totalIncome, double totalExpense, Double monthlySalary,
                                double monthlyBudget, List<CategoryTotal> categoryTotals,
                                List<TransactionEntity> allTransactions, String nickname, String languagePreference) {
            this(initialBalance, totalIncome, totalExpense, monthlySalary, monthlyBudget, categoryTotals, allTransactions, nickname, languagePreference, new com.finpilot.app.intelligence.coach.CompanionProfile());
        }

        public FinancialContext(double totalIncome, double totalExpense, double monthlyBudget,
                                List<CategoryTotal> categoryTotals, List<TransactionEntity> allTransactions,
                                String nickname, String languagePreference) {
            this(0.0, totalIncome, totalExpense, null, monthlyBudget, categoryTotals, allTransactions, nickname, languagePreference, new com.finpilot.app.intelligence.coach.CompanionProfile());
        }
    }

    public static class CoachResponse {
        public final String text;
        public final String effectiveLanguage;
        public final boolean isSensitive;
        public final String verdictTier; // "COMFORTABLE", "POSSIBLE", "RISKY", "UNAFFORDABLE", "NEUTRAL"

        public CoachResponse(String text, String effectiveLanguage, boolean isSensitive, String verdictTier) {
            this.text = text;
            this.effectiveLanguage = effectiveLanguage;
            this.isSensitive = isSensitive;
            this.verdictTier = verdictTier;
        }
    }

    /**
     * Primary entry point: Generates a fully reasoned, personalized, context-aware AI Coach response.
     */
    public static CoachResponse generateResponse(FinancialContext ctx, String userPrompt) {
        if (ctx == null) {
            return new CoachResponse("I don't have enough financial context to answer right now.", LANG_ENGLISH, false, "NEUTRAL");
        }

        String prompt = (userPrompt != null) ? userPrompt.trim() : "";
        String lower = prompt.toLowerCase(Locale.ROOT);
        String lang = resolveLanguage(ctx.languagePreference, lower);

        // 1. Check Sensitivity Shield (Medical, Debt distress, Anxiety -> ZERO jokes)
        if (isSensitiveTopic(lower)) {
            return handleSensitiveTopic(ctx, prompt, lang);
        }

        // 2. Affordability / Purchase Analysis (e.g. "Can I buy GT650?", "Can I afford...")
        if (isAffordabilityQuery(lower)) {
            return handleAffordability(ctx, prompt, lower, lang);
        }

        // 3. Spending Breakdown & Food Delivery (Swiggy / Zomato / Food spending)
        if (lower.contains("food") || lower.contains("swiggy") || lower.contains("zomato") ||
                lower.contains("overspend") || lower.contains("where did my money go") || lower.contains("breakdown")) {
            return handleSpendingBreakdown(ctx, lower, lang);
        }

        // 4. Budget Pace / Limits
        if (lower.contains("budget") || lower.contains("pace") || lower.contains("limit") || lower.contains("survive")) {
            return handleBudgetPace(ctx, lower, lang);
        }

        // 5. Savings Goal / Emergency Fund / Savings Advice
        if (lower.contains("save") || lower.contains("saving") || lower.contains("emergency fund") ||
                lower.contains("how much should i keep") || lower.contains("plan next month")) {
            return handleSavingsAdvice(ctx, lower, lang);
        }

        // 6. Financial Health / Progress / Overview
        if (lower.contains("how am i") || lower.contains("status") || lower.contains("improving") ||
                lower.contains("score") || lower.contains("overview") || lower.contains("summary")) {
            return handleHealthScore(ctx, lower, lang);
        }

        // 7. Largest / Biggest Transaction
        if (lower.contains("largest") || lower.contains("biggest") || lower.contains("high") || lower.contains("max spend")) {
            return handleLargestTransaction(ctx, lower, lang);
        }

        // 8. Split / Reimbursement / UPI culture
        if (lower.contains("split") || lower.contains("reimburse") || lower.contains("send kar") || lower.contains("pay you later")) {
            return handleSplitDiscussion(ctx, lower, lang);
        }

        // 9. Unspecified / Category Explanation
        if (lower.contains("unspecified") || lower.contains("uncategorized") || lower.contains("explain this") || lower.contains("what was this")) {
            return handleUnspecifiedDiscussion(ctx, lower, lang);
        }

        // 10. General Conversational / Fallback
        return handleGeneralFallback(ctx, prompt, lower, lang);
    }

    /**
     * Resolves effective language based on preference and adaptive keyword detection.
     */
    public static String resolveLanguage(String preference, String lowerQuery) {
        if (LANG_ENGLISH.equalsIgnoreCase(preference)) return LANG_ENGLISH;
        if (LANG_HINGLISH.equalsIgnoreCase(preference)) return LANG_HINGLISH;
        if (LANG_KANNADA.equalsIgnoreCase(preference)) return LANG_KANNADA;
        if (LANG_TULU.equalsIgnoreCase(preference)) return LANG_TULU;

        // ADAPTIVE Mode: Inspect query for linguistic markers
        if (containsHindiMarkers(lowerQuery)) return LANG_HINGLISH;
        if (containsKannadaMarkers(lowerQuery)) return LANG_KANNADA;
        if (containsTuluMarkers(lowerQuery)) return LANG_TULU;

        return LANG_ENGLISH;
    }

    public static boolean containsHindiMarkers(String text) {
        return text.matches(".*\\b(bhai|kya|hai|paisa|paise|nahi|kharidna|bana|thoda|yaar|sapna|scene|matlab|dekhna|lena|chalega|ghar|kaise|kitna|karoon|batao|karo|raha|rahi)\\b.*");
    }

    public static boolean containsKannadaMarkers(String text) {
        return text.matches(".*\\b(nanage|idu|aagutta|swalpa|maadona|tumba|illa|beku|kodtide|aase|nimma|duddu|hana|hege|eshtu|madoke|agalla|madodu)\\b.*");
    }

    public static boolean containsTuluMarkers(String text) {
        return text.matches(".*\\b(enk|aavara|marre|thoole|panavu|dane|ijji|undu|malpu|apund|apuji)\\b.*");
    }

    /**
     * Sensitivity Shield: Detects medical emergencies, debt distress, job loss, or anxiety.
     */
    public static boolean isSensitiveTopic(String lower) {
        return lower.matches(".*\\b(hospital|medical|emergency|doctor|surgery|illness|debt|loan shark|recovery agent|eviction|rent due|can't pay rent|lost my job|jobless|fired|laid off|depressed|anxiety|panic|suicide|crisis|accident|funeral)\\b.*");
    }

    private static CoachResponse handleSensitiveTopic(FinancialContext ctx, String prompt, String lang) {
        String resp;
        if (LANG_HINGLISH.equals(lang)) {
            resp = ctx.nickname + ", ye situation serious hai aur hum isme koi compromise nahi karenge.\n\n" +
                    "Aapka current available balance " + CurrencyHelper.formatRupee(ctx.netBalance) + " hai.\n\n" +
                    "Priority checklist:\n" +
                    "1. Pehle essential emergency expenses aur basic survival (food/rent/medicine) secure karein.\n" +
                    "2. Saare non-essential subscriptions aur discretionary spends turant freeze kar dein.\n" +
                    "3. Agar debt ya hospital payments hain, toh structured payment timeline request karein.\n\n" +
                    "Main yahan aapki budgeting ko adjust karne ke liye ready hoon.";
        } else if (LANG_KANNADA.equals(lang)) {
            resp = ctx.nickname + ", idu thumba important situation. Financial safety first.\n\n" +
                    "Nimma current balance " + CurrencyHelper.formatRupee(ctx.netBalance) + " ide.\n\n" +
                    "1. Essential medical mathu survival expenses ge first priority kodi.\n" +
                    "2. Ella unnecessary spending iga stop maadi.\n" +
                    "3. Emergency plan create maadona. Naanu help madtini.";
        } else {
            resp = ctx.nickname + ", this is an urgent financial priority and we'll treat it with complete focus.\n\n" +
                    "Your current available balance is " + CurrencyHelper.formatRupee(ctx.netBalance) + ".\n\n" +
                    "Action Steps:\n" +
                    "1. Prioritize essential medical care and basic shelter/food above all else.\n" +
                    "2. Immediately pause all discretionary spending and recurring subscriptions.\n" +
                    "3. If managing medical or debt obligations, request an itemized bill or structured payment plan.\n\n" +
                    "I am here to help you navigate your local numbers step-by-step.";
        }
        return new CoachResponse(resp, lang, true, "SENSITIVE");
    }

    private static boolean isAffordabilityQuery(String lower) {
        return lower.contains("afford") || lower.contains("buy") || lower.contains("purchase") ||
                lower.contains("get a") || lower.contains("kharid") || lower.contains("lene ka") ||
                lower.contains("gt650") || lower.contains("iphone") || lower.contains("macbook") ||
                lower.contains("car") || lower.contains("bike") || lower.contains("take a loan");
    }

    private static CoachResponse handleAffordability(FinancialContext ctx, String prompt, String lower, String lang) {
        double estimatedCost = extractEstimatedPrice(prompt, lower);
        double balance = ctx.netBalance;

        String tier;
        if (balance >= estimatedCost * 1.5 && estimatedCost > 0) {
            tier = "COMFORTABLE";
        } else if (balance >= estimatedCost && estimatedCost > 0) {
            tier = "POSSIBLE";
        } else if (balance >= estimatedCost * 0.7 && estimatedCost > 0) {
            tier = "RISKY";
        } else {
            tier = "UNAFFORDABLE";
        }

        String resp;
        if ("UNAFFORDABLE".equals(tier)) {
            double gap = Math.max(0, estimatedCost - balance);
            double monthlySavingsTarget = Math.round(gap / 12.0);

            if (LANG_HINGLISH.equals(lang)) {
                resp = "Technically, aap sapne dekh sakte ho.\n\n" +
                        "Financially... bhai 😭\n\n" +
                        "Current balance: " + CurrencyHelper.formatRupee(balance) + "\n" +
                        "Estimated target: " + CurrencyHelper.formatRupee(estimatedCost) + "\n" +
                        "Gap: " + CurrencyHelper.formatRupee(gap) + "\n\n" +
                        "Dreams: 📈\n" +
                        "Bank balance: 📉\n" +
                        "Mathematics: absolutely not 💀\n\n" +
                        "Bhai, ₹" + CurrencyHelper.formatRupee(balance) + " ke saath ye purchase plan 'budget entered the chat and immediately left' type hai.\n\n" +
                        "Agar hum har mahine approximately " + CurrencyHelper.formatRupee(monthlySavingsTarget) + " save karein, toh 12 months mein reality ban sakti hai. Dream cancelled nahi hai, bas 'coming soon' hai! 🏍️";
            } else if (LANG_KANNADA.equals(lang)) {
                resp = "Aase idre super bro... aadre bank balance swalpa bere opinion kodtide 💀\n\n" +
                        "Current balance: " + CurrencyHelper.formatRupee(balance) + "\n" +
                        "Purchase target: " + CurrencyHelper.formatRupee(estimatedCost) + "\n" +
                        "Gap: " + CurrencyHelper.formatRupee(gap) + "\n\n" +
                        "Verdict: 🔴 Not currently affordable.\n\n" +
                        "First savings target build maadona. Month ge ~" + CurrencyHelper.formatRupee(monthlySavingsTarget) + " save maadidre 1 year alli purchase ready aagutte!";
            } else if (LANG_TULU.equals(lang)) {
                resp = "Panavu balance thoole marre 😭\n\n" +
                        "Current balance: " + CurrencyHelper.formatRupee(balance) + "\n" +
                        "Purchase target: " + CurrencyHelper.formatRupee(estimatedCost) + "\n\n" +
                        "Itta purchase aavara apuji 💀 First savings target plan malpu.";
            } else {
                resp = "Short answer: not comfortably right now.\n\n" +
                        "Current balance: " + CurrencyHelper.formatRupee(balance) + "\n" +
                        "Estimated purchase: " + CurrencyHelper.formatRupee(estimatedCost) + "\n" +
                        "Gap: " + CurrencyHelper.formatRupee(gap) + "\n\n" +
                        "Dreams: 📈\n" +
                        "Bank balance: 📉\n" +
                        "Mathematics: 💀\n\n" +
                        "Verdict: 🔴 Not currently affordable.\n\n" +
                        "Respectfully, your wallet is asking for a timeout. If we set aside approximately " +
                        CurrencyHelper.formatRupee(monthlySavingsTarget) + "/month, you can hit this target safely in 12 months without taking high-interest debt.";
            }

            if (ctx.monthlySalary != null && ctx.monthlySalary >= estimatedCost) {
                resp += "\n\n💡 Income Planning: Your monthly salary of " + CurrencyHelper.formatRupee(ctx.monthlySalary) +
                        " can cover this over time, but right now your available bank balance cannot cover the upfront cost.";
            }
        } else if ("COMFORTABLE".equals(tier)) {
            if (LANG_HINGLISH.equals(lang)) {
                resp = "🟢 Verdict: Comfortable!\n\n" +
                        "Aapka balance (" + CurrencyHelper.formatRupee(balance) + ") is purchase (" + CurrencyHelper.formatRupee(estimatedCost) + ") ko aaram se handle kar sakta hai.\n\n" +
                        "Wallet ne conditional green flag de diya hai! 😂 Safe to proceed.";
            } else if (LANG_KANNADA.equals(lang)) {
                resp = "🟢 Verdict: Comfortable!\n\n" +
                        "Nimma balance " + CurrencyHelper.formatRupee(balance) + " ide. Idu comfortably budget olage ide. Go ahead! 👍";
            } else {
                resp = "🟢 Verdict: Comfortable!\n\n" +
                        "Your current balance of " + CurrencyHelper.formatRupee(balance) + " easily accommodates this " +
                        CurrencyHelper.formatRupee(estimatedCost) + " purchase with a safe buffer remaining.\n\n" +
                        "Your wallet has officially given approval. Enjoy! 👏";
            }
        } else {
            if (LANG_HINGLISH.equals(lang)) {
                resp = "🟡 Verdict: Possible, but thoda financially sus 👀\n\n" +
                        "Purchase price: " + CurrencyHelper.formatRupee(estimatedCost) + "\n" +
                        "Current balance: " + CurrencyHelper.formatRupee(balance) + "\n\n" +
                        "Aap le toh sakte ho, but iske baad month-end tak emergency buffer tight ho jayega. Future-" + ctx.nickname + " complain karega! 😭";
            } else {
                resp = "🟡 Verdict: Possible, but requires caution 👀\n\n" +
                        "Purchase: " + CurrencyHelper.formatRupee(estimatedCost) + "\n" +
                        "Current Balance: " + CurrencyHelper.formatRupee(balance) + "\n\n" +
                        "You CAN buy it, but it will consume a major chunk of your available funds. Not illegal... just financially risky. Keep emergency reserves safe!";
            }
        }

        return new CoachResponse(resp, lang, false, tier);
    }

    private static CoachResponse handleSpendingBreakdown(FinancialContext ctx, String lower, String lang) {
        double foodSpent = 0;
        if (ctx.categoryTotals != null) {
            for (CategoryTotal ct : ctx.categoryTotals) {
                if ("Food & Dining".equalsIgnoreCase(ct.category)) {
                    foodSpent = ct.total;
                    break;
                }
            }
        }

        String resp;
        if (foodSpent > 3000) {
            if (LANG_HINGLISH.equals(lang)) {
                resp = "₹" + CurrencyHelper.formatRupee(foodSpent) + " on food so far... 😭\n\n" +
                        "Bhai, your stomach is clearly operating on a VIP platinum subscription.\n" +
                        "Swiggy aur Zomato aapke roommates nahi hain bro! 😂\n\n" +
                        "Total expenses this month: " + CurrencyHelper.formatRupee(ctx.totalExpense) + "\n\n" +
                        "Maybe let's make the next few days a 'ghar ka khaana comeback arc' 🥗";
            } else if (LANG_KANNADA.equals(lang)) {
                resp = "Food spending: " + CurrencyHelper.formatRupee(foodSpent) + " 😭\n\n" +
                        "Swalpa control maadona bro. Swiggy/Zomato delivery thumba jaasti aagide.\n" +
                        "Total monthly expense: " + CurrencyHelper.formatRupee(ctx.totalExpense) + ".\n" +
                        "Next few days home food try maadona! 🥗";
            } else {
                resp = "₹" + CurrencyHelper.formatRupee(foodSpent) + " spent on food delivery & dining 😭\n\n" +
                        "Bro, Swiggy and Zomato aren't your roommates. That's a major portion of your monthly expenses (" +
                        CurrencyHelper.formatRupee(ctx.totalExpense) + ").\n\n" +
                        "Time for a 'home-cooked meal comeback arc' before your wallet calls for backup! 😂🥗";
            }
        } else if (foodSpent > 0) {
            resp = "You've spent " + CurrencyHelper.formatRupee(foodSpent) + " on Food & Dining so far out of " +
                    CurrencyHelper.formatRupee(ctx.totalExpense) + " total expenses. Your stomach is well-fed and your budget is still alive. Solid pace! 👍";
        } else {
            resp = "No food transactions logged yet! Either you're surviving on photosynthesis or you haven't added your lunch receipts yet. 🌱";
        }

        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleBudgetPace(FinancialContext ctx, String lower, String lang) {
        FinancialInsightsEngine.BudgetPaceResult pace =
                FinancialInsightsEngine.calculateBudgetPace(ctx.monthlyBudget, ctx.totalExpense);

        String resp;
        if (pace.isOnTrack) {
            resp = "🎯 Budget pace: On track!\n\n" +
                    "Budget limit: " + CurrencyHelper.formatRupee(ctx.monthlyBudget) + "\n" +
                    "Spent so far: " + CurrencyHelper.formatRupee(ctx.totalExpense) + "\n" +
                    "Recommended daily spend: ~" + CurrencyHelper.formatRupee(pace.recommendedDailyRate) + "/day.\n\n" +
                    "We love to see it. Keep cruising smoothly! ✨";
        } else {
            if (LANG_HINGLISH.equals(lang)) {
                resp = "🚨 " + ctx.nickname + ", budget has entered its villain arc!\n\n" +
                        "Spent: " + CurrencyHelper.formatRupee(ctx.totalExpense) + " / Budget: " + CurrencyHelper.formatRupee(ctx.monthlyBudget) + "\n" +
                        "Projected overshoot: ~" + CurrencyHelper.formatRupee(pace.projectedDelta) + " 💀\n\n" +
                        "Thoda spending freeze lagana padega bhai, nahi toh month-end surprise heavy hoga!";
            } else {
                resp = "🚨 Budget pace alert!\n\n" +
                        "You've spent " + CurrencyHelper.formatRupee(ctx.totalExpense) + " of your " + CurrencyHelper.formatRupee(ctx.monthlyBudget) + " limit.\n" +
                        "Projected overshoot: ~" + CurrencyHelper.formatRupee(pace.projectedDelta) + " 😭\n\n" +
                        "Future-" + ctx.nickname + " is already drafting a complaint letter. Time to put non-essential shopping on airplane mode! ✈️";
            }
        }
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleSavingsAdvice(FinancialContext ctx, String lower, String lang) {
        double monthlySavings = Math.max(0, ctx.netBalance);
        String resp;
        if (LANG_HINGLISH.equals(lang)) {
            resp = "💡 " + ctx.nickname + " ke liye Golden Finance Tip:\n\n" +
                    "1. 24-Hour Rule: ₹1,000 se upar ka koi bhi non-essential purchase karne se pehle 24 ghante ruko. 80% time urge evaporate ho jata hai.\n" +
                    "2. Emergency Fund: Kam se kam 3x monthly expenses (" + CurrencyHelper.formatRupee(ctx.totalExpense * 3) + ") alag account mein rakhein.\n\n" +
                    "Aapka current savings buffer: " + CurrencyHelper.formatRupee(monthlySavings) + ". Character development detected! 👏";
        } else {
            resp = "💡 Money Coach Rule for " + ctx.nickname + ":\n\n" +
                    "1. The 24-Hour Delay: Before buying any non-essential item over ₹1,000, wait 24 hours. The impulse fades, the savings stay.\n" +
                    "2. Emergency Buffer: Target 3 months of baseline expenses (" + CurrencyHelper.formatRupee(ctx.totalExpense * 3) + ").\n\n" +
                    "Net savings logged this month: " + CurrencyHelper.formatRupee(monthlySavings) + ". Keep building! 🛡️";
        }
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleHealthScore(FinancialContext ctx, String lower, String lang) {
        int txnCount = ctx.allTransactions != null ? ctx.allTransactions.size() : 0;
        FinancialInsightsEngine.HealthScoreResult health =
                FinancialInsightsEngine.calculateHealthScore(ctx.totalIncome, ctx.totalExpense, txnCount);

        String resp;
        if (ctx.netBalance >= 0) {
            resp = "📈 Financial Health Score: " + health.score + " / 100 (" + health.rating + ")\n\n" +
                    "Income: +" + CurrencyHelper.formatRupee(ctx.totalIncome) + "\n" +
                    "Expenses: -" + CurrencyHelper.formatRupee(ctx.totalExpense) + "\n" +
                    "Net Saved: " + CurrencyHelper.formatRupee(ctx.netBalance) + "\n\n" +
                    "Okay " + ctx.nickname + ", look at you being responsible! We love character development. 😎👏";
        } else {
            resp = "📊 Financial Health Score: " + health.score + " / 100 (" + health.rating + ")\n\n" +
                    "Income: +" + CurrencyHelper.formatRupee(ctx.totalIncome) + "\n" +
                    "Expenses: -" + CurrencyHelper.formatRupee(ctx.totalExpense) + "\n" +
                    "Deficit: -" + CurrencyHelper.formatRupee(Math.abs(ctx.netBalance)) + " 😭\n\n" +
                    "We need a small financial course correction. Cut non-essential spends for the rest of the week!";
        }
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleLargestTransaction(FinancialContext ctx, String lower, String lang) {
        TransactionEntity maxTxn = null;
        if (ctx.allTransactions != null) {
            for (TransactionEntity t : ctx.allTransactions) {
                if (maxTxn == null || t.amount > maxTxn.amount) {
                    maxTxn = t;
                }
            }
        }

        if (maxTxn != null) {
            String cp = maxTxn.counterpartyName != null ? maxTxn.counterpartyName : maxTxn.title;
            String resp = "🔍 Largest Transaction:\n\n" +
                    "Amount: " + CurrencyHelper.formatRupee(maxTxn.amount) + "\n" +
                    "Party: " + cp + " (" + maxTxn.category + ")\n\n" +
                    "That single transaction made your bank account blink twice! 💸";
            return new CoachResponse(resp, lang, false, "NEUTRAL");
        } else {
            return new CoachResponse("No transactions recorded yet to identify your largest expense.", lang, false, "NEUTRAL");
        }
    }

    private static CoachResponse handleSplitDiscussion(FinancialContext ctx, String lower, String lang) {
        String resp = "👥 Bill Splits & UPI Transfers:\n\n" +
                "FinPilot automatically flags person transfers as potential shared expenses rather than actual merchant purchases.\n\n" +
                "Whenever a friend pays you with '₹200 send kar' or 'dinner split', FinPilot keeps your real spending metrics clean without skewing category budgets! 🤝";
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleUnspecifiedDiscussion(FinancialContext ctx, String lower, String lang) {
        String resp = "❓ Unspecified Transactions:\n\n" +
                "When FinPilot detects a UPI transfer to a friend (e.g. Rahul) without merchant context, it leaves it as 'Uncategorized' and prompts you.\n\n" +
                "Tap the Attention banner on Home to categorize it in 1 tap (Food, Shared Expense, or Personal Transfer)! ✍️";
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static CoachResponse handleGeneralFallback(FinancialContext ctx, String prompt, String lower, String lang) {
        int count = ctx.allTransactions != null ? ctx.allTransactions.size() : 0;
        String resp;
        if (count > 0) {
            resp = "Got you, " + ctx.nickname + "! You have " + count + " transactions logged this month totaling " +
                    CurrencyHelper.formatRupee(ctx.totalExpense) + " in expenses and " + CurrencyHelper.formatRupee(ctx.netBalance) + " in net balance.\n\n" +
                    "Ask me: 'Can I afford a GT650?', 'Where did my money go?', or 'Check my budget pace'!";
        } else {
            resp = "Hey " + ctx.nickname + "! 👋 I'm ready to analyze your finances, but no transactions have been recorded yet.\n\n" +
                    "Once bank SMS or UPI notifications arrive (or you add a manual transaction), ask me anything!";
        }
        return new CoachResponse(resp, lang, false, "NEUTRAL");
    }

    private static double extractEstimatedPrice(String rawPrompt, String lower) {
        if (lower.contains("gt650") || lower.contains("gt 650") || lower.contains("royal enfield") || lower.contains("super meteor")) {
            return 350000.0;
        }
        if (lower.contains("iphone 16") || lower.contains("iphone") || lower.contains("phone")) {
            return 80000.0;
        }
        if (lower.contains("macbook") || lower.contains("laptop")) {
            return 120000.0;
        }
        if (lower.contains("ps5") || lower.contains("playstation")) {
            return 50000.0;
        }
        if (lower.contains("thar") || lower.contains("car")) {
            return 1200000.0;
        }

        // Regex extraction for custom numbers like "₹5,000" or "50000"
        Pattern p = Pattern.compile("(?:₹|rs\\.?|inr)?\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(rawPrompt);
        double maxFound = 0;
        while (m.find()) {
            try {
                String numStr = m.group(1).replace(",", "");
                double val = Double.parseDouble(numStr);
                if (val > maxFound) {
                    maxFound = val;
                }
            } catch (Exception ignored) {}
        }

        return maxFound > 0 ? maxFound : 25000.0;
    }
}
