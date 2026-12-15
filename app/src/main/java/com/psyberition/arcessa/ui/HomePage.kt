package com.psyberition.arcessa.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R
import com.psyberition.arcessa.data.HomeGrid
import com.psyberition.arcessa.data.HomeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/*
 * The home page modes (Settings > Home mode). [HomePageHost] decides what the area above the dock
 * shows while nothing is typed; typing always shows the search results instead. Free arrange is a
 * snapping grid the user fills by dragging things in from search (or with Add to Home in a menu).
 * Slot 0 is in the bottom corner on the thumb's side and the grid fills away from the thumb, then
 * upwards (see [HomeGrid]). Dragging reuses the reorder system in Reorder.kt. Minimal shows nothing
 * above the dock until the history is asked for (see [MinimalHomePage]).
 */

/** Height of the band at the top of the home page that appears while dragging: remove, or cancel a drop. */
private val DropBandHeight = 56.dp

/** Side margins of the home grid, the same as the search bar's. */
private val HomeSideMargin = SearchBarSideMargin

/** How long the Undo offer after a removal stays up. */
private const val UNDO_MILLIS = 5_000L

/**
 * Hands a long-pressed search result over to the home page while it is dragged. The result's card
 * calls [start], [move] and [end] with window coordinates; the home page attaches its reorder state
 * and shows where the item will land. [keyOf] gives the key an item is stored under on the home page.
 */
@Stable
class HomeDragSource(
    private val keyOf: (HomeItem) -> String,
    private val canStart: (HomeItem) -> Boolean,
) {
    /** The item being dragged in, or null. While set, the home page is shown instead of the results. */
    var item by mutableStateOf<HomeItem?>(null)
        private set

    /** Called after an item was dropped on the home page. */
    var onDropped: (HomeItem) -> Unit = {}

    /** The non-drag way in (the screen reader's Add to Home action on a result). */
    var onAdd: (HomeItem) -> Unit = {}

    fun addDirectly(item: HomeItem): Boolean {
        onAdd(item)
        return true
    }

    private var target: ReorderState<String>? = null
    private var lastPoint = Offset.Zero

    /** The key of [item] on the home page. */
    fun key(item: HomeItem): String = keyOf(item)

    internal fun attach(state: ReorderState<String>) {
        target = state
        item?.let { state.beginExternal(keyOf(it), lastPoint) }
    }

    internal fun detach(state: ReorderState<String>) {
        if (target === state) target = null
    }

    /** Starts dragging [item] with the finger at [windowPoint]. False when it can't go on the home page. */
    fun start(item: HomeItem, windowPoint: Offset): Boolean {
        if (this.item != null || !canStart(item)) return false
        this.item = item
        lastPoint = windowPoint
        target?.beginExternal(keyOf(item), windowPoint)
        return true
    }

    fun move(windowPoint: Offset) {
        if (item == null) return
        lastPoint = windowPoint
        target?.moveExternal(windowPoint)
    }

    /** Lets go: the item lands where it was shown, unless [cancel] or it was over the cancel band. */
    fun end(cancel: Boolean) {
        val dragged = item ?: return
        val state = target
        val landed = state != null && !cancel && state.isExternalDrag && !state.isDraggingOutside
        state?.endExternal(cancel)
        item = null
        if (landed) onDropped(dragged)
    }
}

private class CoordsHolder {
    var coords: LayoutCoordinates? = null
}

/**
 * The gesture of a search result while the free-arranged home page is on: tap opens it, press and
 * hold without moving opens its menu (when the finger lifts, like the dock), and press, hold and
 * move drags it onto the home page through [source]. Before the hold time a slide is left to the
 * list, so the results still scroll. The press ripple and scale come from [interactionSource].
 */
