package com.psyberition.arcessa.ui
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.zIndex
import com.psyberition.arcessa.data.DockRows
import com.psyberition.arcessa.data.DockScroll
import com.psyberition.arcessa.data.SearchApp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.data.GridPlacement
import com.psyberition.arcessa.data.HandOrder
import com.psyberition.arcessa.data.HomeGrid
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.psyberition.arcessa.data.ScreenSpec

/**
 * The launcher's shared grid. Every screen renders through it, by its [ScreenSpec] (see
 * [com.psyberition.arcessa.data.ScreenSpecs]):
 * - [GridPlacement.Packed] screens (history and the History home, search results, the app drawer,
 *   hidden apps and settings) use [SharedGrid] below;
 * - [GridPlacement.Free] screens (the Grid home) use [SharedSlotGrid], a fixed columns x rows grid of
 *   slots where every item keeps its slot and slots may be empty.
 * Both place items only through [HandOrder] (bottom row first, from the thumb corner).
 *
 * Packed placement: a scrolling grid that fills from the bottom row up, starting in the thumb's corner (the
 * rule lives in [HandOrder]). Right-handed, in order the layout is:
 * ```
 * 4 3
 * 2 1
 * ```
 * and left-handed it is its mirror image:
 * ```
 * 3 4
 * 1 2
 * ```
 * Item 1 sits in the bottom corner nearest the thumb, item 2 beside it, item 3 above item 1, and so
 * on upward. With two columns a trailing odd item takes the whole top row; with three or more a
 * partly filled top row keeps each card in its column, so a lone last card sits above
 * item 1, in the thumb's column.
 *
 * Implemented as a reversed [LazyColumn] of rows (first row anchored at the bottom, initial scroll
 * at the bottom). Each row is two equal-width cells; every card has the same fixed height
 * (see [cardHeight]), so rows are always even.
 *
 * Items for which [fullSpan] is true take a whole row (headers). They end the row being filled, so
 * a lone item before one sits in the thumb's column.
 *
 * [columns] is the grid size (Settings > Grid size). One column puts every card on its own
 * full-width row; two is the classic grid above; three or more tile the single-column look: each
 * row holds [columns] equal cells filled by the same [HandOrder] rule, with every card's icon on the
 * thumb's side, as in one column. See [gridRows].
 *
 * [itemContent] gets whether the item is in the right column, so cards can mirror: the outer-icon
 * rule is that left-column cards put the icon on the left and right-column cards on the right,
 * whichever hand is the thumb's.
 * It also gets the [CardCorners] of its card, worked out from its neighbours (see [gridCorners]):
 * only the outer corners of a block of cards are large. Headers split the cards into blocks.
 * It should fill the width it is given and set its own fixed height.
 */
@Composable
fun <T : Any> SharedGrid(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    state: LazyListState = rememberLazyListState(),
    fullSpan: (T) -> Boolean = { false },
    columns: Int = 2,
    userScrollEnabled: Boolean = true,
    animateRows: Boolean = false,
    arriveOnOpen: Boolean = false,
    itemContent: @Composable (item: T, iconOnRight: Boolean, corners: CardCorners) -> Unit,
) {
    val rows = remember(items, fullSpan, columns) { gridRows(items, fullSpan, columns) }
    // Full-width cards (single column, lone cards) follow the handedness; paired cards keep the
    // outer-icon rule.
    val fullWidthIconOnRight = LocalHandedness.current.fullWidthIconOnRight
    val leftHanded = LocalHandedness.current == Handedness.Left
    val motionOn = animationsEnabled
    // Rows composed right after the page opens arrive with a short stagger; ones scrolled into view later don't.
    var opening by remember { mutableStateOf(arriveOnOpen) }
    LaunchedEffect(arriveOnOpen) {
        if (arriveOnOpen) {
            delay(Motion.ENTER_WINDOW_MILLIS)
            opening = false
        }
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        userScrollEnabled = userScrollEnabled,
        reverseLayout = true,
        contentPadding = PaddingValues(
            start = CardHorizontalMargin,
            end = CardHorizontalMargin,
            top = contentPadding.calculateTopPadding(),
            bottom = contentPadding.calculateBottomPadding(),
        ),
        // The default for a reversed list, with spacing: a short list (search results) hugs the
        // search pill instead of sitting at the top of the screen.
        verticalArrangement = Arrangement.spacedBy(CardSpacing, Alignment.Bottom),
    ) {
        items(
            count = rows.size,
            key = { rows[it].key(key) },
            contentType = { rows[it].type },
        ) { index ->
            // Corners follow the neighbours, so they change as soon as the rows do (search, history).
            val corners = gridCorners(rows, index)
            // Position changes (search, history) glide with minimal movement instead of jumping.
            val rowModifier = (
                if (animateRows && motionOn) {
                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = Motion.Place)
                } else Modifier
                ).arrive(index, play = remember { opening })
            when (val row = rows[index]) {
                is GridRow.Full<T> -> Box(rowModifier.fillMaxWidth()) { itemContent(row.item, false, CardCorners.All) }
                is GridRow.Single<T> -> Box(rowModifier.fillMaxWidth()) { itemContent(row.item, fullWidthIconOnRight, corners.right) }
                is GridRow.Pair<T> -> Row(
                    modifier = rowModifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                ) {
                    for (cell in pairCells(row, corners, leftHanded)) {
                        Box(Modifier.weight(1f)) {
                            cell?.let { itemContent(it.item, it.iconOnRight, it.corners) }
                        }
                    }
                }
                is GridRow.Tiles<T> -> Row(
                    modifier = rowModifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CardSpacing),
                ) {
                    for (cell in tileCells(row, tileCorners(rows, index), columns, leftHanded)) {
                        Box(Modifier.weight(1f)) {
                            cell?.let { itemContent(it.item, it.iconOnRight, it.corners) }
                        }
                    }
                }
            }
        }
    }
}

