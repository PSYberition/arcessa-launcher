package com.psyberition.arcessa

import com.psyberition.arcessa.data.SurfaceStyle
import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.SettingKind
import com.psyberition.arcessa.ui.buildSettingEntries
import com.psyberition.arcessa.ui.palette
import com.psyberition.arcessa.ui.withBorder
import com.psyberition.arcessa.ui.customSurfacePalette
import com.psyberition.arcessa.ui.solidCardBorder
import com.psyberition.arcessa.ui.SOLID_BORDER_CONTRAST
import com.psyberition.arcessa.data.contrastRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.psyberition.arcessa.ui.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Border toggle: an outline independent of the surface style, off by default; Transparent has no fill and no outline. */
class SurfaceBorderTest {
    private val styles = listOf(SurfaceStyle.Dark, SurfaceStyle.Transparent, SurfaceStyle.Custom)

    @Test fun transparentHasNoFillAndNoOutlineOfItsOwn() {
        val t = SurfaceStyle.Transparent.palette
        assertEquals(0f, t.fill.alpha, 0f)
        assertNull(t.border)
        assertEquals("No fill", SurfaceStyle.Transparent.description)
    }

    @Test fun noSurfaceStyleDrawsAnOutlineByItself() {
        for (style in styles) assertNull("$style", style.palette.border)
    }

    @Test fun borderOffLeavesEveryStyleWithoutAnOutline() {
        for (style in styles) assertNull("$style", style.palette.withBorder(false).border)
    }

    @Test fun borderOnOutlinesSeeThroughStylesInTheirTextColourAt35Percent() {
        for (style in listOf(SurfaceStyle.Dark, SurfaceStyle.Transparent)) {
            val base = style.palette
            val bordered = base.withBorder(true)
            val border = bordered.border
            assertNotNull("$style", border)
            assertEquals("$style", 0.35f, border!!.alpha, 0.001f)
            assertEquals("$style", base.content.copy(alpha = 1f), border.copy(alpha = 1f))
            // Nothing else about the style changes.
            assertEquals(base.copy(border = border), bordered)
        }
        // Transparent with Border on: still no fill, but outlined.
        assertEquals(0f, SurfaceStyle.Transparent.palette.withBorder(true).fill.alpha, 0f)
    }

    @Test fun borderOnOutlinesAnOpaqueCustomSurfaceWithAShadeOfItsFill() {
        for (color in listOf(0xFF37474F.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt(), 0xFFE53935.toInt())) {
            val base = customSurfacePalette(color)
            val border = base.withBorder(true).border
            assertNotNull(border)
            assertEquals(1f, border!!.alpha, 0f)
            assertEquals(Color(solidCardBorder(color)), border)
            assertTrue(contrastRatio(border.toArgb(), color) >= SOLID_BORDER_CONTRAST)
            assertNull(base.withBorder(false).border)
        }
    }

    @Test fun theBorderToggleSitsRightAfterSurfaceStyleAndIsOffByDefault() {
        assertEquals("surface_border", SurfaceStyle.PREF_BORDER)
        val all = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System", style = com.psyberition.arcessa.data.IconStyle(), app = AppInfo("Arcessa", "1.0", 1L, "com.psyberition.arcessa"))
        val ids = all.map { it.id }
        // The list runs bottom-up, so the row just after Surface style on screen is listed just before it..
        val border = ids.indexOf(SettingId.SurfaceBorder)
        assertEquals(ids.indexOf(SettingId.SurfaceStyle) + 1, border)
        assertEquals(SettingKind.Toggle, all[border].kind)
        assertFalse(all[border].checked)
        val on = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System", style = com.psyberition.arcessa.data.IconStyle(), app = AppInfo("Arcessa", "1.0", 1L, "com.psyberition.arcessa"), surfaceBorder = true)
        assertTrue(on.first { it.id == SettingId.SurfaceBorder }.checked)
    }
}
