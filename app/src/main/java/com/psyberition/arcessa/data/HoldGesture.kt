package com.psyberition.arcessa.data

/**
 * Press, hold, release or drag on an item (#92, #118). Before the long-press time a lift of the finger is a
 * tap and moving past the touch slop leaves the gesture to scrolling. At the long-press time the hold
 * registers: the item gives a cue (haptic, lift) but no menu opens yet, so a hold that turns into a drag
 * never flashes the menu. Then:
 * - letting go without moving past the slop opens the menu;
 * - moving past the slop starts the drag from where the finger is, and no menu is shown;
 * - letting go during the drag drops it.
 * A gesture cut short opens no menu; during a drag it cancels the drop.
 * Pure, so it is unit tested; the pointer loops of the dock, Home, the drawer and search feed it.
 */
class HoldGesture {
    enum class Phase { BEFORE_HOLD, HELD, DRAGGING, ENDED }

    /** What the caller does after an event. */
    enum class Action {
        NONE,
        TAP,
        /** The long-press time passed: the hold registered. Give the cue (haptic, lift); don't open the menu. */
        HOLD_REGISTERED,
        /** Moved past the slop after the hold registered: start the drag. */
        START_DRAG,
        DRAG_TO,
        /** Let go after the hold without moving past the slop: open the menu (and end the lift). */
        SHOW_MENU,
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
        phase = Phase.HELD
        return Action.HOLD_REGISTERED
    }

    /** The finger is still down, [pastSlop] when it is farther from the press than the touch slop. */
    fun moved(pastSlop: Boolean): Action = when (phase) {
        Phase.BEFORE_HOLD -> if (pastSlop) { phase = Phase.ENDED; Action.ABANDON } else Action.NONE
        Phase.HELD -> if (pastSlop) { phase = Phase.DRAGGING; Action.START_DRAG } else Action.NONE
        Phase.DRAGGING -> Action.DRAG_TO
        Phase.ENDED -> Action.NONE
    }

    /** The finger lifted. */
    fun released(): Action {
        val action = when (phase) {
            Phase.BEFORE_HOLD -> Action.TAP
            Phase.HELD -> Action.SHOW_MENU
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
            else -> Action.NONE
        }
        phase = Phase.ENDED
        return action
    }
}
