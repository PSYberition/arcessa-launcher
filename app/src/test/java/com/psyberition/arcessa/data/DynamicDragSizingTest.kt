package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #87: while a drag is on, a Dynamic dock's rows keep the sizes they had before pickup. */
class DynamicDragSizingTest {
    @Test fun rowsAreSizedByTheCountBeforePickupWhileADragIsOn() {
        assertEquals(7, DockGrid.dynamicSizingCount(shown = 7, atRest = 7, busy = false))
        assertEquals(7, DockGrid.dynamicSizingCount(shown = 6, atRest = 7, busy = true))
        assertEquals(6, DockGrid.dynamicSizingCount(shown = 6, atRest = 7, busy = false))
    }

    @Test fun aSlotLeavingDuringADragWouldOtherwiseResizeItsRow() {
        // 7 favorites at 5 a row: 5 + 2. With one gone the top row would hold 1 and its cards would widen.
        assertEquals(listOf(5, 2), DockGrid.dynamicRowSizes(7, fit = 5))
        assertEquals(listOf(5, 1), DockGrid.dynamicRowSizes(6, fit = 5))
        val held = DockGrid.dynamicSizingCount(shown = 6, atRest = 7, busy = true)
        assertEquals(listOf(5, 2), DockGrid.dynamicRowSizes(held, fit = 5))
        assertEquals(2, DockGrid.dynamic(held, fit = 5).usedRows)
    }

    @Test fun aGapLeftDuringADragWouldOtherwiseAddARow() {
        // 5 favorites fill one row; a gap makes 6 slots, which would start a second row.
        val held = DockGrid.dynamicSizingCount(shown = 6, atRest = 5, busy = true)
        assertEquals(1, DockGrid.dynamic(held, fit = 5).usedRows)
        assertEquals(2, DockGrid.dynamic(6, fit = 5).usedRows)
    }

    @Test fun homeHoldsTheDocksRoomForTheWholeDrag() {
        // #91: a Dynamic dock that gains a row mid-drag (or any change of the live height) doesn't move Home.
        assertEquals(132, DockGrid.heldWhileDragging(live = 198, held = 132, dragging = true))
        assertEquals(198, DockGrid.heldWhileDragging(live = 198, held = 132, dragging = false))
        // Nothing held yet (the very first frame): the live value.
        assertEquals(198, DockGrid.heldWhileDragging(live = 198, held = null, dragging = true))
    }
}
