package com.finpilot.app;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.intelligence.coach.CoachIntentDetector;
import com.finpilot.app.intelligence.coach.CoachModelProvider;
import com.finpilot.app.intelligence.coach.CoachPromptBuilder;
import com.finpilot.app.intelligence.coach.CompanionProfile;
import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.intelligence.coach.LocalDeterministicCoachProvider;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests verifying the FinPilot AI Companion Personalization Upgrade:
 * Name customization, emoji/avatar selection, friend personalities (Chill, Funny, Savage, Wise, Supportive),
 * contextual financial reasoning, and strict numeric accuracy precedence.
 */
public class CompanionPersonalizationTest {

    private LocalDeterministicCoachProvider provider;

    @Before
    public void setUp() {
        provider = new LocalDeterministicCoachProvider();
    }

    @Test
    public void testDefaultCompanionProfile() {
        CompanionProfile defaultProfile = new CompanionProfile();
        assertEquals("Fin", defaultProfile.companionName);
        assertEquals("😎", defaultProfile.companionEmoji);
        assertEquals(CompanionProfile.PersonalityType.CHILL, defaultProfile.personalityType);
        assertEquals("😎 Fin", defaultProfile.getDisplayName());
        assertEquals("here to keep your money safe", defaultProfile.getTagline());
        assertNotNull(defaultProfile.humorPreferences);
        assertTrue(defaultProfile.humorPreferences.contains(CompanionProfile.HUMOR_GEN_Z));
    }

    @Test
    public void testCustomCompanionNameAndEmoji() {
        Set<String> humor = new HashSet<>(Arrays.asList(CompanionProfile.HUMOR_SAVAGE, CompanionProfile.HUMOR_SARCASTIC));
        CompanionProfile customProfile = new CompanionProfile(
                "Milo",
                "🔥",
                CompanionProfile.PersonalityType.SAVAGE,
                humor,
                "Rahul",
                "Saving for a bike"
        );

        assertEquals("Milo", customProfile.companionName);
        assertEquals("🔥", customProfile.companionEmoji);
        assertEquals(CompanionProfile.PersonalityType.SAVAGE, customProfile.personalityType);
        assertEquals("🔥 Milo", customProfile.getDisplayName());
        assertEquals("your financially questionable bestie", customProfile.getTagline());
        assertEquals("Rahul", customProfile.userPreferredName);
        assertEquals("Saving for a bike", customProfile.personalizationNotes);
    }

    @Test
    public void testPersonalityTypesEnumAndTaglines() {
        assertEquals("😎 Chill Friend", CompanionProfile.PersonalityType.CHILL.displayName);
        assertEquals("😂 Funny Friend", CompanionProfile.PersonalityType.FUNNY.displayName);
        assertEquals("🔥 Savage Friend", CompanionProfile.PersonalityType.SAVAGE.displayName);
        assertEquals("🧠 Wise Friend", CompanionProfile.PersonalityType.WISE.displayName);
        assertEquals("💚 Supportive Friend", CompanionProfile.PersonalityType.SUPPORTIVE.displayName);

        assertEquals(CompanionProfile.PersonalityType.CHILL, CompanionProfile.PersonalityType.fromString("CHILL"));
        assertEquals(CompanionProfile.PersonalityType.SAVAGE, CompanionProfile.PersonalityType.fromString("SAVAGE"));
        assertEquals(CompanionProfile.PersonalityType.WISE, CompanionProfile.PersonalityType.fromString("WISE"));
        assertEquals(CompanionProfile.PersonalityType.FUNNY, CompanionProfile.PersonalityType.fromString("FUNNY"));
        assertEquals(CompanionProfile.PersonalityType.SUPPORTIVE, CompanionProfile.PersonalityType.fromString("SUPPORTIVE"));
    }

    @Test
    public void testSavagePersonalityAffordabilityRoast() {
        CompanionProfile savageProfile = new CompanionProfile(
                "Milo",
                "🔥",
                CompanionProfile.PersonalityType.SAVAGE,
                null,
                "Rahul",
                ""
        );

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 5000.0, 35000.0, "MONTHLY",
                35000.0, 10000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                savageProfile
        );

