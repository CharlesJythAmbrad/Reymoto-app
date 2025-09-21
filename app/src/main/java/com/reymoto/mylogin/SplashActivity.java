package com.reymoto.mylogin;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private ImageView logo;
    private TextView dot1, dot2, dot3;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Bind views from XML
        logo = findViewById(R.id.logo);
        dot1 = findViewById(R.id.dot1);
        dot2 = findViewById(R.id.dot2);
        dot3 = findViewById(R.id.dot3);

        // Start the blinking dot animation
        startDotAnimation();

        // After 2 seconds, move to LoginActivity
        handler.postDelayed(() -> {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish(); // remove splash from back stack
        }, 5000);
    }

    /**
     * Simple looping animation that shows the dots one by one
     */
    private void startDotAnimation() {
        final TextView[] dots = {dot1, dot2, dot3};
        final long interval = 400; // ms between updates

        handler.postDelayed(new Runnable() {
            int index = 0;

            @Override
            public void run() {
                // Hide all dots first
                for (TextView d : dots) d.setVisibility(View.INVISIBLE);

                // Show dots up to current index
                for (int i = 0; i <= index && i < dots.length; i++) {
                    dots[i].setVisibility(View.VISIBLE);
                }

                index = (index + 1) % dots.length;
                handler.postDelayed(this, interval);
            }
        }, interval);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Prevent memory leaks when the activity finishes
        handler.removeCallbacksAndMessages(null);
    }
}
