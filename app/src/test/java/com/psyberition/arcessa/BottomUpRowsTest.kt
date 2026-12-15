package com.psyberition.arcessa

import com.psyberition.arcessa.ui.GridRow
import com.psyberition.arcessa.ui.gridRows
import com.psyberition.arcessa.ui.visualRowsTopToBottom
import org.junit.Assert.assertEquals
import org.junit.Test

class BottomUpRowsTest {
    @Test fun pairsFillBottomRowRightToLeft() {
        val rows = gridRows(listOf("1", "2", "3", "4"), { false })
        assertEquals(listOf(GridRow.Pair("1", "2"), GridRow.Pair("3", "4")), rows)
    }

    @Test fun loneLastItemKeepsTheThumbColumn() {
        assertEquals(listOf(GridRow.Pair("1", "2"), GridRow.Pair("3", null)), gridRows(listOf("1", "2", "3"), { false }))
    }

    @Test fun singleCardKeepsTheThumbColumn() {
        assertEquals(listOf(GridRow.Pair("1", null)), gridRows(listOf("1"), { false }))
    }

    @Test fun headersTakeAFullRowAndALoneCardBeforeOrAfterOneKeepsItsColumn() {
        val rows = gridRows(listOf("a", "b", "c", "H", "d"), { it == "H" })
        assertEquals(listOf(GridRow.Pair("a", "b"), GridRow.Pair("c", null), GridRow.Full("H"), GridRow.Pair("d", null)), rows)
    }

    @Test fun loneCardBeforeAHeaderKeepsItsColumnToo() {
        val rows = gridRows(listOf("a", "H", "b", "c", "d"), { it == "H" })
        assertEquals(listOf(GridRow.Pair("a", null), GridRow.Full("H"), GridRow.Pair("b", "c"), GridRow.Pair("d", null)), rows)
    }

    @Test fun threeOrMoreColumnsMakeTileRows() {
        assertEquals(
            listOf(GridRow.Tiles(listOf("1", "2", "3")), GridRow.Tiles(listOf("4"))),
            gridRows(listOf("1", "2", "3", "4"), { false }, columns = 3),
        )
        assertEquals(
            listOf(GridRow.Tiles(listOf("a")), GridRow.Full("H"), GridRow.Tiles(listOf("b", "c", "d", "e")), GridRow.Tiles(listOf("f"))),
            gridRows(listOf("a", "H", "b", "c", "d", "e", "f"), { it == "H" }, columns = 4),
        )
    }

    @Test fun oneColumnStaysOneCardPerRowAndTwoStaysPairs() {
        // The classic layouts are unchanged by the grid size setting.
        val items = (1..5).map { it.toString() }
        assertEquals(items.map { GridRow.Single(it) }, gridRows(items, { false }, columns = 1))
        assertEquals(gridRows(items, { false }), gridRows(items, { false }, columns = 2))
    }

    @Test fun evenCountsHaveNoSpanningItem() {
        assertEquals(listOf(GridRow.Pair("1", "2")), gridRows(listOf("1", "2"), { false }))
    }

    @Test fun bottomUpListShowsTheLoneCardInTheTopRow() {
        // Five search results fill bottom-up: the lone fifth card is in the top row on screen.
        val topToBottom = visualRowsTopToBottom(gridRows(listOf("1", "2", "3", "4", "5")), bottomUp = true)
        assertEquals(listOf(GridRow.Pair("5", null), GridRow.Pair("3", "4"), GridRow.Pair("1", "2")), topToBottom)
    }

    @Test fun topDownListShowsTheLoneCardInTheLastRow() {
        val topToBottom = visualRowsTopToBottom(gridRows(listOf("1", "2", "3", "4", "5")), bottomUp = false)
        assertEquals(listOf(GridRow.Pair("1", "2"), GridRow.Pair("3", "4"), GridRow.Pair("5", null)), topToBottom)
    }

    @Test fun singleColumnGivesEveryCardItsOwnRow() {
        assertEquals(
            listOf(GridRow.Single("1"), GridRow.Single("2"), GridRow.Single("3")),
            gridRows(listOf("1", "2", "3"), { false }, columns = 1),
        )
    }

    @Test fun singleColumnKeepsHeadersFullWidth() {
        assertEquals(
            listOf(GridRow.Single("a"), GridRow.Full("H"), GridRow.Single("b"), GridRow.Single("c")),
            gridRows(listOf("a", "H", "b", "c"), { it == "H" }, columns = 1),
        )
    }
}
