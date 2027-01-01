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
