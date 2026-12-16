package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #113: the full data path of a dock reorder. Only the dragged favorite and the one it lands on may change slot. */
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

    /** Reorder the favorite shown at [from] onto the slot shown at [to]; returns the stored slots after reload. */
    private fun reorder(stored: List<String>, from: Int, to: Int, gridSlots: Int, hidden: Set<String> = emptySet(), dynamic: Boolean = false): Pair<List<String?>, List<String>> {
        val content = drawn(stored, hidden, dynamic)
        val keys = List(maxOf(gridSlots, content.size)) { content.getOrNull(it) ?: (gap + it) }
        val isEmpty: (String) -> Boolean = { it.startsWith('\u0000') }
        val key = keys[from]
        val preview = Reorder.freePreview(keys, from, to, isEmpty)
        // During the hover only the two keys may have moved.
        assertMovedOnly(keys, preview, setOf(key, keys[to]), "preview")
        val dropped = Reorder.placeFree(keys, key, to, isEmpty)!!
        val items: List<String?> = dropped.map { it.takeUnless(isEmpty) }
        val saved = if (dynamic) DockSlots.packed(items) else items
        val after = DockSlots.applyReorder(Favorites.normalize(stored, none), saved, none, capacity = saved.size)
        return Pair(preview.map { it.takeUnless(isEmpty) }, after)
    }

    private fun assertMovedOnly(before: List<String?>, after: List<String?>, allowed: Set<String?>, what: String) {
        val n = maxOf(before.size, after.size)
        for (i in 0 until n) {
            val b = before.getOrNull(i); val a = after.getOrNull(i)
            if (b != a && b !in allowed) throw AssertionError("$what: slot $i changed $b -> $a; before=$before after=$after")
        }
    }

    @Test fun fixedSingleRowSwap() {
        val stored = listOf("a", "b", "c", "d", "e")
        val (_, after) = reorder(stored, 0, 3, 5)
        assertEquals(listOf("d", "b", "c", "a", "e"), after)
    }

    @Test fun twoRowDockSwapAcrossRows() {
        val stored = listOf("a", "b", "c", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6)
        assertEquals(listOf("e", "b", "c", "d", "a", "f"), after)
    }

    @Test fun twoRowDockSwapWithinTopRow() {
        val stored = listOf("a", "b", "c", "d", "e", "f")
        val (_, after) = reorder(stored, 3, 5, 6)
        assertEquals(listOf("a", "b", "c", "f", "e", "d"), after)
    }

    @Test fun dockWithGapMoveIntoGap() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 6)
        assertEquals(listOf(E, "b", "a", "d", "e", "f"), after)
    }

    @Test fun dockWithGapSwapPastGap() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6)
        assertEquals(listOf("e", "b", E, "d", "a", "f"), after)
    }

    @Test fun hiddenFavoriteInTheMiddleKeepsItsSlot() {
        val stored = listOf("a", "b", "h", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 4, 6, hidden = setOf("h"))
        assertEquals(listOf("e", "b", "h", "d", "a", "f"), after)
    }

    @Test fun hiddenFavoriteSwappedWithNeighbourOfItsSlot() {
        val stored = listOf("a", "b", "h", "d", "e", "f")
        val (_, after) = reorder(stored, 5, 1, 6, hidden = setOf("h"))
        assertEquals(listOf("a", "f", "h", "d", "e", "b"), after)
    }

    @Test fun dynamicSwapWithGapKeepsGapForLater() {
        val stored = listOf("a", "b", E, "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 5, dynamic = true)
                assertEquals(listOf("d", "b", E, "a", "e", "f"), after)
    }

    @Test fun dynamicSwap() {
        val stored = listOf("a", "b", "c", "d", "e", "f", "g")
        val (_, after) = reorder(stored, 0, 3, 7, dynamic = true)
        assertEquals(listOf("d", "b", "c", "a", "e", "f", "g"), after)
    }

    @Test fun dynamicSwapWithGapAndHidden() {
        val stored = listOf("a", "b", E, "h", "d", "e", "f")
        val (_, after) = reorder(stored, 0, 2, 5, hidden = setOf("h"), dynamic = true)
        // Dynamic shows a b d e f packed; dragging a onto d swaps them.
                // Dynamic shows a b d e f packed; dragging a (shown 0) onto d (shown 2) swaps them. Gaps and hidden stay where stored.
        assertEquals(listOf("d", "b", E, "h", "a", "e", "f"), after)
    }
}
