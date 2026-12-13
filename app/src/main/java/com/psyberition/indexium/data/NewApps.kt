package com.psyberition.indexium.data

/**
 * "Add new apps to history": which launchable apps count as newly installed, as plain functions
 * over package ids ("package#user"), so it is unit tested.
 *
 * Indexium remembers the packages it has seen with a launcher activity. A package that turns up
 * later and was not seen before is a new install. An update or reinstall of an app that is already
 * installed keeps the package in the seen set, so it is not new; an app that was uninstalled is
 * forgotten, so installing it again counts as new.
 */
object NewApps {
    /** Package id of [entry]: its package and user, so a work-profile copy is its own app. */
    fun packageId(entry: AppEntry): String = entry.componentName.packageName + "#" + entry.user.hashCode()

    fun encode(ids: Set<String>): String = ids.sorted().joinToString("\n")

    fun decode(text: String?): Set<String> =
        text.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    /**
     * The package ids that are new: in [current] but not in [seen], sorted. [seen] is null on the
     * very first check (fresh install of Indexium, or the first start after this feature arrived),
     * and then nothing is new: everything installed at that point is only remembered.
     */
    fun newPackageIds(seen: Set<String>?, current: Set<String>): List<String> =
        if (seen == null) emptyList() else (current - seen).sorted()

    /**
     * The seen set after looking at [current]: the packages installed now. An empty [current] is
     * treated as "not loaded yet" and keeps [seen] as it was.
     */
    fun nextSeen(seen: Set<String>?, current: Set<String>): Set<String> =
        if (current.isEmpty()) seen.orEmpty() else current
}
