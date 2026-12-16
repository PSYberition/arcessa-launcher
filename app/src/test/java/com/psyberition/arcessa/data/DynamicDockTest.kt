package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DynamicDockTest {
    @Test
    fun aFewFavoritesShareOneRow() {
        assertEquals(DockGrid(3, 1, 3, 1), DockGrid.dynamic(3, fit = 5))
        assertEquals(DockGrid(5, 1, 5, 1), DockGrid.dynamic(5, fit = 5))
        assertEquals(DockGrid(1, 1, 1, 1), DockGrid.dynamic(1, fit = 5))
        assertEquals(listOf(3), DockGrid.dynamicRowSizes(3, fit = 5))
    }

    @Test
    fun moreThanFitFillFullRowsFromTheBottomAndTheTopRowTakesTheRest() {
        // 7 with 5 a row: 5 below and 2 above, each row filling the width on its own. No empty slots.
        assertEquals(DockGrid(5, 2, 7, 2), DockGrid.dynamic(7, fit = 5))
        assertEquals(listOf(5, 2), DockGrid.dynamicRowSizes(7, fit = 5))
        assertEquals(DockGrid(5, 2, 10, 2), DockGrid.dynamic(10, fit = 5))
        assertEquals(listOf(5, 5), DockGrid.dynamicRowSizes(10, fit = 5))
        assertEquals(DockGrid(5, 3, 11, 3), DockGrid.dynamic(11, fit = 5))
        assertEquals(listOf(5, 5, 1), DockGrid.dynamicRowSizes(11, fit = 5))
    }

    @Test
    fun eachRowIsPlacedByItsOwnCount() {
        // 7 at 5 a row, right-handed: the bottom row is 5 wide, item 1 at the right (column 4).
        val bottom = (0 until 5).map { SlotPlacement.placeDynamic(it, 7, 5, leftHanded = false) }
        assertEquals(List(5) { 0 }, bottom.map { it.row })
        assertEquals(listOf(4, 3, 2, 1, 0), bottom.map { it.column })
        assertEquals(List(5) { 5 }, bottom.map { it.rowColumns })
        // The top row holds items 6 and 7, each half the width; item 6 is in the thumb corner (right).
        val top = (5 until 7).map { SlotPlacement.placeDynamic(it, 7, 5, leftHanded = false) }
        assertEquals(listOf(1, 1), top.map { it.row })
        assertEquals(listOf(1, 0), top.map { it.column })
        assertEquals(listOf(2, 2), top.map { it.rowColumns })
        // Left-handed is the mirror image: item 1 and item 6 at the left.
        assertEquals(0, SlotPlacement.placeDynamic(0, 7, 5, leftHanded = true).column)
        assertEquals(0, SlotPlacement.placeDynamic(5, 7, 5, leftHanded = true).column)
        assertEquals(1, SlotPlacement.placeDynamic(6, 7, 5, leftHanded = true).column)
        assertEquals(2, SlotPlacement.dynamicRows(7, 5))
        assertEquals(0, SlotPlacement.dynamicRows(0, 5))
    }

    @Test
    fun aDragInDynamicSavesOnlyThePackedOrder() {
        // Placeholders the grid added (or a slot a favorite left for Home) are dropped, so no gaps come back.
        assertEquals(listOf("b", "a", "c"), DockSlots.packed(listOf<String?>("b", null, "a", "c", null)))
        assertEquals(listOf("a", "b"), DockSlots.packed(listOf<String?>("a", "b")))
    }

    @Test
    fun anEmptyDockUsesNoRows() {
        assertEquals(0, DockGrid.dynamic(0, fit = 5).usedRows)
        assertEquals(emptyList<Int>(), DockGrid.dynamicRowSizes(0, fit = 5))
    }
}
