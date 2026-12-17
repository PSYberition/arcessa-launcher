package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #126: dock reorder inserts and shifts in order instead of swapping. */
class DockInsertShiftTest {
    private val gap = "_"
    private val empty: (String) -> Boolean = { it == gap }
    private fun l(s: String) = s.map { it.toString() }

    @Test fun issueExampleForward() {
        assertEquals(l("BCADE"), Reorder.insertShift(l("ABCDE"), 0, 2, empty))
    }

    @Test fun forwardToTheEnd() {
        assertEquals(l("BCDEA"), Reorder.insertShift(l("ABCDE"), 0, 4, empty))
    }

    @Test fun backwardToTheStart() {
        assertEquals(l("EABCD"), Reorder.insertShift(l("ABCDE"), 4, 0, empty))
    }

    @Test fun backwardToTheMiddle() {
        assertEquals(l("AEBCD"), Reorder.insertShift(l("ABCDE"), 4, 1, empty))
    }

    @Test fun neighboursJustTradePlaces() {
        assertEquals(l("ACBDE"), Reorder.insertShift(l("ABCDE"), 1, 2, empty))
        assertEquals(l("ACBDE"), Reorder.insertShift(l("ABCDE"), 2, 1, empty))
    }

    @Test fun sameSlotOrBadIndexesChangeNothing() {
        assertEquals(l("ABCDE"), Reorder.insertShift(l("ABCDE"), 2, 2, empty))
        assertEquals(l("ABCDE"), Reorder.insertShift(l("ABCDE"), -1, 2, empty))
        assertEquals(l("ABCDE"), Reorder.insertShift(l("ABCDE"), 0, 9, empty))
    }

    @Test fun gapsKeepTheirSlots() {
        // A B _ C D E: A to D's slot -> B C _ D A E
        assertEquals(l("BC_DAE"), Reorder.insertShift(l("AB_CDE"), 0, 4, empty))
        // backward: E to B's slot -> A E _ B C D
        assertEquals(l("AE_BCD"), Reorder.insertShift(l("AB_CDE"), 5, 1, empty))
    }

    @Test fun severalGapsAndTrailingEmptySlotsKeepTheirPlaces() {
        // slots: A _ B _ C D _ _  ; move A to C (slot 4) -> B _ C _ A D _ _
        assertEquals(l("B_C_AD__"), Reorder.insertShift(l("A_B_CD__"), 0, 4, empty))
        // move D (slot 5) to A -> D _ A _ B C _ _
        assertEquals(l("D_A_BC__"), Reorder.insertShift(l("A_B_CD__"), 5, 0, empty))
    }

    @Test fun dropOntoAnEmptySlotJustMovesThere() {
        assertEquals(l("_B_ACDE"), Reorder.insertShift(l("AB__CDE"), 0, 3, empty))
        assertEquals(l("_BA_CDE"), Reorder.insertShift(l("AB__CDE"), 0, 2, empty))
    }

    @Test fun hiddenFavoritesDrawnAsEmptySlotsKeepTheirSlots() {
        // A hidden favorite is drawn as an empty slot, exactly like a gap.
        assertEquals(l("BD_EAF"), Reorder.insertShift(l("AB_DEF"), 0, 4, empty))
    }

    @Test fun multiRowFollowsSlotOrder() {
        // 3 columns x 2 rows, slot order bottom row first: a b c / d e f. Move a across rows to e (slot 4).
        assertEquals(l("BCDEAF"), Reorder.insertShift(l("ABCDEF"), 0, 4, empty))
        // Move f back to b (slot 1).
        assertEquals(l("AFBCDE"), Reorder.insertShift(l("ABCDEF"), 5, 1, empty))
    }

    @Test fun dynamicPackedListIsAPlainMove() {
        assertEquals(Reorder.move(l("ABCDEFG"), 0, 3), Reorder.insertShift(l("ABCDEFG"), 0, 3, empty))
        assertEquals(Reorder.move(l("ABCDEFG"), 6, 2), Reorder.insertShift(l("ABCDEFG"), 6, 2, empty))
    }

    @Test fun previewMatchesTheDropOverAFavoriteAndMovesNothingOverAnEmptySlot() {
        val dock = l("AB_CDE")
        assertEquals(Reorder.insertShift(dock, 0, 4, empty), Reorder.insertPreview(dock, 0, 4, empty))
        assertEquals(dock, Reorder.insertPreview(dock, 0, 2, empty))
        assertEquals(dock, Reorder.insertPreview(dock, 0, 0, empty))
        assertEquals(dock, Reorder.insertPreview(dock, 0, null, empty))
    }

    @Test fun everyItemKeepsItsPlaceAmongTheOthersInOrder() {
        val dock = l("AB_C_DEF")
        for (from in dock.indices) for (to in dock.indices) {
            if (empty(dock[from]) || empty(dock[to]) || from == to) continue
            val out = Reorder.insertShift(dock, from, to, empty)
            assertEquals("same items", dock.sorted(), out.sorted())
            dock.indices.filter { empty(dock[it]) }.forEach { assertEquals("gap $it", gap, out[it]) }
            val others = { l: List<String> -> l.filter { it != gap && it != dock[from] } }
            assertEquals("$from->$to", others(dock), others(out))
            val places = dock.indices.filter { !empty(dock[it]) }
            // The dragged item ends up in the target's slot.
            assertEquals("$from->$to", dock[from], out[to])
        }
    }
}
