package com.example.clevertaplab;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.variables.Var;
import com.clevertap.android.sdk.variables.callbacks.VariableCallback;

/**
 * PE-driven launcher icon switcher. Reads the variable "CTLabs.icon_variant"
 * and applies the alias swap when the app goes to background (ON_STOP) so the
 * OS does not kill the user's task while they are mid-flow.
 *
 * For accounts without the PE add-on, see {@link LauncherIconNDController}
 * which performs the same swap driven by a Native Display custom KV payload.
 */
public class LauncherIconManager {

    private static final String TAG = "CT_ICON";
    private static final String VARIABLE_NAME = "CTLabs.icon_variant";

    private static LauncherIconManager instance;

    private Context appContext;
    private CleverTapAPI cleverTap;
    private Var<String> varIconVariant;

    private LauncherIconManager() {}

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

        varIconVariant = cleverTap.defineVariable(VARIABLE_NAME, LauncherIconApplier.DEFAULT_VARIANT);
        Log.d(TAG, "Variable defined: " + VARIABLE_NAME + " (default=" + LauncherIconApplier.DEFAULT_VARIANT + ")");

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
        LauncherIconApplier.apply(appContext, varIconVariant.value());
    }
}
