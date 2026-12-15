# Arcessa Launcher Privacy Policy

Last updated: December 13, 2026

Arcessa Launcher ("Arcessa", package `com.psyberition.arcessa`) is an Android home screen app made by PSYberition. This policy explains what the app does with your data. The short version: **everything stays on your device. Arcessa has no accounts, no ads, no analytics, no tracking and no crash reporting, and the Google Play and F-Droid versions cannot connect to the internet at all.**

## What Arcessa reads on your device

- **Your installed apps.** Arcessa lists the apps on your phone so you can open and search them. It also looks for installed icon packs and for a few apps (such as your browser, maps, music and app store apps) so it can offer them as search targets. This is done on the device and the list is never sent anywhere.
- **Your contacts, only if you turn them on.** Contacts search is off by default. If you turn on Contacts in Settings, Arcessa asks Android for permission to read your contacts, and shows names, phone numbers, email addresses, postal addresses and photos in the search results and on the contact card. This is read live from your phone's contacts and shown to you. Arcessa does not copy your contact details anywhere. It keeps only an opaque contact identifier (Android's lookup key) so that history entries, favorites and links can point to a person. If you turn Contacts off, they stop being read.
- **App shortcuts, only if you turn them on.** If you turn on app shortcuts and make Arcessa your default launcher, Arcessa reads the shortcuts that other apps publish (for example a chat) so you can search and open them.
- **Phone permission.** Arcessa asks for the Phone permission the first time you tap Call on a contact card, so it can place the call directly. If you decline, it opens your dialer with the number filled in.

## What Arcessa stores on your device

Arcessa stores the following in its own private app storage, and only there: your history of opened apps, contacts and shortcuts, your favorites, tags, app renames, links you create (including any custom web address you type), hidden apps, apps excluded from history, icon pack choice and all settings. Settings > System > **Factory reset** erases all of it, and so does uninstalling Arcessa.

## What leaves your device

Nothing leaves your device through Arcessa itself.

- The **Google Play and F-Droid versions** have no internet permission, so they cannot send or receive data over the internet.
- The **GitHub (sideload) version** has one network request: it asks the GitHub API for the latest Arcessa release to tell you when an update exists. That request contains no personal data, but, like any web request, GitHub can see your IP address. You can turn it off in Settings (Auto-check for updates). The update check never downloads or installs anything by itself.
- When you tap a **search app**, a link, an address, a phone number or an email address, Arcessa hands the text or link to the app you chose (for example your browser, Maps, YouTube, Spotify, your dialer or your messaging app). That app handles it under its own privacy policy.

Arcessa does not sell or share your data, and has no third-party SDKs.

## Android backup

Arcessa allows Android's backup feature (`allowBackup`). If you use Android's own device backup (for example to Google Drive), Android may include Arcessa's stored settings, history, favorites, tags and hidden apps list, and may restore them on a new device. The hidden apps lock (its mode and the Custom PIN's hash) is kept in a separate file that is excluded from backup and device transfer, so it never leaves the phone and a restored phone has no lock until you set one. That backup is handled by Android and your backup provider, not by Arcessa. You can turn it off in your Android system settings.

## Children

Arcessa is not directed at children and does not knowingly collect any information from anyone.

## Your choices

You can turn Contacts and app shortcuts off at any time, revoke the Contacts and Phone permissions in Android's app settings, remove entries from history, and erase everything with Factory reset or by uninstalling.

## Changes

If this policy changes, the new version will be published at the address you found this one and the date above will change.

## Contact

Questions about this policy: open an issue at https://github.com/PSYberition/arcessa-launcher/issues or email dev@berition.com.

Arcessa is free and open source (GPL-3.0). You can check what it does in the source code: https://github.com/PSYberition/arcessa-launcher
