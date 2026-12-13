package com.psyberition.indexium.data

import com.psyberition.indexium.ui.AppInfo
import com.psyberition.indexium.data.IconStyle
import com.psyberition.indexium.ui.SettingId
import com.psyberition.indexium.ui.buildSettingEntries
import com.psyberition.indexium.ui.settingInfoText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingAvailabilityTest {
    private fun reason(sdk: Int, target: Int, width: Int) =
        SettingAvailability.forcePortraitUnavailableReason(DeviceProfile(sdk, target, width))

    @Test fun forcePortraitWorksOnPhones() {
        assertNull(reason(sdk = 36, target = 36, width = 411))
        assertNull(reason(sdk = 36, target = 36, width = 599))
        // Folded foldable: outer screen is phone-sized.
        assertNull(reason(sdk = 37, target = 36, width = 360))
    }

    @Test fun forcePortraitIsIgnoredOnLargeScreensFromAndroid16() {
        assertNotNull(reason(sdk = 36, target = 36, width = 600))
        assertNotNull(reason(sdk = 37, target = 36, width = 840))
    }

    @Test fun olderAndroidOrOlderTargetKeepsTheLock() {
        assertNull(reason(sdk = 35, target = 36, width = 800))
        assertNull(reason(sdk = 36, target = 35, width = 800))
    }

    @Test fun foldUnfoldSwitchesTheState() {
        val folded = reason(sdk = 36, target = 36, width = 373)
        val unfolded = reason(sdk = 36, target = 36, width = 690)
        assertNull(folded)
        assertNotNull(unfolded)
        // Folding again brings the setting back.
        assertNull(reason(sdk = 36, target = 36, width = 373))
    }

    @Test fun reasonIsPlainWords() {
        val r = reason(sdk = 36, target = 36, width = 800)!!
        assertTrue(r.startsWith("Android 16 and newer"))
        assertTrue(r.contains("portrait"))
    }

    @Test fun forYouStyleNeedsAndroid12() {
        assertNotNull(SettingAvailability.forYouStyleUnavailableReason(30))
        assertNotNull(SettingAvailability.forYouStyleUnavailableReason(26))
        assertNull(SettingAvailability.forYouStyleUnavailableReason(31))
        assertNull(SettingAvailability.forYouStyleUnavailableReason(36))
    }

    @Test fun infoPanelStartsWithDisabledForYourDevice() {
        val text = settingInfoText("Lock to portrait", "Because of Android.")
        assertEquals("Disabled for your device.\nBecause of Android.\n\nLock to portrait", text)
        assertEquals("Lock to portrait", settingInfoText("Lock to portrait", null))
        assertEquals("Disabled for your device.\nBecause of Android.", settingInfoText(null, "Because of Android."))
    }

    @Test fun forcePortraitRowCarriesTheReasonAndKeepsItsValue() {
        val app = AppInfo("Indexium Launcher", "1.1.0", 33, "com.psyberition.indexium")
        val why = reason(sdk = 36, target = 36, width = 800)
        val rows = buildSettingEntries(
            isDefaultLauncher = true, iconPackLabel = "System icons", style = IconStyle(), app = app,
            forcePortrait = true, forcePortraitUnavailableReason = why,
        )
        val row = rows.first { it.id == SettingId.ForcePortrait }
        assertEquals(why, row.unavailableReason)
        assertTrue(row.unavailable)
        assertTrue(row.checked) // stored value untouched
        val normal = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System icons", style = IconStyle(), app = app)
            .first { it.id == SettingId.ForcePortrait }
        assertFalse(normal.unavailable)
        assertNull(normal.unavailableReason)
    }
}
