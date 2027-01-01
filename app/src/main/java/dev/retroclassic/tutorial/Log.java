package dev.retroclassic.tutorial;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Append-only probe log in the app's own files, capped at 3 MB.
 *
 * <p>Every line also goes to logcat under the tag {@code ClassicTutorial}, so a session driving
 * the device over adb can watch gates fire live instead of exporting the file afterwards.
 */
final class Log {
    private static final long CAP = 3 * 1024 * 1024;
    private static final String TAG = "ClassicTutorial";

    private Log() {}

    static File file(Context c) { return new File(c.getFilesDir(), "probe.log"); }

    static synchronized void line(Context c, String text) {
        File f = file(c);
        if (f.length() > CAP) return;
        android.util.Log.i(TAG, text);
        String stamp = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(new Date());
        try (FileOutputStream out = new FileOutputStream(f, true)) {
            out.write((stamp + " " + text + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            // nothing useful to do
        }
    }

    static synchronized String tail(Context c, int chars) {
        try {
            String all = new String(Files.readAllBytes(file(c).toPath()), StandardCharsets.UTF_8);
            return all.substring(Math.max(0, all.length() - chars));
        } catch (IOException e) {
            return "(empty)";
        }
    }
}
