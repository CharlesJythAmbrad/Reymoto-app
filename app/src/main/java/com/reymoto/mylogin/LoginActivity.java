package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    EditText emailEditText, passwordEditText;
    Button signInButton, signUpLink;
    TextView forgotPasswordButton;
    ImageView ivTogglePassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.login);

        // Bind views
        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        ivTogglePassword = findViewById(R.id.iv_toggle_password);
        signInButton = findViewById(R.id.signInButton);
        signUpLink = findViewById(R.id.signUpLink);
        forgotPasswordButton = findViewById(R.id.forgotPasswordButton);

        // Set initial password input type
        passwordEditText.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);

        // Toggle password visibility
        ivTogglePassword.setOnClickListener(v -> {
            if ((passwordEditText.getInputType() &
                    android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) ==
                    android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD) {
                // Currently visible → mask it
                passwordEditText.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                        android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
                ivTogglePassword.setImageResource(R.drawable.ic_eye_closed);
            } else {
                // Currently masked → unmask it
                passwordEditText.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                        android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                ivTogglePassword.setImageResource(R.drawable.ic_eye_open);
            }
            passwordEditText.setSelection(passwordEditText.getText().length()); // cursor stays at end
        });

        // Handle login
        signInButton.setOnClickListener(v -> {
            String email = emailEditText.getText().toString().trim();
            String password = passwordEditText.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                showMessageDialog(false, "Please enter email and password");
            } else {
                loginUser(email, password);
            }
        });

        // Forgot Password
        forgotPasswordButton.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
        });

        // Sign Up
        signUpLink.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void loginUser(String email, String password) {
        String url = "https://reymoto.swuitapp.com/App/login_action.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    android.util.Log.d("VOLLEY_RESPONSE", "Response: " + response);

                    try {
                        JSONObject obj = new JSONObject(response);
                        boolean success = obj.optBoolean("success");
                        String message = obj.optString("message");

                        if (success) {
                            JSONObject user = obj.optJSONObject("user");
                            String userId    = (user != null) ? user.optString("id") : "";
                            String firstName = (user != null) ? user.optString("first_name") : "";
                            String lastName  = (user != null) ? user.optString("last_name") : "";

                            getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
                                    .edit()
                                    .putString("user_id", userId)
                                    .putString("first_name", firstName)
                                    .putString("last_name", lastName)
                                    .putString("email", email)
                                    .apply();

                            showMessageDialog(true, "Welcome back, " + firstName + "!");

                            new android.os.Handler().postDelayed(() -> {
                                Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                                startActivity(intent);
                                finish();
                            }, 1500);
                        } else {
                            showMessageDialog(false, message);
                        }

                    } catch (JSONException e) {
                        showMessageDialog(false, "Invalid JSON: " + response);
                        e.printStackTrace();
                    }
                },
                error -> {
                    error.printStackTrace();
                    String errorMessage = (error.getMessage() != null) ? error.getMessage() : error.toString();
                    showMessageDialog(false, "Connection error: " + errorMessage);
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("email", email);
                params.put("password", password);
                return params;
            }
        };

        Volley.newRequestQueue(this).add(stringRequest);
    }

    private void showMessageDialog(boolean success, String message) {
        new AlertDialog.Builder(this)
                .setTitle(success ? "Success" : "Error")
                .setMessage(message)
                .setIcon(success ? R.drawable.ic_success : R.drawable.ic_error)
                .show();
    }
}
