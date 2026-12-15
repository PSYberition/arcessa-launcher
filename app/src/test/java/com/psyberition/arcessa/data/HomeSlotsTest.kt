package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Hidden or unloaded items that look like empty slots, resizing, and the upgrade migration's slot counting. */
class HomeSlotsTest {
    private val none = LinkState()
    private val E = HomeLayout.EMPTY
    private fun one(vararg keys: String): HomePages = listOf(keys.toList())

    // ---- Upgrade migration: which items took a slot before free placement ----

    private fun took(resolves: Boolean = false, contact: Boolean = false, shortcut: Boolean = false, contactsLoading: Boolean = false, shortcutsLoading: Boolean = false) =
        HomeLayout.tookSlotBeforeFreePlacement(resolves, contact, shortcut, contactsLoading, shortcutsLoading)

    @Test fun anItemThatResolvesTookASlot() {
        assertTrue(took(resolves = true))
        assertTrue(took(resolves = true, contact = true))
    }

    @Test fun contactsOffTookNoSlot() {
        val loading = HomeLayout.sourceLoading(enabled = false, permitted = true, loaded = false)
        assertFalse(loading)
        assertFalse(took(contact = true, contactsLoading = loading))
    }

    @Test fun contactsWithTheirPermissionRevokedTookNoSlot() {
        val loading = HomeLayout.sourceLoading(enabled = true, permitted = false, loaded = false)
        assertFalse(loading)
        assertFalse(took(contact = true, contactsLoading = loading))
    }

    @Test fun shortcutsOffTookNoSlot() {
        val loading = HomeLayout.sourceLoading(enabled = false, permitted = true, loaded = false)
        assertFalse(took(shortcut = true, shortcutsLoading = loading))
    }

    @Test fun aSourceThatIsOnButNotLoadedYetStillCounts() {
        assertTrue(HomeLayout.sourceLoading(enabled = true, permitted = true, loaded = false))
        assertTrue(took(contact = true, contactsLoading = true))
        assertTrue(took(shortcut = true, shortcutsLoading = true))
        // Loaded and the item isn't there: it is gone, not loading.
        assertFalse(HomeLayout.sourceLoading(enabled = true, permitted = true, loaded = true))
        // A contact doesn't borrow the shortcuts' state, nor the other way round.
        assertFalse(took(contact = true, shortcutsLoading = true))
        assertFalse(took(shortcut = true, contactsLoading = true))
    }

    @Test fun upgradeKeepsTheCellsWhenContactsAndShortcutsAreOff() {
        // a, a contact (contacts off), b, a shortcut (shortcuts off), c: before, a b c filled slots 0 1 2.
        val legacy = one("app:a", "contact:1", "app:b", "shortcut:s", "app:c")
        val slots = HomeLayout.packedToSlots(legacy) { key ->
            took(
                resolves = key.startsWith("app:"),
                contact = key.startsWith("contact:"),
                shortcut = key.startsWith("shortcut:"),
                contactsLoading = HomeLayout.sourceLoading(false, true, false),
                shortcutsLoading = HomeLayout.sourceLoading(false, true, false),
            )
        }
        // The three apps keep slots 0, 1, 2 with no empty cell between; the items that took none follow them.
        assertEquals(one("app:a", "app:b", "app:c", "contact:1", "shortcut:s"), slots)
    }

    // ---- A slot that looks empty but isn't ----

    @Test fun aDisplacedHiddenItemMovesToTheNextTrulyFreeVisibleSlot() {
        // 4 slots on screen: a, a hidden app h (looks empty), b, and one free slot. A drop onto h's slot.
        val stored = one("app:a", "app:h", "app:b")
        val after = HomeLayout.applySlots(stored, listOf("app:a", "app:new", "app:b", null), none, capacity = 4)
        // h is not pushed past the grid: it takes the free slot 3.
        assertEquals(one("app:a", "app:new", "app:b", "app:h"), after)
    }

