package com.example.clevertaplab;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.clevertap.android.sdk.CTInboxListener;
import com.clevertap.android.sdk.CTInboxStyleConfig;
import com.clevertap.android.sdk.CleverTapAPI;
import com.clevertap.android.sdk.inbox.CTInboxMessage;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class InboxFragment extends Fragment implements CTInboxListener {

    private static final String TAG = "CT_INBOX";

    private CleverTapAPI cleverTap;
    private MaterialButton btnNativeInbox;
    private MaterialButton btnCustomInbox;
    private MaterialButton btnRefresh;
    private TextView tvMessageCount;
    private TextView tvUnreadCount;
    private RecyclerView recyclerCustomInbox;
    private View customInboxContainer;
    private View emptyStateContainer;

    private InboxMessageAdapter inboxAdapter;
    private List<CTInboxMessage> inboxMessages = new ArrayList<>();

    public InboxFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_inbox, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize views
        btnNativeInbox = view.findViewById(R.id.btnNativeInbox);
        btnCustomInbox = view.findViewById(R.id.btnCustomInbox);
        btnRefresh = view.findViewById(R.id.btnRefresh);
        tvMessageCount = view.findViewById(R.id.tvMessageCount);
        tvUnreadCount = view.findViewById(R.id.tvUnreadCount);
        recyclerCustomInbox = view.findViewById(R.id.recyclerCustomInbox);
        customInboxContainer = view.findViewById(R.id.customInboxContainer);
        emptyStateContainer = view.findViewById(R.id.emptyStateContainer);

        // Setup RecyclerView for custom inbox
        recyclerCustomInbox.setLayoutManager(new LinearLayoutManager(requireContext()));
        inboxAdapter = new InboxMessageAdapter(inboxMessages, new InboxMessageAdapter.OnInboxMessageClickListener() {
            @Override
            public void onMessageClick(CTInboxMessage message) {
                handleMessageClick(message);
            }

            @Override
            public void onDeleteClick(CTInboxMessage message) {
                deleteMessage(message);
            }
        });
        recyclerCustomInbox.setAdapter(inboxAdapter);

        // Get CleverTap instance and initialize inbox
        cleverTap = CleverTapAPI.getDefaultInstance(requireContext());
        if (cleverTap != null) {
            cleverTap.setCTNotificationInboxListener(this);
            cleverTap.initializeInbox();
            Log.d(TAG, "CleverTap inbox initialization started");
        } else {
            Log.e(TAG, "CleverTap instance is NULL");
            Toast.makeText(requireContext(), "CleverTap not initialized", Toast.LENGTH_SHORT).show();
        }

        // Button click listeners
        btnNativeInbox.setOnClickListener(v -> showNativeInbox());
        btnCustomInbox.setOnClickListener(v -> toggleCustomInbox());
        btnRefresh.setOnClickListener(v -> refreshInbox());
    }

    @Override
    public void inboxDidInitialize() {
        Log.d(TAG, "Inbox initialized successfully");
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                updateInboxCounts();
            });
        }
    }

    @Override
    public void inboxMessagesDidUpdate() {
        Log.d(TAG, "Inbox messages updated");
        if (getActivity() != null) {
            getActivity().runOnUiThread(() -> {
                updateInboxCounts();
                if (customInboxContainer.getVisibility() == View.VISIBLE) {
                    loadCustomInboxMessages();
                }
            });
        }
    }

    /**
     * Show the native CleverTap App Inbox with custom styling
     */
    private void showNativeInbox() {
        if (cleverTap == null) {
            Toast.makeText(requireContext(), "CleverTap not available", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create tabs for the inbox
        ArrayList<String> tabs = new ArrayList<>();
        tabs.add("Promotions");
        tabs.add("Offers");

        // Configure inbox style - matching our new design
        CTInboxStyleConfig styleConfig = new CTInboxStyleConfig();
        styleConfig.setTabs(tabs);
        styleConfig.setFirstTabTitle("All");

        // Navigation bar styling
        styleConfig.setNavBarTitle("Inbox");
        styleConfig.setNavBarColor("#FFFFFF");
        styleConfig.setNavBarTitleColor("#0F172A");
        styleConfig.setBackButtonColor("#6366F1");

        // Tab styling
        styleConfig.setTabBackgroundColor("#F1F5F9");
        styleConfig.setSelectedTabColor("#6366F1");
        styleConfig.setSelectedTabIndicatorColor("#6366F1");
        styleConfig.setUnselectedTabColor("#64748B");

        // Inbox background
        styleConfig.setInboxBackgroundColor("#F1F5F9");

        Log.d(TAG, "Showing native inbox with custom style");
        cleverTap.showAppInbox(styleConfig);
    }

    /**
     * Toggle the custom inbox RecyclerView visibility
     */
    private void toggleCustomInbox() {
        if (customInboxContainer.getVisibility() == View.VISIBLE) {
            customInboxContainer.setVisibility(View.GONE);
            btnCustomInbox.setText("Show Custom Inbox");
            btnCustomInbox.setIconResource(R.drawable.ic_custom_inbox);
        } else {
            customInboxContainer.setVisibility(View.VISIBLE);
            btnCustomInbox.setText("Hide Custom Inbox");
            btnCustomInbox.setIconResource(R.drawable.ic_custom_inbox);
            loadCustomInboxMessages();
        }
    }

    /**
     * Load messages for custom inbox display
     */
    private void loadCustomInboxMessages() {
        if (cleverTap == null) return;

        ArrayList<CTInboxMessage> messages = cleverTap.getAllInboxMessages();
        inboxMessages.clear();

        if (messages != null && !messages.isEmpty()) {
            inboxMessages.addAll(messages);
            recyclerCustomInbox.setVisibility(View.VISIBLE);
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(View.GONE);
            }
            Log.d(TAG, "Loaded " + messages.size() + " inbox messages");
        } else {
            recyclerCustomInbox.setVisibility(View.GONE);
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(View.VISIBLE);
            }
            Log.d(TAG, "No inbox messages found");
        }

        inboxAdapter.notifyDataSetChanged();
    }

    /**
     * Update the message count displays
     */
    private void updateInboxCounts() {
        if (cleverTap == null) return;

        int totalCount = cleverTap.getInboxMessageCount();
        int unreadCount = cleverTap.getInboxMessageUnreadCount();

        tvMessageCount.setText(String.valueOf(totalCount));
        tvUnreadCount.setText(String.valueOf(unreadCount));

        Log.d(TAG, "Inbox counts - Total: " + totalCount + ", Unread: " + unreadCount);
    }

    /**
     * Handle message click - mark as read and push viewed event
     */
    private void handleMessageClick(CTInboxMessage message) {
        if (cleverTap == null || message == null) return;

        String messageId = message.getMessageId();

        // Mark message as read
        cleverTap.markReadInboxMessage(messageId);

        // Push viewed event for analytics
        cleverTap.pushInboxNotificationViewedEvent(messageId);

        // Push clicked event
        cleverTap.pushInboxNotificationClickedEvent(messageId);

        Log.d(TAG, "Message clicked: " + messageId);

        // Refresh the list to show read status
        loadCustomInboxMessages();
        updateInboxCounts();
    }

    /**
     * Delete a message from inbox
     */
    private void deleteMessage(CTInboxMessage message) {
        if (cleverTap == null || message == null) return;

        String messageId = message.getMessageId();
        cleverTap.deleteInboxMessage(messageId);

        Log.d(TAG, "Message deleted: " + messageId);

        // Refresh the list
        loadCustomInboxMessages();
        updateInboxCounts();
    }

    /**
     * Refresh inbox messages
     */
    private void refreshInbox() {
        updateInboxCounts();
        if (customInboxContainer.getVisibility() == View.VISIBLE) {
            loadCustomInboxMessages();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Clear the listener to prevent memory leaks
        if (cleverTap != null) {
            cleverTap.setCTNotificationInboxListener(null);
        }
    }
}
