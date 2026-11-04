package com.finpilot.app.network;

import com.finpilot.app.BuildConfig;
import com.finpilot.app.auth.AuthManager;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Singleton Retrofit/OkHttp client.
 *
 * API_BASE_URL comes from BuildConfig — set in app/build.gradle.
 * Default: http://10.0.2.2:5000/api/ (Android emulator → localhost)
 * Override for physical device: http://<your-machine-ip>:5000/api/
 * Override for production: https://<your-domain>/api/
 *
 * Security: JWT is attached by the auth interceptor from AuthManager.
 * Tokens are never logged in production. Raw SMS data is never transmitted.
 */
public class ApiClient {

    private static Retrofit retrofit;

    public static Retrofit getInstance(android.content.Context context) {
        if (retrofit == null) {
            retrofit = buildRetrofit(context);
        }
        return retrofit;
    }

    /** Rebuild client (e.g. after login to pick up new token). */
    public static void reset() {
        retrofit = null;
    }

    private static Retrofit buildRetrofit(android.content.Context context) {
        // Auth interceptor — attaches Bearer token to every request
        Interceptor authInterceptor = chain -> {
            Request original = chain.request();
            AuthManager auth = AuthManager.getInstance(context);
            String token = auth.getToken();

            Request.Builder builder = original.newBuilder()
                    .header("Content-Type", "application/json");

            if (token != null && !token.isEmpty()) {
                builder.header("Authorization", "Bearer " + token);
            }

            return chain.proceed(builder.build());
        };

        // Logging — only in debug builds; never log tokens or SMS content
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG
                ? HttpLoggingInterceptor.Level.BASIC
                : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .build();

        return new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
    }

    public static TransactionApi transactionApi(android.content.Context context) {
        return getInstance(context).create(TransactionApi.class);
    }

    public static AuthApi authApi(android.content.Context context) {
        return getInstance(context).create(AuthApi.class);
    }
}
