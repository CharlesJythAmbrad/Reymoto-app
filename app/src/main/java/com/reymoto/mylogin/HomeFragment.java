package com.reymoto.mylogin;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import android.content.Context;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private LinearLayout servicesContainer;
    private SearchView serviceSearch;
    private TextView txtGreeting;

    private List<Service> allServices = new ArrayList<>();
    private LinearLayout serviceCarousel; // 🔹 Add this

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        servicesContainer = view.findViewById(R.id.servicesContainer);
        serviceSearch = view.findViewById(R.id.serviceSearch);
        serviceCarousel = view.findViewById(R.id.serviceCarousel); // ✅ Get reference

        txtGreeting = view.findViewById(R.id.txtGreeting);

// ✅ Get user's first name from SharedPreferences
        SharedPreferences prefs = requireContext().getSharedPreferences("MyPrefs", Context.MODE_PRIVATE);
        String firstName = prefs.getString("first_name", "User"); // default if not found
        txtGreeting.setText("Hi, " + firstName);

        // ✅ Change hint and text color of SearchView
        int searchSrcTextId = serviceSearch.getContext().getResources()
                .getIdentifier("android:id/search_src_text", null, null);
        TextView searchText = (TextView) serviceSearch.findViewById(searchSrcTextId);
        if (searchText != null) {
            searchText.setHintTextColor(Color.BLACK);
            searchText.setTextColor(Color.BLACK);
        }

        loadServices();

        // 🔍 Search filter
        serviceSearch.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterServices(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterServices(newText);
                return true;
            }
        });

        return view;
    }

    private void loadServices() {
        String url = "https://reymoto.swuitapp.com/App/get_services.php";

        RequestQueue queue = Volley.newRequestQueue(requireContext());
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        if (response.getBoolean("success")) {
                            JSONArray servicesArray = response.getJSONArray("services");
                            allServices.clear();

                            for (int i = 0; i < servicesArray.length(); i++) {
                                JSONObject obj = servicesArray.getJSONObject(i);

                                Service s = new Service(
                                        obj.getInt("id"),
                                        obj.getString("name"),
                                        obj.getString("price_range"),
                                        obj.getString("description"),
                                        obj.getString("duration"),
                                        obj.getString("availability"),
                                        obj.getString("warranty"),
                                        obj.getString("engineer"),
                                        obj.getString("image")
                                );
                                allServices.add(s);
                            }

                            displayServices(allServices);
                            populateCarousel(allServices); // ✅ Add this
                        } else {
                            if (isAdded()) {
                                Toast.makeText(requireContext(),
                                        "No services found", Toast.LENGTH_SHORT).show();
                            }
                        }
                    } catch (Exception e) {
                        if (isAdded()) {
                            Toast.makeText(requireContext(),
                                    "Invalid JSON: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                },
                error -> {
                    String body = "";
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        body = new String(error.networkResponse.data);
                    }
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                "Volley error: " + error.toString() + "\nResponse:\n" + body,
                                Toast.LENGTH_LONG).show();
                    }
                });

        queue.add(request);
    }

    // ✅ Create carousel dynamically
    private void populateCarousel(List<Service> list) {
        serviceCarousel.removeAllViews();

        for (Service s : list) {
            ImageView img = new ImageView(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    (int) getResources().getDimension(R.dimen.carousel_item_width), // ex: 200dp in res/values/dimens.xml
                    LinearLayout.LayoutParams.MATCH_PARENT
            );
            params.setMargins(0, 0, 20, 0);
            img.setLayoutParams(params);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);

            // Load image
            Glide.with(this).load(s.image).into(img);

            // 🔹 Make clickable
            img.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), ServiceDetailsActivity.class);
                intent.putExtra("service_id", s.id);
                intent.putExtra("name", s.name);
                intent.putExtra("price_range", s.price_range);
                intent.putExtra("description", s.description);
                intent.putExtra("duration", s.duration);
                intent.putExtra("availability", s.availability);
                intent.putExtra("warranty", s.warranty);
                intent.putExtra("engineer", s.engineer);
                intent.putExtra("image", s.image);
                startActivity(intent);
            });

            serviceCarousel.addView(img);
        }
    }

    private void filterServices(String query) {
        query = query.toLowerCase();
        List<Service> filtered = new ArrayList<>();

        for (Service s : allServices) {
            if (s.name.toLowerCase().contains(query) ||
                    s.description.toLowerCase().contains(query) ||
                    s.price_range.toLowerCase().contains(query)) {
                filtered.add(s);
            }
        }

        displayServices(filtered);
    }

    private void displayServices(List<Service> list) {
        servicesContainer.removeAllViews();
        for (Service s : list) {
            View itemView = LayoutInflater.from(getContext())
                    .inflate(R.layout.service_item, servicesContainer, false);

            TextView title = itemView.findViewById(R.id.serviceTitle);
            TextView price = itemView.findViewById(R.id.servicePrice);
            TextView description = itemView.findViewById(R.id.serviceDescription);
            ImageView image = itemView.findViewById(R.id.serviceImage);
            Button details = itemView.findViewById(R.id.btnDetails);

            title.setText(s.name);
            price.setText(s.price_range);
            description.setText(s.description);
            Glide.with(this).load(s.image).into(image);

            details.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), ServiceDetailsActivity.class);
                intent.putExtra("service_id", s.id);
                intent.putExtra("name", s.name);
                intent.putExtra("price_range", s.price_range);
                intent.putExtra("description", s.description);
                intent.putExtra("duration", s.duration);
                intent.putExtra("availability", s.availability);
                intent.putExtra("warranty", s.warranty);
                intent.putExtra("engineer", s.engineer);
                intent.putExtra("image", s.image);
                startActivity(intent);
            });

            servicesContainer.addView(itemView);
        }
    }
}
