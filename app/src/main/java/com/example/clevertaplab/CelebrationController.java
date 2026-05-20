package com.example.clevertaplab;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;

import com.clevertap.android.sdk.displayunits.DisplayUnitListener;
import com.clevertap.android.sdk.displayunits.model.CleverTapDisplayUnit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;

import nl.dionsegijn.konfetti.core.Party;
import nl.dionsegijn.konfetti.core.Position;
import nl.dionsegijn.konfetti.core.Rotation;
import nl.dionsegijn.konfetti.core.emitter.Emitter;
import nl.dionsegijn.konfetti.core.emitter.EmitterConfig;
import nl.dionsegijn.konfetti.core.models.Shape;
import nl.dionsegijn.konfetti.core.models.Size;
import nl.dionsegijn.konfetti.xml.KonfettiView;

/**
 * Native-Display-driven celebration overlay.
 *
 *   ct_action            = "celebration"
 *   ct_celebration_type  = "confetti" | "cannons" | "fireworks" | "rain"
 *
 * Konfetti angle convention: 0=RIGHT, 90=BOTTOM, 180=LEFT, 270=TOP.
 */
public final class CelebrationController implements DisplayUnitListener {

    private static final String TAG = "CT_CELEBRATION";

    private static final String KV_ACTION = "ct_action";
    private static final String KV_TYPE = "ct_celebration_type";
    private static final String KV_MESSAGE = "ct_celebration_message";
    private static final String ACTION_VALUE = "celebration";

    private static final String OVERLAY_TAG = "ct_celebration_overlay";

    private static final long DEDUPE_WINDOW_MS = 3000L;

    private static CelebrationController instance;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final HashMap<String, Long> lastPlayedAt = new HashMap<>();

    private CelebrationController() {}

    public static synchronized CelebrationController getInstance() {
        if (instance == null) instance = new CelebrationController();
        return instance;
    }

    public void init() {
        DisplayUnitDispatcher.getInstance().subscribe(this);
        Log.d(TAG, "Initialized — listening for " + KV_ACTION + "=" + ACTION_VALUE);
    }

    @Override
    public void onDisplayUnitsLoaded(ArrayList<CleverTapDisplayUnit> units) {
        if (units == null || units.isEmpty()) return;

        for (CleverTapDisplayUnit unit : units) {
            HashMap<String, String> kv = unit.getCustomExtras();
            if (kv == null) continue;
            if (!ACTION_VALUE.equals(kv.get(KV_ACTION))) continue;

            String unitId = unit.getUnitID();
            long now = System.currentTimeMillis();
            if (unitId != null) {
                Long last = lastPlayedAt.get(unitId);
                if (last != null && now - last < DEDUPE_WINDOW_MS) continue;
                lastPlayedAt.put(unitId, now);
            }

            String type = kv.get(KV_TYPE);
            String message = kv.get(KV_MESSAGE);
            Log.d(TAG, "Celebration unit " + unitId + " type=" + type
                    + (message != null ? " (custom message)" : ""));
            main.post(() -> play(type, message));
        }
    }

    // ---------------- choreography ----------------

