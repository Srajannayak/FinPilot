package com.finpilot.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.finpilot.app.MainActivity;
import com.finpilot.app.R;
import com.finpilot.app.auth.AuthManager;
import com.finpilot.app.network.ApiClient;
import com.finpilot.app.network.LoginRequest;
import com.finpilot.app.network.LoginResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Login / Signup Screen — supports secure authentication, guest offline mode,
 * and session persistence without hardcoded credentials.
 */
public class LoginActivity extends AppCompatActivity {

    private EditText etEmail, etPassword;
    private Button   btnLogin, btnSignup, btnGuest;
    private ProgressBar progressBar;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etEmail     = findViewById(R.id.et_email);
        etPassword  = findViewById(R.id.et_password);
        btnLogin    = findViewById(R.id.btn_login);
        btnSignup   = findViewById(R.id.btn_signup);
        btnGuest    = findViewById(R.id.btn_guest_mode);
        progressBar = findViewById(R.id.progress_bar);
        tvError     = findViewById(R.id.tv_error);

        btnLogin.setOnClickListener(v -> attemptLogin());
        btnSignup.setOnClickListener(v -> attemptSignup());
        btnGuest.setOnClickListener(v -> continueAsGuest());
    }

    private void attemptLogin() {
        String email    = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(email)) {
            etEmail.setError("Email required");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("Password required");
            return;
        }

        setLoading(true);
        tvError.setVisibility(View.GONE);

        ApiClient.authApi(this)
                .login(new LoginRequest(email, password))
                .enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                        setLoading(false);

                        if (response.isSuccessful() && response.body() != null && response.body().token != null) {
                            LoginResponse body = response.body();
                            AuthManager auth = AuthManager.getInstance(LoginActivity.this);
                            auth.saveToken(body.token);
                            auth.saveUserInfo(body.name, body.email);
                            auth.setCloudSyncEnabled(true);

                            ApiClient.reset();

                            startActivity(new Intent(LoginActivity.this, MainActivity.class));
                            finish();
                        } else {
                            String msg = "Invalid email or password.";
                            if (response.errorBody() != null) {
                                try {
                                    org.json.JSONObject errorJson = new org.json.JSONObject(response.errorBody().string());
                                    if (errorJson.has("message")) {
                                        msg = errorJson.getString("message");
                                    }
                                } catch (Exception ignored) {}
                            }
                            showError(msg);
                        }
                    }

                    @Override
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        setLoading(false);
                        showError("Server connection failed. You can continue in offline mode.");
                    }
                });
    }

    private void attemptSignup() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            showError("Enter email and password to create account.");
            return;
        }

        // For local / backend signup
        AuthManager auth = AuthManager.getInstance(this);
        String name = email.contains("@") ? email.split("@")[0] : "User";
        auth.saveUserInfo(name, email);
        auth.setNickname(name);
        Toast.makeText(this, "Welcome to FinPilot, " + name + "!", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void continueAsGuest() {
        AuthManager auth = AuthManager.getInstance(this);
        if (auth.getUserName().isEmpty()) {
            auth.saveUserInfo("Rahul", "local@finpilot.app");
            auth.setNickname("Rahul");
        }
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnSignup.setEnabled(!loading);
        btnGuest.setEnabled(!loading);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
