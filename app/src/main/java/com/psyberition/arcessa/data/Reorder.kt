package com.psyberition.arcessa.data

/** The place of one slot, in any one coordinate space (the caller picks it, for example the screen). */
class SlotRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    fun contains(x: Float, y: Float): Boolean = x >= left && x < right && y >= top && y < bottom
}

/**
 * The rules of drag-and-drop reordering, as plain functions so they are unit tested and reusable by
 * any row or grid of slots (the favorites dock, a free-arranged home grid). Slots are numbered in
 * drawing order; geometry always describes slots by number, never by which item sits in them, so
 * reflowing items while one is dragged cannot make the target flicker.
 */
object Reorder {
    /** [list] with the item at [from] moved so it ends up at [to]; the ones between shift by one. Bad indexes change nothing. */
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        return list.toMutableList().also { it.add(to, it.removeAt(from)) }
    }

    /**
     * The slot a drag at ([x], [y]) is over: the one containing the point, otherwise the one whose
     * centre is nearest (the gaps between slots belong to their neighbours). Null when there are no slots.
     */
    fun slotAt(x: Float, y: Float, slots: List<SlotRect>): Int? {
        if (slots.isEmpty()) return null
        slots.indexOfFirst { it.contains(x, y) }.let { if (it >= 0) return it }
        return slots.indices.minBy { i ->
            val dx = slots[i].centerX - x
            val dy = slots[i].centerY - y
            dx * dx + dy * dy
        }
    }

    /** The slot a press at ([x], [y]) lands on, only when it is really inside one (a press in a gap hits nothing). */
    fun slotHit(x: Float, y: Float, slots: List<SlotRect>): Int? =
        slots.indexOfFirst { it.contains(x, y) }.takeIf { it >= 0 }

    /**
     * Whether a drag at ([x], [y]) is outside the area that counts as dropping on the list: the box
     * [left],[top],[right],[bottom] grown by [margin] on every side. Dropping outside cancels the move.
     */
    fun isOutside(x: Float, y: Float, left: Float, top: Float, right: Float, bottom: Float, margin: Float): Boolean =
        x < left - margin || x > right + margin || y < top - margin || y > bottom + margin
}
