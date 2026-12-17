package com.psyberition.arcessa

import com.psyberition.arcessa.data.CardColorMath
import com.psyberition.arcessa.data.contrastRatio
import com.psyberition.arcessa.ui.solidCardBorder
import com.psyberition.arcessa.ui.SOLID_BORDER_CONTRAST
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** #108: Adaptive and Custom card outlines are a tint of the card's own fill, at least 3:1 against it, raised to 3.75:1 by #122. */
class CardBorderTest {
    private fun hueGap(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return minOf(d, 360f - d)
    }

    @Test fun outlineMeetsTheMinimumContrastOnEveryFill() {
        var worst = Double.MAX_VALUE
        for (r in 0..255 step 3) for (g in 0..255 step 3) for (b in 0..255 step 3) {
            val fill = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            worst = minOf(worst, contrastRatio(solidCardBorder(fill), fill))
        }
        assertTrue("worst contrast $worst", worst >= SOLID_BORDER_CONTRAST)
    }

    @Test fun outlineKeepsTheFillHue() {
        for (r in 0..255 step 15) for (g in 0..255 step 15) for (b in 0..255 step 15) {
            val fill = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            val border = solidCardBorder(fill)
            val f = CardColorMath.toHsv(fill)
            val o = CardColorMath.toHsv(border)
            if (f[1] > 0.05f && o[1] > 0.1f) assertTrue("hue drifted for " + Integer.toHexString(fill), hueGap(f[0], o[0]) < 3f)
        }
    }

    @Test fun darkFillGetsALighterOutlineAndLightFillADarkerOne() {
        val dark = 0xFF203040.toInt()
        val light = 0xFFF0E0C0.toInt()
        assertTrue(contrastRatio(solidCardBorder(dark), 0xFFFFFFFF.toInt()) < contrastRatio(dark, 0xFFFFFFFF.toInt()))
        assertTrue(contrastRatio(solidCardBorder(light), 0xFF000000.toInt()) < contrastRatio(light, 0xFF000000.toInt()))
    }

    @Test fun greyFillGetsAGreyOutline() {
        val border = solidCardBorder(0xFF808080.toInt())
        assertEquals((border shr 16) and 0xFF, (border shr 8) and 0xFF)
        assertEquals((border shr 8) and 0xFF, border and 0xFF)
    }

    @Test fun boostedOutlineIsStrongerThanTheOldThreeToOne() {
        assertEquals(3.75, SOLID_BORDER_CONTRAST, 0.0)
        for (fill in listOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF808080.toInt(), 0xFFBBDEFB.toInt(), 0xFFD32F2F.toInt(), 0xFF37474F.toInt())) {
            assertTrue(Integer.toHexString(fill), contrastRatio(solidCardBorder(fill), fill) > 3.0)
        }
    }
}
