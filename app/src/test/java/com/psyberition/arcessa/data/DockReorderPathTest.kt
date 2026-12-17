package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #113 / #126: the full data path of a dock reorder, which inserts and shifts (#126) while gaps and hidden favorites keep their slots. */
class DockReorderPathTest {
    private val none = LinkState()
    private val E = DockSlots.EMPTY
    private val gap = "\u0000dock:"

    /** Stored slots -> what the dock draws (slot 0 first, null = empty or hidden). */
    private fun drawn(stored: List<String>, hidden: Set<String> = emptySet(), dynamic: Boolean = false): List<String?> {
        val slots = Favorites.normalize(stored, none).map { if (it == E || it in hidden) null else it }
        val content = DockSlots.content(slots)
        return if (dynamic) content.filterNotNull() else content
    }

    /**
     * Reorder the favorite shown at [from] onto the slot shown at [to]; returns the hover preview (as drawn)
     * and the stored slots after the drop and reload.
     */
    private fun reorder(stored: List<String>, from: Int, to: Int, gridSlots: Int, hidden: Set<String> = emptySet(), dynamic: Boolean = false): Pair<List<String?>, List<String>> {
        val content = drawn(stored, hidden, dynamic)
        val keys = List(maxOf(gridSlots, content.size)) { content.getOrNull(it) ?: (gap + it) }
        val isEmpty: (String) -> Boolean = { it.startsWith('\u0000') }
        val preview = Reorder.insertPreview(keys, from, to, isEmpty)
        // Onto another favorite the drop commits what the hover previewed; onto an empty slot nothing was previewed.
        val dropped = Reorder.insertShift(keys, from, to, isEmpty)
        if (!isEmpty(keys[to])) assertEquals("preview vs drop", dropped, preview)
        val items: List<String?> = dropped.map { it.takeUnless(isEmpty) }
        val saved = if (dynamic) DockSlots.packed(items) else items
        val after = DockSlots.applyReorder(Favorites.normalize(stored, none), saved, none, capacity = saved.size)
        return Pair(preview.map { it.takeUnless(isEmpty) }, after)
    }

    @Test fun fixedSingleRowInsert() {
        val stored = listOf("a", "b", "c", "d", "e")
        val (preview, after) = reorder(stored, 0, 3, 5)
        assertEquals(listOf("b", "c", "d", "a", "e"), after)
        assertEquals(after, preview)
    }

    @Test fun fixedSingleRowIssueExample() {
        // ABCDE, A to the middle (C) -> BCADE, not the old swap CBADE.
        val (_, after) = reorder(listOf("a", "b", "c", "d", "e"), 0, 2, 5)
        assertEquals(listOf("b", "c", "a", "d", "e"), after)
    }

    @Test fun fixedSingleRowBackwardInsert() {
        // E to B's place: A E B C D.
        val (_, after) = reorder(listOf("a", "b", "c", "d", "e"), 4, 1, 5)
        assertEquals(listOf("a", "e", "b", "c", "d"), after)
    }

    @Test fun twoRowDockInsertAcrossRows() {
        val stored = listOf("a", "b", "c", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6)
        assertEquals(listOf("b", "c", "d", "e", "a", "f"), after)
    }

    @Test fun twoRowDockInsertWithinTopRow() {
        val stored = listOf("a", "b", "c", "d", "e", "f")
        val (_, after) = reorder(stored, 3, 5, 6)
        assertEquals(listOf("a", "b", "c", "e", "f", "d"), after)
    }

    @Test fun twoRowDockBackwardInsertAcrossRows() {
        val stored = listOf("a", "b", "c", "d", "e", "f")
        val (_, after) = reorder(stored, 5, 1, 6)
        assertEquals(listOf("a", "f", "b", "c", "d", "e"), after)
    }

    @Test fun dockWithGapMoveIntoGap() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 6)
        assertEquals(listOf(E, "b", "a", "d", "e", "f"), after)
    }

    @Test fun dockWithGapInsertPastGap() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6)
        // The favorites shift among their own slots; the gap stays in slot 2.
        assertEquals(listOf("b", "d", E, "e", "a", "f"), after)
    }

    @Test fun dockWithGapBackwardInsertPastGap() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 5, 1, 6)
        assertEquals(listOf("a", "f", E, "b", "d", "e"), after)
    }

    @Test fun hiddenFavoriteInTheMiddleKeepsItsSlot() {
        val stored = listOf("a", "b", "h", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6, hidden = setOf("h"))
        assertEquals(listOf("b", "d", "h", "e", "a", "f"), after)
    }

    @Test fun hiddenFavoriteBetweenShiftedFavoritesKeepsItsSlot() {
        val stored = listOf("a", "b", "h", "d", "e", "f")
        val (_, after) = reorder(stored, 5, 1, 6, hidden = setOf("h"))
        assertEquals(listOf("a", "f", "h", "b", "d", "e"), after)
    }

    @Test fun dynamicInsertWithGapKeepsGapForLater() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 5, dynamic = true)
        assertEquals(listOf("b", "d", E, "a", "e", "f"), after)
    }

    @Test fun dynamicInsert() {
        val stored = listOf("a", "b", "c", "d", "e", "f", "g")
        val (_, after) = reorder(stored, 0, 3, 7, dynamic = true)
        assertEquals(listOf("b", "c", "d", "a", "e", "f", "g"), after)
    }

    @Test fun dynamicBackwardInsert() {
        val stored = listOf("a", "b", "c", "d", "e", "f", "g")
        val (_, after) = reorder(stored, 5, 1, 7, dynamic = true)
        assertEquals(listOf("a", "f", "b", "c", "d", "e", "g"), after)
    }

    @Test fun dynamicInsertWithGapAndHidden() {
        val stored = listOf("a", "b", E, "h", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 5, hidden = setOf("h"), dynamic = true)
        // Dynamic shows a b d e f packed; dragging a (shown 0) onto d (shown 2) inserts it there. Gaps and hidden stay where stored.
        assertEquals(listOf("b", "d", E, "h", "a", "e", "f"), after)
    }
}
