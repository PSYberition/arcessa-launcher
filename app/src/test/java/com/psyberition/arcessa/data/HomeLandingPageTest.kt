package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Adding pages never makes a new page the one returning to the launcher lands on (#147, review of #152). */
class HomeLandingPageTest {
    private val K = HomeLayout.KEPT_LINE
    private val H = HomeLayout.HOME_LINE
    private val E = HomeLayout.EMPTY
    private val none = LinkState()

    private fun addFromMenu(pages: HomePages, page: Int, leftHanded: Boolean) =
        HomeLayout.addPage(pages, HomeLayout.newPageAt(page, leftHanded), kept = true)

    @Test fun unmarkedLayoutsLandOnPageZero() {
        assertEquals(0, HomeLayout.landingPage(listOf(listOf("app:a"), listOf("app:b"))))
    }

    @Test fun rightHandedAddFromPageZeroKeepsLandingOnTheRealHomePage() {
        val pages: HomePages = listOf(listOf("app:a", "app:b"))
        val next = addFromMenu(pages, page = 0, leftHanded = false)
        assertEquals(listOf(listOf(K), listOf("app:a", "app:b", H)), next)
        assertEquals(1, HomeLayout.landingPage(next))
        assertEquals(pages[0], HomeLayout.slotsOf(next[HomeLayout.landingPage(next)]))
    }

    @Test fun leftHandedAddFromPageZeroKeepsLandingOnPageZero() {
        val next = addFromMenu(listOf(listOf("app:a")), page = 0, leftHanded = true)
        assertEquals(listOf(listOf("app:a"), listOf(K)), next)
        assertEquals(0, HomeLayout.landingPage(next))
    }

    @Test fun repeatedAddsInBothHandsNeverLandOnANewPage() {
        for (leftHanded in listOf(false, true)) {
            var pages: HomePages = listOf(listOf("app:home"))
            repeat(4) {
                // From the landing page and from the newest page.
                pages = addFromMenu(pages, HomeLayout.landingPage(pages), leftHanded)
                val newest = if (leftHanded) pages.lastIndex else 0
                pages = addFromMenu(pages, newest, leftHanded)
                val landing = HomeLayout.landingPage(pages)
                assertEquals(listOf("app:home"), HomeLayout.slotsOf(pages[landing]))
                assertFalse(HomeLayout.isKept(pages[landing]))
                // Stored and read back the same, mark included.
                assertEquals(pages, HomeLayout.decode(HomeLayout.encode(pages)))
                assertEquals(landing, HomeLayout.landingPage(HomeLayout.decode(HomeLayout.encode(pages))))
            }
            // Right-handed: every new page went to the left, so home ends up last. Left-handed: home stays first.
            assertEquals(if (leftHanded) 0 else pages.lastIndex, HomeLayout.landingPage(pages))
        }
    }

    @Test fun addFromALaterPage() {
        val pages: HomePages = listOf(listOf("app:a"), listOf("app:b"), listOf("app:c"))
        // Right-handed on page 2: inserted at 2, after home, landing stays 0.
        val r = addFromMenu(pages, 2, leftHanded = false)
        assertEquals(0, HomeLayout.landingPage(r))
        // Left-handed on page 2: appended.
        assertEquals(0, HomeLayout.landingPage(addFromMenu(pages, 2, leftHanded = true)))
        // After a right-handed add on page 0, home is page 1; a right-handed add on page 0 inserts left of it again.
        val once = addFromMenu(pages, 0, leftHanded = false)
        assertEquals(1, HomeLayout.landingPage(once))
        val twice = addFromMenu(once, 0, leftHanded = false)
        assertEquals(listOf(listOf(K), listOf(K), listOf("app:a", H), listOf("app:b"), listOf("app:c")), twice)
        assertEquals(2, HomeLayout.landingPage(twice))
    }

    @Test fun markTravelsWithItsPageThroughEdits() {
        val home: HomePages = addFromMenu(listOf(listOf("app:a", E, "folder:x"), listOf("app:b")), 0, leftHanded = false)
        assertEquals(1, HomeLayout.landingPage(home))
        val landingItems = HomeLayout.slotsOf(home[1])
        // The landing page is the marked one, still holding the folder, and never one of the added (kept) pages.
        fun check(pages: HomePages, landing: Int) {
            assertEquals(landing, HomeLayout.landingPage(pages))
            assertEquals(1, pages.count(HomeLayout::isHome))
            assertEquals("folder:x" in landingItems, "folder:x" in HomeLayout.slotsOf(pages[landing]))
            assertFalse(HomeLayout.isKept(pages[landing]))
        }
        check(HomeLayout.normalize(home, none), 1)
        HomeLayout.remove(home, "app:a", none).first.let { assertEquals(1, HomeLayout.landingPage(it)); assertEquals(listOf(E, E, "folder:x"), HomeLayout.slotsOf(it[1])) }
        check(HomeLayout.add(home, "app:c", none, page = 1), 1)
        check(HomeLayout.applySlots(home, listOf("folder:x", "app:a"), none, page = 1), 1)
        check(HomeLayout.swapSlots(home, 1, 0, 2), 1)
        check(HomeLayout.withGridSlots(home[1], listOf("app:a")).let { listOf(home[0], it) }, 1)
        check(HomeLayout.moveToPage(home, "app:b", none, 1), 1)
        check(HomeLayout.resize(home, 4, 3, 12, none), 1)
        assertEquals(1, HomeLayout.landingPage(HomeFolders.withoutTag(home, "x")))
        // Moving the landing page moves the landing with it; moving a page across it shifts it.
        check(HomeLayout.movePage(home, 1, 0), 0)
        val three = addFromMenu(home, 1, leftHanded = true)
        assertEquals(1, HomeLayout.landingPage(three))
        assertEquals(2, HomeLayout.landingPage(HomeLayout.movePage(three, 2, 0)))
    }

    @Test fun emptyLandingPageIsNotTrimmedAsATail() {
        // Right-handed add on an empty home: home becomes the last page, empty, and must stay.
        val pages = addFromMenu(listOf(emptyList()), 0, leftHanded = false)
        assertEquals(listOf(listOf(K), listOf(H)), pages)
        assertEquals(pages, HomeLayout.trimEmptyTail(pages, keep = 0))
        assertEquals(1, HomeLayout.landingPage(HomeLayout.trimEmptyTail(pages, keep = 0)))
    }

    @Test fun removingAndRestoringTheLandingPage() {
        val home = addFromMenu(listOf(listOf("app:a"), listOf("app:b"), listOf("app:c")), 0, leftHanded = false)
        assertEquals(1, HomeLayout.landingPage(home))
        val (without, removed) = HomeLayout.removePage(home, 1)
        // The page to its right takes its place and becomes the landing page.
        assertEquals(listOf(listOf(K), listOf("app:b", H), listOf("app:c")), without)
        assertEquals(1, HomeLayout.landingPage(without))
        val back = HomeLayout.insertPage(without, 1, removed, none)
        assertEquals(home, back)
        assertEquals(1, HomeLayout.landingPage(back))
        // Removing a page left of the landing page shifts it left with its page.
        assertEquals(0, HomeLayout.landingPage(HomeLayout.removePage(home, 0).first))
    }

    @Test fun removingTheOnlyPageKeepsItTheLandingPage() {
        val (next, _) = HomeLayout.removePage(listOf(listOf("app:a", H)), 0)
        assertEquals(listOf(listOf(H)), next)
    }
}
