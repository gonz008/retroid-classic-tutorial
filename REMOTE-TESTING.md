# Testing this app from a computer over adb

Reference for a Claude Code session running on a computer that can reach the Retroid.
Written Jan 1, 2027.

## What the app is

`Classic Tutorial` (`dev.retroclassic.tutorial`) teaches a rooted Retroid Pocket Classic how to
use itself. It is a run of **gates**: a prompt appears over whatever is on screen, and the run
does not advance until the user actually does the thing.

Two parts matter for testing:

- An **accessibility service** (`ProbeService`) that reads the screen and logs it.
- A **root reader** (`Buttons`) that reads `/dev/input/event*` directly, so it sees controller
  presses no matter which app is in front. This is why the gates work over Cocoon at all — the
  accessibility key-event API does not deliver the D-pad on this device.

## ⚠ Safety: more than one Retroid exists

The owner has several Retroid Pocket Classics, on different motherboard revisions, and some are
set up as gifts. **Only ever connect the one address you are given.** Put `-s <addr>` on every
single adb command; never run a bare one. Before anything is installed, print
`ro.build.display.id` and `ro.serialno` and confirm with the owner that it is the right unit.

Never flash or copy a boot image between units — the board revisions differ and cross-flashing
can brick. Rooting is done by hand on the device, never over adb.

## Connecting

The unit runs TailSocks in root mode, so it has a stable tailnet address. ADB over TCP has to be
opened on the device first (this is the same mechanism as the planned Remote Help feature):

```sh
# on the device, as root, once per boot
setprop service.adb.tcp.port 5555
stop adbd; start adbd
```

Then, on the computer:

```sh
adb connect <tailnet-ip>:5555
adb devices                       # expect exactly one
adb -s <addr> shell getprop ro.build.display.id
adb -s <addr> shell getprop ro.serialno
adb -s <addr> shell pm list packages | grep -E 'cocoonshell|insertshim|retroclassic'
```

The right unit has `rip.moth.cocoonshell` (Cocoon) and `dev.retroclassic.insertshim` installed.
USB works too: enable USB debugging, then accept the key dialog on the device.

## Installing

```sh
gh release download -R gonz008/retroid-classic-tutorial --pattern '*.apk' -D ./apk
adb -s <addr> install -r ./apk/RetroidTutorial-*.apk
```

Builds are **debug-signed** until the owner adds the `KEYSTORE_BASE64` secret to the repo. If
`install -r` fails on signature mismatch, the signing key changed — uninstall first
(`adb -s <addr> uninstall dev.retroclassic.tutorial`), which loses saved progress but nothing else.

## Turning the service on

The app does this itself with root, but adb can do it without touching the device. **Read the
current value first and append to it** — Insert Shim's own service is in that same list and must
not be wiped.

```sh
adb -s <addr> shell settings get secure enabled_accessibility_services
# then, preserving whatever was there:
adb -s <addr> shell "settings put secure enabled_accessibility_services '<existing>:dev.retroclassic.tutorial/dev.retroclassic.tutorial.ProbeService'"
adb -s <addr> shell settings put secure accessibility_enabled 1
```

**Root still needs one tap on the device.** `Buttons` shells out to `su`, and Magisk shows a grant
dialog the first time. Ask the owner to tap **Grant** (and tick remember). Until that happens, the
log says `BUTTONS no root: cannot read input devices` and no button gate can ever fire.

## Running a chapter

```sh
adb -s <addr> shell am start -n dev.retroclassic.tutorial/.MainActivity -e play moving
```

Chapter ids: `moving`, `games`, `menus`, `panels`, `apps`, `android`.

The app starts the chapter and drops itself to the background, so the prompt card sits over Cocoon.

## Watching it

Every log line goes to logcat as well as to the on-device file:

```sh
adb -s <addr> logcat -c
adb -s <addr> logcat -s ClassicTutorial:I
```

Expect lines like:

```
GATE chapter 'moving' from step 0
GATE step 1/6 right — Move along the shelf. Press Right.
BUTTONS event7 HAT_X 1
GATE done right
```

