package com.example.clevertaplab;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.animation.ValueAnimator;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.LinearLayout;

import androidx.appcompat.app.AppCompatActivity;

import com.clevertap.android.sdk.CleverTapAPI;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.navigationrail.NavigationRailView;

public class MainActivity extends AppCompatActivity {

    private LinearLayout railContainer;
    private NavigationRailView navigationRail;
    private ImageButton btnToggleRail;
    private View scrimView;

    private boolean railExpanded = false;
    private boolean deepLinkHandled = false;
    private boolean suppressNavCallback = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // (Optional) Helpful debug: ensure CleverTap is alive at Activity level
        CleverTapAPI cleverTap = CleverTapAPI.getDefaultInstance(getApplicationContext());
        if (cleverTap == null) {
            Log.e("CT_DEBUG", "CleverTap is NULL in MainActivity (Activity shell)");
        } else {
            Log.d("CT_DEBUG", "CleverTap READY in MainActivity (Activity shell)");
        }

        // -------------------- SIDE RAIL SETUP --------------------
        railContainer = findViewById(R.id.railContainer);
        navigationRail = findViewById(R.id.navigationRail);
        btnToggleRail = findViewById(R.id.btnToggleRail);
        scrimView = findViewById(R.id.scrimView);

        // Start collapsed (icons only)
        applyRailState(false);

        btnToggleRail.setOnClickListener(v -> {
            railExpanded = !railExpanded;
            applyRailState(railExpanded);
        });

        // Tap scrim to close expanded menu
        scrimView.setOnClickListener(v -> {
            railExpanded = false;
            applyRailState(false);
        });


        // Navigation
        navigationRail.setOnItemSelectedListener(item -> {
            if (suppressNavCallback) return true;

            int id = item.getItemId();

            if (id == R.id.nav_events_user) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new EventsUserFragment())
                        .commit();
                return true;
            }

            if (id == R.id.nav_inapp) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new InAppFragment())
                        .commit();
                return true;
            }

            if (id == R.id.nav_inbox) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new InboxFragment())
                        .commit();
                return true;
            }

            if (id == R.id.nav_native_display) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new NativeDisplayFragment())
                        .commit();
                return true;
            }

            if (id == R.id.nav_product_experience) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new ProductExperienceFragment())
                        .commit();
                return true;
            }

            if (id == R.id.nav_promos) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.screenContainer, new PromosFragment())
                        .commit();
                return true;
            }

            return false;
        });

        handleRedirectIntent(getIntent());

        // ---- Default screen ONLY if no deep link ----
        if (!deepLinkHandled && savedInstanceState == null) {
            navigationRail.setSelectedItemId(R.id.nav_events_user);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new EventsUserFragment())
                    .commit();
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleRedirectIntent(intent);
    }

    private void handleRedirectIntent(Intent intent) {
        if (intent == null || deepLinkHandled) return;

        String destination = intent.getStringExtra("dl_destination");
        if (destination == null) return;

        deepLinkHandled = true;

        suppressNavCallback = true; // 🔑 stop listener

        if ("inapp".equalsIgnoreCase(destination)) {
            navigationRail.setSelectedItemId(R.id.nav_inapp);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new InAppFragment())
                    .commit();
        } else if ("inbox".equalsIgnoreCase(destination)) {
            navigationRail.setSelectedItemId(R.id.nav_inbox);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new InboxFragment())
                    .commit();
        } else if ("native_display".equalsIgnoreCase(destination) || "nativedisplay".equalsIgnoreCase(destination)) {
            navigationRail.setSelectedItemId(R.id.nav_native_display);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new NativeDisplayFragment())
                    .commit();
        } else if ("product_experience".equalsIgnoreCase(destination) || "productexperience".equalsIgnoreCase(destination)) {
            navigationRail.setSelectedItemId(R.id.nav_product_experience);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new ProductExperienceFragment())
                    .commit();
        } else if ("promos".equalsIgnoreCase(destination)) {
            navigationRail.setSelectedItemId(R.id.nav_promos);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new PromosFragment())
                    .commit();
        } else {
            navigationRail.setSelectedItemId(R.id.nav_events_user);
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.screenContainer, new EventsUserFragment())
                    .commit();
        }

        suppressNavCallback = false; // 🔓 re-enable listener

        intent.removeExtra("dl_destination");
    }


    /**
     * Collapsed: icons only (72dp), no scrim
     * Expanded: icons + titles (220dp), scrim visible
     */
    private void applyRailState(boolean expanded) {
        if (railContainer == null || navigationRail == null) return;

        int collapsedPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 72, getResources().getDisplayMetrics());
        int expandedPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 220, getResources().getDisplayMetrics());

        int startWidth = expanded ? collapsedPx : expandedPx;
        int endWidth = expanded ? expandedPx : collapsedPx;

        // Animate rail width
        ValueAnimator widthAnimator = ValueAnimator.ofInt(startWidth, endWidth);
        widthAnimator.setDuration(250);
        widthAnimator.setInterpolator(new DecelerateInterpolator());
        widthAnimator.addUpdateListener(animation -> {
            ViewGroup.LayoutParams params = railContainer.getLayoutParams();
            params.width = (int) animation.getAnimatedValue();
            railContainer.setLayoutParams(params);
        });
        widthAnimator.start();

        // Update label visibility
        navigationRail.setLabelVisibilityMode(
                expanded
                        ? NavigationBarView.LABEL_VISIBILITY_LABELED
                        : NavigationBarView.LABEL_VISIBILITY_UNLABELED
        );

        // Animate scrim fade
        if (scrimView != null) {
            if (expanded) {
                scrimView.setAlpha(0f);
                scrimView.setVisibility(View.VISIBLE);
                scrimView.animate()
                        .alpha(1f)
                        .setDuration(250)
                        .start();
            } else {
                scrimView.animate()
                        .alpha(0f)
                        .setDuration(200)
                        .withEndAction(() -> scrimView.setVisibility(View.GONE))
                        .start();
            }
        }
    }
}
