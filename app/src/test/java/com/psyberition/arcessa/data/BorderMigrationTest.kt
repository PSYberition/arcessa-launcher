package com.psyberition.arcessa.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The one-time Border migration: existing Transparent users keep their outline; everyone else starts with Border off. */
class BorderMigrationTest {
    @Test fun anExistingTransparentUserGetsBorderOn() {
        assertTrue(SurfaceStyle.migrateBorder(borderSaved = null, storedStyle = "Transparent"))
    }

    @Test fun anExistingUserOnAnotherStyleKeepsBorderOff() {
        for (style in listOf("Amoled", "Dark", "Light", "Flashbang", "ForYou")) {
            assertFalse(style, SurfaceStyle.migrateBorder(borderSaved = null, storedStyle = style))
        }
    }

    @Test fun aFreshInstallKeepsBorderOff() {
        assertFalse(SurfaceStyle.migrateBorder(borderSaved = null, storedStyle = null))
    }

    @Test fun anAlreadySetBorderIsNeverOverridden() {
        // Even a Transparent user who turned Border off keeps it off.
        assertFalse(SurfaceStyle.migrateBorder(borderSaved = false, storedStyle = "Transparent"))
        assertFalse(SurfaceStyle.migrateBorder(borderSaved = false, storedStyle = "Dark"))
        assertTrue(SurfaceStyle.migrateBorder(borderSaved = true, storedStyle = "Dark"))
        assertTrue(SurfaceStyle.migrateBorder(borderSaved = true, storedStyle = null))
        // After the migration writes its result, a later switch to Transparent does not turn Border on.
        val written = SurfaceStyle.migrateBorder(borderSaved = null, storedStyle = "Dark")
        assertFalse(SurfaceStyle.migrateBorder(borderSaved = written, storedStyle = "Transparent"))
    }
}
