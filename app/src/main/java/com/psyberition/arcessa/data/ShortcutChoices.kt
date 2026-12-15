package com.psyberition.arcessa.data

/**
 * Which app shortcuts the user switched off, on top of the global App shortcuts switch
 * ([SearchRepository] keeps that one as the old boolean `search_shortcuts`, so a downgrade still sees it).
 * Everything is on unless listed here, so an app or shortcut that appears later starts on.
 *
 * Off means hidden, never deleted: links, favorites and home items that point at an off shortcut stay
 * where they are and show again when it is turned back on.
 *
 * Keys carry the package and the user, because ids are only unique within an app and user:
 * an app is `package#user`, a shortcut is its link key `shortcut:package/id#user`.
 */
data class ShortcutChoices(
    val offApps: Set<String> = emptySet(),
    val offShortcuts: Set<String> = emptySet(),
) {
    fun isAppOn(appKey: String): Boolean = appKey !in offApps

    /** The shortcut's own switch, ignoring its app and the global switch. */
    fun isShortcutOn(shortcutKey: String): Boolean = shortcutKey !in offShortcuts

    /** Whether the shortcut shows: its own switch and its app's switch are both on. */
    fun isVisible(shortcutKey: String): Boolean {
        if (shortcutKey in offShortcuts) return false
        val app = appKeyOf(shortcutKey) ?: return true
        return app !in offApps
    }

    /**
     * (apps off, shortcuts off) among [shortcutKeys], the shortcuts that exist now: apps that publish something and
     * are off, and single shortcuts that are off while their app is on. Choices for what is gone are not counted.
     */
    fun offCounts(shortcutKeys: Collection<String>): Pair<Int, Int> {
        val apps = shortcutKeys.mapNotNullTo(HashSet()) { appKeyOf(it) }
        val appsOff = apps.count { it in offApps }
        val shortcutsOff = shortcutKeys.count { key -> key in offShortcuts && appKeyOf(key)?.let { it !in offApps } != false }
        return appsOff to shortcutsOff
    }

    fun withApp(appKey: String, on: Boolean): ShortcutChoices =
        copy(offApps = if (on) offApps - appKey else offApps + appKey)

    fun withShortcut(shortcutKey: String, on: Boolean): ShortcutChoices =
        copy(offShortcuts = if (on) offShortcuts - shortcutKey else offShortcuts + shortcutKey)

    /**
     * Forgets the choices of uninstalled apps. A shortcut that is gone but whose app is still installed
     * keeps its off choice (so it stays off if the app publishes it again) until the app is uninstalled.
     * [installedAppKeys] are `package#user` keys of the installed apps; only choices of [mainUser] are
     * dropped, because the apps of a paused work profile or a locked Private Space vanish from the list
     * without being gone. Nothing is dropped while [installedAppKeys] is empty (the app list is not loaded).
     */
    fun pruned(installedAppKeys: Set<String>, mainUser: String): ShortcutChoices {
        if (installedAppKeys.isEmpty()) return this
        fun gone(appKey: String) = appKey.substringAfterLast('#', "") == mainUser && appKey !in installedAppKeys
        return copy(
            offApps = offApps.filterNotTo(HashSet()) { gone(it) },
            offShortcuts = offShortcuts.filterNotTo(HashSet()) { key -> appKeyOf(key)?.let { gone(it) } ?: false },
        )
    }

    /** One line per choice, `a:package#user` for an app and `s:shortcut key` for a shortcut (keys never hold a line break). */
    fun encode(): String =
        (offApps.sorted().filter { '\n' !in it }.map { "a:$it" } + offShortcuts.sorted().filter { '\n' !in it }.map { "s:$it" })
            .joinToString("\n")

    companion object {
        /** The new preference that holds [encode]. The old `search_shortcuts` stays the global switch. */
        const val PREF = "shortcut_choices"

        /** Missing or empty data means everything on; lines it does not understand are skipped. */
        fun decode(text: String?): ShortcutChoices {
            if (text.isNullOrBlank()) return ShortcutChoices()
            val apps = HashSet<String>()
            val shortcuts = HashSet<String>()
            for (line in text.split('\n')) {
                when {
                    line.startsWith("a:") && line.length > 2 -> apps += line.substring(2)
                    line.startsWith("s:") && line.length > 2 -> shortcuts += line.substring(2)
                }
            }
            return ShortcutChoices(apps, shortcuts)
        }

        fun appKey(packageName: String, userId: Int): String = "${packageName}#${userId}"

        /** The `package#user` key of the app that owns [shortcutKey], or null if it is not a shortcut key. */
        fun appKeyOf(shortcutKey: String): String? {
            val pkg = AppVisibility.shortcutPackage(shortcutKey) ?: return null
            val user = shortcutKey.substringAfterLast('#', "").takeIf { it.isNotEmpty() } ?: return null
            return "${pkg}#${user}"
        }

        /** [items] that show: none while the global switch is off, otherwise those whose shortcut and app are on. */
        fun <T> visible(items: List<T>, globalOn: Boolean, choices: ShortcutChoices, key: (T) -> String): List<T> =
            if (!globalOn) emptyList() else items.filter { choices.isVisible(key(it)) }

        /** The Settings row's second line: Off, On, On with what is off, or the missing default launcher. */
        fun summary(globalOn: Boolean, hasAccess: Boolean, appsOff: Int, shortcutsOff: Int): String {
            if (!globalOn) return "Off"
            if (!hasAccess) return "Needs default launcher"
            val parts = buildList {
                if (appsOff > 0) add(if (appsOff == 1) "1 app" else "${appsOff} apps")
                if (shortcutsOff > 0) add(if (shortcutsOff == 1) "1 shortcut" else "${shortcutsOff} shortcuts")
            }
            return if (parts.isEmpty()) "On" else "On, ${parts.joinToString(", ")} off"
        }

        /** [items] grouped by app: apps sorted by name, shortcuts within an app by label (both case-insensitive). */
        fun <T> groupByApp(items: List<T>, appKey: (T) -> String, appLabel: (T) -> String, label: (T) -> String): List<ShortcutGroup<T>> =
            items.groupBy(appKey).map { (key, list) ->
                ShortcutGroup(key, appLabel(list.first()), list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, label)))
            }.sortedWith(compareBy<ShortcutGroup<T>, String>(String.CASE_INSENSITIVE_ORDER) { it.appLabel }.thenBy { it.appKey })

        /** Why a row of the Shortcuts page can't be changed right now, or null when it can. [appOff] only matters for shortcut rows. */
        fun disabledReason(globalOn: Boolean, appOff: Boolean): String? = when {
            !globalOn -> "App shortcuts are off"
            appOff -> "The app is off"
            else -> null
        }
    }
}

/** The shortcuts of one app, for the Shortcuts page. */
class ShortcutGroup<T>(val appKey: String, val appLabel: String, val items: List<T>)
