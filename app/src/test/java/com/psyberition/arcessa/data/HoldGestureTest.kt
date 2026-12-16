package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.HoldGesture.Action
import org.junit.Assert.assertEquals
import org.junit.Test

/** #92: long-press opens the menu; release keeps it; moving past the slop starts the drag. */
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

    @Test fun theHoldShowsTheMenuAndReleaseKeepsIt() {
        val g = HoldGesture()
        assertEquals(Action.SHOW_MENU, g.holdReached())
        assertEquals(Action.NONE, g.moved(pastSlop = false))
        assertEquals(Action.KEEP_MENU, g.released())
    }

    @Test fun movingPastTheSlopAfterTheHoldStartsTheDragThenDrops() {
        val g = HoldGesture()
        g.holdReached()
        assertEquals(Action.START_DRAG, g.moved(pastSlop = true))
        assertEquals(Action.DRAG_TO, g.moved(pastSlop = true))
        assertEquals(Action.DRAG_TO, g.moved(pastSlop = false))
        assertEquals(Action.DROP, g.released())
    }

    @Test fun cutShortDuringTheMenuKeepsItButDuringTheDragCancelsTheDrop() {
        val menu = HoldGesture()
        menu.holdReached()
        assertEquals(Action.KEEP_MENU, menu.cancelled())
        val drag = HoldGesture()
        drag.holdReached()
        drag.moved(pastSlop = true)
        assertEquals(Action.CANCEL_DROP, drag.cancelled())
    }
}
