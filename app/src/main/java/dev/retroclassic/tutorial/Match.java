package dev.retroclassic.tutorial;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A loose description of a kind of screen. Everything is optional, so a match can be as vague as
 * "any screen belonging to Cocoon" until the probe log says what Cocoon actually exposes.
 */
final class Match {
    private final String pkg;
    private final Pattern text;
    private final int minItems;

    private Match(String pkg, String regex, int minItems) {
        this.pkg = pkg;
        // DOTALL matters: ProbeService puts every label on its own line, so without it a
        // regex spanning two labels ("open" then "edit") can never match. Verified on the
        // device: the item menu really does show both, as separate nodes.
        this.text = regex == null
                ? null
                : Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        this.minItems = minItems;
    }

    static Match pkg(String pkg) { return new Match(pkg, null, 0); }

    /** Any screen whose visible words match, e.g. "open|edit" for an item menu. */
    static Match words(String regex) { return new Match(null, regex, 0); }

    static Match pkgWords(String pkg, String regex) { return new Match(pkg, regex, 0); }

    /** At least this many items on screen — a rough way to say "a grid, not a detail page". */
    Match withItems(int n) { return new Match(pkg, text == null ? null : text.pattern(), n); }

    boolean test(Snapshot s) {
        if (s == null) return false;
        if (pkg != null && !pkg.equalsIgnoreCase(s.pkg)) return false;
        if (text != null && !text.matcher(s.text).find()) return false;
        return s.items >= minItems;
    }

    @Override
    public String toString() {
        return "pkg=" + pkg + " words=" + (text == null ? "-" : text.pattern())
                + (minItems > 0 ? " items>=" + minItems : "");
    }

    /** Lower-cased so matching never depends on how a label is capitalised. */
    static String norm(CharSequence c) {
        return c == null ? "" : c.toString().toLowerCase(Locale.US);
    }
}
