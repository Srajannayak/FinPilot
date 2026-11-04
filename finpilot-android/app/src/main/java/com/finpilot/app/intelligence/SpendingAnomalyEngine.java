package com.finpilot.app.intelligence;

import com.finpilot.app.database.CategoryTotal;
import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * SpendingAnomalyEngine: Detects unusual category spending surges and budget velocity spikes.
 */
public class SpendingAnomalyEngine {

    public static class AnomalyAlert {
        public final String category;
        public final double amount;
        public final double percentage;
        public final String message;
        public final String severity; // "WARNING", "INFO"

        public AnomalyAlert(String category, double amount, double percentage, String message, String severity) {
            this.category = category;
            this.amount = amount;
            this.percentage = percentage;
            this.message = message;
            this.severity = severity;
        }
    }

    public static List<AnomalyAlert> detectAnomalies(FinancialContextData ctx) {
        List<AnomalyAlert> alerts = new ArrayList<>();
        if (ctx == null || ctx.monthlyExpenses <= 0 || ctx.categorySpending == null) {
            return alerts;
        }

        double totalExp = ctx.monthlyExpenses;

        for (CategoryTotal cat : ctx.categorySpending) {
            double pct = (cat.total / totalExp) * 100.0;

            if ("Food & Dining".equalsIgnoreCase(cat.category) && pct >= 35.0 && cat.total >= 3000.0) {
                alerts.add(new AnomalyAlert(
                        cat.category, cat.total, pct,
                        "👀 Food spending is " + CurrencyHelper.formatRupee(cat.total) +
                                " (" + Math.round(pct) + "% of total expenses). Food delivery might need a small breather!",
                        "WARNING"
                ));
            } else if ("Shopping".equalsIgnoreCase(cat.category) && pct >= 40.0 && cat.total >= 5000.0) {
                alerts.add(new AnomalyAlert(
                        cat.category, cat.total, pct,
                        "🛍️ Shopping outlays reached " + CurrencyHelper.formatRupee(cat.total) +
                                " (" + Math.round(pct) + "% of your monthly spending).",
                        "WARNING"
                ));
            } else if (pct >= 60.0 && cat.total >= 5000.0 && !"Rent".equalsIgnoreCase(cat.category) && !"Bills & Utilities".equalsIgnoreCase(cat.category)) {
                alerts.add(new AnomalyAlert(
                        cat.category, cat.total, pct,
                        "📊 " + cat.category + " represents " + Math.round(pct) + "% of your entire monthly outlays.",
                        "INFO"
                ));
            }
        }

        return alerts;
    }
}
