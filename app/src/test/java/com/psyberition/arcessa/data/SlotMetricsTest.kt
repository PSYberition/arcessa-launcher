package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    // "Large icons" (#50): 44dp normal, 56dp large.
    private val normal = 44f
    private val large = 56f
    private fun cell(width: Float, columns: Int) = (width - 24f) / columns

    @Test fun largeHomeIconsStayLargerWhenCellsAreNarrow() {
        // 411 wide, 5 columns: cells about 77dp. Both icons fit, so each keeps its size.
        val c5 = cell(411f, 5)
        assertEquals(normal, SlotMetrics.homeIcon(normal, c5, 4f), delta)
        assertEquals(large, SlotMetrics.homeIcon(large, c5, 4f), delta)
        // 360 wide, 6 columns: cells 56dp, 48dp inside the tile padding. Large shrinks to 48, still above normal.
        val c6 = cell(360f, 6)
        assertEquals(normal, SlotMetrics.homeIcon(normal, c6, 4f), delta)
        assertEquals(48f, SlotMetrics.homeIcon(large, c6, 4f), delta)
        // Colored cards inset the tile by another 3dp a side.
        assertEquals(42f, SlotMetrics.homeIcon(large, c6, 7f), delta)
    }

    @Test fun largeHomeIconsMatchNormalOnlyWhenTheCellCannotHoldMore() {
        for (width in listOf(320f, 360f, 384f, 393f, 411f, 432f, 600f, 800f)) {
            for (columns in 3..6) {
                for (padding in listOf(4f, 7f)) {
                    val c = cell(width, columns)
                    val n = SlotMetrics.homeIcon(normal, c, padding)
                    val l = SlotMetrics.homeIcon(large, c, padding)
                    assertTrue("$width $columns $padding", l >= n)
                    // Large is smaller than 56 only when 56 doesn't fit, and never bigger than the room inside the cell.
                    if (l < large) assertTrue(c - padding * 2 < large)
                    assertTrue(l <= maxOf(c - padding * 2, 0f) + delta || l == large)
                    assertTrue(n <= normal)
                }
            }
        }
        // Wide cells: both at full size.
        assertEquals(large, SlotMetrics.homeIcon(large, cell(411f, 4), 4f), delta)
        assertEquals(normal, SlotMetrics.homeIcon(normal, cell(411f, 4), 4f), delta)
    }

    @Test fun largeScalesTheShortcutsPageIconsByTheSameRatio() {
        assertEquals(40f, SlotMetrics.largeScaled(40f, false, normal, large), delta)
        assertEquals(32f, SlotMetrics.largeScaled(32f, false, normal, large), delta)
        assertEquals(40f * 56f / 44f, SlotMetrics.largeScaled(40f, true, normal, large), delta)
        assertEquals(32f * 56f / 44f, SlotMetrics.largeScaled(32f, true, normal, large), delta)
        // The nested row (56dp) still fits the large shortcut icon with its 6dp padding.
        assertTrue(SlotMetrics.largeScaled(32f, true, normal, large) + 12f <= 56f)
    }
}
