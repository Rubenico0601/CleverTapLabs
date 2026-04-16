package com.example.clevertaplab;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.clevertap.android.sdk.CleverTapAPI;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

/**
 * ProductExperienceFragment demonstrates CleverTap Remote Config
 * for dynamic theme management based on global celebrations.
 */
public class ProductExperienceFragment extends Fragment implements ThemeManager.ThemeChangeListener {

    private static final String TAG = "CT_PRODUCT_EXP";

    // Views
    private LinearLayout headerGradient;
    private LinearLayout greetingGradient;
    private MaterialCardView greetingCard;
    private TextView tvCurrentTheme;
    private TextView tvGreetingTitle;
    private TextView tvGreetingMessage;
    private ImageView ivGreetingIcon;
    private ImageView ivHeaderIcon;
    private View swatchPrimary;
    private View swatchPrimaryDark;
    private View swatchPrimaryLight;
    private View swatchAccent;
    private View gradientPreview;
    private View themeIndicator;
    private View sectionIndicator1;
    private View sectionIndicator2;
    private View sectionIndicator3;
    private MaterialButton btnFetchConfig;
    private MaterialButton btnSyncVariables;

    // Feature Flag views
    private MaterialButton btnRateUs;
    private MaterialButton btnShareApp;
    private MaterialButton btnReferFriend;
    private TextView tvRateUsStatus;
    private TextView tvShareStatus;
    private TextView tvReferStatus;
    private View sectionIndicator4;

    private ThemeManager themeManager;
    private CleverTapAPI cleverTap;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_product_experience, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        cleverTap = CleverTapAPI.getDefaultInstance(requireContext());
        themeManager = ThemeManager.getInstance();

        // Initialize ThemeManager if not already done
        if (cleverTap != null) {
            themeManager.init(requireContext(), cleverTap);
        }

        initViews(view);
        setupClickListeners();

        // Register for theme changes
        themeManager.addThemeChangeListener(this);

        // Apply current theme
        updateUI();

