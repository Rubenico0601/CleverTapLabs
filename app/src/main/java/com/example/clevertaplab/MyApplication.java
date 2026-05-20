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

    // Flip to true to re-enable the PE-driven icon path. Disabled while we
    // verify the Native Display path in isolation so PE values can't race
    // with ND signals on ON_STOP.
    private static final boolean ENABLE_PE_ICON_PATH = true;

    // Flip to true to re-enable the ND-driven icon path. Disabled so PE owns
    // the icon decision and other ND campaigns (with non-icon KV pairs) can be
    // tested without the icon controller competing on ON_STOP.
    private static final boolean ENABLE_ND_ICON_PATH = false;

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

            // Install app-scoped Native Display dispatcher so multiple subscribers
            // (icon controller, fragment) can coexist without stealing the listener slot.
            DisplayUnitDispatcher.getInstance().install(cleverTapInstance);
            Log.d(TAG, "✅ DisplayUnitDispatcher installed");

            // ND-driven celebration overlay (confetti / cannons / fireworks / rain).
            CelebrationController.getInstance().init();
            Log.d(TAG, "✅ CelebrationController initialized");

            // PE-driven launcher icon switching (for accounts with the PE add-on).
            if (ENABLE_PE_ICON_PATH) {
                LauncherIconManager.getInstance().init(getApplicationContext(), cleverTapInstance);
                Log.d(TAG, "✅ LauncherIconManager initialized");
            } else {
                Log.d(TAG, "⏭️ LauncherIconManager (PE path) disabled by flag");
            }

            // Native-Display-driven launcher icon switching (fallback for accounts
            // without the PE add-on). Safe to run alongside the PE path — last
            // signal to land before ON_STOP wins.
            if (ENABLE_ND_ICON_PATH) {
                LauncherIconNDController.getInstance().init(getApplicationContext(), cleverTapInstance);
                Log.d(TAG, "✅ LauncherIconNDController initialized");
            } else {
                Log.d(TAG, "⏭️ LauncherIconNDController (ND path) disabled by flag");
            }
        } else {
            Log.e(TAG, "❌ CleverTap instance is NULL");
        }


    }
}
