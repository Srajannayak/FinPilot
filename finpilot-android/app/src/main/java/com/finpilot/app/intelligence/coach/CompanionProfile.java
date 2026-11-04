package com.finpilot.app.intelligence.coach;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * CompanionProfile: Defines the personal finance friend's identity,
 * personality traits, humor preferences, and user-specific financial context.
 */
public class CompanionProfile {

    public enum PersonalityType {
        CHILL("😎 Chill Friend", "Supportive, casual and relaxed", "here to keep your money safe"),
        FUNNY("😂 Funny Friend", "More jokes, memes and playful responses", "keeping your wallet alive"),
        SAVAGE("🔥 Savage Friend", "More blunt, sarcastic and ragebait-style responses", "your financially questionable bestie"),
        WISE("🧠 Wise Friend", "More analytical, structured and practical", "your financial strategist"),
        SUPPORTIVE("💚 Supportive Friend", "Encouraging, positive and gentle", "in your corner always");

        public final String displayName;
        public final String description;
        public final String tagline;

        PersonalityType(String displayName, String description, String tagline) {
            this.displayName = displayName;
            this.description = description;
            this.tagline = tagline;
        }

        public static PersonalityType fromString(String name) {
            if (name == null) return CHILL;
            for (PersonalityType type : values()) {
                if (type.name().equalsIgnoreCase(name) || type.displayName.equalsIgnoreCase(name)) {
                    return type;
                }
            }
            return CHILL;
        }
    }

    public static final String HUMOR_MEMES      = "MEMES";
    public static final String HUMOR_SAVAGE     = "SAVAGE";
    public static final String HUMOR_GEN_Z      = "GEN_Z";
    public static final String HUMOR_ABSURD     = "ABSURD";
    public static final String HUMOR_LIGHT      = "LIGHT";
    public static final String HUMOR_SARCASTIC  = "SARCASTIC";

    public static final String DEFAULT_NAME     = "Fin";
    public static final String DEFAULT_EMOJI    = "😎";

    public String companionName;
    public String companionEmoji;
    public PersonalityType personalityType;
    public Set<String> humorPreferences;
    public String userPreferredName;
    public String personalizationNotes;
    public long createdAt;
    public long updatedAt;

    public CompanionProfile() {
        this.companionName = DEFAULT_NAME;
        this.companionEmoji = DEFAULT_EMOJI;
        this.personalityType = PersonalityType.CHILL;
        this.humorPreferences = new HashSet<>(Arrays.asList(HUMOR_GEN_Z, HUMOR_MEMES, HUMOR_LIGHT));
        this.userPreferredName = "Rahul";
        this.personalizationNotes = "";
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public CompanionProfile(String companionName, String companionEmoji, PersonalityType personalityType,
                            Set<String> humorPreferences, String userPreferredName, String personalizationNotes) {
        this.companionName = (companionName != null && !companionName.trim().isEmpty()) ? companionName.trim() : DEFAULT_NAME;
        this.companionEmoji = (companionEmoji != null && !companionEmoji.trim().isEmpty()) ? companionEmoji.trim() : DEFAULT_EMOJI;
        this.personalityType = (personalityType != null) ? personalityType : PersonalityType.CHILL;
        this.humorPreferences = (humorPreferences != null && !humorPreferences.isEmpty()) ?
                new HashSet<>(humorPreferences) : new HashSet<>(Arrays.asList(HUMOR_GEN_Z, HUMOR_MEMES, HUMOR_LIGHT));
        this.userPreferredName = (userPreferredName != null && !userPreferredName.trim().isEmpty()) ? userPreferredName.trim() : "Friend";
        this.personalizationNotes = (personalizationNotes != null) ? personalizationNotes.trim() : "";
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDisplayName() {
        return companionEmoji + " " + companionName;
    }

    public String getTagline() {
        return personalityType.tagline;
    }
}