        Log.d(TAG, "ProductExperienceFragment initialized");
    }

    private void initViews(View view) {
        // Header
        headerGradient = view.findViewById(R.id.headerGradient);
        ivHeaderIcon = view.findViewById(R.id.ivHeaderIcon);
        tvCurrentTheme = view.findViewById(R.id.tvCurrentTheme);
        themeIndicator = view.findViewById(R.id.themeIndicator);

        // Greeting Card
        greetingCard = view.findViewById(R.id.greetingCard);
        greetingGradient = view.findViewById(R.id.greetingGradient);
        tvGreetingTitle = view.findViewById(R.id.tvGreetingTitle);
        tvGreetingMessage = view.findViewById(R.id.tvGreetingMessage);
        ivGreetingIcon = view.findViewById(R.id.ivGreetingIcon);

        // Action Buttons
        btnFetchConfig = view.findViewById(R.id.btnFetchConfig);
        btnSyncVariables = view.findViewById(R.id.btnSyncVariables);

        // Color Swatches
        swatchPrimary = view.findViewById(R.id.swatchPrimary);
        swatchPrimaryDark = view.findViewById(R.id.swatchPrimaryDark);
        swatchPrimaryLight = view.findViewById(R.id.swatchPrimaryLight);
        swatchAccent = view.findViewById(R.id.swatchAccent);
        gradientPreview = view.findViewById(R.id.gradientPreview);

        // Section Indicators
        sectionIndicator1 = view.findViewById(R.id.sectionIndicator1);
        sectionIndicator2 = view.findViewById(R.id.sectionIndicator2);
        sectionIndicator3 = view.findViewById(R.id.sectionIndicator3);
        sectionIndicator4 = view.findViewById(R.id.sectionIndicator4);

        // Feature Flag Buttons
        btnRateUs = view.findViewById(R.id.btnRateUs);
        btnShareApp = view.findViewById(R.id.btnShareApp);
        btnReferFriend = view.findViewById(R.id.btnReferFriend);
        tvRateUsStatus = view.findViewById(R.id.tvRateUsStatus);
        tvShareStatus = view.findViewById(R.id.tvShareStatus);
        tvReferStatus = view.findViewById(R.id.tvReferStatus);
    }

    private void setupClickListeners() {
        btnFetchConfig.setOnClickListener(v -> fetchRemoteConfig());
        btnSyncVariables.setOnClickListener(v -> syncVariables());

        btnRateUs.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Rate Us clicked! Opening store...", Toast.LENGTH_SHORT).show());
        btnShareApp.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Share App clicked! Opening share sheet...", Toast.LENGTH_SHORT).show());
        btnReferFriend.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Refer a Friend clicked! Generating referral link...", Toast.LENGTH_SHORT).show());
    }

    private void fetchRemoteConfig() {
        btnFetchConfig.setEnabled(false);
        btnFetchConfig.setText("Fetching...");

        themeManager.fetchVariables(success -> {
            if (getActivity() == null) return;

            getActivity().runOnUiThread(() -> {
                btnFetchConfig.setEnabled(true);
                btnFetchConfig.setText("Fetch Remote Config");

                if (success) {
                    Toast.makeText(requireContext(), "Config fetched successfully!", Toast.LENGTH_SHORT).show();
                    updateUI();
                } else {
                    Toast.makeText(requireContext(), "Failed to fetch config", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void syncVariables() {
        Log.d(TAG, "Sync button clicked");
        if (themeManager == null) {
            Log.e(TAG, "ThemeManager is null!");
            Toast.makeText(requireContext(), "Error: ThemeManager not initialized", Toast.LENGTH_SHORT).show();
            return;
        }
        if (cleverTap == null) {
            Log.e(TAG, "CleverTap is null!");
            Toast.makeText(requireContext(), "Error: CleverTap not initialized", Toast.LENGTH_SHORT).show();
            return;
        }
        themeManager.syncVariables();
        Toast.makeText(requireContext(), "Variables synced - check dashboard", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onThemeChanged(String themeName) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(this::updateUI);
    }

    private void updateUI() {
        if (themeManager == null || getContext() == null) return;

        String themeName = themeManager.getCurrentThemeName();
        Log.d(TAG, "Updating UI for theme: " + themeName);

        // Update theme badge
        tvCurrentTheme.setText("Theme: " + formatThemeName(themeName));

        // Update header gradient
        updateHeaderGradient();

        // Update color swatches
        updateColorSwatches();

        // Update section indicators
        updateSectionIndicators();

        // Update button colors
        updateButtonColors();

        // Show/hide greeting card
        updateGreetingCard();

        // Update feature flag buttons
        updateFeatureFlags();
    }

    private void updateHeaderGradient() {
        GradientDrawable gradient = themeManager.createGradientDrawable(
                getResources().getDimension(R.dimen.card_radius));
        headerGradient.setBackground(gradient);

        // Update theme indicator color
        GradientDrawable indicatorBg = new GradientDrawable();
        indicatorBg.setShape(GradientDrawable.OVAL);
        indicatorBg.setColor(Color.WHITE);
        themeIndicator.setBackground(indicatorBg);

        // Tint header icon with accent color
        ivHeaderIcon.setColorFilter(themeManager.getPrimaryColor());
    }

    private void updateColorSwatches() {
        swatchPrimary.setBackgroundColor(themeManager.getPrimaryColor());
        swatchPrimaryDark.setBackgroundColor(themeManager.getPrimaryDarkColor());
        swatchPrimaryLight.setBackgroundColor(themeManager.getPrimaryLightColor());
        swatchAccent.setBackgroundColor(themeManager.getAccentColor());

        // Update gradient preview
        GradientDrawable previewGradient = themeManager.createGradientDrawable(
                getResources().getDimension(R.dimen.button_radius));
        gradientPreview.setBackground(previewGradient);
    }

    private void updateSectionIndicators() {
        GradientDrawable indicatorDrawable = new GradientDrawable();
        indicatorDrawable.setShape(GradientDrawable.RECTANGLE);
        indicatorDrawable.setCornerRadius(4f);
        indicatorDrawable.setColor(themeManager.getPrimaryColor());

        // Clone for each indicator
        sectionIndicator1.setBackground(indicatorDrawable.getConstantState().newDrawable().mutate());
        sectionIndicator2.setBackground(indicatorDrawable.getConstantState().newDrawable().mutate());
        sectionIndicator3.setBackground(indicatorDrawable.getConstantState().newDrawable().mutate());
    }

    private void updateButtonColors() {
        // Primary button
        btnFetchConfig.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(themeManager.getPrimaryColor()));

        // Secondary button
        btnSyncVariables.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(themeManager.getPrimaryLightColor()));
        btnSyncVariables.setTextColor(themeManager.getPrimaryColor());
        btnSyncVariables.setIconTint(
                android.content.res.ColorStateList.valueOf(themeManager.getPrimaryColor()));
    }

    private void updateGreetingCard() {
        if (themeManager.shouldShowGreeting()) {
            greetingCard.setVisibility(View.VISIBLE);

            // Set greeting text
            tvGreetingTitle.setText(themeManager.getGreetingTitle());
            tvGreetingMessage.setText(themeManager.getGreetingMessage());

            // Set greeting gradient
            GradientDrawable greetingBg = themeManager.createGradientDrawable(
                    getResources().getDimension(R.dimen.card_radius));
            greetingGradient.setBackground(greetingBg);

            // Load theme icon if available
            String iconUrl = themeManager.getThemeIconUrl();
            if (iconUrl != null && !iconUrl.isEmpty()) {
                ivGreetingIcon.setColorFilter(null);
                Glide.with(this)
                        .load(iconUrl)
                        .placeholder(R.drawable.ic_celebration)
                        .error(R.drawable.ic_celebration)
                        .into(ivGreetingIcon);
            } else {
                // Use default celebration icon with white tint
                ivGreetingIcon.setImageResource(R.drawable.ic_celebration);
                ivGreetingIcon.setColorFilter(Color.WHITE);
            }

        } else {
            greetingCard.setVisibility(View.GONE);
        }
    }

    private void updateFeatureFlags() {
        boolean ratingsEnabled = themeManager.isRatingsEnabled();
        boolean shareEnabled = themeManager.isShareEnabled();
        boolean referEnabled = themeManager.isReferFriendEnabled();

        btnRateUs.setEnabled(ratingsEnabled);
        btnRateUs.setAlpha(ratingsEnabled ? 1.0f : 0.5f);
        tvRateUsStatus.setText("Variable: CTLabs.enable_ratings = " + ratingsEnabled);

        btnShareApp.setEnabled(shareEnabled);
        btnShareApp.setAlpha(shareEnabled ? 1.0f : 0.5f);
        tvShareStatus.setText("Variable: CTLabs.enable_share = " + shareEnabled);

        btnReferFriend.setEnabled(referEnabled);
        btnReferFriend.setAlpha(referEnabled ? 1.0f : 0.5f);
        tvReferStatus.setText("Variable: CTLabs.enable_refer_friend = " + referEnabled);

        // Update section indicator with theme color
        sectionIndicator4.setBackground(sectionIndicator1.getBackground().getConstantState().newDrawable().mutate());
    }

    private String formatThemeName(String themeName) {
        if (themeName == null || themeName.isEmpty()) return "General";

        // Convert snake_case to Title Case
        String[] words = themeName.toLowerCase().split("_");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (result.length() > 0) result.append(" ");
            result.append(Character.toUpperCase(word.charAt(0)))
                  .append(word.substring(1));
        }
        return result.toString();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (themeManager != null) {
            themeManager.removeThemeChangeListener(this);
        }
    }
}
