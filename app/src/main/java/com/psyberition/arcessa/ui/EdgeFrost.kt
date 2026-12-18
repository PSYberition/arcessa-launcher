package com.psyberition.arcessa.ui

import android.os.Build
import kotlin.math.exp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

/** Growth rate of the exponential falloff. Larger = stays fainter for longer near the resting cards. */
internal const val FrostExponentialK = 3f

/** Number of gradient stops used to sample the falloff inside the active part of a strip. */
private const val FrostGradientStops = 24

/**
 * Android's blur takes a Gaussian sigma. The old Haze shader used radius / 2 as sigma, so the
 * look of [EdgeFrostBlurRadius] is kept by scaling it the same way.
 */
private const val BlurSigmaFactor = 0.5f

/**
 * Exponential falloff (#151): [s] is 0 at the inner start of the active frost (the resting edge of
 * the cards) and 1 at the screen edge. 0 at s = 0, 1 at s = 1, flat near s = 0 so the frost starts
 * very subtly and only gets strong close to the screen edge.
 */
internal fun frostFalloff(s: Float): Float {
    val x = s.coerceIn(0f, 1f)
    val k = FrostExponentialK
    return ((exp(k * x) - 1f) / (exp(k) - 1f)).coerceIn(0f, 1f)
}

/**
 * How strong the frost is at [distanceFromEdge] px from the screen edge, for a strip whose active
 * part (from the screen edge to where the resting cards start) is [activePx] long: 0 at and beyond
 * [activePx], 1 at the screen edge, shaped by [frostFalloff] in between.
 */
internal fun edgeIntensity(distanceFromEdge: Float, activePx: Float): Float {
    if (activePx <= 0f || distanceFromEdge >= activePx) return 0f
    if (distanceFromEdge <= 0f) return 1f
    return frostFalloff(1f - distanceFromEdge / activePx)
}

/**
 * Vertical gradient over a strip of [heightPx], in strip-local coordinates (y = 0 is the strip's
 * top). It is [color] at the screen edge, eases exponentially to transparent at [activePx] from the
 * screen edge, and stays transparent from there to the inner end of the strip. [edgeAtTop] says
 * which end of the strip touches the screen edge.
 */
private fun edgeGradient(color: Color, heightPx: Float, activePx: Float, edgeAtTop: Boolean): Brush {
    val h = heightPx.coerceAtLeast(1f)
    val active = activePx.coerceIn(0f, h)
    val samples = ArrayList<Pair<Float, Color>>(FrostGradientStops + 3)
    for (i in 0..FrostGradientStops) {
        val d = active * i / FrostGradientStops
        val y = if (edgeAtTop) d else h - d
        samples += (y / h) to color.copy(alpha = color.alpha * edgeIntensity(d, active))
    }
    // The inner end of the strip, past the active part, is fully transparent.
    samples += (if (edgeAtTop) 1f else 0f) to Color.Transparent
    val stops = samples.distinctBy { it.first }.sortedBy { it.first }.toTypedArray()
    return Brush.verticalGradient(colorStops = stops, startY = 0f, endY = h)
}

/**
 * Grok-style frost at the top and bottom screen edges, applied to the scrolling content itself.
 *
 * Both strips are strongest at the screen edge and ease to zero toward the middle of the screen:
 * inside a strip the sharp content is faded out and a blurred copy of the same content is faded
 * in with the same eased mask, and a dark scrim (also strongest at the edge) goes on top.
 * The blurred copy is a separate layer with a Clamp-edge blur, so the content at the very edge
 * of the screen is blurred like everywhere else instead of fading to nothing.
 *
 * The content is recorded once into a graphics layer and drawn up to three times; scroll state is
 * never read in composition. Below API 31 there is no blur: the sharp content stays and only the
 * (fallback-strength) scrim is drawn.
 *
 * [topHeight] and [bottomHeight] are the full strip heights including the system bars.
 *
 * [topRestInset] and [bottomRestInset] are the distances from the screen edges to where the cards
 * rest on a full page (the grid's content padding). The frost only acts between the screen edge and
 * that resting edge, so resting cards stay crisp and only cards scrolling past it blur and fade
 * (#151). Pass the strip height to use the whole strip.
 */
