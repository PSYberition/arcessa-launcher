package com.psyberition.arcessa

import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.ui.CardCorners
import com.psyberition.arcessa.ui.GridRow
import com.psyberition.arcessa.ui.PairCell
import com.psyberition.arcessa.ui.RowCorners
import com.psyberition.arcessa.ui.SearchBarPart
import com.psyberition.arcessa.ui.cardCorners
import com.psyberition.arcessa.ui.gridCorners
import com.psyberition.arcessa.ui.gridRows
import com.psyberition.arcessa.ui.pairCells
import com.psyberition.arcessa.ui.searchBarCorners
import com.psyberition.arcessa.ui.searchBarOrder
import com.psyberition.arcessa.ui.tileCells
import com.psyberition.arcessa.ui.tileCorners
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** History, results and every other bottom-up grid, and the search bar, follow the one handedness rule. */
class HandedGridTest {
    private fun big(tl: Boolean = false, tr: Boolean = false, bl: Boolean = false, br: Boolean = false) =
        CardCorners(tl, tr, bl, br)

    /** The items of [count] cards as drawn, top row first, each row left to right. */
    private fun drawn(count: Int, leftHanded: Boolean, columns: Int = 2): List<List<String>> {
        val rows = gridRows((1..count).map { it.toString() }, { false }, columns)
        return rows.reversed().map { row ->
            when (row) {
                is GridRow.Pair<String> -> {
                    val corners = gridCorners(rows, rows.indexOf(row))
                    pairCells(row, corners, leftHanded).map { it?.item.orEmpty() }
                }
                is GridRow.Tiles<String> ->
                    tileCells(row, tileCorners(rows, rows.indexOf(row)), columns, leftHanded).map { it?.item.orEmpty() }
                is GridRow.Single<String> -> listOf(row.item)
                is GridRow.Full<String> -> listOf(row.item)
            }
        }
    }

    @Test fun rightHandedFillsFourThreeOverTwoOne() {
        assertEquals(listOf(listOf("4", "3"), listOf("2", "1")), drawn(4, false))
    }

    @Test fun leftHandedFillsThreeFourOverOneTwo() {
        assertEquals(listOf(listOf("3", "4"), listOf("1", "2")), drawn(4, true))
    }

    @Test fun aLoneTopCardSpansTheRowWhicheverHand() {
        assertEquals(listOf(listOf("3"), listOf("2", "1")), drawn(3, false))
        assertEquals(listOf(listOf("3"), listOf("1", "2")), drawn(3, true))
    }

    @Test fun aLoneTopCardKeepsTheThumbColumnFromThreeColumns() {
        assertEquals(listOf(listOf("", "", "4"), listOf("3", "2", "1")), drawn(4, false, columns = 3))
        assertEquals(listOf(listOf("4", "", ""), listOf("1", "2", "3")), drawn(4, true, columns = 3))
    }

    @Test fun tilesFillFromTheThumbCornerBottomRowFirst() {
        assertEquals(listOf(listOf("", "", "4"), listOf("3", "2", "1")), drawn(4, false, columns = 3))
        assertEquals(listOf(listOf("4", "", ""), listOf("1", "2", "3")), drawn(4, true, columns = 3))
        assertEquals(listOf("4", "3", "2", "1"), drawn(6, false, columns = 4).last())
        assertEquals(listOf("", "", "6", "5"), drawn(6, false, columns = 4).first())
        assertEquals(listOf("5", "6", "", ""), drawn(6, true, columns = 4).first())
    }

    @Test fun everyColumnCountIsTheHandOrderRule() {
        // Same answer as HandOrder for every grid size, so the grid is not a second copy of the rule.
        for (columns in 2..10) {
            for (count in 1..25) {
                for (left in listOf(false, true)) {
                    val expected = HandOrder.rows((1..count).map { it.toString() }, columns, left)
                    assertEquals("columns=$columns count=$count left=$left", expected, drawn(count, left, columns).map { r -> r.filter { it.isNotEmpty() } })
                    // Every drawn cell sits where HandOrder.slotOf puts it.
                    if (columns == 2) continue // a lone card spans its row here, as it did before grid sizes
                    val cells = drawn(count, left, columns).flatten()
                    for ((slot, name) in cells.withIndex()) {
                        if (name.isEmpty()) continue
                        assertEquals(slot, HandOrder.slotOf(name.toInt() - 1, count, columns, left))
                    }
                }
            }
        }
    }

    @Test fun tileCornersAreLargeOnlyOnTheBlocksOuterCorners() {
        val rows = gridRows(listOf("1", "2", "3", "4"), { false }, columns = 3)
        assertEquals(listOf(big(tl = true, tr = true)), tileCorners(rows, 1))
        assertEquals(listOf(big(br = true), big(), big(tl = true, bl = true)), tileCorners(rows, 0))
        // Left-handed draws the mirror image: card 1 bottom-left with its large corner there.
        val left = tileCells(rows[0] as GridRow.Tiles<String>, tileCorners(rows, 0), 3, leftHanded = true)
        assertEquals(listOf("1", "2", "3"), left.map { it?.item })
        assertEquals(big(bl = true), left[0]?.corners)
        assertEquals(big(tr = true, br = true), left[2]?.corners)
    }

