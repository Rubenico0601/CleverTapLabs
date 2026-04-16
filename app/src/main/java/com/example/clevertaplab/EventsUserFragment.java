package com.example.clevertaplab;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.clevertap.android.sdk.CleverTapAPI;

import java.util.HashMap;

public class EventsUserFragment extends Fragment {

    private static final int MIN_EVENT_PROPS = 2;
    private static final int MAX_EVENT_PROPS = 8;

    private CleverTapAPI cleverTap;

    private LinearLayout eventPropsContainer;
    private MaterialButton btnAddEventProp;
    private MaterialSwitch switchOptOut;
    private TextView tvOptOutStatus;

    private boolean primerAttempted = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Use your existing UI unchanged
        return inflater.inflate(R.layout.content_events_user, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        cleverTap = CleverTapAPI.getDefaultInstance(requireContext().getApplicationContext());
        CleverTapAPI.setDebugLevel(CleverTapAPI.LogLevel.VERBOSE);

        if (cleverTap == null) {
            Log.e("CT_DEBUG", "CleverTap instance is NULL in EventsUserFragment");
            return;
        } else {
            Log.d("CT_DEBUG", "CleverTap READY in EventsUserFragment");
            cleverTap.enableDeviceNetworkInfoReporting(true);
        }

        // Dynamic Event Properties setup
        eventPropsContainer = view.findViewById(R.id.eventPropsContainer);
        btnAddEventProp = view.findViewById(R.id.btnAddEventProp);

        for (int i = 0; i < MIN_EVENT_PROPS; i++) addEventPropRow();

        btnAddEventProp.setOnClickListener(v -> {
            if (eventPropsContainer.getChildCount() < MAX_EVENT_PROPS) {
                addEventPropRow();
            }
            updateAddButtonState();
        });

        updateAddButtonState();

        // Buttons
        view.findViewById(R.id.btnLogin).setOnClickListener(v -> loginUser(view));
        view.findViewById(R.id.btnProfilePush).setOnClickListener(v -> pushProfileProperty(view));
        view.findViewById(R.id.btnPushEvent).setOnClickListener(v -> pushEvent(view));

        // Opt-Out Toggle
        switchOptOut = view.findViewById(R.id.switchOptOut);
        tvOptOutStatus = view.findViewById(R.id.tvOptOutStatus);

        setupOptOutToggle();
    }

    private void setupOptOutToggle() {
        if (switchOptOut == null || cleverTap == null) return;

        // Set initial state (CleverTap doesn't have a getter for opt-out status, so default to false)
        switchOptOut.setChecked(false);
        updateOptOutStatus(false);

        switchOptOut.setOnCheckedChangeListener((buttonView, isChecked) -> {
            cleverTap.setOptOut(isChecked);
            updateOptOutStatus(isChecked);
            Log.d("CT_DEBUG", "Opt-Out set to: " + isChecked);
        });
    }

    private void updateOptOutStatus(boolean optedOut) {
        if (tvOptOutStatus == null) return;

        if (optedOut) {
            tvOptOutStatus.setText("Status: Tracking Disabled (Opted Out)");
            tvOptOutStatus.setTextColor(getResources().getColor(R.color.app_error, null));
        } else {
            tvOptOutStatus.setText("Status: Tracking Enabled");
            tvOptOutStatus.setTextColor(getResources().getColor(R.color.app_secondary, null));
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!primerAttempted) {
            primerAttempted = true;
            new Handler(Looper.getMainLooper()).postDelayed(this::maybeShowPushPrimer, 600);
        }
    }

    /* ---------- Push Primer ---------- */

    private void maybeShowPushPrimer() {
        if (cleverTap == null || !isAdded()) return;

        NotificationManager nm =
                (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);

        boolean enabled = nm.areNotificationsEnabled();
        if (enabled) return;

        showAestheticPushPrimerDialog();
    }

    private void showAestheticPushPrimerDialog() {
        View primerView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_push_primer, null, false);

