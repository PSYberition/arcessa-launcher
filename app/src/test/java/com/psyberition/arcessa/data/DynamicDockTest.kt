package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicDockTest {
    @Test
    fun aFewFavoritesShareOneRow() {
        assertEquals(DockGrid(3, 1, 3, 1), DockGrid.dynamic(3, fit = 5))
        assertEquals(DockGrid(5, 1, 5, 1), DockGrid.dynamic(5, fit = 5))
        assertEquals(DockGrid(1, 1, 1, 1), DockGrid.dynamic(1, fit = 5))
    }

    @Test
    fun moreThanFitSplitEvenlyOverAsFewRowsAsHoldThem() {
        // 7 with 5 a row: two rows of 4, not 5 + 2.
        assertEquals(DockGrid(4, 2, 8, 2), DockGrid.dynamic(7, fit = 5))
        assertEquals(DockGrid(5, 2, 10, 2), DockGrid.dynamic(10, fit = 5))
        assertEquals(DockGrid(4, 3, 12, 3), DockGrid.dynamic(11, fit = 5))
    }

    @Test
    fun anEmptyDockUsesNoRows() {
        assertEquals(0, DockGrid.dynamic(0, fit = 5).usedRows)
    }
}