/** A row of the list: one full-width item, or a right item with an optional left neighbour. */
@Immutable
internal sealed interface GridRow<out T> {
    val type: String
    fun key(itemKey: (T) -> Any): Any

    data class Full<T>(val item: T) : GridRow<T> {
        override val type get() = "full"
        override fun key(itemKey: (T) -> Any): Any = itemKey(item)
    }

    /** The only card of its row, full width (one column, or a lone card in two-column mode). */
    data class Single<T>(val item: T) : GridRow<T> {
        override val type get() = "single"
        override fun key(itemKey: (T) -> Any): Any = itemKey(item)
    }

    /** Two cards of one row in logical order: [first] is the one nearer the thumb, [second] its neighbour. */
    data class Pair<T>(val first: T, val second: T?) : GridRow<T> {
        override val type get() = "pair"
        override fun key(itemKey: (T) -> Any): Any = itemKey(first)
    }

    /**
     * Up to a grid's column count of cards of one row (three or more columns), in logical order:
     * the first is in the thumb's column. A partly filled row keeps each card in its column.
     */
    data class Tiles<T>(val items: List<T>) : GridRow<T> {
        override val type get() = "tiles"
        override fun key(itemKey: (T) -> Any): Any = itemKey(items.first())
    }
}

/** One drawn card of a pair row: the item, its corners and whether its icon is on the right edge. */
@Immutable
internal data class PairCell<T>(val item: T, val corners: CardCorners, val iconOnRight: Boolean)

/**
 * The two columns of a pair row as drawn, left column first. The order comes from [HandOrder]:
 * the first item is in the thumb's column (right for right-handed, left for left-handed). Corners
 * come from [gridCorners] for a right-handed layout and are mirrored for a left-handed one; icons
 * stay on the outer edges. A column is null when the row has no card for it.
 */
internal fun <T : Any> pairCells(row: GridRow.Pair<T>, corners: RowCorners, leftHanded: Boolean): List<PairCell<T>?> {
    fun side(c: CardCorners) = if (leftHanded) c.mirrored() else c
    val first = PairCell(row.first, side(corners.right), iconOnRight = !leftHanded)
    val second = row.second?.let { PairCell(it, side(corners.left ?: CardCorners.All), iconOnRight = leftHanded) }
    return HandOrder.arrange(listOf(first, second), leftHanded)
}

/**
 * The [columns] cells of a tile row as drawn, left column first, null where the row has no card.
 * Each card goes where [HandOrder] puts it in a one-row grid, so the first is in the thumb's column
 * and a partly filled row keeps its cards on the thumb's side. [corners] are in logical order for a
 * right-handed layout (see [tileCorners]) and are mirrored for a left-handed one. Like a
 * single-column card, every icon is on the thumb's side.
 */
internal fun <T : Any> tileCells(
    row: GridRow.Tiles<T>,
    corners: List<CardCorners>,
    columns: Int,
    leftHanded: Boolean,
): List<PairCell<T>?> {
    val cols = columns.coerceAtLeast(row.items.size).coerceAtLeast(1)
    val cells = arrayOfNulls<PairCell<T>>(cols)
    row.items.forEachIndexed { i, item ->
        val c = corners.getOrElse(i) { CardCorners.All }
        val column = HandOrder.slotOf(i, cols, cols, leftHanded)
        cells[column] = PairCell(item, if (leftHanded) c.mirrored() else c, iconOnRight = !leftHanded)
    }
    return cells.toList()
}

