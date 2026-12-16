package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.HoldGesture.Action
import org.junit.Assert.assertEquals
import org.junit.Test

/** #92, #118: the hold registers with a cue; release without moving opens the menu; moving past the slop drags. */
class HoldGestureTest {
    @Test fun releaseBeforeTheHoldIsATap() {
        val g = HoldGesture()
        assertEquals(Action.NONE, g.moved(pastSlop = false))
        assertEquals(Action.TAP, g.released())
    }

    @Test fun slidingBeforeTheHoldIsLeftToScrolling() {
        val g = HoldGesture()
        assertEquals(Action.ABANDON, g.moved(pastSlop = true))
        assertEquals(Action.NONE, g.holdReached())
    }

    @Test fun theHoldOnlyRegistersAndReleaseOpensTheMenu() {
        val g = HoldGesture()
        assertEquals(Action.HOLD_REGISTERED, g.holdReached())
        assertEquals(Action.NONE, g.moved(pastSlop = false))
        assertEquals(Action.SHOW_MENU, g.released())
        assertEquals(Action.NONE, g.released())
    }

    @Test fun movingPastTheSlopAfterTheHoldStartsTheDragWithoutAMenuThenDrops() {
        val g = HoldGesture()
        g.holdReached()
        assertEquals(Action.START_DRAG, g.moved(pastSlop = true))
        assertEquals(Action.DRAG_TO, g.moved(pastSlop = true))
        assertEquals(Action.DRAG_TO, g.moved(pastSlop = false))
        assertEquals(Action.DROP, g.released())
    }

    @Test fun cutShortAfterTheHoldOpensNoMenuButDuringTheDragCancelsTheDrop() {
        val held = HoldGesture()
        held.holdReached()
        assertEquals(Action.NONE, held.cancelled())
        val drag = HoldGesture()
        drag.holdReached()
        drag.moved(pastSlop = true)
        assertEquals(Action.CANCEL_DROP, drag.cancelled())
    }
}
