package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The screen reader's non-drag reorder path (#22), kept after the Move entries left the long-press menus (#48). */
class ScreenMovesTest {
    // A 3x3 Grid home page of 9 slots. [index] is the logical slot: right-handed, the bottom row
    // (left to right) is 3 2 1, the middle row 6 5 4 and the top row 9 8 7.
    private val columns = 3
    private val count = 9

    @Test
    fun middleSlotOffersAllFourDirections() {
        val right = ScreenMoves.forSlot(4, columns, count, leftHanded = false).associate { it.label to it.target }
        assertEquals(setOf("Move left", "Move right", "Move up", "Move down"), right.keys)
        // Right-handed, logical 4 is the middle cell; 5 is on its left, 3 on its right.
        assertEquals(5, right["Move left"])
        assertEquals(3, right["Move right"])
        assertEquals(7, right["Move up"])
        assertEquals(1, right["Move down"])
        val left = ScreenMoves.forSlot(4, columns, count, leftHanded = true).associate { it.label to it.target }
        assertEquals(setOf("Move left", "Move right", "Move up", "Move down"), left.keys)
        // Left-handed the middle row runs 4 5 6 left to right, so left and right swap targets.
        assertEquals(3, left["Move left"])
        assertEquals(5, left["Move right"])
        assertEquals(7, left["Move up"])
        assertEquals(1, left["Move down"])
    }

    @Test
    fun edgesOfferOnlyWhatIsOnScreen() {
        // Right-handed, logical 2 is the bottom-left cell.
        assertEquals(listOf("Move right", "Move up"), ScreenMoves.forSlot(2, columns, count, false).map { it.label })
        // Left-handed, logical 2 is the bottom-right cell.
        assertEquals(listOf("Move left", "Move up"), ScreenMoves.forSlot(2, columns, count, true).map { it.label })
        // A one-row dock: left and right only.
        assertEquals(listOf("Move left", "Move right"), ScreenMoves.forSlot(1, 4, 4, true).map { it.label })
    }

    @Test
    fun movesWorkBySwappingWithTheNeighbour() {
        val page = (0 until count).map { "k$it" }
        val move = ScreenMoves.forSlot(4, columns, count, false).first { it.label == "Move left" }
        val after = HomeLayout.swapSlots(listOf(page), 0, 4, move.target)[0]
        assertEquals("k5", after[4])
        assertEquals("k4", after[5])
        // Nothing else moves.
        assertTrue(after.indices.filter { it != 4 && it != 5 }.all { after[it] == page[it] })
    }
    @Test
    fun pageMoves() {
        assertEquals(listOf("Move to next page"), ScreenMoves.pageMoves(0, 1, 3))
        assertEquals(emptyList<String>(), ScreenMoves.pageMoves(0, 1, 1))
        assertEquals(listOf("Move to previous page", "Move to next page"), ScreenMoves.pageMoves(1, 3, 2))
    }
}
