package com.psyberition.arcessa.data

/**
 * The dock's rows (Settings > Dock > Rows). One row is the default and what every dock
 * had before, so an existing dock looks the same after the update. More rows stack upwards from the
 * search bar and fill by the shared [HandOrder] rule: the bottom row first, starting in the thumb
 * corner, then the row above. A row only appears once the rows below it are full.
 */
object DockRows {
    /** Where the chosen rows are saved, in the launcher's main preferences. */
    const val PREF = "dock_rows"

    /** Whether the rows are on Auto (as many as the screen allows, shown as the favorites fill them). Off when never set. */
    const val PREF_AUTO = "dock_rows_auto"

    /** The rows of a dock nobody changed. */
    const val DEFAULT = 1

    /** The most rows a dock may ever have; small or short screens allow fewer (see [maxRows]). */
    const val MAX = 3

    /** Below this screen height (dp) the dock keeps to one row (landscape phones, very short windows). */
    const val TWO_ROWS_MIN_HEIGHT_DP = 560f

    /** Below this screen height (dp) the dock keeps to two rows (small phones). */
    const val THREE_ROWS_MIN_HEIGHT_DP = 720f

    /** The share of the screen height a full dock may take at most, so it never takes over the screen. */
    const val MAX_SCREEN_SHARE = 0.3f

    /**
     * How many rows the dock may have on a screen [screenHeightDp] tall with rows [rowHeightDp] tall:
     * 1 on short screens, 2 on small phones, [MAX] otherwise, and never so many that the rows take more
     * than [MAX_SCREEN_SHARE] of the screen. Always at least 1.
     */
    fun maxRows(screenHeightDp: Float, rowHeightDp: Float): Int {
        val byHeight = when {
            screenHeightDp < TWO_ROWS_MIN_HEIGHT_DP -> 1
            screenHeightDp < THREE_ROWS_MIN_HEIGHT_DP -> 2
            else -> MAX
        }
        val byShare = if (rowHeightDp <= 0f) MAX else (screenHeightDp * MAX_SCREEN_SHARE / rowHeightDp).toInt()
        return minOf(byHeight, byShare).coerceIn(1, MAX)
    }

    /** The chosen [rows] within 1 and [max] (what the screen allows right now). */
    fun clamp(rows: Int, max: Int): Int = rows.coerceIn(1, max.coerceIn(1, MAX))

    /** The rows the dock has: the screen's most ([max]) on Auto, otherwise the chosen [chosen] within [max]. */
    fun effective(chosen: Int, auto: Boolean, max: Int): Int = if (auto) max.coerceIn(1, MAX) else clamp(chosen, max)

    /** The step up ([up]) or down from [rows], within 1 and [max]. */
    fun step(rows: Int, up: Boolean, max: Int): Int = clamp(if (up) rows + 1 else rows - 1, max)

    /**
     * The columns a dock row counts as: a fixed grid size ([chosen], already capped for the screen) is its
     * own value, even when more fit; only Auto ([chosen] null) is what fits one row ([fit]).
     */
    fun columns(chosen: Int?, fit: Int): Int = chosen ?: fit

    /** How many favorites a dock of [rows] rows holds with [perRow] in each. */
    fun capacity(perRow: Int, rows: Int): Int = perRow.coerceAtLeast(1) * rows.coerceAtLeast(1)

    /** How many rows [count] items take with [perRow] in each row and at most [maxRows] rows. */
    fun usedRows(count: Int, perRow: Int, maxRows: Int): Int {
        if (count <= 0) return 0
        val per = perRow.coerceAtLeast(1)
        return ((count + per - 1) / per).coerceIn(1, maxRows.coerceAtLeast(1))
    }

    /**
     * The logical index (first favorite first) of the favorite next to logical [index] on screen in
     * [direction], on a dock grid [columns] wide holding [count] favorites, or null at an edge. The one
     * lookup behind the screen reader's Move actions and the long-press menu's Move actions, so neither
     * wraps around a row edge to the far end of another row. [HomeGrid] places dock slots the same way.
     */
    fun neighbor(index: Int, direction: HomeGrid.Direction, columns: Int, count: Int, leftHanded: Boolean): Int? =
        HomeGrid.neighbor(index, direction, columns, count, leftHanded)

    /** The four Move directions with their menu and screen reader labels, in a stable order. */
    val moveDirections: List<Pair<HomeGrid.Direction, String>> = listOf(
        HomeGrid.Direction.Left to "Move left",
        HomeGrid.Direction.Right to "Move right",
        HomeGrid.Direction.Up to "Move up",
        HomeGrid.Direction.Down to "Move down",
    )
}
