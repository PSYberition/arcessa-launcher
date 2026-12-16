package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** How the dock's favorites are ordered. [Custom] is the user's own order and the default. */
enum class DockSort(val id: String, val label: String, val summary: String) {
    Custom("custom", "Custom", "Your own order. Drag a favorite to move it"),
    Recent("recent", "Recent", "Last opened first"),
    MostUsed("most_used", "Most used", "Opened most often first"),
    ;

    companion object {
        /** The mode saved as [id]; anything unknown (or nothing saved) is [Custom]. */
        fun fromId(id: String?): DockSort = entries.firstOrNull { it.id == id } ?: Custom
    }
}

/**
 * The ordering rules of the favorites dock, as plain functions over link keys (see [ItemKeys]).
 * Nothing here touches the platform, so it is unit tested.
 *
 * Keys given here are canonical (see [History.canonicalKey]). The saved manual order is never
 * changed by a sort mode: [sort] only computes a view of it.
 */
object DockOrder {
    /** Dragging a favorite to a new place only makes sense for the manual order. */
    fun canReorder(mode: DockSort): Boolean = mode == DockSort.Custom

    /**
     * [custom] (the manual order) arranged for [mode], first slot first.
     * - Custom: [custom] unchanged.
     * - Recent: by [recent] (most recent first); favorites never launched follow in manual order.
     * - Most used: by launch [counts], highest first; ties go to the more recent, then to manual order.
     */
    fun sort(custom: List<String>, mode: DockSort, recent: List<String>, counts: Map<String, Int>): List<String> {
        if (mode == DockSort.Custom) return custom
        val rank = HashMap<String, Int>()
        recent.forEachIndexed { i, key -> rank.putIfAbsent(key, i) }
        val unranked = Int.MAX_VALUE
        val comparator: Comparator<IndexedValue<String>> = when (mode) {
            DockSort.MostUsed -> compareBy<IndexedValue<String>>(
                { -(counts[it.value] ?: 0) },
                { rank[it.value] ?: unranked },
                { it.index },
            )
            else -> compareBy({ rank[it.value] ?: unranked }, { it.index })
        }
        return custom.withIndex().sortedWith(comparator).map { it.value }
    }

    /**
     * Whether the dock draws its list right to left. The first slot is the one nearest the thumb, so a
     * right-handed layout (thumb on the right) puts it at the right edge and a left-handed one at the
     * left. This holds for every mode, Custom included: the saved Custom order is logical (first slot
     * first) and only the drawing is mirrored. The dock is one row, so this is the shared rule in
     * [HandOrder] applied to a single row.
     */
    @Suppress("UNUSED_PARAMETER")
    fun mirrored(mode: DockSort, leftHanded: Boolean): Boolean = HandOrder.mirrored(leftHanded)

    /** [logical] (first slot first) in the order it is drawn, left to right. */
    fun <T> visual(logical: List<T>, mode: DockSort, leftHanded: Boolean): List<T> =
        HandOrder.arrange(logical, leftHanded)

    /**
     * The logical order (first slot first) behind [visual] (left to right, as drawn or as handed back
     * after a drag). Mirroring twice gives the original, so this is [visual] again.
     */
    fun <T> logical(visual: List<T>, mode: DockSort, leftHanded: Boolean): List<T> =
        HandOrder.logical(visual, leftHanded)

    /**
     * Whether a drag that couldn't reorder should say the dock is sorted. Only the sorted modes say so;
     * in Custom a drag with a single favorite (nothing to move) just does nothing.
     */
    fun dragBlockedBySort(mode: DockSort): Boolean = !canReorder(mode)

    /**
     * One-time change of saved Custom orders to logical order. Before, Custom was always saved and drawn
     * left to right, so a right-handed user's saved order is reversed once to keep the dock looking the
     * same now that right-handed Custom is drawn from the right. Left-handed orders already match.
     * Only the [capacity] favorites the dock showed are reversed; any beyond that stay behind them, so the
     * same favorites are visible after the change as before.
     */
    fun migrateCustomOrder(saved: List<String>, leftHanded: Boolean, capacity: Int = saved.size): List<String> =
        if (leftHanded) saved else saved.take(capacity).asReversed() + saved.drop(capacity)
}

