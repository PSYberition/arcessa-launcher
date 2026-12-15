package com.psyberition.arcessa.data

/** Where a long-pressed card is; decides which Remove comes first. */
enum class ItemMenuSource { Grid, History, Dock, Home }

/** The actions the long-press menu of a card can offer, without the Move entries (drag and drop replaces them). */
enum class ItemMenuAction {
    RemoveFromHome,
    AddToHome,
    RemoveFromFavorites,
    AddToFavorites,
    RemoveFromHistory,
    AppInfo,
    Rename,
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
    /** Grid home, or the card was pressed on the home page: the Add/Remove from Home actions apply. */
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
)

/**
 * The long-press menu's actions in thumb-first order: most used first, so the first is drawn in the
 * thumb corner of the bottom row ([HandOrder]). Remove comes first where the card was pressed: on the
 * home page "Remove from Home", in the dock "Remove from favorites", in history "Remove from
 * history"; elsewhere Remove from Home, then Remove from favorites. Then the other placement
 * actions, then the app's own actions, with Uninstall last.
 */
object ItemMenu {
    fun actions(f: ItemMenuFacts): List<ItemMenuAction> {
        val out = ArrayList<ItemMenuAction>()
        val removes = when (f.source) {
            ItemMenuSource.Dock -> listOf(ItemMenuAction.RemoveFromFavorites, ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromHistory)
            ItemMenuSource.History -> listOf(ItemMenuAction.RemoveFromHistory, ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromFavorites)
            else -> listOf(ItemMenuAction.RemoveFromHome, ItemMenuAction.RemoveFromFavorites, ItemMenuAction.RemoveFromHistory)
        }
        for (r in removes) {
            val applies = when (r) {
                ItemMenuAction.RemoveFromHome -> f.homeActions && f.onHome
                ItemMenuAction.RemoveFromFavorites -> f.canFavorite && f.isFavorite
                else -> f.source == ItemMenuSource.History
            }
            if (applies) out += r
        }
        if (f.homeActions && !f.onHome) out += ItemMenuAction.AddToHome
        if (f.canFavorite && !f.isFavorite) out += ItemMenuAction.AddToFavorites
        if (f.isApp) {
            out += ItemMenuAction.AppInfo
            out += ItemMenuAction.Rename
            out += ItemMenuAction.EditTags
        }
        if (f.isContact || f.isShortcut) out += ItemMenuAction.Link
        if ((f.isContact || f.isShortcut) && f.linked) out += ItemMenuAction.Unlink
        if (f.isContact) out += ItemMenuAction.OpenInContacts
        if (f.isApp) {
            out += ItemMenuAction.Hide
            out += ItemMenuAction.ExcludeFromHistory
            if (f.canUninstall) out += ItemMenuAction.Uninstall
        }
        return out
    }

    /** Whether [action] removes the card from somewhere; drawn in the remove colour so it's easy to find. */
    fun isRemove(action: ItemMenuAction) = action == ItemMenuAction.RemoveFromHome ||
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
