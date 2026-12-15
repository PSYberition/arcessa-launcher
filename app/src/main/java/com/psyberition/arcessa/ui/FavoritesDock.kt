package com.psyberition.arcessa.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.psyberition.arcessa.data.DockRows
import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.SearchApp
import com.psyberition.arcessa.data.SlotMetrics

/** Extra tap and highlight room around each dock icon in the default (icon-only) look. */
internal val DockHitPadding = 8.dp

/**
 * The favorites dock: icon-only items, one row or several, above the search pill and outside the blurred
 * grid, so it stays crisp. It is a slot grid like the Grid home: the [SharedSlotGrid] of the shared grid
 * places every favorite by [HandOrder] (bottom row first, from the thumb corner), draws each in the
 * shared [GridSlot], and takes its corners from [dockCorners].
 *
 * Default look: the first and last icons of a row sit exactly where the icons of the grid's outer
 * columns sit, with the rest spaced evenly between them; one item leans to the thumb's side.
 *
 * [coloredCards] look: equally sized cards, filled with each icon's background colour, spanning the
 * width of the grid with the grid's gaps. The dock is one group, so corners shared with a card beside, above or
 * below are small and the outer corners large.
 *
 * A dock with more favorites than its columns x rows holds scrolls its top row sideways, opening at the thumb's end.
 */
@Composable
fun FavoritesDock(
    items: List<HomeItem>,
    coloredCards: Boolean,
    iconSize: Dp,
    actions: ResultActions,
    iconEpoch: Int,
    /** Drag-and-drop and the screen reader's Move actions work only when this is true (the Custom order). */
    reorderEnabled: Boolean,
    /** The dock's items in their new order after a drag or a Move action. */
    onReorder: (List<HomeItem>) -> Unit,
    /** A drag was tried while [reorderEnabled] is false. */
    onReorderBlocked: () -> Unit,
    modifier: Modifier = Modifier,
    /** The dock's grid size (Settings > Grid size): null (Auto) spreads the items over the row as always. */
    slots: Int? = null,
    /** Name tags under the icons. */
    labels: Boolean = false,
    /** Rows (Settings > Grid size > Dock), already within what the screen allows. One is the classic dock. */
    rows: Int = 1,
    /** Positions in each row when [rows] is more than one: the grid size, or for Auto what fits. */
    perRow: Int = slots ?: items.size,
) {
    if (items.isEmpty()) return
    val leftHanded = LocalHandedness.current == Handedness.Left
    // [items] come as one row is drawn; the grid works in logical order and hands a new order back the same way.
    val logical = remember(items, leftHanded) { HandOrder.logical(items, leftHanded) }
    val byKey = remember(items) { items.associateBy { it.key } }
    val reorder = rememberReorderState(
        keys = logical.map { it.key },
        enabled = reorderEnabled,
        onReorder = { keys -> onReorder(HandOrder.arrange(keys.mapNotNull(byKey::get), leftHanded)) },
        onClick = { key -> byKey[key]?.let(actions.onClick) },
        onLongClick = { key -> byKey[key]?.let(actions.onLongClick) },
        onBlocked = onReorderBlocked,
    )
    val shownKeys = reorder.shownKeys
    val count = shownKeys.size
    // One row: the grid size, or for Auto as many positions as items. More rows: the positions in each.
    val columns = (if (rows > 1) perRow else slots ?: count).coerceAtLeast(1)
    val sizing = dockSizing(coloredCards, iconSize, columns)
    val corners = remember(count, columns, rows, leftHanded) { dockCorners(count, columns, rows, leftHanded) }
    SharedSlotGrid(
        count = count,
        columns = columns,
        maxRows = rows,
        leftHanded = leftHanded,
        cellHeight = dockRowHeight(iconSize, labels),
        sizing = sizing.row,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (reorder.isBusy) 1f else 0f)
            .reorderContainer(reorder),
        rowGap = CardSpacing,
        wrapHeight = true,
        scrollOverflow = sizing.scrolling,
        slotKey = { shownKeys[it] },
    ) { index ->
        val key = shownKeys[index]
        val item = byKey[key] ?: return@SharedSlotGrid
        val icon by rememberRenderedIcon(item.iconKey, actions, iconEpoch)
        val shape = remember(corners[index]) { corners[index].toShape() }
        GridSlot(
            shape = shape,
            label = item.label,
            fill = cardFill(icon).fill,
            reorder = SlotReorder(
                state = reorder,
                key = key,
                index = index,
                // Without a drag: the screen reader's custom actions, only while the order is the user's own.
                // One row steps through the row; several follow the screen (never around a row edge).
                moveActions = if (!reorder.canReorder) {
                    emptyList()
                } else {
                    dockMoveActions(reorder, key, index, if (rows > 1) columns else count, count, leftHanded)
                },
            ),
        ) {
            DockCell(item.label, labels, coloredCards) {
                ItemIcon(item, icon, iconSize, badgeAtStart = false, actions, iconEpoch)
            }
        }
    }
}

