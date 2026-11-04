package com.finpilot.app.util;

import java.util.Locale;

/**
 * Centralized Category Color and Emoji Mapping for FinPilot.
 * Ensures strict color consistency across:
 * - Donut / Ring Chart
 * - Category Legends
 * - Category Detail Dialogs & Screens
 * - Ranking Cards & Badges
 * - Transaction Lists
 *
 * Designed with pure integer bitwise parsing so it runs seamlessly on both Android runtime
 * and local JVM unit tests without mock dependency errors.
 */
public class CategoryColorHelper {

    public static String getColorHexForCategory(String rawCategory) {
        if (rawCategory == null) return "#64748B"; // Slate

        String cat = rawCategory.trim().toLowerCase(Locale.ROOT);

        if (cat.contains("food") || cat.contains("dining") || cat.contains("restaurant") ||
                cat.contains("swiggy") || cat.contains("zomato") || cat.contains("cafe") || cat.contains("snack")) {
            return "#F97316"; // Soft Warm Orange
        }

        if (cat.contains("shop") || cat.contains("amazon") || cat.contains("flipkart") ||
                cat.contains("cloth") || cat.contains("apparel") || cat.contains("mall")) {
            return "#0EA5E9"; // Soft Sky Blue
        }

        if (cat.contains("transport") || cat.contains("travel") || cat.contains("uber") ||
                cat.contains("ola") || cat.contains("cab") || cat.contains("fuel") ||
                cat.contains("petrol") || cat.contains("metro") || cat.contains("flight") || cat.contains("train")) {
            return "#8B5CF6"; // Soft Purple
        }

        if (cat.contains("bill") || cat.contains("utilit") || cat.contains("electric") ||
                cat.contains("water") || cat.contains("gas") || cat.contains("recharge") || cat.contains("wifi") || cat.contains("broadband")) {
            return "#14B8A6"; // Soft Teal
        }

        if (cat.contains("entertain") || cat.contains("movie") || cat.contains("cinema") ||
                cat.contains("bookmyshow") || cat.contains("game") || cat.contains("fun")) {
            return "#EC4899"; // Soft Pink / Rose
        }

        if (cat.contains("subscri") || cat.contains("netflix") || cat.contains("spotify") ||
                cat.contains("prime") || cat.contains("hotstar") || cat.contains("gym") || cat.contains("membership")) {
            return "#F59E0B"; // Soft Amber / Gold
        }

        if (cat.contains("health") || cat.contains("medic") || cat.contains("pharma") ||
                cat.contains("doctor") || cat.contains("hospital") || cat.contains("clinic")) {
            return "#EF4444"; // Soft Red
        }

        if (cat.contains("educat") || cat.contains("course") || cat.contains("book") ||
                cat.contains("tuition") || cat.contains("college") || cat.contains("school") || cat.contains("study")) {
            return "#6366F1"; // Soft Indigo
        }

        if (cat.contains("grocer") || cat.contains("blinkit") || cat.contains("zepto") ||
                cat.contains("instamart") || cat.contains("supermarket") || cat.contains("vegetable")) {
            return "#10B981"; // Soft Emerald Green
        }

        if (cat.contains("salary") || cat.contains("income") || cat.contains("interest") ||
                cat.contains("dividend") || cat.contains("credit") || cat.contains("refund") || cat.contains("cashback")) {
            return "#22A861"; // Primary Brand Emerald
        }

        if (cat.contains("invest") || cat.contains("sip") || cat.contains("mutual fund") ||
                cat.contains("stock") || cat.contains("gold") || cat.contains("deposit")) {
            return "#059669"; // Deep Emerald
        }

        if (cat.contains("rent") || cat.contains("housing") || cat.contains("flat") || cat.contains("maintenance")) {
            return "#78716C"; // Warm Stone
        }

        return "#64748B"; // Slate Gray
    }

    public static int getColorForCategory(String rawCategory) {
        String hex = getColorHexForCategory(rawCategory);
        return parseHexColor(hex);
    }

    public static int getLightBgColorForCategory(String rawCategory) {
        int color = getColorForCategory(rawCategory);
        return (35 << 24) | (color & 0x00FFFFFF);
    }

    public static int parseHexColor(String hex) {
        if (hex == null || hex.isEmpty()) return 0xFF64748B;
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() == 6) {
            long val = Long.parseLong(clean, 16);
            return (int) (0xFF000000L | val);
        } else if (clean.length() == 8) {
            return (int) Long.parseLong(clean, 16);
        }
        return 0xFF64748B;
    }

    public static String getEmojiForCategory(String rawCategory) {
        if (rawCategory == null) return "📦";
        String cat = rawCategory.trim().toLowerCase(Locale.ROOT);

        if (cat.contains("food") || cat.contains("dining") || cat.contains("restaurant") ||
                cat.contains("swiggy") || cat.contains("zomato") || cat.contains("cafe")) return "🍔";

        if (cat.contains("shop") || cat.contains("amazon") || cat.contains("flipkart") || cat.contains("cloth")) return "🛍️";

        if (cat.contains("transport") || cat.contains("travel") || cat.contains("uber") ||
                cat.contains("ola") || cat.contains("fuel") || cat.contains("petrol") || cat.contains("cab")) return "🚕";

        if (cat.contains("bill") || cat.contains("utilit") || cat.contains("electric") || cat.contains("recharge")) return "🏠";

        if (cat.contains("entertain") || cat.contains("movie") || cat.contains("cinema") || cat.contains("game")) return "🎬";

        if (cat.contains("subscri") || cat.contains("netflix") || cat.contains("spotify") || cat.contains("gym")) return "💳";

        if (cat.contains("health") || cat.contains("medic") || cat.contains("pharma") || cat.contains("doctor")) return "💊";

        if (cat.contains("educat") || cat.contains("course") || cat.contains("book") || cat.contains("college")) return "📚";

        if (cat.contains("grocer") || cat.contains("blinkit") || cat.contains("zepto") || cat.contains("supermarket")) return "🥦";

        if (cat.contains("salary") || cat.contains("income") || cat.contains("dividend")) return "💰";

        if (cat.contains("invest") || cat.contains("sip") || cat.contains("stock")) return "📈";

        if (cat.contains("rent") || cat.contains("housing") || cat.contains("flat")) return "🏢";

        if (cat.contains("split") || cat.contains("lent") || cat.contains("reimburse")) return "👥";

        return "📦";
    }
}
