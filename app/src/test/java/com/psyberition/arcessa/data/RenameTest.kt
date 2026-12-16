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
        assertFalse(Rename.canRename("shortcut:pkg/id#0"))
        assertFalse(Rename.canRename(ItemKeys.custom("x1")))
        assertFalse(Rename.canRename("devset:wifi"))
    }

    @Test
    fun openTitleFollowsTheLiveName() {
        // After a rename the open menu title shows the new name and offers restore.
        assertEquals(Rename.TitleState("Calc66", true), Rename.titleState("Calc66", "Calculator"))
        // After a restore it shows the default again and hides restore.
        assertEquals(Rename.TitleState("Calculator", false), Rename.titleState("Calculator", "Calculator"))
    }

    @Test
    fun linkedAppChipRenamesAndRestores() {
        // Calculator as an app: its plain key, and the link key its chip on a contact card uses.
        val appKey = "com.google.android.calculator/com.android.calculator2.Calculator#0"
        val linkKey = ItemKeys.APP + appKey
        // The chip's link key finds the app, just like the menu's plain key.
        assertTrue(Rename.matchesApp(linkKey, appKey, linkKey))
        assertTrue(Rename.matchesApp(appKey, appKey, linkKey))
        assertFalse(Rename.matchesApp(ItemKeys.APP + "other/.Main#0", appKey, linkKey))
        assertTrue(Rename.canRename(linkKey))
        // Rename the chip to "Chip66": shown with restore. Restore (blank) brings "Calculator" back.
        val renamed = Rename.committedName("Chip66", "Calculator")
        assertEquals(Rename.TitleState("Chip66", true), Rename.titleState(renamed, "Calculator"))
        val restored = Rename.committedName("", "Calculator")
        assertEquals(Rename.TitleState("Calculator", false), Rename.titleState(restored, "Calculator"))
    }

    @Test fun shortcutsAndLinksCannotBeRenamedButAppsAndContactsCan() {
        // #106: link and shortcut labels can't be renamed by any route; only apps and contacts rename.
        assertFalse(Rename.canRename("shortcut:com.discord/dm1#0"))
        assertFalse(Rename.canRename("custom:abc"))
        assertTrue(Rename.canRename("contact:lookup"))
        assertTrue(Rename.canRename("app:com.example/.Main"))
        assertTrue(Rename.canRename("com.example/.Main"))
        assertFalse(Rename.canRename("devset:wifi"))
    }
}