internal fun Modifier.dragToHomeSource(
    item: HomeItem,
    source: HomeDragSource,
    interactionSource: MutableInteractionSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val holder = remember { CoordsHolder() }
    val currentItem by rememberUpdatedState(item)
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    this
        .onGloballyPositioned { holder.coords = it }
        .pointerInput(source) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val start = down.position
                val slop = viewConfiguration.touchSlop
                val press = PressInteraction.Press(start)
                interactionSource.tryEmit(press)
                var pressOpen = true
                var dragging = false
                fun endPress(cancel: Boolean) {
                    if (!pressOpen) return
                    pressOpen = false
                    interactionSource.tryEmit(if (cancel) PressInteraction.Cancel(press) else PressInteraction.Release(press))
                }
                try {
                    // Until the hold time: a lift is a tap; sliding away belongs to the list's scrolling.
                    val tapped = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var result: Boolean? = null
                        while (result == null) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                            result = when {
                                change == null || change.isConsumed -> false
                                !change.pressed -> true.also { change.consume() }
                                (change.position - start).getDistance() > slop -> false
                                else -> null
                            }
                        }
                        result
                    }
                    when (tapped) {
                        true -> { endPress(cancel = false); click(); return@awaitEachGesture }
                        false -> return@awaitEachGesture
                        null -> Unit
                    }
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    var moved = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            endPress(cancel = false)
                            if (dragging) {
                                dragging = false
                                source.end(cancel = false)
                            } else if (!moved) longClick()
                            break
                        }
                        if (!moved && (change.position - start).getDistance() > slop) {
                            moved = true
                            val coords = holder.coords?.takeIf { it.isAttached }
                            if (coords != null && source.start(currentItem, coords.localToWindow(change.position))) {
                                dragging = true
                                endPress(cancel = true)
                            }
                        }
                        if (dragging) {
                            holder.coords?.takeIf { it.isAttached }?.let { source.move(it.localToWindow(change.position)) }
                            change.consume()
                        }
                    }
                } finally {
                    endPress(cancel = true)
                    // A gesture cut short (the pointer was lost, the card went away) cancels the drop.
                    if (dragging) source.end(cancel = true)
                }
            }
        }
        .semantics {
            role = Role.Button
            onClick { click(); true }
            onLongClick { longClick(); true }
            customActions = listOf(CustomAccessibilityAction("Add to Home") { source.addDirectly(currentItem) })
        }
}

/** What the home page needs from the screen around it. */
@Stable
class HomePageActions(
    val onReorder: (List<String>) -> Unit,
    val onRemove: (key: String, label: String) -> Unit,
    val onLongClick: (HomeItem) -> Unit,
    val onCapacity: (Int) -> Unit,
    val onUndo: () -> Unit,
    val onDismissRemoval: (id: Long) -> Unit,
)

/**
 * The home page for [mode], drawn in the area above the dock (inside [contentPadding]). [history]
 * draws the classic history page (mode Off). New modes plug in here.
 */
@Composable
fun HomePageHost(
    mode: HomeMode,
    history: @Composable () -> Unit,
    freeArrange: @Composable () -> Unit,
    /** Minimal: given the history to show once it is asked for. */
    minimal: @Composable (history: @Composable () -> Unit) -> Unit,
) {
    when (mode) {
        HomeMode.Off -> history()
        HomeMode.FreeArrange -> freeArrange()
        HomeMode.Minimal -> minimal(history)
    }
}

/** The undo offer shown after something was taken off the home page. */
@Immutable
data class HomeUndo(val label: String, val id: Long)

/**
 * The free-arranged home page: [items] on a snapping grid sized for the screen, slot 0 in the
 * bottom corner on the thumb's side. Tap opens, press and hold opens the menu, press, hold and drag
 * moves (the others reflow live); dropping on the band at the top or off the page removes, with Undo.
 * While [dragSource] carries a search result, it is placed live under the finger.
 */
