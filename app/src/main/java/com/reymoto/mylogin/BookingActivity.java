package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.TimePicker;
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

        btnConfirmBooking = findViewById(R.id.btnConfirmBooking);
        datePicker = findViewById(R.id.datePicker);
        timePicker = findViewById(R.id.timePicker);
        timePicker.setIs24HourView(false); // 12-hour format with AM/PM

        // Get values from Intent
        serviceId = getIntent().getIntExtra("service_id", -1);
        userId = getIntent().getIntExtra("user_id", -1);

        Log.d("BookingDebug", "serviceId=" + serviceId + ", userId=" + userId);

        btnConfirmBooking.setOnClickListener(v -> {
            int day = datePicker.getDayOfMonth();
            int month = datePicker.getMonth();
            int year = datePicker.getYear();
            int hour = timePicker.getHour();
            int minute = timePicker.getMinute();

            Calendar selected = Calendar.getInstance();
            selected.set(year, month, day, hour, minute);

            // Block Sundays
            if (selected.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                Toast.makeText(this, "Bookings not allowed on Sundays!", Toast.LENGTH_SHORT).show();
                return;
            }

            String bookingDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(selected.getTime());

            String bookingTime = new SimpleDateFormat("hh:mm a", Locale.getDefault())
                    .format(selected.getTime());

            sendBookingRequest(userId, serviceId, bookingDate, bookingTime);
        });
    }

    private void sendBookingRequest(int userId, int serviceId, String bookingDate, String bookingTime) {
        if (userId <= 0 || serviceId <= 0 || bookingDate.isEmpty() || bookingTime.isEmpty()) {
            Toast.makeText(this, "Invalid booking parameters", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, BOOKING_URL,
                response -> {
                    Log.d("BookingResponse", response);
                    try {
                        JSONObject json = new JSONObject(response);
                        String message = json.optString("message", "No message returned");
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show();

                        // ✅ Redirect to MainActivity -> HomeFragment after success
                        Intent intent = new Intent(BookingActivity.this, MainActivity.class);
                        intent.putExtra("openFragment", "home");
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    } catch (JSONException e) {
                        Toast.makeText(this, "Parse error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }

                },
                error -> {
                    String message = "Unknown error";
                    if (error.networkResponse != null) {
                        message = "Code: " + error.networkResponse.statusCode +
                                " | Response: " + new String(error.networkResponse.data);
                    } else if (error.getCause() != null) {
                        message = "Cause: " + error.getCause();
                    } else if (error.getMessage() != null) {
                        message = error.getMessage();
                    }
                    Toast.makeText(this, "Volley Error: " + message, Toast.LENGTH_LONG).show();
                    Log.e("BookingError", message, error);
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user_id", String.valueOf(userId));
                params.put("service_id", String.valueOf(serviceId));
                params.put("booking_date", bookingDate);
                params.put("booking_time", bookingTime); // ✅ send time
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
}
