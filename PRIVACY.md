# Arcessa Launcher Privacy Policy

Last updated: December 15, 2026

Arcessa Launcher ("Arcessa", package `com.psyberition.arcessa`) is an Android home screen app made by PSYberition. The short version: **Arcessa collects nothing. Everything stays on your device. There are no ads, no analytics, no tracking, no crash reporting and no accounts.**

## Network access

- **Google Play and F-Droid versions:** these have no internet permission, so they cannot send or receive anything over the internet.
- **GitHub version:** this version can check for updates. When it does (once a day if automatic checks are on, or when you tap "Check for updates"), it sends one request to GitHub's public API for the latest Arcessa release (`https://api.github.com/repos/PSYberition/arcessa-launcher/releases/latest`). The request carries no personal data. It tells GitHub only that it wants the release list, and identifies itself as Arcessa with its version number. Like any web request, GitHub can see the IP address it comes from, and GitHub handles that under its own privacy policy. The check never downloads or installs anything by itself; the Download button opens the release in your browser. You can turn automatic checks off in Settings.

## What Arcessa reads on your device

- **Your installed apps.** Arcessa lists the apps on your phone so you can open and search them. It also looks for installed icon packs and for a few apps (such as your browser, maps, music and app store apps) so it can offer them as search targets. This happens on the device, and the list is never sent anywhere.
- **Your contacts, only if you turn them on.** Contacts search is off by default. If you turn it on in Settings, Arcessa asks Android for permission to read your contacts, and shows names, phone numbers, email addresses, postal addresses and photos in search results and on the contact card. This is read from your phone's contacts and shown to you. Arcessa does not copy your contact details anywhere. It saves only Android's identifier for a contact (the lookup key), so that history entries, favorites and links can point to a person, and your choice of which photo to show for a contact. If you turn Contacts off, they stop being read.
- **App shortcuts, only if you turn them on.** If you turn on app shortcuts and make Arcessa your default launcher, Arcessa reads the shortcuts that other apps publish so you can search and open them.
- **Phone permission.** Arcessa asks for the Phone permission the first time you tap Call on a contact card, so it can place the call directly. If you decline, it opens your dialer with the number filled in.
- **Device settings pages.** If you turn on Device settings search, Arcessa checks which Android settings pages your phone has, on the device, so it can offer them in search.

## What Arcessa stores on your device

Arcessa stores the following in its own private app storage, and only there: your history of opened apps, contacts and shortcuts, your favorites, tags, app renames, links you create, hidden apps, apps excluded from history, icon pack choice and all settings. Settings > System > **Factory reset** erases all of it, and so does uninstalling Arcessa.

**Hidden apps lock.** If you set a Custom PIN for hidden apps, Arcessa keeps only a salted hash of the PIN (made with PBKDF2), never the PIN itself. The lock choice and the hash are kept in a separate file on the device that is excluded from Android backup and device transfer. If you choose the Device lock instead, Android checks your fingerprint, face, PIN, pattern or password; Arcessa never sees or stores that data.

## What leaves your device

Nothing leaves your device through Arcessa itself, apart from the GitHub version's update check described above.

When you tap a search app, a link, an address, a phone number or an email address, Arcessa hands the text or link to the app you chose (for example your browser, Maps, YouTube, Spotify, your dialer or your messaging app). That app handles it under its own privacy policy.

Arcessa does not sell or share your data, and has no third-party SDKs.

## Android backup

Arcessa allows Android's backup feature. If you use Android's own device backup (for example to Google Drive), Android may include Arcessa's stored settings, history, favorites, tags and hidden apps list, and may restore them on a new device. The hidden apps lock (its mode and the Custom PIN's hash) is excluded, so it never leaves the phone in a backup, and a restored phone has no lock until you set one. Backup is handled by Android and your backup provider, not by Arcessa. You can turn it off in your Android system settings.

## Children

Arcessa is not directed at children and does not knowingly collect any information from anyone.

## Your choices

You can turn Contacts, app shortcuts and Device settings search off at any time, revoke the Contacts and Phone permissions in Android's app settings, remove entries from history, and erase everything with Factory reset or by uninstalling.

## Changes

If this policy changes, the new version will be published at the address you found this one and the date above will change.

## Contact

Questions about this policy: email dev@berition.com or open an issue at https://github.com/PSYberition/arcessa-launcher/issues.

Arcessa is free and open source (GPL-3.0). You can check what it does in the source code: https://github.com/PSYberition/arcessa-launcher