The screen as the app sees it:

```sh
adb -s <addr> exec-out uiautomator dump /dev/tty
```

## ⚠ Injected key events will NOT drive the gates

`adb shell input keyevent` injects at the Android framework level. The gate engine reads
`/dev/input/event*` underneath that, so **it will not see injected events** and the gate will not
complete. This is a consequence of the design, not a bug.

`adb shell sendevent /dev/input/eventN <type> <code> <value>` writes to the evdev node itself and
**may** be visible to other readers of that node. Whether the kernel echoes injected events back
to readers is worth establishing before relying on it — **test this first**, because it decides
whether the whole script can be driven from the computer or whether a person has to press the
buttons while the computer watches.

To test: start the `moving` chapter, then send a D-pad right (codes are in `Buttons.java`:
`HAT_X` is ABS code 16, value 1 then 0; type 3 is `EV_ABS`, and a `SYN_REPORT` — type 0, code 0,
value 0 — has to follow). Watch logcat for `GATE done right`. Report the result either way.

The controller is usually `/dev/input/event7` on this unit, but confirm it:

```sh
adb -s <addr> shell 'for d in /sys/class/input/event*; do echo "${d##*/} $(cat $d/device/name)"; done'
```

## What is being tested

Thirty gates across six chapters. For each one, the questions are: does the prompt card actually
draw over Cocoon; does the gate complete when the action is done; and does it complete *early* or
never.

Eleven gates recognise their destination screen by the labels Cocoon exposes, rather than just
detecting that something changed. These are the ones most likely to be wrong, because the labels
came from a single probe session:

| Chapter | Gate | Recognised by |
|---|---|---|
| menus | Select menu | `manage presets` / `edit grid` / `cocoon settings` |
| menus | Sort submenu | `recently played` / `most played` / `folders last` |
| menus | item menu (Y) | `open` … `edit` |
| panels | R1 panel | `clear all notifications` |
| panels | L1 panel | `conversations` |
| apps | all apps | `all apps` |
| android | shade | package `com.android.systemui` |
| android | full grid | `controller style` |

If one of those never completes, dump the screen with `uiautomator` at that moment and report
what the labels actually are.

## Known gaps worth checking

- Game pages, the Media tab, the Activity Log and an app's option menu exposed **no labels at all**
  in the first probe. That may have been truncation — the node cap was 250 then and 20 dumps hit
  it. It is 700 now. A fresh `uiautomator dump` on each of those screens settles it.
- Chapter 2's last gate ("press B back to the shelf") completes on the first B press, because the
  shelf has no known labels yet. A dump of the shelf would let it be tightened.
- Chapters are started by hand. Running on first boot is not built.

## Reporting back

What is useful: which gates completed, which did not, the logcat around any failure, and a
`uiautomator` dump of any screen whose labels did not match. The repo is the source of truth —
the gate script is `app/src/main/java/dev/retroclassic/tutorial/Script.java`.

---

## Answers from the first remote run (Jan 1, 2027, serial 49e325da)

### Yes, `sendevent` drives the gate engine

This was the open question. It is settled, with a control on the same gate:

    input keyevent DPAD_LEFT                  -> nothing, gate did not move
    sendevent /dev/input/event7 3 16 4294967295  -> BUTTONS HAT_X -1, GATE done left

`input keyevent` injects above Android's input system; the gate engine reads the evdev
node underneath it. So every driver command must be `sendevent`, as root, and `-1` has
to be written as the unsigned `4294967295`. Cocoon honours those synthetic events too,
so a whole chapter can be driven from a computer.

### Things that will bite you

**`SELECT` on Look & feel → Themes wipes the theme selection.** It stages a reset of all
seven categories to Default; leaving with `B` then raises an `Unsaved changes` dialog,
and `A` on that dialog saves the reset. It removes all seven `custom_theme_*_id` keys
from `cocoon_settings.xml`, flips `theme_mode` to SYSTEM, and drops
`custom_wallpaper_top` from `ui_prefs.xml`. Back both files up before going near that
screen, and never press SELECT on it.

