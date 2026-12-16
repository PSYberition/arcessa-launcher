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
         * Dock > Grid size > Dynamic (#74): the fixed grid is ignored and the cards share the dock's width
         * evenly. [content] favorites take as few rows as hold them at [fit] a row, and those rows split them
         * evenly (7 with 5 fitting: two rows of 4), so the cards are as wide as they can be.
         */
        fun dynamic(content: Int, fit: Int): DockGrid {
            val n = content.coerceAtLeast(0)
            val perRow = fit.coerceAtLeast(1)
            if (n <= perRow) {
                val c = n.coerceAtLeast(1)
                return DockGrid(c, 1, c, if (n > 0) 1 else 0)
            }
            val rows = (n + perRow - 1) / perRow
            val columns = (n + rows - 1) / rows
            return DockGrid(columns, rows, columns * rows, rows)
        }
    }
}
