package com.psyberition.arcessa.data

import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.SettingKind
import com.psyberition.arcessa.ui.AppInfo
import com.psyberition.arcessa.data.IconStyle
import com.psyberition.arcessa.ui.buildSettingEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenAppsLockTest {
    private val app = AppInfo("Arcessa Launcher", "1.3.2", 39, "com.psyberition.arcessa")

    @Test fun lockOnlyAppliesWhenOnAndTheDeviceHasAScreenLock() {
        assertFalse(HiddenAppsLock.lockActive(settingOn = false, deviceSecure = true))
        assertFalse(HiddenAppsLock.lockActive(settingOn = false, deviceSecure = false))
        assertTrue(HiddenAppsLock.lockActive(settingOn = true, deviceSecure = true))
        // Removing the screen lock stops the lock applying, so the list stays reachable.
        assertFalse(HiddenAppsLock.lockActive(settingOn = true, deviceSecure = false))
    }

    @Test fun listShowsOnlyWhenUnlockedOrUnlockedByTheSetting() {
        assertTrue(HiddenAppsLock.canShow(settingOn = false, deviceSecure = true, unlocked = false))
        assertFalse(HiddenAppsLock.canShow(settingOn = true, deviceSecure = true, unlocked = false))
        assertTrue(HiddenAppsLock.canShow(settingOn = true, deviceSecure = true, unlocked = true))
        assertTrue(HiddenAppsLock.canShow(settingOn = true, deviceSecure = false, unlocked = false))
    }

    @Test fun noScreenLockDisablesTheSettingWithTheReason() {
        assertNull(HiddenAppsLock.unavailableReason(deviceSecure = true))
        assertEquals("No screen lock is set up on this device", HiddenAppsLock.unavailableReason(deviceSecure = false))
    }

    @Test fun combinedPromptFromAndroid11() {
        assertFalse(HiddenAppsLock.usesCombinedAuthenticators(26))
        assertFalse(HiddenAppsLock.usesCombinedAuthenticators(29))
        assertTrue(HiddenAppsLock.usesCombinedAuthenticators(30))
        assertTrue(HiddenAppsLock.usesCombinedAuthenticators(36))
    }

    @Test fun settingRowIsOffByDefaultAndNextToHiddenApps() {
        val rows = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System icons", style = IconStyle(), app = app)
        val row = rows.first { it.id == SettingId.HiddenAppsLock }
        assertEquals("Require screen lock for hidden apps", row.title)
        assertEquals(SettingKind.Toggle, row.kind)
        assertFalse(row.checked)
        assertFalse(row.unavailable)
        val ids = rows.map { it.id }
        assertEquals(ids.indexOf(SettingId.HiddenApps) + 1, ids.indexOf(SettingId.HiddenAppsLock))

        val disabled = buildSettingEntries(
            isDefaultLauncher = true, iconPackLabel = "System icons", style = IconStyle(), app = app,
            hiddenAppsLock = true,
            hiddenAppsLockUnavailableReason = HiddenAppsLock.unavailableReason(deviceSecure = false),
        ).first { it.id == SettingId.HiddenAppsLock }
        assertTrue(disabled.unavailable)
        assertTrue(disabled.checked) // stored value untouched
    }
}
