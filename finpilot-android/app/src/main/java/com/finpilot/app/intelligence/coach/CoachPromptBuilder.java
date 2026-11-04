package com.finpilot.app.intelligence.coach;

import com.finpilot.app.util.CurrencyHelper;

/**
 * CoachPromptBuilder: Prepares structured prompts containing privacy-minimized
 * financial facts, few-shot examples, and strict reasoning constraints.
 */
public class CoachPromptBuilder {

    public static class CoachPrompt {
        public final String systemInstruction;
        public final String financialFactsJson;
        public final String userQuery;
        public final String detectedIntent;
        public final String targetLanguage;

        public CoachPrompt(String systemInstruction, String financialFactsJson, String userQuery,
                           String detectedIntent, String targetLanguage) {
            this.systemInstruction = systemInstruction;
            this.financialFactsJson = financialFactsJson;
            this.userQuery = userQuery;
            this.detectedIntent = detectedIntent;
            this.targetLanguage = targetLanguage;
        }
    }

    public static CoachPrompt build(FinancialContextData ctx, String userQuery, CoachIntentDetector.DetectionResult detection, String lang) {
        StringBuilder facts = new StringBuilder();
        facts.append("{\n");
        facts.append("  \"nickname\": \"").append(ctx.nickname).append("\",\n");
        facts.append("  \"current_balance\": ").append(ctx.currentBalance).append(",\n");
        facts.append("  \"initial_balance\": ").append(ctx.initialBalance).append(",\n");
        facts.append("  \"monthly_salary\": ").append(ctx.monthlySalary != null ? ctx.monthlySalary : "null").append(",\n");
        facts.append("  \"monthly_income\": ").append(ctx.monthlyIncome).append(",\n");
        facts.append("  \"monthly_expenses\": ").append(ctx.monthlyExpenses).append(",\n");
        facts.append("  \"monthly_budget\": ").append(ctx.monthlyBudget).append(",\n");
        facts.append("  \"net_savings\": ").append(ctx.netSavings).append(",\n");
        facts.append("  \"uncategorized_count\": ").append(ctx.uncategorizedTransactions.size()).append("\n");
        facts.append("}");

        String systemInstruction = "You are FinPilot AI Coach. FINANCIAL ACCURACY IS ALWAYS YOUR TOP PRIORITY.\n" +
                "Rules:\n" +
                "1. NEVER hallucinate balances or salaries. Use the provided financial facts strictly.\n" +
                "2. Salary is an expected planning variable, NOT currently spendable cash.\n" +
                "3. State the core financial conclusion clearly before adding personality or humor.\n" +
                "4. Provide actionable next steps.\n" +
                "5. Zero jokes if sensitive topic (medical, debt distress, anxiety) is detected.";

        return new CoachPrompt(systemInstruction, facts.toString(), userQuery, detection.intent.name(), lang);
    }
}
