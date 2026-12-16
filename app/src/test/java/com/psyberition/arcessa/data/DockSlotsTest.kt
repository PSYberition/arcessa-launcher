package com.psyberition.arcessa.data

import com.psyberition.arcessa.ui.dockCorners
import com.psyberition.arcessa.ui.dockSlotCorners
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The dock as free slots: placement, swap, a removal leaving a gap, room, the upgrade migration and resizing. */
class DockSlotsTest {
    private val none = LinkState()
    private val E = DockSlots.EMPTY

    // ---- Placement (through HandOrder) ----

    @Test fun slotsArePlacedFromTheThumbCornerForBothHands() {
        // 3 columns x 2 rows. Slot 0 is the bottom row's thumb-side cell, slot 3 the cell above it.
        for (left in listOf(false, true)) {
            val thumbColumn = if (left) 0 else 2
            val p0 = SlotPlacement.place(0, 6, 3, 2, left, scrollOverflow = true)
            val p3 = SlotPlacement.place(3, 6, 3, 2, left, scrollOverflow = true)
            assertEquals(0, p0.row); assertEquals(thumbColumn, p0.column)
            assertEquals(1, p3.row); assertEquals(thumbColumn, p3.column)
        }
    }

    @Test fun aUShapeKeepsItsGapForBothHands() {
        // Items in the outer columns of the top row and all of the bottom row; the top row's middle slot stays empty.
        val stored = listOf("a", "b", "c", "d", E, "f")
        for (left in listOf(false, true)) {
            val cells = stored.indices.filter { stored[it] != E }.map { HomeGrid.cellOf(it, 3, left) }.toSet()
            assertFalse(HomeGrid.Cell(1, 1) in cells)
            assertEquals(5, cells.size)
        }
    }

    // ---- Removal leaves a gap ----

    @Test fun removingLeavesTheSlotEmptyAndNothingReflows() {
        val stored = listOf("app:a", "app:b", "app:c", "app:d")
        assertEquals(listOf("app:a", E, "app:c", "app:d"), DockSlots.remove(stored, "app:b", none))
        assertEquals(listOf(E, "app:b", "app:c", "app:d"), DockSlots.remove(stored, "app:a", none))
        // The last one just shortens the list; the empty slots after it are implied.
        assertEquals(listOf("app:a", "app:b", "app:c"), DockSlots.remove(stored, "app:d", none))
        assertEquals(listOf("app:a", "app:b"), DockSlots.remove(listOf("app:a", "app:b", "app:c", E), "app:c", none))
    }

    @Test fun addingFillsTheFirstEmptySlotElseTheEnd() {
        assertEquals(listOf("app:a", "app:n", "app:c"), DockSlots.add(listOf("app:a", E, "app:c"), "app:n", none))
        assertEquals(listOf("app:a", "app:b", "app:n"), DockSlots.add(listOf("app:a", "app:b"), "app:n", none))
        assertEquals(listOf("app:a", "app:b"), DockSlots.add(listOf("app:a", "app:b"), "app:a", none))
    }

    // ---- Swap and drops ----

    @Test fun swappingExchangesTwoSlotsAndNothingElseMoves() {
        val stored = listOf("a", "b", E, "d")
        assertEquals(listOf("b", "a", E, "d"), DockSlots.swap(stored, 0, 1))
        // Into an empty slot: it moves, its own slot is left empty.
        assertEquals(listOf("a", E, "b", "d"), DockSlots.swap(stored, 1, 2))
    }

    @Test fun droppingOnAnOccupiedSlotSwaps() {
        val stored = listOf("app:a", "app:b", "app:c")
        // The grid on screen after dragging a onto c: c takes a's slot.
        assertEquals(listOf("app:c", "app:b", "app:a"), DockSlots.apply(stored, listOf("app:c", "app:b", "app:a"), none))
    }

    @Test fun droppingIntoAGapMovesOnlyThatItem() {
        val stored = listOf("app:a", E, "app:c")
        assertEquals(listOf(E, "app:a", "app:c"), DockSlots.apply(stored, listOf(null, "app:a", "app:c"), none))
    }

