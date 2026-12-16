package com.psyberition.arcessa.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.focus.onFocusChanged
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.HandOrder

private val SearchBarHorizontalPadding = 18.dp
private val RoundButtonIconSize = 24.dp

/**
 * Pill-shaped search field for the bottom of the home screen. Dark translucent pill sitting over
 * the bottom edge frost of the app grid. White text and hint with a subtle shadow. No icon: the
 * placeholder text is enough.
 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String = "Search apps",
    onFocusChange: ((Boolean) -> Unit)? = null,
) {
    val leftHanded = LocalHandedness.current == Handedness.Left
    val shape = remember(leftHanded) { searchBarShape(SearchBarPart.Pill, leftHanded) }
    val surface = LocalSurface.current
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = surface.content,
        shadow = surface.contentShadow,
    )
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .height(LocalSearchBarHeight.current)
            .then(if (onFocusChange != null) Modifier.onFocusChanged { onFocusChange(it.isFocused) } else Modifier),
        singleLine = true,
        textStyle = textStyle,
        cursorBrush = SolidColor(surface.content),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .surfaceFill(surface, shape)
                    .padding(horizontal = SearchBarHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = hint,
                            style = textStyle.copy(color = surface.contentMuted),
                        )
                    }
                    innerTextField()
                }
            }
        },
    )
}

/** Round button beside the search pill: same height and tint as the pill. Optionally also long-pressable. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoundButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    /** Red, as the place to drop an item to remove it while a drag is on (#99); [over] while it is above it. */
    danger: Boolean = false,
    over: Boolean = false,
    icon: @Composable () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val leftHanded = LocalHandedness.current == Handedness.Left
    val shape = remember(leftHanded) { searchBarShape(SearchBarPart.Button, leftHanded) }
    val surface = LocalSurface.current
    Box(
        modifier = modifier
            .size(LocalSearchBarHeight.current)
            .clip(shape)
            .then(if (danger) Modifier.background(if (over) RemoveRedOver else RemoveRed) else Modifier.surfaceFill(surface, shape))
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
        Box(
            Modifier.size(RoundButtonIconSize).semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

private val RemoveRed = Color(0xFFB3261E)
private val RemoveRedOver = Color(0xFFDC362E)

/** A drawable glyph for the round button, tinted with the surface's text colour. */
@Composable
fun RoundButtonGlyph(iconRes: Int) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = null,
        colorFilter = ColorFilter.tint(LocalSurface.current.content),
        modifier = Modifier.fillMaxSize(),
    )
}

/** The search bar's parts drawn left to right: the round button is item 1, so it takes the thumb's corner. */
fun searchBarOrder(leftHanded: Boolean): List<SearchBarPart> =
    HandOrder.arrange(listOf(SearchBarPart.Button, SearchBarPart.Pill), leftHanded)

/** The glyph currently shown in the round button. */
enum class RoundButtonIcon { Idle, Search, Remove }

/**
 * The bottom bar shared by the pages: search pill plus a round button. While the pill has text the
 * button shows a magnifier: tap runs [onSearch] (same as the keyboard's Search key); it has no
 * long-press action. With an empty pill it shows [idleIcon] and uses [onButton] / [onButtonLongClick].
 * The button sits on the thumb's side (right when right-handed, left when left-handed, see [HandOrder]).
 * [onFocusChange] reports whether the pill has the keyboard focus.
 */
@Composable
fun BottomBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    hint: String,
    buttonDescription: String,
    onButton: () -> Unit,
    modifier: Modifier = Modifier,
    onButtonLongClick: (() -> Unit)? = null,
    idleIcon: @Composable () -> Unit,
    searchDescription: String = "Search",
    onFocusChange: ((Boolean) -> Unit)? = null,
    /**
     * While an item is dragged (#99) the button is the remove target: red with a trash can, brighter while the
     * item is over it ([removeOver]). It goes back to normal when the drag ends.
     */
    removeTarget: Boolean = false,
    removeOver: Boolean = false,
    /** Where the button is, for the drag to tell when it is over it. */
    onButtonPlaced: ((LayoutCoordinates) -> Unit)? = null,
    /**
     * An extra round button on the thumb's side of the button (#112), drawn like it: same height and
     * shape. It keeps the bar's order: thumb corner first, so it takes the outer thumb corner.
     */
    extraButton: (@Composable () -> Unit)? = null,
) {
    // Whitespace alone does not count as typing: the magnifier would have nothing to search.
    val typing = query.isNotBlank()
    val leftHanded = LocalHandedness.current == Handedness.Left
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val pill = @Composable {
            SearchBar(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = onSearch,
                hint = hint,
                modifier = Modifier.weight(1f),
                onFocusChange = onFocusChange,
            )
        }
        val gap = @Composable {
            // Same gap as between grid cards, so the pill and button read as one grouped block.
            Spacer(Modifier.width(CardSpacing))
        }
        val button = @Composable {
        RoundButton(
            description = when {
                removeTarget -> "Drop here to remove"
                typing -> searchDescription
                else -> buttonDescription
            },
            onClick = if (typing) onSearch else onButton,
            onLongClick = if (typing) null else onButtonLongClick,
            modifier = onButtonPlaced?.let { Modifier.onGloballyPositioned(it) } ?: Modifier,
            danger = removeTarget,
            over = removeTarget && removeOver,
            icon = {
                Crossfade(
                    targetState = when {
                        removeTarget -> RoundButtonIcon.Remove
                        typing -> RoundButtonIcon.Search
                        else -> RoundButtonIcon.Idle
                    },
                    animationSpec = tween(160),
                    label = "roundButtonIcon",
                ) { shown ->
                    when (shown) {
                        RoundButtonIcon.Search -> RoundButtonGlyph(R.drawable.ic_search)
                        RoundButtonIcon.Remove -> Image(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.fillMaxSize(),
                        )
                        RoundButtonIcon.Idle -> idleIcon()
                    }
                }
            },
        )
        }
        // The button is the first item: it takes the thumb's corner, the pill fills the rest.
        val order: List<@Composable () -> Unit> =
            if (extraButton == null) searchBarOrder(leftHanded).map { if (it == SearchBarPart.Pill) pill else button }
            else HandOrder.arrange(listOf(extraButton, button, pill), leftHanded)
        order.forEachIndexed { slot, part ->
            if (slot > 0) gap()
            part()
        }
    }
}
