package dev.retroclassic.tutorial;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.file.Files;

/** Chapter list, plus the probe controls. */
public class MainActivity extends Activity {
    private LinearLayout chapters;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 48, 48, 48);

        TextView info = new TextView(this);
        info.setText("Classic Tutorial " + version());
        info.setTextSize(20);
        box.addView(info);

        heading(box, "Tutorial");
        chapters = new LinearLayout(this);
        chapters.setOrientation(LinearLayout.VERTICAL);
        box.addView(chapters);
        button(box, "Stop whatever is running", ProbeService::halt);
        button(box, "Start again from scratch", () -> {
            Progress.resetAll(this);
            fillChapters();
            toast("Reset");
        });

        heading(box, "Probe");
        button(box, "Turn probe on", () -> toggle(true));
        button(box, "Turn probe off", () -> toggle(false));
        flip(box, "show", true, "Button presses on screen: shown", "Button presses on screen: hidden");
        flip(box, "top", false, "Presses appear at: top", "Presses appear at: bottom");
        button(box, "Save log to Downloads", this::save);
        button(box, "View log", () -> new AlertDialog.Builder(this)
                .setMessage(Log.tail(this, 6000)).setPositiveButton("Close", null).show());
        button(box, "Clear log", () -> { Log.file(this).delete(); toast("Cleared"); });

        ScrollView scroll = new ScrollView(this);
        scroll.setFitsSystemWindows(true);
        scroll.addView(box);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        fillChapters();
        playFromIntent();
    }

    /**
     * Lets a chapter be started over adb, for testing from a computer:
     * {@code am start -n dev.retroclassic.tutorial/.MainActivity -e play moving}
     */
    private void playFromIntent() {
        String id = getIntent() == null ? null : getIntent().getStringExtra("play");
        if (id == null) return;
        getIntent().removeExtra("play");
        if (Script.byId(id) == null) {
            toast("No chapter called " + id);
            return;
        }
        if (!ProbeService.up()) {
            toast("Turn the probe on first");
            return;
        }
        ProbeService.play(id);
        moveTaskToBack(true);
    }

    private void fillChapters() {
        chapters.removeAllViews();
        for (Chapter c : Script.chapters()) {
            int state = Progress.state(this, c.id);
            TextView name = new TextView(this);
            name.setText(c.title + " — " + Progress.label(state));
            name.setTextSize(16);
            name.setPadding(0, 16, 0, 0);
            chapters.addView(name);

            LinearLayout row = new LinearLayout(this);
            Button play = new Button(this);
            play.setText("Play now");
            play.setOnClickListener(v -> {
                if (!ProbeService.up()) {
                    toast("Turn the probe on first");
                    return;
                }
                ProbeService.play(c.id);
                moveTaskToBack(true);
            });
            row.addView(play);
            if (state == Progress.DONE) {
                Button again = new Button(this);
                again.setText("Show again");
                again.setOnClickListener(v -> { Progress.rearm(this, c.id); fillChapters(); });
                row.addView(again);
            }
            chapters.addView(row);
        }
    }

    private void heading(LinearLayout box, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(Color.DKGRAY);
        t.setTextSize(14);
        t.setPadding(0, 40, 0, 8);
        box.addView(t);
    }

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private void button(LinearLayout box, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void flip(LinearLayout box, String key, boolean def, String on, String off) {
        Button b = new Button(this);
        b.setText(Overlay.prefs(this).getBoolean(key, def) ? on : off);
        b.setOnClickListener(v -> {
            boolean next = !Overlay.prefs(this).getBoolean(key, def);
            Overlay.prefs(this).edit().putBoolean(key, next).apply();
            b.setText(next ? on : off);
        });
        box.addView(b);
    }

    /** Adds or removes only our service, leaving others (Insert Shim) switched on. */
    private void toggle(boolean on) {
        String svc = getPackageName() + "/" + ProbeService.class.getName();
        String script = "SVC='" + svc + "'\n"
                + "cur=$(settings get secure enabled_accessibility_services)\n"
                + "[ \"$cur\" = null ] && cur=''\n"
                + "rest=$(echo \"$cur\" | tr ':' '\\n' | grep -v -x -F \"$SVC\" | grep . | paste -s -d: -)\n"
                + (on ? "new=\"${rest:+$rest:}$SVC\"\n" : "new=\"$rest\"\n")
                + "settings put secure enabled_accessibility_services \"$new\" && echo DONE\n"
                + (on ? "settings put secure accessibility_enabled 1\n" : "");
        new Thread(() -> {
            String out = Root.run(script);
            boolean ok = out != null && out.contains("DONE");
            runOnUiThread(() -> toast(ok ? (on ? "Probe on" : "Probe off") : "Needs root: allow it in Magisk"));
        }).start();
    }

    private void save() {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, "tutorial-probe-" + System.currentTimeMillis() / 1000 + ".txt");
            v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                out.write(Files.readAllBytes(Log.file(this).toPath()));
            }
            toast("Saved to Downloads");
        } catch (Exception e) {
            toast("Nothing to save yet");
        }
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