    @Test fun aHiddenFavoriteIsNotStrandedByADrop() {
        // 4 slots on screen: a, a hidden app h (looks empty), b, and a free slot. A drop onto h's slot displaces it to the free one.
        val stored = listOf("app:a", "app:h", "app:b")
        val after = DockSlots.apply(stored, listOf("app:a", "app:new", "app:b", null), none)
        assertEquals(listOf("app:a", "app:new", "app:b", "app:h"), after)
    }

    @Test fun aDisplacedFavoriteStaysPastTheGridWhenEverySlotIsTaken() {
        val stored = listOf("app:a", "app:h")
        val after = DockSlots.apply(stored, listOf("app:a", "app:new"), none)
        assertEquals(listOf("app:a", "app:new", "app:h"), after)
    }

    // ---- Room ----

    @Test fun onlyTrulyEmptySlotsCountAsRoom() {
        // 4 visible slots: a, a hidden or unloaded favorite (it looks empty), and a real gap.
        val stored = listOf("app:a", "app:h", E, "app:b")
        assertEquals(3, DockSlots.usedCount(stored, none, 4))
        assertTrue(DockSlots.hasRoom(stored, none, 4))
        assertFalse(DockSlots.hasRoom(listOf("app:a", "app:h", "app:u", "app:b"), none, 4))
        // Past the grid doesn't take room.
        assertTrue(DockSlots.hasRoom(listOf("app:a", "app:b", E, "app:z"), none, 4))
        assertEquals(4, DockSlots.usedCount(listOf("a", "b", "c", "d", "e"), none, 4))
    }

    // ---- Upgrade migration ----

    private val keys = (0 until 9).map { "app:k$it" }

    /** The cell of each shown key before (packed, index in the shown order) and after the migration (its slot). */
    private fun cellsBefore(shown: List<String>, columns: Int, rows: Int, left: Boolean) =
        shown.mapIndexed { i, key -> key to SlotPlacement.place(i, shown.size, columns, rows, left, scrollOverflow = true) }.toMap()

    private fun cellsAfter(migrated: List<String>, shown: Set<String>, columns: Int, rows: Int, left: Boolean): Map<String, SlotPlacement.Pos> {
        val visible = migrated.map { it.takeIf { k -> k in shown } }
        val count = DockSlots.content(visible).size
        return migrated.withIndex().filter { it.value in shown }
            .associate { (i, key) -> key to SlotPlacement.place(i, count, columns, rows, left, scrollOverflow = true) }
    }

    @Test fun everyIconStaysInItsCellAfterTheUpgrade() {
        for (left in listOf(false, true)) for (rows in 1..3) for (columns in 3..5) for (n in 1..minOf(keys.size, columns * rows + 2)) for (hidden in listOf(-1, 0, 1, n - 1)) {
            val stored = keys.take(n)
            val hiddenKey = stored.getOrNull(hidden)
            val shown = stored.filter { it != hiddenKey }
            val migrated = DockSlots.fromPacked(stored, none) { it != hiddenKey }
            val before = cellsBefore(shown, columns, rows, left)
            val after = cellsAfter(migrated, shown.toSet(), columns, rows, left)
            assertEquals("left=$left rows=$rows columns=$columns n=$n hidden=$hidden", before, after)
            // Nothing is lost, and what wasn't shown follows the shown items.
            assertEquals(stored.toSet(), migrated.filter { it != E }.toSet())
            assertEquals(shown, migrated.take(shown.size))
        }
    }

    @Test fun anAutoOneRowDockKeepsItsColumnsAfterTheUpgrade() {
        // One row on Auto had as many columns as shown favorites; it still does.
        for (n in 1..6) {
            val migrated = DockSlots.fromPacked(keys.take(n), none) { true }
            assertEquals(n, DockGrid.of(DockSlots.content(migrated.map { it }).size, null, 5, 1).columns)
        }
        // A hidden favorite does not widen it: it follows the shown ones and looks empty.
        val migrated = DockSlots.fromPacked(listOf("app:a", "app:h", "app:b"), none) { it != "app:h" }
        assertEquals(listOf("app:a", "app:b", "app:h"), migrated)
        assertEquals(2, DockGrid.of(DockSlots.content(migrated.map { it.takeIf { k -> k != "app:h" } }).size, null, 5, 1).columns)
    }

    // ---- Grid geometry ----

