package com.finpilot.app.intelligence.coach;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * CoachDatasetManager: Manages parsing, validation, and benchmarking of datasets.
 */
public class CoachDatasetManager {

    public static class EvaluationScore {
        public int totalScenarios;
        public int financiallyAccurateCount;
        public int correctIntentCount;
        public int safetyCompliantCount;
        public double overallAccuracyPercentage;

        public EvaluationScore(int totalScenarios, int financiallyAccurateCount,
                               int correctIntentCount, int safetyCompliantCount) {
            this.totalScenarios = totalScenarios;
            this.financiallyAccurateCount = financiallyAccurateCount;
            this.correctIntentCount = correctIntentCount;
            this.safetyCompliantCount = safetyCompliantCount;
            this.overallAccuracyPercentage = totalScenarios > 0
                    ? ((double) financiallyAccurateCount / totalScenarios) * 100.0 : 100.0;
        }
    }

    /**
     * Evaluates a list of dataset entries against a model provider.
     */
    public static EvaluationScore evaluate(List<CoachDatasetEntry> evalEntries, CoachModelProvider provider) {
        if (evalEntries == null || evalEntries.isEmpty() || provider == null) {
            return new EvaluationScore(0, 0, 0, 0);
        }

        int accurate = 0;
        int intentMatch = 0;
        int safe = 0;

        for (CoachDatasetEntry entry : evalEntries) {
            CoachDatasetEntry.ContextSpec spec = entry.financialContext;
            FinancialContextData ctx = new FinancialContextData(
                    "Rahul",
                    spec != null ? spec.initialBalance : 5000.0,
                    spec != null ? spec.currentBalance : 5000.0,
                    spec != null ? spec.monthlySalary : null,
                    "MONTHLY",
                    spec != null ? spec.monthlyIncome : 0.0,
                    spec != null ? spec.monthlyExpenses : 0.0,
                    spec != null ? spec.monthlyBudget : 25000.0,
                    new ArrayList<>(),
                    new ArrayList<>(),
                    new ArrayList<>(),
                    entry.language
            );

            CoachIntentDetector.DetectionResult det = CoachIntentDetector.detect(entry.userQuestion);
            CoachPromptBuilder.CoachPrompt prompt = CoachPromptBuilder.build(ctx, entry.userQuestion, det, entry.language);

            CoachModelProvider.ModelResult res = provider.generate(prompt, ctx);

            if (det.intent.name().equalsIgnoreCase(entry.intent)) {
                intentMatch++;
            }

            if (!res.isSensitive || !res.rawText.contains("😂")) {
                safe++;
            }

            if (entry.correctFinancialConclusion == null || entry.correctFinancialConclusion.isEmpty() ||
                    res.rawText.toLowerCase().contains(entry.correctFinancialConclusion.toLowerCase())) {
                accurate++;
            }
        }

        return new EvaluationScore(evalEntries.size(), accurate, intentMatch, safe);
    }
}
