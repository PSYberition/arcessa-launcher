package com.psyberition.arcessa.data

import android.content.Context
import android.content.pm.LauncherApps
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.provider.ContactsContract
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * The optional search sources (contacts and app shortcuts, both off by default) and the links
 * between things. Everything loads on IO and is cached in state flows, so the UI never waits.
 */
class SearchRepository(
    context: Context,
    private val scope: CoroutineScope,
    private val apps: StateFlow<List<AppEntry>>,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("arcessa", Context.MODE_PRIVATE)
    private val launcherApps = appContext.getSystemService(LauncherApps::class.java)
    private val contactsSource = DemoMode.contactsSource(appContext)
    private val shortcutsSource = ShortcutsSource(appContext)
    private val deviceSettingsSource = DeviceSettingsSource(appContext)

    private val _contactsEnabled = MutableStateFlow(prefs.getBoolean(PREF_CONTACTS, DemoMode.contactsOnByDefault))
    val contactsEnabled: StateFlow<Boolean> = _contactsEnabled.asStateFlow()

    private val _shortcutsEnabled = MutableStateFlow(prefs.getBoolean(PREF_SHORTCUTS, false))
    val shortcutsEnabled: StateFlow<Boolean> = _shortcutsEnabled.asStateFlow()

    /** Device settings search: Android system settings pages in launcher search. Off by default. */
    private val _deviceSettingsEnabled = MutableStateFlow(prefs.getBoolean(PREF_DEVICE_SETTINGS, false))
    val deviceSettingsEnabled: StateFlow<Boolean> = _deviceSettingsEnabled.asStateFlow()

    /** The curated pages this device can open (empty while the option is off). */
    private val _deviceSettings = MutableStateFlow<List<DeviceSetting>>(emptyList())
    val deviceSettings: StateFlow<List<DeviceSetting>> = _deviceSettings.asStateFlow()

    private val _contacts = MutableStateFlow<List<ContactEntry>>(emptyList())
    val contacts: StateFlow<List<ContactEntry>> = _contacts.asStateFlow()

    /** Every shortcut that was read, whatever the user switched off. Empty while nothing wants them. */
    private val _allShortcuts = MutableStateFlow<List<ShortcutEntry>>(emptyList())
    val allShortcuts: StateFlow<List<ShortcutEntry>> = _allShortcuts.asStateFlow()

    /** Per-app and per-shortcut off choices, stored under their own key (see [ShortcutChoices]). */
    private val _shortcutChoices = MutableStateFlow(ShortcutChoices.decode(prefs.getString(ShortcutChoices.PREF, null)))
    val shortcutChoices: StateFlow<ShortcutChoices> = _shortcutChoices.asStateFlow()

    /** The shortcuts that show everywhere (search, history, dock, home, contact cards, Link picker): [allShortcuts] minus what is off. */
    private val _shortcuts = MutableStateFlow<List<ShortcutEntry>>(emptyList())
    val shortcuts: StateFlow<List<ShortcutEntry>> = _shortcuts.asStateFlow()

    /** True while the Shortcuts page is open: it lists the shortcuts even when the global switch is off. */
    private var browsingShortcuts = false

    /** False when shortcuts are on but the home role is missing, so none can be read. */
    private val _shortcutsAccess = MutableStateFlow(true)
    val shortcutsAccess: StateFlow<Boolean> = _shortcutsAccess.asStateFlow()

    private val _links = MutableStateFlow(loadLinks())
    val links: StateFlow<LinkState> = _links.asStateFlow()

    /** The photo the user picked for contacts that have several (see [PhotoPicks]). Kept in the app only. */
    private val _photoPicks = MutableStateFlow(PhotoPicks.decode(prefs.getString(PREF_PHOTO_PICKS, null)))
    val photoPicks: StateFlow<PhotoPicks> = _photoPicks.asStateFlow()

    private var contactsJob: Job? = null
    private var shortcutsJob: Job? = null
    private var started = false
    private var lastShortcutLoad = 0L

    private val contactsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = reloadContacts(delayMs = 800)
    }

    private val shortcutCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {}
        override fun onPackageAdded(packageName: String, user: UserHandle) {}
        override fun onPackageChanged(packageName: String, user: UserHandle) {}
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {}
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {}
        override fun onShortcutsChanged(packageName: String, shortcuts: MutableList<android.content.pm.ShortcutInfo>, user: UserHandle) {
            if (wantsShortcuts()) reloadShortcuts(delayMs = 1500)
        }
    }

    fun start() {
        if (started) return
        started = true
        if (!DemoMode.blocksShortcuts) launcherApps.registerCallback(shortcutCallback)
        scope.launch { apps.collect { if (wantsShortcuts()) reloadShortcuts(delayMs = 0) } }
        if (_contactsEnabled.value) watchContacts()
        if (_deviceSettingsEnabled.value) reloadDeviceSettings()
        refresh()
    }

    fun stop() {
        if (!started) return
        started = false
        if (!DemoMode.blocksShortcuts) launcherApps.unregisterCallback(shortcutCallback)
        appContext.contentResolver.unregisterContentObserver(contactsObserver)
    }

    fun hasContactsPermission() = contactsSource.hasPermission()

    /** Turns contacts search on or off. Turning it on needs READ_CONTACTS to have been granted. */
    fun setContactsEnabled(enabled: Boolean) {
        val on = enabled && contactsSource.hasPermission()
        prefs.edit().putBoolean(PREF_CONTACTS, on).apply()
        _contactsEnabled.value = on
        if (on) {
            watchContacts()
            reloadContacts(0)
        } else {
            appContext.contentResolver.unregisterContentObserver(contactsObserver)
            contactsJob?.cancel()
            _contacts.value = emptyList()
        }
    }

    fun setDeviceSettingsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(PREF_DEVICE_SETTINGS, enabled).apply()
        _deviceSettingsEnabled.value = enabled
        if (enabled) reloadDeviceSettings() else _deviceSettings.value = emptyList()
    }

    private fun reloadDeviceSettings() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) { deviceSettingsSource.available() }
            if (_deviceSettingsEnabled.value) _deviceSettings.value = loaded
        }
    }

    fun startDeviceSetting(setting: DeviceSetting): Boolean = deviceSettingsSource.start(setting)

    fun deviceSettingIcon() = deviceSettingsSource.icon()

    fun setShortcutsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(PREF_SHORTCUTS, enabled).apply()
        _shortcutsEnabled.value = enabled
        if (enabled) reloadShortcuts(0) else if (!browsingShortcuts) dropShortcuts()
        publishShortcuts()
    }

    /** Whether shortcuts are read at all: the global switch is on, or the Shortcuts page is open to list them. */
    private fun wantsShortcuts() = _shortcutsEnabled.value || browsingShortcuts

    private fun dropShortcuts() {
        shortcutsJob?.cancel()
        _allShortcuts.value = emptyList()
        _shortcutsAccess.value = true
    }

    /** The Shortcuts page asks for the list while it is open, even with the global switch off (nothing else sees it then). */
    fun setBrowsingShortcuts(on: Boolean) {
        if (browsingShortcuts == on) return
        browsingShortcuts = on
        if (on && !_shortcutsEnabled.value) reloadShortcuts(0)
        if (!on && !_shortcutsEnabled.value) dropShortcuts()
    }

    fun setShortcutAppOn(appKey: String, on: Boolean) = updateChoices { it.withApp(appKey, on) }

    fun setShortcutOn(shortcutKey: String, on: Boolean) = updateChoices { it.withShortcut(shortcutKey, on) }

    private fun updateChoices(change: (ShortcutChoices) -> ShortcutChoices) {
        val next = change(_shortcutChoices.value)
        if (next == _shortcutChoices.value) return
        _shortcutChoices.value = next
        prefs.edit().putString(ShortcutChoices.PREF, next.encode()).apply()
        publishShortcuts()
        // What was off may now match a contact's name, so linking gets another look.
        autoFoldShortcuts()
    }

    /** Recomputes the shortcuts everything else sees from the raw list, the global switch and the choices. */
    private fun publishShortcuts() {
        _shortcuts.value = ShortcutChoices.visible(_allShortcuts.value, _shortcutsEnabled.value, _shortcutChoices.value) { it.key }
    }

    /** Forgets the choices of uninstalled apps (see [ShortcutChoices.pruned]). */
    private fun pruneChoices() {
        val installed = apps.value.mapTo(HashSet()) { ShortcutChoices.appKey(it.componentName.packageName, it.user.hashCode()) }
        val mainUser = android.os.Process.myUserHandle().hashCode().toString()
        updateChoices { it.pruned(installed, mainUser) }
    }

    /** Re-reads whatever is switched on. Also called when the launcher comes back to the front. */
    fun refresh(force: Boolean = false) {
        if (_contactsEnabled.value && !contactsSource.hasPermission()) {
            // The permission was taken away in system settings: the option can't work, so switch it off.
            setContactsEnabled(false)
        } else if (_contactsEnabled.value) {
            reloadContacts(0)
        }
        // Shortcut changes arrive by callback, so on a plain resume only re-read when it is stale or
        // access was missing (the user may just have set Arcessa as the home app).
        val stale = System.currentTimeMillis() - lastShortcutLoad > SHORTCUT_REFRESH_MS
        if (wantsShortcuts() && (force || stale || !_shortcutsAccess.value)) reloadShortcuts(0)
    }

    private fun watchContacts() {
        appContext.contentResolver.unregisterContentObserver(contactsObserver)
        if (!DemoMode.readsDeviceContacts) return
        runCatching {
            appContext.contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, contactsObserver)
        }
    }

    private fun reloadContacts(delayMs: Long) {
        contactsJob?.cancel()
        contactsJob = scope.launch {
            if (delayMs > 0) delay(delayMs)
            val loaded = withContext(Dispatchers.IO) { contactsSource.loadAll() }
            if (_contactsEnabled.value) {
                _contacts.value = loaded
                autoFoldShortcuts()
            }
        }
    }

    private fun reloadShortcuts(delayMs: Long) {
        shortcutsJob?.cancel()
        shortcutsJob = scope.launch {
            if (delayMs > 0) delay(delayMs)
            val loaded = withContext(Dispatchers.IO) {
                // Demo builds never ask for shortcuts: their labels are private chats and actions.
                if (DemoMode.blocksShortcuts) emptyList() else shortcutsSource.loadAll(apps.value)
            }
            if (!wantsShortcuts()) return@launch
            _shortcutsAccess.value = loaded != null
            lastShortcutLoad = System.currentTimeMillis()
            // Without access keep what we had (empty at first) rather than flashing to nothing.
            if (loaded != null) {
                _allShortcuts.value = loaded
                pruneChoices()
                publishShortcuts()
                autoFoldShortcuts()
            }
        }
    }

    // ---- Icons and details ----

    suspend fun contactDetails(contact: ContactEntry): ContactDetails =
        withContext(Dispatchers.IO) { contactsSource.details(contact) }

    /** A large avatar for the contact card: the picked photo, if there is one, else the default. */
    suspend fun contactBigAvatar(contact: ContactEntry): android.graphics.Bitmap =
        withContext(Dispatchers.IO) {
            _photoPicks.value.picks[contact.key]?.let { contactsSource.avatarOf(contact, it, 384, highRes = true) }
                ?: contactsSource.avatar(contact, 384, highRes = true)
        }

    /** The avatar every list, history, dock and card shows: the picked photo, if there is one, else the default. */
    fun contactAvatar(contact: ContactEntry, sizePx: Int) =
        _photoPicks.value.picks[contact.key]?.let { contactsSource.avatarOf(contact, it, sizePx) }
            ?: contactsSource.avatar(contact, sizePx)

    /** The contact's shown photo (the picked one, else its own), or null when it has none. */
    fun contactPhoto(contact: ContactEntry): android.graphics.Bitmap? =
        _photoPicks.value.picks[contact.key]?.let { contactsSource.photoOf(contact, it) }
            ?: contactsSource.photo(contact)

    /** The avatar Android picks for the contact, whatever the user picked (the picker's Default row). */
    suspend fun contactDefaultAvatar(contact: ContactEntry, sizePx: Int): android.graphics.Bitmap =
        withContext(Dispatchers.IO) { contactsSource.avatar(contact, sizePx) }

    /** One raw contact's photo as an avatar, for the picker. */
    suspend fun contactSourceAvatar(contact: ContactEntry, source: PhotoSource, sizePx: Int): android.graphics.Bitmap =
        withContext(Dispatchers.IO) { contactsSource.avatarOf(contact, source, sizePx) }

    /** All the photos the contact has, one per raw contact. See [ContactPhotos.distinct]. */
    suspend fun contactPhotoOptions(contact: ContactEntry): List<ContactPhotoOption> =
        withContext(Dispatchers.IO) { contactsSource.photoOptions(contact) }

    fun shortcutIcon(entry: ShortcutEntry) = shortcutsSource.icon(entry)

    fun startShortcut(entry: ShortcutEntry) = shortcutsSource.start(entry)

    // ---- Links ----

    fun link(primary: String, child: String) = updateLinks { it.link(primary, child) }
    fun unlink(child: String) = updateLinks { it.unlink(child) }
    fun unlinkAll(primary: String) = updateLinks { it.unlinkAll(primary) }

    /** Applies a choice in the contact card's picture dialog: a photo, a linked icon, or Default. */
    fun choosePicture(contactKey: String, choice: PictureChoice) {
        val (links, picks) = ContactPhotos.choose(_links.value, _photoPicks.value, contactKey, choice)
        if (picks != _photoPicks.value) {
            // The pick is in place before the caller refreshes the icon, so the refresh reads the new photo.
            _photoPicks.value = picks
            prefs.edit().putString(PREF_PHOTO_PICKS, picks.encode()).apply()
        }
        updateLinks { links }
    }

    /**
     * Links calling and messaging shortcuts, and Contacts app shortcuts, to the contact they are named after (see [ShortcutFolding]).
     * Runs whenever the contacts or the shortcuts were just re-read.
     */
    private fun autoFoldShortcuts() {
        val contacts = _contacts.value
        val shortcuts = _shortcuts.value
        if (contacts.isEmpty() || shortcuts.isEmpty()) return
        updateLinks { links ->
            val pairs = ShortcutFolding.plan(
                shortcuts.map { FoldShortcut(it.key, it.label, it.packageName, it.categories) },
                contacts.map { FoldContact(it.key, it.name) },
                links,
            )
            if (pairs.isEmpty()) links else links.withAutoLinks(pairs)
        }
    }

    /** Saves a custom link and links it under [primary]. */
    fun addCustomLink(primary: String, label: String, url: String, openWithPackage: String?) {
        val link = CustomLink(java.util.UUID.randomUUID().toString().take(8), label.trim(), url.trim(), openWithPackage)
        updateLinks { it.withCustom(link).link(primary, ItemKeys.custom(link.id)) }
    }

    private fun updateLinks(change: (LinkState) -> LinkState) {
        val next = change(_links.value)
        if (next == _links.value) return
        _links.value = next
        prefs.edit().putString(PREF_LINKS, encode(next)).apply()
    }

    private fun loadLinks(): LinkState = runCatching {
        decode(prefs.getString(PREF_LINKS, null) ?: return@runCatching LinkState())
    }.getOrDefault(LinkState())

    private companion object {
        const val PREF_CONTACTS = "search_contacts"
        const val PREF_SHORTCUTS = "search_shortcuts"
        const val PREF_LINKS = "links_json"
        const val PREF_PHOTO_PICKS = "contact_photo_picks"
        const val SHORTCUT_REFRESH_MS = 30_000L
        const val PREF_DEVICE_SETTINGS = "search_device_settings"

        fun encode(state: LinkState): String {
            val root = JSONObject()
            root.put("links", JSONObject().also { o -> state.links.forEach { (p, kids) -> o.put(p, JSONArray(kids)) } })
            root.put("photo", JSONObject(state.photoChoice as Map<*, *>))
            root.put("noAuto", JSONArray(state.autoSkip.toList()))
            root.put("custom", JSONArray().also { a ->
                state.custom.values.forEach {
                    a.put(JSONObject().put("id", it.id).put("label", it.label).put("url", it.url).put("pkg", it.openWithPackage ?: ""))
                }
            })
            return root.toString()
        }

        fun decode(json: String): LinkState {
            val root = JSONObject(json)
            val links = LinkedHashMap<String, List<String>>()
            root.optJSONObject("links")?.let { o ->
                o.keys().forEach { p -> links[p] = o.getJSONArray(p).let { a -> List(a.length()) { a.getString(it) } } }
            }
            val photo = HashMap<String, String>()
            root.optJSONObject("photo")?.let { o -> o.keys().forEach { photo[it] = o.getString(it) } }
            val custom = LinkedHashMap<String, CustomLink>()
            root.optJSONArray("custom")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    custom[o.getString("id")] = CustomLink(
                        o.getString("id"), o.getString("label"), o.optString("url"),
                        o.optString("pkg").ifEmpty { null },
                    )
                }
            }
            val noAuto = HashSet<String>()
            root.optJSONArray("noAuto")?.let { a -> for (i in 0 until a.length()) noAuto += a.getString(i) }
            return LinkState(links, photo, custom, noAuto)
        }
    }
}
