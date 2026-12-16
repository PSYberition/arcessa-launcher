package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** #114: a search app gets the whole current query, not just its first letter. */
class SearchAppQueryTest {
    @Test fun fullMultiCharacterQueryIsSent() {
        assertEquals("weather tomorrow", searchAppQuery("weather tomorrow"))
    }

    @Test fun editedQueryIsSentAsEdited() {
        var typed = "w"
        typed += "eather"
        typed = typed.dropLast(2) + "er today"
        assertEquals("weather today", searchAppQuery(typed))
    }

    @Test fun surroundingSpacesAreTrimmed() {
        assertEquals("weather tomorrow", searchAppQuery("  weather tomorrow "))
    }
}
