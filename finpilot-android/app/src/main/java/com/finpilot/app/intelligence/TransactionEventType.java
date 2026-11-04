package com.finpilot.app.intelligence;

/**
 * Universal classification of transaction events captured from notifications, SMS, or manual entry.
 *
 * Strict separation:
 * - Real Financial Outflows (EXPENSE, BILL_PAYMENT, RECHARGE, CASH_WITHDRAWAL)
 * - Financial Inflows (INCOME, REFUND, REVERSAL)
 * - Capital Allocations / Commitments (SAVINGS_CONTRIBUTION, RD_CONTRIBUTION, SIP_CONTRIBUTION, INVESTMENT_CONTRIBUTION, SAVINGS_TRANSFER, INTERNAL_TRANSFER)
 * - Non-Transaction Events (AUTOPAY_MANDATE, AUTOPAY_SCHEDULED, PROMOTION, OFFER, REMINDER, OTP, SECURITY_ALERT, PAYMENT_REQUEST, UNKNOWN)
 */
public enum TransactionEventType {
    EXPENSE,
    INCOME,
    REFUND,
    REVERSAL,
    SAVINGS_CONTRIBUTION,
    RD_CONTRIBUTION,
    SIP_CONTRIBUTION,
    INVESTMENT_CONTRIBUTION,
    SAVINGS_TRANSFER,
    INTERNAL_TRANSFER,
    AUTOPAY_MANDATE,
    AUTOPAY_SCHEDULED,
    AUTOPAY_APPROVED,
    AUTOPAY_CANCELLED,
    AUTOPAY_FAILED,
    TRANSFER,
    CASH_WITHDRAWAL,
    BILL_PAYMENT,
    RECHARGE,
    PROMOTION,
    OFFER,
    REMINDER,
    OTP,
    SECURITY_ALERT,
    PAYMENT_REQUEST,
    UNKNOWN;

    /**
     * Returns true if this event represents an actual movement of money that should create
     * or update a ledger transaction entity.
     */
    public boolean isFinancialMovement() {
        switch (this) {
            case EXPENSE:
            case INCOME:
            case REFUND:
            case REVERSAL:
            case SAVINGS_CONTRIBUTION:
            case RD_CONTRIBUTION:
            case SIP_CONTRIBUTION:
            case INVESTMENT_CONTRIBUTION:
            case SAVINGS_TRANSFER:
            case INTERNAL_TRANSFER:
            case TRANSFER:
            case CASH_WITHDRAWAL:
            case BILL_PAYMENT:
            case RECHARGE:
                return true;
            default:
                return false;
        }
    }

    /**
     * Returns true if this event represents capital allocation into savings, investments, or own accounts
     * rather than consumption spending.
     */
    public boolean isSavingsOrInvestment() {
        switch (this) {
            case SAVINGS_CONTRIBUTION:
            case RD_CONTRIBUTION:
            case SIP_CONTRIBUTION:
            case INVESTMENT_CONTRIBUTION:
            case SAVINGS_TRANSFER:
            case INTERNAL_TRANSFER:
                return true;
            default:
                return false;
        }
    }

    /**
     * Returns true if this event is genuine consumption spending.
     */
    public boolean isPureExpense() {
        switch (this) {
            case EXPENSE:
            case BILL_PAYMENT:
            case RECHARGE:
            case CASH_WITHDRAWAL:
                return true;
            default:
                return false;
        }
    }

    /**
     * Returns true if this event is promotional, informational, a mandate setup, or request
     * and MUST NOT create a completed transaction record.
     */
    public boolean isNonTransactionEvent() {
        return !isFinancialMovement();
    }

    public static TransactionEventType fromString(String name) {
        if (name == null || name.trim().isEmpty()) return UNKNOWN;
        try {
            return TransactionEventType.valueOf(name.trim().toUpperCase());
        } catch (Exception e) {
            return UNKNOWN;
        }
    }
}
