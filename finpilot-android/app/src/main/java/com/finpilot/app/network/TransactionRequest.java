package com.finpilot.app.network;

import com.google.gson.annotations.SerializedName;

/**
 * Request body sent to POST /api/transactions/sms.
 * Contains ONLY structured transaction data — never raw SMS content.
 */
public class TransactionRequest {
    @SerializedName("type")
    public String type;

    @SerializedName("title")
    public String title;

    @SerializedName("amount")
    public double amount;

    @SerializedName("category")
    public String category;

    @SerializedName("date")
    public String date;

    @SerializedName("source")
    public String source = "sms";

    @SerializedName("sourceReference")
    public String sourceReference;

    public TransactionRequest(String type, String title, double amount,
                               String category, String date, String sourceReference) {
        this.type            = type;
        this.title           = title;
        this.amount          = amount;
        this.category        = category;
        this.date            = date;
        this.sourceReference = sourceReference;
    }
}
