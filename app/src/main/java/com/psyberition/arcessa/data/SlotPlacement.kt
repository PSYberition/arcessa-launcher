package com.psyberition.arcessa.data

/**
 * Where each item of a slot grid sits, for every screen that draws one (the Grid home, the dock and
 * the search apps bar). Placement always goes through [HandOrder]: the bottom row first, starting in
 * the thumb corner. Logical index 0 is the first item.
 */
object SlotPlacement {
    /**
     * Where an item sits: [row] counts from the bottom (0), [column] from the left, in a row of
     * [rowColumns] columns. [scrolls] is true for the one row that holds more than fits and scrolls sideways.
     */
    data class Pos(val row: Int, val column: Int, val rowColumns: Int, val scrolls: Boolean)

    /**
     * The place of logical item [index] of [count] in a grid [columns] wide and [maxRows] rows tall. With
     * [scrollOverflow], more items than fit make the top row a single scrolling row that takes all the
     * rest (the rows below stay full); without it the grid just goes on upwards (the Grid home).
     */
    fun place(index: Int, count: Int, columns: Int, maxRows: Int, leftHanded: Boolean, scrollOverflow: Boolean): Pos {
        val cols = columns.coerceAtLeast(1)
        val max = maxRows.coerceAtLeast(1)
        if (scrollOverflow && count > cols * max) {
            val below = cols * (max - 1)
            if (index >= below) {
                val n = count - below
                return Pos(max - 1, HandOrder.slotOf(index - below, n, n, leftHanded), n, scrolls = true)
            }
        }
        val cell = HomeGrid.cellOf(index, cols, leftHanded)
        return Pos(cell.row, cell.column, cols, scrolls = false)
    }

    /**
     * The place of logical item [index] of [count] in a Dynamic dock (#74), where each row is sized on its own:
     * [rowCapacity] items fill each row from the bottom up ([HandOrder]), and a row's [Pos.rowColumns] is how
     * many items that row holds, so its cards are spread across the full width by that count.
     */
    fun placeDynamic(index: Int, count: Int, rowCapacity: Int, leftHanded: Boolean): Pos {
        val cap = rowCapacity.coerceAtLeast(1)
        val row = index / cap
        val start = row * cap
        val inRowCount = minOf(cap, count - start).coerceAtLeast(1)
        val column = HandOrder.slotOf(index - start, inRowCount, inRowCount, leftHanded)
        return Pos(row, column, inRowCount, scrolls = false)
    }

    /** The rows a Dynamic dock of [count] items takes at [rowCapacity] a row. */
    fun dynamicRows(count: Int, rowCapacity: Int): Int =
        if (count <= 0) 0 else (count + rowCapacity.coerceAtLeast(1) - 1) / rowCapacity.coerceAtLeast(1)

    /** Whether [count] items need a scrolling row in a grid [columns] x [maxRows]. */
    fun overflows(count: Int, columns: Int, maxRows: Int): Boolean =
        count > columns.coerceAtLeast(1) * maxRows.coerceAtLeast(1)

    /** The rows [count] items take in a grid [columns] x [maxRows] (the scrolling row counts as one). */
    fun usedRows(count: Int, columns: Int, maxRows: Int): Int = DockRows.usedRows(count, columns, maxRows)
}

/**
 * The horizontal sizing of a slot grid's cells, in pixels (or any one unit): the same arithmetic for
 * every screen. [Span.left] is the cell's left edge and [Span.width] its width.
 */
object SlotMetrics {
    data class Span(val left: Float, val width: Float)

    /** [columns] equal cells across [width], [side] in from each edge and [gap] between them (home tiles, colored dock cards). */
    fun equal(column: Int, columns: Int, width: Float, side: Float, gap: Float): Span {
        val n = columns.coerceAtLeast(1)
        val cell = ((width - side * 2 - gap * (n - 1)) / n).coerceAtLeast(0f)
        return Span(side + column * (cell + gap), cell)
    }

    /**
     * Cells [item] wide spread edge to edge over [columns] positions, [side] in from each edge (the icon-only
     * dock, so its outer icons sit where the outer icons of the card grids sit). A single position leans
     * to the thumb's side.
     */
    fun spread(column: Int, columns: Int, width: Float, side: Float, item: Float, leftHanded: Boolean): Span {
        val n = columns.coerceAtLeast(1)
        if (n == 1) return Span(if (leftHanded) side else width - side - item, item)
        val gap = (width - side * 2 - item * n) / (n - 1)
        return Span(side + column * (item + gap), item)
    }

    /** Cells [cell] wide with [gap] between, [side] in from the start: a row wider than the screen, which scrolls. */
    fun fixed(column: Int, cell: Float, gap: Float, side: Float): Span = Span(side + column * (cell + gap), cell)

    /** The width of a row of [columns] cells of [cell] with [gap] between and [side] on each end. */
    fun fixedWidth(columns: Int, cell: Float, gap: Float, side: Float): Float =
        side * 2 + columns * cell + (columns - 1).coerceAtLeast(0) * gap

    /**
     * The gap of a scrolling icon row that puts exactly [capacity] icons edge to edge across [viewport]
     * (never less than [minGap]), so scrolling shows more of the same rhythm.
     */
    fun overflowGap(capacity: Int, viewport: Float, side: Float, item: Float, minGap: Float): Float =
        if (capacity > 1) ((viewport - side * 2 - item * capacity) / (capacity - 1)).coerceAtLeast(minGap) else minGap

    /**
     * The icon drawn in a Grid home cell [cell] wide for a requested [iconDp] (normal or large): [iconDp],
     * shrunk only when it would not fit the cell with [padding] kept on each side. The name tag sits under
     * the icon across the whole cell, so it needs no width of its own. Large icons therefore stay larger
     * than normal ones whenever the cell has room for them.
     */
    fun homeIcon(iconDp: Float, cell: Float, padding: Float): Float =
        minOf(iconDp, (cell - padding * 2f).coerceAtLeast(0f))

    /**
     * An icon drawn at [baseDp] normally, scaled the way "Large icons" scales the grid icon from
     * [normalDp] to [largeDp] (the Shortcuts page's app and shortcut icons).
     */
    fun largeScaled(baseDp: Float, large: Boolean, normalDp: Float, largeDp: Float): Float =
        if (large && normalDp > 0f) baseDp * largeDp / normalDp else baseDp

    /** The card width of a scrolling colored row that fits exactly [capacity] cards across [viewport]. */
    fun overflowCardWidth(capacity: Int, viewport: Float, margin: Float, gap: Float): Float {
        val n = capacity.coerceAtLeast(1)
        return (viewport - margin * 2 - gap * (n - 1)) / n
    }
}
