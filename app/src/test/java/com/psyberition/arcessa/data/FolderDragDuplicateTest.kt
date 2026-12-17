package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * #158: dragging an app into a folder, then opening and closing the app drawer, brought the app back to its
 * original slot outside the folder. The drop reports the page's slots with the app's slot emptied, but
 * [HomeLayout.applySlots] keeps stored keys missing from the screen, so the app stayed stored; only the
 * reorder state's pending preview hid it until the drawer recreated the page.
 */
class FolderDragDuplicateTest {
    private val E = HomeLayout.EMPTY
    private val links = LinkState()
    private val folder = HomeFolders.key("games")

    @Test fun theDropsReorderReportAlonePutsTheAppBackInItsHomeSlot() {
        // Home: app, folder, other. The drop onto the folder reports the app's slot empty.
        val stored = listOf(listOf("app:a", folder, "app:b"))
        val reported = HomeLayout.applySlots(stored, listOf(null, folder, "app:b"), links, capacity = 4)
        assertEquals(stored, reported)
    }

    @Test fun theDropsReorderReportAlonePutsTheAppBackInItsDockSlot() {
        val stored = listOf("app:a", folder, "app:b")
        assertEquals(stored, DockSlots.apply(stored, listOf(null, folder, "app:b"), links, capacity = 4))
        // Dynamic dock: the packed report has no empty slots at all, and the app keeps its stored slot.
        assertEquals(stored, DockSlots.applyReorder(stored, listOf(folder, "app:b"), links, capacity = 4))
    }

    @Test fun draggingAHomeAppIntoAFolderClearsItsSlotForGood() {
        val stored = listOf(listOf("app:a", folder, "app:b"))
        // The drop: the reorder report (which puts the app back), then the folder takes the app.
        val reported = HomeLayout.applySlots(stored, listOf(null, folder, "app:b"), links, capacity = 4)
        val (pages, _) = HomeFolders.movedIntoFolder(reported, emptyList(), "app:a", links)
        assertEquals(listOf(listOf(E, folder, "app:b")), pages)
        // Reloading from what is saved (opening and closing the drawer recreates the page) shows the same.
        val reloaded = HomeLayout.decode(HomeLayout.encode(pages))
        assertEquals(pages, reloaded)
        assertFalse(reloaded.any { "app:a" in it })
    }

    @Test fun draggingADockAppIntoADockFolderClearsItsSlotForGood() {
        val stored = listOf("app:a", folder, "app:b")
        val reported = DockSlots.apply(stored, listOf(null, folder, "app:b"), links, capacity = 4)
        val (_, dock) = HomeFolders.movedIntoFolder(emptyList(), reported, "app:a", links)
        assertEquals(listOf(E, folder, "app:b"), dock)
        assertEquals(dock, Favorites.decode(Favorites.encode(dock)))
    }

    @Test fun draggingADynamicDockAppIntoADockFolderClearsItsSlotForGood() {
        val stored = listOf("app:a", folder, "app:b")
        val reported = DockSlots.applyReorder(stored, listOf(folder, "app:b"), links, capacity = 4)
        val (_, dock) = HomeFolders.movedIntoFolder(emptyList(), reported, "app:a", links)
        assertFalse("app:a" in dock)
        assertEquals(listOf(E, folder, "app:b"), dock)
    }

    @Test fun anAppCarriedFromAnotherPageOrTheDockIntoAHomeFolderLeavesItsOwnSlot() {
        // Carried over from page 1, or dragged up from the dock: the folder's page never held the app,
        // so nothing on that page reports it gone. Its own slot is cleared wherever it was.
        val pages = listOf(listOf(folder, "app:b"), listOf("app:c", "app:a"))
        val dock = listOf("app:d", "app:a")
        val (after, afterDock) = HomeFolders.movedIntoFolder(pages, dock, "app:a", links)
        assertEquals(listOf(listOf(folder, "app:b"), listOf("app:c")), after)
        assertEquals(listOf("app:d"), afterDock)
    }

    @Test fun movingIntoAFolderLeavesOtherItemsAndFoldersAlone() {
        val pages = listOf(listOf("app:a", folder, HomeFolders.key("work")))
        val (after, dock) = HomeFolders.movedIntoFolder(pages, listOf(folder), "app:x", links)
        assertEquals(pages, after)
        assertEquals(listOf(folder), dock)
    }
}
