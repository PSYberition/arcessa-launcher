package com.psyberition.arcessa

import com.psyberition.arcessa.ui.CardCorners
import com.psyberition.arcessa.ui.cellCorners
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
}
