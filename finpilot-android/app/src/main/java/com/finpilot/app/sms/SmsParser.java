package com.finpilot.app.sms;

import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based SMS parser for financial transaction detection.
 *
 * Hardened for robust numeric disambiguation across Indian banking formats:
 * - Differentiates transaction amounts from account suffixes (e.g. A/c *4406)
 * - Differentiates transaction amounts from available balance (e.g. Avl Bal Rs:5568.24)
 * - Differentiates transaction amounts from references, dates, phone numbers, and blocking codes
 * - Supports currency formats: Rs:, Rs., Rs, INR, ₹ with optional colons, periods, and Indian commas
 */
public class SmsParser {

    private static final String TAG = "FinPilot_SmsParser";

    public enum RejectionReason {
        NONE,
        EMPTY_MESSAGE,
        OTP_OR_SECURITY,
        PROMOTIONAL,
        NO_AMOUNT,
        LOW_CONFIDENCE
    }

    // ── Amount Patterns (Prioritized & Hardened) ──────────────────────────────
    // 1) Action-based explicit amount: "debited Rs:10.00", "debited by ₹350.00", "credited with Rs. 5,000", "paid INR 520"
    private static final Pattern ACTION_EXPLICIT_AMOUNT_PATTERN = Pattern.compile(
            "(?:debited|credited|spent|withdrawn|paid|transferred|transfer|payment of|txn of|purchase of|amount of|refund of|cashback of|received|deposit|deposited)" +
            "\\s+(?:by|for|with|of|amount of|to your account of|is|from)?\\s*(?:Rs[.:]?|INR[.:]?|₹[:.]?)\\s*" +
            "([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // 2) Currency amount followed by transaction action: "INR 520.00 debited", "Rs. 500 debited", "₹350 has been debited"
    private static final Pattern CURRENCY_ACTION_AMOUNT_PATTERN = Pattern.compile(
            "(?:Rs[.:]?|INR[.:]?|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)" +
            "\\s+(?:has been\\s+)?(?:debited|credited|spent|withdrawn|paid|transferred|deposited|received)",
            Pattern.CASE_INSENSITIVE
    );

    // 3) Numeric amount (without currency symbol) followed by transaction action: "350.00 debited from A/c"
    private static final Pattern PLAIN_AMOUNT_ACTION_PATTERN = Pattern.compile(
            "([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)" +
            "\\s+(?:has been\\s+)?(?:debited|credited|spent|withdrawn|paid|transferred|deposited|received)",
            Pattern.CASE_INSENSITIVE
    );

    // 4) General Currency-prefixed amount: "Rs:10.00", "Rs 520", "INR 350.00", "₹350"
    private static final Pattern PREFIX_AMOUNT_PATTERN = Pattern.compile(
            "(?:Rs[.:]?|INR[.:]?|₹[:.]?)\\s*([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // 5) Action with plain numeric amount (without currency symbol): "debited by 350.00", "paid 220"
    private static final Pattern ACTION_PLAIN_NUMERIC_PATTERN = Pattern.compile(
            "(?:debited|credited|spent|withdrawn|paid|transferred)\\s+(?:by|for|with|of)\\s+([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
    );

    // 6) Suffix currency: "350.00 INR", "350.00 Rs"
    private static final Pattern SUFFIX_CURRENCY_PATTERN = Pattern.compile(
            "([0-9]+(?:,[0-9]+)*(?:\\.[0-9]{1,2})?)\\s*(?:Rs[.:]?|INR[.:]?|₹)",
            Pattern.CASE_INSENSITIVE
    );

    // ── Transaction Reference Patterns ───────────────────────────────────────
    private static final Pattern REF_PATTERN = Pattern.compile(
            "(?:UPI\\s*Ref(?:erence)?\\s*(?:No\\.?|#)?\\s*|Ref(?:erence)?\\s*(?:No\\.?|#)?\\s*|Txn\\s*(?:ID|#|Ref)?\\s*|" +
            "Transaction\\s*(?:ID|#|Ref)?\\s*|UTR\\s*(?:No\\.?|#)?\\s*|RRN\\s*(?:No\\.?|#)?\\s*|" +
            "IMPS\\s*Ref(?:erence)?\\s*|Ref\\s*No\\.?\\s*)([A-Z0-9]{6,25})",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern SLASH_REF_PATTERN = Pattern.compile(
            "(?:UPI|IMPS|NEFT)/([A-Z0-9_]+)/([0-9]{8,22})",
            Pattern.CASE_INSENSITIVE
    );

    // ── Date Patterns ────────────────────────────────────────────────────────
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "(\\d{1,2})[\\-/](\\d{1,2})[\\-/](\\d{2,4})"
    );

    private static final Pattern MONTH_NAME_DATE_PATTERN = Pattern.compile(
            "(\\d{1,2})[\\-\\s](Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*[\\-\\s](\\d{2,4})",
            Pattern.CASE_INSENSITIVE
    );

    // ── Merchant / Payee Extraction ──────────────────────────────────────────
    private static final Pattern MERCHANT_FVG_PATTERN = Pattern.compile(
            "(?:Fvg:?|Fav:?|Favouring:?|In fav(?:our)? of:?)\\s*([A-Za-z0-9\\s&@._-]{2,30}?)(?:\\s+(?:via|on|at|using|ref|txn|upi|dated|bal|avail|avl)|[.,;]|$)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern MERCHANT_TO_PATTERN = Pattern.compile(
            "(?:to|at|for|towards(?:\\s+pos\\s+purchase\\s+at)?)\\s+([A-Za-z][A-Za-z0-9\\s&@._-]{1,30}?)(?:\\s+(?:via|on|at|using|ref|txn|upi|dated|bal|avail|avl)|[.,;]|$)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern VPA_PATTERN = Pattern.compile(
            "(?:VPA|to)\\s+([a-zA-Z0-9._%+\\-]+)@([a-zA-Z0-9.\\-]+)",
            Pattern.CASE_INSENSITIVE
    );

    // ── OTP / Verification Filter ─────────────────────────────────────────────
    private static final List<String> PURE_OTP_PHRASES = Arrays.asList(
            "your otp is", "is your otp", "otp for login", "otp to login", "otp for txn",
            "one time password is", "is your one time password", "is the otp for",
            "verification code is", "is your verification code", "security code is",
            "login code is", "is your login code", "authentication code is",
            "passcode is", "is your passcode", "secret code is", "temporary password is",
            "use code to login", "valid for 10 minutes", "valid for 5 minutes",
            "valid for 15 minutes", "valid for 3 minutes", "valid for 10 mins", "valid for 5 mins"
    );

    // ── Promotional / Marketing Filter ───────────────────────────────────────
    private static final List<String> PROMO_KEYWORDS = Arrays.asList(
            "% off", "% cashback", "save up to", "limited time",
            "use code", "coupon code", "promo code", "offer valid",
            "apply now", "loan offer", "pre-approved", "exclusive offer",
            "click here", "visit our", "dear customer, get",
            "congratulations! you have won", "you have been selected",
            "earn up to", "avail offer", "special offer",
            "interest rate", "emi starting"
    );

    // ── Financial / Debit Keywords ────────────────────────────────────
    private static final List<String> DEBIT_KEYWORDS = Arrays.asList(
            "debited", "debit", "spent", "paid", "payment of", "purchase",
            "withdrawn", "withdrawal", "sent", "sent to", "transferred to",
            "upi txn", "upi transaction", "upi payment", "pos txn", "pos purchase",
            "amount deducted", "amount debited", "money sent",
            "successfully paid", "payment successful", "atm wdl", "atm withdrawal",
            "debited by", "debited for", "debited with", "debited from"
    );

    // ── Financial / Credit Keywords ───────────────────────────────────
    private static final List<String> CREDIT_KEYWORDS = Arrays.asList(
            "credited", "credit", "received", "deposit", "deposited",
            "refund", "refunded", "salary", "cashback received",
            "amount added", "money received", "transferred to your",
            "added to your account", "credited to your account",
            "credited by", "credited with", "credited for"
    );

    // ── Financial Sender Patterns ─────────────────────────────────────
    private static final List<String> FINANCIAL_SENDER_PATTERNS = Arrays.asList(
            "bank", "hdfc", "icici", "sbi", "axis", "kotak", "yes",
            "pnb", "canara", "union", "unionb", "bob", "boi", "idfc", "citi",
            "indus", "rbl", "fed", "scb", "hsbc", "dbs",
            "paytm", "phonepe", "phone pe", "googlepay", "gpay",
            "amazonpay", "amazon pay", "bhim", "mobikwik",
            "upi", "neft", "imps", "npci", "airtel payments", "jio payments",
            "freecharge", "razorpay", "cashfree", "cred", "slice", "jupiter", "fi"
    );

    // ── Merchant → Category Map ───────────────────────────────────────
    private static final Map<String, String> MERCHANT_CATEGORY_MAP = new HashMap<>();

    static {
        // Food & Dining
        MERCHANT_CATEGORY_MAP.put("swiggy",     "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("zomato",     "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("starbucks",  "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("dominos",    "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("domino",     "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("mcdonald",   "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("kfc",        "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("subway",     "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("biryani",    "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("restaurant", "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("cafe",       "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("blinkit",    "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("zepto",      "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("dunzo",      "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("instamart",  "Food & Dining");
        MERCHANT_CATEGORY_MAP.put("bigbasket",  "Food & Dining");

        // Shopping
        MERCHANT_CATEGORY_MAP.put("amazon",     "Shopping");
        MERCHANT_CATEGORY_MAP.put("flipkart",   "Shopping");
        MERCHANT_CATEGORY_MAP.put("myntra",     "Shopping");
        MERCHANT_CATEGORY_MAP.put("meesho",     "Shopping");
        MERCHANT_CATEGORY_MAP.put("ajio",       "Shopping");
        MERCHANT_CATEGORY_MAP.put("nykaa",      "Shopping");
        MERCHANT_CATEGORY_MAP.put("snapdeal",   "Shopping");
        MERCHANT_CATEGORY_MAP.put("shopclues",  "Shopping");
        MERCHANT_CATEGORY_MAP.put("tatacliq",   "Shopping");
        MERCHANT_CATEGORY_MAP.put("reliance",   "Shopping");
        MERCHANT_CATEGORY_MAP.put("dmart",      "Shopping");
        MERCHANT_CATEGORY_MAP.put("d-mart",     "Shopping");

        // Transport
        MERCHANT_CATEGORY_MAP.put("uber",       "Transport");
        MERCHANT_CATEGORY_MAP.put("ola",        "Transport");
        MERCHANT_CATEGORY_MAP.put("rapido",     "Transport");
        MERCHANT_CATEGORY_MAP.put("metro",      "Transport");
        MERCHANT_CATEGORY_MAP.put("irctc",      "Transport");
        MERCHANT_CATEGORY_MAP.put("railways",   "Transport");
        MERCHANT_CATEGORY_MAP.put("petrol",     "Transport");
        MERCHANT_CATEGORY_MAP.put("fuel",       "Transport");
        MERCHANT_CATEGORY_MAP.put("indian oil", "Transport");
        MERCHANT_CATEGORY_MAP.put("hpcl",       "Transport");
        MERCHANT_CATEGORY_MAP.put("bpcl",       "Transport");
        MERCHANT_CATEGORY_MAP.put("fasttag",    "Transport");
        MERCHANT_CATEGORY_MAP.put("redbus",     "Transport");
        MERCHANT_CATEGORY_MAP.put("makemytrip", "Transport");
        MERCHANT_CATEGORY_MAP.put("goibibo",    "Transport");

        // Entertainment
        MERCHANT_CATEGORY_MAP.put("netflix",    "Entertainment");
        MERCHANT_CATEGORY_MAP.put("spotify",    "Entertainment");
        MERCHANT_CATEGORY_MAP.put("hotstar",    "Entertainment");
        MERCHANT_CATEGORY_MAP.put("disney",     "Entertainment");
        MERCHANT_CATEGORY_MAP.put("youtube",    "Entertainment");
        MERCHANT_CATEGORY_MAP.put("prime video","Entertainment");
        MERCHANT_CATEGORY_MAP.put("zee5",       "Entertainment");
        MERCHANT_CATEGORY_MAP.put("sonyliv",    "Entertainment");
        MERCHANT_CATEGORY_MAP.put("pvr",        "Entertainment");
        MERCHANT_CATEGORY_MAP.put("bookmyshow", "Entertainment");
        MERCHANT_CATEGORY_MAP.put("inox",       "Entertainment");
        MERCHANT_CATEGORY_MAP.put("games",      "Entertainment");

        // Healthcare
        MERCHANT_CATEGORY_MAP.put("hospital",   "Healthcare");
        MERCHANT_CATEGORY_MAP.put("pharmacy",   "Healthcare");
        MERCHANT_CATEGORY_MAP.put("medical",    "Healthcare");
        MERCHANT_CATEGORY_MAP.put("apollo",     "Healthcare");
        MERCHANT_CATEGORY_MAP.put("medplus",    "Healthcare");
        MERCHANT_CATEGORY_MAP.put("1mg",        "Healthcare");
        MERCHANT_CATEGORY_MAP.put("netmeds",    "Healthcare");
        MERCHANT_CATEGORY_MAP.put("practo",     "Healthcare");
        MERCHANT_CATEGORY_MAP.put("pharmeasy",  "Healthcare");
        MERCHANT_CATEGORY_MAP.put("clinic",     "Healthcare");
        MERCHANT_CATEGORY_MAP.put("diagnostic", "Healthcare");

        // Education
        MERCHANT_CATEGORY_MAP.put("college",    "Education");
        MERCHANT_CATEGORY_MAP.put("university", "Education");
        MERCHANT_CATEGORY_MAP.put("school",     "Education");
        MERCHANT_CATEGORY_MAP.put("byju",       "Education");
        MERCHANT_CATEGORY_MAP.put("unacademy",  "Education");
        MERCHANT_CATEGORY_MAP.put("coursera",   "Education");
        MERCHANT_CATEGORY_MAP.put("udemy",      "Education");
        MERCHANT_CATEGORY_MAP.put("vedantu",    "Education");
        MERCHANT_CATEGORY_MAP.put("tuition",    "Education");

        // Bills & Utilities
        MERCHANT_CATEGORY_MAP.put("electricity","Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("bescom",     "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("tata power", "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("water",      "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("internet",   "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("broadband",  "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("airtel",     "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("jio",        "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("vi ",        "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("bsnl",       "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("recharge",   "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("gas",        "Bills & Utilities");
        MERCHANT_CATEGORY_MAP.put("lpg",        "Bills & Utilities");
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  Public API
    // ═══════════════════════════════════════════════════════════════════════════

    public static SmsTransaction parse(String sender, String body) {
        if (body == null || body.trim().isEmpty()) {
            logRejection(sender, RejectionReason.EMPTY_MESSAGE, 0);
            return null;
        }

        String lowerBody   = body.toLowerCase(Locale.ENGLISH);
        String lowerSender = sender != null ? sender.toLowerCase(Locale.ENGLISH) : "";

        // ── Step 1: Evidence & Semantic Classification ───────────────────────
        com.finpilot.app.intelligence.FinancialEvidenceClassifier.ClassificationResult evidence =
                com.finpilot.app.intelligence.FinancialEvidenceClassifier.classify(body, sender);

        if (!evidence.isFinancialMovement) {
            RejectionReason rReason = RejectionReason.LOW_CONFIDENCE;
            if (evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.OTP ||
                    evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.SECURITY_ALERT) {
                rReason = RejectionReason.OTP_OR_SECURITY;
            } else if (evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.PROMOTION ||
                    evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.OFFER) {
                rReason = RejectionReason.PROMOTIONAL;
            }
            logRejection(sender, rReason, evidence.evidenceScore);
            return null;
        }

        // ── Step 2: Hard filters ─────────────────────────────────────────────
        if (isOtp(lowerBody)) {
            logRejection(sender, RejectionReason.OTP_OR_SECURITY, 0);
            return null;
        }

        if (isPromotional(lowerBody)) {
            logRejection(sender, RejectionReason.PROMOTIONAL, 0);
            return null;
        }

        // Must contain at least one explicit debit or credit action indicator
        boolean hasDebit = hasDebitKeyword(lowerBody);
        boolean hasCredit = hasCreditKeyword(lowerBody);
        if (!hasDebit && !hasCredit) {
            logRejection(sender, RejectionReason.LOW_CONFIDENCE, 0);
            return null;
        }

        // ── Step 3: Hardened Amount extraction ───────────────────────────────
        double amount = extractAmount(body);
        if (amount <= 0) {
            logRejection(sender, RejectionReason.NO_AMOUNT, evidence.evidenceScore);
            return null;
        }

        // ── Step 4: Confidence scoring ───────────────────────────────────────
        int confidence = Math.max(calculateConfidence(lowerBody, lowerSender), evidence.evidenceScore);
        if (confidence < 50) {
            logRejection(sender, RejectionReason.LOW_CONFIDENCE, confidence);
            return null;
        }

        // ── Step 5: Determine transaction type & eventType ───────────────────
        String type;
        String eventType;
        if (evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.REFUND ||
                evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.REVERSAL) {
            type = "income";
            eventType = evidence.eventType.name();
        } else {
            type = evidence.direction.getLedgerType();
            eventType = evidence.eventType.name();
        }

        // ── Step 6: Extract merchant / payee / title ─────────────────────────
        String merchant = extractMerchant(body, lowerBody);

        // ── Step 7: Extract / generate date ──────────────────────────────────
        String date = extractDate(body);
        if (date == null) {
            date = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        }

        // ── Step 8: Extract transaction reference ────────────────────────────
        String reference = extractReference(body);

        // ── Step 9: Classify category ────────────────────────────────────────
        String category = (evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.REFUND ||
                evidence.eventType == com.finpilot.app.intelligence.TransactionEventType.REVERSAL)
                ? "Refund"
                : classifyCategory(merchant, lowerBody, type);

        // ── Step 10: Build fingerprint for deduplication ─────────────────────
        String fingerprint = (reference != null && !reference.isEmpty())
                ? reference
                : generateFingerprint(amount, type, date, merchant);

        // ── Step 11: Assemble result ─────────────────────────────────────────
        SmsTransaction txn = new SmsTransaction();
        txn.setType(type);
        txn.setEventType(eventType);
        txn.setPaymentStatus(evidence.paymentStatus.name());
        txn.setFinancialEvidenceScore(evidence.evidenceScore);
        txn.setTitle(merchant);
        txn.setAmount(amount);
        txn.setCategory(category);
        txn.setDate(date);
        txn.setSourceReference(fingerprint);
        txn.setConfidence(confidence);

        logDebug("Accepted transaction: type=" + type + ", eventType=" + eventType + ", amount=" + amount + ", category=" + category + ", confidence=" + confidence + "%");
        return txn;
    }

    private static void logDebug(String msg) {
        try {
            Log.d(TAG, msg);
        } catch (Throwable ignored) {}
    }

    private static void logRejection(String sender, RejectionReason reason, int confidence) {
        String senderStr = sender != null ? sender : "Unknown";
        switch (reason) {
            case EMPTY_MESSAGE:
                logDebug("Rejected SMS from " + senderStr + ": Empty body.");
                break;
            case OTP_OR_SECURITY:
                logDebug("Rejected SMS from " + senderStr + ": OTP or security verification message.");
                break;
            case PROMOTIONAL:
                logDebug("Rejected SMS from " + senderStr + ": Promotional or marketing message.");
                break;
            case LOW_CONFIDENCE:
                logDebug("Rejected SMS from " + senderStr + ": Confidence score below threshold (" + confidence + "/100).");
                break;
            case NO_AMOUNT:
                logDebug("Rejected SMS from " + senderStr + ": No valid monetary transaction amount found.");
                break;
            default:
                logDebug("Rejected SMS from " + senderStr + ".");
                break;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  Amount Extraction & Semantic Number Disambiguation
    // ═══════════════════════════════════════════════════════════════════════════

    /**
     * Extract the transaction monetary amount with semantic number classification.
     */
    public static double extractAmount(String body) {
        if (body == null || body.trim().isEmpty()) return 0;

        // ── Priority 1: Explicit Action + Currency Amount ─────────────────────
        // e.g. "Debited Rs:10.00", "credited by Rs. 5000.00", "debited ₹350.00", "debited INR 520.00"
        Matcher actionMatcher = ACTION_EXPLICIT_AMOUNT_PATTERN.matcher(body);
        if (actionMatcher.find()) {
            double amt = parseNumericAmount(actionMatcher.group(1));
            if (amt > 0) return amt;
        }

        // ── Priority 2: Currency Amount followed by Action ────────────────────
        // e.g. "INR 520.00 debited", "Rs. 500 debited", "₹350 has been debited"
        Matcher currencyActionMatcher = CURRENCY_ACTION_AMOUNT_PATTERN.matcher(body);
        if (currencyActionMatcher.find()) {
            int start = currencyActionMatcher.start();
            if (!isCandidateDirectlyPrecededByNegativeContext(body, start)) {
                double amt = parseNumericAmount(currencyActionMatcher.group(1));
                if (amt > 0) return amt;
            }
        }

        // ── Priority 3: Numeric Amount (No currency) followed by Action ───────
        // e.g. "350.00 debited from A/c"
        Matcher plainAmountActionMatcher = PLAIN_AMOUNT_ACTION_PATTERN.matcher(body);
        if (plainAmountActionMatcher.find()) {
            int start = plainAmountActionMatcher.start();
            if (!isCandidateDirectlyPrecededByNegativeContext(body, start)) {
                double amt = parseNumericAmount(plainAmountActionMatcher.group(1));
                if (amt > 0) return amt;
            }
        }

        // ── Priority 4: Currency Prefix with Strict Negative Context Check ───
        // e.g. "Rs:10.00", "Rs 520", "INR 350.00", "₹350"
        Matcher prefixMatcher = PREFIX_AMOUNT_PATTERN.matcher(body);
        while (prefixMatcher.find()) {
            int start = prefixMatcher.start();
            if (!isCandidateDirectlyPrecededByNegativeContext(body, start)) {
                double amt = parseNumericAmount(prefixMatcher.group(1));
                if (amt > 0) return amt;
            }
        }

        // ── Priority 5: Action with plain numeric amount (without currency symbol)
        // e.g. "debited by 350.00", "paid 220"
        Matcher plainActionMatcher = ACTION_PLAIN_NUMERIC_PATTERN.matcher(body);
        if (plainActionMatcher.find()) {
            double amt = parseNumericAmount(plainActionMatcher.group(1));
            if (amt > 0) return amt;
        }

        // ── Priority 6: Suffix currency (e.g. "500 INR", "350 Rs") with strict check
        Matcher suffixMatcher = SUFFIX_CURRENCY_PATTERN.matcher(body);
        while (suffixMatcher.find()) {
            int start = suffixMatcher.start();
            if (!isCandidateDirectlyPrecededByNegativeContext(body, start)) {
                double amt = parseNumericAmount(suffixMatcher.group(1));
                if (amt > 0) return amt;
            }
        }

        return 0;
    }

    /**
     * Checks whether a candidate amount position is disqualified because the text DIRECTLY preceding it
     * indicates it is an Available Balance, Account Suffix, Reference, or Block number.
     */
    private static boolean isCandidateDirectlyPrecededByNegativeContext(String body, int matchStart) {
        int preStart = Math.max(0, matchStart - 25);
        String immediatePre = body.substring(preStart, matchStart).toLowerCase(Locale.ENGLISH).trim();

        // 1. Available balance indicators immediately preceding
        if (immediatePre.endsWith("avl bal") || immediatePre.endsWith("avail bal") ||
                immediatePre.endsWith("available bal") || immediatePre.endsWith("available balance") ||
                immediatePre.endsWith("bal") || immediatePre.endsWith("bal:") ||
                immediatePre.endsWith("balance") || immediatePre.endsWith("balance:") ||
                immediatePre.endsWith("tot bal") || immediatePre.endsWith("total bal") ||
                immediatePre.endsWith("cl bal") || immediatePre.endsWith("closing bal") ||
                immediatePre.endsWith("net bal") || immediatePre.endsWith("remaining bal") ||
                immediatePre.endsWith("ledger bal")) {
            return true;
        }

        // 2. Account number / suffix indicators immediately preceding
        if (immediatePre.matches(".*(?:a/c|account|acct|card|ending)\\s*(?:no\\.?)?\\s*(?:xx|\\*+|x+)?[\\s*:]*$")) {
            return true;
        }

        // 3. Reference / UTR indicators immediately preceding
        if (immediatePre.matches(".*(?:ref\\s*no|ref#|reference|utr|rrn|txn\\s*id|transaction\\s*id|upi\\s*ref)\\s*[:.]?$")) {
            return true;
        }

        // 4. Phone / SMS BLOCK indicators immediately preceding
        if (immediatePre.matches(".*(?:call|dial|sms\\s*block|block|helpline|care|toll\\s*free|to)\\s*[:.]?$")) {
            return true;
        }

        return false;
    }

    private static double parseNumericAmount(String raw) {
        if (raw == null) return 0;
        try {
            String cleaned = raw.replace(",", "").trim();
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ═══════════════════════════════════════════════════════════════════════════
    //  Other Extraction & Filtering Methods
    // ═══════════════════════════════════════════════════════════════════════════

    /** Returns true if the SMS is an OTP / verification delivery message. */
    public static boolean isOtp(String lowerBody) {
        if (lowerBody == null) return false;

        for (String phrase : PURE_OTP_PHRASES) {
            if (lowerBody.contains(phrase)) return true;
        }

        if (lowerBody.matches(".*\\b\\d{4,8}\\s+is\\s+your\\s+(?:login\\s+)?(?:otp|verification|passcode|code)\\b.*")) {
            return true;
        }
        if (lowerBody.matches(".*\\b(?:otp|code|passcode)\\s*[:=-]\\s*\\d{4,8}\\b.*")) {
            return true;
        }
        if (lowerBody.matches(".*\\buse\\s+(?:otp|code)\\s+\\d{4,8}\\b.*")) {
            return true;
        }

        boolean hasDebitCredit = false;
        for (String kw : DEBIT_KEYWORDS) {
            if (lowerBody.contains(kw)) { hasDebitCredit = true; break; }
        }
        if (!hasDebitCredit) {
            for (String kw : CREDIT_KEYWORDS) {
                if (lowerBody.contains(kw)) { hasDebitCredit = true; break; }
            }
        }

        if (!hasDebitCredit) {
            if (lowerBody.contains("otp") || lowerBody.contains("one time password") ||
                    lowerBody.contains("verification code") || lowerBody.contains("passcode") ||
                    lowerBody.contains("do not share")) {
                return true;
            }
        }

        return false;
    }

    /** Returns true if the SMS looks promotional / marketing. */
    public static boolean isPromotional(String lowerBody) {
        if (lowerBody == null) return false;
        int promoHits = 0;
        for (String keyword : PROMO_KEYWORDS) {
            if (lowerBody.contains(keyword)) {
                promoHits++;
                if (promoHits >= 2) return true;
            }
        }
        return false;
    }

    /** Deterministic confidence score (0–100). */
    public static int calculateConfidence(String lowerBody, String lowerSender) {
        int score = 0;

        for (String pattern : FINANCIAL_SENDER_PATTERNS) {
            if (lowerSender.contains(pattern)) {
                score += 25;
                break;
            }
        }

        if (extractAmount(lowerBody) > 0) {
            score += 25;
        }

        boolean hasDebit = false;
        for (String kw : DEBIT_KEYWORDS) {
            if (lowerBody.contains(kw)) {
                score += 20;
                hasDebit = true;
                break;
            }
        }

        if (!hasDebit) {
            for (String kw : CREDIT_KEYWORDS) {
                if (lowerBody.contains(kw)) {
                    score += 20;
                    break;
                }
            }
        }

        if (lowerBody.matches(".*(?:a/c|account|acct|ac)\\s*(?:no\\.?)?\\s*(?:xx|\\*{1,4}|x{1,4})[0-9]{2,6}.*") ||
                lowerBody.matches(".*\\b(?:a/c|acct)\\s+[0-9]{3,6}\\b.*")) {
            score += 15;
        }

        if (REF_PATTERN.matcher(lowerBody).find() || SLASH_REF_PATTERN.matcher(lowerBody).find()) {
            score += 10;
        }

        if (lowerBody.contains("upi") || lowerBody.contains("vpa") ||
                lowerBody.contains("neft") || lowerBody.contains("imps") ||
                lowerBody.contains("atm") || lowerBody.contains("pos") ||
                lowerBody.contains("card")) {
            score += 10;
        }

        return Math.min(score, 100);
    }

    /** Determine if transaction is "income" or "expense" based on keywords. */
    public static String determineType(String lowerBody) {
        if (lowerBody == null) return "expense";
        for (String kw : CREDIT_KEYWORDS) {
            if (lowerBody.contains(kw)) return "income";
        }
        return "expense";
    }

    /** Returns true if a string is common bank message boilerplate rather than a real merchant. */
    public static boolean isBankBoilerplate(String s) {
        if (s == null) return true;
        String clean = s.trim().toLowerCase(Locale.ENGLISH);
        if (clean.isEmpty() || clean.length() < 2) return true;

        // Currency markers & numbers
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

    /** Extract a clean merchant / payee name. Supports "Fvg: SAMRUDDH", "to SWIGGY", VPAs, etc. */
    public static String extractMerchant(String body, String lowerBody) {
        if (body == null) return "Bank Transaction";

        // 1) Check known prominent merchants in body first (e.g. Swiggy, Zomato, Amazon, Uber)
        for (String merchant : MERCHANT_CATEGORY_MAP.keySet()) {
            if (lowerBody.matches(".*\\b" + Pattern.quote(merchant) + "\\b.*")) {
                return capitalise(merchant);
            }
        }

        // 2) Try Fvg: / Fav: (Favouring Payee) pattern (e.g. "Fvg: SAMRUDDH")
        Matcher fvgMatcher = MERCHANT_FVG_PATTERN.matcher(body);
        if (fvgMatcher.find()) {
            String payee = fvgMatcher.group(1).trim();
            if (!isBankBoilerplate(payee) && payee.length() >= 2) {
                return capitalise(payee);
            }
        }

        // 3) Try VPA pattern: merchant@upi
        Matcher vpa = VPA_PATTERN.matcher(body);
        if (vpa.find()) {
            String vpaUser = vpa.group(1);
            String cleaned = vpaUser.replaceAll("[0-9@._]", " ").trim();
            if (!isBankBoilerplate(cleaned) && cleaned.length() > 1) {
                return capitalise(cleaned);
            }
        }

        // 4) Try slash reference with merchant name: e.g. "UPI/SWIGGY/987654321000"
        Matcher slashMatcher = SLASH_REF_PATTERN.matcher(body);
        if (slashMatcher.find()) {
            String part1 = slashMatcher.group(1);
            if (!part1.matches("^[0-9]+$") && part1.length() >= 2 && !isBankBoilerplate(part1)) {
                return capitalise(part1);
            }
        }

        // 5) Try "to/at/for/towards MERCHANT" pattern
        Matcher toMerchant = MERCHANT_TO_PATTERN.matcher(body);
        while (toMerchant.find()) {
            String raw = toMerchant.group(1).trim();
            if (!isBankBoilerplate(raw) && raw.length() >= 2) {
                return capitalise(raw);
            }
        }

        // 6) Fallbacks based on transaction rail
        if (lowerBody.contains("atm wdl") || lowerBody.contains("atm withdrawal")) return "ATM Cash Withdrawal";
        if (lowerBody.contains("pos purchase") || lowerBody.contains("pos txn")) return "Card POS Purchase";
        if (lowerBody.contains("neft")) return "NEFT Transfer";
        if (lowerBody.contains("imps")) return "IMPS Transfer";
        if (lowerBody.contains("upi")) return "UPI Transaction";
        return "Bank Transaction";
    }

    /** Returns true if any debit keyword is present in lowerBody. */
    public static boolean hasDebitKeyword(String lowerBody) {
        if (lowerBody == null) return false;
        for (String kw : DEBIT_KEYWORDS) {
            if (lowerBody.contains(kw)) return true;
        }
        return false;
    }

    /** Returns true if any credit keyword is present in lowerBody. */
    public static boolean hasCreditKeyword(String lowerBody) {
        if (lowerBody == null) return false;
        for (String kw : CREDIT_KEYWORDS) {
            if (lowerBody.contains(kw)) return true;
        }
        return false;
    }

    /** Classify category based on merchant name, body keywords, and transaction type. */
    public static String classifyCategory(String merchant, String lowerBody, String type) {
        String lowerMerchant = merchant != null ? merchant.toLowerCase(Locale.ENGLISH) : "";

        if ("income".equals(type)) {
            if (lowerBody.contains("salary") || lowerBody.contains("payroll")) return "Salary";
            if (lowerBody.contains("refund")) return "Refund";
            if (lowerBody.contains("cashback")) return "Cashback";
            if (lowerBody.contains("interest") || lowerBody.contains("dividend")) return "Investment";
            return "Other";
        }

        for (Map.Entry<String, String> entry : MERCHANT_CATEGORY_MAP.entrySet()) {
            if (lowerMerchant.contains(entry.getKey()) || lowerBody.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        if (lowerBody.contains("atm wdl") || lowerBody.contains("atm withdrawal") || lowerBody.contains("withdrawn from atm")) {
            return "Other";
        }
        if (lowerBody.contains("emi") || lowerBody.contains("loan") || lowerBody.contains("bill") || lowerBody.contains("recharge")) {
            return "Bills & Utilities";
        }
        if (lowerBody.contains("pos") || lowerBody.contains("purchase") || lowerBody.contains("store") || lowerBody.contains("mart")) {
            return "Shopping";
        }

        return "Other";
    }

    /** Extract transaction/UPI reference number or UTR. */
    public static String extractReference(String body) {
        if (body == null) return null;

        Matcher m = REF_PATTERN.matcher(body);
        if (m.find()) return m.group(1).toUpperCase(Locale.ENGLISH);

        Matcher slashMatcher = SLASH_REF_PATTERN.matcher(body);
        if (slashMatcher.find()) {
            String refNum = slashMatcher.group(2);
            if (refNum != null && refNum.length() >= 6) {
                return refNum.toUpperCase(Locale.ENGLISH);
            }
        }

        return null;
    }

    /** Parse a date from SMS text, returning ISO yyyy-MM-dd or null. */
    public static String extractDate(String body) {
        if (body == null) return null;

        Matcher m = DATE_PATTERN.matcher(body);
        if (m.find()) {
            try {
                int d   = Integer.parseInt(m.group(1));
                int mon = Integer.parseInt(m.group(2));
                String yearStr = m.group(3);
                int yr = Integer.parseInt(yearStr);
                if (yearStr.length() == 2) yr += 2000;

                if (mon >= 1 && mon <= 12 && d >= 1 && d <= 31) {
                    return String.format(Locale.ENGLISH, "%04d-%02d-%02d", yr, mon, d);
                }
            } catch (NumberFormatException ignored) {}
        }

        Matcher monthMatcher = MONTH_NAME_DATE_PATTERN.matcher(body);
        if (monthMatcher.find()) {
            try {
                int d = Integer.parseInt(monthMatcher.group(1));
                String monthName = monthMatcher.group(2).toLowerCase(Locale.ENGLISH);
                String yearStr = monthMatcher.group(3);
                int yr = Integer.parseInt(yearStr);
                if (yearStr.length() == 2) yr += 2000;

                int mon = monthNameToNumber(monthName);
                if (mon >= 1 && mon <= 12 && d >= 1 && d <= 31) {
                    return String.format(Locale.ENGLISH, "%04d-%02d-%02d", yr, mon, d);
                }
            } catch (NumberFormatException ignored) {}
        }

        return null;
    }

    private static int monthNameToNumber(String name) {
        switch (name.substring(0, 3)) {
            case "jan": return 1;
            case "feb": return 2;
            case "mar": return 3;
            case "apr": return 4;
            case "may": return 5;
            case "jun": return 6;
            case "jul": return 7;
            case "aug": return 8;
            case "sep": return 9;
            case "oct": return 10;
            case "nov": return 11;
            case "dec": return 12;
            default: return 0;
        }
    }

    /** Generate a deduplication fingerprint when no transaction reference exists. */
    public static String generateFingerprint(double amount, String type, String date, String merchant) {
        return String.format(Locale.ENGLISH, "%s_%s_%.2f_%s",
                type, date, amount, merchant != null ? merchant.toLowerCase(Locale.ENGLISH) : "unknown");
    }

    /** Capitalise first letter of each word. */
    private static String capitalise(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] words = s.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                sb.append(Character.toUpperCase(w.charAt(0)));
                if (w.length() > 1) sb.append(w.substring(1).toLowerCase(Locale.ENGLISH));
                sb.append(' ');
            }
        }
        return sb.toString().trim();
    }
}
