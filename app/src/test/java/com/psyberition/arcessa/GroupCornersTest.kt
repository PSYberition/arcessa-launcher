package com.psyberition.arcessa

import com.psyberition.arcessa.ui.CardCorners
import com.psyberition.arcessa.ui.cellCorners
import com.psyberition.arcessa.ui.dockCorners
import com.psyberition.arcessa.ui.rowCorners
import com.psyberition.arcessa.ui.slotGridCorners
import org.junit.Assert.assertEquals
import org.junit.Test

/** The dynamic group corners of the shared grid: large outward, small toward an occupied neighbour. */
class GroupCornersTest {
    private fun grid(vararg rows: String): (Int, Int) -> Boolean = { r, c -> rows.getOrNull(r)?.getOrNull(c) == '#' }
    private fun at(r: Int, c: Int, vararg rows: String) = cellCorners(r, c, grid(*rows))
    private fun corners(tl: Boolean, tr: Boolean, bl: Boolean, br: Boolean) = CardCorners(tl, tr, bl, br)

    @Test fun loneCellIsRoundEverywhere() {
        assertEquals(CardCorners.All, at(0, 0, "#"))
        assertEquals(CardCorners.All, at(1, 1, "...", ".#.", "..."))
    }

    @Test fun horizontalPairSharesItsInnerEdge() {
        assertEquals(corners(true, false, true, false), at(0, 0, "##"))
        assertEquals(corners(false, true, false, true), at(0, 1, "##"))
    }

    @Test fun verticalPairSharesItsInnerEdge() {
        assertEquals(corners(true, true, false, false), at(0, 0, "#", "#"))
        assertEquals(corners(false, false, true, true), at(1, 0, "#", "#"))
    }

    @Test fun twoByTwoBlockOnlyRoundsItsOuterCorners() {
        val block = arrayOf("##", "##")
        assertEquals(corners(true, false, false, false), at(0, 0, *block))
        assertEquals(corners(false, true, false, false), at(0, 1, *block))
        assertEquals(corners(false, false, true, false), at(1, 0, *block))
        assertEquals(corners(false, false, false, true), at(1, 1, *block))
    }

    @Test fun lShapeAndEmptySlotsBreakGroups() {
        val l = arrayOf("#.", "##")
        assertEquals(corners(true, true, false, false), at(0, 0, *l))
        assertEquals(corners(false, false, true, false), at(1, 0, *l))
        assertEquals(corners(false, true, false, true), at(1, 1, *l))
        // An empty slot between two cards: both stay fully round.
        assertEquals(CardCorners.All, at(0, 0, "#.#"))
        assertEquals(CardCorners.All, at(0, 2, "#.#"))
    }

    @Test fun slotGridFollowsTheHandAndMirrors() {
        // Logical slots 0 and 1 fill the bottom row from the thumb corner; slot 2 sits above slot 0.
        val occupied = listOf(true, true, true, false)
        val right = slotGridCorners(occupied, columns = 2, leftHanded = false)
        val left = slotGridCorners(occupied, columns = 2, leftHanded = true)
        // Right-handed: slot 0 is bottom-right with neighbours on its left and above.
        assertEquals(corners(false, false, false, true), right[0])
        assertEquals(corners(true, false, true, false), right[1])
        assertEquals(corners(true, true, false, false), right[2])
        assertEquals(CardCorners.All, right[3])
        // Left-handed is the mirror image, slot for slot.
        for (i in occupied.indices) assertEquals(right[i].mirrored(), left[i])
    }

    @Test fun dockRowIsOneGroupAcrossItsCards() {
        // One row of 3 (right-handed: the first card at the right end): the ends are round outside, small inside.
        val c = dockCorners(3, columns = 3, maxRows = 1, leftHanded = false)
        assertEquals(listOf(rowCorners(2, 3), rowCorners(1, 3), rowCorners(0, 3)), c)
        val l = dockCorners(3, columns = 3, maxRows = 1, leftHanded = true)
        assertEquals(listOf(rowCorners(0, 3), rowCorners(1, 3), rowCorners(2, 3)), l)
    }

    @Test fun dockRowsThatFitAreOneGroupAcrossRows() {
        // 2x2 dock: every card shares an edge with the one above or below, so those corners are small.
        val c = dockCorners(4, columns = 2, maxRows = 2, leftHanded = false)
        assertEquals(slotGridCorners(List(4) { true }, 2, false), c)
        assertEquals(slotGridCorners(List(4) { true }, 2, true), dockCorners(4, 2, 2, leftHanded = true))
        // A part-filled top row: the lone top card is small only toward the card below it.
        val part = dockCorners(3, columns = 2, maxRows = 3, leftHanded = false)
        assertEquals(slotGridCorners(List(3) { true }, 2, false), part)
        assertEquals(CardCorners(true, true, false, false), part[2])
    }

    @Test fun anOverflowingDockRoundsEachRowOnItsOwn() {
        // 2 per row, 2 rows, 5 items: the bottom row is 2 cards, the scrolling top row 3. Each row is its own group.
        val c = dockCorners(5, columns = 2, maxRows = 2, leftHanded = false)
        assertEquals(listOf(rowCorners(1, 2), rowCorners(0, 2)), c.take(2))
        // The top row, left to right: items 4, 3, 2 (the first of the row at the thumb end).
        assertEquals(rowCorners(0, 3), c[4])
        assertEquals(rowCorners(1, 3), c[3])
        assertEquals(rowCorners(2, 3), c[2])
        val l = dockCorners(5, columns = 2, maxRows = 2, leftHanded = true)
        assertEquals(listOf(rowCorners(0, 2), rowCorners(1, 2)), l.take(2))
        assertEquals(listOf(rowCorners(0, 3), rowCorners(1, 3), rowCorners(2, 3)), l.drop(2))
    }
}
