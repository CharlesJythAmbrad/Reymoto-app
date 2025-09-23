package com.reymoto.mylogin;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.TimePicker;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class BookingActivity extends AppCompatActivity {

    private Button btnConfirmBooking;
    private DatePicker datePicker;
    private TimePicker timePicker;
    private int serviceId;
    private int userId;

    private static final String BOOKING_URL = "https://reymoto.swuitapp.com/App/book_service.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        // 🔹 Initialize UI components
        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        datePicker       = findViewById(R.id.datePicker);
        timePicker       = findViewById(R.id.timePicker);
        timePicker.setIs24HourView(false); // use 12-hour format

        // 🔹 Back button
        TextView backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(v -> finish());

        // 🔹 Retrieve IDs from intent
        serviceId = getIntent().getIntExtra("service_id", -1);
        userId    = getIntent().getIntExtra("user_id", -1);

        btnConfirmBooking.setOnClickListener(v -> {
            btnConfirmBooking.setEnabled(false);

            int day    = datePicker.getDayOfMonth();
            int month  = datePicker.getMonth();
            int year   = datePicker.getYear();
            int hour   = timePicker.getHour();
            int minute = timePicker.getMinute();

            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day, hour, minute);

            // ✅ Block Sundays
            if (selected.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Toast.makeText(
                        this,
                        "❌ Bookings are not allowed on Sundays.",
                        Toast.LENGTH_SHORT
                ).show();
                btnConfirmBooking.setEnabled(true);
                return;
            }

            // Format date and time
            String bookingDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(selected.getTime());
            String bookingTime = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                    .format(selected.getTime());

            sendBookingRequest(userId, serviceId, bookingDate, bookingTime);
        });
    }

    private void sendBookingRequest(int userId, int serviceId, String bookingDate, String bookingTime) {
        if (userId <= 0 || serviceId <= 0 || bookingDate.isEmpty() || bookingTime.isEmpty()) {
            Toast.makeText(this, "Invalid booking parameters.", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, BOOKING_URL,
                response -> {
                    Log.d("BookingResponse", response);
                    try {
                        JSONObject json = new JSONObject(response);
                        boolean success = json.optBoolean("success", false);
                        String message  = json.optString("message", "No message returned");

                        if (success) {
                            showSuccessDialog(message);
                        } else {
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                            btnConfirmBooking.setEnabled(true);
                        }
                    } catch (JSONException e) {
                        Toast.makeText(this, "Parse error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        btnConfirmBooking.setEnabled(true);
                    }
                },
                error -> {
                    String msg = "Unknown error";
                    if (error.networkResponse != null) {
                        msg = "Code: " + error.networkResponse.statusCode +
                                " | Response: " + new String(error.networkResponse.data);
                    } else if (error.getCause() != null) {
                        msg = "Cause: " + error.getCause();
                    } else if (error.getMessage() != null) {
                        msg = error.getMessage();
                    }
                    Toast.makeText(this, "Volley Error: " + msg, Toast.LENGTH_LONG).show();
                    Log.e("BookingError", msg, error);
                    btnConfirmBooking.setEnabled(true);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id",     String.valueOf(userId));
                params.put("service_id",  String.valueOf(serviceId));
                params.put("booking_date", bookingDate);
                params.put("booking_time", bookingTime);
                Log.d("BookingParams", params.toString());
                return params;
            }
        };

        request.setRetryPolicy(new DefaultRetryPolicy(
                15000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));

        queue.add(request);
    }

    /**
     * ✅ Animated success dialog that fades in,
     *    stays for 1.5s, then returns to MainActivity.
     */
    private void showSuccessDialog(String message) {
        Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        View view = LayoutInflater.from(this).inflate(R.layout.dialog_booking_success, null);
        TextView txtMsg = view.findViewById(R.id.txtSuccessMsg);
        txtMsg.setText(message);
        dialog.setContentView(view);
        dialog.setCancelable(false);
        dialog.show();

        // Fade & scale animation
        view.setScaleX(0.7f);
        view.setScaleY(0.7f);
        view.setAlpha(0f);
        view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(400)
                .start();

        // Dismiss after delay and navigate back
        new Handler().postDelayed(() -> {
            dialog.dismiss();
            Intent intent = new Intent(BookingActivity.this, MainActivity.class);
            intent.putExtra("service_id", serviceId);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        }, 1500);
    }
}
