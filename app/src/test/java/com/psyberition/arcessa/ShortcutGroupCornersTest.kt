package com.psyberition.arcessa

import com.psyberition.arcessa.ui.CardCorners
import com.psyberition.arcessa.ui.shortcutGroupCorners
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutGroupCornersTest {
    @Test
    fun anExpandedAppAndItsShortcutsAreOneGroupedCard() {
        // Collapsed app, expanded app "b" with two shortcuts, collapsed app.
        val corners = shortcutGroupCorners(listOf(null, "b", "b", "b", null))
        assertEquals(CardCorners.All, corners[0])
        assertEquals(CardCorners(topLeft = false, topRight = false, bottomLeft = true, bottomRight = true), corners[1])
        assertEquals(CardCorners(false, false, false, false), corners[2])
        assertEquals(CardCorners(topLeft = true, topRight = true, bottomLeft = false, bottomRight = false), corners[3])
        assertEquals(CardCorners.All, corners[4])
    }

    @Test
    fun neighbouringGroupsStaySeparate() {
        val corners = shortcutGroupCorners(listOf("a", "a", "b", "b"))
        assertEquals(CardCorners(topLeft = true, topRight = true, bottomLeft = false, bottomRight = false), corners[1])
        assertEquals(CardCorners(topLeft = false, topRight = false, bottomLeft = true, bottomRight = true), corners[2])
    }
}
