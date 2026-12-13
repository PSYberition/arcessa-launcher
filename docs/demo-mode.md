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
  (Pix Expressive shows up in the icon-pack list). The allowlist and denylist live in
  `app/src/demo/java/com/psyberition/indexium/data/DemoApps.kt`. The allowlist is a broad set of
  mainstream packages (Google and Pixel apps, Samsung and AOSP equivalents, and popular social,
  media, shopping, travel, and productivity apps). Every installed one is shown, one icon per
  package. If fewer than 36 are installed, other launchable apps fill the drawer up to 36.
  Always hidden: banking, brokerage, crypto, password managers, Indexium itself (release, debug,
  or demo), work-profile copies, dev and test packages, and anything whose package or label
  contains psy, berition, vibliminal, or demiarch. On a 1344×2992 phone one drawer screen is
  about 20 apps, so 36 is about 1.8 screens.
- **Search targets** are allowlisted apps only (fallback fillers are not added to the search bar).
  Which of those start enabled is the same default as a normal install.
- **Shortcuts** are not read. Their labels are private chats. The setting can still be toggled; it
  never loads any.
- **History** is seeded once, when this install has none. Most recent first, which the home page
  draws with the newest card at the bottom: Messages, Marisol Quinn Ellery, Chrome, Spotify, Maps,
  Theo Marsh, Camera, YouTube, Calendar, Photos, Phone, Gmail, Instagram, Settings. A missing app
  is skipped. The launcher does not store a time on a history row, so that order is the recency.
  Searches are not history cards. Favorites, tags, renames, and links still start empty. Backup
  is off, and autofill is off. Nothing here is written into the real Indexium install.
- **Tutorials** start dismissed. Settings > Replay tutorial still opens the basics tour, and every
  step still has Skip.
- **Updates** are the no-op used by the play flavor, so no update card appears.
- **Wallpaper** is still the system wallpaper. The demo build does not set one: that would change
  the wallpaper for every launcher on the phone. Set a non-personal wallpaper before shooting.
## Optional: status bar

The status bar is the system's, and screenshots are usually cleaned up in post. These commands
are here if you want a clean bar on the device instead. They affect the whole phone until you
exit, and a production build ignores them until demo mode is allowed.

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
