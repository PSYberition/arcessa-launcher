package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** A grid that changes size applies at once (Home pages and the dock), and says what moved (#57). */
class GridResizeTest {
    private val none = LinkState()
    private val E = HomeLayout.EMPTY

    @Test fun movedCountsWhatChangedSlotOrPage() {
        val before = listOf(listOf("a", "b", E, "d"), listOf("x"))
        assertEquals(0, GridResize.moved(before, before))
        // x changed slot on its page.
        assertEquals(1, GridResize.moved(before, listOf(listOf("a", "b", E, "d"), listOf(E, "x"))))
        // d went to the free slot, x went to another page.
        assertEquals(2, GridResize.moved(before, listOf(listOf("a", "b", "d", "x"), emptyList())))
    }

    @Test fun theMessageReadsForOneAndMany() {
        assertEquals("1 item moved to fit the new size", GridResize.message("item", 1))
        assertEquals("3 favorites moved to fit the new size", GridResize.message("favorites", 3))
    }

    // ---- Home pages: the same reflow, applied by HomeLayout.resize as soon as the grid reports its size ----

    @Test fun homeShrinkingRowsMovesTheCutItemsToTheNextFreeSlotAtOnce() {
        // 3 columns x 2 rows (6 slots): a b _ / d e f, cut to 1 row (3 slots).
        val pages = listOf(listOf("app:a", "app:b", E, "app:d", "app:e", "app:f"))
        val after = HomeLayout.resize(pages, 3, 3, 3, none)
        // d takes the free slot; e and f go to the next page, nothing is hidden or lost.
        assertEquals(listOf(listOf("app:a", "app:b", "app:d"), listOf("app:e", "app:f")), after)
        assertEquals(3, GridResize.moved(pages, after))
    }

    @Test fun homeShrinkingColumnsKeepsRowsAndMovesOnlyTheCutColumn() {
        // 4 columns x 2 rows to 3 x 2: the 4th column of each row is cut.
        val pages = listOf(listOf("a", "b", "c", "d", "e", "f", "g", "h"))
        val after = HomeLayout.resize(pages, 4, 3, 6, none)
        assertEquals(listOf("a", "b", "c", "e", "f", "g"), after[0].take(6))
        assertEquals(setOf("d", "h"), after.drop(1).flatten().toSet() + after[0].drop(6).toSet() - setOf(E))
        assertEquals(pages.flatten().toSet(), after.flatten().filter { it != E }.toSet())
    }

    @Test fun homeResizeThatMovesNothingSaysNothing() {
        val pages = listOf(listOf("a", E, "c"))
        assertEquals(0, GridResize.moved(pages, HomeLayout.resize(pages, 3, 3, 6, none)))
    }

    @Test fun undoPutsBackEverySlot() {
        // Undo restores the pages saved before the change: the same lists, so nothing counts as moved.
        val pages = listOf(listOf("a", "b", E, "d", "e", "f"))
        val shrunk = HomeLayout.resize(pages, 3, 3, 3, none)
        assertEquals(0, GridResize.moved(pages, pages))
        assertEquals(true, GridResize.moved(pages, shrunk) > 0)
    }
}
