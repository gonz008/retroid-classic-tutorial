package dev.retroclassic.tutorial;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

/** Logs what each screen exposes. Reads only; never taps or types. */
public class ProbeService extends AccessibilityService {
    private static final int MAX_NODES = 250;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Buttons buttons;
    private Overlay overlay;
    private String front = "?";
    private int lastDump;

    private final Runnable dump = this::dumpScreen;

    @Override
    protected void onServiceConnected() {
        Log.line(this, "PROBE on");
        overlay = new Overlay(this);
        buttons = new Buttons(this, new Buttons.Listener() {
            @Override public void press(String name, boolean down) { overlay.press(name, down); }

            @Override public void seen() {
                main.post(() -> {
                    Log.line(ProbeService.this, "BUTTONS >>> START+SELECT seen, front app " + front);
                    Vibrator v = getSystemService(Vibrator.class);
                    if (v != null) v.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE));
                });
            }
        });
        buttons.start();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        String pkg = String.valueOf(e.getPackageName());
        if (pkg.equals(getPackageName())) return;
        int type = e.getEventType();
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            front = pkg;
            Log.line(this, "WINDOW " + pkg + " / " + e.getClassName());
        } else if (type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            AccessibilityNodeInfo node = e.getSource();
            Log.line(this, "EVENT " + AccessibilityEvent.eventTypeToString(type) + " " + pkg + " "
                    + (node == null ? "(no node)" : describe(node)));
        }
        main.removeCallbacks(dump);
        main.postDelayed(dump, 500);
    }

    private void dumpScreen() {
        StringBuilder out = new StringBuilder();
        int[] count = {0};
        for (AccessibilityWindowInfo w : getWindows()) {
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null || getPackageName().contentEquals(String.valueOf(root.getPackageName()))) continue;
            out.append("\n  [window ").append(root.getPackageName()).append(" type ").append(w.getType()).append(']');
            walk(root, 1, out, count);
        }
        String text = out.toString();
        if (text.hashCode() == lastDump) return;
        lastDump = text.hashCode();
        Log.line(this, "SCREEN " + count[0] + " nodes" + text);
    }

    private void walk(AccessibilityNodeInfo n, int depth, StringBuilder out, int[] count) {
        if (n == null || count[0] >= MAX_NODES || depth > 30) return;
        count[0]++;
        out.append('\n');
        for (int i = 0; i <= depth && i < 12; i++) out.append(' ');
        out.append(describe(n));
        for (int i = 0; i < n.getChildCount(); i++) walk(n.getChild(i), depth + 1, out, count);
    }

    private static String describe(AccessibilityNodeInfo n) {
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        StringBuilder s = new StringBuilder(String.valueOf(n.getClassName()).replaceFirst(".*\\.", ""));
        s.append(' ').append(r.toShortString());
        if (n.getViewIdResourceName() != null) s.append(" id=").append(n.getViewIdResourceName());
        boolean hidden = n.isPassword() || n.isEditable();
        if (!hidden && n.getText() != null) s.append(" text='").append(clip(n.getText())).append('\'');
        if (!hidden && n.getContentDescription() != null) s.append(" desc='").append(clip(n.getContentDescription())).append('\'');
        if (n.isFocused()) s.append(" FOCUSED");
        if (n.isSelected()) s.append(" SELECTED");
        if (n.isClickable()) s.append(" click");
        return s.toString();
    }

    private static String clip(CharSequence c) {
        String s = c.toString().replace('\n', ' ');
        return s.length() > 60 ? s.substring(0, 60) + "…" : s;
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        main.removeCallbacks(dump);
        if (buttons != null) buttons.stop();
        if (overlay != null) overlay.remove();
        Log.line(this, "PROBE off");
        super.onDestroy();
    }
}
