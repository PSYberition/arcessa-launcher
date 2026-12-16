package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #91: Home keeps clear of every dock row, the empty ones the dock shows while a drag is on included. */
class HomeAboveDockTest {
    @Test fun aFixedDockTakesItsGridRowsWhileDragging() {
        // Two rows chosen, one favorite: one row drawn at rest, two while dragging.
        val grid = DockGrid.of(content = 1, fixedColumns = null, perRow = 4, rows = 2)
        assertEquals(1, grid.usedRows)
        assertEquals(2, DockGrid.fullRows(dynamic = false, rows = grid.rows, usedRows = grid.usedRows))
    }

    @Test fun autoRowsTakeTheScreensMostWhileDragging() {
        val rows = DockRows.effective(chosen = 1, auto = true, max = 3)
        val grid = DockGrid.of(content = 5, fixedColumns = null, perRow = 4, rows = rows)
        assertEquals(2, grid.usedRows)
        assertEquals(3, DockGrid.fullRows(dynamic = false, rows = grid.rows, usedRows = grid.usedRows))
    }

    @Test fun aDynamicDockHasNoEmptyRowsSoItsMostIsWhatItDraws() {
        val grid = DockGrid.dynamic(content = 7, fit = 5)
        assertEquals(grid.usedRows, DockGrid.fullRows(dynamic = true, rows = grid.rows, usedRows = grid.usedRows))
        assertEquals(2, DockGrid.fullRows(dynamic = true, rows = grid.rows, usedRows = grid.usedRows))
    }

    @Test fun homeRowsFitTheHeightAboveTheDocksFullArea() {
        // 600 dp above the search area; a one-row dock drawn at 68 dp, two rows while dragging (68 + 6 + 68).
        val aboveDock = 600f
        val restRows = HomeGrid.rows(aboveDock - 68f, 100f)
        val fullRows = HomeGrid.rows(aboveDock - 142f, 100f)
        assertEquals(5, restRows)
        assertEquals(4, fullRows)
    }
}
