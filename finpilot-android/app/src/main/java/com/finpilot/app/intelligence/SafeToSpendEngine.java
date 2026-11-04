package com.finpilot.app.intelligence;

import com.finpilot.app.intelligence.coach.FinancialContextData;
import com.finpilot.app.util.CurrencyHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * SafeToSpendEngine: Computes the real spendable discretionary cash buffer
 * taking into account liquid balance, planned trip/savings allocations,
 * upcoming commitments, and essential reserves.
 */
public class SafeToSpendEngine {

    public static class BreakdownItem {
        public final String title;
        public final double amount;
        public final boolean isDeduction;
        public final String note;

        public BreakdownItem(String title, double amount, boolean isDeduction, String note) {
            this.title = title;
            this.amount = amount;
            this.isDeduction = isDeduction;
            this.note = note;
        }
    }

    public static class SafeToSpendResult {
        public final double safeAmount;
        public final double totalBalance;
        public final double totalDeductions;
        public final List<BreakdownItem> breakdown;
        public final String summaryText;
        public final String healthIndicator; // "COMFORTABLE", "CAUTION", "TIGHT"

        public SafeToSpendResult(double safeAmount, double totalBalance, double totalDeductions,
                                 List<BreakdownItem> breakdown, String summaryText, String healthIndicator) {
            this.safeAmount = safeAmount;
            this.totalBalance = totalBalance;
            this.totalDeductions = totalDeductions;
            this.breakdown = breakdown;
            this.summaryText = summaryText;
            this.healthIndicator = healthIndicator;
        }
    }

    public static SafeToSpendResult calculateSafeToSpend(FinancialContextData ctx) {
        if (ctx == null) {
            return new SafeToSpendResult(0.0, 0.0, 0.0, new ArrayList<>(), "No balance data", "TIGHT");
        }

        double balance = ctx.currentBalance;
        List<BreakdownItem> items = new ArrayList<>();

        items.add(new BreakdownItem("Current Bank Balance", balance, false, "Liquid available funds"));

        double totalDeductions = 0.0;

        // 1. Internal Savings / Plans allocation
        double plansAllocated = ctx.totalPlansAllocated;
        if (plansAllocated > 0) {
            items.add(new BreakdownItem("Active Plans & Trip Funds", plansAllocated, true, "Earmarked savings"));
            totalDeductions += plansAllocated;
        }

        // 2. Money owed to others
        double iOwe = ctx.totalIOwe;
        if (iOwe > 0) {
            items.add(new BreakdownItem("Debts You Owe", iOwe, true, "Pending liabilities"));
            totalDeductions += iOwe;
        }

        // 3. Essential minimum buffer (10% of balance or ₹2,000)
        double reserveBuffer = Math.min(2000.0, balance * 0.10);
        if (reserveBuffer > 0 && balance > reserveBuffer) {
            items.add(new BreakdownItem("Minimum Reserve Cushion", reserveBuffer, true, "Emergency cash protection"));
            totalDeductions += reserveBuffer;
        }

        double safeToSpend = Math.max(0.0, balance - totalDeductions);

        String health;
        String summary;
        if (safeToSpend >= balance * 0.5 && safeToSpend > 5000) {
            health = "COMFORTABLE";
            summary = "You have " + CurrencyHelper.formatRupee(safeToSpend) + " safely spendable after reserved allocations.";
        } else if (safeToSpend > 1000) {
            health = "CAUTION";
            summary = "Pace discretionary spending carefully. Safe runway: " + CurrencyHelper.formatRupee(safeToSpend) + ".";
        } else {
            health = "TIGHT";
            summary = "Most cash is earmarked for plans, bills, or reserves.";
        }

        return new SafeToSpendResult(safeToSpend, balance, totalDeductions, items, summary, health);
    }
}
