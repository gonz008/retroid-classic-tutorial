package dev.retroclassic.tutorial;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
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

/** Probe controls. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 48, 48, 48);
        TextView info = new TextView(this);
        info.setText("Probe build " + version() + "\n\nTurn it on, use the console, then come back and save the log.");
        info.setTextSize(18);
        box.addView(info);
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
