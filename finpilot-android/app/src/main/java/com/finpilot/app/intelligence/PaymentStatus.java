package com.finpilot.app.intelligence;

/**
 * Universal payment execution status.
 *
 * Invariant: Only COMPLETED financial events (or completed REFUNDED/REVERSED inflows)
 * normally enter the transaction ledger.
 * FAILED, DECLINED, PENDING, and REQUESTED must NEVER become completed expense records.
 */
public enum PaymentStatus {
    COMPLETED,
    PENDING,
    FAILED,
    DECLINED,
    CANCELLED,
    REVERSED,
    REFUNDED,
    REQUESTED,
    INFORMATIONAL;

    public boolean isCompleted() {
        return this == COMPLETED || this == REFUNDED || this == REVERSED;
    }

    public static PaymentStatus fromString(String name) {
        if (name == null || name.trim().isEmpty()) return INFORMATIONAL;
        try {
            return PaymentStatus.valueOf(name.trim().toUpperCase());
        } catch (Exception e) {
            return INFORMATIONAL;
        }
    }
}
