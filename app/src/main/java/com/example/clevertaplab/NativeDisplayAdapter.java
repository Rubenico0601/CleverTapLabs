package com.example.clevertaplab;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnitContent;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * RecyclerView Adapter for displaying CleverTap Native Display units.
 * Supports:
 * - Standard display units with images, videos, GIFs, icons
 * - Football match cards with custom key-value pairs
 */
public class NativeDisplayAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_STANDARD = 0;
    private static final int VIEW_TYPE_FOOTBALL = 1;

    private final List<CleverTapDisplayUnit> displayUnits;
    private final OnDisplayUnitClickListener listener;

    public interface OnDisplayUnitClickListener {
        void onUnitClick(CleverTapDisplayUnit unit);
        void onUnitViewed(CleverTapDisplayUnit unit);
    }

    public NativeDisplayAdapter(List<CleverTapDisplayUnit> displayUnits, OnDisplayUnitClickListener listener) {
        this.displayUnits = displayUnits;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        CleverTapDisplayUnit unit = displayUnits.get(position);
        HashMap<String, String> customExtras = unit.getCustomExtras();

        // Check if this is a football content unit
        if (customExtras != null && isFootballContent(customExtras)) {
            return VIEW_TYPE_FOOTBALL;
        }
        return VIEW_TYPE_STANDARD;
    }

    /**
     * Check if custom extras contain football-related keys
     */
    private boolean isFootballContent(HashMap<String, String> extras) {
        return extras.containsKey("home_team") ||
               extras.containsKey("away_team") ||
               extras.containsKey("match_type") && "football".equalsIgnoreCase(extras.get("match_type")) ||
               extras.containsKey("content_type") && "football".equalsIgnoreCase(extras.get("content_type")) ||
               extras.containsKey("sport") && "football".equalsIgnoreCase(extras.get("sport"));
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_FOOTBALL) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_native_display_football, parent, false);
            return new FootballViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_native_display, parent, false);
            return new StandardViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        CleverTapDisplayUnit unit = displayUnits.get(position);

        if (holder instanceof FootballViewHolder) {
            ((FootballViewHolder) holder).bind(unit);
        } else if (holder instanceof StandardViewHolder) {
            ((StandardViewHolder) holder).bind(unit);
        }

        // Track view event
        if (listener != null) {
            listener.onUnitViewed(unit);
        }
    }

    @Override
    public int getItemCount() {
        return displayUnits.size();
    }

    // ==================== FOOTBALL VIEW HOLDER ====================

    class FootballViewHolder extends RecyclerView.ViewHolder {

        private final MaterialCardView cardDisplayUnit;
        private final TextView tvLeague;
        private final TextView tvMatchStatus;
        private final ImageView ivHomeTeamLogo;
        private final ImageView ivAwayTeamLogo;
        private final TextView tvHomeTeam;
        private final TextView tvAwayTeam;
        private final TextView tvHomeScore;
        private final TextView tvAwayScore;
        private final TextView tvMatchTime;
        private final TextView tvVenue;
        private final MaterialButton btnWatchNow;

        FootballViewHolder(@NonNull View itemView) {
            super(itemView);
            cardDisplayUnit = itemView.findViewById(R.id.cardDisplayUnit);
            tvLeague = itemView.findViewById(R.id.tvLeague);
            tvMatchStatus = itemView.findViewById(R.id.tvMatchStatus);
            ivHomeTeamLogo = itemView.findViewById(R.id.ivHomeTeamLogo);
            ivAwayTeamLogo = itemView.findViewById(R.id.ivAwayTeamLogo);
            tvHomeTeam = itemView.findViewById(R.id.tvHomeTeam);
            tvAwayTeam = itemView.findViewById(R.id.tvAwayTeam);
            tvHomeScore = itemView.findViewById(R.id.tvHomeScore);
            tvAwayScore = itemView.findViewById(R.id.tvAwayScore);
            tvMatchTime = itemView.findViewById(R.id.tvMatchTime);
            tvVenue = itemView.findViewById(R.id.tvVenue);
            btnWatchNow = itemView.findViewById(R.id.btnWatchNow);
        }

        void bind(CleverTapDisplayUnit unit) {
            HashMap<String, String> extras = unit.getCustomExtras();
            if (extras == null) extras = new HashMap<>();

            // Set league/competition
            String league = getExtraValue(extras, "league", "competition", "tournament");
            tvLeague.setText(league != null ? league.toUpperCase() : "FOOTBALL");

            // Set match status (LIVE, FT, HT, etc.)
            String status = getExtraValue(extras, "match_status", "status", "state");
            if (status != null && !status.isEmpty()) {
                tvMatchStatus.setText(status.toUpperCase());
                tvMatchStatus.setVisibility(View.VISIBLE);

                // Change badge color based on status
                if ("live".equalsIgnoreCase(status)) {
                    tvMatchStatus.setBackgroundResource(R.drawable.bg_live_badge);
                } else {
                    tvMatchStatus.setBackgroundResource(R.drawable.bg_badge);
                }
            } else {
                tvMatchStatus.setVisibility(View.GONE);
            }

            // Set teams
            String homeTeam = getExtraValue(extras, "home_team", "team1", "home");
            String awayTeam = getExtraValue(extras, "away_team", "team2", "away");
            tvHomeTeam.setText(homeTeam != null ? homeTeam : "Home");
            tvAwayTeam.setText(awayTeam != null ? awayTeam : "Away");

            // Set scores
            String homeScore = getExtraValue(extras, "home_score", "score1", "home_goals");
            String awayScore = getExtraValue(extras, "away_score", "score2", "away_goals");
            tvHomeScore.setText(homeScore != null ? homeScore : "0");
            tvAwayScore.setText(awayScore != null ? awayScore : "0");

            // Set match time
            String matchTime = getExtraValue(extras, "match_time", "time", "minute");
            tvMatchTime.setText(matchTime != null ? matchTime : "");

            // Set venue
            String venue = getExtraValue(extras, "venue", "stadium", "location");
            tvVenue.setText(venue != null ? venue : "");

            // Load team logos
            String homeLogo = getExtraValue(extras, "home_team_logo", "home_logo", "team1_logo");
            String awayLogo = getExtraValue(extras, "away_team_logo", "away_logo", "team2_logo");

            if (homeLogo != null && !homeLogo.isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(homeLogo)
                        .placeholder(R.drawable.ic_football_placeholder)
                        .error(R.drawable.ic_football_placeholder)
                        .into(ivHomeTeamLogo);
            } else {
                ivHomeTeamLogo.setImageResource(R.drawable.ic_football_placeholder);
            }

            if (awayLogo != null && !awayLogo.isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(awayLogo)
                        .placeholder(R.drawable.ic_football_placeholder)
                        .error(R.drawable.ic_football_placeholder)
                        .into(ivAwayTeamLogo);
            } else {
                ivAwayTeamLogo.setImageResource(R.drawable.ic_football_placeholder);
            }

            // Action URL
            String actionUrl = getExtraValue(extras, "action_url", "cta_url", "watch_url", "deep_link");

            // Also check content for action URL
            ArrayList<CleverTapDisplayUnitContent> contents = unit.getContents();
            if (actionUrl == null && contents != null && !contents.isEmpty()) {
                actionUrl = contents.get(0).getActionUrl();
            }

            final String finalActionUrl = actionUrl;

            btnWatchNow.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUnitClick(unit);
                }
                if (finalActionUrl != null && !finalActionUrl.isEmpty()) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(finalActionUrl));
                        itemView.getContext().startActivity(intent);
                    } catch (Exception ignored) {}
                }
            });

            // Card click
            cardDisplayUnit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUnitClick(unit);
                }
            });
        }

        /**
         * Get value from extras trying multiple possible keys
         */
        private String getExtraValue(HashMap<String, String> extras, String... keys) {
            for (String key : keys) {
                if (extras.containsKey(key)) {
                    String value = extras.get(key);
                    if (value != null && !value.isEmpty()) {
                        return value;
                    }
                }
            }
            return null;
        }
    }

    // ==================== STANDARD VIEW HOLDER ====================

    class StandardViewHolder extends RecyclerView.ViewHolder {

        private final MaterialCardView cardDisplayUnit;
        private final LinearLayout containerLayout;
        private final FrameLayout mediaContainer;
        private final ImageView ivMedia;
        private final FrameLayout videoOverlay;
        private final TextView tvContentType;
        private final MaterialCardView iconContainer;
        private final ImageView ivIcon;
        private final TextView tvTitle;
        private final TextView tvMessage;
        private final MaterialButton btnAction;
        private final TextView tvUnitId;

        StandardViewHolder(@NonNull View itemView) {
            super(itemView);
            cardDisplayUnit = itemView.findViewById(R.id.cardDisplayUnit);
            containerLayout = itemView.findViewById(R.id.containerLayout);
            mediaContainer = itemView.findViewById(R.id.mediaContainer);
            ivMedia = itemView.findViewById(R.id.ivMedia);
            videoOverlay = itemView.findViewById(R.id.videoOverlay);
            tvContentType = itemView.findViewById(R.id.tvContentType);
            iconContainer = itemView.findViewById(R.id.iconContainer);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            btnAction = itemView.findViewById(R.id.btnAction);
            tvUnitId = itemView.findViewById(R.id.tvUnitId);
        }

        void bind(CleverTapDisplayUnit unit) {
            // Set background color if provided
            String bgColor = unit.getBgColor();
            if (bgColor != null && !bgColor.isEmpty()) {
                try {
                    cardDisplayUnit.setCardBackgroundColor(Color.parseColor(bgColor));
                } catch (IllegalArgumentException e) {
                    cardDisplayUnit.setCardBackgroundColor(
                            itemView.getContext().getResources().getColor(R.color.app_surface, null));
                }
            } else {
                cardDisplayUnit.setCardBackgroundColor(
                        itemView.getContext().getResources().getColor(R.color.app_surface, null));
            }

            // Get contents
            ArrayList<CleverTapDisplayUnitContent> contents = unit.getContents();

            if (contents != null && !contents.isEmpty()) {
                CleverTapDisplayUnitContent content = contents.get(0);

                // Set title
                String title = content.getTitle();
                if (title != null && !title.isEmpty()) {
                    tvTitle.setText(title);
                    tvTitle.setVisibility(View.VISIBLE);

                    String titleColor = content.getTitleColor();
                    if (titleColor != null && !titleColor.isEmpty()) {
                        try {
                            tvTitle.setTextColor(Color.parseColor(titleColor));
                        } catch (IllegalArgumentException ignored) {}
                    }
                } else {
                    tvTitle.setVisibility(View.GONE);
                }

                // Set message
                String message = content.getMessage();
                if (message != null && !message.isEmpty()) {
                    tvMessage.setText(message);
                    tvMessage.setVisibility(View.VISIBLE);

                    String messageColor = content.getMessageColor();
                    if (messageColor != null && !messageColor.isEmpty()) {
                        try {
                            tvMessage.setTextColor(Color.parseColor(messageColor));
                        } catch (IllegalArgumentException ignored) {}
                    }
                } else {
                    tvMessage.setVisibility(View.GONE);
                }

                // Load media
                String mediaUrl = content.getMedia();
                boolean hasMedia = mediaUrl != null && !mediaUrl.isEmpty();

                if (hasMedia) {
                    mediaContainer.setVisibility(View.VISIBLE);

                    if (content.mediaIsVideo()) {
                        tvContentType.setText("VIDEO");
                        tvContentType.setVisibility(View.VISIBLE);
                        videoOverlay.setVisibility(View.VISIBLE);

                        String posterUrl = content.getPosterUrl();
                        loadImage(posterUrl != null && !posterUrl.isEmpty() ? posterUrl : mediaUrl);
                    } else if (content.mediaIsGIF()) {
                        tvContentType.setText("GIF");
                        tvContentType.setVisibility(View.VISIBLE);
                        videoOverlay.setVisibility(View.GONE);
                        loadGif(mediaUrl);
                    } else if (content.mediaIsAudio()) {
                        tvContentType.setText("AUDIO");
                        tvContentType.setVisibility(View.VISIBLE);
                        videoOverlay.setVisibility(View.VISIBLE);
                        mediaContainer.setVisibility(View.GONE);
                    } else {
                        tvContentType.setText("IMAGE");
                        tvContentType.setVisibility(View.VISIBLE);
                        videoOverlay.setVisibility(View.GONE);
                        loadImage(mediaUrl);
                    }
                } else {
                    mediaContainer.setVisibility(View.GONE);
                    tvContentType.setVisibility(View.GONE);
                }

                // Load icon
                String iconUrl = content.getIcon();
                if (iconUrl != null && !iconUrl.isEmpty()) {
                    iconContainer.setVisibility(View.VISIBLE);
                    Glide.with(itemView.getContext())
                            .load(iconUrl)
                            .transform(new CenterCrop(), new RoundedCorners(24))
                            .transition(DrawableTransitionOptions.withCrossFade())
                            .placeholder(R.color.app_bg_primary)
                            .into(ivIcon);
                } else {
                    iconContainer.setVisibility(View.GONE);
                }

                // Action button
                String actionUrl = content.getActionUrl();
                if (actionUrl != null && !actionUrl.isEmpty()) {
                    btnAction.setVisibility(View.VISIBLE);
                    btnAction.setOnClickListener(v -> {
                        if (listener != null) {
                            listener.onUnitClick(unit);
                        }
                        try {
                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(actionUrl));
                            itemView.getContext().startActivity(intent);
                        } catch (Exception ignored) {}
                    });
                } else {
                    btnAction.setVisibility(View.GONE);
                }
            } else {
                tvTitle.setVisibility(View.GONE);
                tvMessage.setVisibility(View.GONE);
                mediaContainer.setVisibility(View.GONE);
                iconContainer.setVisibility(View.GONE);
                btnAction.setVisibility(View.GONE);
            }

            // Show unit ID
            String unitId = unit.getUnitID();
            if (unitId != null) {
                tvUnitId.setText("ID: " + unitId);
                tvUnitId.setVisibility(View.VISIBLE);
            } else {
                tvUnitId.setVisibility(View.GONE);
            }

            // Card click
            cardDisplayUnit.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onUnitClick(unit);
                }
            });
        }

        private void loadImage(String url) {
            Glide.with(itemView.getContext())
                    .load(url)
                    .centerCrop()
                    .transition(DrawableTransitionOptions.withCrossFade())
                    .placeholder(R.color.app_bg_primary)
                    .error(R.color.app_bg_primary)
                    .into(ivMedia);
        }

        private void loadGif(String url) {
            Glide.with(itemView.getContext())
                    .asGif()
                    .load(url)
                    .centerCrop()
                    .placeholder(R.color.app_bg_primary)
                    .error(R.color.app_bg_primary)
                    .into(ivMedia);
        }
    }
}
