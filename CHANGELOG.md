# Changelog

## 1.6.0

- **Home screen widgets** on Grid home. Hold an empty spot on a Grid page and choose **Add widget** (the same menu also offers **Wallpaper**). Hold a widget to move it, resize it with handles that follow your finger live, or open its settings, and removing one offers Undo. Widgets live on Grid home only.
- **Folders** on Grid home and in the dock, backed by tags: every folder is a tag, and existing tags can be dragged from search onto Home as folders. Hold an app over the center of another app for a moment to make a folder of both, or drop an app onto a folder to add it. A quick drop still swaps the two apps. Tapping a folder opens the app drawer filtered to that folder. **New folder** in the page menu adds an empty folder.
- **Folder cards** show the apps inside as 2 to 4 micro cards instead of a typical folder icon.
- **Organization** in Settings groups tags and folder options in one category.
- Empty home pages you add stay until you remove them, instead of disappearing when you leave them.
- New home pages are added on the side farther from your active hand.
- Grid home gets the same app history slider as Minimal home: swipe up to reveal history, and pull down, press Back or leave the launcher to hide it.
- The Undo offer after removing something from Home shows once instead of on every page, and the home and dock page dots sit in the gap above the search bar.
- Cards resting on a full page stay crisp under the scroll-edge blur.
- Fixed an app dragged into a folder showing up again in its old slot after opening and closing the app drawer.

## 1.5.0

- **New app icon:** a PCB-trace thumbprint, tilted for thumb reach.
- **New layouts:** a unified grid for every screen, with Grid home (a home grid you arrange yourself, where new installs start), Minimal home (just the dock and search bar) and History. Home can have several pages that scroll sideways, and each screen has its own grid size (columns and rows, set with scroll wheels) and name tags switch. Name tags are off by default on the dock and Grid home.
- **Dock:** several rows, free placement with gaps that stay where you leave them, and Dynamic mode, where cards size themselves to the number of favorites. Dragging a favorite onto another one inserts it there and shifts the ones between, keeping their order. In Grid mode, drag a favorite onto Home. When a grid size change no longer fits something, it moves to the next free slot with a notice and Undo.
- **Card menus** open when you lift your finger after holding a card, and the long-press menu is redesigned as action cards with the first action nearest your thumb.
- **Settings redesigned:** categories (General, Cards, Home, History, Dock, Search, Drawer, Defaults, System) chosen from a row of cards above the search bar, sized and spaced like the dock's app cards. Swipe between categories, and each area can have its own surface style.
- **Looks:** the card background is now Surface style, Adaptive (formerly Colored cards) or Custom color. Surface styles include For you (Material You), Amoled, Dark, Transparent, Light and Flashbang, plus a Border option. Borders are stronger on Adaptive cards and take the fill's tint on opaque cards.
- **Import / Export** in Settings > System saves your settings to a file and loads them back.
- Handedness applies throughout: history, search results, the search bar, contact cards and menus mirror for left-handed use. Tap a contact's name to rename it.
- Three-way toggles cycle on a tap anywhere, and swipes that start on them still change category.
- Factory reset asks you to confirm before it asks for a lock.
- The tutorials are turned off for now while they are reworked.
- Hidden apps: Settings > Hidden apps now lets you search for an app and tap it to hide it.

## 1.4.0

- **Hidden apps lock** moved into the Hidden apps list. Tap the lock icon in its corner and choose **Device** (your screen lock), **Custom PIN** (a PIN used only in Arcessa) or **None** (the default). Switching away from a lock, or changing the PIN, asks for the current lock first. If the phone has no screen lock, tapping Device opens Android's settings to set one up. The PIN is kept only as a salted hash and is never included in Android backups or device transfers, so after a restore your hidden apps stay hidden but are not protected until you set a new lock. If you forget the PIN, your device lock can open the list; without one, clear Arcessa's storage in Android Settings > Apps > Arcessa > Storage (which also clears the hidden list).
- Too many wrong Custom PINs slow the guessing down: after 5 wrong PINs you wait 30 seconds, and each further round of 5 doubles the wait up to 5 minutes. The wait survives restarting Arcessa, and the dialog shows the time left. The device lock is still a way in.
- The **Require screen lock for hidden apps** setting is gone. If you had it on, your hidden apps stay protected with the Device lock.
- New **Unhide all apps** in Settings shows every hidden app again and removes the lock; it asks for the lock first.
- **Factory reset** asks for the hidden apps lock first when one is set (Device or Custom PIN). With a Custom PIN, your device lock also counts when the phone has one. With None, Factory reset is unchanged. If a Custom PIN is set and the phone has no screen lock, the reset dialog says: "Forgot your PIN? Clear Arcessa's storage in Android Settings > Apps > Arcessa > Storage."
- Searching Settings for **lock**, **PIN** or **hidden** goes straight to Hidden apps.
- New **Device settings** search option (off by default, next to Contacts and App shortcuts). When it is on, search also finds Android settings pages, such as Wi-Fi, Bluetooth, Display, Battery or App info, and opens them directly. It works from a built-in list and needs no network or extra permission.

