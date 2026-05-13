package com.example.clevertaplab;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.util.Log;

import com.clevertap.android.sdk.ActivityLifecycleCallback;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.inapp.customtemplates.CustomTemplate;

import java.lang.ref.WeakReference;
import java.util.Collections;

public class MyApplication extends Application {

    private static final String TAG = "CT_Application";

    // ✅ Foreground Activity reference (for showing dialogs)
    private static WeakReference<Activity> currentActivityRef;

    public static Activity getCurrentActivity() {
        return currentActivityRef != null ? currentActivityRef.get() : null;
    }

    @Override
    public void onCreate() {
        super.onCreate();

        // ✅ Track current foreground activity
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity activity) {
                currentActivityRef = new WeakReference<>(activity);
            }
            @Override public void onActivityPaused(Activity activity) {}
            @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) {}
            @Override public void onActivityStarted(Activity activity) {}
            @Override public void onActivityStopped(Activity activity) {}
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) {}
            @Override public void onActivityDestroyed(Activity activity) {}
        });

        Log.d(TAG, "Application onCreate started");

        // ✅ Register templates BEFORE CleverTap instance
        CleverTapAPI.registerCustomInAppTemplates(config -> {
            CustomTemplate promoCardTemplate = new CustomTemplate.TemplateBuilder()
                    .name("ctlab_promo_card")
                    .presenter(new CleverTapPromoCardPresenter())
                    .stringArgument("title", "Special Offer")
                    .stringArgument("message", "Check out our latest promotion!")
                    .stringArgument("ctaText", "Learn More")
                    .actionArgument("ctaAction")
                    .build();

            return Collections.singleton(promoCardTemplate);
        });

        // CleverTap lifecycle callback
        ActivityLifecycleCallback.register(this);

        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE);

        CleverTapAPI cleverTapInstance = CleverTapAPI.getDefaultInstance(getApplicationContext());

        if (cleverTapInstance != null) {
            Log.d(TAG, "✅ CleverTap initialized successfully");

            // DEBUG ONLY
            cleverTapInstance.syncRegisteredInAppTemplates();

            // Initialize ThemeManager for Remote Config
            ThemeManager.getInstance().init(getApplicationContext(), cleverTapInstance);
            Log.d(TAG, "✅ ThemeManager initialized");

            // Initialize LauncherIconManager (PE-driven launcher icon switching)
            LauncherIconManager.getInstance().init(getApplicationContext(), cleverTapInstance);
            Log.d(TAG, "✅ LauncherIconManager initialized");
        } else {
            Log.e(TAG, "❌ CleverTap instance is NULL");
        }


    }
}