        String query = "Can I buy a GT650?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        // Financial accuracy check: balance must appear accurately
        assertTrue(result.rawText.contains("5,000"));
        // Savage roast elements
        assertTrue(result.rawText.contains("Technically? Yes") || result.rawText.contains("whispered 'please don't'"));
        assertFalse(result.isSensitive);
    }

    @Test
    public void testWisePersonalityAffordabilityAnalysis() {
        CompanionProfile wiseProfile = new CompanionProfile(
                "Athena",
                "🧠",
                CompanionProfile.PersonalityType.WISE,
                null,
                "Rahul",
                ""
        );

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 5000.0, 35000.0, "MONTHLY",
                35000.0, 10000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                wiseProfile
        );

        String query = "Can I afford a 350000 bike?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        assertTrue(result.rawText.contains("5,000"));
        assertTrue(result.rawText.contains("3,50,000") || result.rawText.contains("350,000"));
        assertTrue(result.rawText.contains("Recommended Plan") || result.rawText.contains("months"));
    }

    @Test
    public void testSupportivePersonalityAffordabilityEncouragement() {
        CompanionProfile supportiveProfile = new CompanionProfile(
                "Buddy",
                "💚",
                CompanionProfile.PersonalityType.SUPPORTIVE,
                null,
                "Rahul",
                ""
        );

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 5000.0, 35000.0, "MONTHLY",
                35000.0, 10000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                supportiveProfile
        );

        String query = "Can I buy a 50000 laptop?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        assertTrue(result.rawText.contains("5,000"));
        assertTrue(result.rawText.contains("Rahul"));
        assertTrue(result.rawText.contains("dedicated savings plan") || result.rawText.contains("ambition"));
    }

    @Test
    public void testSavageSpendingRoastOnHighFoodExpense() {
        CompanionProfile savageProfile = new CompanionProfile(
                "Chotu",
                "🔥",
                CompanionProfile.PersonalityType.SAVAGE,
                null,
                "Rahul",
                ""
        );

        List<CategoryTotal> cats = new ArrayList<>();
        cats.add(new CategoryTotal("Food & Dining", 6200.0));

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 15000.0, 40000.0, "MONTHLY",
                40000.0, 20000.0, 25000.0,
                cats, new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                savageProfile
        );

        String query = "Where did my money go?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        assertTrue(result.rawText.contains("6,200"));
        assertTrue(result.rawText.contains("restaurant") || result.rawText.contains("feeding yourself"));
    }

    @Test
    public void testWiseSpendingAnalysisOnHighFoodExpense() {
        CompanionProfile wiseProfile = new CompanionProfile(
                "Fin",
                "🧠",
                CompanionProfile.PersonalityType.WISE,
                null,
                "Rahul",
                ""
        );

        List<CategoryTotal> cats = new ArrayList<>();
        cats.add(new CategoryTotal("Food & Dining", 6200.0));

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 15000.0, 40000.0, "MONTHLY",
                40000.0, 20000.0, 25000.0,
                cats, new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                wiseProfile
        );

        String query = "Where did my money go?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        assertTrue(result.rawText.contains("6,200"));
        assertTrue(result.rawText.contains("31%"));
        assertTrue(result.rawText.contains("savings rate") || result.rawText.contains("Reducing"));
    }

    @Test
    public void testSensitiveTopicSuppressesJokesRegardlessOfPersonality() {
        CompanionProfile savageProfile = new CompanionProfile(
                "Milo",
                "🔥",
                CompanionProfile.PersonalityType.SAVAGE,
                null,
                "Rahul",
                ""
        );

        FinancialContextData ctx = new FinancialContextData(
                "Rahul", 0.0, 8000.0, 30000.0, "MONTHLY",
                30000.0, 12000.0, 20000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                savageProfile
        );

        String query = "I am having a medical emergency at hospital and cannot pay";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertTrue(result.isSensitive);
        assertTrue(result.rawText.contains("8,000"));
        assertTrue(result.rawText.contains("medical care") || result.rawText.contains("essential"));
        // Absolutely zero sarcasm or memes in sensitive emergencies
        assertFalse(result.rawText.contains("restaurant"));
        assertFalse(result.rawText.contains("whispered"));
        assertFalse(result.rawText.contains("💀"));
    }

    @Test
    public void testAmbiguousQueryPresentsCustomCompanionIdentity() {
        CompanionProfile customProfile = new CompanionProfile(
                "Paisa",
                "🤑",
                CompanionProfile.PersonalityType.FUNNY,
                null,
                "Vikram",
                ""
        );

        FinancialContextData ctx = new FinancialContextData(
                "Vikram", 0.0, 12000.0, 40000.0, "MONTHLY",
                40000.0, 10000.0, 25000.0,
                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                "ENGLISH", new ArrayList<>(), 0.0,
                new ArrayList<>(), new ArrayList<>(), 0.0, 0.0,
                customProfile
        );

        String query = "hello who are you?";
        CoachIntentDetector.DetectionResult detection = CoachIntentDetector.detect(query);
        CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, query, detection, "ENGLISH");

        CoachModelProvider.ModelResult result = provider.generate(prompt, ctx);

        assertNotNull(result.rawText);
        assertTrue(result.rawText.contains("Paisa"));
        assertTrue(result.rawText.contains("🤑"));
    }
}