## 1.3.3

- **Hidden apps** now open only from **Settings > Hidden apps**. The Hidden apps row in the app drawer is gone, and nothing in the drawer, search, history or dock shows that you have hidden apps.
- New setting **Require screen lock for hidden apps** (off by default). When it is on, Arcessa asks for your fingerprint, face, PIN, pattern or password before showing the hidden apps, and before turning the setting off. The list locks again when you leave it or Arcessa goes to the background. It needs a screen lock set up on the device; without one the setting is shown as disabled.
- **Excluded from history** no longer lists hidden apps.

## 1.3.2

- New app icon: the summoning circle.
- The **Linked** section of the contact card now lines up on your handedness side, and the contact's
  number, email and address rows mirror in **Left-handed** mode.
- **Contact picture**: when a contact is made of several linked contacts (for example Google and
  WhatsApp) with different photos, tap its picture on the contact card to choose which photo Arcessa
  shows. The choice stays in Arcessa; your contacts aren't changed.

## 1.3.1

- Arcessa is now signed with a new release key. If you installed Arcessa 1.3.0, uninstall it and install
  1.3.1 (one time only).

## 1.3.0

- The app is now called **Arcessa Launcher**, with a new package name and download name
  (arcessa-1.3.0.apk). It installs as a separate app, so settings, tags and history don't carry over.
  Update checks and the source and license links now point to the new repository.

## 1.2.1

- **Add new apps to history** now puts a newly installed app in your history right away, without
  reloading or restarting Arcessa.

## 1.2.0

- **Add new apps to history**: when you install an app, it is put at the front of your history so you
  can open it right away. On by default; turn it off in Settings > History. Hidden apps and apps
  excluded from history are never added.
- The **Credits** page now links to the **source code** and the **license**, and shows a copyright line.
- The app is much smaller (about 1.5 MB instead of about 9.5 MB).
- Arcessa can now be installed on Wi-Fi-only tablets and Chromebooks from Google Play.
- Android backups no longer include the icon pack cache or the update checker's state.

## 1.1.1

- **Settings your device can't support** are now shown faded and can't be switched. Open one and the
  info panel says **Disabled for your device**, followed by the reason. This applies to **Force
  portrait** on Android 16 and newer tablets and unfolded foldables, which no longer let apps lock
  the screen orientation, and to the **For you** style on Android 11 and older.
- A **Privacy policy** link on the Credits page.
- Updated for Android 16.

## 1.1.0

- **Hide app** is now in an app's long-press menu. Hidden apps are left out of the app drawer, search
  and history, and live in their own **Hidden apps** list, which you can open from the bottom of the
  drawer and from Settings.
- **Exclude from history** in the long-press menu now keeps an app out of history for good, until you
  choose **Include in history**. You can also manage these apps in Settings > History >
  **Excluded from history**.

## 1.0.1

- The contact card now shows saved postal addresses, and tapping one opens it in your maps app.

## 1.0.0

- First stable release. No changes from 0.9.8 beyond the version.

## 0.9.8

- **Updates** moved into Settings > **System**, between Replay tutorial and Info and Credits.
- The update prompt with the **Download** button now appears at the bottom of the screen, just
  above the search bar and the favorites dock, instead of at the top. It stays above the keyboard,
  and its buttons move to the left in left-handed mode.
- The **Support / Donate** link to GitHub Sponsors is now on the Credits page.

## 0.9.7

