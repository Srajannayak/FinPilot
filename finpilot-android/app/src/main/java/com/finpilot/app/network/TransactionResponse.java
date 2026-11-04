package com.finpilot.app.network;

import com.google.gson.annotations.SerializedName;

public class TransactionResponse {
    @SerializedName("_id")
    public String id;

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
    public String source;

    @SerializedName("sourceReference")
    public String sourceReference;

    @SerializedName("message")
    public String message; // Error or duplicate message
}
