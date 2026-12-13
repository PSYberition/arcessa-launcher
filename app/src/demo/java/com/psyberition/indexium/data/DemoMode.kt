package com.psyberition.indexium.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Process
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Screenshot build. Contacts are [DemoContacts], the drawer is [DemoApps], and launcher shortcuts
 * are never read (their labels are private chats). Compiled only into the demo flavor.
 */
object DemoMode {
    const val readsDeviceContacts: Boolean = false
    const val blocksShortcuts: Boolean = true
    const val contactsOnByDefault: Boolean = true

    fun contactsSource(context: Context): ContactsSource = DemoContactsSource(context)

    /** Basics and the tag-editor tour start dismissed. Replay tutorial still shows them, Skip included. */
    fun onFreshStart(prefs: SharedPreferences) {
        val edit = prefs.edit()
        var changed = false
        for (id in listOf(TutorialStore.BASICS, TutorialStore.TAG_EDITOR)) {
            val key = TutorialStore.seenKey(id)
            if (!prefs.contains(key)) {
                edit.putBoolean(key, true)
                changed = true
            }
        }
        if (changed) edit.apply()
    }

    /**
     * This user only (no work-profile copy). Every installed allowlisted app that is not denied,
     * and if that is under [DemoApps.MIN_DRAWER_APPS], other installed apps that are not denied.
     * One activity per package, preferring the launch intent.
     */
    fun curateApps(apps: List<AppEntry>, packageManager: PackageManager): List<AppEntry> {
        val mine = Process.myUserHandle()
        val primary = apps.filter { it.user == mine }
        val listed = primary
            .groupBy { it.componentName.packageName }
            .map { (pkg, group) -> DemoApps.Listed(pkg, group.first().label) }
        val chosen = DemoApps.choose(listed).toSet()
        return chosen.mapNotNull { pkg ->
            val group = primary.filter { it.componentName.packageName == pkg }
            val preferred = runCatching {
                packageManager.getLaunchIntentForPackage(pkg)?.component?.className
            }.getOrNull()
            group.firstOrNull { it.componentName.className == preferred } ?: group.firstOrNull()
        }.sortedAlphabetically()
    }

    fun filterSearchApps(apps: List<SearchApp>): List<SearchApp> =
        apps.filter { it.packageName in DemoApps.allowPackages && !DemoApps.isDenied(it.packageName, it.label) }

    /** Same defaults as a normal install, limited to apps the drawer is allowed to show. */
    fun initialSearchPackages(available: Collection<String>, suggested: Set<String>): Set<String> =
        suggested.filter { it in available }.toSet()

    /** Writes the fake history once apps and the fictional contacts are both loaded. */
    fun installHistorySeed(
        scope: CoroutineScope,
        apps: StateFlow<List<AppEntry>>,
        contacts: StateFlow<List<ContactEntry>>,
        history: HistoryStore,
    ) {
        scope.launch {
            val (readyApps, readyContacts) = combine(apps, contacts) { a, c -> a to c }
                .first { (a, c) -> a.isNotEmpty() && c.isNotEmpty() }
            val byPackage = readyApps.associateBy { it.componentName.packageName }
            val byName = readyContacts.associateBy { it.name }
            val keys = DemoHistory.plan(byPackage.keys, byName.keys).mapNotNull { item ->
                when (item) {
                    is DemoHistory.Item.App -> byPackage[item.packageName]?.linkKey
                    is DemoHistory.Item.Contact -> byName[item.name]?.key
                }
            }
            history.seedIfEmpty(keys)
        }
    }
}
