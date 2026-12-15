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

    @Test fun addAppendsOrInsertsAndIgnoresDuplicates() {
        val list = HomeLayout.add(HomeLayout.add(emptyList(), "app:a", none), "app:b", none)
        assertEquals(listOf("app:a", "app:b"), list)
        assertEquals(list, HomeLayout.add(list, "app:a", none))
        assertEquals(listOf("app:c", "app:a", "app:b"), HomeLayout.add(list, "app:c", none, at = 0))
        assertEquals(listOf("app:a", "app:b", "app:c"), HomeLayout.add(list, "app:c", none, at = 99))
    }

    @Test fun linkedItemsCountAsTheirContact() {
        val links = LinkState().link("contact:x", "shortcut:s")
        assertEquals(listOf("contact:x"), HomeLayout.add(emptyList(), "shortcut:s", links))
        assertTrue(HomeLayout.contains(listOf("contact:x"), "shortcut:s", links))
        assertFalse(HomeLayout.contains(listOf("contact:x"), "app:a", links))
    }

    @Test fun removeReportsTheSlotAndUndoPutsItBack() {
        val list = listOf("app:a", "app:b", "app:c")
        val (after, index) = HomeLayout.remove(list, "app:b", none)
        assertEquals(listOf("app:a", "app:c"), after)
        assertEquals(1, index)
        assertEquals(list, HomeLayout.restore(after, "app:b", index, none))
        assertEquals(list to -1, HomeLayout.remove(list, "app:z", none))
    }

    @Test fun reorderingKeepsHiddenItemsInPlace() {
        // app:h is hidden, so the screen shows a, b, c; dragging c to the front.
        val stored = listOf("app:a", "app:h", "app:b", "app:c")
        assertEquals(listOf("app:c", "app:h", "app:a", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:c", "app:a", "app:b"), none))
    }

    @Test fun droppingANewItemInsertsItWhereItWasShown() {
        val stored = listOf("app:a", "app:h", "app:b")
        assertEquals(listOf("app:a", "app:new", "app:h", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:a", "app:new", "app:b"), none))
        assertEquals(listOf("app:new", "app:a", "app:h", "app:b"), HomeLayout.applyShownOrder(stored, listOf("app:new", "app:a", "app:b"), none))
        assertEquals(listOf("app:new"), HomeLayout.applyShownOrder(emptyList(), listOf("app:new"), none))
    }

    // ---- Hidden apps ----

    @Test fun hiddenAppsAreNeverShownButComeBackInPlace() {
        val stored = listOf("app:a/A#0", "app:h/H#0", "app:b/B#0")
        assertEquals(listOf("app:a/A#0", "app:b/B#0"), HomeLayout.shownKeys(stored, none, setOf("h/H#0"), emptySet()))
        assertEquals(stored, HomeLayout.shownKeys(stored, none, emptySet(), emptySet()))
    }

    @Test fun shortcutsOfAFullyHiddenAppAreNotShown() {
        val stored = listOf("shortcut:h/chat#0", "app:a/A#0")
        assertEquals(listOf("app:a/A#0"), HomeLayout.shownKeys(stored, none, setOf("h/H#0"), setOf("h")))
    }

    // ---- Cleanup ----

    private fun catalog(
        shortcuts: Set<String>? = null,
        contacts: Set<String>? = null,
        stillInstalled: (String) -> Boolean = { false },
    ) = HomeLayout.Catalog(
        appKeys = setOf("app:a/A#0", "app:b/B#0"),
        installedPackages = setOf("a", "b"),
        shortcutKeys = shortcuts,
        contactKeys = contacts,
        deviceSettingKeys = setOf("devset:wifi"),
        stillInstalled = stillInstalled,
    )

    @Test fun uninstalledAppsAndTheirShortcutsAreDropped() {
        val stored = listOf("app:a/A#0", "app:gone/G#0", "shortcut:gone/x#0", "shortcut:a/x#0")
        assertEquals(listOf("app:a/A#0", "shortcut:a/x#0"), HomeLayout.prune(stored, catalog()))
    }

    @Test fun anAppBeingUpdatedKeepsItsPlace() {
        val stored = listOf("app:upd/U#0", "shortcut:upd/x#0")
        assertEquals(stored, HomeLayout.prune(stored, catalog(stillInstalled = { it == "upd" })))
    }

    @Test fun removedShortcutsAndContactsGoOnlyWhenTheirSourceIsKnown() {
        val stored = listOf("shortcut:a/old#0", "shortcut:a/new#0", "contact:gone", "contact:here")
        assertEquals(stored, HomeLayout.prune(stored, catalog()))
        assertEquals(
            listOf("shortcut:a/new#0", "contact:here"),
            HomeLayout.prune(stored, catalog(shortcuts = setOf("shortcut:a/new#0"), contacts = setOf("contact:here"))),
        )
    }

    @Test fun unknownDeviceSettingsAreDroppedAndNothingHappensBeforeAppsLoad() {
        val stored = listOf("devset:wifi", "devset:retired", "custom:x")
        assertEquals(listOf("devset:wifi", "custom:x"), HomeLayout.prune(stored, catalog()))
        assertEquals(stored, HomeLayout.prune(stored, HomeLayout.Catalog(emptySet(), emptySet())))
    }

    @Test fun appPackageReadsTheAppKey() {
        assertEquals("com.x", HomeLayout.appPackage("app:com.x/com.x.Main#0"))
        assertNull(HomeLayout.appPackage("shortcut:com.x/a#0"))
    }

    // ---- Persistence ----

    @Test fun encodeRoundTripsInOrderWithoutDuplicates() {
        val keys = listOf("app:a/A#0", "contact:x", "shortcut:a/s#0", "devset:wifi")
        assertEquals(keys, HomeLayout.decode(HomeLayout.encode(keys)))
        assertEquals(listOf("a", "b"), HomeLayout.decode("a\n\nb\na\n"))
        assertEquals(emptyList<String>(), HomeLayout.decode(null))
    }
}
