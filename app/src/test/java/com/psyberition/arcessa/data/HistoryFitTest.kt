package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFitTest {
    @Test fun fitCountCountsWholeRowsTimesColumns() {
        // 5 cards of 70dp with 6dp gaps need 5*70 + 4*6 = 374dp; 380dp holds 5 rows, 373dp only 4.
        assertEquals(10, History.fitCount(380f, 70f, 6f, columns = 2))
        assertEquals(8, History.fitCount(373f, 70f, 6f, columns = 2))
        assertEquals(5, History.fitCount(380f, 70f, 6f, columns = 1))
    }

    @Test fun fitCountGrowsWithTallerCardsLess() {
        // A larger font makes taller cards, so fewer fit.
        assertTrue(History.fitCount(600f, 90f, 6f, 2) < History.fitCount(600f, 70f, 6f, 2))
    }

    @Test fun fitCountNeverDropsBelowOneRow() {
        assertEquals(2, History.fitCount(10f, 70f, 6f, 2))
        assertEquals(1, History.fitCount(-50f, 70f, 6f, 1))
    }
}
