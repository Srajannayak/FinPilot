package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Room entity for "Plans" & Savings / Investment Commitments (e.g. RD, SIP, Trip Fund, Emergency Fund).
 * Invariant: Allocating money to a plan/RD/SIP is capital allocation, NOT an expense.
 */
@Entity(tableName = "savings_plans")
public class SavingsPlanEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;                // e.g. "HDFC RD", "Nifty 50 SIP", "Goa Trip", "Emergency Fund"
    public String planType;             // "GENERAL_SAVINGS" | "RD" | "SIP" | "FIXED_DEPOSIT" | "INVESTMENT" | "TRAVEL_FUND" | "EMERGENCY_FUND" | "EDUCATION_FUND" | "VEHICLE_FUND" | "HOME_FUND" | "CUSTOM"
    public String provider;             // e.g. "HDFC Bank", "Zerodha", "Groww", "SBI"
    public String accountReference;     // e.g. "RD-9901", "SIP-4501"
    public String iconEmoji;            // e.g. "🏦", "📈", "🌴", "🛟", "🎓", "🚗", "🏠", "✨"
    public double targetAmount;         // Target amount in INR (0 if open-ended)
    public double currentAmount;        // Amount currently saved/accumulated
    public double monthlyContribution;  // Periodic commitment amount (e.g. ₹2,000/month)
    public String frequency;            // "WEEKLY" | "MONTHLY" | "QUARTERLY" | "YEARLY" | "CUSTOM"
    public String nextContributionDate; // yyyy-MM-dd
    public String startDate;            // yyyy-MM-dd
    public String maturityDate;         // yyyy-MM-dd (optional)
    public String targetDate;           // yyyy-MM-dd (target completion date)
    public boolean autoDebitEnabled;    // True if bank auto-debits / mandate exists
    public String status;               // "ACTIVE" | "COMPLETED" | "PAUSED" | "CANCELLED"
    public String notes;                // User-provided notes
    public long createdAt;              // Epoch ms
    public long updatedAt;              // Epoch ms

    public SavingsPlanEntity() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = "ACTIVE";
        this.planType = "GENERAL_SAVINGS";
        this.frequency = "MONTHLY";
        this.iconEmoji = "🎯";
        this.autoDebitEnabled = false;
    }

    @androidx.room.Ignore
    public SavingsPlanEntity(String title, String planType, String provider, String iconEmoji,
                             double targetAmount, double currentAmount, double monthlyContribution,
                             String frequency, String nextContributionDate, String targetDate) {
        this();
        this.title = title;
        this.planType = (planType != null && !planType.isEmpty()) ? planType : "GENERAL_SAVINGS";
        this.provider = provider;
        this.iconEmoji = (iconEmoji != null && !iconEmoji.trim().isEmpty()) ? iconEmoji : getDefaultEmoji(this.planType);
        this.targetAmount = targetAmount;
        this.currentAmount = currentAmount;
        this.monthlyContribution = monthlyContribution;
        this.frequency = (frequency != null && !frequency.isEmpty()) ? frequency : "MONTHLY";
        this.nextContributionDate = nextContributionDate;
        this.targetDate = targetDate;
    }

    @androidx.room.Ignore
    public SavingsPlanEntity(String title, String iconEmoji, double targetAmount, double currentAmount,
                             double monthlyContribution, String targetDate) {
        this(title, "GENERAL_SAVINGS", null, iconEmoji, targetAmount, currentAmount, monthlyContribution, "MONTHLY", null, targetDate);
    }

    public double getProgressPercentage() {
        if (targetAmount <= 0) return 100.0;
        return Math.min(100.0, (currentAmount / targetAmount) * 100.0);
    }

    public double getRemainingAmount() {
        return Math.max(0.0, targetAmount - currentAmount);
    }

    public int getEstimatedMonthsToComplete() {
        if (monthlyContribution <= 0) return 12;
        return (int) Math.ceil(getRemainingAmount() / monthlyContribution);
    }

    public static String getDefaultEmoji(String type) {
        if (type == null) return "💰";
        switch (type.toUpperCase(Locale.ROOT)) {
            case "RD":
            case "FIXED_DEPOSIT":
                return "🏦";
            case "SIP":
            case "INVESTMENT":
                return "📈";
            case "TRAVEL_FUND":
                return "✈️";
            case "EMERGENCY_FUND":
                return "🚨";
            case "EDUCATION_FUND":
                return "🎓";
            case "VEHICLE_FUND":
                return "🚗";
            case "HOME_FUND":
                return "🏠";
            default:
                return "💰";
        }
    }

    /**
     * Calculates the next contribution date based on the current nextContributionDate and frequency.
     */
    public String calculateNextCycleDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        Calendar cal = Calendar.getInstance();
        try {
            if (nextContributionDate != null && !nextContributionDate.isEmpty()) {
                cal.setTime(sdf.parse(nextContributionDate));
            }
        } catch (Exception ignored) {}

        String freq = frequency != null ? frequency.toUpperCase(Locale.ROOT) : "MONTHLY";
        switch (freq) {
            case "WEEKLY":
                cal.add(Calendar.WEEK_OF_YEAR, 1);
                break;
            case "QUARTERLY":
                cal.add(Calendar.MONTH, 3);
                break;
            case "YEARLY":
                cal.add(Calendar.YEAR, 1);
                break;
            case "MONTHLY":
            default:
                cal.add(Calendar.MONTH, 1);
                break;
        }
        return sdf.format(cal.getTime());
    }

    /**
     * Checks whether an expected contribution is overdue/missing.
     */
    public boolean isContributionOverdue() {
        if (!"ACTIVE".equalsIgnoreCase(status) || nextContributionDate == null || nextContributionDate.isEmpty()) {
            return false;
        }
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        return nextContributionDate.compareTo(today) < 0;
    }
}
