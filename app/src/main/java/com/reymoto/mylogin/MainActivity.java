package com.reymoto.mylogin;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    String userId, userName, userEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ✅ Get user data from LoginActivity
        userId = getIntent().getStringExtra("id");
        userName = getIntent().getStringExtra("name");
        userEmail = getIntent().getStringExtra("email");

        BottomNavigationView bottomNav = findViewById(R.id.bottomNavigationView);

        // ✅ Load HomeFragment on startup
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
            bottomNav.setSelectedItemId(R.id.nav_services);
        }

        // ✅ Handle redirect from BookingActivity
        String openFragment = getIntent().getStringExtra("openFragment");
        if ("home".equals(openFragment)) {
            bottomNav.setSelectedItemId(R.id.nav_services); // nav_services = HomeFragment
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        // ✅ BottomNavigationView listener
        bottomNav.setOnItemSelectedListener(new BottomNavigationView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();

                if (id == R.id.nav_booking) {
                    item.setIcon(R.drawable.booking_nav_small);
                    animateIcon(item);

                    // 🔹 Load BookingFragment
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, new BookingFragment())
                            .commit();
                    return true;

                } else if (id == R.id.nav_services) {
                    item.setIcon(R.drawable.service_nav_small);
                    animateIcon(item);

                    // 🔹 Load HomeFragment (services)
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, new HomeFragment())
                            .commit();
                    return true;

                } else if (id == R.id.nav_profile) {
                    item.setIcon(R.drawable.profile_small);
                    animateIcon(item);

                    // 🔹 Pass userId to ProfileFragment
                    ProfileFragment profileFragment = ProfileFragment.newInstance(userId);
                    getSupportFragmentManager().beginTransaction()
                            .replace(R.id.fragment_container, profileFragment)
                            .commit();
                    return true;
                }

                return false;
            }
        });
    }

    // ✅ Animate icon (placeholder)
    private void animateIcon(MenuItem item) {
        Animation scaleAnimation = AnimationUtils.loadAnimation(
                getApplicationContext(),
                R.anim.nav_icon_scale
        );
        // Note: MenuItem icons are Drawables, not Views.
        // If you want real animations, consider animating the BottomNavigationView itself
        // or switching to Lottie/dynamic icons.
    }
}
