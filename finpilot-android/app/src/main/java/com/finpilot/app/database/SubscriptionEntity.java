package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity representing user subscriptions (Netflix, Spotify, Gym, YouTube Premium, etc.).
 */
@Entity(tableName = "subscriptions")
public class SubscriptionEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;             // e.g. "Netflix", "Spotify Premium", "Cult Fit Gym"
    public double amount;           // Subscription fee
    public String billingCycle;     // "MONTHLY" | "YEARLY" | "QUARTERLY" | "WEEKLY"
    public String nextBillingDate;  // yyyy-MM-dd
    public String category;         // e.g. "Entertainment", "Health", "Utilities", "Productivity"
    public String paymentAccount;   // e.g. "HDFC Credit Card", "UPI"
    public String iconEmoji;        // e.g. "🎬", "🎵", "💪", "☁️"
    public boolean isActive;        // Active vs Paused/Cancelled
    public String notes;            // Notes
    public long createdAt;          // Epoch ms
    public long updatedAt;          // Epoch ms

    public SubscriptionEntity() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.isActive = true;
        this.billingCycle = "MONTHLY";
        this.category = "Entertainment";
        this.iconEmoji = "🎬";
    }

    @androidx.room.Ignore
    public SubscriptionEntity(String name, double amount, String billingCycle, String nextBillingDate,
                              String category, String paymentAccount, String iconEmoji) {
        this();
        this.name = name;
        this.amount = amount;
        this.billingCycle = (billingCycle != null && !billingCycle.isEmpty()) ? billingCycle : "MONTHLY";
        this.nextBillingDate = nextBillingDate;
        this.category = (category != null && !category.isEmpty()) ? category : "Entertainment";
        this.paymentAccount = paymentAccount;
        this.iconEmoji = (iconEmoji != null && !iconEmoji.isEmpty()) ? iconEmoji : getDefaultEmoji(this.name);
    }

    public static String getDefaultEmoji(String name) {
        if (name == null) return "🎬";
        String lower = name.toLowerCase();
        if (lower.contains("spotify") || lower.contains("apple music") || lower.contains("music") || lower.contains("gaana")) return "🎵";
        if (lower.contains("gym") || lower.contains("fitness") || lower.contains("cult")) return "💪";
        if (lower.contains("youtube")) return "▶️";
        if (lower.contains("google") || lower.contains("icloud") || lower.contains("drive") || lower.contains("cloud")) return "☁️";
        if (lower.contains("amazon") || lower.contains("prime")) return "📦";
        if (lower.contains("hotstar") || lower.contains("disney") || lower.contains("hbo")) return "📺";
        return "🎬";
    }
}
