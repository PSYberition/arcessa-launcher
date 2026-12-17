package com.psyberition.arcessa.data

import com.psyberition.arcessa.ui.TriToggleRules
import org.junit.Assert.assertEquals
import org.junit.Test

/** #110: every tap on the three-way toggle moves one step: Off, Auto, On, Off. */
class TriToggleCycleTest {
    @Test fun tapCyclesOffAutoOnOff() {
        val auto = TriToggleRules.next(false)
        assertEquals(null, auto)
        val on = TriToggleRules.next(auto)
        assertEquals(true, on)
        assertEquals(false, TriToggleRules.next(on))
    }

    @Test fun tenQuickTapsAdvanceExactlyTenSteps() {
        val seen = ArrayList<Boolean?>()
        var v: Boolean? = false
        repeat(10) {
            v = TriToggleRules.next(v)
            seen += v
        }
        val expected = listOf(null, true, false, null, true, false, null, true, false, null)
        assertEquals(expected, seen)
    }
}
