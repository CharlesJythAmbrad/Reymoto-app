package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;
import java.io.IOException;
import okhttp3.*;
import androidx.appcompat.app.AlertDialog;

public class ResetPasswordActivity extends AppCompatActivity {

    private EditText newPasswordEditText, confirmPasswordEditText, otpEditText;
    private Button submitResetButton, backToLoginButton;
    private ImageView eyeIconNewPassword, eyeIconConfirmPassword;

    private String resetToken; // passed from ForgotPasswordActivity

    private static final String RESET_API_URL = "https://reymoto.swuitapp.com/App/reset.php";

    // Track states
    private boolean isNewPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.reset);

        newPasswordEditText = findViewById(R.id.newPasswordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        otpEditText = findViewById(R.id.otpEditText);
        submitResetButton = findViewById(R.id.submitResetButton);
        backToLoginButton = findViewById(R.id.backToLoginButton);

        eyeIconNewPassword = findViewById(R.id.eyeIconNewPassword);
        eyeIconConfirmPassword = findViewById(R.id.eyeIconConfirmPassword);

        // ✅ Get token from intent
        resetToken = getIntent().getStringExtra("reset_token");

        submitResetButton.setOnClickListener(v -> resetPassword());
        backToLoginButton.setOnClickListener(v -> {
            startActivity(new Intent(ResetPasswordActivity.this, LoginActivity.class));
            finish();
        });

        // 🔒 Toggle new password visibility
        eyeIconNewPassword.setOnClickListener(v -> {
            if (isNewPasswordVisible) {
                newPasswordEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                eyeIconNewPassword.setImageResource(R.drawable.ic_eye_closed);
            } else {
                newPasswordEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                eyeIconNewPassword.setImageResource(R.drawable.ic_eye_open);
            }
            newPasswordEditText.setSelection(newPasswordEditText.getText().length());
            isNewPasswordVisible = !isNewPasswordVisible;
        });

        // 🔒 Toggle confirm password visibility
        eyeIconConfirmPassword.setOnClickListener(v -> {
            if (isConfirmPasswordVisible) {
                confirmPasswordEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                eyeIconConfirmPassword.setImageResource(R.drawable.ic_eye_closed);
            } else {
                confirmPasswordEditText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                eyeIconConfirmPassword.setImageResource(R.drawable.ic_eye_open);
            }
            confirmPasswordEditText.setSelection(confirmPasswordEditText.getText().length());
            isConfirmPasswordVisible = !isConfirmPasswordVisible;
        });
    }

    private void resetPassword() {
        String newPassword = newPasswordEditText.getText().toString().trim();
        String confirmPassword = confirmPasswordEditText.getText().toString().trim();
        String otp = otpEditText.getText().toString().trim();

        if (newPassword.isEmpty() || confirmPassword.isEmpty() || otp.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();

        RequestBody body = new FormBody.Builder()
                .add("token", resetToken)
                .add("new_password", newPassword)
                .add("confirm_password", confirmPassword)
                .add("otp", otp)
                .build();

        Request request = new Request.Builder()
                .url(RESET_API_URL)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                runOnUiThread(() ->
                        Toast.makeText(ResetPasswordActivity.this, "Network error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
            }

            @Override public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        JSONObject json = new JSONObject(response.body().string());
                        boolean success = json.getBoolean("success");
                        String message = json.getString("message");

                        runOnUiThread(() -> {
                            if (success) {
                                new AlertDialog.Builder(ResetPasswordActivity.this)
                                        .setTitle("✅ Success")
                                        .setMessage(message)
                                        .setPositiveButton("OK", (dialog, which) -> {
                                            Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
                                            startActivity(intent);
                                            finish();
                                        })
                                        .show();
                            } else {
                                new AlertDialog.Builder(ResetPasswordActivity.this)
                                        .setTitle("⚠️ Error")
                                        .setMessage(message)
                                        .setPositiveButton("Try Again", null)
                                        .show();
                            }
                        });

                    } catch (Exception e) {
                        runOnUiThread(() ->
                                Toast.makeText(ResetPasswordActivity.this, "Invalid server response", Toast.LENGTH_SHORT).show()
                        );
                    }
                }
            }
        });
    }
}
