# Demo build

A second install of Indexium for screenshots. It is its own app, so it does not replace the real
launcher or read that install's settings, history or favorites.

This is a `distribution` flavor next to `github` and `play`, not a new flavor dimension. A second
dimension would rename `githubRelease`, which the release script builds. The demo flavor sets no
signing config and has no release variant. `versionCode` and `versionName` are unchanged.

## Build

Debug-signed APK (the debug keystore, not the sideload key):

```
./gradlew assembleDemoDebug
```

Output: `app/build/outputs/apk/demo/debug/app-demo-debug.apk`

- Application id: `com.psyberition.indexium.demo`
- Launcher name: Indexium Demo
- Install: `adb install -r app/build/outputs/apk/demo/debug/app-demo-debug.apk`

## What is faked or hidden

- **Contacts** are a fixed list of 10 fictional people, including Marisol Quinn Ellery and Theo Marsh.
  Numbers are in the reserved `(NPA) 555-01xx` block. Mail is `@example.com`. Marisol and Theo also
  have fictional postal addresses. Avatars are the same initial tiles the app draws when a contact
  has no photo. The demo manifest removes `READ_CONTACTS`, and the contacts provider is never
  queried. Contacts search starts on.
- **Package** is `com.psyberition.indexium.demo` (`applicationIdSuffix = ".demo"`). GitHub and Play
  debug builds stay on `com.psyberition.indexium`, which is why a debug APK cannot install over the
  signed release. The demo id matches neither of those, so it installs beside both. The launcher
  name is Indexium Demo. The only provider in the merged manifest is AndroidX Startup, and its
  authority is `${applicationId}.androidx-startup`, which becomes
  `com.psyberition.indexium.demo.androidx-startup`. The signature permission is
  `com.psyberition.indexium.demo.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Neither id is shared
  with the real app.
- **Apps** still use the icons of what is installed, including an icon pack chosen in Settings
  (Pix Expressive shows up in the icon-pack list). The drawer, history and search only show one
  standard app per slot when it is installed: Phone, Messages, Camera, Photos, Chrome, Gmail, Maps,
  YouTube, Calendar, Clock, Settings, Play Store, Spotify, Calculator, Files, Contacts, Drive, Keep.
  Each slot falls back to the usual AOSP or Samsung package. Other packages, the real Indexium, and
  work-profile copies are hidden.
- **Search targets** are that same allowlist. On a fresh demo install every curated app that can
  take a query is enabled, so the search bar does not fill up with other browsers.
- **Shortcuts** are not read. Their labels are private chats. The setting can still be toggled; it
  never loads any.
- **History, favorites, tags, renames and links** start empty because this application id has its
  own data. History only resolves apps and contacts that are still in that curated set. Backup is
  off, and autofill is off, so a screenshot session does not restore or suggest old data.
- **Tutorials** start dismissed. Settings > Replay tutorial still opens the basics tour, and every
  step still has Skip.
- **Updates** are the no-op used by the play flavor, so no update card appears.
- **Wallpaper** is still the system wallpaper. The demo build does not set one: that would change
  the wallpaper for every launcher on the phone. Set a non-personal wallpaper before shooting.
- The **status bar** is the system's. Use the commands below; the app cannot clear it.

## Clean status bar

Android's system UI demo mode. These commands affect the whole device until you exit. On a
production build the broadcasts are ignored until demo mode is allowed.

```
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4 -e fully true
adb shell am broadcast -a com.android.systemui.demo -e command network -e mobile show -e datatype none -e level 4 -e fully true
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell am broadcast -a com.android.systemui.demo -e command status -e volume hide -e bluetooth hide -e location hide -e alarm hide -e sync hide -e tty hide -e eri hide -e mute hide -e speakerphone hide
```

Restore the live status bar:

```
adb shell am broadcast -a com.android.systemui.demo -e command exit
```
