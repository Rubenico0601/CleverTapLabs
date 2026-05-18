package com.example.clevertaplab;

import android.util.Log;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;

import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * App-scoped fan-out for {@link DisplayUnitListener}. CleverTap exposes only a
 * single setter ({@code setDisplayUnitListener}), so any component that calls
 * it directly will silently steal the slot from the others. This dispatcher
 * owns the slot for the process lifetime; everything else subscribes here.
 */
public final class DisplayUnitDispatcher implements DisplayUnitListener {

    private static final String TAG = "CT_ND_DISPATCH";

    private static DisplayUnitDispatcher instance;

    private final CopyOnWriteArrayList<DisplayUnitListener> subscribers = new CopyOnWriteArrayList<>();

    private DisplayUnitDispatcher() {}

    public static synchronized DisplayUnitDispatcher getInstance() {
        if (instance == null) instance = new DisplayUnitDispatcher();
        return instance;
    }

    /** Install this dispatcher as the sole listener on the CleverTap instance. */
    public void install(CleverTapAPI cleverTap) {
        if (cleverTap == null) {
            Log.e(TAG, "Cannot install: CleverTap instance is null");
            return;
        }
        cleverTap.setDisplayUnitListener(this);
        Log.d(TAG, "Dispatcher installed as DisplayUnitListener");
    }

    public void subscribe(DisplayUnitListener listener) {
        if (listener != null && !subscribers.contains(listener)) {
            subscribers.add(listener);
        }
    }

    public void unsubscribe(DisplayUnitListener listener) {
        subscribers.remove(listener);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        Log.d(TAG, "Fan-out: " + (units == null ? 0 : units.size()) + " units to "
                + subscribers.size() + " subscribers");
        for (DisplayUnitListener l : subscribers) {
            try {
                l.onDisplayUnitsLoaded(units);
            } catch (Exception e) {
                Log.e(TAG, "Subscriber threw: " + l.getClass().getSimpleName(), e);
            }
        }
    }
}
