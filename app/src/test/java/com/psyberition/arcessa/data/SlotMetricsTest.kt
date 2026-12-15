package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The cell sizing of the shared slot layout. */
class SlotMetricsTest {
    private val delta = 0.001f

    @Test fun equalCellsFillTheWidthBetweenTheMargins() {
        // 400 wide, 10 in from each edge, 4 cells with 8 between: (400 - 20 - 24) / 4 = 89.
        val cells = (0..3).map { SlotMetrics.equal(it, 4, 400f, 10f, 8f) }
        assertEquals(89f, cells[0].width, delta)
        assertEquals(10f, cells[0].left, delta)
        assertEquals(10f + 97f * 3, cells[3].left, delta)
        assertEquals(390f, cells[3].left + cells[3].width, delta)
    }

    @Test fun homeTilesHaveNoGap() {
        val a = SlotMetrics.equal(0, 4, 400f, 0f, 0f)
        val b = SlotMetrics.equal(1, 4, 400f, 0f, 0f)
        assertEquals(a.left + a.width, b.left, delta)
    }

    @Test fun spreadPutsTheOuterItemsAtTheMargins() {
        val first = SlotMetrics.spread(0, 4, 400f, 20f, 40f, leftHanded = false)
        val last = SlotMetrics.spread(3, 4, 400f, 20f, 40f, leftHanded = false)
        assertEquals(20f, first.left, delta)
        assertEquals(380f, last.left + last.width, delta)
        // Even spaces between: (400 - 40 - 160) / 3.
        val second = SlotMetrics.spread(1, 4, 400f, 20f, 40f, leftHanded = false)
        assertEquals(first.left + 40f + 200f / 3, second.left, delta)
    }

    @Test fun aLoneSpreadItemLeansToTheThumbSide() {
        assertEquals(340f, SlotMetrics.spread(0, 1, 400f, 20f, 40f, leftHanded = false).left, delta)
        assertEquals(20f, SlotMetrics.spread(0, 1, 400f, 20f, 40f, leftHanded = true).left, delta)
    }

    @Test fun fixedCellsRunFromTheStartAndTheRowIsAsWideAsItsCells() {
        assertEquals(10f + 2 * 58f, SlotMetrics.fixed(2, 50f, 8f, 10f).left, delta)
        assertEquals(20f + 5 * 50f + 4 * 8f, SlotMetrics.fixedWidth(5, 50f, 8f, 10f), delta)
        assertEquals(20f, SlotMetrics.fixedWidth(0, 50f, 8f, 10f) , delta)
    }

    @Test fun overflowShowsExactlyCapacityAcrossTheViewport() {
        // 4 icons of 40 across 400, margins 20: the gap is (400 - 40 - 160) / 3.
        assertEquals(200f / 3, SlotMetrics.overflowGap(4, 400f, 20f, 40f, 8f), delta)
        // Never tighter than the minimum gap.
        assertEquals(8f, SlotMetrics.overflowGap(9, 400f, 20f, 40f, 8f), delta)
        // Colored cards: 4 across 400 with margin 10 and gap 8: (400 - 20 - 24) / 4.
        assertEquals(89f, SlotMetrics.overflowCardWidth(4, 400f, 10f, 8f), delta)
    }
}
