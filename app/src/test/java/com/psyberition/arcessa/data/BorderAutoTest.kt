package com.psyberition.arcessa.data

import com.psyberition.arcessa.ui.TriToggleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Area Border Auto (#101) and the three-position toggle (#102). */
class BorderAutoTest {
    private val hidden = emptySet<String>()

    @Test fun unsetAndStoredAutoAreAutoAndSavedOnOffAreKept() {
        // Fresh install / never touched: missing = Auto.
        assertNull(SurfaceArea.parseBorder(null))
        // Picked Auto is saved as "auto".
        assertNull(SurfaceArea.parseBorder(SurfaceArea.BORDER_AUTO))
        // Explicit choices already saved stay.
        assertEquals(true, SurfaceArea.parseBorder(true))
        assertEquals(false, SurfaceArea.parseBorder(false))
    }

    @Test fun autoFollowsGeneralThroughTheExistingFallback() {
        for (general in listOf(true, false)) {
            val auto = SurfaceChoices(generalBorder = general, areas = mapOf(SurfaceArea.Dock to AreaSurface(border = null)))
            assertEquals(general, auto.resolve(SurfaceArea.Dock).border)
            val on = SurfaceChoices(generalBorder = general, areas = mapOf(SurfaceArea.Dock to AreaSurface(border = true)))
            assertTrue(on.resolve(SurfaceArea.Dock).border)
            val off = SurfaceChoices(generalBorder = general, areas = mapOf(SurfaceArea.Dock to AreaSurface(border = false)))
            assertFalse(off.resolve(SurfaceArea.Dock).border)
        }
    }

    @Test fun exportAndImportCarryAutoAndOlderFilesImportCleanly() {
        val key = SurfaceArea.Home.borderKey
        val exported = SettingsBackup.exportable(SettingsBackup.MAIN, mapOf(key to SettingsBackup.Value.S("auto"), "surface_border_dock" to SettingsBackup.Value.B(false)), hidden)
        assertEquals(SettingsBackup.Value.S("auto"), exported[key])
        // Auto is accepted on import; other text is not.
        assertTrue(SettingsBackup.accepts(SettingsBackup.MAIN, key, SettingsBackup.Value.S("auto")))
        assertTrue(SettingsBackup.accepts(SettingsBackup.MAIN, key, SettingsBackup.Value.B(true)))
        assertFalse(SettingsBackup.accepts(SettingsBackup.MAIN, key, SettingsBackup.Value.S("yes")))
        assertFalse(SettingsBackup.accepts(SettingsBackup.MAIN, "surface_border", SettingsBackup.Value.S("auto")))
        // Importing Auto over a saved On sets Auto.
        val plan = SettingsBackup.plan(SettingsBackup.MAIN, mapOf(key to SettingsBackup.Value.B(true)), mapOf(key to SettingsBackup.Value.S("auto")), hidden)
        assertEquals(SettingsBackup.Value.S("auto"), plan[key])
        // An older file with a saved Off keeps it.
        val older = SettingsBackup.plan(SettingsBackup.MAIN, emptyMap(), mapOf(key to SettingsBackup.Value.B(false)), hidden)
        assertEquals(SettingsBackup.Value.B(false), older[key])
        // An older file without the key leaves the current value, which for an untouched area is Auto.
        assertFalse(key in SettingsBackup.plan(SettingsBackup.MAIN, emptyMap(), mapOf("surface_style" to SettingsBackup.Value.S("Dark")), hidden))
        val text = SettingsBackup.encode(SettingsBackup.Backup("1", mapOf(SettingsBackup.MAIN to mapOf(key to SettingsBackup.Value.S("auto")))))
        assertEquals(SettingsBackup.Value.S("auto"), SettingsBackup.decode(text)!!.files[SettingsBackup.MAIN]!![key])
    }

    @Test fun theTogglePutsAutoInTheCentreAndMirrorsTheEnds() {
        assertEquals(0, TriToggleRules.position(false, mirrored = false))
        assertEquals(1, TriToggleRules.position(null, mirrored = false))
        assertEquals(2, TriToggleRules.position(true, mirrored = false))
        assertEquals(2, TriToggleRules.position(false, mirrored = true))
        assertEquals(1, TriToggleRules.position(null, mirrored = true))
        assertEquals(0, TriToggleRules.position(true, mirrored = true))
        for (m in listOf(false, true)) for (v in listOf(null, true, false)) {
            assertEquals(v, TriToggleRules.value(TriToggleRules.position(v, m), m))
        }
        assertNull(TriToggleRules.value(1, false))
        assertEquals(false, TriToggleRules.value(-3, false))
        assertEquals(true, TriToggleRules.value(7, false))
    }
}
