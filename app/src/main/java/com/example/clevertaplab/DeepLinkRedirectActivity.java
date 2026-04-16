package com.example.clevertaplab;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

public class DeepLinkRedirectActivity extends AppCompatActivity {

    private static final String TAG = "CT_DEEPLINK";
    private static final long REDIRECT_DELAY_MS = 700;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deep_link_redirect);

        handleDeepLink(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleDeepLink(intent);
    }

    private void handleDeepLink(Intent intent) {
        if (intent == null) {
            Log.e(TAG, "Intent is null");
            return;
        }

        Uri data = intent.getData();
        Bundle extras = intent.getExtras();

        // Default destination
        String destination = "events";
        String rawUrl = null;

        if (data != null) {
            rawUrl = data.toString();
            Log.d(TAG, "Received URL: " + rawUrl);

            String path = data.getPath();               // e.g. /inapp
            String screen = data.getQueryParameter("screen");

            if ("/inapp".equalsIgnoreCase(path)
                    || "inapp".equalsIgnoreCase(screen)) {
                destination = "inapp";
            }
        } else {
            Log.d(TAG, "No data URI present");
        }

        // Build intent to MainActivity
        Intent launch = new Intent(this, MainActivity.class);
        launch.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        // Pass resolved destination
        launch.putExtra("dl_destination", destination);

        // Pass raw URL (useful for debugging / analytics)
        if (rawUrl != null) {
            launch.putExtra("dl_url", rawUrl);
        }

        // Forward any extras CleverTap may have added
        if (extras != null) {
            for (String key : extras.keySet()) {
                Object value = extras.get(key);

                if (value instanceof String) {
                    launch.putExtra(key, (String) value);
                } else if (value instanceof Integer) {
                    launch.putExtra(key, (Integer) value);
                } else if (value instanceof Boolean) {
                    launch.putExtra(key, (Boolean) value);
                } else if (value instanceof Long) {
                    launch.putExtra(key, (Long) value);
                } else if (value instanceof Double) {
                    launch.putExtra(key, (Double) value);
                }
            }
        }

        Log.d(TAG, "Redirecting to MainActivity → " + destination);

        // Delay so user briefly sees redirect screen
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            startActivity(launch);
            finish();
        }, REDIRECT_DELAY_MS);
    }
}
