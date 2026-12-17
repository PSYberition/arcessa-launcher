package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Widgets on Grid pages the user added (#142 together with #140): the kept mark is never a slot and is never dropped. */
class WidgetKeptPagesTest {
    private val cols = 4
    private val rows = 5
    private val capacity = cols * rows
    private val K = HomeLayout.KEPT_LINE
    private val E = HomeLayout.EMPTY
    private val none = LinkState()

    private fun slotOf(row: Int, column: Int) = HomeGrid.indexOf(HomeGrid.Cell(row, column), cols, false)

    @Test fun theKeptMarkIsNeverReadAsAnItem() {
        // An empty kept page is stored as just the mark; every slot of it is empty.
        assertEquals(List<String?>(capacity) { null }, HomeLayout.gridSlots(listOf(K), capacity))
        // A short kept page: the mark sits where a slot index would be, but is not an item.
        val page = listOf("app:a", E, "app:b", K)
        val slots = HomeLayout.gridSlots(page, capacity)
        assertEquals(listOf<String?>("app:a", null, "app:b"), slots.take(3))
        assertFalse(K in slots)
        assertEquals(2, slots.count { it != null })
        // Without the mark it reads the same.
        assertEquals(slots, HomeLayout.gridSlots(HomeLayout.slotsOf(page), capacity))
    }

    @Test fun placingAWidgetOnAKeptPageKeepsTheMark() {
        val page = listOf("app:a", E, "app:b", K)
        val slots = HomeLayout.gridSlots(page, capacity)
        // A 2x2 widget over the top-left cells, covering slot 0's app: it moves aside.
        val rect = CellRect(0, rows - 2, 2, 2)
        val placed = WidgetLayout.place(slots, emptyList(), rect, cols, rows, false)
        assertNotNull(placed)
        val stored = HomeLayout.withGridSlots(page, placed!!)
        assertTrue(HomeLayout.isKept(stored))
        assertFalse(K in HomeLayout.slotsOf(stored))
        assertEquals(setOf("app:a", "app:b"), HomeLayout.slotsOf(stored).filter { it != E }.toSet())
        // The mark survives saving and loading, and the page is still kept when left.
        assertEquals(stored, HomeLayout.decode(HomeLayout.encode(listOf(listOf("app:z"), stored)))[1])
    }

    @Test fun placingAWidgetOnAnEmptyKeptPageKeepsItKept() {
        val page = listOf(K)
        val slots = HomeLayout.gridSlots(page, capacity)
        val rect = WidgetLayout.firstFit(slots, emptyList(), 2, 2, cols, rows, false)
        assertNotNull(rect)
        val placed = WidgetLayout.place(slots, emptyList(), rect!!, cols, rows, false)!!
        val stored = HomeLayout.withGridSlots(page, placed)
        assertEquals(listOf(K), stored)
        assertEquals(listOf(listOf("app:a"), stored), HomeLayout.trimEmptyTail(listOf(listOf("app:a"), stored), keep = 0))
    }

    @Test fun evictingItemsOutOfWidgetCellsOnAKeptPageKeepsTheMark() {
        // Item in a cell a widget covers (as after a grid size change): it moves to a free cell, mark stays.
        val covered = slotOf(rows - 2, 0)
        val page = MutableList(covered + 1) { E }.also { it[covered] = "app:a"; it[0] = "app:b" } + K
        val mask = WidgetLayout.mask(listOf(CellRect(0, rows - 2, 2, 2)), cols, rows, false)
        val slots = HomeLayout.gridSlots(page, capacity)
        assertFalse(K in slots)
        assertNotNull(slots.getOrNull(covered))
        val (fixed, overflow) = WidgetLayout.evict(slots, mask, cols, false)
        assertTrue(overflow.isEmpty())
        val stored = HomeLayout.withGridSlots(page, fixed)
        assertTrue(HomeLayout.isKept(stored))
        assertFalse(K in HomeLayout.slotsOf(stored))
        assertEquals(null, HomeLayout.slotsOf(stored).getOrNull(covered)?.takeIf { it != E })
        assertEquals(setOf("app:a", "app:b"), HomeLayout.slotsOf(stored).filter { it != E }.toSet())
        // An empty kept page with nothing to evict is written back unchanged.
        assertEquals(listOf(K), HomeLayout.withGridSlots(listOf(K), List(capacity) { null }))
    }

    @Test fun slotsPastTheGridAndUnmarkedPagesAreUnchanged() {
        val long = (0 until capacity + 2).map { "app:" + it }
        val written = HomeLayout.withGridSlots(long, List(capacity) { null })
        assertEquals(List(capacity) { E } + listOf("app:" + capacity, "app:" + (capacity + 1)), written)
        assertFalse(HomeLayout.isKept(written))
        // Items spilled onto the next page by eviction keep that page's mark too.
        val pages = listOf(listOf("app:a"), listOf(K))
        val spilled = HomeLayout.add(pages, "app:b", none, page = 1)
        assertTrue(HomeLayout.isKept(spilled[1]))
        assertTrue("app:b" in HomeLayout.slotsOf(spilled[1]))
    }
}