@Composable
fun FreeArrangeHome(
    items: List<HomeItem>,
    actions: ResultActions,
    homeActions: HomePageActions,
    dragSource: HomeDragSource,
    iconSize: Dp,
    iconEpoch: Int,
    leftHanded: Boolean,
    contentPadding: PaddingValues,
    undo: HomeUndo?,
    selectedKey: String?,
    modifier: Modifier = Modifier,
    /** The page's grid size (Settings > Grid size); null (Auto) fits as many columns as the screen allows. */
    fixedColumns: Int? = null,
    /** Name tags under the icons. */
    labels: Boolean = true,
) {
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.labelMedium
    val labelLines = if (labels) with(density) { (labelStyle.lineHeight * 2).toDp() } else 0.dp
    BoxWithConstraints(modifier.fillMaxSize()) {
        val top = contentPadding.calculateTopPadding()
        val bottom = contentPadding.calculateBottomPadding()
        // Sized without the keyboard, which only stays up for a moment once a drag from search begins:
        // the grid must not shrink (and push items off) while it closes.
        val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val gridHeight = (maxHeight - top - (bottom - imeBottom).coerceAtLeast(0.dp) - DropBandHeight).coerceAtLeast(0.dp)
        val columns = fixedColumns?.coerceAtLeast(1)
            ?: HomeGrid.columns(maxWidth.value, HomeGrid.minCellWidth(iconSize.value), HomeSideMargin.value)
        // A chosen column count shrinks the icons when the cells get too narrow for them.
        val tileIcon = HomeGrid.iconSize(iconSize.value, maxWidth.value, columns, HomeSideMargin.value).dp
        val cellHeight = tileIcon + labelLines + if (labels) 18.dp else 12.dp
        val rows = HomeGrid.rows(gridHeight.value, cellHeight.value)
        val capacity = rows * columns
        LaunchedEffect(capacity) { homeActions.onCapacity(capacity) }

        val shown = remember(items, capacity) { items.take(capacity) }
        val byKey = remember(shown) { shown.associateBy { dragSource.key(it) } }
        val keys = remember(byKey) { byKey.keys.toList() }
        val incoming = dragSource.item
        val incomingKey = incoming?.let(dragSource::key)
        fun itemFor(key: String): HomeItem? = byKey[key] ?: incoming?.takeIf { key == incomingKey }

        val state = rememberReorderState(
            keys = keys,
            enabled = true,
            onReorder = homeActions.onReorder,
            onClick = { key -> byKey[key]?.let(actions.onClick) },
            onLongClick = { key -> byKey[key]?.let(homeActions.onLongClick) },
        )
        val bandPx = with(density) { DropBandHeight.toPx() }
        val sidePx = with(density) { 24.dp.toPx() }
        val belowPx = with(density) { 40.dp.toPx() }
        state.allowSingle = true
        state.onDropOutside = { key -> homeActions.onRemove(key, byKey[key]?.label.orEmpty()) }
        // Over the band at the top, or clearly off the page (past the sides, down on the dock): outside.
        state.outsideTest = { p, size -> p.y < bandPx || p.x < -sidePx || p.x > size.width + sidePx || p.y > size.height + belowPx }
        DisposableEffect(state, dragSource) {
            dragSource.attach(state)
            onDispose { dragSource.detach(state) }
        }

        val dragging = state.liftedKey != null
        val external = state.isExternalDrag
        val shape = remember { RoundedCornerShape(18.dp) }

        Box(Modifier.fillMaxSize().padding(top = top, bottom = bottom)) {
            // A quiet outline of the page while something is dragged in from search: drop it here.
            if (external) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(start = HomeSideMargin / 2, end = HomeSideMargin / 2, top = DropBandHeight + 4.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
                )
            }
            HomeGridLayout(
                columns = columns,
                cellHeight = cellHeight,
                leftHanded = leftHanded,
                modifier = Modifier
                    .fillMaxSize()
                    .reorderContainer(state),
            ) {
                val shownKeys = state.shownKeys
                shownKeys.forEachIndexed { index, key ->
                    androidx.compose.runtime.key(key) {
                        val item = itemFor(key)
                        if (item == null) {
                            Box(Modifier)
                        } else {
                            val moves = moveActions(state, key, index, columns, shownKeys.size, leftHanded) +
                                CustomAccessibilityAction("Remove from Home") {
                                    homeActions.onRemove(key, item.label)
                                    true
                                }
                            ReorderSlot(
                                state = state,
                                key = key,
                                index = index,
                                shape = shape,
                                label = item.label,
                                modifier = Modifier.clip(shape).selectedAccent(item.key == selectedKey, shape),
                                moveActions = moves,
                            ) {
                                HomeTile(item, actions, tileIcon, iconEpoch, leftHanded, labels)
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = dragging,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                DropBand(over = state.isDraggingOutside, cancel = external)
            }
            if (items.isEmpty() && !dragging) EmptyHome(Modifier.align(Alignment.BottomCenter))
            if (undo != null) {
                UndoBar(
                    undo = undo,
                    onUndo = homeActions.onUndo,
                    onTimeout = { homeActions.onDismissRemoval(undo.id) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                )
            }
        }
    }
}

/** The screen reader's Move actions for the slot at [index], named by where it goes on screen. */
private fun moveActions(
    state: ReorderState<String>,
    key: String,
    index: Int,
    columns: Int,
    count: Int,
    leftHanded: Boolean,
): List<CustomAccessibilityAction> = listOf(
    HomeGrid.Direction.Left to "Move left",
    HomeGrid.Direction.Right to "Move right",
    HomeGrid.Direction.Up to "Move up",
    HomeGrid.Direction.Down to "Move down",
).mapNotNull { (direction, label) ->
    val target = HomeGrid.neighbor(index, direction, columns, count, leftHanded) ?: return@mapNotNull null
    CustomAccessibilityAction(label) { state.moveBy(key, target - index) }
}

/**
 * Lays its children out as slots of the home grid: child i goes to the cell of slot i (see
 * [HomeGrid.cellOf]), rows counted from the bottom. Every child is measured at the cell's size.
 */
@Composable
private fun HomeGridLayout(
    columns: Int,
    cellHeight: Dp,
    leftHanded: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val side = HomeSideMargin.roundToPx()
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

/** One item on the home page: its icon with the label under it, over the wallpaper. */
@Composable
private fun HomeTile(item: HomeItem, actions: ResultActions, iconSize: Dp, iconEpoch: Int, leftHanded: Boolean, labels: Boolean) {
    val icon by rememberRenderedIcon(item.iconKey, actions, iconEpoch)
    Column(
        Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        ItemIcon(item, icon, iconSize, badgeAtStart = !leftHanded, actions, iconEpoch)
        // Without name tags the slot still gives the screen reader the name.
        if (!labels) return@Column
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.copy(shadow = LabelShadow),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The band at the top while dragging: drop here to remove (or, for an item from search, to cancel). */
@Composable
private fun DropBand(over: Boolean, cancel: Boolean) {
    val palette = LocalSurface.current
    val fill = if (over) Color(0xFFB3261E) else palette.fill
    val content = if (over) Color.White else palette.content
    Row(
        Modifier
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .height(DropBandHeight - 12.dp)
            .clip(RoundedCornerShape(50))
            .background(fill)
            .then(palette.border?.let { if (over) Modifier else Modifier.border(1.dp, it, RoundedCornerShape(50)) } ?: Modifier)
            .padding(horizontal = 20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(if (cancel) R.drawable.ic_close else R.drawable.ic_delete),
            contentDescription = null,
            colorFilter = ColorFilter.tint(content),
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = when {
                cancel && over -> "Let go to cancel"
                cancel -> "Drop on Home to add. Here to cancel"
                over -> "Let go to remove"
                else -> "Drop here to remove"
            },
            color = content,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A quiet hint while the home page is empty: how to put things on it. Nothing more than this. */
@Composable
private fun EmptyHome(modifier: Modifier) {
    Text(
        text = "Your Home is empty.\nSearch for an app, contact, shortcut or setting, then press, hold and drag it up here. Or hold it and choose Add to Home.",
        modifier = modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 24.dp),
        color = Color.White.copy(alpha = 0.6f),
        style = MaterialTheme.typography.bodyMedium.copy(shadow = LabelShadow),
        textAlign = TextAlign.Center,
    )
}

/** "Removed X · Undo", for a few seconds after something left the home page. */
@Composable
private fun UndoBar(undo: HomeUndo, onUndo: () -> Unit, onTimeout: () -> Unit, modifier: Modifier) {
    val palette = LocalSurface.current
    val timeout by rememberUpdatedState(onTimeout)
    LaunchedEffect(undo.id) {
        delay(UNDO_MILLIS)
        timeout()
    }
    Row(
        modifier
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.fill)
            .then(palette.border?.let { Modifier.border(1.dp, it, RoundedCornerShape(20.dp)) } ?: Modifier)
            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Removed ${undo.label}",
            color = palette.content,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Undo",
            color = rememberAccentColor(),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onUndo)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}
