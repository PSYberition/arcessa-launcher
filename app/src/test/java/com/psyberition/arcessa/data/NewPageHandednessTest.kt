package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A page added from the page menu lands on the side farther from the active hand (#147). */
class NewPageHandednessTest {
    private val K = HomeLayout.KEPT_LINE
    private val E = HomeLayout.EMPTY

    /** What the page menu does: add a kept page on the side farther from the hand; returns the pages and the new index. */
    private fun addFromMenu(pages: HomePages, page: Int, leftHanded: Boolean): Pair<HomePages, Int> {
        val at = HomeLayout.newPageAt(page, leftHanded)
        return HomeLayout.addPage(pages, at, kept = true) to at
    }

    @Test fun rightHandedAddsToTheLeftLeftHandedToTheRight() {
        assertEquals(1, HomeLayout.newPageAt(1, leftHanded = false))
        assertEquals(2, HomeLayout.newPageAt(1, leftHanded = true))
        assertEquals(0, HomeLayout.newPageAt(0, leftHanded = false))
        assertEquals(1, HomeLayout.newPageAt(0, leftHanded = true))
    }

    @Test fun rightHandedNewPageGoesLeftOfTheCurrentOne() {
        val pages: HomePages = listOf(listOf("app:a"), listOf("app:b", E, "folder:x"), listOf("app:c"))
        val (next, at) = addFromMenu(pages, page = 1, leftHanded = false)
        assertEquals(1, at)
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf("app:b", E, "folder:x"), listOf("app:c")), next)
        // The page the menu was opened on is now one to the right, with its items and slots intact.
        assertEquals(pages[1], next[2])
        assertTrue(HomeLayout.isKept(next[at]))
    }

    @Test fun leftHandedNewPageGoesRightOfTheCurrentOne() {
        val pages: HomePages = listOf(listOf("app:a"), listOf("app:b", E, "folder:x"), listOf("app:c"))
        val (next, at) = addFromMenu(pages, page = 1, leftHanded = true)
        assertEquals(2, at)
        assertEquals(listOf(listOf("app:a"), listOf("app:b", E, "folder:x"), listOf(K), listOf("app:c")), next)
        assertEquals(pages[1], next[1])
    }

    @Test fun fromTheFirstPage() {
        val pages: HomePages = listOf(listOf("app:a", "app:b"))
        val (right, rAt) = addFromMenu(pages, page = 0, leftHanded = false)
        assertEquals(0, rAt)
        // The old first page is marked as the landing page, so returning home still lands on it.
        assertEquals(listOf(listOf(K), listOf("app:a", "app:b", HomeLayout.HOME_LINE)), right)
        val (left, lAt) = addFromMenu(pages, page = 0, leftHanded = true)
        assertEquals(1, lAt)
        assertEquals(listOf(listOf("app:a", "app:b"), listOf(K)), left)
    }

    @Test fun fromTheLastPage() {
        val pages: HomePages = listOf(listOf("app:a"), listOf("app:b"))
        val (right, rAt) = addFromMenu(pages, page = 1, leftHanded = false)
        assertEquals(1, rAt)
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf("app:b")), right)
        val (left, lAt) = addFromMenu(pages, page = 1, leftHanded = true)
        assertEquals(2, lAt)
        assertEquals(listOf(listOf("app:a"), listOf("app:b"), listOf(K)), left)
    }

    @Test fun widgetsFollowTheirPages() {
        val widgets = listOf(
            HomeWidget(1, "p/.W", WidgetSurface.Grid, 0, CellRect(0, 0, 1, 1)),
            HomeWidget(2, "p/.W", WidgetSurface.Grid, 1, CellRect(0, 0, 1, 1)),
            HomeWidget(3, "p/.W", WidgetSurface.Grid, 2, CellRect(0, 0, 1, 1)),
            HomeWidget(4, "p/.W", WidgetSurface.History, 0, CellRect(0, 0, 1, 1)),
        )
        fun pagesOf(list: List<HomeWidget>) = list.map { it.id to it.page }
        // Right-handed on page 1: insert at 1, widgets on pages 1 and 2 move up; History widgets stay.
        val rAt = HomeLayout.newPageAt(1, leftHanded = false)
        assertEquals(listOf(1 to 0, 2 to 2, 3 to 3, 4 to 0), pagesOf(WidgetLayout.afterPageAdded(widgets, rAt)))
        // Left-handed on page 1: insert at 2, only the widget on page 2 moves up.
        val lAt = HomeLayout.newPageAt(1, leftHanded = true)
        assertEquals(listOf(1 to 0, 2 to 1, 3 to 3, 4 to 0), pagesOf(WidgetLayout.afterPageAdded(widgets, lAt)))
        // Right-handed on page 0: every Grid widget moves up one.
        assertEquals(listOf(1 to 1, 2 to 2, 3 to 3, 4 to 0), pagesOf(WidgetLayout.afterPageAdded(widgets, HomeLayout.newPageAt(0, false))))
    }

    @Test fun keptEmptyPagesAndStorageRoundTrip() {
        val pages: HomePages = listOf(listOf("app:a"), listOf(K), listOf("app:c"))
        val (right, _) = addFromMenu(pages, page = 1, leftHanded = false)
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf(K), listOf("app:c")), right)
        val (left, _) = addFromMenu(pages, page = 1, leftHanded = true)
        assertEquals(listOf(listOf("app:a"), listOf(K), listOf(K), listOf("app:c")), left)
        for (p in listOf(right, left)) {
            assertEquals(p, HomeLayout.decode(HomeLayout.encode(p)))
            // Leaving the new kept page empty does not drop it, whichever side it went to.
            assertEquals(p, HomeLayout.trimEmptyTail(p, keep = 0))
        }
    }

    @Test fun atThePageLimitNothingIsAdded() {
        val pages: HomePages = List(HomeLayout.MAX_PAGES) { i -> listOf("app:" + i) }
        for (leftHanded in listOf(false, true)) {
            assertEquals(pages, HomeLayout.addPage(pages, HomeLayout.newPageAt(3, leftHanded), kept = true))
        }
    }
}