/**
 * How often each item was launched, kept on the device only (never sent anywhere). Plain functions
 * over canonical link keys; the history list itself only keeps order, so "Most used" needs this.
 */
object LaunchCounts {
    /** The table keeps this many items; the least used fall off first. */
    const val MAX_ENTRIES = 300

    private const val MAX_COUNT = 1_000_000

    /** [counts] with one more launch of [key] (as its canonical key). Past [max] items, the least used go. */
    fun record(counts: Map<String, Int>, key: String, links: LinkState, max: Int = MAX_ENTRIES): Map<String, Int> {
        val canonical = History.canonicalKey(key, links)
        val next = LinkedHashMap<String, Int>(counts.size + 1)
        // The recorded key moves to the end, so among equal counts the longest-unused go first.
        for ((k, v) in counts) if (k != canonical) next[k] = v
        next[canonical] = ((counts[canonical] ?: 0) + 1).coerceAtMost(MAX_COUNT)
        if (next.size <= max) return next
        val drop = next.entries.withIndex()
            .filter { it.value.key != canonical }
            .sortedWith(compareBy({ it.value.value }, { it.index }))
            .take(next.size - max)
            .map { it.value.key }
            .toSet()
        return next.filterKeys { it !in drop }
    }

    /** [counts] without [key] or anything that counts as it now. */
    fun remove(counts: Map<String, Int>, key: String, links: LinkState): Map<String, Int> {
        val canonical = History.canonicalKey(key, links)
        return counts.filterKeys { History.canonicalKey(it, links) != canonical }
    }

    /** [counts] without the shortcut entries of [packageName] (see [AppVisibility.shortcutPackage]). */
    fun removeShortcutsOf(counts: Map<String, Int>, packageName: String): Map<String, Int> =
        counts.filterKeys { AppVisibility.shortcutPackage(it) != packageName }

    /** The counts with every key as its canonical key (links may have changed since); merged ones add up. */
    fun merged(counts: Map<String, Int>, links: LinkState): Map<String, Int> {
        val out = HashMap<String, Int>()
        for ((key, n) in counts) out.merge(History.canonicalKey(key, links), n) { a, b -> (a + b).coerceAtMost(MAX_COUNT) }
        return out
    }

    fun encode(counts: Map<String, Int>): String = counts.entries.joinToString("\n") { "${it.key}\t${it.value}" }

    fun decode(text: String?, max: Int = MAX_ENTRIES): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        for (line in text.orEmpty().split('\n')) {
            val tab = line.lastIndexOf('\t')
            if (tab <= 0) continue
            val n = line.substring(tab + 1).trim().toIntOrNull()?.takeIf { it > 0 } ?: continue
            out[line.substring(0, tab)] = n.coerceAtMost(MAX_COUNT)
            if (out.size >= max) break
        }
        return out
    }
}

/** The persisted launch counts. Small, so it is read straight away, like the favorites. */
class LaunchCountsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("arcessa", Context.MODE_PRIVATE)
    private val _counts = MutableStateFlow(LaunchCounts.decode(prefs.getString(PREF_COUNTS, null)))

    val counts: StateFlow<Map<String, Int>> = _counts

    fun record(key: String, links: LinkState) = change { LaunchCounts.record(it, key, links) }

    fun remove(key: String, links: LinkState) = change { LaunchCounts.remove(it, key, links) }

    /** Forgets the counts of [packageName]'s shortcuts, when the package becomes fully hidden. */
    fun removeShortcutsOf(packageName: String) = change { LaunchCounts.removeShortcutsOf(it, packageName) }

    /** Forgets every count, like clearing the history. */
    fun clear() {
        _counts.value = emptyMap()
        prefs.edit().remove(PREF_COUNTS).apply()
    }

    private fun change(transform: (Map<String, Int>) -> Map<String, Int>) {
        _counts.update(transform)
        prefs.edit().putString(PREF_COUNTS, LaunchCounts.encode(_counts.value)).apply()
    }

    private companion object {
        const val PREF_COUNTS = "launch_counts"
    }
}
