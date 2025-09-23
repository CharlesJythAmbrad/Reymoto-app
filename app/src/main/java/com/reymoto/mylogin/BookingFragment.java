package com.reymoto.mylogin;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.SearchView;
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
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BookingFragment extends Fragment {

    private Button tabPending, tabCompleted, tabCanceled, tabRequest;
    private View underlinePending, underlineCompleted, underlineCanceled, underlineRequest;
    private LinearLayout bookingList;
    private String userId;

    private String currentFilter = "all";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private SearchView bookingSearch;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.activity_my_booking, container, false);

        // Tabs
        tabPending   = view.findViewById(R.id.tabPending);
        tabCompleted = view.findViewById(R.id.tabCompleted);
        tabCanceled  = view.findViewById(R.id.tabCanceled);
        tabRequest   = view.findViewById(R.id.tabRequest);

        // Underlines
        underlinePending   = view.findViewById(R.id.underlinePending);
        underlineCompleted = view.findViewById(R.id.underlineCompleted);
        underlineCanceled  = view.findViewById(R.id.underlineCanceled);
        underlineRequest   = view.findViewById(R.id.underlineRequest);

        bookingList  = view.findViewById(R.id.bookingList);
        bookingSearch = view.findViewById(R.id.bookingSearch);

        bookingSearch.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterBookings(currentFilter, query.trim());
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterBookings(currentFilter, newText.trim());
                return true;
            }
        });

        SharedPreferences prefs = requireActivity()
                .getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
        userId = prefs.getString("user_id", null);

        // ✅ Tab click listeners
        tabPending.setOnClickListener(v -> {
            currentFilter = "pending";
            updateTabUnderline();
            filterBookings(currentFilter, bookingSearch.getQuery().toString().trim());
        });
        tabCompleted.setOnClickListener(v -> {
            currentFilter = "completed";
            updateTabUnderline();
            filterBookings(currentFilter, bookingSearch.getQuery().toString().trim());
        });
        tabCanceled.setOnClickListener(v -> {
            currentFilter = "cancelled";
            updateTabUnderline();
            filterBookings(currentFilter, bookingSearch.getQuery().toString().trim());
        });
        tabRequest.setOnClickListener(v -> {
            currentFilter = "request";
            updateTabUnderline();
            filterBookings(currentFilter, bookingSearch.getQuery().toString().trim());
        });

        if (userId != null) fetchBookings();
        return view;
    }

    // ✅ highlight the selected tab underline in red
    private void updateTabUnderline() {
        int red = ContextCompat.getColor(requireContext(), android.R.color.holo_red_light);
        int transparent = Color.TRANSPARENT;

        underlinePending.setBackgroundColor(
                "pending".equals(currentFilter) ? red : transparent);
        underlineCompleted.setBackgroundColor(
                "completed".equals(currentFilter) ? red : transparent);
        underlineCanceled.setBackgroundColor(
                "cancelled".equals(currentFilter) ? red : transparent);
        underlineRequest.setBackgroundColor(
                "request".equals(currentFilter) ? red : transparent);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (userId != null) fetchBookings();
    }

    private void filterBookings(String status, String search) {
        for (int i = 0; i < bookingList.getChildCount(); i++) {
            View card = bookingList.getChildAt(i);
            String tag = (String) card.getTag();
            boolean statusMatch = "all".equals(status) ||
                    (tag != null && tag.equalsIgnoreCase(status));

            boolean searchMatch = true;
            if (search != null && !search.isEmpty()) {
                searchMatch = false;
                if (card instanceof LinearLayout) {
                    LinearLayout c = (LinearLayout) card;
                    for (int j = 0; j < c.getChildCount(); j++) {
                        View child = c.getChildAt(j);
                        if (child instanceof TextView) {
                            String text = ((TextView) child).getText().toString().toLowerCase();
                            if (text.contains(search.toLowerCase())) {
                                searchMatch = true;
                                break;
                            }
                        }
                    }
                }
            }
            card.setVisibility((statusMatch && searchMatch) ? View.VISIBLE : View.GONE);
        }
    }

    private void fetchBookings() {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://reymoto.swuitapp.com/App/fetch_bookings.php");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);

                String postData = "user_id=" + userId;
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes());
                }

                BufferedReader reader =
                        new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                if (json.optBoolean("success", false)) {
                    JSONArray bookings = json.getJSONArray("bookings");
                    mainHandler.post(() -> {
                        bookingList.removeAllViews();
                        for (int i = 0; i < bookings.length(); i++) {
                            try { addBookingCard(bookings.getJSONObject(i)); }
                            catch (Exception e) { Log.e("BookingFragment", "addBookingCard error", e); }
                        }

                        // Auto-jump logic
                        boolean hasRequest = false;
                        for (int i = 0; i < bookings.length(); i++) {
                            JSONObject b = bookings.optJSONObject(i);
                            if (b != null && b.optInt("cancel_request",0)==1 &&
                                    "pending".equals(b.optString("status",""))) {
                                hasRequest = true;
                                break;
                            }
                        }
                        if ("request".equals(currentFilter) && !hasRequest) {
                            currentFilter = "cancelled";
                        }

                        updateTabUnderline();
                        filterBookings(currentFilter, bookingSearch.getQuery().toString().trim());
                    });
                }
            } catch (Exception e) {
                Log.e("BookingFragment", "fetchBookings error", e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private void addBookingCard(JSONObject booking) {
        try {
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(20, 20, 20, 20);
            card.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.cardBackground));

            String status = booking.optString("status", "");
            if (booking.optInt("cancel_request", 0) == 1 && "pending".equals(status)) {
                status = "request";
            }
            card.setTag(status);

            LinearLayout topRow = new LinearLayout(getContext());
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setWeightSum(3);

            TextView tvName = new TextView(getContext());
            tvName.setText(booking.optString("service_name", ""));
            tvName.setTextColor(Color.WHITE);
            tvName.setTextSize(16);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView tvDate = new TextView(getContext());
            tvDate.setTextColor(Color.LTGRAY);
            tvDate.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            if ("completed".equals(status) && booking.has("completed_at")
                    && !booking.isNull("completed_at")) {
                String booked = formatDate(booking.optString("booking_date", ""));
                String completed = formatDate(booking.optString("completed_at", ""));
                tvDate.setText(getString(R.string.booked_completed, booked, completed));
            } else if ("cancelled".equals(status) && booking.has("canceled_at")
                    && !booking.isNull("canceled_at")) {
                tvDate.setText("Cancelled: " + formatDate(booking.optString("canceled_at", "")));
            } else {
                tvDate.setText(formatDate(booking.optString("booking_date", "")));
            }

            TextView tvStatus = new TextView(getContext());
            String safeStatus = status.isEmpty() ? "unknown"
                    : status.substring(0, 1).toUpperCase() + status.substring(1);
            tvStatus.setText("• " + safeStatus);

            int statusColor = ContextCompat.getColor(requireContext(), R.color.statusPending);
            if ("completed".equals(status))
                statusColor = ContextCompat.getColor(requireContext(), R.color.statusCompleted);
            else if ("cancelled".equals(status))
                statusColor = ContextCompat.getColor(requireContext(), R.color.statusCanceled);
            else if ("request".equals(status))
                statusColor = ContextCompat.getColor(requireContext(), R.color.statusRequest);
            tvStatus.setTextColor(statusColor);
            tvStatus.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            topRow.addView(tvName);
            topRow.addView(tvDate);
            topRow.addView(tvStatus);

            TextView tvPrice = new TextView(getContext());
            tvPrice.setText(booking.optString("price_range", ""));
            tvPrice.setTextColor(Color.LTGRAY);

            TextView tvDesc = new TextView(getContext());
            tvDesc.setText(booking.optString("description", ""));
            tvDesc.setTextColor(Color.GRAY);

            card.addView(topRow);
            card.addView(tvPrice);
            card.addView(tvDesc);

            if ("pending".equals(status)) {
                int bookingId = booking.optInt("id", 0);
                boolean cancelRequested = booking.optInt("cancel_request", 0) == 1;

                Button btnCancel = new Button(getContext());
                btnCancel.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.statusCanceled));
                btnCancel.setTextColor(Color.WHITE);

                if (cancelRequested) {
                    btnCancel.setText("Cancellation Requested");
                    btnCancel.setEnabled(false);
                } else {
                    btnCancel.setText("Request Cancellation");
                    btnCancel.setOnClickListener(v -> showCancelRequestDialog(bookingId));
                }
                card.addView(btnCancel);
            }

            bookingList.addView(card);
        } catch (Exception e) {
            Log.e("BookingFragment", "addBookingCard", e);
        }
    }

    private void showCancelRequestDialog(int bookingId) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Request Cancellation");
        final EditText input = new EditText(requireContext());
        input.setHint("Reason for cancellation");
        builder.setView(input);

        builder.setPositiveButton("Submit", (d, w) -> {
            String reason = input.getText().toString().trim();
            if (!reason.isEmpty()) requestCancellation(bookingId, reason);
            else Toast.makeText(getContext(), "Please enter a reason", Toast.LENGTH_SHORT).show();
        });
        builder.setNegativeButton("Cancel", (d, w) -> d.dismiss());
        builder.show();
    }

    private void requestCancellation(int bookingId, String reason) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL("https://reymoto.swuitapp.com/App/request_cancel.php");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/x-www-form-urlencoded; charset=UTF-8");

                String postData =
                        "user_id=" + URLEncoder.encode(userId, "UTF-8") +
                                "&booking_id=" + URLEncoder.encode(String.valueOf(bookingId), "UTF-8") +
                                "&cancel_reason=" + URLEncoder.encode(reason, "UTF-8");

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(postData.getBytes("UTF-8"));
                }

                int code = conn.getResponseCode();
                Log.e("BookingFragment", "HTTP code = " + code);

                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        code == HttpURLConnection.HTTP_OK ? conn.getInputStream() : conn.getErrorStream(), "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                String raw = sb.toString().trim();
                Log.e("BookingFragment", "Raw response = " + raw);

                if (raw.isEmpty()) {
                    mainHandler.post(() ->
                            Toast.makeText(getContext(), "Empty server response", Toast.LENGTH_LONG).show());
                    return;
                }

                JSONObject json = new JSONObject(raw);
                boolean success = json.optBoolean("success", false);
                String msg = json.optString("message", "Request failed");

                mainHandler.post(() -> {
                    Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    if (success) fetchBookings();
                });
            } catch (Exception e) {
                Log.e("BookingFragment", "requestCancellation error", e);
                mainHandler.post(() ->
                        Toast.makeText(getContext(), "Network error: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private String formatDate(String inputDate) {
        try {
            SimpleDateFormat inFormat =
                    new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = inFormat.parse(inputDate);
            return new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date);
        } catch (Exception e) {
            return inputDate;
        }
    }
}
