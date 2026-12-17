package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomePagesTest {
    private val none = LinkState()
    private val E = HomeLayout.EMPTY

    // ---- Storage and migration ----

    @Test fun theOldOnePageFormatReadsAsPageZero() {
        assertEquals(listOf(listOf("app:a", "app:b")), HomeLayout.decode("app:a\napp:b"))
        assertEquals(listOf(emptyList<String>()), HomeLayout.decode(null))
        // One page is saved exactly as before pages existed, so a downgrade still reads it.
        assertEquals("app:a\napp:b", HomeLayout.encode(listOf(listOf("app:a", "app:b"))))
    }

    @Test fun pagesRoundTripIncludingEmptyOnes() {
        val pages = listOf(listOf("app:a"), emptyList(), listOf("app:b", "app:c"))
        assertEquals(pages, HomeLayout.decode(HomeLayout.encode(pages)))
        val trailing = listOf(listOf("app:a"), emptyList())
        assertEquals(trailing, HomeLayout.decode(HomeLayout.encode(trailing)))
    }

    @Test fun emptySlotsRoundTripAndOldTextHasNone() {
        val pages = listOf(listOf("app:a", E, "app:b"), listOf(E, E, "app:c"))
        assertEquals("app:a\n#empty\napp:b\n#page\n#empty\n#empty\napp:c", HomeLayout.encode(pages))
        assertEquals(pages, HomeLayout.decode(HomeLayout.encode(pages)))
        // Empty slots at the end of a page are implied.
        assertEquals("app:a", HomeLayout.encode(listOf(listOf("app:a", E, E))))
    }

    @Test fun aKeyIsKeptOnceAcrossPages() {
        assertEquals(listOf(listOf("app:a"), listOf("app:b")), HomeLayout.decode("app:a\n#page\napp:a\napp:b"))
    }

    // ---- Moving between pages ----

    @Test fun movingToAPageTakesAFreeSlotAndLeavesTheOldOneEmpty() {
        val pages = listOf(listOf("app:a", "app:b"), listOf("app:c"))
        assertEquals(listOf(listOf(E, "app:b"), listOf("app:c", "app:a")), HomeLayout.moveToPage(pages, "app:a", none, to = 1))
        assertEquals(listOf(listOf(E, "app:b"), listOf("app:c", E, "app:a")), HomeLayout.moveToPage(pages, "app:a", none, to = 1, at = 2))
        assertEquals(listOf(listOf(E, "app:b"), listOf("app:a", "app:c")), HomeLayout.moveToPage(listOf(listOf("app:a", "app:b"), listOf(E, "app:c")), "app:a", none, to = 1))
    }

    @Test fun movingPastTheLastPageMakesANewOne() {
        val pages = listOf(listOf("app:a", "app:b"))
        assertEquals(listOf(listOf(E, "app:b"), listOf("app:a")), HomeLayout.moveToPage(pages, "app:a", none, to = 1))
    }

    @Test fun movingWhatIsNotOnHomeOrToItsOwnPageChangesNothing() {
        val pages = listOf(listOf("app:a"), listOf("app:b"))
        assertEquals(pages, HomeLayout.moveToPage(pages, "app:x", none, to = 1))
        assertEquals(pages, HomeLayout.moveToPage(pages, "app:a", none, to = 0))
        assertEquals(pages, HomeLayout.moveToPage(pages, "app:a", none, to = -1))
    }

    @Test fun droppingOnAnotherPageMovesTheItemThere() {
        // A drag carried over from page 0 lands between c and d on page 1.
        val pages = listOf(listOf("app:a", "app:b"), listOf("app:c", "app:d"))
        assertEquals(
            listOf(listOf(E, "app:b"), listOf("app:c", "app:a", "app:d")),
            HomeLayout.applySlots(pages, listOf("app:c", "app:a", "app:d"), none, page = 1),
        )
    }

    @Test fun droppingOnANewPageCreatesIt() {
        val pages = listOf(listOf("app:a", "app:b"))
        assertEquals(listOf(listOf(E, "app:b"), listOf("app:a")), HomeLayout.applySlots(pages, listOf("app:a"), none, page = 1))
    }

    // ---- Managing pages ----

    @Test fun addRemoveAndReorderPages() {
        val pages = listOf(listOf("app:a"), listOf("app:b"))
        assertEquals(listOf(listOf("app:a"), emptyList(), listOf("app:b")), HomeLayout.addPage(pages, at = 1))
        assertEquals(listOf(listOf("app:a"), listOf("app:b"), emptyList()), HomeLayout.addPage(pages))
        assertEquals(listOf(listOf("app:b"), listOf("app:a")), HomeLayout.movePage(pages, 0, 1))
        assertEquals(listOf(listOf("app:b"), listOf("app:a")), HomeLayout.movePage(pages, 1, -5))
        assertEquals(pages, HomeLayout.movePage(pages, 4, 0))
        val (left, keys) = HomeLayout.removePage(pages, 0)
        assertEquals(listOf(listOf("app:b")), left)
        assertEquals(listOf("app:a"), keys)
    }

    @Test fun thereIsAlwaysOnePageAndNeverMoreThanTheMost() {
        val (left, keys) = HomeLayout.removePage(listOf(listOf("app:a")), 0)
        assertEquals(listOf(emptyList<String>()), left)
        assertEquals(listOf("app:a"), keys)
        val full = List(HomeLayout.MAX_PAGES) { listOf("app:$it") }
        assertEquals(full, HomeLayout.addPage(full))
        assertEquals(full, HomeLayout.removePage(full, 99).first)
    }

    @Test fun undoingARemovedPagePutsItBack() {
        val pages = listOf(listOf("app:a"), listOf("app:b", "app:c"), listOf("app:d"))
        val (left, keys) = HomeLayout.removePage(pages, 1)
        assertEquals(pages, HomeLayout.insertPage(left, 1, keys, none))
        // Something put back on Home meanwhile stays where it is now.
        val moved = HomeLayout.add(left, "app:b", none, page = 0)
        assertEquals(listOf(listOf("app:a", "app:b"), listOf(E, "app:c"), listOf("app:d")), HomeLayout.insertPage(moved, 1, keys, none))
        // The only page was emptied: undo fills it again rather than adding a page.
        val (only, onlyKeys) = HomeLayout.removePage(listOf(listOf("app:a")), 0)
        assertEquals(listOf(listOf("app:a")), HomeLayout.insertPage(only, 0, onlyKeys, none))
    }

    // ---- Empty page cleanup ----

    @Test fun emptyPagesAtTheEndAreCleanedUp() {
        val pages = listOf(listOf("app:a"), emptyList(), emptyList())
        assertEquals(listOf(listOf("app:a")), HomeLayout.trimEmptyTail(pages, keep = 0))
    }

    @Test fun thePageOnScreenAndEmptyPagesBetweenAreKept() {
        val pages = listOf(listOf("app:a"), emptyList(), emptyList())
        assertEquals(listOf(listOf("app:a"), emptyList()), HomeLayout.trimEmptyTail(pages, keep = 1))
        val gap = listOf(listOf("app:a"), emptyList(), listOf("app:b"), emptyList())
        assertEquals(listOf(listOf("app:a"), emptyList(), listOf("app:b")), HomeLayout.trimEmptyTail(gap, keep = 0))
        assertEquals(listOf(emptyList<String>()), HomeLayout.trimEmptyTail(listOf(emptyList(), emptyList()), keep = 0))
        assertEquals(listOf(emptyList<String>()), HomeLayout.trimEmptyTail(emptyList(), keep = 0))
    }

    @Test fun aPageHoldingOnlyHiddenAppsIsNotEmpty() {
        // Stored keys count, shown or not, so unhiding brings them back on their page.
        val pages = listOf(listOf("app:a"), listOf("app:h/H#0"))
        assertEquals(pages, HomeLayout.trimEmptyTail(pages, keep = 0))
    }

// ---- Pages the user added stay (#140) ----

    private val K = HomeLayout.KEPT_LINE

    @Test fun aPageAddedFromTheMenuStaysWhenLeftEmpty() {
        val added = HomeLayout.addPage(listOf(listOf("app:a")), kept = true)
        assertEquals(listOf(listOf("app:a"), listOf(K)), added)
        // Leaving it (settling on page 0) no longer removes it.
        assertEquals(added, HomeLayout.trimEmptyTail(added, keep = 0))
        // A page made by carrying an item past the last page still goes when left empty.
        val carried = HomeLayout.addPage(listOf(listOf("app:a")))
        assertEquals(listOf(listOf("app:a")), HomeLayout.trimEmptyTail(carried, keep = 0))
        assertEquals(carried, HomeLayout.trimEmptyTail(carried, keep = 1))
    }

    @Test fun aKeptPageEndsTheEmptyTailAndTheFirstPageIsNeverRemoved() {
        val pages = listOf(listOf("app:a"), listOf(K), emptyList())
        assertEquals(listOf(listOf("app:a"), listOf(K)), HomeLayout.trimEmptyTail(pages, keep = 0))
        val first = listOf(listOf(K))
        assertEquals(listOf(listOf(K), emptyList()), HomeLayout.trimEmptyTail(first + listOf(emptyList<String>()), keep = 1))
        assertEquals(listOf(listOf(K)), HomeLayout.trimEmptyTail(first, keep = 0))
    }

    @Test fun theKeptMarkSurvivesSavingAndLoading() {
        val pages = listOf(listOf("app:a"), listOf(K), listOf("app:b", E, K), listOf(K))
        assertEquals("app:a\n#page\n#kept\n#page\napp:b\n#kept\n#page\n#kept", HomeLayout.encode(pages))
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf("app:b", K), listOf(K)), HomeLayout.decode(HomeLayout.encode(pages)))
        // Text saved before the mark existed reads as before, with no page kept.
        assertEquals(listOf(listOf("app:a"), emptyList()), HomeLayout.decode("app:a\n#page"))
    }

    @Test fun theKeptMarkIsNoSlotAndNoItem() {
        val pages = listOf(listOf("app:a"), listOf(K), listOf(E, "app:b", K))
        assertEquals(emptyList<String?>(), HomeLayout.slotKeys(pages, none, emptySet(), emptySet(), page = 1))
        assertEquals(listOf(null, "app:b"), HomeLayout.slotKeys(pages, none, emptySet(), emptySet(), page = 2).take(2))
        assertEquals(listOf(1, 0, 1), HomeLayout.usedCounts(pages, none, 4))
        assertEquals(pages, HomeLayout.normalize(pages, none))
        assertEquals(emptyList<String>(), HomeLayout.slotsOf(listOf(K)))
    }

    @Test fun editingPagesKeepsTheirMarks() {
        val pages = listOf(listOf("app:a"), listOf(K))
        // Dropping an item on the kept page, and taking it off again.
        val filled = HomeLayout.add(pages, "app:b", none, page = 1)
        assertEquals(listOf(listOf("app:a"), listOf("app:b", K)), filled)
        val emptied = HomeLayout.remove(filled, "app:b", none).first
        assertEquals(pages, emptied)
        assertEquals(pages, HomeLayout.trimEmptyTail(emptied, keep = 0))
        assertEquals(listOf(listOf("app:a"), listOf(E, "app:b", K)), HomeLayout.applySlots(pages, listOf(null, "app:b"), none, page = 1))
        assertEquals(listOf(listOf("app:b", K), listOf("app:a")), HomeLayout.movePage(filled, 1, 0))
        // Removing the kept page and undoing it brings the mark back.
        val (left, removed) = HomeLayout.removePage(pages, 1)
        assertEquals(listOf(listOf("app:a")), left)
        assertEquals(pages, HomeLayout.insertPage(left, 1, removed, none))
        // Adding a page from the menu in the middle shifts the marks with their pages.
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf(K)), HomeLayout.addPage(pages, at = 1, kept = true))
    }

    // ---- Where added items go ----

    @Test fun addingPrefersThePageOnScreenThenAnyRoomThenANewPage() {
        assertEquals(1, HomeLayout.pageWithRoom(listOf(4, 2), capacity = 4, preferred = 1))
        assertEquals(1, HomeLayout.pageWithRoom(listOf(4, 2, 4), capacity = 4, preferred = 2))
        assertEquals(2, HomeLayout.pageWithRoom(listOf(4, 4), capacity = 4, preferred = 0))
        assertNull(HomeLayout.pageWithRoom(List(HomeLayout.MAX_PAGES) { 4 }, capacity = 4, preferred = 0))
    }
}
