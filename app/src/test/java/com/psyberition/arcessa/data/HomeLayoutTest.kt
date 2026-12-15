package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {
    private val none = LinkState()

    // ---- Mode ----

    @Test fun homeModeIsOffByDefaultAndReadsSavedIds() {
        assertEquals(HomeMode.Off, HomeMode.DEFAULT)
        assertEquals(HomeMode.DEFAULT, HomeMode.fromId(null))
        assertEquals(HomeMode.DEFAULT, HomeMode.fromId("something_new"))
        assertEquals(HomeMode.FreeArrange, HomeMode.fromId("free_arrange"))
    }

    // ---- Grid placement ----

    @Test fun rightHandedFillsFromTheBottomRightCorner() {
        // 2x2, right-handed: top row "4 3", bottom row "2 1".
        assertEquals(HomeGrid.Cell(0, 1), HomeGrid.cellOf(0, 2, leftHanded = false))
        assertEquals(HomeGrid.Cell(0, 0), HomeGrid.cellOf(1, 2, leftHanded = false))
        assertEquals(HomeGrid.Cell(1, 1), HomeGrid.cellOf(2, 2, leftHanded = false))
        assertEquals(HomeGrid.Cell(1, 0), HomeGrid.cellOf(3, 2, leftHanded = false))
    }

    @Test fun leftHandedIsTheMirror() {
        // 2x2, left-handed: top row "3 4", bottom row "1 2".
        assertEquals(HomeGrid.Cell(0, 0), HomeGrid.cellOf(0, 2, leftHanded = true))
        assertEquals(HomeGrid.Cell(0, 1), HomeGrid.cellOf(1, 2, leftHanded = true))
        assertEquals(HomeGrid.Cell(1, 0), HomeGrid.cellOf(2, 2, leftHanded = true))
        assertEquals(HomeGrid.Cell(1, 1), HomeGrid.cellOf(3, 2, leftHanded = true))
    }

    @Test fun mirroringFlipsOnlyTheColumn() {
        for (i in 0 until 20) {
            val right = HomeGrid.cellOf(i, 4, leftHanded = false)
            val left = HomeGrid.cellOf(i, 4, leftHanded = true)
            assertEquals(right.row, left.row)
            assertEquals(3 - right.column, left.column)
        }
    }

    @Test fun placementMatchesTheSharedHandOrderRows() {
        for (hand in listOf(false, true)) for (columns in 1..5) for (count in 1..13) {
            val rows = HandOrder.rows((0 until count).toList(), columns, hand)
            val rowCount = rows.size
            for (i in 0 until count) {
                val cell = HomeGrid.cellOf(i, columns, hand)
                val drawnRow = rows[rowCount - 1 - cell.row]
                // A full row lists every column; a partial top row only the filled ones, in column order.
                val filled = (0 until columns).filter { col ->
                    val idx = HomeGrid.indexOf(HomeGrid.Cell(cell.row, col), columns, hand)
                    idx < count
                }
                assertEquals(i, drawnRow[filled.indexOf(cell.column)])
            }
        }
    }

    @Test fun indexOfInvertsCellOf() {
        for (hand in listOf(false, true)) for (i in 0 until 30) {
            assertEquals(i, HomeGrid.indexOf(HomeGrid.cellOf(i, 5, hand), 5, hand))
        }
    }

    @Test fun columnsFitTheWidthWithinBounds() {
        assertEquals(4, HomeGrid.columns(412f, HomeGrid.minCellWidth(44f)))
        assertEquals(4, HomeGrid.columns(412f, HomeGrid.minCellWidth(56f)))
        assertEquals(3, HomeGrid.columns(240f, HomeGrid.minCellWidth(56f)))
        assertEquals(8, HomeGrid.columns(1600f, HomeGrid.minCellWidth(44f)))
        assertEquals(3, HomeGrid.columns(412f, 0f))
    }

    @Test fun rowsAreWholeCellsOnly() {
        assertEquals(5, HomeGrid.rows(500f, 96f))
        assertEquals(0, HomeGrid.rows(50f, 96f))
        assertEquals(0, HomeGrid.rows(-10f, 96f))
    }

    @Test fun neighborsFollowTheScreenNotTheIndex() {
        // Right-handed, 4 columns, 6 items: bottom row (left to right) 3 2 1 0, row above 5 4.
        assertEquals(1, HomeGrid.neighbor(0, HomeGrid.Direction.Left, 4, 6, leftHanded = false))
        assertNull(HomeGrid.neighbor(0, HomeGrid.Direction.Right, 4, 6, leftHanded = false))
        assertEquals(4, HomeGrid.neighbor(0, HomeGrid.Direction.Up, 4, 6, leftHanded = false))
        assertNull(HomeGrid.neighbor(0, HomeGrid.Direction.Down, 4, 6, leftHanded = false))
        // Slot 2's cell above would be slot 6, which is empty.
        assertNull(HomeGrid.neighbor(2, HomeGrid.Direction.Up, 4, 6, leftHanded = false))
        // Left-handed, "Move right" from slot 0 goes to slot 1.
        assertEquals(1, HomeGrid.neighbor(0, HomeGrid.Direction.Right, 4, 6, leftHanded = true))
        assertNull(HomeGrid.neighbor(0, HomeGrid.Direction.Left, 4, 6, leftHanded = true))
        assertNull(HomeGrid.neighbor(9, HomeGrid.Direction.Left, 4, 6, leftHanded = true))
    }

    // ---- Add, move, remove ----

    private fun one(vararg keys: String): HomePages = listOf(keys.toList())

    @Test fun addAppendsOrInsertsAndIgnoresDuplicates() {
        val list = HomeLayout.add(HomeLayout.add(one(), "app:a", none), "app:b", none)
        assertEquals(one("app:a", "app:b"), list)
        assertEquals(list, HomeLayout.add(list, "app:a", none))
        assertEquals(one("app:c", "app:a", "app:b"), HomeLayout.add(list, "app:c", none, at = 0))
        assertEquals(one("app:a", "app:b", "app:c"), HomeLayout.add(list, "app:c", none, at = 99))
    }

    @Test fun addToAnotherPageCreatesItAndAKeyLivesOnOnePageOnly() {
        val two = HomeLayout.add(one("app:a"), "app:b", none, page = 1)
        assertEquals(listOf(listOf("app:a"), listOf("app:b")), two)
        assertEquals(two, HomeLayout.add(two, "app:b", none, page = 0))
        assertEquals(1, HomeLayout.pageOf(two, "app:b", none))
        assertNull(HomeLayout.pageOf(two, "app:z", none))
    }

    @Test fun linkedItemsCountAsTheirContact() {
        val links = LinkState().link("contact:x", "shortcut:s")
        assertEquals(one("contact:x"), HomeLayout.add(one(), "shortcut:s", links))
        assertTrue(HomeLayout.contains(one("contact:x"), "shortcut:s", links))
        assertFalse(HomeLayout.contains(one("contact:x"), "app:a", links))
    }

    @Test fun aCustomLinkStaysItsOwnTileEvenWhenLinkedToAContact() {
        val links = LinkState().withCustom(CustomLink("c1", "Docs", "https://example.com")).link("contact:x", "custom:c1")
        val stored = HomeLayout.add(one("contact:x"), "custom:c1", links)
        assertEquals(one("contact:x", "custom:c1"), stored)
        assertTrue(HomeLayout.contains(stored, "custom:c1", links))
        assertEquals(one("contact:x"), HomeLayout.remove(stored, "custom:c1", links).first)
        assertEquals(listOf("contact:x", "custom:c1"), HomeLayout.shownKeys(stored, links, emptySet(), emptySet()))
    }

    @Test fun removeReportsTheSlotAndUndoPutsItBack() {
        val list = one("app:a", "app:b", "app:c")
        val (after, slot) = HomeLayout.remove(list, "app:b", none)
        assertEquals(one("app:a", "app:c"), after)
        assertEquals(HomeSlot(0, 1), slot)
        assertEquals(list, HomeLayout.restore(after, "app:b", slot, none))
        assertEquals(list to null, HomeLayout.remove(list, "app:z", none))
    }

    @Test fun undoReturnsAnItemToItsOwnPage() {
        val pages = listOf(listOf("app:a"), listOf("app:b", "app:c"))
        val (after, slot) = HomeLayout.remove(pages, "app:b", none)
        assertEquals(HomeSlot(1, 0), slot)
        assertEquals(pages, HomeLayout.restore(after, "app:b", slot, none))
    }

    @Test fun reorderingKeepsHiddenItemsInPlace() {
        // app:h is hidden, so the screen shows a, b, c; dragging c to the front.
        val stored = one("app:a", "app:h", "app:b", "app:c")
        assertEquals(one("app:c", "app:h", "app:a", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:c", "app:a", "app:b"), none))
    }

    @Test fun droppingANewItemInsertsItWhereItWasShown() {
        val stored = one("app:a", "app:h", "app:b")
        assertEquals(one("app:a", "app:new", "app:h", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:a", "app:new", "app:b"), none))
        assertEquals(one("app:new", "app:a", "app:h", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:new", "app:a", "app:b"), none))
        assertEquals(one("app:new"), HomeLayout.applyShownOrder(one(), listOf("app:new"), none))
    }

    @Test fun reorderingOnePageLeavesTheOthersAlone() {
        val pages = listOf(listOf("app:a", "app:b"), listOf("app:c", "app:d"))
        assertEquals(
            listOf(listOf("app:a", "app:b"), listOf("app:d", "app:c")),
            HomeLayout.applyShownOrder(pages, listOf("app:d", "app:c"), none, page = 1),
        )
    }

    // ---- Hidden apps ----

    @Test fun hiddenAppsAreNeverShownButComeBackInPlace() {
        val stored = one("app:a/A#0", "app:h/H#0", "app:b/B#0")
        assertEquals(listOf("app:a/A#0", "app:b/B#0"), HomeLayout.shownKeys(stored, none, setOf("h/H#0"), emptySet()))
        assertEquals(stored.first(), HomeLayout.shownKeys(stored, none, emptySet(), emptySet()))
    }

    @Test fun shortcutsOfAFullyHiddenAppAreNotShown() {
        val stored = one("shortcut:h/chat#0", "app:a/A#0")
        assertEquals(listOf("app:a/A#0"), HomeLayout.shownKeys(stored, none, setOf("h/H#0"), setOf("h")))
    }

    // ---- Cleanup ----

    private fun catalog(
        shortcuts: Set<String>? = null,
        contacts: Set<String>? = null,
        custom: Set<String>? = null,
        mainUser: String? = null,
        stillInstalled: (String) -> Boolean = { false },
    ) = HomeLayout.Catalog(
        appKeys = setOf("app:a/A#0", "app:b/B#0"),
        installedPackages = setOf("a", "b"),
        shortcutKeys = shortcuts,
        contactKeys = contacts,
        deviceSettingKeys = setOf("devset:wifi"),
        customKeys = custom,
        stillInstalled = stillInstalled,
        mainUser = mainUser,
    )

    @Test fun uninstalledAppsAndTheirShortcutsAreDropped() {
        val stored = one("app:a/A#0", "app:gone/G#0", "shortcut:gone/x#0", "shortcut:a/x#0")
        assertEquals(one("app:a/A#0", "shortcut:a/x#0"), HomeLayout.prune(stored, catalog()))
    }

    @Test fun anAppBeingUpdatedKeepsItsPlace() {
        val stored = one("app:upd/U#0", "shortcut:upd/x#0")
        assertEquals(stored, HomeLayout.prune(stored, catalog(stillInstalled = { it == "upd" })))
    }

    @Test fun removedShortcutsAndContactsGoOnlyWhenTheirSourceIsKnown() {
        val stored = one("shortcut:a/old#0", "shortcut:a/new#0", "contact:gone", "contact:here")
        assertEquals(stored, HomeLayout.prune(stored, catalog()))
        assertEquals(
            one("shortcut:a/new#0", "contact:here"),
            HomeLayout.prune(stored, catalog(shortcuts = setOf("shortcut:a/new#0"), contacts = setOf("contact:here"))),
        )
    }

    @Test fun unknownDeviceSettingsAreDroppedAndNothingHappensBeforeAppsLoad() {
        val stored = one("devset:wifi", "devset:retired", "custom:x")
        assertEquals(one("devset:wifi", "custom:x"), HomeLayout.prune(stored, catalog()))
        assertEquals(stored, HomeLayout.prune(stored, HomeLayout.Catalog(emptySet(), emptySet())))
    }

    @Test fun deletedCustomLinksGoOnlyWhenTheyAreKnown() {
        val stored = one("custom:keep", "custom:gone")
        assertEquals(stored, HomeLayout.prune(stored, catalog()))
        assertEquals(one("custom:keep"), HomeLayout.prune(stored, catalog(custom = setOf("custom:keep"))))
    }

    @Test fun onlyTheMainUsersItemsArePrunedSoOtherProfilesSurviveBeingLocked() {
        // User 10's work profile or Private Space is locked or paused: its apps are not in the list, but not gone.
        val stored = one("app:a/A#0", "app:gone/G#0", "app:work/W#10", "shortcut:work/s#10", "app:gone2/G#0", "shortcut:gone2/x#0")
        assertEquals(
            one("app:a/A#0", "app:work/W#10", "shortcut:work/s#10"),
            HomeLayout.prune(stored, catalog(mainUser = "0")),
        )
        // Without a main user everything not listed goes, as before.
        assertEquals(one("app:a/A#0"), HomeLayout.prune(stored, catalog()))
    }

    @Test fun pruningKeepsEveryPage() {
        val pages = listOf(listOf("app:a/A#0", "app:gone/G#0"), emptyList(), listOf("app:gone/H#0", "app:b/B#0"))
        assertEquals(listOf(listOf("app:a/A#0"), emptyList(), listOf("app:b/B#0")), HomeLayout.prune(pages, catalog()))
    }

    @Test fun userOfReadsTheUserAfterTheLastHash() {
        assertEquals("10", HomeLayout.userOf("app:com.x/com.x.Main#10"))
        assertNull(HomeLayout.userOf("contact:abc"))
    }

    @Test fun appPackageReadsTheAppKey() {
        assertEquals("com.x", HomeLayout.appPackage("app:com.x/com.x.Main#0"))
        assertNull(HomeLayout.appPackage("shortcut:com.x/a#0"))
    }

    // ---- Persistence and pages ----

    @Test fun encodeRoundTripsInOrderWithoutDuplicates() {
        val keys = one("app:a/A#0", "contact:x", "shortcut:a/s#0", "devset:wifi")
        assertEquals(keys, HomeLayout.decode(HomeLayout.encode(keys)))
        assertEquals(one("a", "b"), HomeLayout.decode("a\n\nb\na\n"))
        assertEquals(one(), HomeLayout.decode(null))
    }

    @Test fun theFormatSavedBeforePagesReadsAsPageZero() {
        // What 0.13 wrote: the keys, one per line, no separator.
        val old = "app:a/A#0\ncontact:x\nshortcut:a/s#0\n"
        assertEquals(listOf(listOf("app:a/A#0", "contact:x", "shortcut:a/s#0")), HomeLayout.decode(old))
        // One page still saves in that same format, so nothing changes on disk (or in backups) until a second page exists.
        assertEquals("app:a/A#0\ncontact:x\nshortcut:a/s#0", HomeLayout.encode(HomeLayout.decode(old)))
        // Items keep their slots through the move to page-aware calls.
        val keys = HomeLayout.shownKeys(HomeLayout.decode(old), none, emptySet(), emptySet(), page = 0)
        assertEquals(listOf("app:a/A#0", "contact:x", "shortcut:a/s#0"), keys)
        assertEquals(emptyList<String>(), HomeLayout.shownKeys(HomeLayout.decode(old), none, emptySet(), emptySet(), page = 1))
        assertEquals(HomeLayout.decode(old).first().size, 3)
    }

    @Test fun savedPagesRoundTripIncludingEmptyOnes() {
        val pages = listOf(listOf("app:a/A#0", "app:b/B#0"), emptyList(), listOf("contact:x"), emptyList())
        assertEquals(pages, HomeLayout.decode(HomeLayout.encode(pages)))
        // A key can't be on two pages: the first one wins.
        assertEquals(listOf(listOf("a"), listOf("b")), HomeLayout.decode("a\n#page\na\nb"))
        assertEquals(listOf(emptyList<String>()), HomeLayout.decode(""))
    }

    @Test fun addingToTheOldFormatKeepsPageZeroIntact() {
        val old = HomeLayout.decode("app:a/A#0\napp:b/B#0")
        val next = HomeLayout.add(old, "app:c/C#0", none)
        assertEquals("app:a/A#0\napp:b/B#0\napp:c/C#0", HomeLayout.encode(next))
    }
}