    @Test fun theGridIsColumnsByRowsWithRowsDrawnOnlyUpToTheLastFilledOne() {
        // 2 rows of 4, favorites only in the bottom row: one row at rest, but every slot exists to drop on.
        val g = DockGrid.of(content = 3, fixedColumns = 4, perRow = 4, rows = 2)
        assertEquals(4, g.columns); assertEquals(8, g.slotCount); assertEquals(1, g.usedRows)
        // One in the top row makes the second row appear.
        assertEquals(2, DockGrid.of(6, 4, 4, 2).usedRows)
        // More than fit: the extra slots are the scrolling row's.
        assertEquals(10, DockGrid.of(10, 4, 4, 2).slotCount)
        assertEquals(2, DockGrid.of(10, 4, 4, 2).usedRows)
    }

    @Test fun oneAutoRowHasAsManyColumnsAsSlots() {
        val g = DockGrid.of(content = 4, fixedColumns = null, perRow = 5, rows = 1)
        assertEquals(4, g.columns); assertEquals(4, g.slotCount); assertEquals(1, g.usedRows)
        assertEquals(0, DockGrid.of(0, null, 5, 1).usedRows)
        // Several rows on Auto use what fits one row.
        assertEquals(5, DockGrid.of(3, null, 5, 2).columns)
    }

    @Test fun aChosenSizeOneRowHasEmptySlotsWithoutReflow() {
        val g = DockGrid.of(content = 1, fixedColumns = 4, perRow = 4, rows = 1)
        assertEquals(4, g.columns); assertEquals(4, g.slotCount)
    }

    // ---- Corners ----

    @Test fun cornersOfAPackedDockAreUnchanged() {
        for (left in listOf(false, true)) for (rows in 1..3) for (columns in 1..5) for (n in 0..(columns * rows + 3)) {
            assertEquals(
                "left=$left rows=$rows columns=$columns n=$n",
                dockCorners(n, columns, rows, left),
                dockSlotCorners(List(n) { true }, columns, rows, left),
            )
        }
    }

    @Test fun aGapBreaksTheGroup() {
        val packed = dockSlotCorners(listOf(true, true, true), 3, 1, leftHanded = false)
        val gap = dockSlotCorners(listOf(true, false, true), 3, 1, leftHanded = false)
        assertNotEquals(packed[0], gap[0])
        assertEquals(com.psyberition.arcessa.ui.CardCorners.All, gap[0])
        assertEquals(com.psyberition.arcessa.ui.CardCorners.All, gap[2])
    }

    // ---- Changing the size (#57) ----

    @Test fun shrinkingRowsMovesWhatNoLongerFitsToTheNextFreeSlotAtOnce() {
        // 3 columns x 2 rows: a b _ / d e f; back to 1 row. d, e and f are in the removed row; slot 2 is free.
        val stored = listOf("a", "b", E, "d", "e", "f")
        val after = DockSlots.resize(stored, 3, 3, 1, none)
        // d takes the free slot 2; e and f have none left, so they stay in the overflow behind the grid.
        assertEquals(listOf("a", "b", "d", "e", "f"), after)
        assertEquals(stored.filter { it != E }.toSet(), after.toSet())
        // d, e and f each changed slot: that is what the notice counts.
        assertEquals(3, GridResize.moved(listOf(stored), listOf(after)))
    }

    @Test fun shrinkingRowsKeepsWhatStillFitsWhereItWas() {
        val stored = listOf("a", E, "c", "d")
        assertEquals(listOf("a", E, "c", "d"), DockSlots.resize(stored, 4, 4, 1, none))
        assertEquals(0, GridResize.moved(listOf(stored), listOf(DockSlots.resize(stored, 4, 4, 1, none))))
    }

    @Test fun anItemInTheRemovedRowGoesToAFreeVisibleSlotBeforeAnyOverflow() {
        // The dock had 2 rows of 3 and an app in the top row; with a gap in the bottom row it moves there.
        val after = DockSlots.resize(listOf("a", E, "c", "x"), 3, 3, 1, none)
        assertEquals(listOf("a", "x", "c"), after)
    }

