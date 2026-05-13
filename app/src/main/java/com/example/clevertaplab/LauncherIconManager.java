package com.example.clevertaplab;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.VariableCallback;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Switches the app's launcher icon between pre-bundled variants based on
 * the CleverTap PE variable "CTLabs.icon_variant".
 *
 * The actual switch is applied when the app goes to background (ON_STOP)
 * so the OS does not kill the user's task while they are mid-flow.
 */
public class LauncherIconManager {

    private static final String TAG = "CT_ICON";
    private static final String VARIABLE_NAME = "CTLabs.icon_variant";
    private static final String DEFAULT_VARIANT = "default";

    private static LauncherIconManager instance;

    private Context appContext;
    private CleverTapAPI cleverTap;
    private Var<String> varIconVariant;

    // Variant key (as set in PE dashboard) -> activity-alias name in AndroidManifest
    private final Map<String, String> aliasByVariant = new LinkedHashMap<>();

    private LauncherIconManager() {
        aliasByVariant.put("default",   ".IconAliasDefault");
        aliasByVariant.put("halloween", ".IconAliasHalloween");
        aliasByVariant.put("diwali",    ".IconAliasDiwali");
        aliasByVariant.put("christmas", ".IconAliasChristmas");
    }

    public static synchronized LauncherIconManager getInstance() {
        if (instance == null) instance = new LauncherIconManager();
        return instance;
    }

    public void init(Context context, CleverTapAPI cleverTap) {
        this.appContext = context.getApplicationContext();
        this.cleverTap = cleverTap;

        if (cleverTap == null) {
            Log.e(TAG, "CleverTap is null, cannot init LauncherIconManager");
            return;
        }

        varIconVariant = cleverTap.defineVariable(VARIABLE_NAME, DEFAULT_VARIANT);
        Log.d(TAG, "Variable defined: " + VARIABLE_NAME + " (default=" + DEFAULT_VARIANT + ")");

        varIconVariant.addValueChangedCallback(new VariableCallback<String>() {
            @Override
            public void onValueChanged(Var<String> variable) {
                Log.d(TAG, "icon_variant value received: '" + variable.value()
                        + "' — will apply when app goes to background");
            }
        });

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                applyPendingVariant();
            }
        });
    }

    public void syncVariables() {
        if (cleverTap != null) {
            cleverTap.syncVariables();
            Log.d(TAG, "syncVariables() called — check dashboard for " + VARIABLE_NAME);
        }
    }

    private void applyPendingVariant() {
        if (appContext == null || varIconVariant == null) return;

        String target = varIconVariant.value();
        if (target == null || target.isEmpty()) target = DEFAULT_VARIANT;
        target = target.toLowerCase();

        if (!aliasByVariant.containsKey(target)) {
            Log.w(TAG, "Unknown variant '" + target + "', falling back to '" + DEFAULT_VARIANT + "'");
            target = DEFAULT_VARIANT;
        }

        String targetAlias = aliasByVariant.get(target);
        String pkg = appContext.getPackageName();
        PackageManager pm = appContext.getPackageManager();

        // Pass 1 — enable the target FIRST so there is always at least one
        // launcher entry visible while we flip the others.
        setComponentState(pm, pkg, targetAlias, true);

        // Pass 2 — disable every other variant.
        for (String aliasName : aliasByVariant.values()) {
            if (!aliasName.equals(targetAlias)) {
                setComponentState(pm, pkg, aliasName, false);
            }
        }

        Log.d(TAG, "Launcher icon variant applied: " + target);
    }

    private void setComponentState(PackageManager pm, String pkg, String aliasSuffix, boolean enable) {
        ComponentName cn = new ComponentName(pkg, pkg + aliasSuffix);
        int desired = enable
                ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;

        if (pm.getComponentEnabledSetting(cn) == desired) return;

        pm.setComponentEnabledSetting(cn, desired, PackageManager.DONT_KILL_APP);
        Log.d(TAG, aliasSuffix + " -> " + (enable ? "ENABLED" : "DISABLED"));
    }
}
