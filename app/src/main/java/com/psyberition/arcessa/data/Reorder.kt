package com.psyberition.arcessa.data

import androidx.compose.ui.unit.IntOffset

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

    /** [list] with the items at [from] and [to] swapped; nothing else moves (a free grid). Bad indexes change nothing. */
    fun <T> swap(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices || to !in list.indices || from == to) return list
        return list.toMutableList().also { val a = it[from]; it[from] = it[to]; it[to] = a }
    }

    /**
     * [slots] (a free grid, one key per slot) after dropping [key] on slot [target]: an item already in the
     * grid swaps with what is there (an empty slot just moves); a new one (or one trailing past the grid)
     * takes the slot, which must be empty for it. Nothing else moves.
     */
    fun <T> place(slots: List<T>, key: T, target: Int): List<T> {
        if (target !in slots.indices) return slots
        val from = slots.indexOf(key)
        if (from >= 0) return swap(slots, from, target)
        return slots.toMutableList().also { it[target] = key }
    }

    /**
     * The live preview of a free-grid drag (#95): while the item from slot [from] hovers over slot [target] that
     * holds another item, that item moves aside into [from] (the swap a drop there makes); over an empty slot, its
     * own slot or nowhere ([target] null), nothing moves. Only the drop commits it.
     */
    fun <T> freePreview(slots: List<T>, from: Int, target: Int?, isEmpty: (T) -> Boolean): List<T> {
        if (target == null || target == from || from !in slots.indices || target !in slots.indices) return slots
        if (isEmpty(slots[target])) return slots
        return swap(slots, from, target)
    }

    /**
     * [slots] (a free grid, one key per slot) with the item in slot [from] inserted at slot [to] (#126): the
     * items in the occupied slots between [from] and [to] each shift one occupied slot toward [from], so their
     * relative order is kept (A B C D E with A moved to C's slot gives B C A D E, not C B A D E). Empty slots
     * between them keep their places. Dropping onto an empty slot just moves the item there, as [swap] does.
     * Bad indexes change nothing.
     */
    fun <T> insertShift(slots: List<T>, from: Int, to: Int, isEmpty: (T) -> Boolean): List<T> {
        if (from !in slots.indices || to !in slots.indices || from == to) return slots
        if (isEmpty(slots[from]) || isEmpty(slots[to])) return swap(slots, from, to)
        val places = slots.indices.filter { !isEmpty(slots[it]) }
        val moved = move(places.map { slots[it] }, places.indexOf(from), places.indexOf(to))
        return slots.toMutableList().also { next -> places.forEachIndexed { i, place -> next[place] = moved[i] } }
    }

    /**
     * The live preview of a dock drag (#126, replacing the #95 swap preview): while the item from slot [from]
     * hovers over a slot that holds another item, the items insert-shift as the drop will ([insertShift]); over
     * an empty slot, its own slot or nowhere ([target] null), nothing moves. Only the drop commits it.
     */
    fun <T> insertPreview(slots: List<T>, from: Int, target: Int?, isEmpty: (T) -> Boolean): List<T> {
        if (target == null || target == from || from !in slots.indices || target !in slots.indices) return slots
        if (isEmpty(slots[target])) return slots
        return insertShift(slots, from, target, isEmpty)
    }

    /**
     * [place] for a free grid that never loses an item (#90). Home holds one copy of each item, so a key already
     * in [slots] moves there and the item it lands on takes its old slot (a swap). A key new to the grid takes
     * [target] when it is empty; when [target] holds an item, that item moves to the empty slot nearest to it
     * ([distance] between two slot numbers; by default how far apart they are in the list) instead of being
     * overwritten. Null when there is no empty slot for it: the drop can't happen without losing something.
     */
    fun <T> placeFree(
        slots: List<T>,
        key: T,
        target: Int,
        isEmpty: (T) -> Boolean,
        distance: (Int, Int) -> Float = { a, b -> kotlin.math.abs(a - b).toFloat() },
    ): List<T>? {
        if (target !in slots.indices) return null
        val from = slots.indexOf(key)
        if (from >= 0) return swap(slots, from, target)
        if (isEmpty(slots[target])) return slots.toMutableList().also { it[target] = key }
        val free = slots.indices.filter { it != target && isEmpty(slots[it]) }.minByOrNull { distance(target, it) } ?: return null
        return slots.toMutableList().also { it[free] = slots[target]; it[target] = key }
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

    /**
     * Whether [key] moves to a new slot without easing there (issue #47: no animation for an action the
     * user already made). True for the slot in the user's hand, and for [dropped], the slot the user just
     * put down, which lands exactly where it was released. Every other slot eases: the ones a drag pushes
     * aside, the one a swap displaces, and moves made by the screen reader's Move actions.
     */
    fun <T> snapsIntoPlace(key: T, lifted: T?, dropped: T?): Boolean = key == lifted || (dropped != null && key == dropped)

    /**
     * Whether the slot put down eases from the finger to its slot afterwards. Only when the drag was
     * cancelled or ended outside, so it goes back: a drop the user finished inside the list stays put.
     */
    fun settlesAfterDrop(cancel: Boolean, outside: Boolean): Boolean = cancel || outside

    /**
     * How a lifted slot ends up once it is put down. Decided from the release as it happened, before the
     * drag state is cleared, so the release path can't read a flag that was already reset.
     */
    enum class Release { SNAP, SETTLE_BACK, REMOVE }

    /**
     * The release of a lifted slot: [REMOVE] when it was let go outside a list that removes on drop (not
     * an external drag, not [cancel]); otherwise [SETTLE_BACK] when the drag was cancelled or ended
     * outside, so the slot eases home; otherwise [SNAP], a drop the user finished inside the list, which
     * lands where it was released.
     */
    fun release(cancel: Boolean, outside: Boolean, external: Boolean, removesOutside: Boolean): Release = when {
        !external && !cancel && outside && removesOutside -> Release.REMOVE
        settlesAfterDrop(cancel, outside) -> Release.SETTLE_BACK
        else -> Release.SNAP
    }

    /**
     * How far a slot is drawn from where it is laid out: nothing for a snapping slot (lifted, or just
     * dropped), which is drawn in its laid-out slot in the very frame it gets there, and nothing before
     * its first placement. Otherwise the rest of its ease from [animated] to [target].
     */
    fun placementShift(snap: Boolean, ready: Boolean, animated: IntOffset, target: IntOffset?): IntOffset =
        if (snap || !ready || target == null) IntOffset.Zero else animated - target
}
