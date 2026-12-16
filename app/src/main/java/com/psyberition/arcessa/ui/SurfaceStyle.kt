package com.psyberition.arcessa.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.psyberition.arcessa.data.ResolvedSurface
import com.psyberition.arcessa.data.darkLabelOn
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import com.psyberition.arcessa.data.SurfaceStyle

/**
 * The look of the launcher's "surface" elements: the search pill and its round button, the Settings
 * cards, dialogs and long-press menus, and the contact card. App, contact and shortcut cards and
 * the favorites dock are not surfaces.
 */

/** The colours for this surface style. */
val SurfaceStyle.palette: SurfacePalette
    get() = when (this) {
        SurfaceStyle.Dark -> DarkSurfaces
        SurfaceStyle.Transparent -> DarkSurfaces.copy(fill = Color.Transparent)
        SurfaceStyle.Custom -> customSurfacePalette(SurfaceStyle.DEFAULT_CUSTOM_COLOR)
        // For you is dynamic; see [rememberSurfacePalette]. Outside composition it falls back to Dark.
        SurfaceStyle.ForYou -> DarkSurfaces
    }

/**
 * The palette for [style]. "For you" reads the Material You dynamic scheme from the device
 * wallpaper, dark or light following the system dark mode, using the surface container tone for
 * fills and primary for accents. Other styles use their fixed [palette].
 */
@Composable
fun rememberSurfacePalette(style: SurfaceStyle, customColor: Int = SurfaceStyle.DEFAULT_CUSTOM_COLOR): SurfacePalette {
    if (style == SurfaceStyle.Custom) return remember(customColor) { customSurfacePalette(customColor) }
    if (style != SurfaceStyle.ForYou || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return if (style == SurfaceStyle.ForYou) SurfaceStyle.Default.palette else style.palette
    }
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    return SurfacePalette(
        fill = scheme.surfaceContainer,
        border = null,
        content = scheme.onSurface,
        contentMuted = scheme.onSurfaceVariant,
        contentShadow = null,
        control = scheme.surfaceContainerHighest,
        selected = scheme.secondaryContainer,
        primaryFill = scheme.primary,
        primaryContent = scheme.onPrimary,
        light = !dark,
    )
}

/** Colours to draw on a surface, derived from the chosen [SurfaceStyle]. */
@Immutable
data class SurfacePalette(
    /** Fill of the surface itself. */
    val fill: Color,
    /** Outline of the surface, or null for none. */
    val border: Color?,
    /** Main text and icons. */
    val content: Color,
    /** Hints and subtitles. */
    val contentMuted: Color,
    /** Shadow behind text, for readability when the fill is see-through; null for none. */
    val contentShadow: Shadow?,
    /** Soft fill of controls inside the surface (chips, secondary buttons, text fields). */
    val control: Color,
    /** Highlight behind the selected option in a picker. */
    val selected: Color,
    /** Fill of the primary text button. */
    val primaryFill: Color,
    /** Text of the primary text button. */
    val primaryContent: Color,
    /** True for the light styles (Light, Flashbang), where text and icons are dark. */
    val light: Boolean = false,
)

private val Ink = Color(0xFF16161A)

private val DarkSurfaces = SurfacePalette(
    fill = SearchBarTint,
    border = null,
    content = Color.White,
    contentMuted = Color.White.copy(alpha = 0.72f),
    contentShadow = LabelShadow,
    control = Color.White.copy(alpha = 0.12f),
    selected = Color.White.copy(alpha = 0.10f),
    primaryFill = Color.White.copy(alpha = 0.92f),
    primaryContent = Ink,
)

private val LightShadow = Shadow(color = Color.White.copy(alpha = 0.5f), offset = LabelShadow.offset, blurRadius = LabelShadowBlurRadius)

private val LightSurfaces = SurfacePalette(
    fill = Color.White,
    border = null,
    content = Ink,
    contentMuted = Ink.copy(alpha = 0.66f),
    contentShadow = null,
    control = Ink.copy(alpha = 0.10f),
    selected = Ink.copy(alpha = 0.08f),
    primaryFill = Ink.copy(alpha = 0.92f),
    primaryContent = Color.White,
    light = true,
)

/** Dark ink used for switch thumbs on dark surfaces. */
internal val SwitchInk = Color(0xFF1B1B20)

/** The surface palette of the whole launcher. Provided once at the top (see MainActivity). */
val LocalSurface = staticCompositionLocalOf { SurfaceStyle.Default.palette }

/**
 * This palette with the Border toggle applied: an outline in the surface's text colour at
 * [SurfaceStyle.BORDER_ALPHA] when [border] is on, no outline when it is off, whatever the surface style.
 */
fun SurfacePalette.withBorder(border: Boolean): SurfacePalette =
    copy(
        border = when {
            !border -> null
            // Opaque surfaces (Custom, For you) take a shade of their own fill, like Adaptive cards (#122).
            fill.alpha >= OPAQUE_FILL_ALPHA -> Color(solidCardBorder(fill.toArgb()))
            // See-through surfaces (Dark, Transparent) keep the text-colour outline, since what shows
            // behind them is the wallpaper.
            else -> content.copy(alpha = SurfaceStyle.BORDER_ALPHA)
        },
    )

/** Paints the surface fill (and its outline, if the style has one) in [shape]. Clip to [shape] first. */
fun Modifier.surfaceFill(palette: SurfacePalette, shape: Shape): Modifier =
    cardSurface(palette.fill, shape, palette.border)

/**
 * The Custom style's palette: [color] (made opaque) as the fill, with dark or light text picked by
 * contrast, so any colour stays readable.
 */
fun customSurfacePalette(color: Int): SurfacePalette {
    val opaque = color or (0xFF shl 24)
    val fill = Color(opaque)
    return if (darkLabelOn(opaque)) {
        LightSurfaces.copy(fill = fill, control = Ink.copy(alpha = 0.12f))
    } else {
        DarkSurfaces.copy(fill = fill, contentShadow = null)
    }
}

/** The palette of a resolved area surface, with its Border applied. */
@Composable
fun rememberSurfacePalette(surface: ResolvedSurface): SurfacePalette =
    rememberSurfacePalette(surface.style, surface.customColor).withBorder(surface.border)

/** Every area's Surface style choice, provided once at the top (see MainActivity). */
val LocalSurfaceChoices = staticCompositionLocalOf { com.psyberition.arcessa.data.SurfaceChoices() }

/** Draws [content] with [area]'s own Surface style and Border (General's when the area is on Auto). */
@Composable
fun ProvideAreaSurface(area: com.psyberition.arcessa.data.SurfaceArea, content: @Composable () -> Unit) {
    val palette = rememberSurfacePalette(LocalSurfaceChoices.current.resolve(area))
    androidx.compose.runtime.CompositionLocalProvider(LocalSurface provides palette, content = content)
}