- New: **tag editor**. Settings > Search > **Tags** lists your tags (and from an app's **Edit tags**
  there is a **Manage tags** button). Make a new tag, rename it with the pencil, or delete it with
  the bin (it asks first and doesn't touch the apps). Search still finds an app by any of its tags.
- Tap a tag to edit it: the app drawer opens in edit mode with a bar above the search field showing
  the tag, how many apps are in it and **Done**. Tap an app to add it to the tag and tap it again to
  take it out. Apps in the tag shrink slightly and get an outline in your Material You colour with a
  small check, like selecting photos in Google Photos (no animation when Remove animations is on).
  Back, Done or the check button leave edit mode. A new tag goes straight into editing.
- The first time you open the tag editor, a three-card tutorial explains it (with Skip).
- Tags you made before keep working; a tag now stays even when no app has it.
## 0.9.6

- In the app drawer, holding the round back button beside the search bar now opens Settings, just
  like holding the round button on the History page. The button looks the same.
- The basics tutorial's Favorites card now has a **Choose favorites** button. It opens a list of your
  apps; tap one to add it to your favorites, tap it again to remove it, then Done to go back to the
  tutorial. When an icon pack is installed, the card also offers **Choose icon pack**.
- Tablets and unfolded foldables (smallest width 600dp or more) now start with **Large icons** on.
  If you have already chosen an icon size or changed another icon option, your choice stays.
- Fixed: a shortcut from the Contacts app (for example a person's card added from Contacts) now
  folds into that person's contact card when the full name matches, instead of showing up as a
  separate card. It doesn't appear as a Call or Message option, and unlinking it sticks.

## 0.9.5

- New: the Call and Message buttons on a contact card work like Android's. If the person has
  more than one way to be called or messaged (for example Messages and WhatsApp), a sheet lets you
  pick an app with **Just once** or **Always**. Always becomes the default for every contact. With
  only one way, the button just works as before.
- New: calling and messaging shortcuts that apps publish for a person (a WhatsApp or Signal chat, a
  "Call Jane" shortcut) are now folded into that person's contact card automatically when the name
  clearly matches, so they no longer clutter History and search. Unlink one and it stays unlinked.
  Needs Contacts and App shortcuts turned on.
- New: **Launcher defaults** in Settings, just below System, shows the default app for Call and
  Message. Change it or clear it so Arcessa asks again. Factory reset clears it too.
- **Max history** is now a number you type (1 to 100), with a **Default** button that goes back to
  what fits your screen. Settings shows how many that is.
- The basics tutorial has a new "Search more" card that suggests turning on Contacts and App
  shortcuts, with buttons to do it right there.
- Fixed: App info from the app drawer's menu (and from the search apps bar) no longer sends you back
  to the home screen. You return to the drawer where you were.

## 0.9.4

- New: a short basics tutorial on first launch. Five quick cards explain searching, the app
  drawer, long-pressing an app for its menu, favorites and where Settings is. Every card has a
  Skip button, and Back closes it too. You can see it again with **Replay tutorial** in
  Settings > System. If you already use Arcessa, updating won't show it.
- Fixed: uninstalling an app from the app drawer's menu no longer sends you back to the home
  screen. You stay in the drawer where you were, whether you confirm or cancel the uninstall.

## 0.9.3

- Icon packs load much faster. Arcessa now only looks up icons for the apps you have installed, and
  remembers the pack between launches, so switching packs and starting the launcher no longer wait on
  thousands of icons. Your current icons stay on screen until the new set is ready, and the icon pack
  list opens right away.
- The History page now shows as many entries as fit on your screen and no longer scrolls. **Max history**
  in Settings lets you pick a higher number (10 to 100); History scrolls only when that number is more
  than fits. It adapts to your font size, one or two columns, and the favorites bar.
- Smoother motion: an app whose menu is open shrinks slightly with an accent border from your Material You
  colors, tapping an app gives a quick press and bounce as it opens, search results glide to their new
  places, and the app drawer's cards animate in when it opens. Everything respects the system animation
  settings and stays still when animations are removed.

## 0.9.2

- Settings info buttons now sit on the side opposite the row's switch or icon, so mirrored
  two-column cards mirror their info buttons too.
- New **System** section at the top of Settings, where Info and Credits used to be. It holds
  **Default launcher**, **Reload app** (a full restart of Arcessa, replacing "Reload apps"),
  **Factory reset** (asks first, then erases all settings, history, favorites, tags, renames, links
  and search apps and restarts as a fresh install) and **Info and Credits**.

## 0.9.1

- The update check no longer downloads or installs updates. The update card's **Download** button opens
  the new APK in your browser, and you install it from there. The permission to install apps is gone.
- Settings rows show only their title, which can wrap to two lines. A small info button opens the
  full description, so large font sizes no longer cut descriptions off. Rows that show a current
  value (such as the version or the chosen icon pack) keep that line.
- Single column now starts on when the screen width divided by the font size is under 400, so large
  system fonts get one column too.
- New **For you** surface style with Material You colors from your wallpaper, following system dark
  mode. It is available on Android 12+ and the default there until you pick a style; an existing
  choice is kept.

## 0.9.0

**Self-updating**
- New GitHub build flavor that checks this repository's latest release, shows a small prompt with the
  version and release notes, downloads the APK and installs it through Android's package installer.
- Checks at most once every 24 hours in the background; **Check for updates** and **Auto-check for
  updates** (on by default) are in Settings, and the check row shows the installed version.
- If Android hasn't yet allowed Arcessa to install apps, the update sends you to that settings screen.
- New Play flavor without any updater code, install permission or update UI.
- Release builds are signed with a stable key so updates install in place.

**Since 0.7.7 (0.8.x)**
- Single column mode applies to history, search results, the drawer and Settings. It defaults on for
  screens under 400dp wide and off for larger ones, until you choose.
- In two-column mode a lone card stretches to full width, everywhere.
- Right-aligned by default, with a **Left-handed** toggle that mirrors the layout.
- Force portrait option (on by default).
- Wallpaper section in Settings: system picker, or pick a photo and set Home, Lock or both.
- More space between the search bar and the bar above it; the search apps bar follows favorites order.
- Removed the Pix credit row; the icon pack picker now ends with a small Pix suggestion.

## Earlier

- 0.7.x: new adaptive launcher icon with a themed (monochrome) layer; split grid-and-cog drawer
  button; search apps menu, bar and picker; contact card colors from photos; direct calling.
- 0.6.x: rename, tags, adaptive card corners, favorites dock, surface styles, colored cards,
  exclude-favorites option.
- 0.5.x: history, optional contacts and shortcuts search, links.
