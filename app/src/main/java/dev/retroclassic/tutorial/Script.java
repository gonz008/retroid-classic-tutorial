package dev.retroclassic.tutorial;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The first-run script, taken from recording #1 (Jan 1, 2027).
 *
 * <p>Gates ask for a kind of thing, never a particular one — "open any game folder", so the script
 * does not care which systems a unit has. The screen shapes in {@link Shapes} are deliberately
 * vague until the probe log says what Cocoon exposes; a gate that cannot recognise its destination
 * still finishes on the button press plus a change of screen.
 */
final class Script {
    static final String COCOON = "rip.moth.cocoonshell";

    private Script() {}

    /**
     * Screen shapes, written against the labels Cocoon and SystemUI actually expose
     * (probe log, Jan 1, 2027).
     *
     * <p>Cocoon gives no selection events and never marks an item as selected, so a gate can
     * recognise a *screen* but never "the thing you are pointing at". Where Cocoon exposes
     * nothing at all — game pages, the activity log, an app's option menu — there is no shape
     * here and the gate leans on the button press plus a change of screen instead.
     */
    static final class Shapes {
        static final Match COCOON_ANY = Match.pkg(COCOON);
        /** "Open / Edit" on a platform. \\b so "Edit grid" in the main menu doesn't count. */
        static final Match ITEM_MENU = Match.pkgWords(COCOON, "\\bopen\\b.*\\bedit\\b");
        static final Match COCOON_MENU = Match.pkgWords(COCOON, "manage presets|edit grid|cocoon settings");
        static final Match SORT_MENU = Match.pkgWords(COCOON, "recently played|most played|folders last");
        static final Match ALL_APPS = Match.pkgWords(COCOON, "all apps");
        static final Match NOTIFICATIONS = Match.pkgWords(COCOON, "clear all notifications");
        static final Match CONVERSATIONS = Match.pkgWords(COCOON, "conversations");
        static final Match SHADE = Match.pkg("com.android.systemui");
        static final Match CONTROLLER = Match.pkgWords("com.android.systemui", "controller style");
        static final Match AIRPLANE_ON = Match.pkgWords("com.android.systemui", "airplane mode, on");
    }

    static List<Chapter> chapters() {
        List<Chapter> all = new ArrayList<>();

        all.add(new Chapter("moving", "Getting around", Arrays.asList(
                Gate.press("right", "Move along the shelf. Press Right.", "D-pad Right"),
                Gate.press("left", "And back the other way. Press Left.", "D-pad Left"),
                Gate.press("down", "Now down a row. Press Down.", "D-pad Down"),
                Gate.press("up", "And up again. Press Up.", "D-pad Up"),
                Gate.open("open", "Open anything you like. Press A.", "A"),
                Gate.open("back", "Go back where you came from. Press B.", "B")
        )));

        all.add(new Chapter("games", "Systems and games", Arrays.asList(
                Gate.open("folder", "Open any game folder. Press A on it.", "A"),
                Gate.open("game", "Open any game to see its page. Press A.", "A"),
                Gate.press("media", "Press Right for its screenshots.", "D-pad Right"),
                Gate.press("activity", "Press Right again to see how long you've played.",
                        "D-pad Right"),
                Gate.open("out", "Press B until you're back at the shelf.", "B")
        )));

        all.add(new Chapter("menus", "Menus", Arrays.asList(
                Gate.press("menu", "Press Select to open Cocoon's menu.", "SELECT")
                        .landingOn(Shapes.COCOON_MENU),
                Gate.open("sort", "Choose Sort.", "A").landingOn(Shapes.SORT_MENU),
                Gate.open("order", "Pick any order.", "A"),
                Gate.press("item", "Press Y on anything for its options.", "Y")
                        .landingOn(Shapes.ITEM_MENU),
                Gate.press("itemout", "Press B to close that.", "B")
        )));

        all.add(new Chapter("panels", "The side panels", Arrays.asList(
                Gate.press("right1", "Press R1 for notifications and brightness.", "R1")
                        .landingOn(Shapes.NOTIFICATIONS),
                Gate.press("close1", "Press B to close it.", "B"),
                Gate.press("left1", "Press L1 for the other panel.", "L1")
                        .landingOn(Shapes.CONVERSATIONS),
                Gate.press("close2", "Press B to close it.", "B")
        )));

        all.add(new Chapter("apps", "Apps and settings", Arrays.asList(
                Gate.open("apps", "Go down to the row of apps and open it. Press A.", "A")
                        .landingOn(Shapes.ALL_APPS),
                Gate.press("appmenu", "Press Y on any app for its options.", "Y"),
                Gate.press("appout", "Press B to close that.", "B"),
                Gate.reach("menu2", "Open the menu again. Press Select.", Shapes.COCOON_MENU),
                Gate.open("settings", "Choose Cocoon settings.", "A"),
                Gate.open("settingsout", "Press B to come back.", "B")
        )));

        all.add(new Chapter("android", "Android underneath", Arrays.asList(
                Gate.reach("shade", "Drag down from the very top of the screen.", Shapes.SHADE),
                Gate.reach("grid", "Drag down once more for the full set of switches.",
                        Shapes.CONTROLLER),
                Gate.reach("home", "Flick up from the very bottom to go home.", Shapes.COCOON_ANY)
        )));

        return all;
    }

    static Chapter byId(String id) {
        for (Chapter c : chapters()) if (c.id.equals(id)) return c;
        return null;
    }
}
