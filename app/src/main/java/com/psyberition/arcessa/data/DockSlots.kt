package com.psyberition.arcessa.data

/**
 * The dock as slots, the same free placement as a Grid home page. The stored favorites are one page of
 * [HomeLayout] ([HomeLayout.EMPTY] is an empty slot), slot 0 in the thumb corner (see [HandOrder]), so every
 * rule here is the Home rule applied to a single page: removing leaves the slot empty, a drop onto an
 * occupied slot swaps, only truly empty slots are room, and a hidden or unloaded favorite keeps its slot.
 */
object DockSlots {
    const val EMPTY = HomeLayout.EMPTY

    /** The filled slots of [stored], in slot order. */
    fun keys(stored: List<String>): List<String> = stored.filter { it != EMPTY }

    /** The slot [key] (or what it counts as) is in, or null. */
    fun indexOf(stored: List<String>, key: String, links: LinkState): Int? {
        val canonical = HomeLayout.canonicalKey(key, links)
        return Favorites.normalize(stored, links).indexOf(canonical).takeIf { it >= 0 }
    }

    /** [stored] with [key] in the first truly empty slot (or after the last one); unchanged if it is in the dock already. */
    fun add(stored: List<String>, key: String, links: LinkState): List<String> =
        HomeLayout.add(listOf(stored), key, links).first()

    /** [stored] without [key]: its slot is left empty and nothing else moves. */
    fun remove(stored: List<String>, key: String, links: LinkState): List<String> =
        HomeLayout.remove(listOf(stored), key, links).first.first()

    /** [stored] with slots [from] and [to] swapped (either may be empty); nothing else moves. */
    fun swap(stored: List<String>, from: Int, to: Int): List<String> =
        HomeLayout.swapSlots(listOf(stored), 0, from, to).first()

    /**
     * [stored] with the slots as on screen after a drag or a Move action: [slots] is every slot of the grid
     * (slot 0 first, null = empty), see [HomeLayout.applySlots]. A displaced hidden or unloaded favorite goes to the next
     * truly empty slot of the [capacity] on screen; only when there is none does it stay past the grid.
     */
    fun apply(stored: List<String>, slots: List<String?>, links: LinkState, capacity: Int = slots.size): List<String> {
        val out = HomeLayout.applySlots(listOf(stored), slots, links, page = 0, capacity = capacity)
        // A dock has one page: what would spill onto another page stays behind the last slot instead.
        return HomeLayout.trimSlots(out.first()) + out.drop(1).flatten().filter { it != EMPTY }
    }

    /**
     * [stored] for a dock that went from [oldColumns] columns to [newColumns] columns x [newRows] rows, by the
     * Home resize rule ([HomeLayout.resize]): each favorite keeps its row and its distance from the thumb's side
     * when that cell still exists, and only what no longer fits moves to the next truly free visible slot.
     * With none, it stays in the overflow behind the grid (the scrolling top row, see [SlotPlacement]).
     * Applies at once; nothing is dropped.
     */
    fun resize(stored: List<String>, oldColumns: Int, newColumns: Int, newRows: Int, links: LinkState): List<String> {
        val capacity = newColumns.coerceAtLeast(1) * newRows.coerceAtLeast(1)
        val out = HomeLayout.resize(listOf(stored), oldColumns, newColumns, capacity, links)
        return HomeLayout.trimSlots(out.first()) + out.drop(1).flatten().filter { it != EMPTY }
    }

    /**
     * The dock's stored slots after a drag or a Move action (#113). [slots] is every slot on screen (slot 0 first,
     * null = empty). A packed screen list (Dynamic, which draws no empty slots) is written back only into the
     * stored slots that hold a favorite on screen, in order, so gaps and hidden or unloaded favorites keep their
     * slots; otherwise [apply] puts the slots as on screen.
     */
    fun applyReorder(stored: List<String>, slots: List<String?>, links: LinkState, capacity: Int = slots.size): List<String> {
        val normalized = Favorites.normalize(stored, links)
        if (slots.any { it == null }) return apply(normalized, slots, links, capacity)
        val wanted = slots.filterNotNull().map { HomeLayout.canonicalKey(it, links) }.distinct()
        val onScreen = wanted.toSet()
        val places = normalized.indices.filter { normalized[it] != EMPTY && normalized[it] in onScreen }
        // Something on screen isn't stored (not a reorder of this dock): fall back to the plain rule.
        if (places.size != wanted.size) return apply(normalized, slots, links, capacity)
        val next = normalized.toMutableList()
        places.forEachIndexed { i, place -> next[place] = wanted[i] }
        return HomeLayout.trimSlots(next)
    }

    /** How many of the first [capacity] slots hold something (a hidden or unloaded favorite counts: it is there). */
    fun usedCount(stored: List<String>, links: LinkState, capacity: Int): Int =
        HomeLayout.usedCounts(listOf(stored), links, capacity).first()

    /** Whether one of the first [capacity] slots is truly empty. */
    fun hasRoom(stored: List<String>, links: LinkState, capacity: Int): Boolean =
        usedCount(stored, links, capacity) < capacity

