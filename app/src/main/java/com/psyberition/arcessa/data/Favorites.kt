package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * The rules of the favorites dock, as plain functions over a list of link keys (see [ItemKeys]) in
 * logical dock order, first slot first. Nothing here touches the platform, so it is unit tested.
 */
object Favorites {
    private const val MIN_CAPACITY = 3
    private const val MAX_CAPACITY = 6

    /**
     * How many favorites fit the dock on a screen [widthDp] wide: each takes its icon plus some
     * padding and a gap, inside the grid's side margins. Roughly 5 or 6 on a phone, fewer with large icons.
     */
    fun capacity(
        widthDp: Float,
        iconDp: Float,
        sideMarginDp: Float = 12f,
        gapDp: Float = 6f,
        itemPaddingDp: Float = 8f,
    ): Int {
        val perItem = iconDp + itemPaddingDp * 2 + gapDp
        return ((widthDp - sideMarginDp * 2 + gapDp) / perItem).toInt().coerceIn(MIN_CAPACITY, MAX_CAPACITY)
    }

    /**
     * [favorites] (the dock's slots, slot 0 first; [HomeLayout.EMPTY] is an empty slot) with each key as its
     * canonical key (links may have changed since) and no duplicates: a later copy leaves its slot empty, so nothing moves.
     */
    fun normalize(favorites: List<String>, links: LinkState): List<String> =
        HomeLayout.normalize(listOf(favorites), links).first()

    /** [favorites] with [key] in the first truly empty slot, or after the last one; unchanged if it is already there. */
    fun add(favorites: List<String>, key: String, links: LinkState): List<String> =
        DockSlots.add(favorites, key, links)

    /** [favorites] without [key] or anything that counts as it now: its slot is left empty and nothing else moves. */
    fun remove(favorites: List<String>, key: String, links: LinkState): List<String> =
        DockSlots.remove(favorites, key, links)

    /** [favorites] with the positions of [a] and [b] exchanged; unchanged if either is missing. */
    fun swap(favorites: List<String>, a: String, b: String): List<String> {
        val i = favorites.indexOf(a)
        val j = favorites.indexOf(b)
        if (i < 0 || j < 0) return favorites
        return favorites.toMutableList().also { it[i] = b; it[j] = a }
    }

    /**
     * [current] with the favorites in [ordered] arranged in that order, within the places they already
     * hold. Favorites not in [ordered] (for example hidden apps, or ones that don't fit the dock) keep
     * their places, so a drag of the visible dock never disturbs them.
     */
    fun applyOrder(current: List<String>, ordered: List<String>): List<String> {
        val moving = ordered.filter { it in current }.distinct()
        val places = current.indices.filter { current[it] in moving }
        val next = current.toMutableList()
        places.forEachIndexed { i, place -> next[place] = moving[i] }
        return next
    }

    /** Saved one per line; an empty slot is [HomeLayout.EMPTY_LINE], like on the home pages. */
    fun encode(favorites: List<String>): String =
        favorites.joinToString("\n") { if (it == HomeLayout.EMPTY) HomeLayout.EMPTY_LINE else it }

    fun decode(text: String?): List<String> {
        val seen = HashSet<String>()
        return text.orEmpty().split('\n')
            .map { if (it == HomeLayout.EMPTY_LINE) HomeLayout.EMPTY else it }
            .filter { it == HomeLayout.EMPTY || (it.isNotBlank() && seen.add(it)) }
            .let(HomeLayout::trimSlots)
    }
}

/** The persisted favorites, in dock order. Small, so it is read straight away. */
class FavoritesStore(context: Context, private val capacity: () -> Int = { Int.MAX_VALUE }) {
    private val prefs = context.applicationContext.getSharedPreferences("arcessa", Context.MODE_PRIVATE)
    // Nothing saved yet (a new install): there is nothing to turn into slots, and what gets saved from now on already is.
    private val hadFavorites = prefs.contains(PREF_FAVORITES)
    private val _entries = MutableStateFlow(loadMigrated())

    init {
        if (!hadFavorites && !prefs.getBoolean(PREF_SLOTS_MIGRATED, false)) {
            prefs.edit().putBoolean(PREF_SLOTS_MIGRATED, true).apply()
        }
    }

    /** Whether the favorites are saved as slots (free placement) already; see [DockSlots.fromPacked]. */
    val slotsMigrated: Boolean get() = prefs.getBoolean(PREF_SLOTS_MIGRATED, false)

    /** Saves the dock as slots once: [transform] turns today's packed order into the same-looking slots. */
    fun migrateSlots(transform: (List<String>) -> List<String>) {
        if (slotsMigrated) return
        change(transform)
        prefs.edit().putBoolean(PREF_SLOTS_MIGRATED, true).apply()
    }

    /**
     * The saved order, in logical order (first slot first). Once, orders saved when Custom was always
     * drawn left to right are turned into logical order (see [DockOrder.migrateCustomOrder]); the flag
     * [PREF_LOGICAL_ORDER] records that it happened.
     */
    private fun loadMigrated(): List<String> {
        val saved = Favorites.decode(prefs.getString(PREF_FAVORITES, null))
        if (prefs.getBoolean(PREF_LOGICAL_ORDER, false)) return saved
        val leftHanded = prefs.getBoolean(PREF_LEFT_HANDED, false)
        val migrated = DockOrder.migrateCustomOrder(saved, leftHanded, capacity())
        val edit = prefs.edit().putBoolean(PREF_LOGICAL_ORDER, true)
        if (migrated != saved) edit.putString(PREF_FAVORITES, Favorites.encode(migrated))
        edit.apply()
        return migrated
    }

    /** Stored keys in dock order. Turn them into cards with [com.psyberition.arcessa.ui.Directory.favorites]. */
    val entries: StateFlow<List<String>> = _entries

    fun change(transform: (List<String>) -> List<String>) {
        _entries.update(transform)
        // apply() updates memory at once and writes the file on its own thread.
        prefs.edit().putString(PREF_FAVORITES, Favorites.encode(_entries.value)).apply()
    }

    private companion object {
        const val PREF_FAVORITES = "favorites"
        const val PREF_LOGICAL_ORDER = "favorites_logical_order"
        const val PREF_SLOTS_MIGRATED = "favorites_slots_migrated"
        const val PREF_LEFT_HANDED = "left_handed"
    }
}
