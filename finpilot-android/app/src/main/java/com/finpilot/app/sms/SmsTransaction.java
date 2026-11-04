package com.finpilot.app.sms;

/**
 * Value object representing a financial transaction parsed from an SMS.
 * Contains only structured data — never the raw SMS body.
 */
public class SmsTransaction {

    private String type;          // "income" or "expense"
    private String title;         // Merchant/payee name
    private double amount;        // Positive amount
    private String category;      // Classified category
    private String date;          // ISO date yyyy-MM-dd
    private String sourceReference; // Fingerprint / txn reference for dedup
    private int confidence;       // 0–100 deterministic confidence score

    // Classification & Evidence (v5)
    private String eventType = "EXPENSE";
    private String paymentStatus = "COMPLETED";
    private int financialEvidenceScore = 80;

    // ---- Getters ----

    public String getType() { return type; }
    public String getTitle() { return title; }
    public double getAmount() { return amount; }
    public String getCategory() { return category; }
    public String getDate() { return date; }
    public String getSourceReference() { return sourceReference; }
    public int getConfidence() { return confidence; }
    public String getEventType() { return eventType; }
    public String getPaymentStatus() { return paymentStatus; }
    public int getFinancialEvidenceScore() { return financialEvidenceScore; }

    // ---- Setters ----

    public void setType(String type) { this.type = type; }
    public void setTitle(String title) { this.title = title; }
    public void setAmount(double amount) { this.amount = amount; }
    public void setCategory(String category) { this.category = category; }
    public void setDate(String date) { this.date = date; }
    public void setSourceReference(String sourceReference) { this.sourceReference = sourceReference; }
    public void setConfidence(int confidence) { this.confidence = confidence; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public void setFinancialEvidenceScore(int score) { this.financialEvidenceScore = score; }

    @Override
    public String toString() {
        return "SmsTransaction{" +
                "type='" + type + '\'' +
                ", eventType='" + eventType + '\'' +
                ", title='" + title + '\'' +
                ", amount=" + amount +
                ", category='" + category + '\'' +
                ", date='" + date + '\'' +
                ", confidence=" + confidence +
                '}';
    }
}
