package com.psyberition.arcessa.data

/**
 * Wrong-PIN throttling for the Custom PIN, as plain logic so it is unit tested.
 *
 * Every [FREE_ATTEMPTS] wrong PINs in a row (since the last right one) start a wait: 30 seconds after
 * the first round, then doubling with each further failed round (1, 2, 4 minutes) up to [MAX_WAIT_MS]
 * (5 minutes). During a wait the PIN is not even checked. A right PIN resets everything. The state is
 * saved, so closing or restarting the app doesn't skip a wait.
 *
 * The wait is measured with the monotonic clock while the phone has not rebooted since it started, so
 * changing the date doesn't shorten it. After a reboot only the wall clock is left; moving the clock
 * back never shortens a wait (the full wait applies again).
 */
data class ThrottleState(
    /** Wrong PINs in a row since the last right one. */
    val failures: Int = 0,
    /** Length of the current wait in ms, 0 when there is none. */
    val waitMs: Long = 0L,
    /** When the wait started: wall clock, monotonic clock and boot count at that moment. */
    val startedWall: Long = 0L,
    val startedElapsed: Long = 0L,
    val bootCount: Int = 0,
)

object PinThrottle {
    const val FREE_ATTEMPTS = 5
    const val FIRST_WAIT_MS = 30_000L
    const val MAX_WAIT_MS = 300_000L

    /** The wait after the [round]th failed round (1 = the first 5 wrong PINs). */
    fun waitForRound(round: Int): Long {
        if (round < 1) return 0L
        var wait = FIRST_WAIT_MS
        repeat(round - 1) { wait = minOf(wait * 2, MAX_WAIT_MS) }
        return minOf(wait, MAX_WAIT_MS)
    }

    /** How much of the current wait is left, in ms (0 when not waiting). */
    fun remainingMs(state: ThrottleState, wallNow: Long, elapsedNow: Long, bootCount: Int): Long {
        if (state.waitMs <= 0L) return 0L
        val used = when {
            bootCount == state.bootCount && elapsedNow >= state.startedElapsed -> elapsedNow - state.startedElapsed
            wallNow >= state.startedWall -> wallNow - state.startedWall
            else -> 0L // the clock went back: the full wait applies
        }
        return (state.waitMs - used).coerceIn(0L, state.waitMs)
    }

    /** The state after a wrong PIN that was actually checked (not one refused during a wait). */
    fun afterWrong(state: ThrottleState, wallNow: Long, elapsedNow: Long, bootCount: Int): ThrottleState {
        val failures = state.failures + 1
        if (failures % FREE_ATTEMPTS != 0) return state.copy(failures = failures, waitMs = 0L)
        return ThrottleState(failures, waitForRound(failures / FREE_ATTEMPTS), wallNow, elapsedNow, bootCount)
    }

    /** "30 seconds", "1 minute", "1 minute 30 seconds": rounded up so it never shows 0 while waiting. */
    fun waitText(ms: Long): String {
        val seconds = ((ms + 999L) / 1000L).coerceAtLeast(1L)
        val minutes = seconds / 60
        val rest = seconds % 60
        fun unit(n: Long, name: String) = if (n == 1L) "$n $name" else "$n ${name}s"
        return when {
            minutes == 0L -> unit(rest, "second")
            rest == 0L -> unit(minutes, "minute")
            else -> unit(minutes, "minute") + " " + unit(rest, "second")
        }
    }
}

/** The answer to a PIN check: [ok], or wrong with [waitMs] > 0 when the user now has to wait. */
data class PinResult(val ok: Boolean, val waitMs: Long = 0L)
