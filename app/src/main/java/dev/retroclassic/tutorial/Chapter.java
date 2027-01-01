package dev.retroclassic.tutorial;

import java.util.List;

/** A run of gates that belong together and can be played on their own. */
final class Chapter {
    final String id;
    final String title;
    final List<Gate> gates;

    Chapter(String id, String title, List<Gate> gates) {
        this.id = id;
        this.title = title;
        this.gates = gates;
    }
}
