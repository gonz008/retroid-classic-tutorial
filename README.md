# Retroid Classic Tutorial

A first-run guided tutorial for a rooted Retroid Classic.

## Status: sixteen chapters, driven by real buttons and the screen

The probe grew into the tutorial. It still records what apps tell an accessibility
service about the screen, and it still reads the controller through root, but it now
also runs a script of gates against what it sees.

Chapters: `moving`, `games`, `menus`, `panels`, `apps`, `android`, `themes`,
`artwork`, `argosy`, `retroarch`, `advanced`, `linphone`, `touch`, `obtainium`,
`gkme`, `tailsocks`. Play one with

    adb -s <addr> shell am start -n dev.retroclassic.tutorial/.MainActivity \
        -f 0x10008000 -e play <chapter>

`-f 0x10008000` (NEW_TASK | CLEAR_TASK) is needed; without it the activity is just
brought to the front and the previous chapter replays.

Install, tap **Turn probe on**, use the console, then **Save log to Downloads** and
**Turn probe off**.

### What a gate can and cannot see

Shapes are written only from labels captured in a real `probe.log` SCREEN block. Where
an app exposes nothing, the gate says so rather than guessing:

| App | What the probe gets |
|---|---|
| Cocoon | a full tree — text, descriptions, `click` and `FOCUSED` markers |
| SystemUI | a full tree |
| RetroArch | **nothing**: one bare `View`, no text, no descriptions (it draws in OpenGL) |
| Argosy | a window, but **no readable tree** (its "Starting <game>" dialog does expose labels) |
| Linphone | the richest of the lot — labels *and* view ids (`org.linphone:id/calls`) |
| Obtainium | a full tree: its own controls, plus every app it tracks |
| GKME | a full tree: the pad's button labels and its status line |
| TailSocks | a full tree — but its main screen lists tailnet peers by name and IP |

Where only a window arrives, the package is the only thing to recognise, which
`Match.pkg` does.

Two shapes span more than one label, so `Match` compiles every regex with
`Pattern.DOTALL`: the probe puts each label on its own line, and without it
`\blt\b.*\brt\b` (GKME) and `\bopen\b.*\bedit\b` (Cocoon's item menu) can
never match. Both were checked against the real screens.

### Touch

`Buttons` opens every `/sys/class/input/event*` node, so the touchscreen was always
being read — `BTN_TOUCH` (330) arrives as `TOUCH`. Gates can now ask for it, and a
few accept a tap as an alternative to **A**, but only on screens where a tap was
actually tried and worked: Cocoon's settings rows, the Sort list, Linphone's tabs and
drawer, and dialog buttons. Cocoon's dock icons and the shelf's platform buttons
ignore taps, so no gate there offers one.

### TailSocks

`tailsocks` is the chapter that matters most: the tailnet is the only route to the server,
so with TailSocks off the handheld reaches nothing. Its shapes key on page furniture only —
the main screen also lists tailnet peers by name and address, and none of that belongs in
source.

Two things the chapter needs that are not obvious from the app:

- **There is no on/off control in the app's own UI.** Every clickable node on the main screen
  was enumerated; the only way to stop it is the **Stop** action on its notification
  (`dumpsys notification` confirms `actions={[0] "Stop"}`). Opening the app starts it again.
- **The hotspot switch is Settings › Local proxies › "LAN Access · hotspot"** — "Expose
  proxies to local network". Off, SOCKS5 listens on `127.0.0.1` only; on, it listens on every
  interface, so devices on the handheld's hotspot can use it. No username or password is set.

In Root mode the daemon runs outside the app, so `force-stop` on the app leaves `tailscale0`
up and the tunnel connected.

Testing a touch gate remotely does not work: `input tap` injects above Android's
input system and produces **nothing** on the touch node. Only a real finger — or
`sendevent` on the touchscreen's own event node — satisfies a touch gate.

Cocoon also emits **no event when D-pad focus moves** — only when the screen itself
changes. So a gate keys on the screen it lands on, never on a fixed number of presses
to get there.

The log stays on the device. It contains on-screen text, so read it before sharing.
Text in password and editable fields is not recorded.
