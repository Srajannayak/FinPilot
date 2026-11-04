package com.finpilot.app.network;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("_id")
    public String id;

    @SerializedName("name")
    public String name;

    @SerializedName("email")
    public String email;

    @SerializedName("currency")
    public String currency;

    @SerializedName("token")
    public String token;

    @SerializedName("message")
    public String message; // Error message if present
}
