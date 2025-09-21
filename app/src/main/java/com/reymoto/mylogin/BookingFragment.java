package com.reymoto.mylogin;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BookingFragment extends Fragment {

    private Button tabPending, tabCompleted, tabCanceled;
    private LinearLayout bookingList;

    private String userId; // now dynamic

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.activity_my_booking, container, false);

        tabPending = view.findViewById(R.id.tabPending);
        tabCompleted = view.findViewById(R.id.tabCompleted);
        tabCanceled = view.findViewById(R.id.tabCanceled);
        bookingList = view.findViewById(R.id.bookingList);

        // ✅ Get logged-in user_id from SharedPreferences
        SharedPreferences prefs = requireActivity().getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("user_id", null);

        // Tabs
        tabPending.setOnClickListener(v -> filterBookings("pending"));
        tabCompleted.setOnClickListener(v -> filterBookings("completed"));
        tabCanceled.setOnClickListener(v -> filterBookings("canceled"));

        // Load bookings if user is logged in
        if (userId != null) {
            fetchBookings();
        }

        return view;
    }

    private void filterBookings(String status) {
        for (int i = 0; i < bookingList.getChildCount(); i++) {
            View card = bookingList.getChildAt(i);
            String tag = (String) card.getTag();

            if ("all".equals(status)) {
                card.setVisibility(View.VISIBLE);
            } else if (tag != null && tag.equalsIgnoreCase(status)) {
                card.setVisibility(View.VISIBLE);
            } else {
                card.setVisibility(View.GONE);
            }
        }
    }

    private void cancelBooking(int bookingId) {
        executor.execute(() -> {
            try {
                URL url = new URL("https://reymoto.swuitapp.com/App/update_booking_status.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String postData = "booking_id=" + bookingId + "&status=canceled";
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes());
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(response.toString());
                boolean success = json.getBoolean("success");

                mainHandler.post(() -> {
                    if (success) {
                        fetchBookings();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void fetchBookings() {
        executor.execute(() -> {
            try {
                URL url = new URL("https://reymoto.swuitapp.com/App/fetch_bookings.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String postData = "user_id=" + userId;
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes());
                }

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(response.toString());
                if (json.getBoolean("success")) {
                    JSONArray bookings = json.getJSONArray("bookings");

                    mainHandler.post(() -> {
                        bookingList.removeAllViews();
                        for (int i = 0; i < bookings.length(); i++) {
                            try {
                                JSONObject b = bookings.getJSONObject(i);
                                addBookingCard(b);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                        filterBookings("all");
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void addBookingCard(JSONObject booking) {
        try {
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(20, 20, 20, 20);
            card.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.cardBackground));
            card.setTag(booking.getString("status"));

            String status = booking.getString("status");

            // ---- Top Row: Service Name | Date | Status ----
            LinearLayout topRow = new LinearLayout(getContext());
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            topRow.setWeightSum(3); // distribute evenly

            // Service Name
            TextView tvName = new TextView(getContext());
            tvName.setText(booking.getString("service_name"));
            tvName.setTextColor(Color.WHITE);
            tvName.setTextSize(16);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            // Date
            TextView tvDate = new TextView(getContext());
            tvDate.setTextColor(Color.LTGRAY);
            tvDate.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            if ("completed".equals(status) && booking.has("completed_at") && !booking.isNull("completed_at")) {
                String booked = formatDate(booking.getString("booking_date"));
                String completed = formatDate(booking.getString("completed_at"));
                tvDate.setText(getString(R.string.booked_completed, booked, completed));
            } else if ("canceled".equals(status) && booking.has("canceled_at") && !booking.isNull("canceled_at")) {
                String canceled = formatDate(booking.getString("canceled_at"));
                tvDate.setText("Canceled: " + canceled);
            } else {
                tvDate.setText(formatDate(booking.getString("booking_date")));
            }

            // Status
            TextView tvStatus = new TextView(getContext());
            tvStatus.setText("• " + status.substring(0, 1).toUpperCase() + status.substring(1));
            int statusColor = ContextCompat.getColor(requireContext(), R.color.statusPending);
            if ("completed".equals(status)) {
                statusColor = ContextCompat.getColor(requireContext(), R.color.statusCompleted);
            } else if ("canceled".equals(status)) {
                statusColor = ContextCompat.getColor(requireContext(), R.color.statusCanceled);
            }
            tvStatus.setTextColor(statusColor);
            tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            topRow.addView(tvName);
            topRow.addView(tvDate);
            topRow.addView(tvStatus);

            // ---- Bottom Row: Price + Description ----
            TextView tvPrice = new TextView(getContext());
            tvPrice.setText(booking.getString("price_range"));
            tvPrice.setTextColor(Color.LTGRAY);

            TextView tvDesc = new TextView(getContext());
            tvDesc.setText(booking.getString("description"));
            tvDesc.setTextColor(Color.GRAY);

            // Add everything to card
            card.addView(topRow);
            card.addView(tvPrice);
            card.addView(tvDesc);

            // Cancel button for pending
            if ("pending".equals(status)) {
                Button btnCancel = new Button(getContext());
                btnCancel.setText(R.string.cancel_booking);
                btnCancel.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.statusCanceled));
                btnCancel.setTextColor(Color.WHITE);

                int bookingId = booking.getInt("id");
                btnCancel.setOnClickListener(v -> cancelBooking(bookingId));

                card.addView(btnCancel);
            }

            bookingList.addView(card);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String formatDate(String inputDate) {
        try {
            SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = inFormat.parse(inputDate);
            SimpleDateFormat outFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            return outFormat.format(date);
        } catch (Exception e) {
            return inputDate;
        }
    }
}
