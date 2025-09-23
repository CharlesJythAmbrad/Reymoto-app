package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final String API_URL = "https://reymoto.swuitapp.com/App/forgot.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.forget_pass);

        EditText emailInput = findViewById(R.id.emailEditText);
        Button resetButton = findViewById(R.id.resetPasswordButton);
        TextView backToLogin = findViewById(R.id.backButton); // ✅ updated type

        // ✅ Reset Password Button
        resetButton.setOnClickListener(v -> {
            String email = emailInput.getText().toString().trim();
            if (email.isEmpty()) {
                Toast.makeText(this, "Enter your email", Toast.LENGTH_SHORT).show();
                return;
            }
            sendForgotPasswordRequest(email);
        });

        // ✅ Back to Login
        backToLogin.setOnClickListener(v -> {
            // Go back to LoginActivity
            Intent intent = new Intent(ForgotPasswordActivity.this, LoginActivity.class);
            startActivity(intent);
            finish(); // Optional: close current activity
        });
    }

    private void sendForgotPasswordRequest(String email) {
        OkHttpClient client = new OkHttpClient();

        RequestBody formBody = new FormBody.Builder()
                .add("email", email)
                .build();

        Request request = new Request.Builder()
                .url(API_URL)
                .post(formBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ForgotPasswordActivity.this, "Network error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful()) {
                    runOnUiThread(() ->
                            Toast.makeText(ForgotPasswordActivity.this, "Server error", Toast.LENGTH_SHORT).show()
                    );
                    return;
                }

                try {
                    String resString = response.body().string();
                    JSONObject json = new JSONObject(resString);

                    boolean success = json.getBoolean("success");
                    String message = json.getString("message");

                    runOnUiThread(() -> {
                        if (success) {
                            // ✅ Show dialog when OTP sent
                            new AlertDialog.Builder(ForgotPasswordActivity.this)
                                    .setTitle("📩 OTP Sent")
                                    .setMessage("Your OTP has been sent to your email.\n\n" + message)
                                    .setCancelable(false)
                                    .setPositiveButton("OK", (dialog, which) -> {
                                        String token = json.optString("token", "");
                                        Intent intent = new Intent(ForgotPasswordActivity.this, ResetPasswordActivity.class);
                                        intent.putExtra("reset_token", token);
                                        startActivity(intent);
                                        finish();
                                    })
                                    .show();
                        } else {
                            // ❌ Show error as toast
                            Toast.makeText(ForgotPasswordActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Exception e) {
                    runOnUiThread(() ->
                            Toast.makeText(ForgotPasswordActivity.this, "Invalid response", Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }
}