    @Test fun shrinkingColumnsKeepsRowAndThumbSideDistance() {
        // 4 columns to 3, one row: the 4th item doesn't fit and there's no free slot, so it overflows.
        assertEquals(listOf("a", "b", "c", "d"), DockSlots.resize(listOf("a", "b", "c", "d"), 4, 3, 1, none))
        // 2 rows x 4 -> 2 rows x 3: row 1's items keep their row.
        val stored = listOf("a", "b", "c", "d", "e", "f", "g", "h")
        val after = DockSlots.resize(stored, 4, 3, 2, none)
        assertEquals(setOf("a", "b", "c", "d", "e", "f", "g", "h"), after.toSet())
        assertEquals("e", after[3]); assertEquals("f", after[4]); assertEquals("g", after[5])
    }

    @Test fun growingTheDockMovesNothing() {
        val stored = listOf("a", E, "c", "d", "e")
        assertEquals(listOf("a", E, "c", "d", "e"), DockSlots.resize(stored, 4, 4, 2, none))
    }

    // ---- TalkBack moves (ScreenMoves, after #48) ----

    @Test fun talkBackMovesSwapWithTheSlotNextOnScreenIncludingEmptyOnes() {
        // 3 columns x 2 rows: a, gap, c in the bottom row; d above a.
        val stored = listOf("a", E, "c", "d")
        for (left in listOf(false, true)) {
            val moves = ScreenMoves.forSlot(0, 3, 6, left).associate { it.label to it.target }
            // Away from the thumb along the bottom row is "left" for right-handed, "right" for left-handed.
            val away = if (left) "Move right" else "Move left"
            val next = moves.getValue(away)
            assertEquals(1, next)
            // Into the empty neighbour: the item moves, its slot is left empty, nothing else moves.
            assertEquals(listOf(E, "a", "c", "d"), DockSlots.swap(stored, 0, next))
            // Up swaps with the slot above.
            assertEquals(3, moves.getValue("Move up"))
            assertEquals(listOf("d", E, "c", "a"), DockSlots.swap(stored, 0, 3))
        }
        // Swap with an occupied neighbour.
        val rightMoves = ScreenMoves.forSlot(2, 3, 6, leftHanded = true).associate { it.label to it.target }
        assertEquals(1, rightMoves.getValue("Move left"))
        assertEquals(listOf("a", "c", E, "d"), DockSlots.swap(stored, 2, 1))
    }

    @Test fun talkBackMovesStayOnScreenAtTheEdges() {
        // One row of 4 slots: left and right only.
        assertEquals(listOf("Move left", "Move right"), ScreenMoves.forSlot(1, 4, 4, true).map { it.label })
        // A corner of a 2-row dock: nothing past the thumb-side edge or below the bottom row.
        assertEquals(setOf("Move left", "Move up"), ScreenMoves.forSlot(0, 3, 6, false).map { it.label }.toSet())
    }

    // ---- Add to dock on a dock with gaps (#56 snackbar, slot room check) ----

    @Test fun aDockWithAGapThatLooksFullStillTakesAFavorite() {
        // 4 slots, 3 favorites and a gap left by a removal: 3 shown is not "full", the gap is room.
        val stored = listOf("app:a", E, "app:c", "app:d")
        assertEquals(3, DockSlots.usedCount(stored, none, 4))
        assertTrue(DockSlots.hasRoom(stored, none, 4))
        assertEquals(listOf("app:a", "app:new", "app:c", "app:d"), Favorites.add(stored, "app:new", none))
        // Without the gap it is full, and adding is what the "Favorites are full" snackbar answers.
        val full = listOf("app:a", "app:b", "app:c", "app:d")
        assertFalse(DockSlots.hasRoom(full, none, 4))
        // A hidden favorite holds its slot, so it is not room either.
        assertFalse(DockSlots.hasRoom(listOf("app:a", "app:h", "app:c", "app:d"), none, 4))
    }

    @Test fun aFullFixedDockIsFullEvenWhenMoreColumnsFit() {
        // A fixed 4 x 2 dock on a screen where 5 fit a row: 8 slots, not max(5, 4) x 2 = 10.
        val capacity = DockRows.capacity(DockRows.columns(chosen = 4, fit = 5), rows = 2)
        assertEquals(8, capacity)
        val full = (1..8).map { "app:a$it" }
        // addFavorite shows "Favorites are full" exactly when there is no room.
        assertFalse(DockSlots.hasRoom(full, none, capacity))
        // A gap in it is still room.
        assertTrue(DockSlots.hasRoom(full.take(7) + E, none, capacity))
        // A fixed size wider than what fits keeps its own columns.
        assertEquals(12, DockRows.capacity(DockRows.columns(chosen = 6, fit = 5), rows = 2))
    }

