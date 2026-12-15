package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockRowsTest {
    private val items = listOf(1, 2, 3, 4)

    @Test fun oneRowIsTheDefaultSoExistingDocksStayAsTheyAre() {
        assertEquals(1, DockRows.DEFAULT)
        // A single row is drawn exactly as the dock always was: HandOrder's single-row arrangement.
        assertEquals(listOf(HandOrder.arrange(items, leftHanded = false)), DockRows.rows(items, 4, 1, leftHanded = false))
        assertEquals(listOf(HandOrder.arrange(items, leftHanded = true)), DockRows.rows(items, 4, 1, leftHanded = true))
    }

    @Test fun rightHandedFillsTheBottomRowFirstFromTheThumbCorner() {
        // 2x2, right-handed: top row "4 3", bottom row "2 1".
        assertEquals(listOf(listOf(4, 3), listOf(2, 1)), DockRows.rows(items, 2, 2, leftHanded = false))
    }

    @Test fun leftHandedIsTheMirror() {
        // 2x2, left-handed: top row "3 4", bottom row "1 2".
        assertEquals(listOf(listOf(3, 4), listOf(1, 2)), DockRows.rows(items, 2, 2, leftHanded = true))
    }

    @Test fun aPartTopRowKeepsItsColumnsAndRowsOnlyAppearWhenNeeded() {
        // Three items on two-wide rows: the third starts the top row above the thumb-side item.
        assertEquals(listOf(listOf(3), listOf(2, 1)), DockRows.rows(listOf(1, 2, 3), 2, 3, leftHanded = false))
        assertEquals(listOf(listOf(3), listOf(1, 2)), DockRows.rows(listOf(1, 2, 3), 2, 3, leftHanded = true))
        // Few items take one row however many are allowed.
        assertEquals(1, DockRows.rows(listOf(1, 2), 4, 3, leftHanded = false).size)
        assertEquals(1, DockRows.usedRows(2, 4, 3))
        assertEquals(2, DockRows.usedRows(5, 4, 3))
        assertEquals(0, DockRows.usedRows(0, 4, 3))
    }

    @Test fun matchesTheSharedRuleForEveryFullGrid() {
        for (columns in 1..6) for (rows in 1..3) for (count in 0..columns * rows) for (left in listOf(false, true)) {
            val logical = (1..count).toList()
            assertEquals(HandOrder.rows(logical, columns, left), DockRows.rows(logical, columns, rows, left))
        }
    }

    @Test fun moreThanFitsGoesOnTheTopRow() {
        // 2 per row, 2 rows, 6 items: the bottom row holds 1-2, the top row the rest (it scrolls).
        assertEquals(listOf(listOf(6, 5, 4, 3), listOf(2, 1)), DockRows.rows((1..6).toList(), 2, 2, leftHanded = false))
        assertEquals(listOf(listOf(3, 4, 5, 6), listOf(1, 2)), DockRows.rows((1..6).toList(), 2, 2, leftHanded = true))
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
}