        AlertDialog dialog = new AlertDialog.Builder(requireContext(), R.style.PrimerDialogTheme)
                .setView(primerView)
                .setCancelable(true)
                .create();

        MaterialButton btnAllow = primerView.findViewById(R.id.btnAllow);
        MaterialButton btnLater = primerView.findViewById(R.id.btnLater);

        btnAllow.setOnClickListener(v -> {
            cleverTap.promptForPushPermission(true);
            dialog.dismiss();
        });

        btnLater.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        if (dialog.getWindow() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.90);
            dialog.getWindow().setLayout(width, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }

    /* ---------- Events + Profile ---------- */

    private void loginUser(View root) {
        HashMap<String, Object> profile = new HashMap<>();

        String name = getEditTextValue(root, R.id.etName);
        String identity = getEditTextValue(root, R.id.etIdentity);
        String email = getEditTextValue(root, R.id.etEmail);
        String phone = getEditTextValue(root, R.id.etPhone);

        if (!name.isEmpty()) profile.put("Name", name);
        if (!identity.isEmpty()) profile.put("Identity", identity);
        if (!email.isEmpty()) profile.put("Email", email);
        if (!phone.isEmpty()) profile.put("Phone", phone);

        cleverTap.onUserLogin(profile);
        Log.d("CT_DEBUG", "onUserLogin: " + profile);
    }

    private void pushProfileProperty(View root) {
        String key = getEditTextValue(root, R.id.etProfileKey);
        String value = getEditTextValue(root, R.id.etProfileValue);

        if (key.isEmpty()) return;

        HashMap<String, Object> profile = new HashMap<>();
        profile.put(key, value);

        cleverTap.pushProfile(profile);
        Log.d("CT_DEBUG", "pushProfile: " + profile);
    }

    private void pushEvent(View root) {
        String eventName = getEditTextValue(root, R.id.etEventName);
        if (eventName.isEmpty()) return;

        HashMap<String, Object> props = collectEventPropsFromUI();
        if (props.isEmpty()) cleverTap.pushEvent(eventName);
        else cleverTap.pushEvent(eventName, props);

        Log.d("CT_DEBUG", "pushEvent: " + eventName + " props=" + props);
    }

    private HashMap<String, Object> collectEventPropsFromUI() {
        HashMap<String, Object> props = new HashMap<>();
        if (eventPropsContainer == null) return props;

        int count = eventPropsContainer.getChildCount();
        for (int i = 0; i < count; i++) {
            View row = eventPropsContainer.getChildAt(i);
            TextInputEditText etKey = row.findViewById(R.id.etPropKey);
            TextInputEditText etValue = row.findViewById(R.id.etPropValue);

            String key = etKey != null && etKey.getText() != null ? etKey.getText().toString().trim() : "";
            String value = etValue != null && etValue.getText() != null ? etValue.getText().toString().trim() : "";

            if (!key.isEmpty()) props.put(key, value);
        }
        return props;
    }

    private void addEventPropRow() {
        View row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_event_prop, eventPropsContainer, false);

        Button btnRemove = row.findViewById(R.id.btnRemoveProp);
        btnRemove.setOnClickListener(v -> {
            if (eventPropsContainer.getChildCount() > MIN_EVENT_PROPS) {
                eventPropsContainer.removeView(row);
                updateAddButtonState();
            }
        });

        eventPropsContainer.addView(row);
    }

    private void updateAddButtonState() {
        int count = eventPropsContainer.getChildCount();
        boolean canAdd = count < MAX_EVENT_PROPS;

        btnAddEventProp.setEnabled(canAdd);
        btnAddEventProp.setText(canAdd
                ? "+ Add Event Property (" + count + "/" + MAX_EVENT_PROPS + ")"
                : "Max Event Properties Reached");
    }

    private String getEditTextValue(View root, int viewId) {
        TextInputEditText editText = root.findViewById(viewId);
        return editText != null && editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
