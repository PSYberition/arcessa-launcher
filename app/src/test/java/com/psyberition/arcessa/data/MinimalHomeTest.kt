package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MinimalHomeTest {
    @Test fun minimalIsAThirdModeAndOffStaysTheDefault() {
        assertEquals(listOf(HomeMode.Off, HomeMode.FreeArrange, HomeMode.Minimal), HomeMode.entries)
        assertEquals(HomeMode.Off, HomeMode.DEFAULT)
        assertEquals(HomeMode.Minimal, HomeMode.fromId("minimal"))
        assertEquals(HomeMode.Minimal, HomeMode.fromId(HomeMode.Minimal.id))
        assertEquals(listOf("off", "free_arrange", "minimal"), HomeMode.entries.map { it.id })
    }

    @Test fun modeNamesInSettingsAreOffFreeArrangeMinimal() {
        assertEquals(listOf("Off", "Free arrange", "Minimal"), HomeMode.entries.map { it.label })
        assertTrue(HomeMode.Minimal.summary.contains("dock"))
    }

    @Test fun historyIsHiddenUntilRevealedOrTheSearchBarIsFocused() {
        assertFalse(MinimalHome.historyShown(revealed = false, searchFocused = false))
        assertTrue(MinimalHome.historyShown(revealed = true, searchFocused = false))
        assertTrue(MinimalHome.historyShown(revealed = false, searchFocused = true))
        assertTrue(MinimalHome.historyShown(revealed = true, searchFocused = true))
    }

    @Test fun onlyALongEnoughSwipeUpReveals() {
        assertTrue(MinimalHome.revealsOnSwipe(-MinimalHome.SWIPE_UP_DP))
        assertTrue(MinimalHome.revealsOnSwipe(-300f))
        assertFalse(MinimalHome.revealsOnSwipe(-MinimalHome.SWIPE_UP_DP + 1f))
        assertFalse(MinimalHome.revealsOnSwipe(0f))
        assertFalse(MinimalHome.revealsOnSwipe(200f)) // down never reveals
    }

    @Test fun onlyALongEnoughPullDownHides() {
        assertTrue(MinimalHome.hidesOnPull(MinimalHome.PULL_DOWN_DP))
        assertFalse(MinimalHome.hidesOnPull(MinimalHome.PULL_DOWN_DP - 1f))
        assertFalse(MinimalHome.hidesOnPull(-100f)) // up never hides
        // Hiding asks for a bit more than revealing so a scroll that ends at the top is not a close.
        assertTrue(MinimalHome.PULL_DOWN_DP > MinimalHome.SWIPE_UP_DP)
    }

    @Test fun backClearsTheQueryFirstThenClosesTheHistory() {
        assertTrue(MinimalHome.revealedAfterBack(queryNotEmpty = true, revealed = true))
        assertFalse(MinimalHome.revealedAfterBack(queryNotEmpty = false, revealed = true))
        assertFalse(MinimalHome.revealedAfterBack(queryNotEmpty = false, revealed = false))
    }

    @Test fun screenReaderLabelsNameTheActions() {
        assertEquals("Show history", MinimalHome.SHOW_ACTION)
        assertEquals("Hide history", MinimalHome.HIDE_ACTION)
        assertTrue(MinimalHome.HOME_DESCRIPTION.contains("History is hidden"))
    }
}
