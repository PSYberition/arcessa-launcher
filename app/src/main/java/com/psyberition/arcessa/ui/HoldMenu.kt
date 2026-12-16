package com.psyberition.arcessa.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.psyberition.arcessa.data.HoldGesture

/** How much a card grows once its hold registered and before the finger lifts (#118). */
private const val HOLD_CUE_SCALE = 0.04f

/**
 * Tap and press-and-hold for a card that can't be dragged (drawer and search cards outside Grid home mode,
 * the search apps bar): a tap calls [onClick]; a hold registers at the long-press time with a haptic and a
 * slight growth of the card, and [onLongClick] (its menu) is called only when the finger lifts without
 * having moved past the touch slop (#118). Before the hold, moving past the slop leaves the gesture to
 * scrolling. The screen reader's click and long-press actions call [onClick] and [onLongClick] directly.
 */
internal fun Modifier.holdThenMenuOnRelease(
    interactionSource: MutableInteractionSource?,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
): Modifier = composed {
    val haptics = LocalHapticFeedback.current
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    val cue = remember { mutableStateOf(false) }
    val grown by animateFloatAsState(if (cue.value) 1f else 0f, label = "holdCue")
    this
        .graphicsLayer {
            val s = 1f + HOLD_CUE_SCALE * grown
            scaleX = s
            scaleY = s
        }
        .pointerInput(interactionSource) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val start = down.position
                val slop = viewConfiguration.touchSlop
                val press = PressInteraction.Press(start)
                interactionSource?.tryEmit(press)
                var pressOpen = true
                fun endPress(cancel: Boolean) {
                    if (!pressOpen) return
                    pressOpen = false
                    interactionSource?.tryEmit(if (cancel) PressInteraction.Cancel(press) else PressInteraction.Release(press))
                }
                try {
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
                    val long = longClick ?: return@awaitEachGesture
                    // Held long enough: the hold registers; the menu opens on release if the finger stayed put.
                    val hold = HoldGesture()
                    hold.holdReached()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    cue.value = true
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (!change.pressed) {
                            change.consume()
                            endPress(cancel = false)
                            if (hold.released() == HoldGesture.Action.SHOW_MENU) long()
                            break
                        }
                        if (hold.moved((change.position - start).getDistance() > slop) == HoldGesture.Action.START_DRAG) {
                            // Moved after the hold: no menu, and nothing to drag here.
                            cue.value = false
                            endPress(cancel = true)
                        }
                        change.consume()
                    }
                } finally {
                    cue.value = false
                    endPress(cancel = true)
                }
            }
        }
        .semantics {
            role = Role.Button
            onClick { click(); true }
            longClick?.let { long -> onLongClick { long(); true } }
        }
}
