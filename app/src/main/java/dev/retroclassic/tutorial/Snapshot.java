package dev.retroclassic.tutorial;

/** What is on screen right now, flattened to something a gate can be tested against. */
final class Snapshot {
    final String pkg;
    /** Every visible label, lower-cased and run together. */
    final String text;
    final int items;
    final long signature;

    Snapshot(String pkg, String text, int items) {
        this.pkg = pkg == null ? "" : pkg;
        this.text = text;
        this.items = items;
        this.signature = (this.pkg + "\u0000" + text + "\u0000" + items).hashCode();
    }
}
