package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Room entity representing Scheduled Payments & Reminders (Rent, EMIs, Bills, Insurance, etc.).
 * Invariant: Schedules do NOT create completed ledger expenses until actual movement occurs.
 */
@Entity(tableName = "scheduled_payments")
public class ScheduledPaymentEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;             // e.g. "Apartment Rent", "Car Loan EMI", "Electricity Bill"
    public double amount;           // Periodic payment amount
    public String category;         // e.g. "Housing", "EMI", "Bills", "Insurance", "Education"
    public Long accountId;          // Optional link to AccountEntity.id
    public String frequency;        // "ONE_TIME" | "DAILY" | "WEEKLY" | "MONTHLY" | "QUARTERLY" | "HALF_YEARLY" | "YEARLY" | "CUSTOM"
    public String startDate;        // yyyy-MM-dd
    public String nextDueDate;      // yyyy-MM-dd
    public String endDate;          // Optional end date yyyy-MM-dd
    public int reminderDaysBefore;  // e.g. 1, 3, 5 days
    public String notes;            // User notes
    public boolean isActive;        // Active vs Paused
    public String lastPaidDate;     // yyyy-MM-dd
    public long createdAt;          // Epoch ms
    public long updatedAt;          // Epoch ms

    public ScheduledPaymentEntity() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.isActive = true;
        this.frequency = "MONTHLY";
        this.category = "Bills";
        this.reminderDaysBefore = 1;
    }

    @androidx.room.Ignore
    public ScheduledPaymentEntity(String name, double amount, String category, Long accountId,
                                  String frequency, String nextDueDate, int reminderDaysBefore, String notes) {
        this();
        this.name = name;
        this.amount = amount;
        this.category = (category != null && !category.isEmpty()) ? category : "Bills";
        this.accountId = accountId;
        this.frequency = (frequency != null && !frequency.isEmpty()) ? frequency : "MONTHLY";
        this.nextDueDate = nextDueDate;
        this.reminderDaysBefore = reminderDaysBefore;
        this.notes = notes;
    }

    public String calculateNextDueDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
        Calendar cal = Calendar.getInstance();
        try {
            if (nextDueDate != null && !nextDueDate.isEmpty()) {
                cal.setTime(sdf.parse(nextDueDate));
            }
        } catch (Exception ignored) {}

        String freq = frequency != null ? frequency.toUpperCase(Locale.ROOT) : "MONTHLY";
        switch (freq) {
            case "DAILY":
                cal.add(Calendar.DAY_OF_YEAR, 1);
                break;
            case "WEEKLY":
                cal.add(Calendar.WEEK_OF_YEAR, 1);
                break;
            case "QUARTERLY":
                cal.add(Calendar.MONTH, 3);
                break;
            case "HALF_YEARLY":
                cal.add(Calendar.MONTH, 6);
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

    public boolean isDueSoon(int daysThreshold) {
        if (!isActive || nextDueDate == null || nextDueDate.isEmpty()) return false;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH);
            Date due = sdf.parse(nextDueDate);
            Date now = new Date();
            long diffMs = due.getTime() - now.getTime();
            long diffDays = diffMs / (1000 * 60 * 60 * 24);
            return diffDays >= 0 && diffDays <= daysThreshold;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isOverdue() {
        if (!isActive || nextDueDate == null || nextDueDate.isEmpty()) return false;
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(new Date());
        return nextDueDate.compareTo(today) < 0;
    }
}
