package com.psyberition.arcessa.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.psyberition.arcessa.data.DockRows
import com.psyberition.arcessa.data.DockScroll
import com.psyberition.arcessa.data.HomeGrid
import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.SearchApp

/** Extra tap and highlight room around each dock icon in the default (icon-only) look. */
private val DockHitPadding = 8.dp

/**
 * The favorites dock: one row of icon-only items that does not scroll. It lives above the search
 * pill and outside the blurred grid, so it stays crisp.
 *
 * Default look: the first and last icons sit exactly where the icons of the grid's outer columns
 * sit (left column icon x and right column icon x), with the rest spaced evenly between them; one
 * item is centred, two take the two outer positions.
 *
 * [coloredCards] look: equally sized cards, filled with each icon's background colour, spanning the
 * width of the grid with the grid's gaps. The row is one block, so the first card's left corners and
 * the last card's right corners are large and the corners between cards are small (see [rowCorners]).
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
    if (rows > 1) {
        MultiRowDock(items, coloredCards, iconSize, actions, iconEpoch, reorderEnabled, onReorder, onReorderBlocked, modifier, perRow, rows, labels)
        return
    }
    val byKey = remember(items) { items.associateBy { it.key } }
    val reorder = rememberReorderState(
        keys = items.map { it.key },
        enabled = reorderEnabled,
        onReorder = { keys -> onReorder(keys.mapNotNull(byKey::get)) },
        onClick = { key -> byKey[key]?.let(actions.onClick) },
        onLongClick = { key -> byKey[key]?.let(actions.onLongClick) },
        onBlocked = onReorderBlocked,
    )
    // What is drawn: the live preview while a favorite is being dragged, otherwise the dock's own order.
    val shown = reorder.shownKeys.mapNotNull(byKey::get)
    IconDockRow(
        count = shown.size,
        coloredCards = coloredCards,
        iconSize = iconSize,
        iconKey = { shown[it].iconKey },
        label = { shown[it].label },
        onClick = { actions.onClick(shown[it]) },
        onLongClick = { actions.onLongClick(shown[it]) },
        icon = { index, corners ->
            val item = shown[index]
            val icon by rememberRenderedIcon(item.iconKey, actions, iconEpoch)
            ItemIcon(item, icon, iconSize, badgeAtStart = false, actions, iconEpoch)
        },
        actions = actions,
        iconEpoch = iconEpoch,
        modifier = modifier,
        slots = slots,
        labels = labels,
        reorder = DockReorder(
            state = reorder,
            keyOf = { shown[it].key },
            // Without a drag: the screen reader's custom actions, only while the order is the user's own.
            moveActions = { index ->
                if (!reorder.canReorder) {
                    emptyList()
                } else {
                    listOfNotNull(
                        if (index > 0) CustomAccessibilityAction("Move left") { reorder.moveBy(shown[index].key, -1) } else null,
                        if (index < shown.lastIndex) CustomAccessibilityAction("Move right") { reorder.moveBy(shown[index].key, 1) } else null,
                    )
                }
            },
        ),
    )
}

/**
 * The dock with more than one row: rows stacked upwards from the search bar, filled by [DockRows]
 * (bottom row first, from the thumb corner). Every row is an [IconDockRow] with [perRow] positions, so
 * columns line up and a part-filled top row keeps its items above the ones below. One reorder state
 * spans all rows, in logical order (first favorite first), so a drag can move a favorite to any row.
 */
