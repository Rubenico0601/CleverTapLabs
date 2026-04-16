package com.example.clevertaplab;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.VariableCallback;
import com.clevertap.android.sdk.variables.callbacks.VariablesChangedCallback;

import java.util.ArrayList;
import java.util.List;

/**
 * ThemeManager handles dynamic theming via CleverTap Remote Config.
 *
 * Only fetches 'theme_name' from CleverTap and automatically applies
 * the corresponding preset theme colors locally.
 *
 * Supported themes:
 * - general (default app theme)
 * - christmas
 * - new_year
 * - halloween
 * - easter
 * - valentines
 * - diwali
 * - holi
 * - chinese_new_year
 */
public class ThemeManager {

    private static final String TAG = "CT_THEME";
    private static ThemeManager instance;

    private CleverTapAPI cleverTap;
    private Context context;

    // Only fetch theme_name from CleverTap
    private Var<String> varThemeName;

    // Feature flag variables
    private Var<Boolean> varEnableRatings;
    private Var<Boolean> varEnableShare;
    private Var<Boolean> varEnableReferFriend;

    // Current theme values (applied locally based on theme_name)
    private String currentThemeName = "general";
    private String primaryColor = "#6366F1";
    private String primaryDarkColor = "#4F46E5";
    private String primaryLightColor = "#E0E7FF";
    private String accentColor = "#6366F1";
    private String gradientStartColor = "#6366F1";
    private String gradientCenterColor = "#7C3AED";
    private String gradientEndColor = "#8B5CF6";
    private String greetingTitle = "Welcome!";
    private String greetingMessage = "Explore our features";
    private String themeIconUrl = "";
    private boolean showGreeting = false;
    private boolean showSpecialEffects = false;

    // Listeners
    private List<ThemeChangeListener> listeners = new ArrayList<>();

    public interface ThemeChangeListener {
        void onThemeChanged(String themeName);
    }

    private ThemeManager() {}

    public static synchronized ThemeManager getInstance() {
        if (instance == null) {
            instance = new ThemeManager();
        }
        return instance;
    }

    /**
     * Initialize the ThemeManager with CleverTap instance
     */
    public void init(Context context, CleverTapAPI cleverTap) {
        this.context = context.getApplicationContext();
        this.cleverTap = cleverTap;

        if (cleverTap == null) {
            Log.e(TAG, "CleverTap instance is null, cannot initialize ThemeManager");
            return;
        }

        defineVariables();
        setupCallbacks();

        Log.d(TAG, "ThemeManager initialized");
    }

    /**
     * Define only theme_name variable - colors are applied locally based on this value
     */
    private void defineVariables() {
        // Only fetch theme_name from CleverTap
        varThemeName = cleverTap.defineVariable("CTLabs.theme_name", "general");
        Log.d(TAG, "Variable 'theme_name' defined");

        // Feature flag variables (default: disabled)
        varEnableRatings = cleverTap.defineVariable("CTLabs.enable_ratings", false);
        varEnableShare = cleverTap.defineVariable("CTLabs.enable_share", false);
        varEnableReferFriend = cleverTap.defineVariable("CTLabs.enable_refer_friend", false);
        Log.d(TAG, "Feature flag variables defined");
    }

    /**
     * Setup callbacks for variable changes
     */
    private void setupCallbacks() {
        // Listen to all variables changed
        cleverTap.addVariablesChangedCallback(new VariablesChangedCallback() {
            @Override
            public void variablesChanged() {
                Log.d(TAG, "Variables changed callback triggered");
                applyThemeFromName(varThemeName.value());
                notifyListeners();
            }
        });

        // Individual variable callback for theme name
        varThemeName.addValueChangedCallback(new VariableCallback<String>() {
            @Override
            public void onValueChanged(Var<String> variable) {
                String newTheme = variable.value();
                Log.d(TAG, "Theme name changed to: " + newTheme);
                applyThemeFromName(newTheme);
                notifyListeners();
            }
        });
    }