/** What goes inside a dock slot: the icon, with its name under it when name tags are on (the slot already tells the screen reader the name). */
@Composable
private fun DockCell(label: String, labels: Boolean, coloredCards: Boolean, icon: @Composable () -> Unit) {
    if (!labels) {
        icon()
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Spacer(Modifier.height(DockLabelSpacing))
        Text(
            text = label,
            modifier = Modifier.clearAndSetSemantics {},
            color = Color.White,
            style = MaterialTheme.typography.labelSmall.let { if (coloredCards) it else it.copy(shadow = LabelShadow) },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** How a dock's cells are sized: [row] for its rows, [scrolling] for a top row that holds more than fits. */
private class DockSizing(val row: SlotSizing, val scrolling: SlotSizing.Fixed)

/**
 * The dock's cell sizing for a grid [columns] wide (it is also how many fit across the screen when a row scrolls):
 * colored cards are equal and fill the width with the grid's gaps; the icon-only look spreads each row
 * so its outer icons sit where the outer icons of the card grids sit.
 */
@Composable
private fun dockSizing(coloredCards: Boolean, iconSize: Dp, columns: Int): DockSizing {
    val screen = LocalConfiguration.current.screenWidthDp.toFloat()
    return if (coloredCards) {
        DockSizing(
            row = SlotSizing.Equal(CardHorizontalMargin, CardSpacing),
            scrolling = SlotSizing.Fixed(
                cellWidth = SlotMetrics.overflowCardWidth(columns, screen, CardHorizontalMargin.value, CardSpacing.value).dp,
                gap = CardSpacing,
                sideMargin = CardHorizontalMargin,
            ),
        )
    } else {
        // The hit padding grows each item outwards, so the row starts that much before the first icon.
        val item = iconSize + DockHitPadding * 2
        val side = CardHorizontalMargin + CardInnerHorizontalPadding - DockHitPadding
        DockSizing(
            row = SlotSizing.Spread(item, side),
            scrolling = SlotSizing.Fixed(
                cellWidth = item,
                gap = SlotMetrics.overflowGap(columns, screen, side.value, item.value, CardSpacing.value).dp,
                sideMargin = side,
            ),
        )
    }
}

/** The screen reader's Move actions for a favorite at logical [index] of a dock grid, named by where it goes on screen. */
private fun dockMoveActions(
    state: ReorderState<String>,
    key: String,
    index: Int,
    columns: Int,
    count: Int,
    leftHanded: Boolean,
): List<CustomAccessibilityAction> = DockRows.moveDirections.mapNotNull { (direction, label) ->
    val target = DockRows.neighbor(index, direction, columns, count, leftHanded) ?: return@mapNotNull null
    CustomAccessibilityAction(label) { state.moveBy(key, target - index) }
}

/** The height of a dock of [rows] rows (see [dockRowHeight]), with the gaps between them. */
@Composable
fun dockHeight(iconSize: Dp, labels: Boolean, rows: Int): Dp {
    val count = rows.coerceAtLeast(1)
    return dockRowHeight(iconSize, labels) * count + CardSpacing * (count - 1)
}

/** The height of a dock row with icons of [iconSize], with or without name tags under them. */
@Composable
fun dockRowHeight(iconSize: Dp, labels: Boolean): Dp {
    if (!labels) return cardHeight(iconSize)
    val line = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() }
    return maxOf(cardHeight(iconSize), iconSize + DockLabelSpacing + line + CardInnerVerticalPadding * 2)
}

internal val DockLabelSpacing = 2.dp

/**
 * The search apps bar: while the search pill has text it takes the favorites dock's place, same
 * layer (unblurred) and same layout (one row of the shared slot grid), with the default search app first.
 * Tapping an app runs the current query there. More apps than [capacity] scroll horizontally.
 */
@Composable
fun SearchAppsBar(
    apps: List<SearchApp>,
    coloredCards: Boolean,
    iconSize: Dp,
    capacity: Int,
    actions: ResultActions,
    iconEpoch: Int,
    onPick: (SearchApp) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((SearchApp) -> Unit)? = null,
) {
    if (apps.isEmpty()) return
    // Like the dock: the first app is in the thumb's corner.
    val leftHanded = LocalHandedness.current == Handedness.Left
    val columns = (if (apps.size > capacity) capacity else apps.size).coerceAtLeast(1)
    val sizing = dockSizing(coloredCards, iconSize, columns)
    val corners = remember(apps.size, columns, leftHanded) { dockCorners(apps.size, columns, 1, leftHanded) }
    SharedSlotGrid(
        count = apps.size,
        columns = columns,
        maxRows = 1,
        leftHanded = leftHanded,
        cellHeight = dockRowHeight(iconSize, labels = false),
        sizing = sizing.row,
        modifier = modifier.fillMaxWidth(),
        rowGap = CardSpacing,
        wrapHeight = true,
        scrollOverflow = sizing.scrolling,
    ) { index ->
        val app = apps[index]
        val icon by rememberRenderedIcon(app.iconKey(), actions, iconEpoch)
        val shape = remember(corners[index]) { corners[index].toShape() }
        GridSlot(
            shape = shape,
            label = "Search in ${app.label}",
            fill = cardFill(icon).fill,
            onClick = { onPick(app) },
            onLongClick = onLongPress?.let { l -> { l(app) } },
        ) {
            icon?.let { Image(bitmap = it.image, contentDescription = null, modifier = Modifier.size(iconSize)) }
        }
    }
}
