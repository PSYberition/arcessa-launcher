package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
