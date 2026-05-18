package com.example.clevertaplab;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for displaying CleverTap Native Display units.
 * Implements DisplayUnitListener to receive display units when campaigns are triggered.
 */
public class NativeDisplayFragment extends Fragment implements DisplayUnitListener {

    private static final String TAG = "CT_NATIVE_DISPLAY";

    private CleverTapAPI cleverTap;

    // Views
    private TextView tvUnitCount;
    private TextView tvStatus;
    private TextInputEditText etEventName;
    private MaterialButton btnTriggerEvent;
    private MaterialButton btnRefresh;
    private LinearLayout displayUnitsContainer;
    private RecyclerView recyclerDisplayUnits;
    private MaterialCardView emptyStateCard;

    // Data
    private NativeDisplayAdapter adapter;
    private List<CleverTapDisplayUnit> displayUnits = new ArrayList<>();

    public NativeDisplayFragment() {
        // Required empty constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_native_display, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize views
        tvUnitCount = view.findViewById(R.id.tvUnitCount);
        tvStatus = view.findViewById(R.id.tvStatus);
        etEventName = view.findViewById(R.id.etEventName);
        btnTriggerEvent = view.findViewById(R.id.btnTriggerEvent);
        btnRefresh = view.findViewById(R.id.btnRefresh);
        displayUnitsContainer = view.findViewById(R.id.displayUnitsContainer);
        recyclerDisplayUnits = view.findViewById(R.id.recyclerDisplayUnits);
        emptyStateCard = view.findViewById(R.id.emptyStateCard);

        // Setup RecyclerView
        recyclerDisplayUnits.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NativeDisplayAdapter(displayUnits, new NativeDisplayAdapter.OnDisplayUnitClickListener() {
            @Override
            public void onUnitClick(CleverTapDisplayUnit unit) {
                handleUnitClick(unit);
            }

            @Override
            public void onUnitViewed(CleverTapDisplayUnit unit) {
                trackUnitViewed(unit);
            }
        });
        recyclerDisplayUnits.setAdapter(adapter);

        // Initialize CleverTap and subscribe via the app-scoped dispatcher.
        // (Calling setDisplayUnitListener directly here would clobber other
        // subscribers like LauncherIconNDController.)
        cleverTap = CleverTapAPI.getDefaultInstance(requireContext());
        if (cleverTap != null) {
            DisplayUnitDispatcher.getInstance().subscribe(this);
            tvStatus.setText("Listening");
            Log.d(TAG, "Subscribed to DisplayUnitDispatcher");

            // Load any existing display units
            loadDisplayUnits();
        } else {
            tvStatus.setText("Error");
            Log.e(TAG, "CleverTap instance is NULL");
            Toast.makeText(requireContext(), "CleverTap not initialized", Toast.LENGTH_SHORT).show();
        }

        // Button click listeners
        btnTriggerEvent.setOnClickListener(v -> triggerEvent());
        btnRefresh.setOnClickListener(v -> loadDisplayUnits());
    }

    /**
     * Callback when display units are loaded from CleverTap
     */
    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        Log.d(TAG, "onDisplayUnitsLoaded: " + (units != null ? units.size() : 0) + " units");

        if (getActivity() == null) return;

        getActivity().runOnUiThread(() -> {
            displayUnits.clear();

            if (units != null && !units.isEmpty()) {
                displayUnits.addAll(units);
                showDisplayUnits();
                Log.d(TAG, "Displaying " + units.size() + " native display units");

                // Log unit details
                for (CleverTapDisplayUnit unit : units) {
                    Log.d(TAG, "Unit: " + unit.getUnitID() + ", Type: " + unit.getType());
                }
            } else {
                showEmptyState();
                Log.d(TAG, "No display units received");
            }

            updateUnitCount();
            adapter.notifyDataSetChanged();
        });
    }

    /**
     * Fire an event to trigger Native Display campaigns
     */
    private void triggerEvent() {
        if (cleverTap == null) {
            Toast.makeText(requireContext(), "CleverTap not available", Toast.LENGTH_SHORT).show();
            return;
        }

        String eventName = etEventName.getText() != null ? etEventName.getText().toString().trim() : "";

        if (eventName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter an event name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Push the event
        cleverTap.pushEvent(eventName);
        Log.d(TAG, "Event fired: " + eventName);
        Toast.makeText(requireContext(), "Event fired: " + eventName, Toast.LENGTH_SHORT).show();

        // Update status
        tvStatus.setText("Triggered");
    }

    /**
     * Load all available display units
     */
    private void loadDisplayUnits() {
        if (cleverTap == null) return;

        ArrayList<CleverTapDisplayUnit> units = cleverTap.getAllDisplayUnits();

        displayUnits.clear();

        if (units != null && !units.isEmpty()) {
            displayUnits.addAll(units);
            showDisplayUnits();
            Log.d(TAG, "Loaded " + units.size() + " display units");
        } else {
            showEmptyState();
            Log.d(TAG, "No display units available");
        }

        updateUnitCount();
        adapter.notifyDataSetChanged();
    }

    /**
     * Track when a display unit is viewed
     */
    private void trackUnitViewed(CleverTapDisplayUnit unit) {
        if (cleverTap == null || unit == null) return;

        String unitId = unit.getUnitID();
        if (unitId != null) {
            cleverTap.pushDisplayUnitViewedEventForID(unitId);
            Log.d(TAG, "Tracked view for unit: " + unitId);
        }
    }

    /**
     * Handle click on a display unit
     */
    private void handleUnitClick(CleverTapDisplayUnit unit) {
        if (cleverTap == null || unit == null) return;

        String unitId = unit.getUnitID();
        if (unitId != null) {
            cleverTap.pushDisplayUnitClickedEventForID(unitId);
            Log.d(TAG, "Tracked click for unit: " + unitId);
        }
    }

    /**
     * Show the display units list
     */
    private void showDisplayUnits() {
        displayUnitsContainer.setVisibility(View.VISIBLE);
        emptyStateCard.setVisibility(View.GONE);
    }

    /**
     * Show empty state
     */
    private void showEmptyState() {
        displayUnitsContainer.setVisibility(View.GONE);
        emptyStateCard.setVisibility(View.VISIBLE);
    }

    /**
     * Update the unit count display
     */
    private void updateUnitCount() {
        tvUnitCount.setText(String.valueOf(displayUnits.size()));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        DisplayUnitDispatcher.getInstance().unsubscribe(this);
    }
}