**Cocoon is the HOME app**, so `am force-stop` does not keep it stopped — Android
relaunches it at once. To restore its prefs you must put the files back *first* and
force-stop *after*, or the running process keeps serving the stale values and will
write them back.

**Do not press `A` with focus you cannot see.** Cocoon emits no event when focus moves,
and some screens carry a destructive row (`Delete folder` sits two below
`Edit folder artwork`). Nodes carry a `click` marker and screen bounds — tap the row by
coordinate instead. Note `wm size` reports `1080x1240` while node bounds are
`1240x1080`; the bounds are the tap space.

**Paths with spaces** need `adb shell "su -c '... /data/media/0/Cocoon\\ Data ...'"`.
Ordinary quoting is eaten by the two shell layers and silently lists the wrong path.

### RetroArch

`com.retroarch.aarch64`, config at
`/data/media/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg` — *not* under
`/data/data`, which is where a first search looks.

Every gamepad binding for quit, menu, save state, load state and slot is `nul`. The
only bindings are keyboard keys the handheld cannot press. The one gamepad route is
`input_menu_toggle_gamepad_combo = "7"`, which is `INPUT_COMBO_HOLD_START` in
RetroArch's `input/input_defines.h`.

**So quitting is: hold START, then Quit from the menu**, twice over, since
`quit_press_twice = "true"`. Start+Select is combo `4` and does nothing here — it does
not clash with this app's own START+SELECT skip gesture.

### Routes worth knowing

- Cocoon's menu opens with **START**, not SELECT. SELECT on the shelf does nothing
  (it registers in BUTTONS and changes no screen). START again jumps to Cocoon settings.
- Themes, two ways: **START → START → Look & feel → Themes** for what is applied now,
  and **the last icon on the bottom row → Pods → Silk** for the gallery of packs to add.
- Pods holds five: Silk, Flutter, Leaflet, Log, Picnic. There is no Settings pod.
- Silk is the theme-pack gallery, not a settings screen.

### Builds

CI has no release keystore (`prerelease: ${{ env.KEYSTORE_BASE64 == '' }}` is true on
every release so far), so each build is signed with a **fresh debug key** and installing
over the last one fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. Uninstalling first
loses saved progress. Adding the signing secret would end that.

## Touch, Obtainium and GKME (Jan 1, 2027)

**`input tap` cannot test a touch gate.** It injects above Android's input system;
`getevent` on the touchscreen node (`fts_ts`, `event1`) shows **zero** events for it.
`sendevent` on `event1` does produce a readable tap — `BTN_TOUCH` down, `ABS_MT_POSITION_X/Y`,
`ABS_MT_TRACKING_ID`, `SYN_REPORT`, then the matching ups. A real finger is the other way.

`wm size` reports `1080x1240` (the digitizer is native portrait) while accessibility node
bounds are `1240x1080`. **Node bounds are the tap space** — take coordinates from the dump,
not from `wm size`.

Taps were tried individually. They work on Cocoon's settings rows, the Sort list, Linphone's
tabs and drawer, and dialog buttons. They do **not** work on Cocoon's dock icons or the
shelf's platform buttons. Only the first group has a touch alternative on its gate.

**Obtainium** (`dev.imranr.obtainium`) exposes a full tree. Its own controls are
`Install/update apps`, `Filter apps`, `Select all (n)`, `Update`, `Apps`, `Add`, `Settings`.
Everything below them is whatever that unit happens to track, including the author names —
so the shape keys on the controls only, never on an app or an author.

**GKME** (`com.zyz4.gkme`) is an on-screen gamepad: `LT LB RB RT` across the top, `A B X Y`
down the right, an unlabelled pad in the middle, and a status line reading `Not started`.
On launch it raises a Bluetooth request — and that dialog belongs to **`com.android.settings`**,
not to GKME, so while it is up the front package is Settings and a GKME shape will not match.
Denying it leaves `settings get global bluetooth_on` at `0` and GKME still opens.

Neither app's internal navigation has been checked from the outside, so their chapters claim
only what the probe can see.