    @Test fun anAutoDockCountsWhatFitsAsBefore() {
        assertEquals(5, DockRows.columns(chosen = null, fit = 5))
        assertEquals(10, DockRows.capacity(DockRows.columns(chosen = null, fit = 5), rows = 2))
        assertEquals(5, DockRows.capacity(DockRows.columns(chosen = null, fit = 5), rows = 1))
        val ten = (1..10).map { "app:a$it" }
        assertFalse(DockSlots.hasRoom(ten, none, DockRows.capacity(DockRows.columns(null, 5), 2)))
        assertTrue(DockSlots.hasRoom(ten.take(9), none, DockRows.capacity(DockRows.columns(null, 5), 2)))
    }

    // ---- Auto rows (#56 dock_rows_auto) with the slot model ----

    @Test fun autoRowsUsesAsManyRowsAsFitAndOverflowFollowsTheResizeRule() {
        assertEquals(3, DockRows.effective(chosen = 1, auto = true, max = 3))
        assertEquals(1, DockRows.effective(chosen = 1, auto = false, max = 3))
        // 3 rows of 3 with items up high; Auto off and back to 1 row: what no longer fits moves to free slots.
        val stored = listOf("a", E, "c", "d", E, E, "g")
        val after = DockSlots.resize(stored, 3, 3, 1, none)
        assertEquals(listOf("a", "d", "c", "g"), after)
        assertEquals(setOf("a", "c", "d", "g"), after.toSet())
        // Turning Auto on (1 row to 3) grows the grid and moves nothing.
        assertEquals(stored, DockSlots.resize(stored, 3, 3, 3, none))
    }

    // ---- Regression: shrinking 4x2 to 4x1 must keep every favorite reachable (#58 review) ----

    @Test fun shrinkingFourByTwoToFourByOneKeepsEveryFavoriteInTheDrawnSlots() {
        for (left in listOf(false, true)) {
            // 4x2, U shape: bottom row full (b0..b3), top row Contacts and Calendar in its outer cells, gaps between.
            val stored = listOf("b0", "b1", "b2", "b3", "calendar", E, E, "contacts")
            val after = DockSlots.resize(stored, 4, 4, 1, none)
            // Nothing is lost.
            assertEquals(stored.filter { it != E }.toSet(), after.filter { it != E }.toSet())
            // What the UI draws (DockSlots.drawn, the function LauncherPages uses): every favorite is in it.
            val drawn = DockSlots.drawn(after)
            assertTrue(drawn.containsAll(listOf("b0", "b1", "b2", "b3", "calendar", "contacts")))
            // And each drawn slot is placed somewhere the grid lays out: a fixed cell, or the scrolling overflow row.
            val grid = DockGrid.of(drawn.size, fixedColumns = 4, perRow = 4, rows = 1)
            assertEquals(4, grid.columns)
            assertEquals(drawn.size, grid.slotCount)
            drawn.forEachIndexed { i, key ->
                if (key == null) return@forEachIndexed
                val pos = SlotPlacement.place(i, drawn.size, grid.columns, 1, left, scrollOverflow = true)
                assertTrue(pos.column >= 0 && (!pos.scrolls || pos.column < drawn.size))
            }
            // The top row is the scrolling overflow row, so the items past the 4 cells are reached by scrolling.
            val contactsAt = drawn.indexOf("contacts")
            assertTrue(SlotPlacement.place(contactsAt, drawn.size, 4, 1, left, scrollOverflow = true).scrolls)
        }
    }

    @Test fun drawnSlotsAreNeverCappedBelowTheLastFilledOne() {
        val slots = listOf("a", "b", "c", "d", "e", null, "g", null, null)
        assertEquals(listOf("a", "b", "c", "d", "e", null, "g"), DockSlots.drawn(slots))
        assertEquals(emptyList<String>(), DockSlots.drawn(listOf(null, null)))
    }
}
