package com.finpilot.app.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

/** Retrofit interface for transaction endpoints. */
public interface TransactionApi {

    /**
     * POST /api/transactions/sms
     * Creates a transaction from a parsed SMS. Requires JWT (added by interceptor).
     * Only structured data is sent — never raw SMS body.
     */
    @POST("transactions/sms")
    Call<TransactionResponse> createSmsTransaction(@Body TransactionRequest request);
}
