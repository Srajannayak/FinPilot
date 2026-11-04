package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity representing user's financial accounts (Bank, Cash Wallet, UPI, Credit Card, Savings, etc.).
 */
@Entity(tableName = "accounts")
public class AccountEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;             // e.g. "HDFC Salary A/c", "Cash in Hand", "Amazon Pay ICICI CC"
    public String type;             // "BANK" | "CASH" | "UPI" | "CREDIT_CARD" | "SAVINGS" | "WALLET" | "OTHER"
    public double currentBalance;   // Current balance or current outstanding for credit card
    public double openingBalance;   // Initial balance upon account creation
    public double creditLimit;      // Credit limit (for CREDIT_CARD type)
    public String statementDate;    // e.g. "15th" (for credit cards)
    public String dueDate;          // e.g. "05th" (for credit cards / loans)
    public double minimumDue;       // Minimum due (for credit cards)
    public String iconEmoji;        // e.g. "🏦", "💵", "⚡", "💳", "💰"
    public String colorHex;         // e.g. "#10B981", "#3B82F6", "#F59E0B"
    public String accountNumber;    // Suffix e.g. "4406"
    public boolean isActive;        // True if account is active
    public long createdAt;          // Epoch ms
    public long updatedAt;          // Epoch ms

    public AccountEntity() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.isActive = true;
        this.type = "BANK";
        this.iconEmoji = "🏦";
        this.colorHex = "#10B981";
    }

    @androidx.room.Ignore
    public AccountEntity(String name, String type, double currentBalance, String iconEmoji, String colorHex) {
        this();
        this.name = name;
        this.type = (type != null && !type.isEmpty()) ? type : "BANK";
        this.currentBalance = currentBalance;
        this.openingBalance = currentBalance;
        this.iconEmoji = (iconEmoji != null && !iconEmoji.isEmpty()) ? iconEmoji : getDefaultEmoji(this.type);
        this.colorHex = (colorHex != null && !colorHex.isEmpty()) ? colorHex : "#10B981";
    }

    public static String getDefaultEmoji(String type) {
        if (type == null) return "🏦";
        switch (type.toUpperCase()) {
            case "CASH": return "💵";
            case "CREDIT_CARD": return "💳";
            case "UPI": return "⚡";
            case "SAVINGS": return "💰";
            case "WALLET": return "👛";
            default: return "🏦";
        }
    }

    public double getAvailableCredit() {
        if (!"CREDIT_CARD".equalsIgnoreCase(type)) return 0.0;
        return Math.max(0.0, creditLimit - currentBalance);
    }
}
