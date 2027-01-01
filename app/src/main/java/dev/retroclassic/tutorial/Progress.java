package dev.retroclassic.tutorial;

import android.content.Context;
import android.content.SharedPreferences;

/** Which chapters are done, and how far into one the user got. */
final class Progress {
    static final int NOT_STARTED = 0, IN_PROGRESS = 1, DONE = 2;

    private Progress() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("tutorial", Context.MODE_PRIVATE);
    }

    static boolean tipsOn(Context c) { return p(c).getBoolean("tips", true); }

    static void setTipsOn(Context c, boolean on) { p(c).edit().putBoolean("tips", on).apply(); }

    static int state(Context c, String chapter) { return p(c).getInt(chapter + ".state", NOT_STARTED); }

    static void setState(Context c, String chapter, int state) {
        p(c).edit().putInt(chapter + ".state", state).apply();
    }

    static int step(Context c, String chapter) { return p(c).getInt(chapter + ".step", 0); }

    static void setStep(Context c, String chapter, int step) {
        p(c).edit().putInt(chapter + ".step", step).apply();
    }

    /** Puts a finished chapter back on the shelf so it runs again. */
    static void rearm(Context c, String chapter) {
        p(c).edit().putInt(chapter + ".state", NOT_STARTED).putInt(chapter + ".step", 0).apply();
    }

    static void resetAll(Context c) { p(c).edit().clear().apply(); }

    static String label(int state) {
        switch (state) {
            case DONE: return "done";
            case IN_PROGRESS: return "in progress";
            default: return "not started";
        }
    }
}
