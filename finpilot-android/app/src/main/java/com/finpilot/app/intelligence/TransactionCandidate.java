package com.finpilot.app.intelligence;

/**
 * Universal normalized transaction candidate model for all ingestion sources:
 * - SMS (Bank transactional SMS)
 * - UPI_NOTIFICATION (Google Pay, PhonePe, Paytm, BHIM, etc.)
 * - MANUAL (User entered)
 *
 * Holds multi-dimensional semantic categorization attributes:
 * - WHO: Counterparty & Type (PERSON, MERCHANT, BANK, etc.)
 * - WHAT: Category & Subcategory
 * - WHY: Transaction Intent (PURCHASE, PERSONAL_TRANSFER, REIMBURSEMENT, SALARY, etc.)
 *
 * Designed with privacy in mind:
 * Holds only extracted structured transaction attributes — NEVER raw message bodies,
 * OTPs, full phone numbers, or account credentials.
 */
public class TransactionCandidate {

    public static final String SOURCE_SMS              = "SMS";
    public static final String SOURCE_UPI_NOTIFICATION = "UPI_NOTIFICATION";
    public static final String SOURCE_SMS_AND_UPI      = "SMS_AND_UPI";
    public static final String SOURCE_MANUAL           = "MANUAL";

    public static final String STATUS_SUCCESS   = "SUCCESS";
    public static final String STATUS_PENDING   = "PENDING";
    public static final String STATUS_FAILED    = "FAILED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    public enum IdentityQuality {
        HIGH,   // Named person (e.g. "Trisha R Prabhu") or verified canonical merchant
        MEDIUM, // Bank-provided named merchant or extracted VPA
        LOW     // Generic fallback: "Bank Transaction", "UPI Transaction", boilerplate text
    }

    private String source;                 // SMS | UPI_NOTIFICATION | SMS_AND_UPI | MANUAL
    private String sourcePackage;          // e.g. com.google.android.apps.nbu.paisa.user
    private String appDisplayName;         // e.g. "Google Pay", "PhonePe", "HDFC Bank"
    private String sourceNotificationKey;  // Android notification key for update deduplication
    private String type;                   // "income" or "expense"
    private double amount;                 // Transaction amount
    private String rawMerchant;            // Original raw merchant string
    private String normalizedMerchant;     // Canonical merchant name
    private String category;               // Classified spending/income category
    private long timestamp;                // Epoch timestamp in milliseconds
    private String date;                   // ISO date string yyyy-MM-dd
    private String reference;              // UPI Ref / UTR / Txn ID
    private int confidence;                // 0–100 confidence score
    private String status;                 // SUCCESS | PENDING | FAILED | CANCELLED
    private String fingerprint;            // Unique deterministic fingerprint
    private IdentityQuality identityQuality = IdentityQuality.LOW;

    // Semantic Dimensions (v3)
    private String counterpartyName;
    private String counterpartyType = "UNKNOWN";      // MERCHANT | PERSON | BANK | UTILITY_PROVIDER | SUBSCRIPTION_SERVICE | GOVERNMENT | EMPLOYER | UNKNOWN
    private String transactionIntent = "OTHER";       // PURCHASE | PERSONAL_TRANSFER | REIMBURSEMENT | BILL_PAYMENT | SUBSCRIPTION | SALARY | GIFT | LOAN | LOAN_REPAYMENT | REFUND | CASH_WITHDRAWAL | CASH_DEPOSIT | INVESTMENT | SAVINGS | FEE | OTHER
    private String subcategory;
    private int categoryConfidence = 50;
    private int intentConfidence = 50;
    private int counterpartyConfidence = 50;
    private String classificationSource = "DEFAULT";
    private boolean userConfirmed = false;
    private boolean needsReview = false;
    private boolean isReimbursement = false;
    private Long relatedTransactionId;
    private String notes;

    // Hardening & Classification (v5)
    private String eventType = "EXPENSE";
    private String paymentStatus = "COMPLETED";
    private int financialEvidenceScore = 80;
    private Direction direction = Direction.OUTFLOW;

    public TransactionCandidate() {
        this.timestamp = System.currentTimeMillis();
        this.status = STATUS_SUCCESS;
        this.confidence = 80;
        this.identityQuality = IdentityQuality.LOW;
        this.eventType = "EXPENSE";
        this.paymentStatus = "COMPLETED";
        this.financialEvidenceScore = 80;
        this.direction = Direction.OUTFLOW;
    }

    public IdentityQuality getIdentityQuality() { return identityQuality; }
    public void setIdentityQuality(IdentityQuality identityQuality) { this.identityQuality = identityQuality; }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSourcePackage() { return sourcePackage; }
    public void setSourcePackage(String sourcePackage) { this.sourcePackage = sourcePackage; }

    public String getAppDisplayName() { return appDisplayName; }
    public void setAppDisplayName(String appDisplayName) { this.appDisplayName = appDisplayName; }

    public String getSourceNotificationKey() { return sourceNotificationKey; }
    public void setSourceNotificationKey(String key) { this.sourceNotificationKey = key; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getRawMerchant() { return rawMerchant; }
    public void setRawMerchant(String rawMerchant) { this.rawMerchant = rawMerchant; }

    public String getNormalizedMerchant() { return normalizedMerchant; }
    public void setNormalizedMerchant(String normalizedMerchant) { this.normalizedMerchant = normalizedMerchant; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public int getConfidence() { return confidence; }
    public void setConfidence(int confidence) { this.confidence = confidence; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getFingerprint() { return fingerprint; }
    public void setFingerprint(String fingerprint) { this.fingerprint = fingerprint; }

    public String getCounterpartyName() { return counterpartyName; }
    public void setCounterpartyName(String counterpartyName) { this.counterpartyName = counterpartyName; }

    public String getCounterpartyType() { return counterpartyType; }
    public void setCounterpartyType(String counterpartyType) { this.counterpartyType = counterpartyType; }

    public String getTransactionIntent() { return transactionIntent; }
    public void setTransactionIntent(String transactionIntent) { this.transactionIntent = transactionIntent; }

    public String getSubcategory() { return subcategory; }
    public void setSubcategory(String subcategory) { this.subcategory = subcategory; }

    public int getCategoryConfidence() { return categoryConfidence; }
    public void setCategoryConfidence(int categoryConfidence) { this.categoryConfidence = categoryConfidence; }

    public int getIntentConfidence() { return intentConfidence; }
    public void setIntentConfidence(int intentConfidence) { this.intentConfidence = intentConfidence; }

    public int getCounterpartyConfidence() { return counterpartyConfidence; }
    public void setCounterpartyConfidence(int counterpartyConfidence) { this.counterpartyConfidence = counterpartyConfidence; }

    public String getClassificationSource() { return classificationSource; }
    public void setClassificationSource(String classificationSource) { this.classificationSource = classificationSource; }

    public boolean isUserConfirmed() { return userConfirmed; }
    public void setUserConfirmed(boolean userConfirmed) { this.userConfirmed = userConfirmed; }

    public boolean isNeedsReview() { return needsReview; }
    public void setNeedsReview(boolean needsReview) { this.needsReview = needsReview; }

    public boolean isReimbursement() { return isReimbursement; }
    public void setReimbursement(boolean reimbursement) { isReimbursement = reimbursement; }

    public Long getRelatedTransactionId() { return relatedTransactionId; }
    public void setRelatedTransactionId(Long relatedTransactionId) { this.relatedTransactionId = relatedTransactionId; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public int getFinancialEvidenceScore() { return financialEvidenceScore; }
    public void setFinancialEvidenceScore(int financialEvidenceScore) { this.financialEvidenceScore = financialEvidenceScore; }

    public Direction getDirection() { return direction; }
    public void setDirection(Direction direction) { this.direction = direction; }

    @Override
    public String toString() {
        return "TransactionCandidate{" +
                "source='" + source + '\'' +
                ", app='" + appDisplayName + '\'' +
                ", type='" + type + '\'' +
                ", amount=" + amount +
                ", counterparty='" + counterpartyName + '\'' +
                ", counterpartyType='" + counterpartyType + '\'' +
                ", intent='" + transactionIntent + '\'' +
                ", category='" + category + '\'' +
                ", date='" + date + '\'' +
                ", ref='" + reference + '\'' +
                ", needsReview=" + needsReview +
                '}';
    }
}
