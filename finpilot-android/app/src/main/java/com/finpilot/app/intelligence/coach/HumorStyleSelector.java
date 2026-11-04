package com.finpilot.app.intelligence.coach;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Random;

/**
 * HumorStyleSelector: Dynamically selects and tracks humor styles across 15 formats
 * while enforcing strict anti-repetition rules so jokes stay fresh and engaging.
 */
public class HumorStyleSelector {

    public enum Style {
        GEN_Z,
        MEME,
        LIGHT_ROAST,
        DRY,
        SARCASTIC,
        DEADPAN,
        DRAMATIC,
        WHOLESOME,
        MILD_RAGEBAIT,
        ANALOGY,
        HINGLISH,
        HINDI,
        KANNADA,
        TULU,
        NONE
    }

    private static final int MAX_HISTORY = 5;
    private static final Deque<Style> recentStyles = new ArrayDeque<>();
    private static final Random random = new Random();

    /**
     * Selects an appropriate humor style based on user query language, intent, companion personality, and recent history.
     */
    public static synchronized Style selectStyle(String userQuery, CoachIntentDetector.Intent intent,
                                                 String languagePreference, CompanionProfile profile) {
        if (intent == CoachIntentDetector.Intent.SENSITIVE_DISTRESS) {
            return Style.NONE;
        }

        // 1. Explicit language preference check
        if ("KANNADA".equalsIgnoreCase(languagePreference)) {
            return record(Style.KANNADA);
        }
        if ("TULU".equalsIgnoreCase(languagePreference)) {
            return record(Style.TULU);
        }
        if ("HINGLISH".equalsIgnoreCase(languagePreference) || "HINDI".equalsIgnoreCase(languagePreference)) {
            return record(Style.HINGLISH);
        }

        // 2. Query heuristic inference
        String lower = userQuery != null ? userQuery.toLowerCase(Locale.ROOT) : "";
        if (containsKannada(lower)) {
            return record(Style.KANNADA);
        }
        if (containsTulu(lower)) {
            return record(Style.TULU);
        }
        if (containsHindi(lower)) {
            return record(Style.HINGLISH);
        }

        // 3. Personality-driven candidate pool
        CompanionProfile.PersonalityType personality = (profile != null) ?
                profile.personalityType : CompanionProfile.PersonalityType.CHILL;

        Style[] pool;
        switch (personality) {
            case SAVAGE:
                pool = new Style[]{Style.SARCASTIC, Style.MILD_RAGEBAIT, Style.LIGHT_ROAST, Style.MEME, Style.DEADPAN};
                break;
            case WISE:
                pool = new Style[]{Style.ANALOGY, Style.DEADPAN, Style.DRY, Style.NONE};
                break;
            case FUNNY:
                pool = new Style[]{Style.MEME, Style.GEN_Z, Style.DRAMATIC, Style.LIGHT_ROAST, Style.SARCASTIC};
                break;
            case SUPPORTIVE:
                pool = new Style[]{Style.WHOLESOME, Style.ANALOGY, Style.GEN_Z};
                break;
            case CHILL:
            default:
                pool = new Style[]{Style.GEN_Z, Style.MEME, Style.WHOLESOME, Style.DRY, Style.LIGHT_ROAST};
                break;
        }

        // Pick a style not in recent history
        for (int i = 0; i < 10; i++) {
            Style candidate = pool[random.nextInt(pool.length)];
            if (!recentStyles.contains(candidate)) {
                return record(candidate);
            }
        }

        return record(pool[random.nextInt(pool.length)]);
    }

    public static synchronized Style selectStyle(String userQuery, CoachIntentDetector.Intent intent, String languagePreference) {
        return selectStyle(userQuery, intent, languagePreference, null);
    }

    public static synchronized void resetHistory() {
        recentStyles.clear();
    }

    private static Style record(Style style) {
        recentStyles.addLast(style);
        while (recentStyles.size() > MAX_HISTORY) {
            recentStyles.removeFirst();
        }
        return style;
    }

    public static boolean containsHindi(String text) {
        return text.matches(".*\\b(bhai|kya|hai|paisa|paise|nahi|kharidna|bana|thoda|yaar|sapna|scene|matlab|dekhna|lena|chalega|ghar|kaise|kitna|karoon|batao|karo|raha|rahi)\\b.*");
    }

    public static boolean containsKannada(String text) {
        return text.matches(".*\\b(nanage|idu|aagutta|swalpa|maadona|tumba|illa|beku|kodtide|aase|nimma|duddu|hana|hege|eshtu|madoke|agalla|madodu)\\b.*");
    }

    public static boolean containsTulu(String text) {
        return text.matches(".*\\b(enk|aavara|marre|thoole|panavu|dane|ijji|undu|malpu|apund|apuji)\\b.*");
    }
}
