package com.finpilot.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity storing offline merchant-to-category learning preferences
 * derived from explicit user corrections and edits.
 */
@Entity(tableName = "merchant_learning")
public class MerchantLearningEntity {

    @PrimaryKey
    @NonNull
    public String merchantKey;     // Normalized lowercase merchant lookup key

    public String preferredName;   // User-preferred title/name
    public String category;        // Learned category (e.g. "Food & Dining")
    public int    confidence;      // Confidence score (e.g. 100)
    public long   updatedAt;       // Last updated timestamp

    public MerchantLearningEntity(@NonNull String merchantKey, String preferredName, String category, int confidence, long updatedAt) {
        this.merchantKey   = merchantKey;
        this.preferredName = preferredName;
        this.category      = category;
        this.confidence    = confidence;
        this.updatedAt     = updatedAt;
    }
}