    @Test fun aDisplacedItemGoesToTheNextPageWhenTheGridIsFull() {
        val stored = listOf(listOf("app:a", "app:h", "app:b", "app:c"), listOf("app:x", E, "app:y"))
        val after = HomeLayout.applySlots(stored, listOf("app:a", "app:new", "app:b", "app:c"), none, page = 0, capacity = 4)
        // Page 0 has no truly free slot, so h goes to the first free slot of page 1 (one it can be seen in).
        assertEquals(listOf(listOf("app:a", "app:new", "app:b", "app:c"), listOf("app:x", "app:h", "app:y")), after)
    }

    @Test fun aDisplacedItemGetsANewPageWhenEveryPageIsFull() {
        val stored = listOf(listOf("app:a", "app:h"))
        val after = HomeLayout.applySlots(stored, listOf("app:a", "app:new"), none, capacity = 2)
        assertEquals(listOf(listOf("app:a", "app:new"), listOf("app:h")), after)
    }

    @Test fun aHiddenItemKeepsItsSlotWhenNothingIsDroppedOnIt() {
        val stored = one("app:a", "app:h", "app:b")
        assertEquals(stored, HomeLayout.applySlots(stored, listOf("app:a", null, "app:b", null), none, capacity = 4))
    }

    @Test fun displacedItemsStayInTheVisibleGrid() {
        // Whatever is dropped where, every stored key is still within the first [capacity] slots of some page.
        val capacity = 4
        val stored = one("app:h1", "app:h2", "app:a", "app:h3")
        val after = HomeLayout.applySlots(stored, listOf("app:n1", "app:n2", null, "app:n3"), none, capacity = capacity)
        val keys = after.flatten().filter { it != E }.toSet()
        assertEquals(setOf("app:h1", "app:h2", "app:a", "app:h3", "app:n1", "app:n2", "app:n3"), keys)
        for (page in after) assertTrue(page.drop(capacity).none { it != E })
        assertEquals(2, after.size)
    }

    @Test fun onlyTrulyEmptySlotsCountAsRoom() {
        // 4 slots: a visible item, two hidden or unloaded ones (they look empty) and one really empty slot.
        assertEquals(listOf(3), HomeLayout.usedCounts(one("app:a", "app:h", "app:u"), none, capacity = 4))
        assertEquals(listOf(3), HomeLayout.usedCounts(one("app:a", "app:h", "app:u", E, "app:z"), none, capacity = 4))
        // One free slot left: still room on page 0. With the hidden ones counted, nothing else is.
        assertEquals(0, HomeLayout.pageWithRoom(HomeLayout.usedCounts(one("app:a", "app:h", "app:u"), none, 4), 4, 0))
        // Full of hidden items: no room on the page, so Add to Home goes to a new page.
        assertEquals(1, HomeLayout.pageWithRoom(HomeLayout.usedCounts(one("app:h1", "app:h2", "app:h3", "app:h4"), none, 4), 4, 0))
        // Items past the grid don't take visible room.
        assertEquals(listOf(4), HomeLayout.usedCounts(one("app:a", "app:b", "app:c", "app:d", "app:e"), none, 4))
    }

    @Test fun addToHomeLandsInAVisibleFreeSlot() {
        val stored = one("app:a", "app:h", E, "app:b")
        val after = HomeLayout.add(stored, "app:new", none, page = 0)
        assertEquals(one("app:a", "app:h", "app:new", "app:b"), after)
        assertNull(HomeLayout.pageWithRoom(List(HomeLayout.MAX_PAGES) { 4 }, 4, 0))
    }

    // ---- Resizing ----

