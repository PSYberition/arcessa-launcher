package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.FolderMicroCards.Cell
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderMicroCardsTest {
    private fun layout(count: Int, left: Boolean, wide: Boolean) = FolderMicroCards.layout(count, left, wide)

    /** The cells as "app row,column" sorted by app. */
    private fun placed(count: Int, left: Boolean, wide: Boolean) =
        layout(count, left, wide).cells.sortedBy { it.appIndex }.map { "${it.appIndex} ${it.row},${it.column}" + if (it.columnSpan > 1) "x${it.columnSpan}" else "" }

    @Test fun emptyFolderHasNoMicroCards() {
        for (left in listOf(false, true)) for (wide in listOf(false, true)) {
            assertTrue(layout(0, left, wide).cells.isEmpty())
        }
        assertEquals(0, FolderMicroCards.shown(0))
    }

    @Test fun oneAppFillsTheCard() {
        for (left in listOf(false, true)) for (wide in listOf(false, true)) {
            val l = layout(1, left, wide)
            assertEquals(1, l.columns)
            assertEquals(1, l.rows)
            assertEquals(listOf(Cell(0, 0, 0)), l.cells)
        }
    }

    @Test fun twoAppsSideBySideOnWideCardsThumbSideFirst() {
        assertEquals(listOf("0 0,1", "1 0,0"), placed(2, left = false, wide = true))
        assertEquals(listOf("0 0,0", "1 0,1"), placed(2, left = true, wide = true))
        assertEquals(1, layout(2, false, true).rows)
    }

    @Test fun twoAppsStackedOnSquareTilesFirstAtBottom() {
        for (left in listOf(false, true)) {
            assertEquals(listOf("0 1,0", "1 0,0"), placed(2, left, wide = false))
            assertEquals(1, layout(2, left, false).columns)
        }
    }

    @Test fun threeAppsBottomRowFullAndLoneTopCardSpansTheWidth() {
        val right = layout(3, left = false, wide = false)
        assertEquals(listOf("0 1,1", "1 1,0", "2 0,0x2"), placed(3, left = false, wide = true))
        assertEquals(listOf("0 1,0", "1 1,1", "2 0,0x2"), placed(3, left = true, wide = false))
        assertEquals(2, right.columns)
        assertEquals(2, right.rows)
    }

    @Test fun fourAppsFollowHandOrder() {
        for (left in listOf(false, true)) for (wide in listOf(false, true)) {
            val l = layout(4, left, wide)
            for (i in 0 until 4) {
                val slot = HandOrder.slotOf(i, 4, 2, left)
                assertEquals(Cell(i, slot / 2, slot % 2), l.cells.first { it.appIndex == i })
            }
        }
        assertEquals(listOf("0 1,1", "1 1,0", "2 0,1", "3 0,0"), placed(4, left = false, wide = false))
        assertEquals(listOf("0 1,0", "1 1,1", "2 0,0", "3 0,1"), placed(4, left = true, wide = false))
    }

    @Test fun moreThanFourAppsShowTheFirstFour() {
        for (n in listOf(5, 6, 20)) {
            assertEquals(4, FolderMicroCards.shown(n))
            assertEquals(layout(4, false, true), layout(n, false, true))
            assertEquals(layout(4, true, false), layout(n, true, false))
        }
    }

    @Test fun sortingFollowsTheFolderOrder() {
        data class App(val label: String, val tags: List<String>)
        val apps = listOf(App("zeta", listOf("f")), App("Beta", listOf("f")), App("other", listOf("g")), App("alpha", listOf("f")), App("Delta", listOf("f")), App("gamma", listOf("f")))
        val contents = HomeFolders.contents(apps, "f", { it.tags }, { it.label })
        assertEquals(listOf("alpha", "Beta", "Delta", "gamma", "zeta"), contents.map { it.label })
        val shown = contents.take(FolderMicroCards.shown(contents.size))
        assertEquals(listOf("alpha", "Beta", "Delta", "gamma"), shown.map { it.label })
        // Right-handed: alpha bottom-right, Beta bottom-left, Delta top-right, gamma top-left.
        val l = layout(contents.size, left = false, wide = false)
        assertEquals(Cell(0, 1, 1), l.cells[0])
        assertEquals(Cell(3, 0, 0), l.cells[3])
    }

    @Test fun cellsCoverTheGridWithoutOverlap() {
        for (n in 1..6) for (left in listOf(false, true)) for (wide in listOf(false, true)) {
            val l = layout(n, left, wide)
            val covered = HashSet<Pair<Int, Int>>()
            for (c in l.cells) for (r in c.row until c.row + c.rowSpan) for (col in c.column until c.column + c.columnSpan) {
                assertTrue("overlap $n", covered.add(r to col))
            }
            assertEquals("coverage $n", l.rows * l.columns, covered.size)
        }
    }

    @Test fun touchingSidesAreInnerCorners() {
        val four = layout(4, left = false, wide = false)
        val bottomRight = four.cells.first { it.appIndex == 0 }
        assertTrue(FolderMicroCards.touches(four, bottomRight, 0))
        assertTrue(FolderMicroCards.touches(four, bottomRight, 2))
        assertFalse(FolderMicroCards.touches(four, bottomRight, 1))
        assertFalse(FolderMicroCards.touches(four, bottomRight, 3))
        val three = layout(3, left = true, wide = false)
        val top = three.cells.first { it.appIndex == 2 }
        assertTrue(FolderMicroCards.touches(three, top, 1))
        assertFalse(FolderMicroCards.touches(three, top, 0))
        val one = layout(1, false, false)
        for (side in 0..3) assertFalse(FolderMicroCards.touches(one, one.cells[0], side))
    }
}
