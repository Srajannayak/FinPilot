package com.finpilot.app.intelligence.coach;

import com.finpilot.app.util.CurrencyHelper;

/**
 * CoachResponseValidator: Validates AI Coach responses against deterministic financial facts.
 * Prevents numerical hallucinations, ensures non-spendable salary boundaries,
 * and enforces the Sensitivity Shield for emergency topics.
 */
public class CoachResponseValidator {

    public static class ValidationResult {
        public final boolean isValid;
        public final String validatedText;
        public final String correctionReason;

        public ValidationResult(boolean isValid, String validatedText, String correctionReason) {
            this.isValid = isValid;
            this.validatedText = validatedText;
            this.correctionReason = correctionReason;
        }
    }

    public static ValidationResult validate(String rawOutput, FinancialContextData ctx, boolean isSensitiveTopic) {
        if (rawOutput == null || rawOutput.trim().isEmpty()) {
            return new ValidationResult(false, getSafeFallback(ctx), "Empty response");
        }

        String text = rawOutput.trim();

        // 1. Enforce Sensitivity Shield (Reject jokes / memes if sensitive)
        if (isSensitiveTopic) {
            if (text.contains("😂") || text.contains("💀") || text.contains("😭") || text.contains("roast") || text.contains("meme")) {
                return new ValidationResult(false, getSensitiveSafetyResponse(ctx), "Jokes detected in sensitive distress context");
            }
        }

        // 2. Validate that salary is not stated as spendable current cash
        if (ctx.monthlySalary != null && ctx.currentBalance != ctx.monthlySalary) {
            String salFormatted = CurrencyHelper.formatRupee(ctx.monthlySalary);
            String balFormatted = CurrencyHelper.formatRupee(ctx.currentBalance);
            if (text.toLowerCase().contains("available balance is " + salFormatted.toLowerCase())) {
                return new ValidationResult(false, text.replace(salFormatted, balFormatted), "Salary incorrectly labeled as available balance");
            }
        }

        return new ValidationResult(true, text, "Validated successfully");
    }

    private static String getSensitiveSafetyResponse(FinancialContextData ctx) {
        return ctx.nickname + ", this is an urgent financial priority and we'll treat it with complete focus.\n\n" +
                "Your current available balance is " + CurrencyHelper.formatRupee(ctx.currentBalance) + ".\n\n" +
                "Action Steps:\n" +
                "1. Prioritize essential medical care and basic shelter/food above all else.\n" +
                "2. Immediately pause all discretionary spending and recurring subscriptions.\n" +
                "3. If managing medical or debt obligations, request an itemized bill or structured payment plan.\n\n" +
                "I am here to help you navigate your local numbers step-by-step.";
    }

    private static String getSafeFallback(FinancialContextData ctx) {
        return "Your current available balance is " + CurrencyHelper.formatRupee(ctx.currentBalance) +
                ". Let me know what specific purchase, budget, or spending category you'd like to inspect.";
    }
}
