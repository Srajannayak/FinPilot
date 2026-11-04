package com.finpilot.app.intelligence;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Local merchant canonicalization database mapping known aliases, handles, and keywords
 * to standard display names and default spending categories.
 */
public class MerchantAliasRegistry {

    public static class MerchantInfo {
        private final String canonicalName;
        private final String defaultCategory;

        public MerchantInfo(String canonicalName, String defaultCategory) {
            this.canonicalName = canonicalName;
            this.defaultCategory = defaultCategory;
        }

        public String getCanonicalName() { return canonicalName; }
        public String getDefaultCategory() { return defaultCategory; }
    }

    private static final Map<String, MerchantInfo> ALIAS_MAP = new HashMap<>();

    static {
        // ── Food & Dining ────────────────────────────────────────────────────
        registerAlias("swiggy", "Swiggy", "Food & Dining");
        registerAlias("swiggy instamart", "Swiggy Instamart", "Food & Dining");
        registerAlias("instamart", "Instamart", "Food & Dining");
        registerAlias("bundle technologies", "Swiggy", "Food & Dining");
        registerAlias("zomato", "Zomato", "Food & Dining");
        registerAlias("blinkit", "Blinkit", "Food & Dining");
        registerAlias("grofers", "Blinkit", "Food & Dining");
        registerAlias("zepto", "Zepto", "Food & Dining");
        registerAlias("kiranakart", "Zepto", "Food & Dining");
        registerAlias("bigbasket", "BigBasket", "Food & Dining");
        registerAlias("bbdaily", "BigBasket", "Food & Dining");
        registerAlias("innovative retail", "BigBasket", "Food & Dining");
        registerAlias("dunzo", "Dunzo", "Food & Dining");
        registerAlias("starbucks", "Starbucks", "Food & Dining");
        registerAlias("tata starbucks", "Starbucks", "Food & Dining");
        registerAlias("mcdonalds", "McDonald's", "Food & Dining");
        registerAlias("mcdonald", "McDonald's", "Food & Dining");
        registerAlias("hardcastle", "McDonald's", "Food & Dining");
        registerAlias("dominos", "Domino's Pizza", "Food & Dining");
        registerAlias("domino's pizza", "Domino's Pizza", "Food & Dining");
        registerAlias("domino", "Domino's Pizza", "Food & Dining");
        registerAlias("jubilant foodworks", "Domino's Pizza", "Food & Dining");
        registerAlias("kfc", "KFC", "Food & Dining");
        registerAlias("yum restaurant", "KFC", "Food & Dining");
        registerAlias("subway", "Subway", "Food & Dining");
        registerAlias("burger king", "Burger King", "Food & Dining");
        registerAlias("pizza hut", "Pizza Hut", "Food & Dining");
        registerAlias("chai point", "Chai Point", "Food & Dining");
        registerAlias("mountain trail foods", "Chai Point", "Food & Dining");
        registerAlias("chaayos", "Chaayos", "Food & Dining");
        registerAlias("sunshine teahouse", "Chaayos", "Food & Dining");
        registerAlias("haldiram", "Haldiram's", "Food & Dining");
        registerAlias("behrouz", "Behrouz Biryani", "Food & Dining");
        registerAlias("faasos", "Faasos", "Food & Dining");
        registerAlias("rebel foods", "Rebel Foods", "Food & Dining");
        registerAlias("eatclub", "EatClub", "Food & Dining");
        registerAlias("box8", "Box8", "Food & Dining");

        // ── Shopping & E-Commerce ────────────────────────────────────────────
        registerAlias("amazon", "Amazon", "Shopping");
        registerAlias("amazon seller", "Amazon", "Shopping");
        registerAlias("amazon pay", "Amazon Pay", "Shopping");
        registerAlias("amzn", "Amazon", "Shopping");
        registerAlias("flipkart", "Flipkart", "Shopping");
        registerAlias("myntra", "Myntra", "Shopping");
        registerAlias("ajio", "Ajio", "Shopping");
        registerAlias("relianceretail", "Reliance Retail", "Shopping");
        registerAlias("reliance retail", "Reliance Retail", "Shopping");
        registerAlias("reliance digital", "Reliance Digital", "Shopping");
        registerAlias("meesho", "Meesho", "Shopping");
        registerAlias("nykaa", "Nykaa", "Shopping");
        registerAlias("fsn e-commerce", "Nykaa", "Shopping");
        registerAlias("dmart", "DMart", "Shopping");
        registerAlias("avenue supermarts", "DMart", "Shopping");
        registerAlias("tatacliq", "Tata CLiQ", "Shopping");
        registerAlias("tata neu", "Tata Neu", "Shopping");
        registerAlias("croma", "Croma", "Shopping");
        registerAlias("infiniti retail", "Croma", "Shopping");
        registerAlias("ikea", "IKEA", "Shopping");
        registerAlias("decathlon", "Decathlon", "Shopping");
        registerAlias("zara", "Zara", "Shopping");
        registerAlias("h&m", "H&M", "Shopping");
        registerAlias("lenskart", "Lenskart", "Shopping");

        // ── Transport & Travel ───────────────────────────────────────────────
        registerAlias("uber", "Uber", "Transport");
        registerAlias("uber india", "Uber", "Transport");
        registerAlias("ola", "Ola", "Transport");
        registerAlias("ani technologies", "Ola", "Transport");
        registerAlias("ani", "Ola", "Transport");
        registerAlias("rapido", "Rapido", "Transport");
        registerAlias("roppen transportation", "Rapido", "Transport");
        registerAlias("namma yatri", "Namma Yatri", "Transport");
        registerAlias("irctc", "IRCTC", "Transport");
        registerAlias("makemytrip", "MakeMyTrip", "Transport");
        registerAlias("goibibo", "Goibibo", "Transport");
        registerAlias("redbus", "RedBus", "Transport");
        registerAlias("ibibo group", "RedBus", "Transport");
        registerAlias("easemytrip", "EaseMyTrip", "Transport");
        registerAlias("ixigo", "Ixigo", "Transport");
        registerAlias("yatra", "Yatra", "Transport");
        registerAlias("cleartrip", "Cleartrip", "Transport");
        registerAlias("fastag", "FASTag Toll", "Transport");
        registerAlias("iocl", "Indian Oil", "Transport");
        registerAlias("indian oil", "Indian Oil", "Transport");
        registerAlias("hpcl", "HPCL Fuel", "Transport");
        registerAlias("hindustan petroleum", "HPCL Fuel", "Transport");
        registerAlias("bpcl", "BPCL Fuel", "Transport");
        registerAlias("bharat petroleum", "BPCL Fuel", "Transport");
        registerAlias("shell", "Shell Fuel", "Transport");
        registerAlias("metro rail", "Metro Rail", "Transport");
        registerAlias("dmrc", "Delhi Metro", "Transport");
        registerAlias("bmrc", "Namma Metro", "Transport");

        // ── Entertainment & Subscriptions ────────────────────────────────────
        registerAlias("netflix", "Netflix", "Entertainment");
        registerAlias("spotify", "Spotify", "Entertainment");
        registerAlias("hotstar", "Disney+ Hotstar", "Entertainment");
        registerAlias("disney", "Disney+ Hotstar", "Entertainment");
        registerAlias("novi digital", "Disney+ Hotstar", "Entertainment");
        registerAlias("youtube", "YouTube", "Entertainment");
        registerAlias("google youtube", "YouTube", "Entertainment");
        registerAlias("prime video", "Prime Video", "Entertainment");
        registerAlias("bookmyshow", "BookMyShow", "Entertainment");
        registerAlias("bigtree entertainment", "BookMyShow", "Entertainment");
        registerAlias("pvr", "PVR Cinemas", "Entertainment");
        registerAlias("inox", "INOX Cinemas", "Entertainment");
        registerAlias("pvr inox", "PVR INOX", "Entertainment");
        registerAlias("cinepolis", "Cinépolis", "Entertainment");
        registerAlias("sonyliv", "SonyLIV", "Entertainment");
        registerAlias("zee5", "ZEE5", "Entertainment");
        registerAlias("apple services", "Apple Subscriptions", "Entertainment");
        registerAlias("google play", "Google Play Store", "Entertainment");

        // ── Healthcare & Pharmacy ────────────────────────────────────────────
        registerAlias("apollo", "Apollo Pharmacy", "Healthcare");
        registerAlias("apollo pharmacy", "Apollo Pharmacy", "Healthcare");
        registerAlias("medplus", "MedPlus", "Healthcare");
        registerAlias("1mg", "Tata 1mg", "Healthcare");
        registerAlias("tata 1mg", "Tata 1mg", "Healthcare");
        registerAlias("pharmeasy", "PharmEasy", "Healthcare");
        registerAlias("netmeds", "Netmeds", "Healthcare");
        registerAlias("practo", "Practo", "Healthcare");
        registerAlias("dr lal", "Dr Lal PathLabs", "Healthcare");
        registerAlias("metropolis", "Metropolis Healthcare", "Healthcare");

        // ── Bills & Utilities ────────────────────────────────────────────────
        registerAlias("airtel", "Airtel", "Bills & Utilities");
        registerAlias("bharti airtel", "Airtel", "Bills & Utilities");
        registerAlias("jio", "Jio", "Bills & Utilities");
        registerAlias("reliance jio", "Jio", "Bills & Utilities");
        registerAlias("vodafone", "Vi", "Bills & Utilities");
        registerAlias("vodafone idea", "Vi", "Bills & Utilities");
        registerAlias("vi prepaid", "Vi", "Bills & Utilities");
        registerAlias("bsnl", "BSNL", "Bills & Utilities");
        registerAlias("act fibernet", "ACT Fibernet", "Bills & Utilities");
        registerAlias("tata play", "Tata Play", "Bills & Utilities");
        registerAlias("bescom", "BESCOM", "Bills & Utilities");
        registerAlias("tata power", "Tata Power", "Bills & Utilities");
        registerAlias("adani electricity", "Adani Electricity", "Bills & Utilities");
        registerAlias("indane", "Indane Gas", "Bills & Utilities");
        registerAlias("hp gas", "HP Gas", "Bills & Utilities");
        registerAlias("bharat gas", "Bharat Gas", "Bills & Utilities");
    }

    private static void registerAlias(String key, String canonicalName, String category) {
        ALIAS_MAP.put(key.toLowerCase(Locale.ENGLISH), new MerchantInfo(canonicalName, category));
    }

    /**
     * Search alias dictionary for matching merchant key.
     */
    public static MerchantInfo findMatch(String normalizedMerchant) {
        if (normalizedMerchant == null || normalizedMerchant.trim().isEmpty()) return null;
        String lower = normalizedMerchant.toLowerCase(Locale.ENGLISH).trim();

        // 1. Direct exact key match
        if (ALIAS_MAP.containsKey(lower)) {
            return ALIAS_MAP.get(lower);
        }

        // 2. Substring containment match
        for (Map.Entry<String, MerchantInfo> entry : ALIAS_MAP.entrySet()) {
            String aliasKey = entry.getKey();
            if (lower.contains(aliasKey) || aliasKey.contains(lower)) {
                return entry.getValue();
            }
        }

        return null;
    }

    public static Map<String, MerchantInfo> getAllAliases() {
        return Collections.unmodifiableMap(ALIAS_MAP);
    }
}
