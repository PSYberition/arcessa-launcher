package com.psyberition.arcessa.data

/** Where a long-pressed card is; decides which Remove comes first. */
enum class ItemMenuSource { Grid, History, Dock, Home }

/** The actions the long-press menu of a card can offer, without the Move entries (drag and drop replaces them). */
enum class ItemMenuAction {
    RemoveFromHome,
    RemoveFromFavorites,
    AddToFavorites,
    RemoveFromHistory,
    /** Takes the app out of the folder it was pressed in (#143): untags it. */
    RemoveFromFolder,
    /** A folder's apps: the tag editor for its tag (#143). */
    EditFolderApps,
    AppInfo,
    EditTags,
    Link,
    Unlink,
    OpenInContacts,
    Hide,
    ExcludeFromHistory,
    Uninstall,
}

/** What the long-pressed card is and where it is, as far as the menu's actions depend on it. */
data class ItemMenuFacts(
    val source: ItemMenuSource,
    /** Grid home, or the card was pressed on the home page: Remove from Home applies (things are added by dragging them onto Home, #92). */
    val homeActions: Boolean,
    val onHome: Boolean,
    /** A settings page or custom link can't be favorited. */
    val canFavorite: Boolean,
    val isFavorite: Boolean,
    val isApp: Boolean,
    val isContact: Boolean,
    val isShortcut: Boolean,
    val linked: Boolean,
    val canUninstall: Boolean,
    /** The card is a Home folder (#143). */
    val isFolder: Boolean = false,
    /** The card was pressed inside a folder's overlay (#143): Remove from folder comes first. */
    val inFolder: Boolean = false,
)

/**
 * The long-press menu's actions, laid out on two sides of a two-column grid ([slots]):
 * - The thumb side (nearest the thumb) holds the ordinary actions, bottom-up. Its bottom cell, the
 *   thumb corner, gets the most useful one: App info, otherwise the first other ordinary action. There is no
 *   Add to Home: an item goes on Home by holding it and dragging it there (#92).
 * - The far side (away from the thumb, #46: destructive or secondary actions take a little extra
 *   reach) holds the Remove actions and the other destructive ones. The first Remove is on the bottom
 *   row, so it's still easy to find; a second Remove goes on the far side of the next row up. Hide app
 *   (or Unhide app) and Uninstall follow higher up the far side.
 * Which Remove comes first depends on where the card was pressed: on the home page "Remove from
 * Home", in the dock "Remove from favorites", in history "Remove from history"; elsewhere Remove from
 * Home, then Remove from favorites.
 */
object ItemMenu {
    private val removes = setOf(ItemMenuAction.RemoveFromFolder, ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromFavorites, ItemMenuAction.RemoveFromHistory)

    /** The actions that go on the far side: the Removes plus Hide app and Uninstall. */
    private val farSideActions = removes + setOf(ItemMenuAction.Hide, ItemMenuAction.Uninstall)

    /** Every action the menu offers, thumb-side actions first, then the far-side ones; no placement yet. */
    fun actions(f: ItemMenuFacts): List<ItemMenuAction> = nearSide(f) + farSide(f)

    private fun removesInOrder(f: ItemMenuFacts): List<ItemMenuAction> {
        val order = when (f.source) {
            ItemMenuSource.Dock -> listOf(ItemMenuAction.RemoveFromFavorites, ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromHistory)
            ItemMenuSource.History -> listOf(ItemMenuAction.RemoveFromHistory, ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromFavorites)
            else -> listOf(ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromFavorites, ItemMenuAction.RemoveFromHistory)
        }
        val inFolder = if (f.inFolder) listOf(ItemMenuAction.RemoveFromFolder) else emptyList()
        return inFolder + order.filter { r ->
            when (r) {
                ItemMenuAction.RemoveFromHome -> f.homeActions && f.onHome
                ItemMenuAction.RemoveFromFavorites -> f.canFavorite && f.isFavorite
                else -> f.source == ItemMenuSource.History
            }
        }
    }

