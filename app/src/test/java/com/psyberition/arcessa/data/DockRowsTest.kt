package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DockRowsTest {
    private val items = listOf(1, 2, 3, 4)

    /** [logical] as the dock draws it, top row first and each row left to right, from [SlotPlacement] alone. */
    private fun <T> drawnRows(logical: List<T>, perRow: Int, maxRows: Int, leftHanded: Boolean): List<List<T>> {
        val pos = logical.indices.map { SlotPlacement.place(it, logical.size, perRow, maxRows, leftHanded, scrollOverflow = true) }
        return logical.indices.groupBy { pos[it].row }.toSortedMap(compareByDescending { it })
            .values.map { row -> row.sortedBy { pos[it].column }.map { logical[it] } }
    }

    @Test fun oneRowIsTheDefaultSoExistingDocksStayAsTheyAre() {
        assertEquals(1, DockRows.DEFAULT)
        // A single row is drawn exactly as the dock always was: HandOrder's single-row arrangement.
        assertEquals(listOf(HandOrder.arrange(items, leftHanded = false)), drawnRows(items, 4, 1, leftHanded = false))
        assertEquals(listOf(HandOrder.arrange(items, leftHanded = true)), drawnRows(items, 4, 1, leftHanded = true))
    }

    @Test fun rightHandedFillsTheBottomRowFirstFromTheThumbCorner() {
        // 2x2, right-handed: top row "4 3", bottom row "2 1".
        assertEquals(listOf(listOf(4, 3), listOf(2, 1)), drawnRows(items, 2, 2, leftHanded = false))
    }

    @Test fun leftHandedIsTheMirror() {
        // 2x2, left-handed: top row "3 4", bottom row "1 2".
        assertEquals(listOf(listOf(3, 4), listOf(1, 2)), drawnRows(items, 2, 2, leftHanded = true))
    }

    @Test fun aPartTopRowKeepsItsColumnsAndRowsOnlyAppearWhenNeeded() {
        // Three items on two-wide rows: the third starts the top row above the thumb-side item.
        assertEquals(listOf(listOf(3), listOf(2, 1)), drawnRows(listOf(1, 2, 3), 2, 3, leftHanded = false))
        assertEquals(listOf(listOf(3), listOf(1, 2)), drawnRows(listOf(1, 2, 3), 2, 3, leftHanded = true))
        // Few items take one row however many are allowed.
        assertEquals(1, drawnRows(listOf(1, 2), 4, 3, leftHanded = false).size)
        assertEquals(1, DockRows.usedRows(2, 4, 3))
        assertEquals(2, DockRows.usedRows(5, 4, 3))
        assertEquals(0, DockRows.usedRows(0, 4, 3))
    }

    @Test fun matchesTheSharedRuleForEveryFullGrid() {
        for (columns in 1..6) for (rows in 1..3) for (count in 0..columns * rows) for (left in listOf(false, true)) {
            val logical = (1..count).toList()
            assertEquals(HandOrder.rows(logical, columns, left), drawnRows(logical, columns, rows, left))
        }
    }

    @Test fun moreThanFitsGoesOnTheTopRow() {
        // 2 per row, 2 rows, 6 items: the bottom row holds 1-2, the top row the rest (it scrolls).
        assertEquals(listOf(listOf(6, 5, 4, 3), listOf(2, 1)), drawnRows((1..6).toList(), 2, 2, leftHanded = false))
        assertEquals(listOf(listOf(3, 4, 5, 6), listOf(1, 2)), drawnRows((1..6).toList(), 2, 2, leftHanded = true))
        assertEquals(DockRows.MAX - 1, DockRows.usedRows(100, 4, DockRows.MAX - 1))
    }

    @Test fun rowsAreCappedByScreenHeight() {
        // Landscape or a very short window: one row only.
        assertEquals(1, DockRows.maxRows(400f, 64f))
        // A small phone (360x640): two rows.
        assertEquals(2, DockRows.maxRows(640f, 64f))
        // A typical phone: three rows.
        assertEquals(3, DockRows.maxRows(850f, 64f))
        // Tall rows (large icons with name tags) are held to a share of the screen.
        assertEquals(2, DockRows.maxRows(800f, 100f))
        // Never more than MAX, never fewer than one.
        assertEquals(DockRows.MAX, DockRows.maxRows(3000f, 10f))
        assertEquals(1, DockRows.maxRows(900f, 2000f))
        for (h in 300..2000 step 50) for (row in listOf(48f, 64f, 80f, 96f)) {
            val max = DockRows.maxRows(h.toFloat(), row)
            assertTrue(max in 1..DockRows.MAX)
            assertTrue(max == 1 || max * row <= h * DockRows.MAX_SCREEN_SHARE)
        }
    }

    @Test fun choicesAreClampedToWhatTheScreenAllows() {
        assertEquals(2, DockRows.clamp(3, max = 2))
        assertEquals(1, DockRows.clamp(0, max = 3))
        assertEquals(3, DockRows.clamp(5, max = 9))
        assertEquals(2, DockRows.step(1, up = true, max = 3))
        assertEquals(2, DockRows.step(2, up = true, max = 2))
        assertEquals(1, DockRows.step(1, up = false, max = 3))
        assertEquals(12, DockRows.capacity(perRow = 6, rows = 2))
        assertEquals(6, DockRows.capacity(perRow = 6, rows = 1))
    }
    /** The favorite (1 = first) drawn in drawing row [row] (0 = top), [column] from the left. */
    private fun shownAt(row: Int, column: Int, columns: Int, count: Int, leftHanded: Boolean) =
        drawnRows((1..count).toList(), columns, 2, leftHanded)[row][column]

    @Test fun rightHandedRowEdgeMovesDoNotWrapToTheNextRow() {
        // Right-handed, 4 per row, 8 favorites: top row (left to right) 8 7 6 5, bottom row 4 3 2 1.
        val columns = 4
        val count = 8
        val bottomLeft = shownAt(1, 0, columns, count, leftHanded = false)
        val topRight = shownAt(0, 3, columns, count, leftHanded = false)
        assertEquals(4, bottomLeft)
        assertEquals(5, topRight)
        // Move left at the left edge of the bottom row has nowhere to go; it doesn't swap with the top-right one.
        assertNull(DockRows.neighbor(bottomLeft - 1, HomeGrid.Direction.Left, columns, count, leftHanded = false))
        // Move right at the right edge of the top row has nowhere to go either.
        val topRightIndex = topRight - 1
        assertNull(DockRows.neighbor(topRightIndex, HomeGrid.Direction.Right, columns, count, leftHanded = false))
        // Inside a row, left and right go to the neighbour on screen.
        val bottomSecondFromLeft = shownAt(1, 1, columns, count, leftHanded = false) - 1
        assertEquals(bottomLeft - 1, DockRows.neighbor(bottomSecondFromLeft, HomeGrid.Direction.Left, columns, count, leftHanded = false))
        // Up from the bottom-left one goes straight up, to the top-left one (8).
        assertEquals(7, DockRows.neighbor(bottomLeft - 1, HomeGrid.Direction.Up, columns, count, leftHanded = false))
    }

    @Test fun leftHandedRowEdgeMovesDoNotWrapToTheNextRow() {
        // Left-handed, 4 per row, 8 favorites: top row (left to right) 5 6 7 8, bottom row 1 2 3 4.
        val columns = 4
        val count = 8
        val bottomRight = shownAt(1, 3, columns, count, leftHanded = true)
        val topLeft = shownAt(0, 0, columns, count, leftHanded = true)
        assertEquals(4, bottomRight)
        assertEquals(5, topLeft)
        assertNull(DockRows.neighbor(bottomRight - 1, HomeGrid.Direction.Right, columns, count, leftHanded = true))
        assertNull(DockRows.neighbor(topLeft - 1, HomeGrid.Direction.Left, columns, count, leftHanded = true))
        // Inside the bottom row, Move left goes to the one on its left (3).
        val bottomSecondFromRight = shownAt(1, 2, columns, count, leftHanded = true) - 1
        assertEquals(shownAt(1, 1, columns, count, leftHanded = true) - 1, DockRows.neighbor(bottomSecondFromRight, HomeGrid.Direction.Left, columns, count, leftHanded = true))
        // Up from the bottom-right one goes to the top-right one (8).
        assertEquals(7, DockRows.neighbor(bottomRight - 1, HomeGrid.Direction.Up, columns, count, leftHanded = true))
    }

    @Test fun singleRowMovesStepToTheNeighbourOnScreenInBothHands() {
        for (left in listOf(false, true)) {
            val count = 5
            for (i in 0 until count) {
                val cell = HomeGrid.cellOf(i, count, left)
                val l = DockRows.neighbor(i, HomeGrid.Direction.Left, count, count, left)
                val r = DockRows.neighbor(i, HomeGrid.Direction.Right, count, count, left)
                if (l != null) assertEquals(cell.column - 1, HomeGrid.cellOf(l, count, left).column)
                if (r != null) assertEquals(cell.column + 1, HomeGrid.cellOf(r, count, left).column)
                assertNull(DockRows.neighbor(i, HomeGrid.Direction.Up, count, count, left))
                assertNull(DockRows.neighbor(i, HomeGrid.Direction.Down, count, count, left))
            }
        }
    }
}