    private void play(String type, String messageOverride) {
        Activity activity = MyApplication.getCurrentActivity();
        if (activity == null || activity.isFinishing()) {
            Log.w(TAG, "No foreground activity, skipping celebration");
            return;
        }

        ViewGroup root = activity.findViewById(android.R.id.content);
        if (root == null) return;

        // Clear any stale overlay (e.g. rapid-fire triggers).
        View stale = findOverlay(root);
        if (stale != null) root.removeView(stale);

        FrameLayout overlay = new FrameLayout(activity);
        overlay.setTag(OVERLAY_TAG);
        overlay.setClickable(false);
        overlay.setFocusable(false);
        root.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        KonfettiView konfetti = new KonfettiView(activity);
        konfetti.setClickable(false);
        konfetti.setFocusable(false);
        overlay.addView(konfetti, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        String t = (type == null) ? "confetti" : type;
        switch (t) {
            case "cannons":   playCannons(overlay, konfetti, activity); break;
            case "fireworks": playFireworks(konfetti, activity);        break;
            case "rain":      playRain(konfetti);                       break;
            case "confetti":
            default:          playConfetti(konfetti);                   break;
        }

        showMessageCard(overlay, activity, t, messageOverride);

        final FrameLayout toRemove = overlay;
        main.postDelayed(() -> {
            ViewGroup parent = (ViewGroup) toRemove.getParent();
            if (parent != null) parent.removeView(toRemove);
        }, lifespanMs(t));
    }

    private static long lifespanMs(String type) {
        switch (type) {
            case "cannons":   return 2800L;
            case "fireworks": return 3200L;
            case "rain":      return 4000L;
            default:          return 1700L;
        }
    }

    // ---------------- variants ----------------

    private void playConfetti(KonfettiView konfetti) {
        EmitterConfig em = new Emitter(400L, TimeUnit.MILLISECONDS).max(120);
        konfetti.start(Collections.singletonList(
                party(0, 360, 0f, 30f,
                        new Position.Relative(0.5, 0.3),
                        em, 1500L, PALETTE, SHAPES, 0)));
    }

    private void playCannons(FrameLayout overlay, KonfettiView konfetti, Activity activity) {
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        final float density = dm.density;
        final int cannonSizePx = (int) (72 * density);
        final int screenW = dm.widthPixels;
        final int screenH = dm.heightPixels;

        final ImageView left = new ImageView(activity);
        left.setImageResource(R.drawable.ic_cannon);
        overlay.addView(left, new FrameLayout.LayoutParams(
                cannonSizePx, cannonSizePx, Gravity.BOTTOM | Gravity.START));
        left.setTranslationY(cannonSizePx * 1.3f);

        final ImageView right = new ImageView(activity);
        right.setImageResource(R.drawable.ic_cannon);
        right.setScaleX(-1f); // mirror to face up-and-left
        overlay.addView(right, new FrameLayout.LayoutParams(
                cannonSizePx, cannonSizePx, Gravity.BOTTOM | Gravity.END));
        right.setTranslationY(cannonSizePx * 1.3f);

        // Slide up
        left.animate().translationY(0f).setDuration(300L).start();
        right.animate().translationY(0f).setDuration(300L).start();

        // Muzzle tip ≈ (60%, 30%) of cannon bounding box (from drawable geometry).
        final float muzzleDx = cannonSizePx * 0.60f;
        final float muzzleDy = cannonSizePx * 0.30f;
        final float leftMuzzleX = muzzleDx;
        final float leftMuzzleY = screenH - cannonSizePx + muzzleDy;
        final float rightMuzzleX = screenW - muzzleDx;
        final float rightMuzzleY = leftMuzzleY;

        // Fire at 350ms (just after slide-up settles)
        main.postDelayed(() -> {
            // Recoil
            left.animate().translationX(-10f * density).setDuration(80L)
                    .withEndAction(() -> left.animate().translationX(0f).setDuration(160L).start())
                    .start();
            right.animate().translationX(10f * density).setDuration(80L)
                    .withEndAction(() -> right.animate().translationX(0f).setDuration(160L).start())
                    .start();

            EmitterConfig em = new Emitter(500L, TimeUnit.MILLISECONDS).max(90);
            konfetti.start(Arrays.asList(
                    party(295, 30, 25f, 45f,
                            new Position.Absolute(leftMuzzleX, leftMuzzleY),
                            em, 1500L, PALETTE, SHAPES, 0),
                    party(245, 30, 25f, 45f,
                            new Position.Absolute(rightMuzzleX, rightMuzzleY),
                            em, 1500L, PALETTE, SHAPES, 0)));
        }, 350L);

        // Slide cannons back down
        main.postDelayed(() -> {
            left.animate().translationY(cannonSizePx * 1.3f).setDuration(300L).start();
            right.animate().translationY(cannonSizePx * 1.3f).setDuration(300L).start();
        }, 2300L);
    }

    private void playFireworks(KonfettiView konfetti, Activity activity) {
        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        final int screenW = dm.widthPixels;
        final int screenH = dm.heightPixels;

        // Three staggered launches at different x positions / apex heights.
        float[] xFrac    = {0.25f, 0.75f, 0.50f};
        float[] apexFrac = {0.30f, 0.32f, 0.20f};
        int[]   delays   = {0,     450,   900};

        List<Party> parties = new ArrayList<>();
        for (int i = 0; i < xFrac.length; i++) {
            float launchX = screenW * xFrac[i];
            float launchY = screenH - 40 * dm.density;
            float apexY   = screenH * apexFrac[i];
            int launchDelay = delays[i];

            // Rising trail: thin upward stream, brief, fades just before apex.
            EmitterConfig trailEm = new Emitter(350L, TimeUnit.MILLISECONDS).max(18);
            parties.add(party(270, 8, 18f, 22f,
                    new Position.Absolute(launchX, launchY),
                    trailEm, 500L, BRIGHT_PALETTE, SHAPES, launchDelay));

            // Apex burst: 360° colored explosion, larger ttl.
            EmitterConfig burstEm = new Emitter(250L, TimeUnit.MILLISECONDS).max(90);
            parties.add(party(0, 360, 12f, 32f,
                    new Position.Absolute(launchX, apexY),
                    burstEm, 1400L, BRIGHT_PALETTE, SHAPES, launchDelay + 450));
        }

        konfetti.start(parties);
    }

    private void playRain(KonfettiView konfetti) {
        // Spawn across the full top width, particles fall straight down (angle=90).
        Position band = new Position.Relative(0.0, 0.0)
                .between(new Position.Relative(1.0, 0.0));
        EmitterConfig em = new Emitter(3000L, TimeUnit.MILLISECONDS).perSecond(120);
        konfetti.start(Collections.singletonList(
                party(90, 10, 22f, 32f, band, em, 2500L,
                        RAIN_PALETTE, RAIN_SHAPES, 0)));
    }

    // ---------------- message banner ----------------

    private void showMessageCard(FrameLayout overlay, Activity activity, String type, String override) {
        String message = (override != null && !override.trim().isEmpty())
                ? override.trim() : defaultMessage(type);
        String emoji = defaultEmoji(type);

        DisplayMetrics dm = activity.getResources().getDisplayMetrics();
        final float density = dm.density;

        MaterialCardView card = new MaterialCardView(activity);
        card.setCardBackgroundColor(Color.WHITE);
        card.setRadius(28f * density);
        card.setCardElevation(14f * density);

        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER);
        int pad = (int) (20 * density);
        content.setPadding(pad, pad, pad, pad);

        TextView emojiView = new TextView(activity);
        emojiView.setText(emoji);
        emojiView.setTextSize(64f);
        emojiView.setGravity(Gravity.CENTER);
        emojiView.setIncludeFontPadding(false);
        content.addView(emojiView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView msgView = new TextView(activity);
        msgView.setText(message);
        msgView.setTextColor(Color.parseColor("#212121"));
        msgView.setTextSize(18f);
        msgView.setTypeface(msgView.getTypeface(), Typeface.BOLD);
        msgView.setGravity(Gravity.CENTER);
        msgView.setLineSpacing(4f * density, 1f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = (int) (12 * density);
        content.addView(msgView, mlp);

        card.addView(content);

        int cardDim = (int) (260 * density);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(cardDim, cardDim, Gravity.CENTER);
        overlay.addView(card, lp);

        // Pop in: scale + fade
        card.setAlpha(0f);
        card.setScaleX(0.7f);
        card.setScaleY(0.7f);
        card.animate()
                .alpha(1f)
                .scaleX(1f).scaleY(1f)
                .setDuration(350L)
                .setStartDelay(200L)
                .start();

        // Fade out so it finishes just as the overlay is removed
        long fadeDuration = 500L;
        long fadeOutAt = Math.max(0L, lifespanMs(type) - fadeDuration);
        main.postDelayed(() -> card.animate()
                .alpha(0f)
                .scaleX(0.85f).scaleY(0.85f)
                .setDuration(fadeDuration)
                .start(), fadeOutAt);
    }

    private static String defaultMessage(String type) {
        if (type == null) type = "confetti";
        switch (type) {
            case "cannons":   return "Boom!\nExclusive offers\njust unlocked";
            case "fireworks": return "Spectacular!\nPremium rewards\nawait you";
            case "rain":      return "It's raining\ndiscounts & offers!";
            case "confetti":
            default:          return "Congrats!\nYou've been selected\nfor a special discount";
        }
    }

    private static String defaultEmoji(String type) {
        if (type == null) type = "confetti";
        switch (type) {
            case "cannons":   return "💥"; // 💥
            case "fireworks": return "🎆"; // 🎆
            case "rain":      return "🌧"; // 🌧
            case "confetti":
            default:          return "🎉"; // 🎉
        }
    }

    // ---------------- helpers ----------------

    private static View findOverlay(ViewGroup root) {
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (OVERLAY_TAG.equals(child.getTag())) return child;
        }
        return null;
    }

    private static Party party(int angle, int spread, float speed, float maxSpeed,
                               Position position, EmitterConfig emitter, long ttl,
                               List<Integer> colors, List<Shape> shapes, int delay) {
        return new Party(
                angle, spread, speed, maxSpeed, 0.9f,
                SIZES, colors, shapes, ttl, true,
                position, delay,
                new Rotation(true, 1f, 0.5f, 8f, 1.5f),
                emitter);
    }

    // ---------------- palettes & shapes ----------------

    private static final List<Integer> PALETTE = Arrays.asList(
            Color.parseColor("#FCE18A"),
            Color.parseColor("#FF726D"),
            Color.parseColor("#B48DEF"),
            Color.parseColor("#F4306D"),
            Color.parseColor("#6FE7DD"));

    /** Brighter / more saturated colors for fireworks. */
    private static final List<Integer> BRIGHT_PALETTE = Arrays.asList(
            Color.parseColor("#FFEB3B"),
            Color.parseColor("#FF4081"),
            Color.parseColor("#00E5FF"),
            Color.parseColor("#76FF03"),
            Color.parseColor("#FF6E40"),
            Color.parseColor("#E040FB"));

    private static final List<Integer> RAIN_PALETTE = Arrays.asList(
            Color.parseColor("#4FC3F7"),
            Color.parseColor("#29B6F6"),
            Color.parseColor("#0288D1"),
            Color.parseColor("#81D4FA"),
            Color.parseColor("#B3E5FC"));

    private static final List<Size> SIZES = Arrays.asList(
            Size.Companion.getSMALL(),
            Size.Companion.getMEDIUM(),
            Size.Companion.getLARGE());

    private static final List<Shape> SHAPES =
            Arrays.<Shape>asList(Shape.Square.INSTANCE, Shape.Circle.INSTANCE);

    /** Rain uses only circular droplets for a cleaner look. */
    private static final List<Shape> RAIN_SHAPES =
            Collections.<Shape>singletonList(Shape.Circle.INSTANCE);
}