    /**
     * Apply all theme colors based on the theme name
     */
    private void applyThemeFromName(String themeName) {
        if (themeName == null || themeName.isEmpty()) {
            themeName = "general";
        }

        currentThemeName = themeName.toLowerCase();
        Log.d(TAG, "Applying theme: " + currentThemeName);

        switch (currentThemeName) {
            case "christmas":
                primaryColor = "#DC2626";
                primaryDarkColor = "#991B1B";
                primaryLightColor = "#FEE2E2";
                accentColor = "#16A34A";
                gradientStartColor = "#DC2626";
                gradientCenterColor = "#991B1B";
                gradientEndColor = "#16A34A";
                greetingTitle = "Merry Christmas!";
                greetingMessage = "Wishing you joy and happiness";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/4213/4213958.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "new_year":
                primaryColor = "#F59E0B";
                primaryDarkColor = "#D97706";
                primaryLightColor = "#FEF3C7";
                accentColor = "#FBBF24";
                gradientStartColor = "#F59E0B";
                gradientCenterColor = "#D97706";
                gradientEndColor = "#92400E";
                greetingTitle = "Happy New Year!";
                greetingMessage = "Cheers to new beginnings";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/3993/3993730.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "halloween":
                primaryColor = "#F97316";
                primaryDarkColor = "#C2410C";
                primaryLightColor = "#FFEDD5";
                accentColor = "#7C3AED";
                gradientStartColor = "#F97316";
                gradientCenterColor = "#7C3AED";
                gradientEndColor = "#1F2937";
                greetingTitle = "Happy Halloween!";
                greetingMessage = "Trick or Treat!";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/1751/1751386.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "valentines":
                primaryColor = "#EC4899";
                primaryDarkColor = "#BE185D";
                primaryLightColor = "#FCE7F3";
                accentColor = "#F43F5E";
                gradientStartColor = "#EC4899";
                gradientCenterColor = "#F43F5E";
                gradientEndColor = "#BE185D";
                greetingTitle = "Happy Valentine's Day!";
                greetingMessage = "Spread the love";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/833/833472.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "easter":
                primaryColor = "#A855F7";
                primaryDarkColor = "#7C3AED";
                primaryLightColor = "#F3E8FF";
                accentColor = "#FBBF24";
                gradientStartColor = "#A855F7";
                gradientCenterColor = "#EC4899";
                gradientEndColor = "#FBBF24";
                greetingTitle = "Happy Easter!";
                greetingMessage = "Hop into spring";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/4095/4095770.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "diwali":
                primaryColor = "#F59E0B";
                primaryDarkColor = "#B45309";
                primaryLightColor = "#FEF3C7";
                accentColor = "#7C3AED";
                gradientStartColor = "#F59E0B";
                gradientCenterColor = "#D97706";
                gradientEndColor = "#7C3AED";
                greetingTitle = "Happy Diwali!";
                greetingMessage = "Festival of Lights";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/3656/3656855.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "holi":
                primaryColor = "#EC4899";
                primaryDarkColor = "#BE185D";
                primaryLightColor = "#FCE7F3";
                accentColor = "#10B981";
                gradientStartColor = "#EC4899";
                gradientCenterColor = "#8B5CF6";
                gradientEndColor = "#10B981";
                greetingTitle = "Happy Holi!";
                greetingMessage = "Festival of Colors";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/1973/1973408.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "chinese_new_year":
                primaryColor = "#DC2626";
                primaryDarkColor = "#991B1B";
                primaryLightColor = "#FEE2E2";
                accentColor = "#F59E0B";
                gradientStartColor = "#DC2626";
                gradientCenterColor = "#B91C1C";
                gradientEndColor = "#F59E0B";
                greetingTitle = "Happy New Year!";
                greetingMessage = "Gong Xi Fa Cai";
                themeIconUrl = "https://cdn-icons-png.flaticon.com/128/2529/2529809.png";
                showGreeting = true;
                showSpecialEffects = true;
                break;

            case "general":
            default:
                primaryColor = "#6366F1";
                primaryDarkColor = "#4F46E5";
                primaryLightColor = "#E0E7FF";
                accentColor = "#6366F1";
                gradientStartColor = "#6366F1";
                gradientCenterColor = "#7C3AED";
                gradientEndColor = "#8B5CF6";
                greetingTitle = "Welcome!";
                greetingMessage = "Explore our features";
                themeIconUrl = "";
                showGreeting = false;
                showSpecialEffects = false;
                break;
        }

        Log.d(TAG, "Theme applied - Name: " + currentThemeName +
                   ", Primary: " + primaryColor +
                   ", Greeting: " + showGreeting);
    }

