package com.reymoto.mylogin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

public class ServiceDetailsActivity extends AppCompatActivity {

    private int serviceId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_details);

        // Views
        ImageView image = findViewById(R.id.detailImage);
        ImageView btnBack = findViewById(R.id.btnBack);
        TextView name = findViewById(R.id.detailName);
        TextView price = findViewById(R.id.detailPrice);
        TextView desc = findViewById(R.id.detailDescription);
        TextView duration = findViewById(R.id.detailDuration);
        TextView availability = findViewById(R.id.detailAvailability);
        TextView warranty = findViewById(R.id.detailWarranty);
        TextView engineer = findViewById(R.id.detailEngineer);
        Button btnBookNow = findViewById(R.id.btnBookNow);

        btnBack.setOnClickListener(v -> onBackPressed());

        // ✅ Get serviceId safely
        serviceId = getIntent().getIntExtra("service_id", -1);
        if (serviceId == -1) {
            Toast.makeText(this, "Invalid service ID!", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load other service details
        String imgUrl = getIntent().getStringExtra("image");
        String nameStr = getIntent().getStringExtra("name");
        String priceStr = getIntent().getStringExtra("price_range");
        String descStr = getIntent().getStringExtra("description");
        String durationStr = getIntent().getStringExtra("duration");
        String availabilityStr = getIntent().getStringExtra("availability");
        String warrantyStr = getIntent().getStringExtra("warranty");
        String engineerStr = getIntent().getStringExtra("engineer");

        // Load image
        Glide.with(this).load(imgUrl).placeholder(R.drawable.placeholder).into(image);

        // Set text fields
        name.setText(nameStr);
        price.setText(priceStr);
        desc.setText(descStr);
        duration.setText(durationStr);
        availability.setText(availabilityStr);
        warranty.setText(warrantyStr);
        engineer.setText(engineerStr);

        btnBookNow.setOnClickListener(v -> {
            // 🔹 Read user ID from SharedPreferences
            SharedPreferences prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
            String userIdStr = prefs.getString("user_id", null);
            android.util.Log.d("ServiceDetails", "Retrieved user_id: " + userIdStr);

            if (userIdStr == null || userIdStr.isEmpty()) {
                Toast.makeText(this, "User not logged in!", Toast.LENGTH_SHORT).show();
                return;
            }

            int userId;
            try {
                userId = Integer.parseInt(userIdStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid user ID!", Toast.LENGTH_SHORT).show();
                android.util.Log.e("ServiceDetails", "userIdStr parse error: " + userIdStr, e);
                return;
            }

            // Debug log
            android.util.Log.d("ServiceDetails", "Launching BookingActivity with serviceId=" + serviceId + " and userId=" + userId);

            // Start BookingActivity
            Intent intent = new Intent(ServiceDetailsActivity.this, BookingActivity.class);
            intent.putExtra("service_id", serviceId);
            intent.putExtra("user_id", userId);
            startActivity(intent);
        });
    }
}
