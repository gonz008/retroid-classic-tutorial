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

/** Watches the screen and the controller: logs what it sees, and runs the tutorial's gates. */
public class ProbeService extends AccessibilityService {
    /** Raised from 250 after the first probe run truncated 20 of its 136 dumps. */
    private static final int MAX_NODES = 700;

    private static ProbeService live;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Buttons buttons;
    private Overlay overlay;
    private GateRunner runner;
    private String front = "?";
    private long lastLogged;
    private Snapshot snapshot;

    private final Runnable dump = this::readScreen;

    /** The screen as last read, for whoever needs it. */
    static Snapshot current() { return live == null ? null : live.snapshot; }

    static boolean up() { return live != null; }

    static void play(String chapterId) {
        if (live != null) live.runner.start(chapterId, live.snapshot);
    }

    static void halt() {
        if (live != null) live.runner.stop();
    }

    @Override
    protected void onServiceConnected() {
        live = this;
        runner = new GateRunner(this);
        overlay = new Overlay(this);
        Log.line(this, "PROBE on");
        buttons = new Buttons(this, new Buttons.Listener() {
            @Override
            public void press(String name, boolean down) {
                overlay.press(name, down);
                if (down) main.post(() -> runner.onButton(name));
            }

            @Override
            public void seen() {
                main.post(() -> {
                    Log.line(ProbeService.this, "BUTTONS >>> START+SELECT seen, front app " + front);
                    if (runner.running()) {
                        runner.skip();
                        return;
                    }
                    Vibrator v = getSystemService(Vibrator.class);
                    if (v != null) {
                        v.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE));
                    }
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
                && type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
                && type != AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            AccessibilityNodeInfo node = e.getSource();
            Log.line(this, "EVENT " + AccessibilityEvent.eventTypeToString(type) + " " + pkg + " "
                    + (node == null ? "(no node)" : describe(node)));
        }
        main.removeCallbacks(dump);
        main.postDelayed(dump, 350);
    }

    /** Builds the snapshot a gate is tested against, and logs the tree while the probe is of use. */
    private void readScreen() {
        StringBuilder log = new StringBuilder();
        StringBuilder flat = new StringBuilder();
        int[] count = {0};
        String pkg = front;
        for (AccessibilityWindowInfo w : getWindows()) {
            AccessibilityNodeInfo root = w.getRoot();
            if (root == null) continue;
            String rootPkg = String.valueOf(root.getPackageName());
            if (getPackageName().equals(rootPkg)) continue;
            if (w.isActive()) pkg = rootPkg;
            log.append("\n  [window ").append(rootPkg).append(" type ").append(w.getType()).append(']');
            walk(root, 1, log, flat, count);
        }
        snapshot = new Snapshot(pkg, flat.toString(), count[0]);
        runner.onScreen(snapshot);

        if (snapshot.signature != lastLogged) {
            lastLogged = snapshot.signature;
            Log.line(this, "SCREEN " + count[0] + " nodes" + log);
        }
    }

    private void walk(AccessibilityNodeInfo n, int depth, StringBuilder log, StringBuilder flat, int[] count) {
        if (n == null || count[0] >= MAX_NODES || depth > 30) return;
        count[0]++;
        log.append('\n');
        for (int i = 0; i <= depth && i < 12; i++) log.append(' ');
        log.append(describe(n));
        if (!n.isPassword() && !n.isEditable()) {
            if (n.getText() != null) flat.append(Match.norm(n.getText())).append('\n');
            if (n.getContentDescription() != null) flat.append(Match.norm(n.getContentDescription())).append('\n');
        }
        for (int i = 0; i < n.getChildCount(); i++) walk(n.getChild(i), depth + 1, log, flat, count);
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
        return s.length() > 60 ? s.substring(0, 60) + "\u2026" : s;
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        live = null;
        main.removeCallbacks(dump);
        if (runner != null) runner.stop();
        if (buttons != null) buttons.stop();
        if (overlay != null) overlay.remove();
        Log.line(this, "PROBE off");
        super.onDestroy();
    }
}
