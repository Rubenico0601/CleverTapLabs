package com.example.clevertaplab;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.button.MaterialButton;
import com.clevertap.android.sdk.inapp.customtemplates.CustomTemplateContext;
import com.clevertap.android.sdk.inapp.customtemplates.TemplatePresenter;

public class CleverTapPromoCardPresenter implements TemplatePresenter {

    private static final String TAG = "CT_PromoCard";
    private Dialog currentDialog;

    @Override
    public void onPresent(@NonNull CustomTemplateContext.TemplateContext context) {
        Log.d(TAG, "onPresent called");

        Activity activity = MyApplication.getCurrentActivity();

        if (activity == null || activity.isFinishing()) {
            Log.e(TAG, "No valid foreground activity. Dismissing template.");
            context.setDismissed();
            return;
        }

        try {
            // Get template arguments
            String title = context.getString("title");
            String message = context.getString("message");
            String ctaText = context.getString("ctaText");

            if (title == null) title = "Special Offer";
            if (message == null) message = "Check out our amazing new features and exclusive deals just for you!";
            if (ctaText == null) ctaText = "Learn More";

            Log.d(TAG, "Showing dialog - Title: " + title + ", Message: " + message);

            // Create custom dialog
            currentDialog = new Dialog(activity);
            currentDialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            currentDialog.setContentView(R.layout.dialog_promo_card);
            currentDialog.setCancelable(true);

            // Make dialog background transparent
            Window window = currentDialog.getWindow();
            if (window != null) {
                window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                window.setDimAmount(0.6f);
            }

            // Find views
            TextView tvTitle = currentDialog.findViewById(R.id.tvTitle);
            TextView tvMessage = currentDialog.findViewById(R.id.tvMessage);
            MaterialButton btnCta = currentDialog.findViewById(R.id.btnCta);
            TextView tvDismiss = currentDialog.findViewById(R.id.tvDismiss);
            ImageButton btnClose = currentDialog.findViewById(R.id.btnClose);

            // Set content from CleverTap
            tvTitle.setText(title);
            tvMessage.setText(message);
            btnCta.setText(ctaText);

            // CTA button click
            btnCta.setOnClickListener(v -> {
                Log.d(TAG, "CTA clicked");
                animateButtonClick(v);
                v.postDelayed(() -> {
                    try {
                        context.triggerActionArgument("ctaAction", null);
                    } catch (Exception e) {
                        Log.e(TAG, "Error triggering ctaAction", e);
                    }
                    dismissWithAnimation();
                    context.setDismissed();
                }, 150);
            });

            // Dismiss actions
            View.OnClickListener dismissListener = v -> {
                Log.d(TAG, "Dismiss clicked");
                dismissWithAnimation();
                context.setDismissed();
            };

            tvDismiss.setOnClickListener(dismissListener);
            btnClose.setOnClickListener(dismissListener);

            // Dialog cancel listener
            currentDialog.setOnCancelListener(dialog -> {
                Log.d(TAG, "Dialog cancelled");
                context.setDismissed();
            });

            // Show dialog with entrance animation
            currentDialog.show();
            animateEntrance(currentDialog);

            // Mark as presented
            context.setPresented();
            Log.d(TAG, "Template marked as presented");

        } catch (Exception e) {
            Log.e(TAG, "Error in onPresent", e);
            context.setDismissed();
        }
    }

    private void animateEntrance(Dialog dialog) {
        View contentView = dialog.findViewById(android.R.id.content);
        if (contentView != null) {
            View dialogView = ((ViewGroup) contentView).getChildAt(0);
            if (dialogView != null) {
                // Start state
                dialogView.setAlpha(0f);
                dialogView.setScaleX(0.8f);
                dialogView.setScaleY(0.8f);
                dialogView.setTranslationY(100f);

                // Animate to final state
                dialogView.animate()
                        .alpha(1f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .translationY(0f)
                        .setDuration(400)
                        .setInterpolator(new OvershootInterpolator(0.8f))
                        .start();
            }
        }
    }

    private void animateButtonClick(View view) {
        view.animate()
                .scaleX(0.95f)
                .scaleY(0.95f)
                .setDuration(100)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(100)
                        .start())
                .start();
    }

    private void dismissWithAnimation() {
        if (currentDialog == null || !currentDialog.isShowing()) return;

        View contentView = currentDialog.findViewById(android.R.id.content);
        if (contentView != null) {
            View dialogView = ((ViewGroup) contentView).getChildAt(0);
            if (dialogView != null) {
                dialogView.animate()
                        .alpha(0f)
                        .scaleX(0.9f)
                        .scaleY(0.9f)
                        .translationY(50f)
                        .setDuration(200)
                        .setInterpolator(new DecelerateInterpolator())
                        .withEndAction(() -> {
                            try {
                                if (currentDialog != null && currentDialog.isShowing()) {
                                    currentDialog.dismiss();
                                    currentDialog = null;
                                }
                            } catch (Exception e) {
                                Log.e(TAG, "Error dismissing dialog", e);
                            }
                        })
                        .start();
                return;
            }
        }

        // Fallback if animation setup fails
        try {
            currentDialog.dismiss();
            currentDialog = null;
        } catch (Exception e) {
            Log.e(TAG, "Error dismissing dialog", e);
        }
    }

    @Override
    public void onClose(@NonNull CustomTemplateContext.TemplateContext context) {
        Log.d(TAG, "onClose called");

        try {
            if (currentDialog != null && currentDialog.isShowing()) {
                currentDialog.dismiss();
                currentDialog = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error dismissing dialog in onClose", e);
        }

        context.setDismissed();
        Log.d(TAG, "Template marked as dismissed");
    }
}