    /** The thumb-side actions, bottom-up. */
    private fun nearSide(f: ItemMenuFacts): List<ItemMenuAction> {
        val out = ArrayList<ItemMenuAction>()
        if (f.isApp) out += ItemMenuAction.AppInfo
        if (f.isFolder) out += ItemMenuAction.EditFolderApps
        if (f.canFavorite && !f.isFavorite) out += ItemMenuAction.AddToFavorites
        // No Rename: the menu's title is tapped to rename the item instead (#65).
        if (f.isApp) out += ItemMenuAction.EditTags
        if (f.isContact || f.isShortcut) out += ItemMenuAction.Link
        if ((f.isContact || f.isShortcut) && f.linked) out += ItemMenuAction.Unlink
        if (f.isContact) out += ItemMenuAction.OpenInContacts
        if (f.isApp) out += ItemMenuAction.ExcludeFromHistory
        return out
    }

    /** The far-side actions, bottom-up: the Removes, then Hide app, then Uninstall. */
    private fun farSide(f: ItemMenuFacts): List<ItemMenuAction> {
        val out = ArrayList(removesInOrder(f))
        if (f.isApp) {
            out += ItemMenuAction.Hide
            if (f.canUninstall) out += ItemMenuAction.Uninstall
        }
        return out
    }

    /**
     * The menu's cells in logical order for [HandOrder]: logical 2r is row r from the bottom on the
     * thumb side, logical 2r + 1 the same row on the far side. Null is an empty cell (one side shorter
     * than the other, or nothing for the thumb corner). When the far side has destructive actions but
     * no Remove, its bottom cell stays empty and they start one row up, so they sit higher up.
     */
    fun slots(f: ItemMenuFacts): List<ItemMenuAction?> {
        val near = nearSide(f)
        val farActions = farSide(f)
        val far: List<ItemMenuAction?> = if (farActions.isNotEmpty() && farActions.none { it in removes }) {
            listOf(null) + farActions
        } else {
            farActions
        }
        val rows = maxOf(near.size, far.size)
        if (rows == 0) return emptyList()
        val out = ArrayList<ItemMenuAction?>()
        for (r in 0 until rows) {
            out += near.getOrNull(r)
            out += far.getOrNull(r)
        }
        while (out.isNotEmpty() && out.last() == null) out.removeAt(out.lastIndex)
        return out
    }

    /** Whether [action] goes on the side away from the thumb. */
    fun isFarSide(action: ItemMenuAction) = action in farSideActions

    /** Whether [action] removes the card from somewhere; drawn in the remove colour so it's easy to find. */
    fun isRemove(action: ItemMenuAction) = action == ItemMenuAction.RemoveFromFolder || action == ItemMenuAction.RemoveFromHome ||
        action == ItemMenuAction.RemoveFromFavorites || action == ItemMenuAction.RemoveFromHistory
}

/**
 * One screen reader Move action: its [label] (named by where it goes on screen) and the drawing slot
 * [target] it moves the item to.
 */
data class ScreenMove(val label: String, val target: Int)

/**
 * The screen reader's non-drag reorder path (#22): the Move actions for the item in drawing slot
 * [index], by the same screen-neighbour lookup the menus used to use, so "Move left" always moves
 * left on screen and nothing wraps around a row edge.
 */
object ScreenMoves {
    fun forSlot(index: Int, columns: Int, count: Int, leftHanded: Boolean): List<ScreenMove> =
        DockRows.moveDirections.mapNotNull { (direction, label) ->
            DockRows.neighbor(index, direction, columns, count, leftHanded)?.let { ScreenMove(label, it) }
        }

    /** Moving a home item to another page: previous when there is one, next (or a new page) when it fits. */
    fun pageMoves(page: Int, pageCount: Int, itemsOnPage: Int): List<String> = listOfNotNull(
        if (page > 0) "Move to previous page" else null,
        // Past the last page only when something stays behind, so no empty page is left in the middle.
        if (page < pageCount - 1 || (itemsOnPage > 1 && pageCount < HomeLayout.MAX_PAGES)) "Move to next page" else null,
    )
}
