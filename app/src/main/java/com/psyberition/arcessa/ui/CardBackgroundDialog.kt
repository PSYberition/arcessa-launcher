package com.psyberition.arcessa.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import com.psyberition.arcessa.data.CardBackground
import com.psyberition.arcessa.data.CardColorMath
import com.psyberition.arcessa.data.labelColorOn

/** Swatches offered for the custom card colour: neutrals, then hues around the wheel. */
private val CardSwatches = listOf(
    0xFFFFFFFF, 0xFFBDBDBD, 0xFF616161, 0xFF212121, 0xFF000000, 0xFFF4C7C3,
    0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00897B, 0xFF1E88E5,
    0xFF3949AB, 0xFF8E24AA, 0xFFD81B60, 0xFF6D4C41, 0xFF90CAF9, 0xFFA5D6A7,
).map { it.toInt() }

/**
 * Settings > Icons > Card background: Surface style, Adaptive or Custom color. Picking an option applies
 * it right away and keeps the dialog open, so the custom colour can be adjusted below. The colour picker
 * (swatches, hue and tone sliders, hex entry) is always shown, so the dialog keeps its size; it only
 * takes input while Custom color is chosen.
 */
@Composable
fun CardBackgroundDialog(
    selected: CardBackground,
    customColor: Int,
    onSelect: (CardBackground) -> Unit,
    onCustomColor: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsDialogFrame(title = "Card background", onDismiss = onDismiss) {
        for (mode in CardBackground.entries) {
            DialogOptionRow(
                label = mode.label,
                selected = mode == selected,
                onClick = { onSelect(mode) },
                subtitle = mode.summary,
            ) { CardBackgroundPreview(mode, customColor) }
        }
        CustomColorPicker(
            color = customColor,
            enabled = selected == CardBackground.Custom,
            onColor = onCustomColor,
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            PillButton("Done", onDismiss, primary = true)
        }
    }
}

/** A small card showing [mode]'s fill, with a label bar in the label colour. */
@Composable
private fun CardBackgroundPreview(mode: CardBackground, customColor: Int) {
    val surface = LocalSurface.current
    val shape = RoundedCornerShape(9.dp)
    val fill: Color
    val label: Color
    var border: Color? = null
    when (mode) {
        CardBackground.Surface -> {
            fill = surface.fill
            label = surface.content
            border = surface.border
        }
        CardBackground.Adaptive -> {
            // Three stripes, one per icon colour.
            fill = Color.Transparent
            label = Color.White
        }
        CardBackground.Custom -> {
            fill = Color(customColor)
            label = Color(labelColorOn(customColor))
        }
        CardBackground.Dark, CardBackground.Transparent, CardBackground.ForYou -> {
            val palette = (when (mode) {
                CardBackground.Dark -> com.psyberition.arcessa.data.SurfaceStyle.Dark
                CardBackground.Transparent -> com.psyberition.arcessa.data.SurfaceStyle.Transparent
                else -> com.psyberition.arcessa.data.SurfaceStyle.ForYou
            }).palette
            fill = palette.fill
            label = palette.content
        }
    }
    Box(
        Modifier
            .size(DialogOptionIconSize)
            .clip(shape)
            .then(
                if (mode == CardBackground.Adaptive) {
                    Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFE57373), Color(0xFF64B5F6), Color(0xFFFFD54F))))
                } else {
                    Modifier.background(surface.control).background(fill)
                },
            )
            .then(border?.let { Modifier.border(1.dp, it, shape) } ?: Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(width = 16.dp, height = 3.dp).clip(CircleShape).background(label.copy(alpha = 0.85f)))
    }
}

@Composable
internal fun CustomColorPicker(color: Int, enabled: Boolean, onColor: (Int) -> Unit) {
    val surface = LocalSurface.current
    val hsv = remember(color) { CardColorMath.toHsv(color) }
    // Hue is kept while the colour is grey or black, so the hue slider doesn't jump back to red.
    var hue by rememberSaveable { mutableFloatStateOf(hsv[0]) }
    if (hsv[1] > 0f && hsv[2] > 0f) hue = hsv[0]
    var hex by rememberSaveable(color) { mutableStateOf(CardColorMath.toHex(color)) }
    val alpha = if (enabled) 1f else 0.4f
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = "Custom color",
            color = surface.contentMuted,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        for (row in CardSwatches.chunked(6)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (swatch in row) {
                    val isCurrent = (swatch or 0xFF000000.toInt()) == (color or 0xFF000000.toInt())
                    Box(
                        Modifier
                            .size(DialogOptionIconSize)
                            .clip(CircleShape)
                            .background(Color(swatch).copy(alpha = alpha))
                            .then(if (isCurrent) Modifier.border(3.dp, surface.content, CircleShape) else Modifier)
                            .clickable(enabled = enabled) { onColor(swatch) }
                            .semantics { contentDescription = "Color " + CardColorMath.toHex(swatch) },
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        val hueColors = remember { (0..6).map { Color(CardColorMath.fromHsv(it * 60f, 1f, 1f)) } }
        LabeledSlider("Hue", hue, 0f..360f, enabled, Brush.horizontalGradient(hueColors)) { h ->
            hue = h
            onColor(CardColorMath.fromHsv(h, if (hsv[1] == 0f) 0.7f else hsv[1], if (hsv[2] == 0f) 0.8f else hsv[2]))
        }
        // Tone is two sliders: saturation (grey to full colour) and brightness (black to full).
        val saturationColors = remember(hue, hsv[2]) {
            listOf(
                Color(CardColorMath.fromHsv(hue, 0f, if (hsv[2] == 0f) 1f else hsv[2])),
                Color(CardColorMath.fromHsv(hue, 1f, if (hsv[2] == 0f) 1f else hsv[2])),
            )
        }
        LabeledSlider("Saturation", hsv[1], 0f..1f, enabled, Brush.horizontalGradient(saturationColors)) { sat ->
            onColor(CardColorMath.fromHsv(hue, sat, if (hsv[2] == 0f) 0.8f else hsv[2]))
        }
        val brightnessColors = remember(hue, hsv[1]) {
            listOf(
                Color.Black,
                Color(CardColorMath.fromHsv(hue, hsv[1], 1f)),
            )
        }
        LabeledSlider("Brightness", hsv[2], 0f..1f, enabled, Brush.horizontalGradient(brightnessColors)) { v ->
            onColor(CardColorMath.fromHsv(hue, hsv[1], v))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(color)),
                contentAlignment = Alignment.Center,
            ) {
                Text("Aa", color = Color(labelColorOn(color)), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                value = hex,
                onValueChange = { text ->
                    hex = text.take(7)
                    CardColorMath.parseHex(text)?.let(onColor)
                },
                enabled = enabled,
                singleLine = true,
                label = { Text("Hex") },
                isError = CardColorMath.parseHex(hex) == null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { CardColorMath.parseHex(hex)?.let(onColor) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = surface.content,
                    unfocusedTextColor = surface.content,
                    focusedLabelColor = surface.contentMuted,
                    unfocusedLabelColor = surface.contentMuted,
                ),
                modifier = Modifier.width(140.dp),
            )
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    track: Brush,
    onChange: (Float) -> Unit,
) {
    val surface = LocalSurface.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = surface.contentMuted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(68.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(8.dp).clip(CircleShape).background(track))
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onChange,
                valueRange = range,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                    disabledActiveTrackColor = Color.Transparent,
                    disabledInactiveTrackColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
        }
    }
}
