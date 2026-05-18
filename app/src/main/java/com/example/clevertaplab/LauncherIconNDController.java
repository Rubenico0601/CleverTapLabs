package com.example.clevertaplab;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Native-Display-driven launcher icon switcher. For accounts without the PE
 * add-on, the campaign ships a display unit whose custom KV pairs carry the
 * variant decision:
 *
 *   ct_action       = "set_launcher_icon"   (filter — ignored otherwise)
 *   ct_icon_variant = "default" | "halloween" | "diwali" | "christmas"
 *
 * If multiple matching units are present the LAST one in the array wins, which
 * matches CleverTap's own ordering (most-recently-delivered last).
 *
 * The actual icon swap runs on ON_STOP, same as {@link LauncherIconManager},
 * so we never trigger a task kill while the user is mid-flow.
 */
public class LauncherIconNDController implements DisplayUnitListener {

    private static final String TAG = "CT_ICON_ND";

    private static final String KV_ACTION = "ct_action";
    private static final String KV_VARIANT = "ct_icon_variant";
    private static final String ACTION_VALUE = "set_launcher_icon";

    private static LauncherIconNDController instance;

    private Context appContext;
    private CleverTapAPI cleverTap;

    /** Variant pulled from the most recent matching display unit. Null until one arrives. */
    private volatile String pendingVariant;

    private LauncherIconNDController() {}

    public static synchronized LauncherIconNDController getInstance() {
        if (instance == null) instance = new LauncherIconNDController();
        return instance;
    }

    public void init(Context context, CleverTapAPI cleverTap) {
        this.appContext = context.getApplicationContext();
        this.cleverTap = cleverTap;

        if (cleverTap == null) {
            Log.e(TAG, "CleverTap is null, cannot init LauncherIconNDController");
            return;
        }

        DisplayUnitDispatcher.getInstance().subscribe(this);

        // Cold-start: units delivered before subscription are queryable via getAllDisplayUnits().
        ArrayList<CleverTapDisplayUnit> existing = cleverTap.getAllDisplayUnits();
        if (existing != null && !existing.isEmpty()) {
            Log.d(TAG, "Scanning " + existing.size() + " pre-existing display units on init");
            scanForVariant(existing);
        }

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                applyPendingVariant();
            }
        });

        Log.d(TAG, "Initialized — listening for display units with " + KV_ACTION + "=" + ACTION_VALUE);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        scanForVariant(units);
    }

    private void scanForVariant(ArrayList<CleverTapDisplayUnit> units) {
        if (units == null || units.isEmpty()) return;

        String latest = null;
        String latestUnitId = null;
        for (CleverTapDisplayUnit unit : units) {
            HashMap<String, String> kv = unit.getCustomExtras();
            if (kv == null) continue;
            if (!ACTION_VALUE.equals(kv.get(KV_ACTION))) continue;

            String variant = kv.get(KV_VARIANT);
            if (LauncherIconApplier.isKnownVariant(variant)) {
                latest = variant;
                latestUnitId = unit.getUnitID();
            } else if (variant != null) {
                Log.w(TAG, "Ignoring unknown variant '" + variant + "' from unit " + unit.getUnitID());
            }
        }

        if (latest != null) {
            pendingVariant = latest;
            Log.d(TAG, "Pending variant set to '" + latest + "' from unit " + latestUnitId
                    + " — will apply on next background");
        }
    }

    private void applyPendingVariant() {
        if (appContext == null || pendingVariant == null) return;
        LauncherIconApplier.apply(appContext, pendingVariant);
    }
}