/**
 * The one row-chunking helper for the card grids, shared by every list that uses [SharedGrid]
 * (history, search results, the app drawer and settings), and usable for a top-down list too.
 *
 * Items fill rows of [columns] in order: with two, items 1 and 2 share a row (1 in the thumb's
 * column, 2 beside it), 3 and 4 the next, and so on; with three or more each row is a
 * [GridRow.Tiles]. A row left partly filled (the leftover last items, which are the top row of a
 * bottom-up list and the last row of a top-down one, or the cards just before a full-width item
 * ([fullSpan], e.g. a section header)) is drawn differently by grid size. With two columns a lone
 * card takes the whole row (a [GridRow.Single]), as it always has. With three or more columns each
 * card keeps its column: a lone card stays in the thumb's column instead of stretching across the row.
 *
 * With one column every card gets its own full-width row ([GridRow.Single]); full-width items stay as they are.
 */
internal fun <T : Any> gridRows(
    items: List<T>,
    fullSpan: (T) -> Boolean = { false },
    columns: Int = 2,
): List<GridRow<T>> {
    val cols = columns.coerceAtLeast(1)
    val rows = ArrayList<GridRow<T>>(items.size / cols + 2)
    val pending = ArrayList<T>(cols)
    fun flush() {
        if (pending.isEmpty()) return
        rows += when {
            cols == 2 && pending.size == 1 -> GridRow.Single(pending[0])
            cols == 2 -> GridRow.Pair(pending[0], pending[1])
            else -> GridRow.Tiles(pending.toList())
        }
        pending.clear()
    }
    for (item in items) {
        when {
            fullSpan(item) -> {
                flush()
                rows += GridRow.Full(item)
            }
            cols == 1 -> rows += GridRow.Single(item)
            else -> {
                pending += item
                if (pending.size == cols) flush()
            }
        }
    }
    flush()
    return rows
}

/**
 * The rows as they appear on screen from top to bottom, for either fill direction: a bottom-up
 * list shows the last row of [gridRows] at the top, a top-down list shows the rows in order.
 */
internal fun <T : Any> visualRowsTopToBottom(rows: List<GridRow<T>>, bottomUp: Boolean): List<GridRow<T>> =
    if (bottomUp) rows.asReversed() else rows

/**
 * Placement for icon grids (the dock, the search apps bar): one row, or rows stacked upwards.
 */
/**
 * The shared grid's icon row: the favorites dock (one row, and each row of a dock with several
 * rows) and the search apps bar. [icon] draws the picture inside the
 * item. When [scrollWhenOverflow] is set and more than [capacity] items are given, the row scrolls
 * horizontally with items spaced as if exactly [capacity] of them fitted.
 *
 * [slots] (the dock's grid size; null = Auto) makes the row exactly that many positions wide: the
 * items, already in drawing order, fill it from the thumb's end by [HandOrder] and the empty
 * positions are on the far side; more items than [slots] scroll. [labels] puts each name under its icon.
 */
@Composable
internal fun SharedIconRow(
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
 * Free placement on the shared grid: lays its children out as the slots of a fixed grid [columns] wide,
 * child i in the cell of slot i ([HomeGrid.cellOf], which goes through [HandOrder]: the bottom row
 * first, from the thumb corner). Rows count up from the bottom; every child is measured at the cell's
 * size, [sideMargin] in from each side. Empty slots are children too (see [EmptySlot]).
 */
@Composable
internal fun SharedSlotGrid(
    columns: Int,
    cellHeight: Dp,
    sideMargin: Dp,
    leftHanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val side = sideMargin.roundToPx()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val cellW = ((width - side * 2) / columns.coerceAtLeast(1)).coerceAtLeast(0)
        val cellH = cellHeight.roundToPx()
        val placeables = measurables.map { it.measure(Constraints.fixed(cellW, cellH)) }
        layout(width, height) {
            placeables.forEachIndexed { i, p ->
                val cell = HomeGrid.cellOf(i, columns, leftHanded)
                p.place(side + cell.column * cellW, height - (cell.row + 1) * cellH)
            }
        }
    }
}

/**
 * An empty slot of a free grid: nothing at rest; while something is dragged ([showing]) a faint outline,
 * and a bright one with a light fill where it will land ([target]). It reports its place, so a drag can
 * aim at it.
 */
@Composable
internal fun <K : Any> EmptySlot(state: ReorderState<K>, index: Int, showing: Boolean, target: Boolean) {
    val level by animateFloatAsState(
        when {
            target -> 1f
            showing -> 0.35f
            else -> 0f
        },
        label = "emptySlot",
    )
    val shape = RoundedCornerShape(CardInnerCornerRadius * 2)
    Box(
        Modifier
            .onPlaced { state.reportSlot(index, it) }
            .fillMaxSize()
            .padding(6.dp)
            .graphicsLayer { alpha = level }
            .then(if (target) Modifier.background(Color.White.copy(alpha = 0.16f), shape) else Modifier)
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), shape),
    )
}
