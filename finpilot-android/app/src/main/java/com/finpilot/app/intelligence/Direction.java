package com.finpilot.app.intelligence;

/**
 * Explicit financial direction for transactions.
 * Direction MUST be determined before any transaction is classified or created.
 */
public enum Direction {
    OUTFLOW("expense"),
    INFLOW("income"),
    NONE("none");

    private final String ledgerType;

    Direction(String ledgerType) {
        this.ledgerType = ledgerType;
    }

    public String getLedgerType() {
        return ledgerType;
    }

    public static Direction fromLedgerType(String type) {
        if (type == null) return NONE;
        if ("income".equalsIgnoreCase(type)) return INFLOW;
        if ("expense".equalsIgnoreCase(type)) return OUTFLOW;
        return NONE;
    }
}
