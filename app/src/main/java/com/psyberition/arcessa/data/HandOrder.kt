package com.psyberition.arcessa.data

/**
 * The one handedness rule for every ordered list or grid in the app (the dock in every Dock order,
 * history, search results, a free-arranged home grid): order fills from the bottom row up, starting
 * in the thumb corner.
 * - Right-handed (thumb on the right), 2x2: top row "4 3", bottom row "2 1" (1 = bottom-right).
 * - Left-handed (thumb on the left), 2x2: top row "3 4", bottom row "1 2" (1 = bottom-left).
 * A single row (the dock) is the bottom row: item 1 is far right for right-handed, far left for left-handed.
 * A dock with more rows ([DockRows]) is a grid like any other: the bottom row fills first.
 *
 * Positions are slots counted the way a layout draws them: left to right, top to bottom, row by row.
 * Screens hand their items over in logical order (first = 1) and draw [arrange] instead.
 */
object HandOrder {
    /** Whether each row is drawn right to left: true for right-handed users. */
    fun mirrored(leftHanded: Boolean): Boolean = !leftHanded

    /**
     * The drawing slot of logical item [index] (0 = first) in a grid of [columns] columns holding
     * [count] items. The last row of slots is the bottom row and is filled first; a partly filled top
     * row keeps each item in its column. With one column the order is simply bottom to top.
     */
    fun slotOf(index: Int, count: Int, columns: Int, leftHanded: Boolean): Int {
        require(columns >= 1) { "columns must be at least 1" }
        val rows = (count + columns - 1) / columns
        val rowFromBottom = index / columns
        val row = rows - 1 - rowFromBottom
        val inRow = index % columns
        val column = if (mirrored(leftHanded)) columns - 1 - inRow else inRow
        return row * columns + column
    }

    /** The logical item (0 = first) drawn in drawing [slot]; the inverse of [slotOf]. */
    fun indexAt(slot: Int, count: Int, columns: Int, leftHanded: Boolean): Int {
        require(columns >= 1) { "columns must be at least 1" }
        val rows = (count + columns - 1) / columns
        val row = slot / columns
        val column = slot % columns
        val inRow = if (mirrored(leftHanded)) columns - 1 - column else column
        return (rows - 1 - row) * columns + inRow
    }

    /**
     * How many columns (1 or more) the cell drawn at [position] (0 = leftmost) of a picker row of [columns] cells
     * stands for. A size picker fills like the grids do, from the thumb corner: right-handed the rightmost cell is
     * 1 column and the count grows to the left; left-handed it grows to the right.
     */
    fun columnsAt(position: Int, columns: Int, leftHanded: Boolean): Int =
        indexAt(position, columns, columns, leftHanded) + 1

    /**
     * [logical] (first item first) in drawing order, left to right. Only for a single row (a dock or
     * a one-row list); grids use [rows].
     */
    fun <T> arrange(logical: List<T>, leftHanded: Boolean): List<T> =
        if (mirrored(leftHanded)) logical.asReversed() else logical

    /**
     * [logical] split into rows as drawn, top row first, each row left to right. A partial top row
     * holds the last items, each in the column the rule gives it.
     */
    fun <T> rows(logical: List<T>, columns: Int, leftHanded: Boolean): List<List<T>> {
        val count = logical.size
        if (count == 0) return emptyList()
        val rowCount = (count + columns - 1) / columns
        val out = ArrayList<List<T>>(rowCount)
        for (row in 0 until rowCount) {
            val cells = ArrayList<T>(columns)
            for (column in 0 until columns) {
                val index = indexAt(row * columns + column, count, columns, leftHanded)
                if (index in 0 until count) cells += logical[index]
            }
            out += cells
        }
        return out
    }

    /** [arranged] (drawing order of one row, left to right) back in logical order. */
    fun <T> logical(arranged: List<T>, leftHanded: Boolean): List<T> = arrange(arranged, leftHanded)

    /**
     * Whether a rare, destructive control on a row (the contact card's unlink X) sits on the physical
     * left, away from the thumb: true for right-handed users (thumb on the right). The common action
     * and its icon then lead from the thumb side. Physical sides, so right-to-left layouts keep them.
     */
    fun destructiveOnLeft(leftHanded: Boolean): Boolean = mirrored(leftHanded)
}
