package com.psyberition.arcessa.data

import com.psyberition.arcessa.ui.AppInfo
import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.SettingKind
import com.psyberition.arcessa.ui.buildSettingEntries
import com.psyberition.arcessa.ui.filterSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenAppsLockTest {
    private val app = AppInfo("Arcessa Launcher", "1.4.0", 41, "com.psyberition.arcessa")
    private val none = HiddenLockMode.None
    private val device = HiddenLockMode.Device
    private val pin = HiddenLockMode.Pin

    // ---- Which lock applies ----

    @Test fun noLockIsTheDefaultAndNeverApplies() {
        assertFalse(HiddenAppsLock.lockActive(none, deviceSecure = true, pinSet = true))
        assertEquals(none, HiddenAppsLock.effectiveMode(none, deviceSecure = false, pinSet = false))
    }

    @Test fun deviceLockOnlyAppliesWhileThePhoneHasAScreenLock() {
        assertEquals(device, HiddenAppsLock.effectiveMode(device, deviceSecure = true, pinSet = false))
        // Removing the screen lock stops the lock applying, so the list stays reachable.
        assertEquals(none, HiddenAppsLock.effectiveMode(device, deviceSecure = false, pinSet = false))
    }

    @Test fun customPinOnlyAppliesWhileAPinIsSaved() {
        assertEquals(pin, HiddenAppsLock.effectiveMode(pin, deviceSecure = false, pinSet = true))
        // A restored backup has the mode choice at most, never the PIN.
        assertEquals(none, HiddenAppsLock.effectiveMode(pin, deviceSecure = true, pinSet = false))
    }

    @Test fun listShowsOnlyWhenNoLockAppliesOrItWasUnlockedThisVisit() {
        assertTrue(HiddenAppsLock.canShow(none, true, false, unlocked = false))
        assertFalse(HiddenAppsLock.canShow(device, true, false, unlocked = false))
        assertTrue(HiddenAppsLock.canShow(device, true, false, unlocked = true))
        assertFalse(HiddenAppsLock.canShow(pin, false, true, unlocked = false))
        assertTrue(HiddenAppsLock.canShow(pin, false, true, unlocked = true))
        assertTrue(HiddenAppsLock.canShow(device, deviceSecure = false, pinSet = false, unlocked = false))
    }

    // ---- Transitions ----

    @Test fun settingAFirstLockAsksForNothing() {
        assertEquals(LockPlan(LockStep.Apply), HiddenAppsLock.plan(none, device, deviceSecure = true))
        assertEquals(LockPlan(LockStep.Apply, askNewPin = true), HiddenAppsLock.plan(none, pin, deviceSecure = false))
        assertEquals(LockPlan(LockStep.NoChange), HiddenAppsLock.plan(none, none, deviceSecure = true))
    }

    @Test fun switchingAwayFromALockAsksForTheCurrentLock() {
        assertEquals(LockPlan(LockStep.VerifyThenApply), HiddenAppsLock.plan(device, none, deviceSecure = true))
        assertEquals(LockPlan(LockStep.VerifyThenApply), HiddenAppsLock.plan(pin, none, deviceSecure = false))
        assertEquals(LockPlan(LockStep.VerifyThenApply), HiddenAppsLock.plan(pin, device, deviceSecure = true))
        assertEquals(LockPlan(LockStep.VerifyThenApply, askNewPin = true), HiddenAppsLock.plan(device, pin, deviceSecure = true))
    }

    @Test fun changingThePinAsksForTheCurrentLockThenANewPin() {
        assertEquals(LockPlan(LockStep.VerifyThenApply, askNewPin = true), HiddenAppsLock.plan(pin, pin, deviceSecure = false))
    }

    @Test fun pickingTheCurrentDeviceOrNoLockChangesNothing() {
        assertEquals(LockPlan(LockStep.NoChange), HiddenAppsLock.plan(device, device, deviceSecure = true))
    }

    @Test fun deviceWithoutAScreenLockSendsTheUserToSetOneUp() {
        for (current in HiddenLockMode.entries) {
            assertEquals(LockPlan(LockStep.SetUpDeviceLock), HiddenAppsLock.plan(current, device, deviceSecure = false))
        }
    }

    // ---- The old setting ----

    @Test fun oldDeviceLockSettingBecomesTheDeviceLock() {
        assertEquals(device, HiddenAppsLock.initialMode(stored = null, legacyDeviceLockOn = true))
        assertEquals(none, HiddenAppsLock.initialMode(stored = null, legacyDeviceLockOn = false))
    }

    @Test fun aSavedChoiceBeatsTheOldSetting() {
        assertEquals(none, HiddenAppsLock.initialMode(stored = "none", legacyDeviceLockOn = true))
        assertEquals(pin, HiddenAppsLock.initialMode(stored = "pin", legacyDeviceLockOn = true))
        // An unknown saved value (a future version) falls back like a missing one.
        assertEquals(none, HiddenAppsLock.initialMode(stored = "face", legacyDeviceLockOn = false))
    }

    @Test fun modesRoundTripThroughTheirStoredNames() {
        for (mode in HiddenLockMode.entries) assertEquals(mode, HiddenLockMode.fromStored(mode.stored))
        assertNull(HiddenLockMode.fromStored(null))
    }

    @Test fun combinedPromptFromAndroid11() {
        assertFalse(HiddenAppsLock.usesCombinedAuthenticators(26))
        assertFalse(HiddenAppsLock.usesCombinedAuthenticators(29))
        assertTrue(HiddenAppsLock.usesCombinedAuthenticators(30))
        assertTrue(HiddenAppsLock.usesCombinedAuthenticators(36))
    }

    // ---- Settings ----

    private fun rows() = buildSettingEntries(isDefaultLauncher = true, iconPackLabel = "System icons", style = IconStyle(), app = app)

    @Test fun theOldScreenLockRowIsGone() {
        assertFalse(rows().any { it.title.contains("Require screen lock") || it.id == "hidden_apps_lock" })
    }

    @Test fun unhideAllLivesOnTheHiddenAppsPageNotInSettings() {
        assertFalse(rows().any { it.id == "unhide_all" || it.title == "Unhide all apps" })
        // Searching for it still leads to the Hidden apps row, where the page offers it.
        val top = filterSettings(rows(), "unhide all").first { it.kind != SettingKind.Header }
        assertEquals(SettingId.HiddenApps, top.id)
    }

    @Test fun lockPinAndHiddenSearchesPutHiddenAppsFirst() {
        for (query in listOf("lock", "pin", "hidden", "Lock", "PIN")) {
            val top = filterSettings(rows(), query).first { it.kind != SettingKind.Header }
            assertEquals("query $query", SettingId.HiddenApps, top.id)
        }
    }

    @Test fun otherSearchesKeepTheirOrder() {
        val ids = filterSettings(rows(), "portrait").map { it.id }
        assertEquals(listOf(SettingId.ForcePortrait), ids)
    }

    @Test fun factoryResetAsksForTheLockOnlyWhenOneApplies() {
        // None: unchanged.
        assertFalse(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.None, deviceSecure = true, pinSet = false))
        assertFalse(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.None, deviceSecure = false, pinSet = false))
        // Device lock, and the phone has a screen lock.
        assertTrue(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.Device, deviceSecure = true, pinSet = false))
        // Device lock chosen, but the phone lost its screen lock: the lock no longer applies.
        assertFalse(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.Device, deviceSecure = false, pinSet = false))
        // Custom PIN, with or without a screen lock on the phone.
        assertTrue(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.Pin, deviceSecure = true, pinSet = true))
        assertTrue(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.Pin, deviceSecure = false, pinSet = true))
        // Custom PIN chosen but no PIN saved (restored backup): no lock applies.
        assertFalse(HiddenAppsLock.factoryResetNeedsLock(HiddenLockMode.Pin, deviceSecure = true, pinSet = false))
    }

    @Test fun unhideAllAsksForALockThatApplies() {
        // No lock: the confirm dialog is enough.
        assertFalse(HiddenAppsLock.unhideAllNeedsLock(HiddenLockMode.None, deviceSecure = true, pinSet = false))
        // Device lock or Custom PIN applies: ask for it, even though the page is already open.
        assertTrue(HiddenAppsLock.unhideAllNeedsLock(HiddenLockMode.Device, deviceSecure = true, pinSet = false))
        assertTrue(HiddenAppsLock.unhideAllNeedsLock(HiddenLockMode.Pin, deviceSecure = false, pinSet = true))
        // A lock that no longer applies (screen lock removed, PIN missing) asks nothing.
        assertFalse(HiddenAppsLock.unhideAllNeedsLock(HiddenLockMode.Device, deviceSecure = false, pinSet = false))
        assertFalse(HiddenAppsLock.unhideAllNeedsLock(HiddenLockMode.Pin, deviceSecure = true, pinSet = false))
    }

    @Test fun forgotPinHintOnlyForACustomPinWithNoScreenLock() {
        val hint = "Forgot your PIN? Clear Arcessa's storage in Android Settings > Apps > Arcessa > Storage."
        assertEquals(hint, HiddenAppsLock.factoryResetForgotPinHint(HiddenLockMode.Pin, deviceSecure = false, pinSet = true))
        assertNull(HiddenAppsLock.factoryResetForgotPinHint(HiddenLockMode.Pin, deviceSecure = true, pinSet = true))
        assertNull(HiddenAppsLock.factoryResetForgotPinHint(HiddenLockMode.Device, deviceSecure = true, pinSet = false))
        assertNull(HiddenAppsLock.factoryResetForgotPinHint(HiddenLockMode.None, deviceSecure = false, pinSet = false))
        assertNull(HiddenAppsLock.factoryResetForgotPinHint(HiddenLockMode.Pin, deviceSecure = false, pinSet = false))
    }

    @Test fun forgotPinNoteNoLongerPointsAtFactoryReset() {
        assertFalse(HiddenAppsLock.FORGOT_PIN_NOTE.contains("Factory reset"))
        assertTrue(HiddenAppsLock.FORGOT_PIN_NOTE.contains("Storage"))
    }
}
