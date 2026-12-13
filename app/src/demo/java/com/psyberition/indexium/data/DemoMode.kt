package com.psyberition.indexium.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Process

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
     * One launcher activity per allowlisted package, from this user only (no work-profile copy).
     * Prefers the activity [PackageManager.getLaunchIntentForPackage] would open.
     */
    fun curateApps(apps: List<AppEntry>, packageManager: PackageManager): List<AppEntry> {
        val mine = Process.myUserHandle()
        val byPackage = HashMap<String, MutableList<AppEntry>>()
        for (app in apps) {
            val pkg = app.componentName.packageName
            if (app.user != mine || pkg !in DemoApps.allowedPackages) continue
            byPackage.getOrPut(pkg) { ArrayList() }.add(app)
        }
        return DemoApps.pickPackages(byPackage.keys).mapNotNull { pkg ->
            val group = byPackage[pkg].orEmpty()
            val preferred = runCatching {
                packageManager.getLaunchIntentForPackage(pkg)?.component?.className
            }.getOrNull()
            group.firstOrNull { it.componentName.className == preferred } ?: group.firstOrNull()
        }.sortedAlphabetically()
    }

    fun filterSearchApps(apps: List<SearchApp>): List<SearchApp> =
        apps.filter { it.packageName in DemoApps.allowedPackages }

    /** The search bar shows every curated app that can take a query, not only the role defaults. */
    @Suppress("UNUSED_PARAMETER")
    fun initialSearchPackages(available: Collection<String>, suggested: Set<String>): Set<String> =
        available.toSet()
}
