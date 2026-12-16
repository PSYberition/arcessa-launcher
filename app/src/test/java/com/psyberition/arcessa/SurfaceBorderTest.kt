package com.psyberition.arcessa

import com.psyberition.arcessa.data.SurfaceStyle
import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.SettingKind
import com.psyberition.arcessa.ui.buildSettingEntries
import com.psyberition.arcessa.ui.palette
import com.psyberition.arcessa.ui.withBorder
import com.psyberition.arcessa.ui.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Border toggle: an outline independent of the surface style, off by default; Transparent has no fill and no outline. */
class SurfaceBorderTest {
    private val styles = listOf(SurfaceStyle.Amoled, SurfaceStyle.Dark, SurfaceStyle.Transparent, SurfaceStyle.Light, SurfaceStyle.Flashbang)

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

    @Test fun borderOnOutlinesEveryStyleInItsTextColourAt35Percent() {
        for (style in styles) {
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

    @Test fun theBorderToggleSitsRightAfterSurfaceStyleAndIsOffByDefault() {
        assertEquals("surface_border", SurfaceStyle.PREF_BORDER)
        val all = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System", style = com.psyberition.arcessa.data.IconStyle(), app = AppInfo("Arcessa", "1.0", 1L, "com.psyberition.arcessa"))
        val ids = all.map { it.id }
        // The list runs bottom-up, so the row just after Surface style on screen is listed just before it..
        val border = ids.indexOf(SettingId.SurfaceBorder)
        assertEquals(ids.indexOf(SettingId.SurfaceStyle) - 1, border)
        assertEquals(SettingKind.Toggle, all[border].kind)
        assertFalse(all[border].checked)
        val on = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System", style = com.psyberition.arcessa.data.IconStyle(), app = AppInfo("Arcessa", "1.0", 1L, "com.psyberition.arcessa"), surfaceBorder = true)
        assertTrue(on.first { it.id == SettingId.SurfaceBorder }.checked)
    }
}
