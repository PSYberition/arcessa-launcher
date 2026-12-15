package com.psyberition.arcessa.ui

import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.Dp

/**
 * Which corners of a card are large. Cards that touch form one block, so only the block's outer
 * corners are large; a corner where the card has a neighbour on either side of it is small.
 */
@Immutable
data class CardCorners(
    val topLeft: Boolean,
    val topRight: Boolean,
    val bottomLeft: Boolean,
    val bottomRight: Boolean,
) {
    /** The same card in a left-right mirrored layout. */
    fun mirrored() = CardCorners(topLeft = topRight, topRight = topLeft, bottomLeft = bottomRight, bottomRight = bottomLeft)

    companion object {
        /** A card with no neighbours: every corner is large. */
        val All = CardCorners(true, true, true, true)
    }
}

/**
 * The corners of a card from whether it has a neighbouring card [above], [below], to its [left] or to
 * its [right]. A corner is large only when there is nothing on either of its two sides.
 */
fun cardCorners(above: Boolean, below: Boolean, left: Boolean, right: Boolean) = CardCorners(
    topLeft = !above && !left,
    topRight = !above && !right,
    bottomLeft = !below && !left,
    bottomRight = !below && !right,
)

/** The corners of item [index] of [count] in a single row of touching cards (the favorites dock). */
fun rowCorners(index: Int, count: Int) =
    cardCorners(above = false, below = false, left = index > 0, right = index < count - 1)

/** The corners of the two cards of one grid row; [left] is null when the row has no left card. */
@Immutable
data class RowCorners(val left: CardCorners?, val right: CardCorners)

/**
 * Whether [row] has a card in logical column [column] (0 = the thumb's column). Headers are not
 * cards and a missing row is nothing.
 */
private fun <T> occupied(row: GridRow<T>?, column: Int): Boolean = when (row) {
    is GridRow.Single<T> -> true
    is GridRow.Pair<T> -> column == 0 || (column == 1 && row.second != null)
    is GridRow.Tiles<T> -> column < row.items.size
    else -> false
}

/**
 * The corners of the cards of row [index] of a bottom-up grid (row 0 is the bottom row, higher rows
 * are further up). Full-width rows (headers) are not cards, so they count as no neighbour and each
 * run of cards between headers is its own block.
 */
internal fun <T> gridCorners(rows: List<GridRow<T>>, index: Int): RowCorners {
    val row = rows[index]
    val above = rows.getOrNull(index + 1)
    val below = rows.getOrNull(index - 1)
    if (row is GridRow.Single<T>) {
        // A column of touching cards: only the block's top and bottom corners are large.
        return RowCorners(null, cardCorners(occupied(above, 0), occupied(below, 0), left = false, right = false))
    }
    if (row !is GridRow.Pair<T>) return RowCorners(null, CardCorners.All)
    val hasLeft = row.second != null
    return RowCorners(
        left = if (hasLeft) {
            cardCorners(occupied(above, 1), occupied(below, 1), left = false, right = true)
        } else {
            null
        },
        right = cardCorners(occupied(above, 0), occupied(below, 0), left = hasLeft, right = false),
    )
}

/**
 * The corners of each card of tile row [index] (three or more columns), in logical order, for a
 * right-handed layout: card 0 is in the right (thumb) column, card 1 to its left, and so on.
 */
internal fun <T> tileCorners(rows: List<GridRow<T>>, index: Int): List<CardCorners> {
    val row = rows[index] as? GridRow.Tiles<T> ?: return emptyList()
    val above = rows.getOrNull(index + 1)
    val below = rows.getOrNull(index - 1)
    return row.items.indices.map { i ->
        cardCorners(occupied(above, i), occupied(below, i), left = i < row.items.lastIndex, right = i > 0)
    }
}

/** The rounded shape for these corners: [large] where flagged, [small] elsewhere. Left and right stay put in right-to-left layouts. */
fun CardCorners.toShape(large: Dp = CardCornerRadius, small: Dp = CardInnerCornerRadius): Shape =
    toCornerShape(CornerSize(large), CornerSize(small))

private fun CardCorners.toCornerShape(large: CornerSize, small: CornerSize): Shape = AbsoluteRoundedCornerShape(
    topLeft = if (topLeft) large else small,
    topRight = if (topRight) large else small,
    bottomRight = if (bottomRight) large else small,
    bottomLeft = if (bottomLeft) large else small,
)

/** The pill or round button next to the search pill, as one grouped block (see [searchBarCorners]). */
enum class SearchBarPart { Pill, Button }

/**
 * The corners of the search pill and its round button, treated as one block like neighbouring grid
 * cards: the outer corners use the cards' outer radius ([CardCornerRadius], 20dp) and the two
 * corners facing each other are small ([CardInnerCornerRadius]), in both the normal and the
 * Compact search bar modes.
 */
fun searchBarCorners(part: SearchBarPart, leftHanded: Boolean = false) =
    cardCorners(above = false, below = false, left = part == SearchBarPart.Button, right = part == SearchBarPart.Pill)
        .let { if (leftHanded) it.mirrored() else it }

/** The shape of the search pill or its round button, with [searchBarCorners] applied. */
fun searchBarShape(part: SearchBarPart, leftHanded: Boolean = false): Shape =
    searchBarCorners(part, leftHanded).toShape()