    @Test fun tileIconsSitOnTheThumbSideLikeOneColumn() {
        val rows = gridRows(listOf("1", "2", "3"), { false }, columns = 3)
        val tiles = rows[0] as GridRow.Tiles<String>
        assertEquals(true, tileCells(tiles, tileCorners(rows, 0), 3, leftHanded = false).all { it?.iconOnRight == true })
        assertEquals(true, tileCells(tiles, tileCorners(rows, 0), 3, leftHanded = true).all { it?.iconOnRight == false })
    }

    @Test fun gridPairOrderIsTheHandOrderRule() {
        // Same answer as HandOrder for a 2-column grid, so the grid is not a second copy of the rule.
        for (left in listOf(false, true)) {
            assertEquals(HandOrder.rows(listOf("1", "2", "3", "4"), 2, left), drawn(4, left))
        }
    }

    @Test fun iconsStayOnTheOuterEdgesForBothHands() {
        val row = GridRow.Pair("1", "2")
        val corners = RowCorners(left = big(bl = true), right = big(br = true))
        val right = pairCells(row, corners, leftHanded = false)
        assertEquals(PairCell("2", big(bl = true), iconOnRight = false), right[0])
        assertEquals(PairCell("1", big(br = true), iconOnRight = true), right[1])
        val left = pairCells(row, corners, leftHanded = true)
        assertEquals(PairCell("1", big(bl = true), iconOnRight = false), left[0])
        assertEquals(PairCell("2", big(br = true), iconOnRight = true), left[1])
    }

    @Test fun cornersMirrorWithTheLayout() {
        // 4 cards, right-handed: the bottom-right card (1) has only its bottom-right corner large.
        // Left-handed it is bottom-left, with only its bottom-left corner large.
        val rows = gridRows(listOf("1", "2", "3", "4"), { false })
        val bottom = pairCells(rows[0] as GridRow.Pair<String>, gridCorners(rows, 0), leftHanded = true)
        assertEquals(big(bl = true), bottom[0]!!.corners)
        assertEquals(big(br = true), bottom[1]!!.corners)
        val top = pairCells(rows[1] as GridRow.Pair<String>, gridCorners(rows, 1), leftHanded = true)
        assertEquals(big(tl = true), top[0]!!.corners)
        assertEquals(big(tr = true), top[1]!!.corners)
    }

    @Test fun mirroringTwiceIsTheIdentity() {
        val c = big(tl = true, br = true)
        assertEquals(big(tr = true, bl = true), c.mirrored())
        assertEquals(c, c.mirrored().mirrored())
        assertEquals(CardCorners.All, CardCorners.All.mirrored())
    }

    @Test fun aPairWithNoSecondCardLeavesTheOtherColumnEmpty() {
        val cells = pairCells(GridRow.Pair("1", null), RowCorners(null, CardCorners.All), leftHanded = true)
        assertEquals("1", cells[0]!!.item)
        assertNull(cells[1])
        val right = pairCells(GridRow.Pair("1", null), RowCorners(null, CardCorners.All), leftHanded = false)
        assertNull(right[0])
        assertEquals("1", right[1]!!.item)
    }

    @Test fun searchBarButtonIsOnTheThumbSide() {
        assertEquals(listOf(SearchBarPart.Pill, SearchBarPart.Button), searchBarOrder(leftHanded = false))
        assertEquals(listOf(SearchBarPart.Button, SearchBarPart.Pill), searchBarOrder(leftHanded = true))
    }

    @Test fun searchBarOuterCornersMirrorToo() {
        assertEquals(big(tl = true, bl = true), searchBarCorners(SearchBarPart.Pill, leftHanded = false))
        assertEquals(big(tr = true, br = true), searchBarCorners(SearchBarPart.Pill, leftHanded = true))
        assertEquals(big(tr = true, br = true), searchBarCorners(SearchBarPart.Button, leftHanded = false))
        assertEquals(big(tl = true, bl = true), searchBarCorners(SearchBarPart.Button, leftHanded = true))
        assertEquals(cardCorners(false, false, left = true, right = false), searchBarCorners(SearchBarPart.Button, leftHanded = false).mirrored().mirrored())
    }

    @Test fun searchAppsRowStartsAtTheThumb() {
        // The search apps bar draws HandOrder.arrange(apps): item 1 is rightmost for right-handed.
        assertEquals(listOf("c", "b", "a"), HandOrder.arrange(listOf("a", "b", "c"), leftHanded = false))
        assertEquals(listOf("a", "b", "c"), HandOrder.arrange(listOf("a", "b", "c"), leftHanded = true))
    }
}
