package com.psyberition.arcessa

import com.psyberition.arcessa.data.DARK_CARD_LABEL
import com.psyberition.arcessa.data.SurfaceStyle
import com.psyberition.arcessa.data.contrastRatio
import com.psyberition.arcessa.data.darkLabelOn
import com.psyberition.arcessa.ui.SOLID_CARD_BORDER_ALPHA
import com.psyberition.arcessa.ui.cardBorderAlpha
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #82: Adaptive and Custom card outlines are clearly visible on every fill; other cards keep the surface outline. */
class CardBorderTest {
    private fun blend(fg: Int, bg: Int, a: Float): Int {
        fun ch(shift: Int): Int {
            val f = (fg shr shift) and 0xFF
            val b = (bg shr shift) and 0xFF
            return Math.round(f * a + b * (1 - a)) shl shift
        }
        return ch(16) or ch(8) or ch(0)
    }

    @Test fun surfaceStyleCardsKeepTheSurfaceOutlineAlpha() {
        assertEquals(SurfaceStyle.BORDER_ALPHA, cardBorderAlpha(solid = false), 0f)
    }

    @Test fun solidCardsGetAStrongerOutline() {
        assertEquals(SOLID_CARD_BORDER_ALPHA, cardBorderAlpha(solid = true), 0f)
        assertTrue(cardBorderAlpha(solid = true) > cardBorderAlpha(solid = false))
    }

    @Test fun solidOutlineContrastsAtLeastThreeToOneOnEveryFill() {
        var worst = Double.MAX_VALUE
        for (r in 0..255 step 3) for (g in 0..255 step 3) for (b in 0..255 step 3) {
            val fill = (r shl 16) or (g shl 8) or b
            val label = if (darkLabelOn(fill)) DARK_CARD_LABEL and 0xFFFFFF else 0xFFFFFF
            worst = minOf(worst, contrastRatio(blend(label, fill, SOLID_CARD_BORDER_ALPHA), fill))
        }
        assertTrue("worst contrast $worst", worst >= 3.0)
    }
}
