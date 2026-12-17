package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReorderTest {
    @Test fun moveShiftsTheOthersToMakeRoom() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), Reorder.move(list, 0, 2))
        assertEquals(listOf("a", "d", "b", "c"), Reorder.move(list, 3, 1))
        assertEquals(list, Reorder.move(list, 2, 2))
        assertEquals(list, Reorder.move(list, -1, 2))
        assertEquals(list, Reorder.move(list, 1, 4))
    }

    private fun row(count: Int, width: Float = 40f, gap: Float = 20f) =
        List(count) { i -> SlotRect(i * (width + gap), 0f, i * (width + gap) + width, 40f) }

    @Test fun aPointInsideASlotPicksIt() {
        val slots = row(4)
        assertEquals(0, Reorder.slotAt(10f, 20f, slots))
        assertEquals(2, Reorder.slotAt(130f, 20f, slots))
    }

    @Test fun aPointInAGapPicksTheNearestSlot() {
        val slots = row(4)
        // Gap between slot 0 (0..40) and slot 1 (60..100): 45 is nearer to slot 0's centre, 55 to slot 1's.
        assertEquals(0, Reorder.slotAt(45f, 20f, slots))
        assertEquals(1, Reorder.slotAt(55f, 20f, slots))
    }

    @Test fun aPointBeyondTheEndsPicksTheEndSlots() {
        val slots = row(3)
        assertEquals(0, Reorder.slotAt(-300f, 500f, slots))
        assertEquals(2, Reorder.slotAt(900f, -50f, slots))
        assertNull(Reorder.slotAt(1f, 1f, emptyList()))
    }

    @Test fun aGridPicksInBothDimensions() {
        val slots = listOf(
            SlotRect(0f, 0f, 50f, 50f), SlotRect(60f, 0f, 110f, 50f),
            SlotRect(0f, 60f, 50f, 110f), SlotRect(60f, 60f, 110f, 110f),
        )
        assertEquals(3, Reorder.slotAt(90f, 90f, slots))
        assertEquals(2, Reorder.slotAt(20f, 80f, slots))
        assertEquals(1, Reorder.slotAt(58f, 20f, slots))
    }

    @Test fun mirroredRowsPickTheSameWayBecauseGeometryDecides() {
        // The same slots in drawing order: a right-to-left sorted dock needs no special case.
        val slots = row(3)
        assertEquals(2, Reorder.slotAt(125f, 10f, slots))
    }

    @Test fun aPressInAGapHitsNothing() {
        val slots = row(3)
        assertNull(Reorder.slotHit(50f, 20f, slots))
        assertEquals(1, Reorder.slotHit(70f, 20f, slots))
    }

    @Test fun droppingFarOutsideCancels() {
        assertFalse(Reorder.isOutside(10f, 10f, 0f, 0f, 300f, 60f, margin = 40f))
        assertFalse(Reorder.isOutside(320f, 90f, 0f, 0f, 300f, 60f, margin = 40f))
        assertTrue(Reorder.isOutside(10f, -41f, 0f, 0f, 300f, 60f, margin = 40f))
        assertTrue(Reorder.isOutside(341f, 10f, 0f, 0f, 300f, 60f, margin = 40f))
        assertTrue(Reorder.isOutside(10f, 101f, 0f, 0f, 300f, 60f, margin = 40f))
    }

    @Test fun droppedSlotSnapsAndTheDisplacedOneEases() {
        // Swap on the Grid home: "a" was dropped, "b" was displaced.
        assertTrue(Reorder.snapsIntoPlace("a", lifted = null, dropped = "a"))
        assertFalse(Reorder.snapsIntoPlace("b", lifted = null, dropped = "a"))
        // While dragging, the lifted slot follows the finger; the others ease aside.
        assertTrue(Reorder.snapsIntoPlace("a", lifted = "a", dropped = null))
        assertFalse(Reorder.snapsIntoPlace("b", lifted = "a", dropped = null))
        // Nothing dropped: every slot eases (for example a screen reader's Move action).
        assertFalse(Reorder.snapsIntoPlace("a", lifted = null, dropped = null))
    }

    @Test fun onlyACancelledOrOutsideDropSettlesBack() {
        assertFalse(Reorder.settlesAfterDrop(cancel = false, outside = false))
        assertTrue(Reorder.settlesAfterDrop(cancel = true, outside = false))
        assertTrue(Reorder.settlesAfterDrop(cancel = false, outside = true))
        assertTrue(Reorder.settlesAfterDrop(cancel = true, outside = true))
    }

    @Test fun releaseOutsideSettlesBackAndAnInsideDropSnaps() {
        assertEquals(Reorder.Release.SNAP, Reorder.release(cancel = false, outside = false, external = false, removesOutside = false))
        assertEquals(Reorder.Release.SNAP, Reorder.release(cancel = false, outside = false, external = false, removesOutside = true))
        // Released outside a list that doesn't remove on drop: the slot goes back, easing.
        assertEquals(Reorder.Release.SETTLE_BACK, Reorder.release(cancel = false, outside = true, external = false, removesOutside = false))
        assertEquals(Reorder.Release.SETTLE_BACK, Reorder.release(cancel = false, outside = true, external = true, removesOutside = true))
        assertEquals(Reorder.Release.SETTLE_BACK, Reorder.release(cancel = true, outside = false, external = false, removesOutside = true))
        // Released outside a list that removes on drop: the slot leaves.
        assertEquals(Reorder.Release.REMOVE, Reorder.release(cancel = false, outside = true, external = false, removesOutside = true))
    }
    private val gap: (String) -> Boolean = { it.startsWith("_") }

    @Test fun placeFreeMovesAnExistingCopyAndSwapsWhatWasThere() {
        // Home: Clock, Calculator in the far-right cell. The dock's Calculator dropped on Clock moves Home's copy.
        val home = listOf("clock", "_1", "_2", "calc")
        assertEquals(listOf("calc", "_1", "_2", "clock"), Reorder.placeFree(home, "calc", 0, gap))
    }

    @Test fun placeFreeNewItemTakesAnEmptyCell() {
        assertEquals(listOf("clock", "calc", "_2"), Reorder.placeFree(listOf("clock", "_1", "_2"), "calc", 1, gap))
    }

    @Test fun placeFreeNeverOverwritesAnItem() {
        // A new item dropped on an occupied cell: the item there moves to the nearest empty cell.
        assertEquals(listOf("calc", "clock", "_2"), Reorder.placeFree(listOf("clock", "_1", "_2"), "calc", 0, gap))
        assertEquals(listOf("_0", "_1", "b", "calc", "_4", "_5"), Reorder.placeFree(listOf("_0", "_1", "_2", "b", "_4", "_5"), "calc", 3, gap))
        // On screen, the nearest empty cell can be another one (a cell above in the grid).
        val far: (Int, Int) -> Float = { a, b -> if (b == 0) 0.5f else kotlin.math.abs(a - b).toFloat() }
        assertEquals(listOf("b", "_1", "_2", "calc"), Reorder.placeFree(listOf("_0", "_1", "_2", "b"), "calc", 3, gap, far))
        // No empty cell: the drop is refused rather than deleting something.
        assertNull(Reorder.placeFree(listOf("clock", "maps"), "calc", 0, gap))
    }

    @Test fun placeFreeOntoItsOwnCellChangesNothing() {
        val home = listOf("clock", "_1", "calc")
        assertEquals(home, Reorder.placeFree(home, "calc", 2, gap))
    }

    @Test fun placeFreeKeepsEveryItem() {
        val home = listOf("a", "_1", "b", "c")
        for (target in home.indices) for (key in listOf("a", "c", "new")) {
            val out = Reorder.placeFree(home, key, target, gap) ?: continue
            assertTrue(out.containsAll(listOf("a", "b", "c")))
            assertEquals(home.size, out.size)
        }
    }

    @Test fun freePreviewMovesTheHoveredItemAsideOnly() {
        val dock = listOf("a", "b", "_2", "c")
        // Over another favorite: it moves into the dragged one's slot; nothing else moves.
        assertEquals(listOf("c", "b", "_2", "a"), Reorder.freePreview(dock, 0, 3, gap))
        // Over an empty slot, its own slot, or away from the dock: nothing moves until the drop.
        assertEquals(dock, Reorder.freePreview(dock, 0, 2, gap))
        assertEquals(dock, Reorder.freePreview(dock, 0, 0, gap))
        assertEquals(dock, Reorder.freePreview(dock, 0, null, gap))
        // The preview is what the drop commits, so nothing moves again on release (#87).
        assertEquals(Reorder.placeFree(dock, "a", 3, gap), Reorder.freePreview(dock, 0, 3, gap))
    }
}
