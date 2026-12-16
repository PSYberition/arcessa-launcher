package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RenameTest {
    @Test
    fun restoreShowsOnlyForACustomName() {
        assertFalse(Rename.showsRestore("Alex", "Alex"))
        assertTrue(Rename.showsRestore("Al", "Alex"))
    }

    @Test
    fun emptyInputFallsBackToTheDefault() {
        assertEquals("Alex", Rename.committedName("", "Alex"))
        assertEquals("Alex", Rename.committedName("   ", "Alex"))
        assertEquals("Alex", Rename.committedName("Alex", "Alex"))
        assertEquals("Al", Rename.committedName("  Al ", "Alex"))
        assertEquals("Al B", Rename.committedName("Al   B", "Alex"))
    }

    @Test
    fun contactPhotoIsOnTheThumbSide() {
        assertTrue(Rename.contactPhotoOnRight(leftHanded = false))
        assertFalse(Rename.contactPhotoOnRight(leftHanded = true))
    }

    @Test
    fun restoreIsAwayFromTheThumb() {
        assertTrue(Rename.restoreOnLeft(leftHanded = false))
        assertFalse(Rename.restoreOnLeft(leftHanded = true))
        // Same side as the unlink X on link rows.
        for (left in listOf(false, true)) assertEquals(HandOrder.destructiveOnLeft(left), Rename.restoreOnLeft(left))
    }

    @Test
    fun renamableItems() {
        assertTrue(Rename.canRename("com.example/.Main#0"))
        assertTrue(Rename.canRename(ItemKeys.contact("abc")))
        assertTrue(Rename.canRename("shortcut:pkg/id#0"))
        assertTrue(Rename.canRename(ItemKeys.custom("x1")))
        assertFalse(Rename.canRename("devset:wifi"))
    }

    @Test
    fun openTitleFollowsTheLiveName() {
        // After a rename the open menu title shows the new name and offers restore.
        assertEquals(Rename.TitleState("Calc66", true), Rename.titleState("Calc66", "Calculator"))
        // After a restore it shows the default again and hides restore.
        assertEquals(Rename.TitleState("Calculator", false), Rename.titleState("Calculator", "Calculator"))
    }
}
