package com.finpilot.app.intelligence.coach;

/**
 * CoachModelProvider: Abstract interface for AI Coach backends.
 * Allows seamless switching between on-device deterministic reasoning,
 * local on-device small LLMs (Gemma), or cloud models (Gemini).
 */
public interface CoachModelProvider {

    class ModelResult {
        public final String rawText;
        public final String intentName;
        public final String styleName;
        public final boolean isSensitive;

        public ModelResult(String rawText, String intentName, String styleName, boolean isSensitive) {
            this.rawText = rawText;
            this.intentName = intentName;
            this.styleName = styleName;
            this.isSensitive = isSensitive;
        }
    }

    ModelResult generate(CoachPromptBuilder.CoachPrompt prompt, FinancialContextData context);
}
