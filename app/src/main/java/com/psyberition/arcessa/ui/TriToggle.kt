package com.psyberition.arcessa.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.R

/**
 * The shared three-position toggle for settings with two choices and Auto (#102): the two choices on
 * the ends and Auto in the centre. [value] is null for Auto, false for the first choice (Off) and true
 * for the second (On). [mirrored] (the toggle sits on the left edge, as for Lefty Mode) swaps the ends, so the
 * less common choice (Off) stays on the side away from the thumb.
 *
 * It is the size of [MiniSwitch], so swapping one for the other never changes a card or panel. A tap
 * anywhere on it moves to the next state, Off, Auto, On, Off (#110); where it is touched doesn't matter. When [enabled] is
 * false, a tap or drag calls [onDisabled] instead (the row explains why).
 * While the thumb is centred it shows the auto_mode icon, described as "Auto"; the ends show no icon.
 */
@Composable
internal fun TriToggle(
    value: Boolean?,
    onSelect: (Boolean?) -> Unit,
    corners: CardCorners? = null,
    outerRight: Boolean = true,
    mirrored: Boolean = !outerRight,
    enabled: Boolean = true,
    onDisabled: () -> Unit = {},
    offLabel: String = "Off",
    onLabel: String = "On",
) {
    val surface = LocalSurface.current
    val auto = stringResource(R.string.setting_auto)
    val position = TriToggleRules.position(value, mirrored)
    val track by animateColorAsState(if (value == true) surface.content.copy(alpha = 0.92f) else surface.content.copy(alpha = 0.28f))
    val thumb by animateColorAsState(if (value == true) (if (surface.light) Color.White else SwitchInk) else surface.content)
    val travel = TriToggleRules.TRAVEL_DP
    val x by animateDpAsState((travel * position / 2f).dp)
    val state = when (value) {
        null -> auto
        true -> onLabel
        false -> offLabel
    }
    val currentValue = rememberUpdatedState(value)
    val currentSelect = rememberUpdatedState(onSelect)
    val currentDisabled = rememberUpdatedState(onDisabled)
    val currentEnabled = rememberUpdatedState(enabled)
    Box(
        Modifier
            .size(width = TriToggleRules.WIDTH_DP.dp, height = SwitchTrackHeight)
            .clip(switchShape(corners, outerRight, SwitchTrackHeight))
            .background(track)
            // #110: a tap anywhere cycles Off, Auto, On, Off. Keyed on Unit so the handler isn't restarted
            // when the value changes; the latest value and callbacks are read through remembered state.
            .pointerInput(Unit) {
                detectTapGestures {
                    if (!currentEnabled.value) return@detectTapGestures currentDisabled.value()
                    currentSelect.value(TriToggleRules.next(currentValue.value))
                }
            }
            // A sideways drag on the toggle is taken by the toggle, so it never pages the settings
            // categories (#104), and it doesn't change the state or jump to the touch point.
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ -> change.consume() }
            }
            .semantics {
                role = Role.Switch
                stateDescription = state
            }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(SwitchThumbSize)
                .clip(if (corners == null) CircleShape else switchShape(corners, outerRight, SwitchThumbSize))
                .background(thumb),
            contentAlignment = Alignment.Center,
        ) {
            if (value == null) {
                Image(
                    painter = painterResource(R.drawable.ic_auto_mode),
                    contentDescription = auto,
                    colorFilter = ColorFilter.tint(if (surface.light) Color.White else SwitchInk),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/** Position maths of [TriToggle], free of Compose so it can be tested. Positions run 0 (left) to 2 (right). */
object TriToggleRules {
    const val WIDTH_DP = 42f
    const val TRAVEL_DP = 18f

    /** Where [value] puts the thumb. Right-handed: Off, Auto, On from left to right; mirrored swaps the ends. */
    fun position(value: Boolean?, mirrored: Boolean): Int = when (value) {
        null -> 1
        false -> if (mirrored) 2 else 0
        true -> if (mirrored) 0 else 2
    }

    /** The value of the thumb at [position]. */
    /** The state after a tap (#110): Off, then Auto, then On, then Off again. Mirroring only swaps the ends. */
    fun next(value: Boolean?): Boolean? = when (value) {
        false -> null
        null -> true
        true -> false
    }

    fun value(position: Int, mirrored: Boolean): Boolean? = when (position.coerceIn(0, 2)) {
        1 -> null
        0 -> if (mirrored) true else false
        else -> if (mirrored) false else true
    }
}