@Composable
private fun MultiRowDock(
    items: List<HomeItem>,
    coloredCards: Boolean,
    iconSize: Dp,
    actions: ResultActions,
    iconEpoch: Int,
    reorderEnabled: Boolean,
    onReorder: (List<HomeItem>) -> Unit,
    onReorderBlocked: () -> Unit,
    modifier: Modifier,
    perRow: Int,
    rows: Int,
    labels: Boolean,
) {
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
    val indexOfKey = remember(shownKeys) { shownKeys.withIndex().associate { it.value to it.index } }
    val drawnRows = DockRows.rows(shownKeys.mapNotNull(byKey::get), perRow, rows, leftHanded)
    val columns = perRow.coerceAtLeast(1)
    // Colored cards: the whole dock is one group, so corners shared with a card above or below are small
    // too (the shared grid's corner rule). A dock with more than fits scrolls its top row; that keeps row corners.
    val fits = shownKeys.size <= columns * rows
    val groups = remember(shownKeys.size, columns, leftHanded, fits) {
        if (fits) slotGridCorners(List(shownKeys.size) { true }, columns, leftHanded) else null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (reorder.isBusy) 1f else 0f)
            .reorderContainer(reorder),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        drawnRows.forEachIndexed { rowIndex, row ->
            // Keyed from the bottom row, so a row appearing on top doesn't rebuild the ones below.
            androidx.compose.runtime.key(drawnRows.size - rowIndex) {
                IconDockRow(
                    count = row.size,
                    coloredCards = coloredCards,
                    iconSize = iconSize,
                    iconKey = { row[it].iconKey },
                    label = { row[it].label },
                    onClick = { actions.onClick(row[it]) },
                    onLongClick = { actions.onLongClick(row[it]) },
                    icon = { index, _ ->
                        val item = row[index]
                        val icon by rememberRenderedIcon(item.iconKey, actions, iconEpoch)
                        ItemIcon(item, icon, iconSize, badgeAtStart = false, actions, iconEpoch)
                    },
                    actions = actions,
                    iconEpoch = iconEpoch,
                    slots = columns,
                    labels = labels,
                    cornersOf = groups?.let { g -> { local -> g.getOrElse(indexOfKey[row[local].key] ?: -1) { CardCorners.All } } },
                    reorder = DockReorder(
                        state = reorder,
                        keyOf = { row[it].key },
                        indexOf = { indexOfKey[row[it].key] ?: 0 },
                        ownContainer = false,
                        moveActions = { local ->
                            val key = row[local].key
                            val index = indexOfKey[key]
                            if (index == null || !reorder.canReorder) {
                                emptyList()
                            } else {
                                dockMoveActions(reorder, key, index, columns, shownKeys.size, leftHanded)
                            }
                        },
                    ),
                )
            }
        }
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

/**
 * What [IconDockRow] needs to let its slots be dragged into a new order. [keyOf] and [moveActions] take
 * the position in the row; [indexOf] turns it into the slot number in [state] (the same in a single row).
 * [ownContainer] false leaves the gesture to a container around several rows.
 */
internal class DockReorder(
    val state: ReorderState<String>,
    val keyOf: (index: Int) -> String,
    val moveActions: (index: Int) -> List<CustomAccessibilityAction>,
    val indexOf: (index: Int) -> Int = { it },
    val ownContainer: Boolean = true,
)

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

private val DockLabelSpacing = 2.dp

/**
 * The shared row of the favorites dock and the search apps bar. [icon] draws the picture inside the
 * item. When [scrollWhenOverflow] is set and more than [capacity] items are given, the row scrolls
 * horizontally with items spaced as if exactly [capacity] of them fitted.
 *
 * [slots] (the dock's grid size; null = Auto) makes the row exactly that many positions wide: the
 * items, already in drawing order, fill it from the thumb's end by [HandOrder] and the empty
 * positions are on the far side; more items than [slots] scroll. [labels] puts each name under its icon.
 */
@Composable
internal fun IconDockRow(
    count: Int,
    coloredCards: Boolean,
    iconSize: Dp,
    iconKey: (Int) -> String,
    label: (Int) -> String,
    onClick: (Int) -> Unit,
    onLongClick: ((Int) -> Unit)?,
    actions: ResultActions,
    iconEpoch: Int,
    modifier: Modifier = Modifier,
    scrollWhenOverflow: Boolean = false,
    capacity: Int = Int.MAX_VALUE,
    reorder: DockReorder? = null,
    startAtEnd: Boolean = false,
    slots: Int? = null,
    labels: Boolean = false,
    /** Colored cards' corners per item, when the row is part of a bigger group (a dock of several rows); null = this row alone. */
    cornersOf: ((Int) -> CardCorners)? = null,
    icon: @Composable (index: Int, corners: CardCorners) -> Unit,
) {
    val leftHanded = LocalHandedness.current == Handedness.Left
    val cornersAt: (Int) -> CardCorners = cornersOf ?: { index -> rowCorners(index, count) }
    // What goes inside a slot: the icon, with its name under it when name tags are on. The slot
    // already tells the screen reader the name, so the drawn one is left out of its semantics.
    val cell: @Composable (Int, CardCorners) -> Unit = if (!labels) icon else { index, corners ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            icon(index, corners)
            Spacer(Modifier.height(DockLabelSpacing))
            Text(
                text = label(index),
                modifier = Modifier.clearAndSetSemantics {},
                color = Color.White,
                style = MaterialTheme.typography.labelSmall.let { if (coloredCards) it else it.copy(shadow = LabelShadow) },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    // The row is drawn above its neighbours (the search pill) while a favorite is being dragged.
    val container = if (reorder != null && reorder.ownContainer) {
        Modifier.zIndex(if (reorder.state.isBusy) 1f else 0f).reorderContainer(reorder.state)
    } else {
        Modifier
    }
    if (count == 0) return
    val height = dockRowHeight(iconSize, labels)
    val fixed = slots?.coerceAtLeast(1)
    val rowCapacity = fixed ?: capacity
    val overflow = (scrollWhenOverflow || fixed != null) && count > rowCapacity
    // A fixed-size row with room to spare: empty positions on the side away from the thumb.
    val empty = if (fixed != null && !overflow) fixed - count else 0
    val emptyBefore = if (leftHanded) 0 else empty
    val emptyAfter = empty - emptyBefore
    val openAtEnd = startAtEnd || (fixed != null && !leftHanded)
    val scroll = rememberScrollState()
    // A scrolling row opens at the thumb's end, where its first item is, and follows that end while its
    // content changes. Once the user has dragged it, it stays where they left it.
    var userScrolled by remember(overflow, openAtEnd) { mutableStateOf(false) }
    LaunchedEffect(scroll, overflow, openAtEnd) {
        scroll.interactionSource.interactions.collect { if (it is DragInteraction.Start) userScrolled = true }
    }
    LaunchedEffect(scroll.maxValue, overflow, openAtEnd, userScrolled) {
        if (DockScroll.snapsToThumbEnd(overflow, openAtEnd, userScrolled)) scroll.scrollTo(scroll.maxValue)
    }
    if (coloredCards) {
        val screenWidth = LocalConfiguration.current.screenWidthDp.dp
        val cardWidth = if (overflow) {
            (screenWidth - CardHorizontalMargin * 2 - CardSpacing * (rowCapacity - 1)) / rowCapacity
        } else {
            0.dp
        }
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(container)
                .then(if (overflow) Modifier.horizontalScroll(scroll) else Modifier)
                .padding(horizontal = CardHorizontalMargin),
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            repeat(emptyBefore) { Spacer(Modifier.weight(1f)) }
            for (index in 0 until count) {
                DockSlot(
                    iconKey(index), label(index), cornersAt(index), height, actions, iconEpoch,
                    onClick = { onClick(index) },
                    onLongClick = onLongClick?.let { l -> { l(index) } },
                    modifier = if (overflow) Modifier.width(cardWidth) else Modifier.weight(1f),
                    reorder = reorder?.let { SlotReorder(it, index) },
                ) { cell(index, cornersAt(index)) }
            }
            repeat(emptyAfter) { Spacer(Modifier.weight(1f)) }
        }
    } else {
        // The hit padding grows each item outwards, so the row starts that much before the first icon.
        val itemWidth = iconSize + DockHitPadding * 2
        val screenWidth = LocalConfiguration.current.screenWidthDp.dp
        val sidePadding = CardHorizontalMargin + CardInnerHorizontalPadding - DockHitPadding
        // Gap that puts exactly [rowCapacity] items on the two outer icon positions.
        val spreadGap = if (overflow && rowCapacity > 1) {
            ((screenWidth - sidePadding * 2 - itemWidth * rowCapacity) / (rowCapacity - 1)).coerceAtLeast(CardSpacing)
        } else {
            CardSpacing
        }
        Row(
            modifier = modifier
                .fillMaxWidth()
                .then(container)
                .then(if (overflow) Modifier.horizontalScroll(scroll) else Modifier)
                .padding(horizontal = sidePadding),
            horizontalArrangement = when {
                overflow -> Arrangement.spacedBy(spreadGap)
                // A fixed-size row spreads its positions (empty ones included) like a full row.
                fixed != null -> if (fixed == 1) {
                    if (leftHanded) Arrangement.Start else Arrangement.End
                } else {
                    Arrangement.SpaceBetween
                }
                // A lone icon leans to the preferred side instead of sitting in the middle.
                count == 1 -> if (LocalHandedness.current == Handedness.Right) Arrangement.End else Arrangement.Start
                else -> Arrangement.SpaceBetween
            },
        ) {
            repeat(emptyBefore) { Spacer(Modifier.width(itemWidth)) }
            for (index in 0 until count) {
                val corners = cornersAt(index)
                DockSlot(
                    iconKey(index), label(index), corners, height, actions, iconEpoch,
                    onClick = { onClick(index) },
                    onLongClick = onLongClick?.let { l -> { l(index) } },
                    modifier = Modifier.width(itemWidth),
                    reorder = reorder?.let { SlotReorder(it, index) },
                ) { cell(index, corners) }
            }
            repeat(emptyAfter) { Spacer(Modifier.width(itemWidth)) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlot(
    iconKey: String,
    label: String,
    corners: CardCorners,
    height: Dp,
    actions: ResultActions,
    iconEpoch: Int,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier,
    reorder: SlotReorder? = null,
    content: @Composable () -> Unit,
) {
    val icon by rememberRenderedIcon(iconKey, actions, iconEpoch)
    val cardColor = cardFill(icon).fill
    val haptics = LocalHapticFeedback.current
    val shape = remember(corners) { corners.toShape() }
    if (reorder != null) {
        // Taps, long-presses and drags are handled by the row (see [reorderContainer]); the slot lifts and moves.
        ReorderSlot(
            state = reorder.dock.state,
            key = reorder.dock.keyOf(reorder.index),
            index = reorder.dock.indexOf(reorder.index),
            shape = shape,
            label = label,
            modifier = modifier
                .height(height)
                .clip(shape)
                .then(if (cardColor != null) Modifier.background(cardColor) else Modifier),
            moveActions = reorder.dock.moveActions(reorder.index),
        ) { content() }
        return
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(shape)
            .then(if (cardColor != null) Modifier.background(cardColor) else Modifier)
            .semantics { contentDescription = label }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick?.let { long ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        long()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

private class SlotReorder(val dock: DockReorder, val index: Int)

/**
 * The search apps bar: while the search pill has text it takes the favorites dock's place, same
 * layer (unblurred) and same layout, with the default search app first. Tapping an app runs the
 * current query there. More apps than fit scroll horizontally.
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
    // Like the dock: the first app is in the thumb's corner, so a right-handed row is drawn reversed.
    val leftHanded = LocalHandedness.current == Handedness.Left
    val drawn = remember(apps, leftHanded) { HandOrder.arrange(apps, leftHanded) }
    IconDockRow(
        count = drawn.size,
        coloredCards = coloredCards,
        iconSize = iconSize,
        iconKey = { drawn[it].iconKey() },
        label = { "Search in ${drawn[it].label}" },
        onClick = { onPick(drawn[it]) },
        onLongClick = onLongPress?.let { l -> { i: Int -> l(drawn[i]) } },
        actions = actions,
        iconEpoch = iconEpoch,
        modifier = modifier,
        scrollWhenOverflow = true,
        capacity = capacity,
        startAtEnd = !leftHanded,
    ) { index, _ ->
        val icon by rememberRenderedIcon(drawn[index].iconKey(), actions, iconEpoch)
        if (icon != null) {
            Image(
                bitmap = icon!!.image,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
