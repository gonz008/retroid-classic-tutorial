package dev.retroclassic.tutorial;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The prompt the user sees, over whatever app they are in.
 *
 * <p>Two windows, because one window cannot be partly touchable: the card itself swallows nothing
 * and passes every press through to the app underneath, while the skip chip is a small separate
 * window that can be tapped.
 */
final class GateCard {
    private final AccessibilityService service;
    private final float d;
    private LinearLayout card;
    private TextView promptView, chipView, hintView;
    private TextView skip;
    private Runnable onSkip;

    GateCard(AccessibilityService service) {
        this.service = service;
        this.d = service.getResources().getDisplayMetrics().density;
    }

    private WindowManager wm() { return service.getSystemService(WindowManager.class); }

    private int dp(float v) { return (int) (v * d); }

    void show(String prompt, String chip, int step, int total) {
        if (card == null) build();
        promptView.setText(prompt);
        hintView.setText("Step " + step + " of " + total);
        if (chip == null) {
            chipView.setVisibility(View.GONE);
        } else {
            chipView.setVisibility(View.VISIBLE);
            chipView.setText(chip);
        }
        card.setVisibility(View.VISIBLE);
        hideSkip();
    }

    private void build() {
        card = new LinearLayout(service);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(22), dp(16), dp(22), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF21B1D27);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(2), 0xFF4ED6B0);
        card.setBackground(bg);

        hintView = new TextView(service);
        hintView.setTextColor(0xFF8F93A8);
        hintView.setTextSize(13);
        card.addView(hintView);

        promptView = new TextView(service);
        promptView.setTextColor(Color.WHITE);
        promptView.setTextSize(22);
        promptView.setPadding(0, dp(4), 0, 0);
        card.addView(promptView);

        chipView = new TextView(service);
        chipView.setTextColor(0xFF1B1D27);
        chipView.setTextSize(20);
        chipView.setPadding(dp(16), dp(6), dp(16), dp(6));
        GradientDrawable chipBg = new GradientDrawable();
        chipBg.setColor(0xFF4ED6B0);
        chipBg.setCornerRadius(dp(12));
        chipView.setBackground(chipBg);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(12);
        card.addView(chipView, clp);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.y = dp(28);
        wm().addView(card, lp);
    }

    /** Shown only once someone has been stuck a while, so it never nags. */
    void offerSkip(Runnable action) {
        onSkip = action;
        if (skip == null) {
            skip = new TextView(service);
            skip.setText("Stuck? Tap to move on  ·  or press Start + Select");
            skip.setTextColor(Color.WHITE);
            skip.setTextSize(15);
            skip.setPadding(dp(18), dp(10), dp(18), dp(10));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xF2303447);
            bg.setCornerRadius(dp(14));
            skip.setBackground(bg);
            skip.setOnClickListener(v -> { if (onSkip != null) onSkip.run(); });
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
            lp.y = dp(24);
            wm().addView(skip, lp);
        }
        skip.setVisibility(View.VISIBLE);
    }

    void hideSkip() { if (skip != null) skip.setVisibility(View.GONE); }

    /** A moment of acknowledgement, so finishing a step feels like something. */
    void flash(String text) {
        if (card == null) return;
        chipView.setVisibility(View.GONE);
        promptView.setText(text);
        hideSkip();
    }

    void remove() {
        if (card != null) wm().removeView(card);
        if (skip != null) wm().removeView(skip);
        card = null;
        skip = null;
        onSkip = null;
    }
}
