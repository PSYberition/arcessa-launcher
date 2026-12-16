package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Free placement on the Grid home: drops move or swap into one slot and nothing else moves. */
class FreePlacementTest {
    private val e1 = "-1"
    private val e2 = "-2"

    @Test fun droppingOnAnEmptySlotMovesOnlyTheDraggedItem() {
        val slots = listOf("a", e1, "b", e2)
        assertEquals(listOf(e2, e1, "b", "a"), Reorder.place(slots, "a", 3))
        assertEquals(listOf("a", "b", e1, e2), Reorder.place(slots, "b", 1))
    }

    @Test fun droppingOnAnItemSwapsTheTwo() {
        assertEquals(listOf("c", "b", "a"), Reorder.place(listOf("a", "b", "c"), "a", 2))
    }

    @Test fun aNewItemTakesTheSlotItIsDroppedOn() {
        assertEquals(listOf("a", "new", "b"), Reorder.place(listOf("a", e1, "b"), "new", 1))
        assertEquals(listOf("a", e1), Reorder.place(listOf("a", e1), "new", 5))
    }

    @Test fun moveActionsFindTheScreenNeighbourAcrossTheWholeGrid() {
        // 2 x 2 right-handed: slot 0 bottom-right, 1 bottom-left, 2 top-right, 3 top-left; empty slots count.
        assertEquals(1, HomeGrid.neighbor(0, HomeGrid.Direction.Left, 2, 4, leftHanded = false))
        assertEquals(2, HomeGrid.neighbor(0, HomeGrid.Direction.Up, 2, 4, leftHanded = false))
        assertNull(HomeGrid.neighbor(0, HomeGrid.Direction.Right, 2, 4, leftHanded = false))
        assertEquals(1, HomeGrid.neighbor(0, HomeGrid.Direction.Right, 2, 4, leftHanded = true))
        assertNull(HomeGrid.neighbor(2, HomeGrid.Direction.Up, 2, 4, leftHanded = false))
    }
}
