package com.psyberition.arcessa.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Shape

/** The gap between a card's fill and its Border outline (#103). */
internal val BORDER_GAP = 2.dp

/** The Border outline's width. */
internal val BORDER_WIDTH = 1.dp

/**
 * Paints [fill] (a colour or a [brush]) and, when [border] is set, the Border outline in [shape] (#103).
 * With an outline, the outline sits on the outer edge as before and the fill shrinks inward by the
 * outline width plus [BORDER_GAP], with each corner radius reduced by the same inset (floored at 0) so
 * the corners stay concentric. Without an outline the fill covers the whole shape, as before. The
 * outer bounds, clipping, ripples and tap area are untouched: this only paints.
 */
internal fun Modifier.cardSurface(fill: Color?, shape: Shape, border: Color?, brush: Brush? = null): Modifier =
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = BORDER_WIDTH.toPx()
        val inset = stroke + BORDER_GAP.toPx()
        val outer = outlinePath(outline, 0f, size, layoutDirection)
        val inner = if (border != null) outlinePath(outline, inset, size, layoutDirection) else outer
        onDrawBehind {
            if (brush != null) drawPath(inner, brush) else if (fill != null) drawPath(inner, fill)
            if (border != null) {
                val ring = outlinePath(outline, stroke / 2f, size, layoutDirection)
                drawPath(ring, border, style = Stroke(stroke))
            }
        }
    }

/** [outline] shrunk by [inset] on every side, with corner radii reduced by [inset]. */
private fun outlinePath(outline: Outline, inset: Float, size: Size, direction: LayoutDirection): Path {
    val path = Path()
    when (outline) {
        is Outline.Rectangle -> path.addRect(androidx.compose.ui.geometry.Rect(inset, inset, size.width - inset, size.height - inset))
        is Outline.Rounded -> {
            val r = outline.roundRect
            fun cr(c: CornerRadius) = CornerRadius((c.x - inset).coerceAtLeast(0f), (c.y - inset).coerceAtLeast(0f))
            path.addRoundRect(
                RoundRect(
                    left = r.left + inset, top = r.top + inset, right = r.right - inset, bottom = r.bottom - inset,
                    topLeftCornerRadius = cr(r.topLeftCornerRadius),
                    topRightCornerRadius = cr(r.topRightCornerRadius),
                    bottomRightCornerRadius = cr(r.bottomRightCornerRadius),
                    bottomLeftCornerRadius = cr(r.bottomLeftCornerRadius),
                ),
            )
        }
        is Outline.Generic -> {
            // Generic outlines aren't used by cards; inset by scaling toward the centre.
            path.addPath(outline.path)
            if (inset > 0f && size.width > 0f && size.height > 0f) {
                val m = androidx.compose.ui.graphics.Matrix()
                m.scale((size.width - 2 * inset) / size.width, (size.height - 2 * inset) / size.height)
                path.transform(m)
                path.translate(Offset(inset, inset))
            }
        }
    }
    return path
}

