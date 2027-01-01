package dev.retroclassic.tutorial;

import android.accessibilityservice.AccessibilityService;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.util.HashSet;
import java.util.Set;

/**
 * Runs one chapter: shows a prompt, waits for the user to actually do it, moves on.
 *
 * <p>Nothing advances on a timer. A gate finishes only when its conditions are all met, which is
 * the whole point — the console will not go forward until the action is done.
 */
final class GateRunner {
    private static final long STUCK_MS = 15000;
    private static final long CELEBRATE_MS = 850;

    private final AccessibilityService service;
    private final GateCard card;
    private final Handler main = new Handler(Looper.getMainLooper());

    private Chapter chapter;
    private int index;
    private Gate gate;
    private long startSignature;
    private boolean sawChange;
    private final Set<String> pressed = new HashSet<>();
    private boolean settling;

    private final Runnable stuck = this::showStuck;

    GateRunner(AccessibilityService service) {
        this.service = service;
        this.card = new GateCard(service);
    }

    private void showStuck() { card.offerSkip(this::skip); }

    boolean running() { return chapter != null; }

    void start(String chapterId, Snapshot now) {
        Chapter c = Script.byId(chapterId);
        if (c == null) return;
        chapter = c;
        index = Progress.step(service, c.id);
        if (index >= c.gates.size()) index = 0;
        Progress.setState(service, c.id, Progress.IN_PROGRESS);
        Log.line(service, "GATE chapter '" + c.id + "' from step " + index);
        enter(now);
    }

    private void enter(Snapshot now) {
        settling = false;
        gate = chapter.gates.get(index);
        pressed.clear();
        sawChange = false;
        startSignature = now == null ? 0 : now.signature;
        Progress.setStep(service, chapter.id, index);
        card.show(gate.prompt, gate.chip(), index + 1, chapter.gates.size());
        main.removeCallbacks(stuck);
        main.postDelayed(stuck, STUCK_MS);
        Log.line(service, "GATE step " + (index + 1) + "/" + chapter.gates.size() + " " + gate.id
                + " — " + gate.prompt);
    }

    void onButton(String name) {
        if (gate == null || settling) return;
        pressed.add(name);
        check(null);
    }

    void onScreen(Snapshot now) {
        if (gate == null || settling) return;
        if (now != null && now.signature != startSignature) sawChange = true;
        check(now);
    }

    private void check(Snapshot now) {
        if (gate.buttons != null && gate.buttons.length > 0) {
            boolean hit = false;
            for (String b : gate.buttons) if (pressed.contains(b)) hit = true;
            if (!hit) return;
        }
        if (gate.needChange && !sawChange) return;
        if (gate.match != null && !gate.match.test(now)) return;
        done();
    }

    private void done() {
        settling = true;
        main.removeCallbacks(stuck);
        card.flash("Done");
        Vibrator v = service.getSystemService(Vibrator.class);
        if (v != null) v.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE));
        Log.line(service, "GATE done " + gate.id);
        main.postDelayed(this::advance, CELEBRATE_MS);
    }

    /** Start + Select, or the tap on the stuck banner. */
    void skip() {
        if (gate == null || settling) return;
        Log.line(service, "GATE skipped " + gate.id);
        settling = true;
        main.removeCallbacks(stuck);
        main.post(this::advance);
    }

    private void advance() {
        index++;
        if (chapter == null) return;
        if (index >= chapter.gates.size()) {
            Log.line(service, "GATE chapter '" + chapter.id + "' finished");
            Progress.setState(service, chapter.id, Progress.DONE);
            Progress.setStep(service, chapter.id, 0);
            card.flash("That's the lot — " + chapter.title.toLowerCase() + " done.");
            main.postDelayed(this::stop, 2200);
            return;
        }
        enter(ProbeService.current());
    }

    void stop() {
        main.removeCallbacks(stuck);
        chapter = null;
        gate = null;
        card.remove();
    }
}
