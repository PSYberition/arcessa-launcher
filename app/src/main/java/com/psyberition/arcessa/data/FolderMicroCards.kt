package com.psyberition.arcessa.data

/**
 * Where the micro cards of a folder card go (#154). A folder card is split into one micro card per app,
 * for at most [MAX] apps, and the micro cards follow [HandOrder] like every other grid:
 * - 1 app: one micro card filling the folder card.
 * - 2 apps: split side by side on a wide card (1-2 column cards with name tags) and stacked on a square
 *   tile (3+ columns, icon-only dock). The first app is on the thumb side, or at the bottom when stacked.
 * - 3 apps: 2 x 2 with the bottom row full (apps 1 and 2, app 1 in the thumb corner) and app 3 alone on the
 *   top row, spanning the full width like a lone card of a 2-column grid.
 * - 4 or more apps: 2 x 2 of the first 4, placed by [HandOrder].
 * - 0 apps: no micro cards; the folder card shows its empty state.
 *
 * Cells are on a grid of [Layout.columns] x [Layout.rows], rows counted from the top, columns from the left.
 */
object FolderMicroCards {
    const val MAX = HomeFolders.PREVIEW_COUNT

    /** A micro card: the app at [appIndex] in the folder's order, covering [columnSpan] x [rowSpan] cells from ([row], [column]). */
    data class Cell(
        val appIndex: Int,
        val row: Int,
        val column: Int,
        val rowSpan: Int = 1,
        val columnSpan: Int = 1,
    )

    data class Layout(val columns: Int, val rows: Int, val cells: List<Cell>)

    /** How many micro cards a folder of [appCount] apps shows. */
    fun shown(appCount: Int): Int = appCount.coerceIn(0, MAX)

    fun layout(appCount: Int, leftHanded: Boolean, wide: Boolean): Layout {
        val count = shown(appCount)
        val thumbRight = HandOrder.mirrored(leftHanded)
        return when (count) {
            0 -> Layout(1, 1, emptyList())
            1 -> Layout(1, 1, listOf(Cell(0, 0, 0)))
            2 -> if (wide) {
                Layout(2, 1, listOf(Cell(0, 0, if (thumbRight) 1 else 0), Cell(1, 0, if (thumbRight) 0 else 1)))
            } else {
                // One column fills bottom to top.
                Layout(1, 2, listOf(Cell(0, 1, 0), Cell(1, 0, 0)))
            }
            3 -> {
                val first = if (thumbRight) 1 else 0
                Layout(
                    2, 2,
                    listOf(
                        Cell(0, 1, first),
                        Cell(1, 1, 1 - first),
                        Cell(2, 0, 0, columnSpan = 2),
                    ),
                )
            }
            else -> Layout(
                2, 2,
                (0 until count).map { i ->
                    val slot = HandOrder.slotOf(i, count, 2, leftHanded)
                    Cell(i, slot / 2, slot % 2)
                },
            )
        }
    }

    /**
     * Whether [cell] of [layout] has another micro card right against its [side] (0 top, 1 bottom, 2 left,
     * 3 right), so the corners on that side are inner corners.
     */
    fun touches(layout: Layout, cell: Cell, side: Int): Boolean {
        val others = layout.cells.filter { it != cell }
        fun rowsOverlap(o: Cell) = o.row < cell.row + cell.rowSpan && cell.row < o.row + o.rowSpan
        fun columnsOverlap(o: Cell) = o.column < cell.column + cell.columnSpan && cell.column < o.column + o.columnSpan
        return when (side) {
            0 -> cell.row > 0 && others.any { columnsOverlap(it) && it.row + it.rowSpan == cell.row }
            1 -> cell.row + cell.rowSpan < layout.rows && others.any { columnsOverlap(it) && it.row == cell.row + cell.rowSpan }
            2 -> cell.column > 0 && others.any { rowsOverlap(it) && it.column + it.columnSpan == cell.column }
            else -> cell.column + cell.columnSpan < layout.columns && others.any { rowsOverlap(it) && it.column == cell.column + cell.columnSpan }
        }
    }
}
