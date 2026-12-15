package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shared slot layout's placement, as the dock, the search apps bar and the Grid home use it. */
class SlotPlacementTest {
    private fun at(index: Int, count: Int, columns: Int, rows: Int, left: Boolean, scroll: Boolean = true) =
        SlotPlacement.place(index, count, columns, rows, left, scroll)

    @Test fun oneRowStartsInTheThumbCornerInBothHands() {
        // 4 items in a 4-wide row: right-handed the first is at the right end, left-handed at the left end.
        assertEquals(listOf(3, 2, 1, 0), (0..3).map { at(it, 4, 4, 1, left = false).column })
        assertEquals(listOf(0, 1, 2, 3), (0..3).map { at(it, 4, 4, 1, left = true).column })
        assertTrue((0..3).all { at(it, 4, 4, 1, false).row == 0 && !at(it, 4, 4, 1, false).scrolls })
    }

    @Test fun aSingleItemSitsAtTheThumbSideOfItsRow() {
        assertEquals(0, at(0, 1, 1, 1, left = false).column)
        assertEquals(0, at(0, 1, 1, 1, left = true).column)
    }

    @Test fun multipleRowsFillTheBottomRowFirstFromTheThumbCorner() {
        // 2 per row, 2 rows, 4 items. Right-handed: bottom row (row 0) "2 1", top row "4 3".
        val right = (0..3).map { at(it, 4, 2, 2, false) }
        assertEquals(listOf(0, 0, 1, 1), right.map { it.row })
        assertEquals(listOf(1, 0, 1, 0), right.map { it.column })
        // Left-handed is the mirror.
        val left = (0..3).map { at(it, 4, 2, 2, true) }
        assertEquals(listOf(0, 0, 1, 1), left.map { it.row })
        assertEquals(listOf(0, 1, 0, 1), left.map { it.column })
    }

    @Test fun everyFullGridMatchesTheHomeGridCells() {
        for (columns in 1..6) for (rows in 1..3) for (count in 0..columns * rows) for (left in listOf(false, true)) for (i in 0 until count) {
            val cell = HomeGrid.cellOf(i, columns, left)
            val pos = at(i, count, columns, rows, left)
            assertEquals(cell.row, pos.row)
            assertEquals(cell.column, pos.column)
            assertEquals(columns, pos.rowColumns)
            assertFalse(pos.scrolls)
        }
    }

    @Test fun aPartFilledTopRowKeepsItsColumns() {
        // 3 items, 2 per row: the third starts the top row above the thumb-side item.
        assertEquals(1, at(2, 3, 2, 3, left = false).column)
        assertEquals(1, at(2, 3, 2, 3, left = false).row)
        assertEquals(0, at(2, 3, 2, 3, left = true).column)
        assertEquals(2, at(0, 3, 2, 3, false).rowColumns)
    }

    @Test fun moreThanFitsMakesTheTopRowScrollAndTakeTheRest() {
        // 2 per row, 2 rows, 6 items: the bottom row holds 1-2, the top row the other four, in one scrolling row.
        val right = (0..5).map { at(it, 6, 2, 2, false) }
        assertEquals(listOf(0, 0, 1, 1, 1, 1), right.map { it.row })
        assertEquals(listOf(false, false, true, true, true, true), right.map { it.scrolls })
        assertEquals(listOf(4, 4, 4, 4), right.drop(2).map { it.rowColumns })
        // The first of the scrolling row is at the thumb end: right-handed the right end, left-handed the left end.
        assertEquals(listOf(3, 2, 1, 0), right.drop(2).map { it.column })
        val left = (0..5).map { at(it, 6, 2, 2, true) }
        assertEquals(listOf(0, 1, 2, 3), left.drop(2).map { it.column })
        // The rows below stay as wide as the grid.
        assertEquals(listOf(1, 0), right.take(2).map { it.column })
        assertEquals(2, right[0].rowColumns)
    }

    @Test fun aSingleRowThatOverflowsScrollsAllOfIt() {
        val pos = (0..6).map { at(it, 7, 4, 1, false) }
        assertTrue(pos.all { it.scrolls && it.row == 0 && it.rowColumns == 7 })
        assertEquals(listOf(6, 5, 4, 3, 2, 1, 0), pos.map { it.column })
    }

    @Test fun withoutScrollingTheGridJustGoesOnUpwards() {
        // The Grid home never scrolls its rows: an extra item (an outside drag) goes on at the next cell.
        val pos = at(8, 9, 4, 2, false, scroll = false)
        assertEquals(HomeGrid.cellOf(8, 4, false).row, pos.row)
        assertFalse(pos.scrolls)
        assertTrue(SlotPlacement.overflows(9, 4, 2))
        assertFalse(SlotPlacement.overflows(8, 4, 2))
    }

    @Test fun rowsUsedAreCappedByTheRowLimit() {
        assertEquals(1, SlotPlacement.usedRows(3, 4, 3))
        assertEquals(2, SlotPlacement.usedRows(5, 4, 3))
        assertEquals(2, SlotPlacement.usedRows(100, 4, 2))
        assertEquals(0, SlotPlacement.usedRows(0, 4, 2))
    }
}
