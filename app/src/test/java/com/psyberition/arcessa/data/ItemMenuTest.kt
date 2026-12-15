package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemMenuTest {
    private fun app(
        source: ItemMenuSource,
        onHome: Boolean = true,
        favorite: Boolean = true,
        homeActions: Boolean = true,
        uninstall: Boolean = true,
    ) = ItemMenuFacts(source, homeActions, onHome, canFavorite = true, isFavorite = favorite, isApp = true, isContact = false, isShortcut = false, linked = false, canUninstall = uninstall)

    /** Where each action is drawn, as "row,column" with row 0 at the top, for [leftHanded]. */
    private fun drawn(actions: List<ItemMenuAction>, leftHanded: Boolean): Map<ItemMenuAction, Pair<Int, Int>> =
        actions.indices.associate { i ->
            val slot = HandOrder.slotOf(i, actions.size, 2, leftHanded)
            actions[i] to (slot / 2 to slot % 2)
        }

    @Test
    fun homeMenuStartsWithRemoveFromHomeAndHasNoMoves() {
        val actions = ItemMenu.actions(app(ItemMenuSource.Home))
        assertEquals(ItemMenuAction.RemoveFromHome, actions.first())
        assertEquals(ItemMenuAction.RemoveFromFavorites, actions[1])
        assertTrue(actions.none { it.name.startsWith("Move") })
    }

    @Test
    fun dockMenuStartsWithRemoveFromFavorites() {
        val actions = ItemMenu.actions(app(ItemMenuSource.Dock))
        assertEquals(ItemMenuAction.RemoveFromFavorites, actions.first())
        assertEquals(ItemMenuAction.RemoveFromHome, actions[1])
    }

    @Test
    fun historyMenuStartsWithRemoveFromHistory() {
        assertEquals(ItemMenuAction.RemoveFromHistory, ItemMenu.actions(app(ItemMenuSource.History)).first())
    }

    @Test
    fun removeSitsInTheThumbCornerOfTheBottomRow() {
        val actions = ItemMenu.actions(app(ItemMenuSource.Home))
        val rows = (actions.size + 1) / 2
        assertEquals(rows - 1 to 1, drawn(actions, leftHanded = false)[ItemMenuAction.RemoveFromHome])
        assertEquals(rows - 1 to 0, drawn(actions, leftHanded = true)[ItemMenuAction.RemoveFromHome])
        // Uninstall is last, furthest from the thumb.
        assertEquals(ItemMenuAction.Uninstall, actions.last())
    }

    @Test
    fun notOnHomeOffersAddInsteadOfRemove() {
        val actions = ItemMenu.actions(app(ItemMenuSource.Grid, onHome = false, favorite = false))
        assertFalse(ItemMenuAction.RemoveFromHome in actions)
        assertEquals(ItemMenuAction.AddToHome, actions.first())
        assertEquals(ItemMenuAction.AddToFavorites, actions[1])
    }

    @Test
    fun minimalHomeHasNoHomeActions() {
        val actions = ItemMenu.actions(app(ItemMenuSource.Grid, homeActions = false))
        assertFalse(ItemMenuAction.RemoveFromHome in actions)
        assertFalse(ItemMenuAction.AddToHome in actions)
    }

    @Test
    fun removesAreMarked() {
        assertTrue(ItemMenu.isRemove(ItemMenuAction.RemoveFromHome))
        assertTrue(ItemMenu.isRemove(ItemMenuAction.RemoveFromFavorites))
        assertFalse(ItemMenu.isRemove(ItemMenuAction.Uninstall))
    }
}
