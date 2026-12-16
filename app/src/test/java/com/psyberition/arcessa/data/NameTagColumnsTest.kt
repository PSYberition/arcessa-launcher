package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** #96: name tags sit beside the icon, so they show only at 1 or 2 columns; from 3 columns the row is disabled. */
class NameTagColumnsTest {
    @Test fun tagsShowOnlyAtOneOrTwoColumnsWhenOn() {
        assertTrue(NameTags.visible(labels = true, columns = 1))
        assertTrue(NameTags.visible(labels = true, columns = 2))
        for (columns in 3..10) assertFalse("$columns", NameTags.visible(labels = true, columns = columns))
    }

    @Test fun tagsOffNeverShow() {
        for (columns in 1..6) assertFalse("$columns", NameTags.visible(labels = false, columns = columns))
    }

    @Test fun nameTagsRowIsDisabledFromThreeColumns() {
        assertNull(NameTags.unavailableReason(null))
        assertNull(NameTags.unavailableReason(1))
        assertNull(NameTags.unavailableReason(2))
        assertTrue(NameTags.unavailableReason(3)!!.contains("2 columns or fewer"))
        assertTrue(NameTags.unavailableReason(5)!!.contains("5 columns"))
    }

    @Test fun sideIconPlacementKeepsOneColumnHandedAndTwoColumnsMirrored() {
        // 1 column: the icon is on the thumb's side.
        assertTrue(NameTags.sideIconOnRight(1, 0, leftHanded = false))
        assertFalse(NameTags.sideIconOnRight(1, 0, leftHanded = true))
        // 2 columns: icons on the outer edges, whichever hand.
        for (left in listOf(false, true)) {
            assertFalse(NameTags.sideIconOnRight(2, 0, left))
            assertTrue(NameTags.sideIconOnRight(2, 1, left))
        }
    }

    @Test fun beta6OffDefaultsStillApplyToTheStoredChoice() {
        // #94 saves Off for an unset dock and Home; #96 only hides tags by column count, never changes the choice.
        assertEquals(mapOf(GridSurface.Dock to false, GridSurface.Home to false), NameTags.offDefaults { false })
        assertTrue(NameTags.offDefaults { true }.isEmpty())
    }
}
