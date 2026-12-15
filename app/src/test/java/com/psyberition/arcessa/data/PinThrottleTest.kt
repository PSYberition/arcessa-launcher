package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinThrottleTest {
    private val sec = 1_000L

    /** Feeds [n] wrong PINs, each [gap] ms apart on every clock, and returns the final state and time. */
    private fun wrongTries(start: ThrottleState, n: Int, t0: Long, gap: Long = 1 * sec, boot: Int = 7): Pair<ThrottleState, Long> {
        var state = start
        var t = t0
        repeat(n) {
            state = PinThrottle.afterWrong(state, wallNow = 1_000_000 + t, elapsedNow = t, bootCount = boot)
            t += gap
        }
        return state to t
    }

    @Test fun theFirstFourWrongPinsAreFree() {
        val (state, t) = wrongTries(ThrottleState(), 4, t0 = 0)
        assertEquals(4, state.failures)
        assertEquals(0L, PinThrottle.remainingMs(state, 1_000_000 + t, t, 7))
    }

    @Test fun theFifthWrongPinStartsThirtySeconds() {
        val (state, t) = wrongTries(ThrottleState(), 5, t0 = 0)
        assertEquals(30 * sec, state.waitMs)
        // 5 tries at t = 0..4 s; the last one at 4 s started the wait, so now (5 s) 29 s are left.
        assertEquals(29 * sec, PinThrottle.remainingMs(state, 1_000_000 + t, t, 7))
    }

    @Test fun theWaitCountsDownAndEnds() {
        val (state, _) = wrongTries(ThrottleState(), 5, t0 = 0, gap = 0)
        assertEquals(30 * sec, PinThrottle.remainingMs(state, 1_000_000, 0, 7))
        assertEquals(10 * sec, PinThrottle.remainingMs(state, 1_000_000 + 20 * sec, 20 * sec, 7))
        assertEquals(0L, PinThrottle.remainingMs(state, 1_000_000 + 30 * sec, 30 * sec, 7))
        assertEquals(0L, PinThrottle.remainingMs(state, 1_000_000 + 99 * sec, 99 * sec, 7))
    }

    @Test fun eachFurtherFailedRoundDoublesUpToFiveMinutes() {
        val waits = (1..8).map { PinThrottle.waitForRound(it) / sec }
        assertEquals(listOf(30L, 60L, 120L, 240L, 300L, 300L, 300L, 300L), waits)
    }

    @Test fun afterTheWaitFiveMoreWrongPinsStartTheNextRound() {
        var state = wrongTries(ThrottleState(), 5, t0 = 0, gap = 0).first
        // wait is over at t = 40 s; four more wrong PINs are free, the fifth starts 60 s.
        val (four, t4) = wrongTries(state, 4, t0 = 40 * sec, gap = 0)
        assertEquals(0L, PinThrottle.remainingMs(four, 1_000_000 + t4, t4, 7))
        val (five, t5) = wrongTries(four, 1, t0 = 40 * sec, gap = 0)
        assertEquals(10, five.failures)
        assertEquals(60 * sec, five.waitMs)
        assertEquals(60 * sec, PinThrottle.remainingMs(five, 1_000_000 + t5, t5, 7))
        state = five
        assertEquals(60 * sec, state.waitMs)
    }

    @Test fun aRightPinResetsTheCount() {
        val (state, _) = wrongTries(ThrottleState(), 4, t0 = 0)
        // The store saves a fresh ThrottleState() on success: four more wrong PINs are free again.
        val (again, t) = wrongTries(ThrottleState(), 4, t0 = 100 * sec)
        assertEquals(4, state.failures)
        assertEquals(4, again.failures)
        assertEquals(0L, PinThrottle.remainingMs(again, 1_000_000 + t, t, 7))
    }

    @Test fun movingTheDateForwardDoesNotShortenAWaitWithoutAReboot() {
        val (state, _) = wrongTries(ThrottleState(), 5, t0 = 0, gap = 0)
        val wallJump = 1_000_000 + 3_600 * sec
        assertEquals(25 * sec, PinThrottle.remainingMs(state, wallJump, 5 * sec, 7))
    }

    @Test fun movingTheDateBackNeverShortensAWaitAfterAReboot() {
        val (state, _) = wrongTries(ThrottleState(), 5, t0 = 50_000 * sec, gap = 0)
        // Different boot, monotonic clock restarted, wall clock moved before the wait started.
        assertEquals(30 * sec, PinThrottle.remainingMs(state, 1_000_000 + 10_000 * sec, 3 * sec, 8))
    }

    @Test fun afterARebootTheWallClockCountsTheWait() {
        val (state, _) = wrongTries(ThrottleState(), 5, t0 = 0, gap = 0)
        assertEquals(20 * sec, PinThrottle.remainingMs(state, 1_000_000 + 10 * sec, 2 * sec, 8))
        assertEquals(0L, PinThrottle.remainingMs(state, 1_000_000 + 31 * sec, 2 * sec, 8))
    }

    @Test fun noWaitMeansNothingLeft() {
        assertEquals(0L, PinThrottle.remainingMs(ThrottleState(), 5, 5, 0))
    }

    @Test fun waitTextIsPlain() {
        assertEquals("1 second", PinThrottle.waitText(1))
        assertEquals("1 second", PinThrottle.waitText(900))
        assertEquals("30 seconds", PinThrottle.waitText(30 * sec))
        assertEquals("30 seconds", PinThrottle.waitText(29_001))
        assertEquals("1 minute", PinThrottle.waitText(60 * sec))
        assertEquals("1 minute 30 seconds", PinThrottle.waitText(90 * sec))
        assertEquals("2 minutes", PinThrottle.waitText(120 * sec))
        assertEquals("5 minutes", PinThrottle.waitText(300 * sec))
        assertTrue(PinThrottle.waitText(0).isNotEmpty())
    }
}
