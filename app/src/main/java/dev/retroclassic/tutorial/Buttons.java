package dev.retroclassic.tutorial;

import android.content.Context;
import java.io.DataInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.*;

/**
 * Reads /dev/input/event* as root, below Android's input system, so presses are seen whatever app
 * is in front. Raw 24-byte records are read instead of getevent's text, which can be held in a
 * buffer when piped.
 */
final class Buttons {
    private static final int EV_KEY = 1, EV_ABS = 3;
    private static final int SELECT = 314, START = 315, HAT_X = 16, HAT_Y = 17;
    private static final int GAS = 9, BRAKE = 10;

    interface Listener {
        void seen();
        void press(String name, boolean down);
    }

    private final Context context;
    private final Listener listener;
    private final Map<Integer, String> axes = new HashMap<>();
    private final List<Process> readers = new ArrayList<>();
    private final Set<Integer> held = new HashSet<>();
    private volatile boolean stopped;

    Buttons(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    void start() {
        new Thread(() -> {
            String list = Root.run("for d in /sys/class/input/event*; do echo \"${d##*/}|$(cat $d/device/name)\"; done");
            if (list == null) {
                Log.line(context, "BUTTONS no root: cannot read input devices");
                return;
            }
            for (String row : list.split("\n")) {
                String[] part = row.split("\\|", 2);
                if (part.length == 2 && part[0].matches("event\\d+")) read(part[0], part[1]);
            }
        }).start();
    }

    private void read(String node, String name) {
        try {
            Process p = Root.start("exec cat /dev/input/" + node);
            synchronized (readers) {
                if (stopped) { p.destroy(); return; }
                readers.add(p);
            }
            Log.line(context, "BUTTONS listening " + node + " = " + name);
            new Thread(() -> {
                byte[] raw = new byte[24];
                try (DataInputStream in = new DataInputStream(p.getInputStream())) {
                    while (!stopped) {
                        in.readFully(raw);
                        ByteBuffer b = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
                        handle(node, b.getShort(16) & 0xffff, b.getShort(18) & 0xffff, b.getInt(20));
                    }
                } catch (Exception e) {
                    if (!stopped) Log.line(context, "BUTTONS " + node + " ended");
                }
            }).start();
        } catch (Exception e) {
            Log.line(context, "BUTTONS " + node + " failed: " + e);
        }
    }

    private synchronized void handle(String node, int type, int code, int value) {
        if (type == EV_ABS && (code == HAT_X || code == HAT_Y)) {
            Log.line(context, "BUTTONS " + node + (code == HAT_X ? " HAT_X " : " HAT_Y ") + value);
            String dir = value == 0 ? null : code == HAT_X ? (value < 0 ? "D-pad Left" : "D-pad Right")
                    : (value < 0 ? "D-pad Up" : "D-pad Down");
            axis(code, dir);
        } else if (type == EV_ABS && (code == GAS || code == BRAKE)) {
            // Analog triggers; their range is not known, so any clear travel counts.
            axis(code, value > 40 ? (code == GAS ? "R2" : "L2") : null);
        } else if (type == EV_KEY && value != 2) { // 2 = auto-repeat
            Log.line(context, "BUTTONS " + node + " code " + code + " " + label(code) + (value == 1 ? " down" : " up"));
            if (value == 1) held.add(code); else held.remove(code);
            String name = label(code);
            // BTN_TOUCH (330) reaches the gate engine like any other button, so a gate can ask
            // for a tap. Note for anyone testing this remotely: "input tap" injects above
            // Android's input system and produces NOTHING on the touch node, so only a real
            // finger - or sendevent on the touchscreen's own event node - satisfies a touch gate.
            listener.press(name.equals("?") ? "Button " + code : name, value == 1);
            if (value == 1 && (code == START || code == SELECT) && held.contains(START) && held.contains(SELECT)) {
                listener.seen();
            }
        }
    }

    private void axis(int code, String now) {
        String before = now == null ? axes.remove(code) : axes.put(code, now);
        if (Objects.equals(before, now)) return;
        if (before != null) listener.press(before, false);
        if (now != null) listener.press(now, true);
    }

    private static String label(int code) {
        switch (code) {
            case 304: return "A";
            case 305: return "B";
            case 307: return "X";
            case 308: return "Y";
            case 310: return "L1";
            case 311: return "R1";
            case 312: return "L2";
            case 313: return "R2";
            case SELECT: return "SELECT";
            case START: return "START";
            case 316: return "MODE";
            case 317: return "L3";
            case 318: return "R3";
            case 158: return "BACK";
            case 102: return "HOME";
            case 172: return "HOMEPAGE";
            case 114: return "VOL-";
            case 115: return "VOL+";
            case 116: return "POWER";
            case 330: return "TOUCH";
            default: return "?";
        }
    }

    void stop() {
        stopped = true;
        synchronized (readers) {
            for (Process p : readers) p.destroy();
            readers.clear();
        }
        new Thread(() -> Root.run("pkill -f '^cat /dev/input/event'")).start();
    }
}
