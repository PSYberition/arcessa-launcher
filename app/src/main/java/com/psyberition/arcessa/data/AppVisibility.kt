package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Per-app hiding and "exclude from history", as plain functions over [AppEntry.key] values.
 * Nothing here touches the platform, so it is unit tested.
 *
 * A hidden app is left out of the drawer, out of search (a typed query included), out of history
 * and out of the favorites dock. It stays in the hidden-apps list, where it can still be launched.
 * Hiding also drops that app's history and stops new entries, but it does not set the separate
 * exclude-from-history flag: unhiding records launches again unless that flag was turned on by itself.
 *
 * Keys are [AppEntry.key] (component and user). They survive an update, and a reinstall of the same
 * activity, so a hidden app stays hidden when it comes back. A key that matches nothing simply
 * shows no card.
 */
object AppVisibility {
    fun encode(keys: Set<String>): String = keys.map { it.trim() }.filter { it.isNotEmpty() }.sorted().joinToString("\n")

    fun decode(text: String?): Set<String> =
        text.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /** [items] whose key is not in [hidden], in the same order. */
    fun <T> visibleItems(items: List<T>, hidden: Set<String>, key: (T) -> String): List<T> =
        if (hidden.isEmpty()) items else items.filter { key(it) !in hidden }

    /** [items] whose key is in [hidden], in the same order. */
    fun <T> hiddenItems(items: List<T>, hidden: Set<String>, key: (T) -> String): List<T> =
        if (hidden.isEmpty()) emptyList() else items.filter { key(it) in hidden }

    /**
     * Packages whose every launcher activity is hidden. A package that still has a visible activity
     * is not included, so one hidden icon does not conceal a second one or that package's shortcuts.
     */
    fun fullyHiddenPackages(packageAndKey: List<Pair<String, String>>, hidden: Set<String>): Set<String> {
        if (hidden.isEmpty() || packageAndKey.isEmpty()) return emptySet()
        val hiddenPackages = HashSet<String>()
        val visiblePackages = HashSet<String>()
        for ((pkg, key) in packageAndKey) {
            if (key in hidden) hiddenPackages += pkg else visiblePackages += pkg
        }
        hiddenPackages.removeAll(visiblePackages)
        return hiddenPackages
    }

    /** [AppEntry.key] when [historyKey] is an app, otherwise null. */
    fun appKeyOf(historyKey: String): String? =
        if (historyKey.startsWith(ItemKeys.APP)) historyKey.removePrefix(ItemKeys.APP).takeIf { it.isNotEmpty() } else null

    /** Package of a shortcut history key (`shortcut:package/id#user`), otherwise null. */
    fun shortcutPackage(historyKey: String): String? {
        if (!historyKey.startsWith(ItemKeys.SHORTCUT)) return null
        val rest = historyKey.removePrefix(ItemKeys.SHORTCUT)
        val slash = rest.indexOf('/')
        return rest.take(slash).takeIf { slash > 0 }
    }

    /**
     * Whether a launch of [historyKey] may be stored and shown. Contacts are always recorded.
     * An app is left out while it is hidden and while the user has excluded it. The two sets are
     * independent: taking the app out of [hidden] does not take it out of [excluded].
     * A shortcut is left out only while its whole package is in [concealedPackages].
     */
    fun recordsHistory(
        historyKey: String,
        hidden: Set<String>,
        excluded: Set<String>,
        concealedPackages: Set<String> = emptySet(),
    ): Boolean {
        appKeyOf(historyKey)?.let { return it !in hidden && it !in excluded }
        shortcutPackage(historyKey)?.let { return it !in concealedPackages }
        return true
    }

    /** [keys] without hidden or excluded apps and without shortcuts of a fully hidden package. */
    fun historyKeys(
        keys: List<String>,
        hidden: Set<String>,
        excluded: Set<String>,
        concealedPackages: Set<String> = emptySet(),
    ): List<String> =
        if (hidden.isEmpty() && excluded.isEmpty() && concealedPackages.isEmpty()) keys
        else keys.filter { recordsHistory(it, hidden, excluded, concealedPackages) }

    /** Dock keys without hidden apps and without shortcuts of a fully hidden package. Excluded apps stay. */
    fun dockKeys(keys: List<String>, hidden: Set<String>, concealedPackages: Set<String> = emptySet()): List<String> {
        if (hidden.isEmpty() && concealedPackages.isEmpty()) return keys
        return keys.filter { key ->
            val appKey = appKeyOf(key)
            when {
                appKey != null -> appKey !in hidden
                else -> shortcutPackage(key)?.let { it !in concealedPackages } ?: true
            }
        }
    }

    /** [history] without [appLinkKey] (an app's history key) and, when [packageFullyHidden], its shortcuts. */
    fun purgeOnHide(
        history: List<String>,
        appLinkKey: String,
        packageName: String,
        packageFullyHidden: Boolean,
        links: LinkState,
    ): List<String> {
        val withoutApp = History.remove(history, appLinkKey, links)
        return if (packageFullyHidden) withoutShortcutsOf(withoutApp, packageName) else withoutApp
    }

    /** [history] without shortcut entries of [packageName]. */
    fun withoutShortcutsOf(history: List<String>, packageName: String): List<String> =
        history.filter { shortcutPackage(it) != packageName }

    /** False for a key dropped while history was still loading, so the saved list cannot bring it back. */
    fun keepsAfterPending(key: String, exact: Set<String>, shortcutPackages: Set<String>): Boolean {
        if (key in exact) return false
        val pkg = shortcutPackage(key) ?: return true
        return pkg !in shortcutPackages
    }
}

/** The persisted hidden apps and history exclusions, in the same preferences file as the other settings. */
class AppVisibilityStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("arcessa", Context.MODE_PRIVATE)

    private val _hidden = MutableStateFlow(AppVisibility.decode(prefs.getString(PREF_HIDDEN, null)))

    /** [AppEntry.key] values the user has hidden. */
    val hidden: StateFlow<Set<String>> = _hidden

    private val _excluded = MutableStateFlow(AppVisibility.decode(prefs.getString(PREF_EXCLUDED, null)))

    /** [AppEntry.key] values the user has excluded from history, independent of [hidden]. */
    val historyExcluded: StateFlow<Set<String>> = _excluded

    fun setHidden(appKey: String, hidden: Boolean) = update(_hidden, PREF_HIDDEN, appKey, hidden)

    /** Unhides every app (Hidden apps page > Unhide all). History exclusions are separate and stay. */
    fun clearHidden() {
        if (_hidden.value.isEmpty()) return
        _hidden.value = emptySet()
        prefs.edit().remove(PREF_HIDDEN).apply()
    }

    fun setHistoryExcluded(appKey: String, excluded: Boolean) = update(_excluded, PREF_EXCLUDED, appKey, excluded)

    private fun update(flow: MutableStateFlow<Set<String>>, pref: String, key: String, on: Boolean) {
        val next = if (on) flow.value + key else flow.value - key
        if (next == flow.value) return
        flow.value = next
        prefs.edit().putString(pref, AppVisibility.encode(next)).apply()
    }

    internal companion object {
        const val PREF_HIDDEN = "hidden_apps"
        const val PREF_EXCLUDED = "history_excluded_apps"
    }
}