    /**
     * Fetch latest variables from CleverTap
     */
    public void fetchVariables(FetchCallback callback) {
        if (cleverTap == null) {
            if (callback != null) callback.onFetchComplete(false);
            return;
        }

        cleverTap.fetchVariables(isSuccess -> {
            Log.d(TAG, "Fetch variables result: " + isSuccess);
            if (isSuccess) {
                String fetchedTheme = varThemeName.value();
                Log.d(TAG, "Fetched theme_name: " + fetchedTheme);
                applyThemeFromName(fetchedTheme);
                notifyListeners();
            }
            if (callback != null) callback.onFetchComplete(isSuccess);
        });
    }

    /**
     * Sync variables (debug mode only)
     * This sends variable definitions to CleverTap dashboard
     */
    public void syncVariables() {
        Log.d(TAG, "syncVariables() called");
        if (cleverTap == null) {
            Log.e(TAG, "Cannot sync - CleverTap instance is NULL");
            return;
        }
        Log.d(TAG, "Calling cleverTap.syncVariables()...");
        cleverTap.syncVariables();
        Log.d(TAG, "syncVariables() completed - check CleverTap dashboard for 'theme_name' variable");
    }

    // ==================== GETTERS ====================

    public String getCurrentThemeName() {
        return currentThemeName;
    }

    public boolean isGeneralTheme() {
        return "general".equalsIgnoreCase(currentThemeName);
    }

    public int getPrimaryColor() {
        return parseColor(primaryColor, Color.parseColor("#6366F1"));
    }

    public int getPrimaryDarkColor() {
        return parseColor(primaryDarkColor, Color.parseColor("#4F46E5"));
    }

    public int getPrimaryLightColor() {
        return parseColor(primaryLightColor, Color.parseColor("#E0E7FF"));
    }

    public int getAccentColor() {
        return parseColor(accentColor, Color.parseColor("#6366F1"));
    }

    public int getGradientStartColor() {
        return parseColor(gradientStartColor, Color.parseColor("#6366F1"));
    }

    public int getGradientCenterColor() {
        return parseColor(gradientCenterColor, Color.parseColor("#7C3AED"));
    }

    public int getGradientEndColor() {
        return parseColor(gradientEndColor, Color.parseColor("#8B5CF6"));
    }

    public String getGreetingTitle() {
        return greetingTitle;
    }

    public String getGreetingMessage() {
        return greetingMessage;
    }

    public String getThemeIconUrl() {
        return themeIconUrl;
    }

    public boolean shouldShowGreeting() {
        return showGreeting;
    }

    public boolean shouldShowSpecialEffects() {
        return showSpecialEffects;
    }

    /**
     * Create a gradient drawable with current theme colors
     */
    public GradientDrawable createGradientDrawable(float cornerRadius) {
        GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{
                        getGradientStartColor(),
                        getGradientCenterColor(),
                        getGradientEndColor()
                }
        );
        gradient.setCornerRadius(cornerRadius);
        return gradient;
    }

    // ==================== FEATURE FLAGS ====================

    public boolean isRatingsEnabled() {
        return varEnableRatings != null && Boolean.TRUE.equals(varEnableRatings.value());
    }

    public boolean isShareEnabled() {
        return varEnableShare != null && Boolean.TRUE.equals(varEnableShare.value());
    }

    public boolean isReferFriendEnabled() {
        return varEnableReferFriend != null && Boolean.TRUE.equals(varEnableReferFriend.value());
    }

    // ==================== HELPERS ====================

    private int parseColor(String colorString, int defaultColor) {
        if (colorString == null || colorString.isEmpty()) {
            return defaultColor;
        }
        try {
            return Color.parseColor(colorString);
        } catch (IllegalArgumentException e) {
            Log.e(TAG, "Invalid color: " + colorString);
            return defaultColor;
        }
    }

    // ==================== LISTENERS ====================

    public void addThemeChangeListener(ThemeChangeListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeThemeChangeListener(ThemeChangeListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners() {
        for (ThemeChangeListener listener : listeners) {
            listener.onThemeChanged(currentThemeName);
        }
    }

    // ==================== CALLBACKS ====================

    public interface FetchCallback {
        void onFetchComplete(boolean success);
    }

    // ==================== AVAILABLE THEMES ====================

    /**
     * Returns list of available theme names
     */
    public static String[] getAvailableThemes() {
        return new String[]{
            "general",
            "christmas",
            "new_year",
            "halloween",
            "valentines",
            "easter",
            "diwali",
            "holi",
            "chinese_new_year"
        };
    }
}
