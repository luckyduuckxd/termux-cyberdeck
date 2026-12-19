# Termux Cyberdeck (fork notes)

This is an isolated fork workspace for `https://github.com/termux/termux-app` (master snapshot) modified into **Termux Cyberdeck**.

## What changed

- App label renamed to **Termux Cyberdeck** (launcher/manifest placeholders).
- Added Cyberdeck command scripts auto-installed into `$PREFIX/bin` when Termux starts:
  - `open <app-name|package>` / `open --package <id>`
  - `apps` (list launchable apps)
  - `appinfo <app>`
  - `searchapp <name>`
  - `desktop [launcher-app]`
  - `cyberdeck-help`
- Added `CyberdeckCommandReceiver` (internal app broadcast handler) used by those scripts.
- Added Android package-visibility `<queries>` for launchable/home intents.

## How commands work

The shell commands call:

```sh
am broadcast --user 0 -n com.termux/com.termux.app.CyberdeckCommandReceiver \
  -a com.termux.cyberdeck.action.EXEC --es cmd open --es arg "Chrome" --es out "$HOME/.cache/.cyberdeck_cmd_out"
```

The receiver resolves/launches Android apps via `PackageManager` intents and writes output to the requested file.

## Package name / coexistence constraint

**Current build keeps `applicationId` / package as `com.termux`.**

Reason: official Termux bootstrap binaries and runtime paths are hardcoded for `/data/data/com.termux/files/usr` (`$PREFIX`). Changing `applicationId`/package without rebuilding a compatible bootstrap/prefix strategy causes bootstrap/runtime breakage. Because of this, this fork **cannot safely coexist** with official Termux in the same install profile using stock bootstrap.

To make coexistence truly possible, the fork needs a rebuilt bootstrap + all prefix/path assumptions updated for the new package id (larger upstream packaging change).

## Terminal refresh fix

`TermuxTerminalSessionActivityClient.onTextChanged()` originally
returned early when `TermuxActivity.isVisible()` was false and called
`TerminalView.onScreenUpdated()` directly. Typed input could therefore
stay invisible until a swipe forced a redraw. It now always schedules
`onScreenUpdated()` on the UI thread via `View.post()`, coalescing rapid
updates with an atomic pending flag so heavy terminal output cannot flood
the main looper.

Rebuild and reinstall **without losing user data** (never uninstall/clear):

```bash
gradle :app:assembleDebug
adb install -r app/build/outputs/apk/debug/termux-app_apt-android-7-debug_arm64-v8a.apk
```

## Build (debug)

```bash
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
gradle :app:assembleDebug
```

APK output:

`app/build/outputs/apk/debug/`

## Original license

Termux is GPLv3 (see `LICENSE.md`). Keep upstream license/attribution when distributing.
