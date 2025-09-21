package com.reymoto.mylogin;

import android.os.Bundle;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class TermsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_terms);

        WebView webView = findViewById(R.id.termsWebView);

        // Enable JavaScript if needed
        WebSettings webSettings = webView.getSettings();
        webSettings.setJavaScriptEnabled(true);

        // Keep navigation inside WebView
        webView.setWebViewClient(new WebViewClient());

        // Load your hosted Terms page
        webView.loadUrl("https://reymoto.swuitapp.com/App/terms.php");
    }
}
