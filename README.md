<p align="center">
  <img src="docs/images/arcessa-composite.png" alt="Arcessa Launcher: the app drawer, the home page with history, a contact card and Settings" width="100%">
</p>

<h1 align="center">Arcessa Launcher</h1>

<p align="center">
  <b>A fast, private, free and ad-free Android launcher built around search, with everything under your thumb.</b>
</p>

<p align="center">
  <a href="https://github.com/PSYberition/arcessa-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/PSYberition/arcessa-launcher?label=latest%20release&color=2ea8a0" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84" alt="Android 8.0 or newer">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-blue" alt="GPL-3.0 license"></a>
</p>

<p align="center">
  Arcessa Launcher puts your phone within easy reach of one thumb. The apps, contacts and shortcuts
  you used most recently, the app drawer and the search bar all sit at the bottom of the screen, and
  the layout mirrors for left-handed use. Type a few letters to open an app, reach a person, or
  search the web, YouTube, Maps or Spotify. There are no pages of icons to swipe through, no ads,
  and no tracking, and it is free and open source.
</p>

<p align="center">
  <a href="https://github.com/PSYberition/arcessa-launcher/releases/latest"><b>⬇ Download the latest release</b></a>
  &nbsp;·&nbsp;
  <a href="#technical-details"><b>Technical details</b></a>
  &nbsp;·&nbsp;
  <a href="CHANGELOG.md"><b>Changelog</b></a>
</p>

---

## Everything starts at the bottom

<table>
<tr>
<td width="62%" valign="middle">

The home page is your history: the apps, contacts and shortcuts you opened recently, with the
newest at the bottom, closest to your thumb. The app drawer lists every app from A to Z, also
starting at the bottom, right above the search bar. One round button beside the search bar
opens the drawer, and holding it opens Settings.

</td>
<td width="38%" align="center" valign="middle">
<img src="docs/images/home.png" alt="The Arcessa home page with recent apps and contacts stacked from the bottom" width="280">
</td>
</tr>
</table>

## Search that finds more than apps

<table>
<tr>
<td width="38%" align="center" valign="middle">
<img src="docs/images/drawer.png" alt="The Arcessa app drawer, filled from the bottom with apps in alphabetical order" width="280">
</td>
<td width="62%" valign="middle">

One search bar works on every page. Type several words and every one has to match. It finds app
names and your own tags, and, if you turn them on, your contacts, app shortcuts and Android
settings pages such as Wi-Fi, Bluetooth and Battery. While you type, the favorites dock turns into a
row of search apps, so a tap sends your query straight to a browser, YouTube, the Play Store,
Maps, Spotify and more. You choose which search apps show and which one is the default. The
magnifier opens the top result, or searches in your default search app when nothing matches.

</td>
</tr>
</table>

## Your people, one tap away

<table>
<tr>
<td width="62%" valign="middle">

Turn on Contacts and search for a name to open a small contact card. It shows every saved
number with call and message buttons, email addresses, and postal addresses that open in your
maps app. Choose which app handles Call and Message, just once or always. With Colored cards on, a contact with a photo gets a light pastel color taken from it.
If a contact comes from several linked contacts with different photos, tap the picture to choose
which one Arcessa shows. You can also link an app, a shortcut or a custom link to a person, so
everything about them lives in one place.

</td>
<td width="38%" align="center" valign="middle">
<img src="docs/images/contact.png" alt="A contact card in Arcessa showing phone numbers, an email address and a postal address" width="280">
</td>
</tr>
</table>

## Make it look like yours

<table>
<tr>
<td width="38%" align="center" valign="middle">
<img src="docs/images/settings.png" alt="Arcessa Settings with Search, Icons, History and Wallpaper sections" width="280">
</td>
<td width="62%" valign="middle">

Use an icon pack, pick an icon shape, switch on large icons or colored cards, and choose a
surface style: **For you** (Material You colors from your wallpaper, on Android 12 and newer),
Amoled, Dark, Transparent, Light or Flashbang. Go single column, use a compact search bar, mirror
the layout for left-handed use, or set a wallpaper from your gallery on the home screen, the lock
screen or both, right from Settings. Settings has its own search, so any option is a few letters
away.

