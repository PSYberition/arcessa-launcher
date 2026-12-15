package com.psyberition.arcessa.ui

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
import com.psyberition.arcessa.data.HandOrder

/**
 * The launcher's shared list layout, used for history, search results, the apps and the settings: a
 * scrolling two-column grid that fills from the bottom row up, starting in the thumb's corner (the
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
 * on upward. A trailing odd item takes the whole top row.
 *
 * Implemented as a reversed [LazyColumn] of rows (first row anchored at the bottom, initial scroll
 * at the bottom). Each row is two equal-width cells; every card has the same fixed height
 * (see [cardHeight]), so rows are always even.
 *
 * Items for which [fullSpan] is true take a whole row (headers). They end the row being filled, so
 * a lone item before one sits in the thumb's column.
 *
 * A card left alone in its row (the top row of this bottom-up list, or a card just before a header)
 * always takes the whole row; see [gridRows]. [singleColumn] puts every card on its own full-width row.
 *
 * [itemContent] gets whether the item is in the right column, so cards can mirror: the outer-icon
 * rule is that left-column cards put the icon on the left and right-column cards on the right,
 * whichever hand is the thumb's.
 * It also gets the [CardCorners] of its card, worked out from its neighbours (see [gridCorners]):
 * only the outer corners of a block of cards are large. Headers split the cards into blocks.
 * It should fill the width it is given and set its own fixed height.
 */
@Composable
fun <T : Any> BottomUpGrid(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    state: LazyListState = rememberLazyListState(),
    fullSpan: (T) -> Boolean = { false },
    singleColumn: Boolean = false,
    userScrollEnabled: Boolean = true,
    animateRows: Boolean = false,
    arriveOnOpen: Boolean = false,
    itemContent: @Composable (item: T, iconOnRight: Boolean, corners: CardCorners) -> Unit,
) {
    val rows = remember(items, fullSpan, singleColumn) { gridRows(items, fullSpan, singleColumn) }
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

    /** The only card of its row, full width (single column mode, or a lone card in two-column mode). */
    data class Single<T>(val item: T) : GridRow<T> {
        override val type get() = "single"
        override fun key(itemKey: (T) -> Any): Any = itemKey(item)
    }

    /** Two cards of one row in logical order: [first] is the one nearer the thumb, [second] its neighbour. */
    data class Pair<T>(val first: T, val second: T?) : GridRow<T> {
        override val type get() = "pair"
        override fun key(itemKey: (T) -> Any): Any = itemKey(first)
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
 * The one row-chunking helper for the card grids, shared by every list that uses [BottomUpGrid]
 * (history, search results, the app drawer and settings), and usable for a top-down list too.
 *
 * Items are paired in order: items 1 and 2 share a row (1 in the thumb's column, 2 beside it), 3 and 4 the next, and so
 * on. A card left alone in its row takes the whole row (a [GridRow.Single]): the leftover last item,
 * which is the top row of a bottom-up list and the last row of a top-down one, and a card just
 * before a full-width item ([fullSpan], e.g. a section header).
 *
 * With [singleColumn] every card gets its own full-width row; full-width items stay as they are.
 */
internal fun <T : Any> gridRows(
    items: List<T>,
    fullSpan: (T) -> Boolean = { false },
    singleColumn: Boolean = false,
): List<GridRow<T>> {
    val rows = ArrayList<GridRow<T>>(items.size / 2 + 2)
    var pending: T? = null
    for (item in items) {
        if (fullSpan(item)) {
            pending?.let { rows += GridRow.Single(it) }
            pending = null
            rows += GridRow.Full(item)
        } else if (singleColumn) {
            rows += GridRow.Single(item)
        } else {
            val first = pending
            if (first == null) {
                pending = item
            } else {
                rows += GridRow.Pair(first, item)
                pending = null
            }
        }
    }
    pending?.let { rows += GridRow.Single(it) }
    return rows
}

/**
 * The rows as they appear on screen from top to bottom, for either fill direction: a bottom-up
 * list shows the last row of [gridRows] at the top, a top-down list shows the rows in order.
 */
internal fun <T : Any> visualRowsTopToBottom(rows: List<GridRow<T>>, bottomUp: Boolean): List<GridRow<T>> =
    if (bottomUp) rows.asReversed() else rows
