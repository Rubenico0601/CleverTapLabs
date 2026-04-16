package com.example.clevertaplab;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.clevertap.android.sdk.CleverTapAPI;

public class InAppFragment extends Fragment {

    private static final String TAG = "CT_INAPP";
    private boolean eventFired = false;

    public InAppFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        // Make sure you have this layout file:
        // res/layout/fragment_inapp.xml
        return inflater.inflate(R.layout.activity_in_app, container, false);
    }

    @Override
    public void onResume() {
        super.onResume();

        // Fire event only once per fragment instance
        if (eventFired) {
            Log.d(TAG, "ShowInAppMessage already fired for this fragment instance, skipping");
            return;
        }
        eventFired = true;

        CleverTapAPI cleverTap = CleverTapAPI.getDefaultInstance(requireContext());
        if (cleverTap == null) {
            Log.e(TAG, "CleverTap instance is NULL in InAppFragment");
            return;
        }

        // ✅ Trigger event to show your Custom Code In-App campaign
        cleverTap.pushEvent("ShowInAppMessage");
        Log.d(TAG, "Event fired: ShowInAppMessage");
    }
}