</td>
</tr>
</table>

## Private by design, tidy by choice

- **Small and quiet.** About 2 MB to download, with no ads, no analytics and no tracking.
- **Stays on your phone.** Your history, favorites, tags, renames and settings are stored only on the device. With Android backup on, they come back when you restore or move to a new phone.
- **Exclude from history.** Keep an app out of history for good, until you choose to include it again.
- **Permissions only when needed.** Contacts are off by default, and Arcessa asks for access only when you turn them on.
- **Free and open source.** Licensed under GPL-3.0 and written from scratch in Kotlin with Jetpack Compose.

## More to explore

| | |
|---|---|
| **Favorites dock** | Pin apps, contacts and shortcuts above the search bar, and reorder them with Move left / Move right. |
| **Tags** | Give apps your own words to search by, and manage them in a tag editor. |
| **Renames** | Rename any app to the name you prefer. Reset to the original name any time. |
| **Custom links** | Link a URL or deep link, an app or a shortcut to a person, so everything about them is on one card. |
| **Long-press menu** | Rename an app, edit its tags, add it to favorites, open App info or uninstall it. |
| **New installs** | A newly installed app jumps to the front of your history so you can open it right away. |
| **Work profile** | Apps from your work profile show up alongside the rest. |
| **Any screen** | Phones, tablets, foldables and Chromebooks. Large icons start on for big screens, and single column starts on for small screens and large font sizes. |
| **Quick tutorial** | A short basics tutorial on first launch. Every card has a **Skip** button, and you can replay it in Settings. |
| **Easy updates** | The GitHub build tells you when a new release is out and links to the download. |

## Download

