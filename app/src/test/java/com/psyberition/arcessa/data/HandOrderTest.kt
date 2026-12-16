package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

class HandOrderTest {
    private val four = listOf(1, 2, 3, 4)

    @Test fun rightHandedGridFillsBottomRowFromTheRight() {
        // Top row "4 3", bottom row "2 1".
        assertEquals(listOf(listOf(4, 3), listOf(2, 1)), HandOrder.rows(four, columns = 2, leftHanded = false))
    }

    @Test fun leftHandedGridFillsBottomRowFromTheLeft() {
        // Top row "3 4", bottom row "1 2".
        assertEquals(listOf(listOf(3, 4), listOf(1, 2)), HandOrder.rows(four, columns = 2, leftHanded = true))
    }

    @Test fun aPartialTopRowKeepsEachItemInItsColumn() {
        val three = listOf(1, 2, 3)
        // Right-handed: 3 sits above 1, in the right column.
        assertEquals(listOf(listOf(3), listOf(2, 1)), HandOrder.rows(three, columns = 2, leftHanded = false))
        // Left-handed: 3 sits above 1, in the left column.
        assertEquals(listOf(listOf(3), listOf(1, 2)), HandOrder.rows(three, columns = 2, leftHanded = true))
    }

    @Test fun rankOneIsOnTheBottomRowByTheThumbInTallerGrids() {
        val six = listOf(1, 2, 3, 4, 5, 6)
        assertEquals(listOf(listOf(6, 5), listOf(4, 3), listOf(2, 1)), HandOrder.rows(six, columns = 2, leftHanded = false))
        assertEquals(listOf(listOf(5, 6), listOf(3, 4), listOf(1, 2)), HandOrder.rows(six, columns = 2, leftHanded = true))
        assertEquals(listOf(listOf(1)), HandOrder.rows(listOf(1), columns = 2, leftHanded = false))
        assertEquals(emptyList<List<Int>>(), HandOrder.rows(emptyList<Int>(), columns = 2, leftHanded = true))
    }

    @Test fun aSingleRowPutsItemOneAtTheThumbEnd() {
        assertEquals(listOf(4, 3, 2, 1), HandOrder.arrange(four, leftHanded = false))
        assertEquals(four, HandOrder.arrange(four, leftHanded = true))
        assertEquals(listOf(listOf(4, 3, 2, 1)), HandOrder.rows(four, columns = 4, leftHanded = false))
        assertEquals(listOf(four), HandOrder.rows(four, columns = 4, leftHanded = true))
    }

    @Test fun slotAndIndexAreInverses() {
        for (columns in 1..3) {
            for (count in 0..9) {
                for (left in listOf(false, true)) {
                    val rows = (count + columns - 1) / columns
                    for (i in 0 until count) {
                        val slot = HandOrder.slotOf(i, count, columns, left)
                        assertEquals(i, HandOrder.indexAt(slot, count, columns, left))
                        // Never leaves the grid.
                        assert(slot in 0 until rows * columns)
                    }
                }
            }
        }
    }

    @Test fun oneColumnRunsBottomToTop() {
        assertEquals(listOf(listOf(3), listOf(2), listOf(1)), HandOrder.rows(listOf(1, 2, 3), columns = 1, leftHanded = false))
        assertEquals(listOf(listOf(3), listOf(2), listOf(1)), HandOrder.rows(listOf(1, 2, 3), columns = 1, leftHanded = true))
    }

    @Test fun theDockFollowsTheSharedRuleInEveryMode() {
        val logical = listOf("a", "b", "c")
        for (mode in DockSort.entries) {
            assertEquals(HandOrder.arrange(logical, false), DockOrder.visual(logical, mode, leftHanded = false))
            assertEquals(HandOrder.arrange(logical, true), DockOrder.visual(logical, mode, leftHanded = true))
        }
    }

    @Test fun destructiveControlsSitOnTheSideAwayFromTheThumb() {
        // Right-handed (thumb on the right): the unlink X goes on the left.
        assertEquals(true, HandOrder.destructiveOnLeft(leftHanded = false))
        // Left-handed (thumb on the left): the unlink X goes on the right.
        assertEquals(false, HandOrder.destructiveOnLeft(leftHanded = true))
    }
}
