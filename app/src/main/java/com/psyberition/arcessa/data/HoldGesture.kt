package com.psyberition.arcessa.data

/**
 * Press, hold, release or drag on an item (#92), the standard launcher way. Before the long-press time a
 * lift of the finger is a tap and moving past the touch slop leaves the gesture to scrolling. At the
 * long-press time the item lifts and its menu opens. Then:
 * - letting go without moving past the slop keeps the menu open;
 * - moving past the slop closes the menu and starts the drag from where the finger is;
 * - letting go during the drag drops it.
 * A gesture cut short before the drag starts keeps a menu that was opened; during a drag it cancels the drop.
 * Pure, so it is unit tested; the pointer loops of the dock, Home and the drawer feed it.
 */
class HoldGesture {
    enum class Phase { BEFORE_HOLD, MENU, DRAGGING, ENDED }

    /** What the caller does after an event. */
    enum class Action {
        NONE,
        TAP,
        /** The long-press time passed: lift the item and open its menu. */
        SHOW_MENU,
        /** Moved past the slop after the long-press: close the menu and start the drag. */
        START_DRAG,
        DRAG_TO,
        /** Let go without moving after the long-press: the menu stays, the lift ends. */
        KEEP_MENU,
        DROP,
        CANCEL_DROP,
        /** Cut short or slid away before the long-press: nothing to do. */
        ABANDON,
    }

    var phase = Phase.BEFORE_HOLD
        private set

    /** The long-press time passed without a lift or a slide. */
    fun holdReached(): Action {
        if (phase != Phase.BEFORE_HOLD) return Action.NONE
        phase = Phase.MENU
        return Action.SHOW_MENU
    }

    /** The finger is still down, [pastSlop] when it is farther from the press than the touch slop. */
    fun moved(pastSlop: Boolean): Action = when (phase) {
        Phase.BEFORE_HOLD -> if (pastSlop) { phase = Phase.ENDED; Action.ABANDON } else Action.NONE
        Phase.MENU -> if (pastSlop) { phase = Phase.DRAGGING; Action.START_DRAG } else Action.NONE
        Phase.DRAGGING -> Action.DRAG_TO
        Phase.ENDED -> Action.NONE
    }

    /** The finger lifted. */
    fun released(): Action {
        val action = when (phase) {
            Phase.BEFORE_HOLD -> Action.TAP
            Phase.MENU -> Action.KEEP_MENU
            Phase.DRAGGING -> Action.DROP
            Phase.ENDED -> Action.NONE
        }
        phase = Phase.ENDED
        return action
    }

    /** The gesture was cut short (the pointer was lost, the list changed). */
    fun cancelled(): Action {
        val action = when (phase) {
            Phase.DRAGGING -> Action.CANCEL_DROP
            Phase.MENU -> Action.KEEP_MENU
            else -> Action.NONE
        }
        phase = Phase.ENDED
        return action
    }
}
