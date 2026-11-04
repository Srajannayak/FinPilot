package com.finpilot.app.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity for locally persisted transactions.
 * Supports multi-dimensional semantic categorization:
 * - WHO: Counterparty Name & Type (PERSON, MERCHANT, BANK, UTILITY_PROVIDER, etc.)
 * - WHAT: Category & Subcategory
 * - WHY: Transaction Intent (PURCHASE, PERSONAL_TRANSFER, REIMBURSEMENT, SALARY, etc.)
 *
 * Counterparty is strictly decoupled from Category to prevent person-stereotyping.
 * Raw SMS/Notification texts are NEVER stored here.
 */
@Entity(tableName = "transactions")
public class TransactionEntity {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String type;            // "income" or "expense"
    public String title;           // Merchant/payee name
    public double amount;          // Transaction amount
    public String category;        // Classified category (e.g. "Food & Dining", "Shopping", "Other")
    public String date;            // yyyy-MM-dd
    public String source;          // "sms", "manual", "upi_notification", "sms_and_upi"
    public String sourceReference; // Dedup fingerprint or txn ref
    public int    confidence;      // Overall confidence score (0–100)
    public String status;          // PENDING | SYNCED | FAILED
    public String remoteId;        // MongoDB _id after sync (nullable)
    public long   createdAt;       // Local creation timestamp (epoch ms)

    // Multi-source detection metadata (v2)
    public String detectionSource; // "SMS" | "UPI_NOTIFICATION" | "SMS_AND_UPI" | "MANUAL"
    public String sourcePackage;   // e.g. "com.google.android.apps.nbu.paisa.user"
    public String appDisplayName;  // e.g. "Google Pay", "PhonePe", "HDFC Bank"

    // Semantic Dimensions (v3)
    public String counterpartyName;        // e.g. "Rahul Kumar", "Swiggy"
    public String counterpartyType;        // "MERCHANT" | "PERSON" | "BANK" | "UTILITY_PROVIDER" | "SUBSCRIPTION_SERVICE" | "GOVERNMENT" | "EMPLOYER" | "UNKNOWN"
    public String transactionIntent;       // "PURCHASE" | "PERSONAL_TRANSFER" | "REIMBURSEMENT" | "BILL_PAYMENT" | "SUBSCRIPTION" | "SALARY" | "GIFT" | "LOAN" | "LOAN_REPAYMENT" | "REFUND" | "CASH_WITHDRAWAL" | "CASH_DEPOSIT" | "INVESTMENT" | "SAVINGS" | "FEE" | "OTHER"
    public String subcategory;             // e.g. "Restaurant", "Groceries", "UPI Split"
    public int    categoryConfidence;      // 0–100
    public int    intentConfidence;        // 0–100
    public int    counterpartyConfidence;  // 0–100
    public String classificationSource;    // "SYSTEM_RULE" | "USER_CONFIRMED" | "CONTEXTUAL_SUGGESTION" | "DEFAULT"
    public boolean userConfirmed;          // True if user explicitly edited or verified
    public boolean needsReview;            // True if uncertain and flagged for user assistance
    public boolean isReimbursement;        // True if transaction is a split/reimbursement
    public Long    relatedTransactionId;   // Optional ID linking to original split expense or refund
    public String  notes;                  // User-provided notes or split context

    // Classification & Evidence Hardening (v5)
    public String  eventType;              // "EXPENSE" | "INCOME" | "REFUND" | "REVERSAL" | "TRANSFER" | "RECHARGE" | "BILL_PAYMENT" | "CASH_WITHDRAWAL" | "SAVINGS_CONTRIBUTION" | "RD_CONTRIBUTION" | "SIP_CONTRIBUTION" | "INVESTMENT_CONTRIBUTION" | "INTERNAL_TRANSFER"
    public String  paymentStatus;          // "COMPLETED" | "PENDING" | "FAILED" | "DECLINED" | "CANCELLED" | "REVERSED" | "REFUNDED"
    public int     financialEvidenceScore; // 0–100 confidence score
    public Long    savingsPlanId;          // Optional link to SavingsPlanEntity.id
    public Long    accountId;              // Originating AccountEntity.id (e.g. Bank, Cash, Credit Card)
    public Long    toAccountId;            // Destination AccountEntity.id (for TRANSFER events)

    public TransactionEntity() {
        this.createdAt              = System.currentTimeMillis();
        this.status                 = "PENDING";
        this.detectionSource        = "SMS";
        this.source                 = "sms";
        this.counterpartyType       = "UNKNOWN";
        this.transactionIntent      = "OTHER";
        this.categoryConfidence     = 50;
        this.intentConfidence       = 50;
        this.counterpartyConfidence = 50;
        this.classificationSource   = "DEFAULT";
        this.userConfirmed          = false;
        this.needsReview            = false;
        this.isReimbursement        = false;
        this.eventType              = "EXPENSE";
        this.paymentStatus          = "COMPLETED";
        this.financialEvidenceScore = 80;
    }
}
