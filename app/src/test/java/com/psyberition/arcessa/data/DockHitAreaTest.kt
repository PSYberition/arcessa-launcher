package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * #77: after the dock rows go to 2 (or more) and back to Auto, Auto is the most rows the screen allows,
 * so a dock with one favorite still has rows above the filled one. Those rows hold empty slots, which are
 * laid out but invisible at rest; the dock's grid must be only as tall as the rows drawn.
 */
class DockHitAreaTest {
    private val none = LinkState()

    @Test fun autoRowsAreTheScreensMostNotOne() {
        assertEquals(2, DockRows.effective(chosen = 1, auto = true, max = 2))
        assertEquals(3, DockRows.effective(chosen = 1, auto = true, max = 3))
        assertEquals(1, DockRows.effective(chosen = 1, auto = false, max = 3))
    }

    @Test fun oneFavoriteOnAutoRowsTakesOneRowButKeepsTheSlotsOfEveryRow() {
        for (rows in 2..3) {
            val grid = DockGrid.of(content = 1, fixedColumns = null, perRow = 4, rows = rows)
            // Several rows: the columns are what fits a row, so the lone favorite is one small slot.
            assertEquals(4, grid.columns)
            assertEquals(rows * 4, grid.slotCount)
            // At rest only the filled row is drawn, so the grid is one row tall (#77).
            assertEquals(1, grid.usedRows)
        }
    }

    @Test fun oneRowOnAutoDrawsTheLoneFavoriteAcrossTheRow() {
        val grid = DockGrid.of(content = 1, fixedColumns = null, perRow = 4, rows = 1)
        assertEquals(1, grid.columns)
        assertEquals(1, grid.slotCount)
        assertEquals(1, grid.usedRows)
    }

    @Test fun twoRowsThenBackToAutoKeepsTheFavoriteInTheThumbSlot() {
        // Auto (1 row) -> 2 rows -> Auto rows: the resize keeps slot 0, the thumb corner of the bottom row.
        val stored = listOf("app:a")
        val twoRows = DockSlots.resize(stored, oldColumns = 4, newColumns = 4, newRows = 2, links = none)
        val back = DockSlots.resize(twoRows, oldColumns = 4, newColumns = 4, newRows = 2, links = none)
        assertEquals(listOf("app:a"), back.take(1))
        assertTrue(back.drop(1).all { it == DockSlots.EMPTY })
        assertEquals(1, DockSlots.drawn(back.map { it.takeIf { k -> k != DockSlots.EMPTY } }).size)
    }

    @Test fun dynamicHasOnlyTheSlotsOfItsFavoritesSoNoEmptyRows() {
        // Dynamic packs the favorites: the slots are exactly the favorites, so there are no empty slots and no
        // empty rows above the drawn ones, whatever the dock's row setting. Its used rows are every row it has.
        for (n in 1..12) {
            val grid = DockGrid.dynamic(content = n, fit = 5)
            assertEquals(n, grid.slotCount)
            assertEquals((n + 4) / 5, grid.rows)
            assertEquals(grid.rows, grid.usedRows)
            assertEquals(grid.rows, SlotPlacement.dynamicRows(n, 5))
            assertEquals(n, DockGrid.dynamicRowSizes(n, 5).sum())
        }
    }

    @Test fun dynamicStoredGapsAreNotDrawn() {
        // Gaps left in the stored slots (from the fixed grid) are dropped before a Dynamic dock draws them,
        // so one favorite after gaps is still one slot in one row.
        val stored = listOf<String?>("app:a", null, null, null, null)
        val dynamic = DockSlots.drawn(stored).filterNotNull()
        assertEquals(1, dynamic.size)
        val grid = DockGrid.dynamic(dynamic.size, fit = 4)
        assertEquals(1, grid.slotCount)
        assertEquals(1, grid.usedRows)
    }

    @Test fun dynamicAtRestIsAsTallAsItsDrawnRows() {
        // The dock passes heightRows = usedRows at rest, in Dynamic too; that is every Dynamic row.
        assertEquals(2, DockGrid.dynamic(7, fit = 5).usedRows)
        assertEquals(1, DockGrid.dynamic(1, fit = 5).usedRows)
    }
}
