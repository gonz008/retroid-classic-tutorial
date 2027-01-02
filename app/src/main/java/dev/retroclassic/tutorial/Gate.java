package dev.retroclassic.tutorial;

/**
 * One step the user has to finish before the run moves on.
 *
 * <p>A gate is deliberately generic: "open any game folder", not "open the SNES folder". It
 * finishes when every condition set on it is met at the same time — a button has been pressed
 * since the gate started, and/or the screen has changed, and/or the screen now matches a shape.
 */
final class Gate {
    final String id;
    final String prompt;
    /** Buttons that satisfy it; any one will do. Null means no button is needed. */
    final String[] buttons;
    /** The screen must become something other than what it was when the gate started. */
    final boolean needChange;
    /** What the screen must look like when the gate finishes. Null means anything. */
    final Match match;

    private Gate(String id, String prompt, String[] buttons, boolean needChange, Match match) {
        this.id = id;
        this.prompt = prompt;
        this.buttons = buttons;
        this.needChange = needChange;
        this.match = match;
    }

    /** Press a button; the screen need not change (moving a highlight, opening a panel). */
    static Gate press(String id, String prompt, String... buttons) {
        return new Gate(id, prompt, buttons, false, null);
    }

    /** Press a button and land somewhere new — the generic "open any one of these" gate. */
    static Gate open(String id, String prompt, String... buttons) {
        return new Gate(id, prompt, buttons, true, null);
    }

    /** Get to a screen, however you like. */
    static Gate reach(String id, String prompt, Match match) {
        return new Gate(id, prompt, null, true, match);
    }

    /** Press a button and land on a particular kind of screen. */
    Gate landingOn(Match m) {
        return new Gate(id, prompt, buttons, true, m);
    }

    /** The chip shown next to the prompt, or null. */
    String chip() {
        if (buttons == null || buttons.length == 0) return null;
        String[] shown = new String[buttons.length];
        for (int i = 0; i < buttons.length; i++) {
            // TOUCH is the kernel's name for BTN_TOUCH; on a chip it should read like English.
            shown[i] = buttons[i].equals("TOUCH") ? "Touch" : buttons[i];
        }
        return String.join(" or ", shown);
    }
}
