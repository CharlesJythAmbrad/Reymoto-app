package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.Animation;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.AuthFailureError;
import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    EditText editFirstName, editLastName, editPhone, editEmail, editPassword;
    Button signUpButton, loginLink, forgotPasswordButton;
    CheckBox termsCheckBox;
    TextView termsLink;
    private static final String TAG = "RegisterActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Bind views
        editFirstName = findViewById(R.id.editFirstName);
        editLastName  = findViewById(R.id.editLastName);
        editPhone     = findViewById(R.id.editPhone);
        editEmail     = findViewById(R.id.editEmail);
        editPassword  = findViewById(R.id.editPassword);
        signUpButton  = findViewById(R.id.signUpLink);
        loginLink     = findViewById(R.id.login);
        forgotPasswordButton = findViewById(R.id.forgotPasswordButton);
        termsCheckBox = findViewById(R.id.termsCheckBox);
        termsLink = findViewById(R.id.termsLink);

        // Register button
        signUpButton.setOnClickListener(v -> {
            String firstName = editFirstName.getText().toString().trim();
            String lastName  = editLastName.getText().toString().trim();
            String phone     = editPhone.getText().toString().trim();
            String email     = editEmail.getText().toString().trim();
            String password  = editPassword.getText().toString().trim();

            if (firstName.isEmpty()) {
                editFirstName.setError("First name is required");
                editFirstName.requestFocus();
            } else if (lastName.isEmpty()) {
                editLastName.setError("Last name is required");
                editLastName.requestFocus();
            } else if (phone.isEmpty()) {
                editPhone.setError("Phone number is required");
                editPhone.requestFocus();
            } else if (phone.length() != 11) {
                editPhone.setError("Phone number must be exactly 11 digits");
                editPhone.requestFocus();
            } else if (!phone.matches("\\d{11}")) {
                editPhone.setError("Phone number must contain only digits");
                editPhone.requestFocus();
            } else if (email.isEmpty()) {
                editEmail.setError("Email is required");
                editEmail.requestFocus();
            } else if (password.isEmpty()) {
                editPassword.setError("Password is required");
                editPassword.requestFocus();
            } else if (!termsCheckBox.isChecked()) {
                showMessageDialog(false, "You must agree to the Terms & Conditions");
            } else {
                registerUser(firstName, lastName, phone, email, password);
            }
        });

        // ✅ Terms & Conditions Modal
        termsLink.setOnClickListener(v -> {
            View dialogView = getLayoutInflater().inflate(R.layout.dialog_terms, null);

            AlertDialog dialog = new AlertDialog.Builder(RegisterActivity.this, R.style.CustomDialog)
                    .setView(dialogView)
                    .create();

            Button btnOk = dialogView.findViewById(R.id.btnOk);
            btnOk.setOnClickListener(ok -> dialog.dismiss());

            dialog.show();
        });


        // Login link
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        // Forgot password link
        forgotPasswordButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            startActivity(intent);
        });
    }

    private void registerUser(String firstName, String lastName, String phone, String email, String password) {
        String url = "https://reymoto.swuitapp.com/App/register.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    Log.d(TAG, "Server Response: " + response);
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        boolean success = jsonObject.optBoolean("success", false);
                        String message = jsonObject.optString(
                                "message",
                                success ? "Registration successful. You may now log in" : "Registration failed"
                        );

                        if (success) {
                            // Clear fields
                            editFirstName.setText("");
                            editLastName.setText("");
                            editPhone.setText("");
                            editEmail.setText("");
                            editPassword.setText("");

                            // Show green banner at the TOP then redirect to Login
                            showSuccessBanner(message);

                            // Navigate after short delay
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                startActivity(new Intent(this, LoginActivity.class));
                                finish();
                            }, 1600);
                        } else {
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                        }

                    } catch (JSONException e) {
                        Log.e(TAG, "JSON Parsing Error: " + e.getMessage());
                        Toast.makeText(this, "Invalid server response: " + response, Toast.LENGTH_LONG).show();
                    }
                },
                error -> {
                    String errMsg = "Volley Error: " + error.toString();
                    if (error.getCause() != null) {
                        errMsg += " | Cause: " + error.getCause().getMessage();
                    }
                    Log.e(TAG, errMsg, error);
                    Toast.makeText(this, errMsg, Toast.LENGTH_LONG).show();
                }) {

            @Override
            protected Map<String, String> getParams() throws AuthFailureError {
                Map<String, String> params = new HashMap<>();
                params.put("first_name", firstName);
                params.put("last_name", lastName);
                params.put("phone_number", phone);
                params.put("email", email);
                params.put("password", password);
                return params;
            }
        };

        stringRequest.setRetryPolicy(new DefaultRetryPolicy(
                10000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));

        Volley.newRequestQueue(this).add(stringRequest);
    }

    /** Shows a full-width green banner at the top */
    private void showSuccessBanner(String message) {
        LayoutInflater inflater = getLayoutInflater();
        View layout = inflater.inflate(R.layout.success_banner, null);

        TextView tv = layout.findViewById(R.id.bannerText);
        tv.setText(message);

        final FrameLayout banner = layout.findViewById(R.id.successBanner);

        banner.setVisibility(View.INVISIBLE);

        ((ViewGroup) findViewById(android.R.id.content)).addView(banner);

        Animation slideIn = new TranslateAnimation(0, 0, -banner.getHeight(), 0);
        slideIn.setDuration(800);
        slideIn.setInterpolator(new DecelerateInterpolator());
        slideIn.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {
                banner.setVisibility(View.VISIBLE);
            }
            @Override
            public void onAnimationEnd(Animation animation) {}
            @Override
            public void onAnimationRepeat(Animation animation) {}
        });

        banner.startAnimation(slideIn);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            hideBanner(banner);
        }, 1600);
    }

    private void hideBanner(FrameLayout banner) {
        Animation slideOut = new TranslateAnimation(0, 0, 0, -banner.getHeight());
        slideOut.setDuration(800);
        slideOut.setInterpolator(new AccelerateInterpolator());
        banner.startAnimation(slideOut);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            banner.setVisibility(View.GONE);
            ((ViewGroup) findViewById(android.R.id.content)).removeView(banner);
        }, 800);
    }

    /** Reusable message dialog */
    private void showMessageDialog(boolean success, String message) {
        new AlertDialog.Builder(this)
                .setTitle(success ? "Success" : "Error")
                .setMessage(message)
                .setIcon(success ? R.drawable.ic_success : R.drawable.ic_error)
                .show();
    }
}
