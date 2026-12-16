package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockOrderTest {
    private val links = LinkState()
    private val custom = listOf("app:a", "app:b", "app:c", "app:d")

    @Test fun customKeepsTheManualOrderWhateverTheHistoryIs() {
        val sorted = DockOrder.sort(custom, DockSort.Custom, recent = listOf("app:d", "app:c"), counts = mapOf("app:d" to 9))
        assertEquals(custom, sorted)
    }

    @Test fun recentPutsTheLastOpenedFirstAndKeepsNeverOpenedInManualOrder() {
        val sorted = DockOrder.sort(custom, DockSort.Recent, recent = listOf("app:c", "x", "app:a"), counts = emptyMap())
        assertEquals(listOf("app:c", "app:a", "app:b", "app:d"), sorted)
    }

    @Test fun mostUsedPutsTheMostLaunchedFirst() {
        val counts = mapOf("app:a" to 2, "app:b" to 7, "app:c" to 5)
        val sorted = DockOrder.sort(custom, DockSort.MostUsed, recent = emptyList(), counts = counts)
        assertEquals(listOf("app:b", "app:c", "app:a", "app:d"), sorted)
    }

    @Test fun mostUsedTiesGoToTheMoreRecentThenToManualOrder() {
        val counts = mapOf("app:a" to 3, "app:b" to 3, "app:c" to 3, "app:d" to 3)
        val sorted = DockOrder.sort(custom, DockSort.MostUsed, recent = listOf("app:c", "app:b"), counts = counts)
        assertEquals(listOf("app:c", "app:b", "app:a", "app:d"), sorted)
    }

    @Test fun sortingNeverChangesTheInputSoCustomComesBack() {
        val saved = custom.toList()
        DockOrder.sort(saved, DockSort.MostUsed, listOf("app:d"), mapOf("app:d" to 4))
        DockOrder.sort(saved, DockSort.Recent, listOf("app:d"), emptyMap())
        assertEquals(custom, DockOrder.sort(saved, DockSort.Custom, listOf("app:d"), mapOf("app:d" to 4)))
    }

    @Test fun theFirstSlotOfASortedDockIsNearestTheThumb() {
        val logical = listOf("1", "2", "3")
        // Right-handed: the thumb is on the right, so the first slot is the rightmost.
        assertEquals(listOf("3", "2", "1"), DockOrder.visual(logical, DockSort.Recent, leftHanded = false))
        assertEquals(listOf("3", "2", "1"), DockOrder.visual(logical, DockSort.MostUsed, leftHanded = false))
        // Left-handed: the first slot is the leftmost.
        assertEquals(logical, DockOrder.visual(logical, DockSort.Recent, leftHanded = true))
        assertEquals(logical, DockOrder.visual(logical, DockSort.MostUsed, leftHanded = true))
    }

    @Test fun customIsMirroredLikeTheSortedModes() {
        val logical = listOf("1", "2", "3")
        // Right-handed: the first Custom favorite is the rightmost, like Recent and Most used.
        assertEquals(listOf("3", "2", "1"), DockOrder.visual(logical, DockSort.Custom, leftHanded = false))
        assertTrue(DockOrder.mirrored(DockSort.Custom, leftHanded = false))
        // Left-handed: the first is the leftmost.
        assertEquals(logical, DockOrder.visual(logical, DockSort.Custom, leftHanded = true))
    }

    @Test fun aDrawnOrderTurnsBackIntoTheLogicalOne() {
        val logical = listOf("1", "2", "3")
        for (left in listOf(false, true)) {
            for (mode in DockSort.entries) {
                val drawn = DockOrder.visual(logical, mode, left)
                assertEquals(logical, DockOrder.logical(drawn, mode, left))
            }
        }
    }

    @Test fun switchingHandsKeepsTheLogicalOrderAndMovesTheFirstSlotToTheOtherThumb() {
        val logical = listOf("first", "second", "third")
        assertEquals("first", DockOrder.visual(logical, DockSort.Custom, leftHanded = false).last())
        assertEquals("first", DockOrder.visual(logical, DockSort.Custom, leftHanded = true).first())
    }

    @Test fun migrationReversesRightHandedSavedOrdersOnly() {
        val saved = listOf("left", "middle", "right")
        // Right-handed: saved left to right, so reversed to keep the same look once drawn from the right.
        val migrated = DockOrder.migrateCustomOrder(saved, leftHanded = false)
        assertEquals(listOf("right", "middle", "left"), migrated)
        assertEquals(saved, DockOrder.visual(migrated, DockSort.Custom, leftHanded = false))
        // Left-handed: unchanged.
        assertEquals(saved, DockOrder.migrateCustomOrder(saved, leftHanded = true))
        assertEquals(emptyList<String>(), DockOrder.migrateCustomOrder(emptyList(), leftHanded = false))
    }

    @Test fun migrationKeepsTheSameFavoritesVisibleWhenThereAreMoreThanFit() {
        val saved = listOf("a", "b", "c", "d", "e", "f", "g")
        val capacity = 4
        val shownBefore = saved.take(capacity).toSet()
        val migrated = DockOrder.migrateCustomOrder(saved, leftHanded = false, capacity = capacity)
        assertEquals(listOf("d", "c", "b", "a", "e", "f", "g"), migrated)
        assertEquals(shownBefore, migrated.take(capacity).toSet())
        // Same look as before: the first four, left to right, drawn from the right.
        assertEquals(saved.take(capacity), DockOrder.visual(migrated.take(capacity), DockSort.Custom, leftHanded = false))
        assertEquals(saved, DockOrder.migrateCustomOrder(saved, leftHanded = true, capacity = capacity))
    }

    @Test fun onlySortedModesSayTheDockIsSortedWhenADragIsBlocked() {
        assertFalse(DockOrder.dragBlockedBySort(DockSort.Custom))
        assertTrue(DockOrder.dragBlockedBySort(DockSort.Recent))
        assertTrue(DockOrder.dragBlockedBySort(DockSort.MostUsed))
    }

    @Test fun hidingAFullyHiddenPackageDropsItsShortcutsLaunchCounts() {
        val counts = linkedMapOf(
            "app:a/.Main#0" to 3,
            "shortcut:a/one#0" to 2,
            "shortcut:b/two#0" to 4,
            "shortcut:ab/three#0" to 1,
        )
        assertEquals(
            mapOf("app:a/.Main#0" to 3, "shortcut:b/two#0" to 4, "shortcut:ab/three#0" to 1),
            LaunchCounts.removeShortcutsOf(counts, "a"),
        )
    }

    @Test fun onlyCustomCanBeReordered() {
        assertTrue(DockOrder.canReorder(DockSort.Custom))
        assertFalse(DockOrder.canReorder(DockSort.Recent))
        assertFalse(DockOrder.canReorder(DockSort.MostUsed))
    }

    @Test fun savedModeFallsBackToCustom() {
        assertEquals(DockSort.Custom, DockSort.fromId(null))
        assertEquals(DockSort.Custom, DockSort.fromId("nonsense"))
        for (mode in DockSort.entries) assertEquals(mode, DockSort.fromId(mode.id))
    }

    // ---- Launch counts ----

    @Test fun recordingCountsUpAndKeysLinkedItemsAsTheirContact() {
        var counts = emptyMap<String, Int>()
        counts = LaunchCounts.record(counts, "app:a", links)
        counts = LaunchCounts.record(counts, "app:a", links)
        counts = LaunchCounts.record(counts, "app:b", links)
        assertEquals(mapOf("app:a" to 2, "app:b" to 1), counts)
    }

    @Test fun theTableKeepsTheMostUsedWhenItIsFull() {
        var counts = emptyMap<String, Int>()
        repeat(3) { counts = LaunchCounts.record(counts, "app:big", links, max = 3) }
        counts = LaunchCounts.record(counts, "app:x", links, max = 3)
        counts = LaunchCounts.record(counts, "app:y", links, max = 3)
        counts = LaunchCounts.record(counts, "app:z", links, max = 3)
        assertEquals(3, counts.size)
        assertEquals(3, counts["app:big"])
        // The newest launch is never the one dropped, and of the equals the longest-unused went.
        assertTrue("app:z" in counts && "app:y" in counts)
    }

    @Test fun removingAndMergingCounts() {
        val counts = mapOf("app:a" to 2, "app:b" to 1)
        assertEquals(mapOf("app:b" to 1), LaunchCounts.remove(counts, "app:a", links))
        assertEquals(counts, LaunchCounts.merged(counts, links))
    }

    @Test fun countsSurviveEncodingAndIgnoreJunk() {
        val counts = mapOf("app:a/b" to 3, "contact:42" to 11)
        assertEquals(counts, LaunchCounts.decode(LaunchCounts.encode(counts)))
        assertEquals(emptyMap<String, Int>(), LaunchCounts.decode(null))
        assertEquals(mapOf("app:ok" to 2), LaunchCounts.decode("junk\napp:ok\t2\napp:zero\t0\napp:neg\tx"))
    }

    // ---- Applying a dragged order ----

    @Test fun applyOrderRearrangesWithinTheSamePlaces() {
        assertEquals(listOf("c", "a", "b"), Favorites.applyOrder(listOf("a", "b", "c"), listOf("c", "a", "b")))
    }

    @Test fun applyOrderLeavesHiddenFavoritesWhereTheyAre() {
        // "h" is hidden (not in the dock), "b" and "d" are swapped.
        assertEquals(listOf("a", "h", "d", "c", "b"), Favorites.applyOrder(listOf("a", "h", "b", "c", "d"), listOf("a", "d", "c", "b")))
    }

    @Test fun applyOrderIgnoresUnknownAndDuplicateKeys() {
        assertEquals(listOf("b", "a"), Favorites.applyOrder(listOf("a", "b"), listOf("b", "zzz", "a", "b")))
    }
}