@Composable
fun Modifier.edgeFrost(
    topHeight: Dp,
    bottomHeight: Dp,
    topRestInset: Dp = topHeight,
    bottomRestInset: Dp = bottomHeight,
    blurRadius: Dp = EdgeFrostBlurRadius,
    scrimEdgeAlpha: Float = EdgeFrostScrimEdgeAlpha,
): Modifier {
    val density = LocalDensity.current
    val topPx = with(density) { topHeight.toPx() }
    val bottomPx = with(density) { bottomHeight.toPx() }
    val topActivePx = with(density) { topRestInset.toPx() }
    val bottomActivePx = with(density) { bottomRestInset.toPx() }
    val sigmaPx = with(density) { blurRadius.toPx() } * BlurSigmaFactor
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val source = rememberGraphicsLayer()
    val topBlur = rememberGraphicsLayer()
    val bottomBlur = rememberGraphicsLayer()
    val layerPaint = remember { Paint() }

    val blurEffect = remember(sigmaPx, canBlur) {
        if (canBlur) BlurEffect(sigmaPx, sigmaPx, TileMode.Clamp) else null
    }
    SideEffect {
        for (layer in arrayOf(topBlur, bottomBlur)) {
            layer.renderEffect = blurEffect
            layer.clip = true
        }
    }

    val scrimColor = Color.Black.copy(alpha = if (canBlur) scrimEdgeAlpha else EdgeFrostFallbackTint.alpha)
    val topMask = remember(topPx, topActivePx) { edgeGradient(Color.Black, topPx, topActivePx, edgeAtTop = true) }
    val bottomMask = remember(bottomPx, bottomActivePx) { edgeGradient(Color.Black, bottomPx, bottomActivePx, edgeAtTop = false) }
    val topScrim = remember(topPx, topActivePx, scrimColor) { edgeGradient(scrimColor, topPx, topActivePx, edgeAtTop = true) }
    val bottomScrim = remember(bottomPx, bottomActivePx, scrimColor) { edgeGradient(scrimColor, bottomPx, bottomActivePx, edgeAtTop = false) }

    return this.drawWithContent {
        val w = size.width
        val h = size.height
        val th = topPx.coerceIn(0f, h)
        val bh = bottomPx.coerceIn(0f, h - th)

        if (!canBlur) {
            drawContent()
        } else {
            source.record(size = IntSize(w.toInt(), h.toInt())) { this@drawWithContent.drawContent() }
            // Middle of the screen: the sharp content, untouched.
            clipRect(top = th, bottom = h - bh) { drawLayer(source) }
            drawBlurStrip(source, topBlur, 0f, th, topMask, layerPaint)
            drawBlurStrip(source, bottomBlur, h - bh, bh, bottomMask, layerPaint)
        }
        translate(top = 0f) { drawRect(topScrim, size = Size(w, th)) }
        translate(top = h - bh) { drawRect(bottomScrim, size = Size(w, bh)) }
    }
}

/**
 * Draws one frost strip of [height] starting at screen y = [top]: the sharp [source] content faded
 * out by [mask] (1 at the screen edge), plus a blurred copy faded in by the same mask.
 * [blurLayer] must have the blur render effect.
 */
private fun DrawScope.drawBlurStrip(
    source: GraphicsLayer,
    blurLayer: GraphicsLayer,
    top: Float,
    height: Float,
    mask: Brush,
    paint: Paint,
) {
    if (height <= 0f) return
    val stripSize = Size(size.width, height)
    val bounds = Rect(0f, 0f, stripSize.width, stripSize.height)

    blurLayer.record(size = IntSize(stripSize.width.toInt(), height.toInt())) {
        translate(top = -top) { drawLayer(source) }
    }

    translate(top = top) {
        // Strip composite: sharp * (1 - mask) + blurred * mask.
        drawIntoCanvas { it.saveLayer(bounds, paint) }
        translate(top = -top) { drawLayer(source) }
        drawRect(mask, size = stripSize, blendMode = BlendMode.DstOut)

        drawIntoCanvas { it.saveLayer(bounds, paint) }
        drawLayer(blurLayer)
        drawRect(EdgeFrostTint, size = stripSize)
        drawRect(mask, size = stripSize, blendMode = BlendMode.DstIn)
        drawIntoCanvas { it.restore() }

        drawIntoCanvas { it.restore() }
    }
}
