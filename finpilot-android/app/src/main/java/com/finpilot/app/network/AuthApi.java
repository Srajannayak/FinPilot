package com.finpilot.app.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** Retrofit interface for authentication endpoints. */
public interface AuthApi {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);
}