1. Get **arcessa-x.y.z.apk** (the version number is in the file name) from the [latest release](https://github.com/PSYberition/arcessa-launcher/releases/latest). Only the latest release is supported.
2. Open the APK on your phone and allow installs from your browser or file manager if Android asks.
3. Press Home and choose **Arcessa Launcher**, or set it under Settings > Apps > Default apps > Home app.

To go back to your old launcher, change the Home app there again, then uninstall Arcessa.

**Updating.** The GitHub build checks for a new release at most once a day while you use the
launcher, and you can check by hand with **Check for updates** in Settings > System. When a newer
release exists, a small card shows the version and release notes. **Download** opens the new APK in
your browser, and you install it from there. Arcessa never downloads or installs updates itself
and doesn't ask for permission to install apps. Turn automatic checks off under Settings >
**Auto-check for updates**.

---

## Technical details

### Requirements

| | |
|---|---|
| Android version | Android 8.0 (API 26) or newer |
| Package | `com.psyberition.arcessa` |
| Releases | See the [latest release](https://github.com/PSYberition/arcessa-launcher/releases/latest) and the [changelog](CHANGELOG.md) |
| Devices | Phones, plus Wi-Fi-only tablets and Chromebooks (telephony is not required) |
| Built with | Kotlin 2.2, Jetpack Compose (Material 3), compile SDK 37, target SDK 36 |
| Material You ("For you" style) | Android 12 (API 31) or newer; older versions default to the Dark style |
| App shortcuts | Need Arcessa set as the default launcher (an Android restriction) |

### Pages

| Page | What it is | Round button |
|---|---|---|
| **History** (home) | Recently launched apps, contacts and shortcuts, newest at the bottom. Typing searches everything (apps, plus contacts and shortcuts when enabled). | Tap: app drawer. Hold: Settings |
| **App drawer** | Every visible installed app, A to Z, starting at the bottom. Typing searches apps. | Back to History. Hold: Settings |
| **Settings** | All options, grouped in sections, with its own search. | Back to History |
| **Credits & Info** | Version, package, open-source credits and a Support / Donate link (not shown in the Play build). | Back to Settings |

Pressing Home returns to History and clears the search.

### Features in detail

**Search**
- Matches app names, your own tags and (optionally) contacts and app shortcuts. Name matches rank above tag-only matches.
- Make and manage tags in Settings > Search > Tags. Tap a tag to open the drawer in edit mode, then tap apps to add or remove them.
- Choose which apps appear in the search apps bar and which one is the default search.

**Favorites dock**
- Pin apps, contacts and shortcuts above the search bar. Optionally hide favorites from History with **Exclude favorites**.

**History**
- Records launches from search, the drawer and contact actions, newest first and de-duplicated. By default it shows as many entries as fit on your screen. **Max history** accepts 1 to 100.
- **Add new apps to history** (on by default, in Settings > History) puts a newly installed app at the front of history right away. Hidden apps and apps excluded from history are never added.
- Reset it or remove single entries any time.
- **Exclude from history** in an app's long-press menu keeps that app out of history until you choose **Include in history**. Manage these apps in Settings > History > **Excluded from history**.

**Hidden apps**
- Hidden apps are left out of the drawer, search (even an exact name), history and the favorites dock. They appear only in the **Hidden apps** list, which opens from Settings > Hidden apps, where they can still be launched and unhidden.
- The lock icon in the corner of the Hidden apps list sets how it is protected: **None** (default), **Device** (your fingerprint, face, PIN, pattern or password) or **Custom PIN** (used only in Arcessa, stored as a salted hash and excluded from Android backup). The list locks again when you leave it or Arcessa goes to the background. Switching away from a lock, or changing the PIN, asks for the current lock first.
- Forgot the Custom PIN? Your device lock can open the list. Without a device lock, clear Arcessa's storage in Android Settings > Apps > Arcessa > Storage, which also clears the hidden list. **Unhide all apps** in Settings asks for the lock too.
- After 5 wrong Custom PINs you wait 30 seconds before trying again; each further round of 5 doubles the wait, up to 5 minutes. The wait survives restarting Arcessa, and the dialog shows the time left.
- **Factory reset** asks for the hidden apps lock first when one is set (Device or Custom PIN); with a Custom PIN, your device lock also counts when the phone has one. With None it is unchanged.
- Hiding an app clears its history. Exclude from history is a separate setting that stays on after unhiding.
- A hidden app stays hidden after the app updates or is reinstalled.

**Device settings search** (off by default)
- Finds Android settings pages (Wi-Fi, Bluetooth, Display, Battery, App info, Security, Developer options and more) from search and opens them directly. It uses a built-in list of system settings screens and only shows the ones your phone can open. No network and no extra permission.

**Contacts and shortcuts** (both off by default)
- A contact card offers call (direct call, or the dialer if phone permission is declined), message, email, postal addresses and Open in Contacts. If a person can be called or messaged in more than one app, a sheet lets you pick one with **Just once** or **Always**.
- Tapping an address opens it in your maps app, or in a browser maps search if no maps app handles it.
- App shortcuts (for example chats inside an app) work when Arcessa is your default launcher. Calling and messaging shortcuts that apps publish for a person are folded into that person's contact card when the name clearly matches.
- **Links** merge an app, shortcut or custom URL into a contact until you unlink it.

**Apps**
- Long-press menu: rename (kept per app and profile), edit tags, add to or remove from favorites, link, hide, exclude from history, App info and Uninstall.
- Arcessa hides itself from its own lists.

**Look and layout**
- **Icon packs** (ADW, Nova, Apex and Go style packs), icon shapes (system default, circle, square, squircle, rounded square, teardrop, random teardrop), **Force shape**, **Large icons** and **Colored cards**. Tablets and unfolded foldables start with Large icons on.
- **Surface styles**: For you, Amoled, Dark, Transparent, Light and Flashbang, applied to the search bar, Settings cards, dialogs and menus. Optional **Compact search bar**.
- **Single column** mode: one card per row everywhere, including Settings. It starts on when the screen's smallest width divided by the font size is under 400, and off otherwise, until you choose. In two-column mode a card with no neighbor stretches to full width.
- **Left-handed** mode mirrors the layout; right-handed is the default.
- **Force portrait** (on by default).
- **Wallpaper**: open the system wallpaper picker, or choose a photo from your gallery and set it on Home, Lock or both.
- **System**: Default launcher, **Reload app** (fully restarts Arcessa), **Replay tutorial**, Updates, **Factory reset** (erases all customization, history, favorites, tags and settings after a confirmation) and Info and Credits.
- Each settings row with a description has a small info button.

**Tutorials**
- A basics tutorial on first launch, and a tag editor tutorial the first time the tag editor opens. Every card has **Skip**, and Back closes them too. Replay the basics with **Replay tutorial** in Settings > System.

### Permissions

| Permission | Why Arcessa has it |
|---|---|
| `READ_CONTACTS` | Search contacts and show contact cards. Asked for only when you turn on Contacts in Settings. |
| `CALL_PHONE` | Call directly from a contact card. Asked for on first use; if declined, the dialer opens with the number filled in. |
| `REQUEST_DELETE_PACKAGES` | Lets the **Uninstall** item in an app's long-press menu open Android's uninstall prompt. |
| `SET_WALLPAPER` | Set a wallpaper from Settings > Wallpaper. Granted at install. |
| `USE_BIOMETRIC` | Show Android's screen-lock prompt for the optional hidden apps lock. Granted at install. |
| `INTERNET` (GitHub build only) | Check GitHub Releases for a newer version. The update check never downloads or installs anything itself. |

### Privacy

- Settings, history, favorites, tags, renames, links, hidden apps and history exclusions are stored in Arcessa's own app storage on the device.
- Contacts are read from your phone only while Contacts is turned on, and are not copied anywhere by Arcessa.
- There are no analytics, tracking or crash-reporting services.
- The only network request is the GitHub build's update check, which reads this repository's latest release from the GitHub API.
- Android backup is enabled (`allowBackup="true"`), so Android's own backup may include Arcessa's data.
- **Factory reset** in Settings > System erases Arcessa's stored data.

### Build from source

Needs JDK 17 or newer and the Android SDK (compile SDK 37).

```sh
./gradlew assembleGithubDebug      # GitHub build, with the update check: app/build/outputs/apk/github/debug/
./gradlew assemblePlayDebug        # Play build, without the update check
./gradlew testGithubDebugUnitTest  # unit tests
```

The `distribution` flavor dimension has `github` (with the update check, in `app/src/github`) and `play` (a no-op stub behind the `AppUpdater` interface, in `app/src/play`), which share the same application id. A third flavor, `demo`, builds a separate screenshot app with fictional data that installs beside Arcessa; see [docs/demo-mode.md](docs/demo-mode.md).

Official releases (GitHub, Google Play and F-Droid) are signed with the same Arcessa release key. Release builds of the `github` flavor are signed with a keystore whose path comes from
`sideload.keystore` in `local.properties` or the `ARCESSA_SIDELOAD_KEYSTORE` environment variable;
without one they fall back to debug signing. An APK signed with a different key cannot update over
an official release.

### Project structure

| Path | Contents |
|---|---|
| `app/src/main/` | Shared launcher code: `data/` (apps, search, history, contacts, settings) and `ui/` (Compose screens) |
| `app/src/github/` | Update check for the GitHub build |
| `app/src/play/` | No-op updater for the Play build |
| `app/src/demo/` | Screenshot demo build |
| `app/src/test/` | Unit tests |
| `docs/` | Demo build notes and README images |

### Credits

Made by PSYberition. Arcessa uses these open-source libraries:

- AndroidX Jetpack Compose (UI, Foundation, Material 3), Apache License 2.0
- AndroidX Core KTX, Activity, Lifecycle, Palette, Apache License 2.0
- Kotlin and kotlinx.coroutines, Apache License 2.0
- Material Symbols icons (search, menu, back), Apache License 2.0

### License

Arcessa Launcher is licensed under the [GNU General Public License v3.0](LICENSE) (GPL-3.0-only).
