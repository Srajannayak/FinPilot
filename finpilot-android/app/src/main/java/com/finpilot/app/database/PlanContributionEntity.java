package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity for tracking individual contributions/allocations to a Savings Plan.
 * Links to both the SavingsPlanEntity and the originating TransactionEntity (if captured from bank/UPI).
 */
@Entity(tableName = "plan_contributions")
public class PlanContributionEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long planId;            // Foreign key linking to SavingsPlanEntity.id
    public Long transactionId;     // Nullable link to TransactionEntity.id
    public double amount;          // Amount allocated
    public String date;            // yyyy-MM-dd
    public String notes;           // Optional notes
    public long createdAt;         // Epoch ms

    public PlanContributionEntity() {
        this.createdAt = System.currentTimeMillis();
    }

    @androidx.room.Ignore
    public PlanContributionEntity(long planId, double amount, String date, String notes) {
        this();
        this.planId = planId;
        this.amount = amount;
        this.date = date;
        this.notes = notes;
    }

    @androidx.room.Ignore
    public PlanContributionEntity(long planId, Long transactionId, double amount, String date, String notes) {
        this(planId, amount, date, notes);
        this.transactionId = transactionId;
    }
}
