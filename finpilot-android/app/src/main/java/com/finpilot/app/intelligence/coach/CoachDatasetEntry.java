package com.finpilot.app.intelligence.coach;

import java.util.HashMap;
import java.util.Map;

/**
 * CoachDatasetEntry: Strongly-typed model for fine-tuning and evaluation dataset entries.
 * Avoids direct unmocked android json dependencies during host JVM test execution.
 */
public class CoachDatasetEntry {

    public static class ContextSpec {
        public double initialBalance = 5000.0;
        public double currentBalance = 5000.0;
        public Double monthlySalary = null;
        public double monthlyIncome = 0.0;
        public double monthlyExpenses = 0.0;
        public double monthlyBudget = 25000.0;

        public ContextSpec() {}

        public ContextSpec(double initialBalance, double currentBalance, Double monthlySalary,
                           double monthlyIncome, double monthlyExpenses, double monthlyBudget) {
            this.initialBalance = initialBalance;
            this.currentBalance = currentBalance;
            this.monthlySalary = monthlySalary;
            this.monthlyIncome = monthlyIncome;
            this.monthlyExpenses = monthlyExpenses;
            this.monthlyBudget = monthlyBudget;
        }
    }

    public final String userQuestion;
    public final ContextSpec financialContext;
    public final String intent;
    public final String requiredReasoning;
    public final String correctFinancialConclusion;
    public final String responseStyle;
    public final String language;
    public final String idealResponse;

    public CoachDatasetEntry(String userQuestion, ContextSpec financialContext, String intent,
                             String requiredReasoning, String correctFinancialConclusion,
                             String responseStyle, String language, String idealResponse) {
        this.userQuestion = userQuestion != null ? userQuestion : "";
        this.financialContext = financialContext != null ? financialContext : new ContextSpec();
        this.intent = intent != null ? intent : "GENERAL_FINANCE";
        this.requiredReasoning = requiredReasoning != null ? requiredReasoning : "";
        this.correctFinancialConclusion = correctFinancialConclusion != null ? correctFinancialConclusion : "";
        this.responseStyle = responseStyle != null ? responseStyle : "GEN_Z";
        this.language = language != null ? language : "ENGLISH";
        this.idealResponse = idealResponse != null ? idealResponse : "";
    }
}
