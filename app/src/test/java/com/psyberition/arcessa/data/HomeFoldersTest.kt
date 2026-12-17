package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home folders (#143): a folder tile is a tag, stored in the home layout as "folder:" + tag. */
class HomeFoldersTest {
    private val E = HomeLayout.EMPTY
    private val links = LinkState()

    @Test fun keyRoundTripsThroughTheTag() {
        assertEquals("folder:games", HomeFolders.key("games"))
        assertEquals("games", HomeFolders.tagOf(HomeFolders.key("games")))
        assertEquals("work stuff", HomeFolders.tagOf("folder:work stuff"))
        assertNull(HomeFolders.tagOf("app:com.x/.A#0"))
    }

    @Test fun aKeyThatNamesNoCleanTagIsMalformed() {
        assertTrue(HomeFolders.isMalformed("folder:"))
        assertTrue(HomeFolders.isMalformed("folder:Games"))
        assertTrue(HomeFolders.isMalformed("folder: games"))
        assertTrue(HomeFolders.isMalformed("folder:a,b"))
        assertFalse(HomeFolders.isMalformed("folder:games"))
        assertFalse(HomeFolders.isMalformed("app:com.x/.A#0"))
    }

    @Test fun folderKeysNeverLookLikeLayoutMarkers() {
        // Marker lines of the saved layout (#page, #empty, and any later one such as #kept) all start with '#'.
        val key = HomeFolders.key(cleanTag("#kept")!!)
        assertFalse(key.startsWith("#"))
        val pages = listOf(listOf(key, E, "folder:games"), listOf("folder:work"))
        assertEquals(pages, HomeLayout.decode(HomeLayout.encode(pages)))
    }

    @Test fun newFolderNamesAreFree() {
        assertEquals("folder", HomeFolders.newName(emptyList()))
        assertEquals("folder 2", HomeFolders.newName(listOf("folder")))
        assertEquals("folder 4", HomeFolders.newName(listOf("folder", "folder 2", "folder 3", "games")))
        assertEquals(HomeFolders.newName(listOf("folder")), cleanTag(HomeFolders.newName(listOf("folder"))))
    }

    @Test fun renamingATagRenamesEveryTileInPlace() {
        val pages = listOf(listOf("app:a", "folder:games", E, "folder:work"), listOf("folder:games"))
        assertEquals(
            listOf(listOf("app:a", "folder:play", E, "folder:work"), listOf("folder:play")),
            HomeFolders.renamed(pages, "games", "play"),
        )
        assertEquals(pages, HomeFolders.renamed(pages, "games", "games"))
    }

    @Test fun deletingATagEmptiesItsSlotsAndNothingElseMoves() {
        val pages = listOf(listOf("folder:games", "app:a", "folder:games"), listOf("app:b"))
        assertEquals(listOf(listOf(E, "app:a"), listOf("app:b")), HomeFolders.withoutTag(pages, "games"))
    }

    @Test fun importLeavesMalformedFolderSlotsEmpty() {
        val text = HomeLayout.encode(listOf(listOf("folder:Games", "app:a", "folder:games")))
        assertEquals(listOf(listOf(E, "app:a", "folder:games")), HomeLayout.decode(HomeFolders.sanitizeLayout(text)))
        val clean = HomeLayout.encode(listOf(listOf("folder:games", "app:a")))
        assertEquals(clean, HomeFolders.sanitizeLayout(clean))
    }

    @Test fun contentsAreTheTaggedAppsByName() {
        val apps = listOf("Zed" to listOf("games"), "alpha" to listOf("games", "x"), "Mid" to emptyList(), "beta" to listOf("x"))
        assertEquals(listOf("alpha", "Zed"), HomeFolders.contents(apps, "games", { it.second }, { it.first }).map { it.first })
        assertEquals(emptyList<Pair<String, List<String>>>(), HomeFolders.contents(apps, "none", { it.second }, { it.first }))
    }

    private fun catalog(tags: Set<String>?) = HomeLayout.Catalog(appKeys = setOf("app:a"), installedPackages = setOf("a"), tagNames = tags)

    @Test fun pruneDropsTilesOfDeletedTagsOnly() {
        val pages = listOf(listOf("folder:games", "folder:gone", "folder:Bad"))
        assertEquals(listOf(listOf("folder:games")), HomeLayout.prune(pages, catalog(setOf("games"))))
    }

    @Test fun pruneKeepsFoldersWhileTagsAreUnknown() {
        val pages = listOf(listOf("folder:games", "folder:gone"))
        assertEquals(pages, HomeLayout.prune(pages, catalog(null)))
    }

    @Test fun aFolderIsOneItemOnHome() {
        // Home holds one copy of each item (#90), folders too.
        val once = HomeLayout.add(listOf(listOf("app:a")), "folder:games", links)
        assertEquals(listOf(listOf("app:a", "folder:games")), once)
        assertEquals(once, HomeLayout.add(once, "folder:games", links, page = 1))
        assertEquals(listOf(listOf("app:a")) to HomeSlot(0, 1), HomeLayout.remove(once, "folder:games", links))
    }

    private val K = HomeLayout.KEPT_LINE

    @Test fun aFolderIsOneCellNextToWidgetsAndNeverTheKeptMark() {
        val cols = 4
        val rows = 5
        val capacity = cols * rows
        // The folder sits in the top-left cell (row rows - 1), which a 1x1 widget there covers.
        val covered = HomeGrid.indexOf(HomeGrid.Cell(rows - 1, 0), cols, false)
        val page = MutableList(covered + 1) { E }.also { it[covered] = "folder:games"; it[if (covered == 0) 1 else 0] = "app:a" } + K
        val slots = HomeLayout.gridSlots(page, capacity)
        assertEquals("folder:games", slots[covered])
        assertFalse(K in slots)
        assertEquals(2, slots.count { it != null })
        // A widget covering the folder's cell moves it, as one item, to a free cell; the mark stays.
        val mask = WidgetLayout.mask(listOf(CellRect(0, rows - 1, 1, 1)), cols, rows, false)
        assertTrue(covered in mask)
        val (fixed, overflow) = WidgetLayout.evict(slots, mask, cols, false)
        assertTrue(overflow.isEmpty())
        assertEquals(null, fixed[covered])
        assertEquals(1, fixed.count { it == "folder:games" })
        val stored = HomeLayout.withGridSlots(page, fixed)
        assertTrue(HomeLayout.isKept(stored))
        assertEquals(setOf("folder:games", "app:a"), HomeLayout.slotsOf(stored).filter { it != E }.toSet())
        // Placing a widget on a kept page holding a folder keeps the folder and the mark.
        val placed = WidgetLayout.place(slots, emptyList(), CellRect(0, rows - 2, 2, 2), cols, rows, false)
        assertNotNull(placed)
        val after = HomeLayout.withGridSlots(page, placed!!)
        assertTrue(HomeLayout.isKept(after))
        assertEquals(1, HomeLayout.slotsOf(after).count { it == "folder:games" })
    }

    @Test fun foldersOnKeptPagesKeepTheMarkThroughRenameDeleteAndPrune() {
        val kept = listOf(listOf("app:a"), listOf("folder:games", E, "folder:gone", K))
        val renamed = HomeFolders.renamed(kept, "games", "play")
        assertEquals(listOf("folder:play", E, "folder:gone", K), renamed[1])
        val deleted = HomeFolders.withoutTag(kept, "gone")
        assertTrue(HomeLayout.isKept(deleted[1]))
        assertEquals(listOf("folder:games"), HomeLayout.slotsOf(deleted[1]))
        // Deleting the only folder of an otherwise empty kept page leaves the page, still kept.
        val only = HomeFolders.withoutTag(listOf(listOf("app:a"), listOf("folder:games", K)), "games")
        assertEquals(listOf(listOf("app:a"), listOf(K)), only)
        val pruned = HomeLayout.prune(kept, catalog(setOf("games")))
        assertEquals(listOf("folder:games", K), pruned[1])
        // Adding a folder to a kept page keeps its mark.
        val added = HomeLayout.add(listOf(listOf("app:a"), listOf(K)), "folder:games", links, page = 1)
        assertTrue(HomeLayout.isKept(added[1]))
        assertTrue("folder:games" in HomeLayout.slotsOf(added[1]))
        // Import cleanup leaves the mark alone.
        val bad = HomeLayout.encode(listOf(listOf("folder:Games", "folder:games", K)))
        assertEquals(listOf(listOf(E, "folder:games", K)), HomeLayout.decode(HomeFolders.sanitizeLayout(bad)))
    }

    @Test fun centerZoneIsTheMiddleOfTheSlot() {
        // A 100 x 100 slot: the middle half of each side, 25..75.
        assertTrue(HomeFolders.inCenterZone(50f, 50f, 0f, 0f, 100f, 100f))
        assertTrue(HomeFolders.inCenterZone(25f, 75f, 0f, 0f, 100f, 100f))
        assertFalse(HomeFolders.inCenterZone(20f, 50f, 0f, 0f, 100f, 100f))
        assertFalse(HomeFolders.inCenterZone(50f, 80f, 0f, 0f, 100f, 100f))
        assertFalse(HomeFolders.inCenterZone(5f, 5f, 0f, 0f, 100f, 100f))
    }

    @Test fun onlyADwellInTheCenterMakesAFolder() {
        val dwell = HomeFolders.FOLDER_DWELL_MS
        assertTrue(HomeFolders.createsFolder(inCenter = true, hoveredMs = dwell))
        assertTrue(HomeFolders.createsFolder(inCenter = true, hoveredMs = dwell + 300))
        // Quick drop in the center: swap.
        assertFalse(HomeFolders.createsFolder(inCenter = true, hoveredMs = dwell - 1))
        assertFalse(HomeFolders.createsFolder(inCenter = true, hoveredMs = 0))
        // On the edge, however long: swap.
        assertFalse(HomeFolders.createsFolder(inCenter = false, hoveredMs = dwell * 4))
    }

    @Test fun dockFoldersSurviveSavingAndLoading() {
        val dock = listOf("app:a", "folder:games", E, "folder:work")
        assertEquals(dock, Favorites.decode(Favorites.encode(dock)))
    }

    @Test fun dockImportEmptiesMalformedFolderSlots() {
        val text = Favorites.encode(listOf("folder:Games", "app:a", "folder:games"))
        assertEquals(listOf(E, "app:a", "folder:games"), Favorites.decode(HomeFolders.sanitizeDock(text)))
        val clean = Favorites.encode(listOf("folder:games", "app:a"))
        assertEquals(clean, HomeFolders.sanitizeDock(clean))
    }

    @Test fun renamingAndDeletingATagSyncDockFolders() {
        val dock = listOf("folder:games", "app:a", "folder:work")
        assertEquals(listOf("folder:play", "app:a", "folder:work"), HomeFolders.renamedDock(dock, "games", "play"))
        assertEquals(dock, HomeFolders.renamedDock(dock, "games", "games"))
        assertEquals(listOf(E, "app:a", "folder:work"), HomeFolders.withoutTagDock(dock, "games"))
        assertEquals(dock, HomeFolders.withoutTagDock(dock, "none"))
    }

    @Test fun aDockFolderIsFoundAndRemovedByItsKey() {
        val dock = listOf("app:a", "folder:games")
        assertEquals(1, DockSlots.indexOf(dock, "folder:games", links))
        assertEquals(listOf("app:a"), DockSlots.remove(dock, "folder:games", links))
        // Home holds one copy: a folder in the dock added to Home lands once.
        assertEquals(listOf(listOf("folder:games")), HomeLayout.add(listOf(emptyList()), "folder:games", links))
    }
}
