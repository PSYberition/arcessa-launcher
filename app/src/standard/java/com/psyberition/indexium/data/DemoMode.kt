package com.psyberition.indexium.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * Pass-through for the github, play and fdroid builds. The demo flavor replaces this file, so none of the
 * screenshot behaviour is compiled into a normal build. Every function here returns its input.
 */
object DemoMode {
    /** Real builds read the address book. */
    const val readsDeviceContacts: Boolean = true

    /** Real builds index launcher shortcuts. */
    const val blocksShortcuts: Boolean = false

    /** Contacts search stays off until the user turns it on. */
    const val contactsOnByDefault: Boolean = false

    fun contactsSource(context: Context): ContactsSource = ContactsSource(context)

    @Suppress("UNUSED_PARAMETER")
    fun onFreshStart(prefs: SharedPreferences) = Unit

    @Suppress("UNUSED_PARAMETER")
    fun curateApps(apps: List<AppEntry>, packageManager: PackageManager): List<AppEntry> = apps

    fun filterSearchApps(apps: List<SearchApp>): List<SearchApp> = apps

    @Suppress("UNUSED_PARAMETER")
    fun initialSearchPackages(available: Collection<String>, suggested: Set<String>): Set<String> = suggested

    @Suppress("UNUSED_PARAMETER")
    fun installHistorySeed(
        scope: CoroutineScope,
        apps: StateFlow<List<AppEntry>>,
        contacts: StateFlow<List<ContactEntry>>,
        history: HistoryStore,
    ) = Unit
}
