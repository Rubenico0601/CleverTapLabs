package com.example.clevertaplab;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.clevertap.android.sdk.inbox.CTInboxMessage;
import com.clevertap.android.sdk.inbox.CTInboxMessageContent;
import com.google.android.material.card.MaterialCardView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView Adapter for displaying CleverTap inbox messages in a custom layout.
 * Supports:
 * - Large media images (displayed at top of card)
 * - Icons (small images displayed beside text)
 * - Title and message text
 * - Read/unread status
 * - Message type badges
 */
public class InboxMessageAdapter extends RecyclerView.Adapter<InboxMessageAdapter.MessageViewHolder> {

    private final List<CTInboxMessage> messages;
    private final OnInboxMessageClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

    public interface OnInboxMessageClickListener {
        void onMessageClick(CTInboxMessage message);
        void onDeleteClick(CTInboxMessage message);
    }

    public InboxMessageAdapter(List<CTInboxMessage> messages, OnInboxMessageClickListener listener) {
        this.messages = messages;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_inbox_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        CTInboxMessage message = messages.get(position);
        holder.bind(message);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    class MessageViewHolder extends RecyclerView.ViewHolder {

        private final View cardView;
        private final ImageView ivMessageImage;
        private final View imageOverlay;
        private final TextView tvTitle;
        private final TextView tvMessage;
        private final TextView tvDate;
        private final TextView tvMessageType;
        private final View unreadIndicator;
        private final View btnDelete;

        // Icon views
        private final MaterialCardView iconContainer;
        private final ImageView ivIcon;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardMessage);
            ivMessageImage = itemView.findViewById(R.id.ivMessageImage);
            imageOverlay = itemView.findViewById(R.id.imageOverlay);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvMessageType = itemView.findViewById(R.id.tvMessageType);
            unreadIndicator = itemView.findViewById(R.id.unreadIndicator);
            btnDelete = itemView.findViewById(R.id.btnDelete);

            // Icon views
            iconContainer = itemView.findViewById(R.id.iconContainer);
            ivIcon = itemView.findViewById(R.id.ivIcon);
        }

        void bind(CTInboxMessage message) {
            // Get the first content item (messages can have multiple pages for carousel)
            List<CTInboxMessageContent> contents = message.getInboxMessageContents();

            if (contents != null && !contents.isEmpty()) {
                CTInboxMessageContent content = contents.get(0);

                // Set title
                String title = content.getTitle();
                if (title != null && !title.isEmpty()) {
                    tvTitle.setText(title);
                    tvTitle.setVisibility(View.VISIBLE);
                } else {
                    tvTitle.setVisibility(View.GONE);
                }

                // Set message body
                String body = content.getMessage();
                if (body != null && !body.isEmpty()) {
                    tvMessage.setText(body);
                    tvMessage.setVisibility(View.VISIBLE);
                } else {
                    tvMessage.setVisibility(View.GONE);
                }

                // Load large media image if available
                String mediaUrl = content.getMedia();
                boolean hasMedia = mediaUrl != null && !mediaUrl.isEmpty();
                if (hasMedia) {
                    ivMessageImage.setVisibility(View.VISIBLE);
                    if (imageOverlay != null) {
                        imageOverlay.setVisibility(View.VISIBLE);
                    }
                    Glide.with(itemView.getContext())
                            .load(mediaUrl)
                            .centerCrop()
                            .transition(DrawableTransitionOptions.withCrossFade())
                            .placeholder(R.color.inbox_border_light)
                            .error(R.color.inbox_border_light)
                            .into(ivMessageImage);
                } else {
                    ivMessageImage.setVisibility(View.GONE);
                    if (imageOverlay != null) {
                        imageOverlay.setVisibility(View.GONE);
                    }
                }

                // Load icon if available
                String iconUrl = content.getIcon();
                boolean hasIcon = iconUrl != null && !iconUrl.isEmpty();
                if (hasIcon && iconContainer != null && ivIcon != null) {
                    iconContainer.setVisibility(View.VISIBLE);
                    Glide.with(itemView.getContext())
                            .load(iconUrl)
                            .transform(new CenterCrop(), new RoundedCorners(24))
                            .transition(DrawableTransitionOptions.withCrossFade())
                            .placeholder(R.color.inbox_border_light)
                            .error(R.color.inbox_border_light)
                            .into(ivIcon);
                } else if (iconContainer != null) {
                    iconContainer.setVisibility(View.GONE);
                }

                // Set message type badge (show if there's media or it's a special type)
                if (message.getType() != null && hasMedia) {
                    // Format the type nicely
                    String displayType = formatMessageType(message.getType().toString());
                    tvMessageType.setText(displayType);
                    tvMessageType.setVisibility(View.VISIBLE);
                } else {
                    tvMessageType.setVisibility(View.GONE);
                }
            } else {
                // No content - hide everything
                tvTitle.setVisibility(View.GONE);
                tvMessage.setVisibility(View.GONE);
                ivMessageImage.setVisibility(View.GONE);
                if (imageOverlay != null) {
                    imageOverlay.setVisibility(View.GONE);
                }
                if (iconContainer != null) {
                    iconContainer.setVisibility(View.GONE);
                }
                tvMessageType.setVisibility(View.GONE);
            }

            // Set date
            long timestamp = message.getDate();
            if (timestamp > 0) {
                // Convert seconds to milliseconds if needed
                if (timestamp < 10000000000L) {
                    timestamp *= 1000;
                }
                tvDate.setText(dateFormat.format(new Date(timestamp)));
                tvDate.setVisibility(View.VISIBLE);
            } else {
                tvDate.setVisibility(View.GONE);
            }

            // Show unread indicator
            boolean isRead = message.isRead();
            unreadIndicator.setVisibility(isRead ? View.INVISIBLE : View.VISIBLE);

            // Click listener for the whole card
            cardView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMessageClick(message);
                }
            });

            // Delete button listener
            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteClick(message);
                }
            });
        }

        /**
         * Format message type for display
         */
        private String formatMessageType(String type) {
            if (type == null) return "";

            switch (type.toLowerCase()) {
                case "simple":
                    return "MESSAGE";
                case "message-icon":
                case "message_icon":
                    return "ICON";
                case "carousel":
                    return "CAROUSEL";
                case "carousel-image":
                case "carousel_image":
                    return "CAROUSEL";
                case "message":
                    return "MESSAGE";
                default:
                    return type.toUpperCase();
            }
        }
    }
}
