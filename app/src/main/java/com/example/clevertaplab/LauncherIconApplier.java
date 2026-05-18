package com.example.clevertaplab;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared alias map + apply logic for launcher-icon variant switching.
 * Used by both the PE-driven and Native-Display-driven controllers so they
 * cannot drift out of sync.
 */
final class LauncherIconApplier {

    private static final String TAG = "CT_ICON";
    static final String DEFAULT_VARIANT = "default";

    // Variant key -> activity-alias suffix in AndroidManifest
    private static final Map<String, String> ALIAS_BY_VARIANT;
    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("default",   ".IconAliasDefault");
        m.put("halloween", ".IconAliasHalloween");
        m.put("diwali",    ".IconAliasDiwali");
        m.put("christmas", ".IconAliasChristmas");
        ALIAS_BY_VARIANT = Collections.unmodifiableMap(m);
    }

    private LauncherIconApplier() {}

    static boolean isKnownVariant(String variant) {
        return variant != null && ALIAS_BY_VARIANT.containsKey(variant.toLowerCase());
    }

    static void apply(Context appContext, String requestedVariant) {
        if (appContext == null) return;

        String target = (requestedVariant == null || requestedVariant.isEmpty())
                ? DEFAULT_VARIANT
                : requestedVariant.toLowerCase();

        if (!ALIAS_BY_VARIANT.containsKey(target)) {
            Log.w(TAG, "Unknown variant '" + target + "', falling back to '" + DEFAULT_VARIANT + "'");
            target = DEFAULT_VARIANT;
        }

        String targetAlias = ALIAS_BY_VARIANT.get(target);
        String pkg = appContext.getPackageName();
        PackageManager pm = appContext.getPackageManager();

        // Enable target first so a launcher entry is always present while we flip others.
        setComponentState(pm, pkg, targetAlias, true);
        for (String aliasName : ALIAS_BY_VARIANT.values()) {
            if (!aliasName.equals(targetAlias)) {
                setComponentState(pm, pkg, aliasName, false);
            }
        }

        Log.d(TAG, "Launcher icon variant applied: " + target);
    }

    private static void setComponentState(PackageManager pm, String pkg, String aliasSuffix, boolean enable) {
        ComponentName cn = new ComponentName(pkg, pkg + aliasSuffix);
        int desired = enable
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;

        if (pm.getComponentEnabledSetting(cn) == desired) return;

        pm.setComponentEnabledSetting(cn, desired, PackageManager.DONT_KILL_APP);
        Log.d(TAG, aliasSuffix + " -> " + (enable ? "ENABLED" : "DISABLED"));
    }
}
