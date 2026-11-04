package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity for "Money Out There" tracking:
 * - "LENT" (Money owed to me / recoverable reimbursements)
 * - "OWED" (Money I owe to others)
 *
 * Money lent is an asset / pending reimbursement, NOT an ordinary expense.
 */
@Entity(tableName = "debt_tracker")
public class DebtTrackerEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String type;             // "LENT" (Owed to me) | "OWED" (I owe)
    public String personName;       // e.g. "Rahul", "Anu", "Vivek"
    public double originalAmount;   // Original amount when recorded
    public double amount;           // Remaining outstanding amount in INR
    public double paidAmount;       // Accumulated amount repaid so far
    public Long linkedTransactionId;// ID of the incoming transaction that settled/partially settled this
    public String purpose;          // e.g. "Dinner Split", "Travel Booking", "Movie Tickets", "Rent"
    public String dateGiven;        // yyyy-MM-dd
    public String dueDate;          // yyyy-MM-dd (Optional expected return date)
    public String notes;            // Optional user note
    public String status;           // "PENDING" | "PARTIALLY_PAID" | "SETTLED" | "CANCELLED"
    public long settledAt;          // Epoch timestamp when repaid/settled
    public long createdAt;          // Epoch timestamp when created

    public DebtTrackerEntity() {
        this.createdAt = System.currentTimeMillis();
        this.status = "PENDING";
        this.type = "LENT";
        this.originalAmount = 0.0;
        this.paidAmount = 0.0;
    }

    @androidx.room.Ignore
    public DebtTrackerEntity(String type, String personName, double amount, String purpose, String dateGiven, String dueDate, String notes) {
        this();
        this.type = type;
        this.personName = personName;
        this.originalAmount = amount;
        this.amount = amount;
        this.purpose = purpose;
        this.dateGiven = dateGiven;
        this.dueDate = dueDate;
        this.notes = notes;
    }

    public boolean isPartiallyPaid() {
        return "PARTIALLY_PAID".equalsIgnoreCase(status) || (paidAmount > 0 && amount > 0);
    }

    public boolean isSettled() {
        return "SETTLED".equalsIgnoreCase(status) || amount <= 0.001;
    }
}
