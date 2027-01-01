package dev.retroclassic.tutorial;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import java.util.LinkedHashSet;
import java.util.Set;

/** Names the buttons being pressed in a chip over whatever is on screen. Never takes input. */
final class Overlay {
    private static final long LINGER_MS = 1200;

    private final AccessibilityService service;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> held = new LinkedHashSet<>();
    private final Set<String> combo = new LinkedHashSet<>();
    private TextView chip;
    private boolean atTop;

    private final Runnable hide = () -> { if (chip != null) chip.setVisibility(View.INVISIBLE); };

    Overlay(AccessibilityService service) { this.service = service; }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("probe", Context.MODE_PRIVATE); }

    /** May be called from any thread. */
    void press(String name, boolean down) {
        main.post(() -> {
            if (!prefs(service).getBoolean("show", true)) { remove(); held.clear(); return; }
            if (down) {
                if (held.isEmpty()) combo.clear();
                held.add(name);
                combo.add(name);
                show(String.join(" + ", combo));
            } else if (held.remove(name) && held.isEmpty()) {
                main.postDelayed(hide, LINGER_MS);
            }
        });
    }

    private void show(String text) {
        main.removeCallbacks(hide);
        boolean top = prefs(service).getBoolean("top", false);
        if (chip != null && top != atTop) remove();
        if (chip == null) {
            atTop = top;
            float d = service.getResources().getDisplayMetrics().density;
            chip = new TextView(service);
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(28);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding((int) (20 * d), (int) (10 * d), (int) (20 * d), (int) (10 * d));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xE6000000);
            bg.setCornerRadius(16 * d);
            bg.setStroke((int) (2 * d), Color.WHITE);
            chip.setBackground(bg);
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = (top ? Gravity.TOP : Gravity.BOTTOM) | Gravity.CENTER_HORIZONTAL;
            lp.y = (int) (48 * d);
            service.getSystemService(WindowManager.class).addView(chip, lp);
        }
        chip.setText(text);
        chip.setVisibility(View.VISIBLE);
    }

    void remove() {
        main.removeCallbacks(hide);
        if (chip != null) service.getSystemService(WindowManager.class).removeView(chip);
        chip = null;
    }
}