    @Test fun resizingKeepsEachItemsCellWhenItStillFits() {
        // 4 columns (slots 0-3 bottom row, 4-7 the row above) to 5: the same rows and thumb-side columns.
        val stored = one("app:a", "app:b", "app:c", "app:d", "app:e", E, "app:g")
        val grown = HomeLayout.resize(stored, oldColumns = 4, newColumns = 5, newCapacity = 15, none)
        assertEquals(one("app:a", "app:b", "app:c", "app:d", E, "app:e", E, "app:g"), grown)
        for (hand in listOf(false, true)) for (key in listOf("app:a", "app:d", "app:e", "app:g")) {
            val before = HomeGrid.cellOf(stored[0].indexOf(key), 4, hand)
            val atNow = HomeGrid.cellOf(grown[0].indexOf(key), 5, hand)
            // The row is kept, and so is the distance from the thumb's side.
            assertEquals(before.row, atNow.row)
            val fromThumb = { cell: HomeGrid.Cell, cols: Int -> if (hand) cell.column else cols - 1 - cell.column }
            assertEquals(fromThumb(before, 4), fromThumb(atNow, 5))
        }
    }

    @Test fun resizingOnlyMovesWhatNoLongerFits() {
        // 4 columns to 3 with 6 slots: d (column 3) and h (row 1, column 3) no longer fit.
        val stored = one("app:a", "app:b", "app:c", "app:d", "app:e", "app:f", E, "app:h")
        val after = HomeLayout.resize(stored, oldColumns = 4, newColumns = 3, newCapacity = 6, none)
        // a b c and e f keep their cells; d fills the one free slot of the page, and h, with no room left, goes to a new page.
        assertEquals(listOf("app:a", "app:b", "app:c", "app:e", "app:f", "app:d"), after[0])
        assertEquals(listOf(listOf("app:h")), after.drop(1))
    }

    @Test fun resizingNeverHidesAnythingAndNeverDuplicates() {
        val keys = (0 until 20).map { "app:k$it" }
        val pages = listOf(keys.take(12), keys.drop(12))
        for (oldCols in 2..6) for (newCols in 2..6) for (newRows in 1..4) {
            val cap = newCols * newRows
            val after = HomeLayout.resize(pages, oldCols, newCols, cap, none)
            val flat = after.flatten().filter { it != E }
            assertEquals(keys.toSet(), flat.toSet())
            assertEquals(keys.size, flat.size)
            // Everything is within the visible grid of its page (there is room: pages may be added).
            for (page in after) assertTrue("oldCols=$oldCols newCols=$newCols rows=$newRows", page.drop(cap).none { it != E })
        }
    }

    @Test fun aRowsOnlyChangeKeepsEverythingThatStillFits() {
        val stored = one("app:a", "app:b", "app:c", "app:d", "app:e", "app:f")
        // 2 columns, 3 rows -> 2 columns, 2 rows: the fifth and sixth move to a new page.
        val after = HomeLayout.resize(stored, 2, 2, 4, none)
        assertEquals(listOf(listOf("app:a", "app:b", "app:c", "app:d"), listOf("app:e", "app:f")), after)
        // Growing keeps every cell.
        assertEquals(stored, HomeLayout.resize(stored, 2, 2, 12, none))
    }

    // ---- The size picker ----

    @Test fun thePickerFillsFromTheThumbCorner() {
        // 4 cells drawn left to right: right-handed 4 3 2 1 columns, left-handed 1 2 3 4.
        assertEquals(listOf(4, 3, 2, 1), (0..3).map { HandOrder.columnsAt(it, 4, leftHanded = false) })
        assertEquals(listOf(1, 2, 3, 4), (0..3).map { HandOrder.columnsAt(it, 4, leftHanded = true) })
        // It is the shared rule: the cell with n columns sits where the n-th item of a row sits.
        for (hand in listOf(false, true)) for (n in 1..6) {
            val position = (0 until 6).first { HandOrder.columnsAt(it, 6, hand) == n }
            assertEquals(HandOrder.slotOf(n - 1, 6, 6, hand), position)
        }
    }
}
