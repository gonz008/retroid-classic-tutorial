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
    static final String ARGOSY = "com.nendo.argosy";
    static final String RETROARCH = "com.retroarch.aarch64";
    static final String SYSTEMUI = "com.android.systemui";
    static final String LINPHONE = "org.linphone";
    static final String OBTAINIUM = "dev.imranr.obtainium";
    static final String GKME = "com.zyz4.gkme";
    static final String TAILSOCKS = "io.github.bropines.tailscaled";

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

        // --- Verified against probe.log SCREEN blocks on Jan 1, 2027, on serial 49e325da. ---

        /**
         * Cocoon settings, the index of six sections. Deliberately does NOT key on "look & feel":
         * that string is also the breadcrumb on the Look &amp; feel and Themes pages, so including
         * it made this match all three.
         */
        static final Match SETTINGS =
                Match.pkgWords(COCOON, "grid & layout|library & data|about cocoon fe");
        /**
         * Look &amp; feel. Keyed on rows unique to it — "look & feel" itself is no use, it is also
         * the breadcrumb on the Themes page.
         */
        static final Match LOOK_AND_FEEL =
                Match.pkgWords(COCOON, "surface material|cursor thickness|accent color");
        /** The Themes table: seven category rows, each with a pack dropdown. */
        static final Match THEMES = Match.pkgWords(COCOON,
                "icon overlays|smart folder logos|smart folder heroes|background music");
        /** The Pods dialog: Silk, Flutter, Leaflet, Log, Picnic. */
        static final Match PODS = Match.pkgWords(COCOON, "\\bpods\\b.*\\bsilk\\b");
        /**
         * Silk, the theme-pack gallery. Pods names Silk too, so this leans on what only Pods has
         * after it — if someone ever publishes a pack called "Flutter" or "Picnic" this needs
         * revisiting.
         */
        static final Match SILK =
                Match.pkgWords(COCOON, "\\bsilk\\b(?!.*(\\bflutter\\b|\\bpicnic\\b))");
        /** A folder's Edit page. Note this screen also carries "Delete folder". */
        static final Match EDIT_FOLDER = Match.pkgWords(COCOON,
                "edit folder artwork|smart folder settings");
        /** Logo / Icon / Hero, for one folder. */
        static final Match FOLDER_ARTWORK =
                Match.pkgWords(COCOON, "select a source and press a to scrape");
        /** Cocoon offering to import newly found systems and games. */
        static final Match LIBRARY_IMPORT = Match.pkgWords(COCOON,
                "new platforms and games found|open to choose what cocoon imports");

        /**
         * Argosy and RetroArch expose no labels at all — RetroArch is one bare View, Argosy gives
         * the probe a window but never a readable tree. The package is the only thing either can
         * be recognised by, and {@link ProbeService#readScreen} still builds a snapshot for an
         * empty tree (falling back to the front package), so these do match.
         */
        static final Match ARGOSY_ANY = Match.pkg(ARGOSY);
        static final Match RETROARCH_ANY = Match.pkg(RETROARCH);

        /**
         * Linphone, by contrast, exposes the richest tree on the device — labels and view ids
         * both. Keyed on wording, never on the account name, which is personal and differs
         * per unit.
         */
        static final Match LINPHONE_ANY = Match.pkg(LINPHONE);
        static final Match LINPHONE_CALLS = Match.pkgWords(LINPHONE, "all calls.*missed");
        static final Match LINPHONE_CONTACTS =
                Match.pkgWords(LINPHONE, "no sip contact|create a contact");
        static final Match LINPHONE_CHATS =
                Match.pkgWords(LINPHONE, "start a new conversation|no conversation related");
        static final Match LINPHONE_DRAWER =
                Match.pkgWords(LINPHONE, "recordings|add an account|manage the profile");

        // Obtainium keys on its own controls, never on the apps or authors listed under them:
        // the list is whatever this unit happens to track, and one of the authors is the owner.
        static final Match OBTAINIUM_LIST =
                Match.pkgWords(OBTAINIUM, "install/update apps|filter apps|select all");
        // GKME's pad is the shoulder labels across the top; "not started" is its status line,
        // which changes the moment the service starts, so it is only an alternative.
        static final Match GKME_PAD = Match.pkgWords(GKME, "\\blt\\b.*\\brt\\b|not started");

        // TailSocks keys on its own page furniture only. Its main screen also lists tailnet
        // peers by name and address; none of that goes in a shape, or anywhere else.
        static final Match TAILSOCKS_MAIN =
                Match.pkgWords(TAILSOCKS, "live state|tailnet map|serve & tailcat");
        static final Match TAILSOCKS_PROXIES =
                Match.pkgWords(TAILSOCKS, "socks5 proxy \\(internal\\)|http proxy \\(internal\\)");
        /** "Open / Edit" on a platform. \\b so "Edit grid" in the main menu doesn't count. */
        static final Match ITEM_MENU = Match.pkgWords(COCOON, "\\bopen\\b.*\\bedit\\b");
        static final Match COCOON_MENU = Match.pkgWords(COCOON, "manage presets|edit grid|cocoon settings");
        static final Match SORT_MENU = Match.pkgWords(COCOON, "recently played|most played|folders last");
        static final Match ALL_APPS = Match.pkgWords(COCOON, "all apps");
        static final Match NOTIFICATIONS = Match.pkgWords(COCOON, "clear all notifications");
        static final Match CONVERSATIONS = Match.pkgWords(COCOON, "conversations");
        static final Match SHADE = Match.pkg("com.android.systemui");
        static final Match CONTROLLER = Match.pkgWords("com.android.systemui", "controller style");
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
                Gate.press("menu", "Press Start to open Cocoon's menu.", "START")
                        .landingOn(Shapes.COCOON_MENU),
                Gate.open("sort", "Choose Sort.", "A").landingOn(Shapes.SORT_MENU),
                Gate.open("order", "Pick any order.", "A", "TOUCH"),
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
                Gate.reach("menu2", "Open the menu again. Press Start.", Shapes.COCOON_MENU),
                Gate.open("settings", "Choose Cocoon settings.", "A"),
                Gate.open("settingsout", "Press B to come back.", "B")
        )));

        all.add(new Chapter("android", "Android underneath", Arrays.asList(
                Gate.reach("shade", "Drag down from the very top of the screen.", Shapes.SHADE),
                Gate.reach("grid", "Drag down once more for the full set of switches.",
                        Shapes.CONTROLLER),
                Gate.reach("home", "Flick up from the very bottom to go home.", Shapes.COCOON_ANY)
        )));

        all.add(new Chapter("themes", "Themes and how to change them", Arrays.asList(
                // Route one: the menu on screen.
                Gate.reach("menu", "Press Start for Cocoon's menu.", Shapes.COCOON_MENU),
                Gate.open("settings", "Choose Cocoon settings. Pressing Start again jumps straight"
                        + " to it.", "A", "START").landingOn(Shapes.SETTINGS),
                Gate.open("look", "Open Look & feel, the top one.", "A", "TOUCH")
                        .landingOn(Shapes.LOOK_AND_FEEL),
                Gate.open("themes", "Open Themes. This is everything that is applied right now.",
                        "A", "TOUCH").landingOn(Shapes.THEMES),
                Gate.press("rows", "Move down the categories: icons, logos, sounds, music.",
                        "D-pad Down"),
                // No shape here on purpose: the dropdown's contents have never been recorded, and
                // a guessed one would pass on the wrong screen.
                Gate.open("pick", "Press A on a row to see what else you could put there.", "A"),
                Gate.open("themesout", "Press B to come back out.", "B"),
                // Route two: the bottom row.
                Gate.reach("pods", "Now the other way in. On the bottom row, go to the last icon"
                        + " and open it.", Shapes.PODS),
                Gate.open("silk", "Open Silk — the gallery of packs you can add.", "A")
                        .landingOn(Shapes.SILK),
                Gate.press("browse", "Press Right to look through the packs.", "D-pad Right"),
                Gate.press("browse2", "And again — each one names its author.", "D-pad Right"),
                Gate.open("silkout", "Press B when you have seen enough.", "B")
        )));

        all.add(new Chapter("artwork", "Artwork for one folder", Arrays.asList(
                Gate.press("item", "Press Y on a folder for its options.", "Y")
                        .landingOn(Shapes.ITEM_MENU),
                Gate.reach("edit", "Choose Edit. Careful on this page — Delete folder lives at the"
                        + " bottom of it.", Shapes.EDIT_FOLDER),
                Gate.reach("artwork", "Open Edit folder artwork, the second row.",
                        Shapes.FOLDER_ARTWORK),
                Gate.press("tabs", "Press L1 or R1 to move between Logo, Icon and Hero.",
                        "L1", "R1"),
                Gate.open("artout", "Press B to leave without changing anything.", "B")
        )));

        all.add(new Chapter("argosy", "Argosy: your library", Arrays.asList(
                // Argosy gives the probe a window but never a readable tree, so every gate in here
                // is a button press or the package itself. Nothing inside Argosy can be verified.
                Gate.reach("open", "Open Argosy from the bottom row.", Shapes.ARGOSY_ANY),
                Gate.press("sync", "Sync your library so Argosy knows what the server has.", "A"),
                Gate.press("browse", "Move through the list and pick something to download.",
                        "D-pad Down"),
                Gate.press("download", "Press A to download it.", "A"),
                Gate.press("browser", "Argosy has a browser in it too — have a look.", "Y"),
                Gate.reach("home", "Press Home to come back to Cocoon.", Shapes.COCOON_ANY),
                // This one IS verifiable: Cocoon notices the new files itself.
                Gate.reach("import", "Cocoon will offer to import what arrived. Press R1 for"
                        + " notifications.", Shapes.LIBRARY_IMPORT)
        )));

        all.add(new Chapter("retroarch", "Leaving RetroArch", Arrays.asList(
                // Dormant by design: the first gate waits for RetroArch to be in front with a game
                // already running. Holding Start does nothing on an empty RetroArch menu, and the
                // whole UI is one bare View, so nothing past this point can be recognised.
                Gate.reach("inGame", "This one waits until you are actually playing something in"
                        + " RetroArch.", Shapes.RETROARCH_ANY),
                // Verified on the device: holding Start for ~2s over Sonic the Hedgehog 2 opened
                // the Quick Menu, whose items are Resume, Restart, Close Content, Save States,
                // Core Options, Controls, Take Screenshot. Resume starts highlighted.
                Gate.press("hold", "Hold Start for a couple of seconds. RetroArch's Quick Menu"
                        + " comes up over the game.", "START"),
                Gate.press("down", "Resume is highlighted. Press Down twice to reach Close"
                        + " Content.", "D-pad Down"),
                Gate.press("close", "Press A on Close Content. That is how you leave a game.", "A"),
                Gate.reach("back", "And you are back on the shelf.", Shapes.COCOON_ANY),
                // The quick way. retroarch.cfg has quit_press_twice = "true", which is exactly
                // "tap the quit key twice, fast"; on Android that key is Back. One tap alone does
                // nothing, which is the point - it stops a stray press dumping you out of a game.
                Gate.press("quick", "There is a faster way out: tap Back twice, quickly. One tap"
                        + " on its own does nothing.", "BACK"),
                Gate.reach("back2", "That drops you straight back to the shelf.", Shapes.COCOON_ANY)
        )));

        all.add(new Chapter("advanced", "Save states and turbo", Arrays.asList(
                // Save states and turbo both live inside RetroArch's menu, which exposes no labels
                // whatsoever, so these are button-only and cannot be verified on this device.
                Gate.reach("inGame2", "Again, this needs a game running in RetroArch.",
                        Shapes.RETROARCH_ANY),
                Gate.press("menu", "Hold Start for the Quick Menu.", "START"),
                // Save States is the fourth item; inside it: State Slot, Save State, Load State,
                // Undo Save State, Undo Load State. Turbo lives under Controls, the sixth item.
                Gate.press("states", "Press Down three times to Save States, then A.", "A"),
                Gate.press("save", "Save State freezes the game exactly as it is.", "A"),
                Gate.press("load", "Load State drops you straight back to it. State Slot at the"
                        + " top picks which of them you are using.", "A"),
                Gate.press("turbo", "Turbo is under Controls, back on the Quick Menu — it holds a"
                        + " button down for you, fast.", "A"),
                Gate.reach("sync", "Back in Argosy, your saves can go up to RomM so another"
                        + " machine can pick them up.", Shapes.ARGOSY_ANY)
        )));

        all.add(new Chapter("linphone", "Linphone: calls and messages", Arrays.asList(
                Gate.reach("open", "Open Linphone from the apps list.", Shapes.LINPHONE_ANY),
                // The three tabs run down the left-hand side, not along the bottom.
                Gate.open("calls", "Calls is where your history lives - All calls, or just"
                        + " Missed.", "A", "TOUCH").landingOn(Shapes.LINPHONE_CALLS),
                Gate.open("contacts", "Contacts is the tab above it.", "A", "TOUCH")
                        .landingOn(Shapes.LINPHONE_CONTACTS),
                Gate.open("chats", "Conversations, below Calls, is your messages.", "A", "TOUCH")
                        .landingOn(Shapes.LINPHONE_CHATS),
                Gate.open("drawer", "The button top-left opens the menu: your account, Recordings,"
                        + " Settings and Help.", "A", "TOUCH").landingOn(Shapes.LINPHONE_DRAWER),
                Gate.press("closedrawer", "Press B to close the menu.", "B"),
                // Unlike RetroArch and Argosy, Linphone honours Back - one press leaves it.
                Gate.reach("out", "One press of Back leaves Linphone altogether.",
                        Shapes.COCOON_ANY)
        )));

        all.add(new Chapter("touch", "Using the screen", Arrays.asList(
                // Every touch gate below is on a screen where a tap was checked and worked.
                // The shelf is not: its dock icons and platform buttons ignore taps entirely,
                // which is why this chapter sends you into the settings lists instead.
                Gate.press("tap", "The screen works as well as the buttons. Tap it anywhere.",
                        "TOUCH"),
                Gate.reach("settings", "Cocoon's own lists take a tap. Get into Cocoon settings"
                        + " - Start, then Start again.", Shapes.SETTINGS),
                Gate.open("row", "Tap the top row instead of pressing A.", "TOUCH", "A")
                        .landingOn(Shapes.LOOK_AND_FEEL),
                Gate.open("out", "Press B to come back. The shelf itself is buttons only - the"
                        + " icons along the bottom will not answer a tap.", "B")
        )));

        all.add(new Chapter("obtainium", "Obtainium: app updates", Arrays.asList(
                Gate.reach("open", "Open Obtainium. It is what keeps Argosy, TailSocks and the"
                        + " rest up to date.", Shapes.OBTAINIUM_LIST),
                // No movement gate in between on purpose: nothing inside Obtainium's list has
                // been checked from the outside, so the script claims only what it can see.
                Gate.press("read", "Each line is one app - the version on here, then the version"
                        + " waiting. Update installs them; Select all ticks the lot first.", "A"),
                Gate.reach("out", "That is all it does. Back brings you home from here.",
                        Shapes.COCOON_ANY)
        )));

        all.add(new Chapter("gkme", "GKME: the screen as a pad", Arrays.asList(
                Gate.reach("open", "Open GKME. It asks to turn Bluetooth on, because that is how"
                        + " it reaches another machine - say no and it still opens.",
                        Shapes.GKME_PAD),
                Gate.press("tap", "This one is all screen: LT, LB, RB and RT along the top, A B X"
                        + " and Y down the right, the pad in the middle. Tap any of them.",
                        "TOUCH"),
                Gate.reach("out", "The line near the bottom is its status - Not started until you"
                        + " start it. Back when you are done.", Shapes.COCOON_ANY)
        )));

        all.add(new Chapter("tailsocks", "TailSocks: the way in", Arrays.asList(
                // The one chapter whose subject must not be left broken. TailSocks carries the
                // tailnet, and the tailnet is the only route to the server - nothing is
                // forwarded from the internet, by house rule and in fact: the app's own
                // "What this device exposes" page reads "nothing from the internet".
                Gate.reach("open", "Open TailSocks. This is the important one - it is the"
                        + " doorway to the server. With it off, nothing on this handheld can"
                        + " reach home: no library, no saves, no downloads.",
                        Shapes.TAILSOCKS_MAIN),
                Gate.press("state", "Live state is the whole answer. Backend should read Running"
                        + " and Errors should read none. That is a working doorway.", "A"),
                Gate.open("proxies", "Now the hotspot side. Open Settings, then Local proxies.",
                        "A", "TOUCH").landingOn(Shapes.TAILSOCKS_PROXIES),
                Gate.press("lan", "LAN Access - hotspot is the switch here. Off, the proxy"
                        + " answers this handheld alone (127.0.0.1). On, it answers every"
                        + " device on the network, so anything joining this handheld's hotspot"
                        + " reaches home too. It has no username or password, so only turn it"
                        + " on for a network you trust.", "A"),
                Gate.reach("out", "Back to the shelf. To stop TailSocks, pull down the"
                        + " notifications and press Stop on its notification - opening the app"
                        + " again starts it. Leave it on.", Shapes.COCOON_ANY)
        )));

        return all;
    }

    static Chapter byId(String id) {
        for (Chapter c : chapters()) if (c.id.equals(id)) return c;
        return null;
    }
}