    /**
     * Today's packed order as slots that look the same: what the dock shows ([shown]) fills slots 0, 1, 2...
     * as it was drawn, and what it doesn't show (hidden apps, items that can't be found) follows it.
     * Run once; see [HomeLayout.packedToSlots].
     */
    fun fromPacked(stored: List<String>, links: LinkState, shown: (String) -> Boolean): List<String> =
        HomeLayout.packedToSlots(listOf(Favorites.normalize(stored, links)), shown).first()

    /**
     * The slots the dock draws: every slot up to the last one that holds something, empty slots included
     * (empty slots after it are implied). Never capped: slots past columns x rows are the scrolling
     * overflow row, so a favorite displaced there by a resize stays reachable.
     */
    fun <T : Any> drawn(slots: List<T?>): List<T?> = content(slots)

    /**
     * What a drag in Dynamic mode saves: the slots in their new order with the empty ones dropped, so only a
     * packed order is stored and no gap shows up when Dynamic is turned off again.
     */
    fun <T : Any> packed(slots: List<T?>): List<T?> = slots.filterNotNull()

    /** The slots up to the last one that holds something: what the dock draws (empty slots after it are implied). */
    fun <T : Any> content(slots: List<T?>): List<T?> = slots.take(slots.indexOfLast { it != null } + 1)
}

/**
 * The geometry of the dock for [content] slots (up to the last filled one) on a grid of [rows] rows:
 * how many [columns] a row has, how many [slotCount] slots exist (every slot of the grid is a place to
 * drop, drawn only while dragging), and how many [usedRows] are drawn at rest (a row above the last
 * filled one only appears while an item is dragged, so a dock looks as before until arranged).
 *
 * - Several rows, or a chosen grid size: columns are the chosen size (or what fits for Auto), and the
 *   grid is columns x rows. More slots than that make the top row one row that scrolls sideways
 *   ([SlotPlacement], scrollOverflow), exactly as before.
 * - One row on Auto: as many columns as the dock has slots, so a dock looks as it always did; it
 *   widens when a favorite is added and narrows when the last one goes. Choose a grid size to arrange
 *   it freely.
 */
data class DockGrid(val columns: Int, val rows: Int, val slotCount: Int, val usedRows: Int) {
    companion object {
        fun of(content: Int, fixedColumns: Int?, perRow: Int, rows: Int): DockGrid {
            val r = rows.coerceAtLeast(1)
            if (r == 1 && fixedColumns == null) {
                val n = content.coerceAtLeast(1)
                return DockGrid(n, 1, n, if (content > 0) 1 else 0)
            }
            val columns = (if (r > 1) perRow else fixedColumns ?: perRow).coerceAtLeast(1)
            return DockGrid(columns, r, maxOf(content, columns * r), SlotPlacement.usedRows(content, columns, r))
        }

        /**
         * Dock > Grid size > Dynamic (#74): the fixed grid is ignored and the cards share the dock's width.
         * [content] favorites are packed (no empty slots: [slotCount] is [content]) into as few rows as hold
         * them at [fit] a row. Each row is sized on its own and fills the full width (see [dynamicRowSizes]):
         * every row but the top one holds [fit], and the top row holds the rest, stretched across the width
         * (7 with 5 fitting: 5 below and 2 above, each half the width). [columns] is the widest row's count.
         */
        fun dynamic(content: Int, fit: Int): DockGrid {
            val n = content.coerceAtLeast(0)
            val perRow = fit.coerceAtLeast(1)
            val rows = if (n == 0) 1 else (n + perRow - 1) / perRow
            val columns = minOf(n, perRow).coerceAtLeast(1)
            return DockGrid(columns, rows, n, if (n > 0) rows else 0)
        }

        /**
         * How many cards each row of a Dynamic dock of [content] favorites holds, bottom row first. Rows fill
         * from the bottom up ([HandOrder]), so the bottom rows are full ([fit] each) and only the top row,
         * the last to fill, can be partial.
         */
        fun dynamicRowSizes(content: Int, fit: Int): List<Int> {
            val n = content.coerceAtLeast(0)
            val perRow = fit.coerceAtLeast(1)
            if (n == 0) return emptyList()
            return List((n + perRow - 1) / perRow) { row -> minOf(perRow, n - row * perRow) }
        }

        /**
         * The rows the dock takes at most (#91): while a drag is on it shows every row of its grid, empty ones
         * too, so the Home grid above keeps clear of [rows], the grid's rows. A Dynamic dock has no empty rows,
         * so its most is what it draws ([usedRows]).
         */
        fun fullRows(dynamic: Boolean, rows: Int, usedRows: Int): Int = if (dynamic) usedRows else rows

        /**
         * The slot count a Dynamic dock's rows are sized by (#87): while a drag is on ([busy], from pickup until
         * the drop has settled) the count [atRest] it had before pickup, otherwise the [shown] slots.
         */
        fun dynamicSizingCount(shown: Int, atRest: Int, busy: Boolean): Int = if (busy) atRest else shown

        /**
         * The room Home keeps for the dock (#91): while a drag is on, the value [held] from before pickup, whatever
         * the dock does meanwhile, so Home never resizes mid-drag; otherwise the [live] one.
         */
        fun <T> heldWhileDragging(live: T, held: T?, dragging: Boolean): T = if (dragging && held != null) held else live
    }
}
