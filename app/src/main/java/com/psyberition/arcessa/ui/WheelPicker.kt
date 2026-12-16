package com.psyberition.arcessa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psyberition.arcessa.data.GridWheels
import com.psyberition.arcessa.data.WheelStop
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** One item of a wheel along its scrolling axis, and across it. */
private val WheelItemAlong = 48.dp
private val WheelItemAcross = 44.dp

/** How many items a wheel shows: the centre one and one on each side. */
private const val WheelVisible = 3

/**
 * A scroll wheel like a lock's or an alarm clock's: [stops] in order, one of them centred in the
 * highlighted band, snapping to a stop, flinging, and a haptic tick on every stop passed.
 * [selected] is the stop index shown; [onSettle] gets the stop index a scroll or fling ended on, and
 * the stop index it started from. [onTap] gets a tapped stop. [stepFrom] maps the stop shown and a
 * direction to the stop one step away (keys, D-pad and TalkBack).
 * The default stop ([isDefault]) is ringed; the selection is the centre band.
 * Laid out left to right in either layout direction, so the order never mirrors.
 */
@Composable
internal fun WheelPicker(
    stops: List<WheelStop>,
    selected: Int,
    vertical: Boolean,
    label: String,
    onSettle: (from: Int, landed: Int) -> Unit,
    onTap: (Int) -> Unit,
    stepFrom: (from: Int, up: Boolean) -> Int,
    isDefault: (WheelStop) -> Boolean,
    modifier: Modifier = Modifier,
) {
    if (stops.isEmpty()) return
    val surface = LocalSurface.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val count = stops.size
    val sel = selected.coerceIn(0, count - 1)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = sel)
    val settle by rememberUpdatedState(onSettle)
    val tap by rememberUpdatedState(onTap)
    val selNow by rememberUpdatedState(sel)
    var from by remember { mutableIntStateOf(sel) }
    var userScroll by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }

    fun centre(): Int {
        val info = listState.layoutInfo
        if (info.visibleItemsInfo.isEmpty()) return selNow
        val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2f
        return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - middle) }?.index ?: selNow
    }

    /** Scrolls so stop [index] is centred. Programmatic, so it never counts as the user leaving a stop. */
    suspend fun goTo(index: Int) {
        val i = index.coerceIn(0, count - 1)
        val itemPx = with(density) { WheelItemAlong.toPx() }
        // With one item of padding before the first stop, centring stop i means scrolling i items in.
        listState.animateScrollToItem(i)
        @Suppress("UNUSED_EXPRESSION") itemPx
    }

    // Follow outside changes (Undo, the other wheel) while the user isn't scrolling.
    LaunchedEffect(sel, count) {
        if (!listState.isScrollInProgress && centre() != sel) goTo(sel)
    }

    // A scroll the user starts (drag or fling) settles on the stop nearest the centre when it ends.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                from = centre()
                userScroll = true
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { now ->
            if (!now && userScroll) {
                userScroll = false
                val landed = centre()
                settle(from, landed)
                // The settled value may map elsewhere (leaving Auto lands on the shown size): show it.
                if (centre() != selNow) goTo(selNow)
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { centre() }.distinctUntilChanged().drop(1).collect {
            if (listState.isScrollInProgress) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun step(up: Boolean) {
        val target = stepFrom(centre(), up)
        scope.launch {
            tap(target)
            goTo(target)
        }
    }

    val along = WheelItemAlong * WheelVisible
    val pad = WheelItemAlong * ((WheelVisible - 1) / 2)
    val sizeMod = if (vertical) Modifier.width(WheelItemAcross + 12.dp).height(along) else Modifier.width(along).height(WheelItemAcross + 12.dp)
    val shape = RoundedCornerShape(16.dp)
    val current = stops[sel]
    val nextUp = stepFrom(sel, true)
    val nextDown = stepFrom(sel, false)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier
                .then(sizeMod)
                .clip(shape)
                .onFocusChanged { focused = it.isFocused }
                .onKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (e.key) {
                        Key.DirectionRight -> if (!vertical) { step(true); true } else false
                        Key.DirectionLeft -> if (!vertical) { step(false); true } else false
                        Key.DirectionDown -> if (vertical) { step(true); true } else false
                        Key.DirectionUp -> if (vertical) { step(false); true } else false
                        else -> false
                    }
                }
                .focusable()
                .semantics {
                    contentDescription = label
                    stateDescription = GridWheels.label(current) + if (isDefault(current)) ", default" else ""
                    progressBarRangeInfo = ProgressBarRangeInfo(sel.toFloat(), 0f..(count - 1).toFloat(), count - 2)
                    setProgress { target ->
                        val t = target.roundToInt().coerceIn(0, count - 1)
                        tap(t)
                        true
                    }
                    customActions = listOf(
                        CustomAccessibilityAction("Increase") { if (nextUp != sel) { tap(nextUp) } ; true },
                        CustomAccessibilityAction("Decrease") { if (nextDown != sel) { tap(nextDown) } ; true },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // The centre band marks the selection; it gets an outline while the wheel has keyboard focus.
            val band = if (vertical) Modifier.width(WheelItemAcross + 4.dp).height(WheelItemAlong - 4.dp) else Modifier.width(WheelItemAlong - 4.dp).height(WheelItemAcross + 4.dp)
            Box(
                band
                    .clip(RoundedCornerShape(12.dp))
                    .background(surface.content.copy(alpha = 0.16f))
                    .then(if (focused) Modifier.border(2.dp, surface.content, RoundedCornerShape(12.dp)) else Modifier),
            )
            val fling = rememberSnapFlingBehavior(lazyListState = listState)
            val item: @Composable (Int) -> Unit = { index ->
                WheelItem(
                    stop = stops[index],
                    default = isDefault(stops[index]),
                    distance = index - sel,
                    vertical = vertical,
                    onClick = {
                        scope.launch {
                            val start = centre()
                            goTo(index)
                            tap(index)
                            @Suppress("UNUSED_EXPRESSION") start
                        }
                    },
                )
            }
            if (vertical) {
                LazyColumn(
                    state = listState,
                    flingBehavior = fling,
                    contentPadding = PaddingValues(vertical = pad),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { items(count) { item(it) } }
            } else {
                LazyRow(
                    state = listState,
                    flingBehavior = fling,
                    contentPadding = PaddingValues(horizontal = pad),
                    verticalAlignment = Alignment.CenterVertically,
                ) { items(count) { item(it) } }
            }
        }
    }
}

/** One stop: faded away from the centre, ringed when it is the default. */
@Composable
private fun WheelItem(stop: WheelStop, default: Boolean, distance: Int, vertical: Boolean, onClick: () -> Unit) {
    val surface = LocalSurface.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(width = if (vertical) WheelItemAcross else WheelItemAlong, height = if (vertical) WheelItemAlong else WheelItemAcross)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(if (stop.isAuto) 40.dp else 34.dp)
                .then(if (default) Modifier.border(2.dp, surface.content.copy(alpha = 0.9f), CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                GridWheels.label(stop),
                color = surface.content,
                fontSize = if (stop.isAuto) 13.sp else 18.sp,
                fontWeight = if (distance == 0) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.graphicsLayer { alpha = if (distance == 0) 1f else 0.5f },
                maxLines = 1,
            )
        }
    }
}
