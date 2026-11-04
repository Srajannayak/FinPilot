package com.finpilot.app.database;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity storing persistent counterparty profile classifications (PERSON vs MERCHANT vs BANK etc.).
 * Guarantees that personal names remain classified as PERSON and are never converted into category mappings.
 */
@Entity(tableName = "counterparty_profiles")
public class CounterpartyProfileEntity {

    @PrimaryKey
    @NonNull
    public String counterpartyKey;     // Normalized lowercase lookup key (e.g. "rahul kumar")

    public String displayName;         // Preferred display name (e.g. "Rahul Kumar")
    public String counterpartyType;    // "PERSON" | "MERCHANT" | "BANK" | "UTILITY_PROVIDER" | "EMPLOYER" | "UNKNOWN"
    public int    confidence;          // 0–100
    public long   updatedAt;           // Timestamp of last update
    public String notes;               // Optional counterparty notes

    public CounterpartyProfileEntity(@NonNull String counterpartyKey, String displayName, String counterpartyType, int confidence, long updatedAt) {
        this.counterpartyKey  = counterpartyKey;
        this.displayName      = displayName;
        this.counterpartyType = counterpartyType != null ? counterpartyType : "UNKNOWN";
        this.confidence       = confidence;
        this.updatedAt        = updatedAt;
    }
}
