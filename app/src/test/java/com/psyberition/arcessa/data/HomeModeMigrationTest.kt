package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home modes after the rename to Minimal, History and Grid, and Grid as the new-install default. */
class HomeModeMigrationTest {
    @Test fun legacyIdsStillReadAsTheSameMode() {
        assertEquals(HomeMode.History, HomeMode.fromId("off"))
        assertEquals(HomeMode.Grid, HomeMode.fromId("free_arrange"))
        assertEquals(HomeMode.Minimal, HomeMode.fromId("minimal"))
        assertEquals(HomeMode.History, HomeMode.fromId(null))
    }

    @Test fun existingUsersKeepTheirMode() {
        for (id in listOf("off", "free_arrange", "minimal")) {
            val plan = HomeModeMigration.plan(migrated = false, savedId = id, newInstall = false)
            assertNull(plan.write)
            assertFalse(plan.firstRun)
        }
        // Never chosen on an existing install: the History page they always had is saved.
        val never = HomeModeMigration.plan(migrated = false, savedId = null, newInstall = false)
        assertEquals(HomeMode.History, never.write)
        assertFalse(never.firstRun)
    }

    @Test fun newInstallsStartInGridWithAFirstRun() {
        val plan = HomeModeMigration.plan(migrated = false, savedId = null, newInstall = true)
        assertEquals(HomeMode.Grid, plan.write)
        assertTrue(plan.firstRun)
        assertEquals(HomeMode.Grid, HomeMode.NEW_INSTALL)
    }

    @Test fun runsOnlyOnce() {
        val plan = HomeModeMigration.plan(migrated = true, savedId = null, newInstall = true)
        assertNull(plan.write)
        assertFalse(plan.firstRun)
    }

    @Test fun newInstallNeedsEmptyPrefsAndNoUpdate() {
        assertTrue(HomeModeMigration.isNewInstall(prefsEmpty = true, firstInstallTime = 5, lastUpdateTime = 5))
        assertFalse(HomeModeMigration.isNewInstall(prefsEmpty = false, firstInstallTime = 5, lastUpdateTime = 5))
        assertFalse(HomeModeMigration.isNewInstall(prefsEmpty = true, firstInstallTime = 5, lastUpdateTime = 9))
    }

    @Test fun firstRunGridSizeFitsTheScreen() {
        assertEquals(GridSpec(4, true, 5), GridSize.firstRunHome(412))
        assertEquals(GridSpec(4, true, 5), GridSize.firstRunHome(360))
        assertEquals(GridSpec(6, true, 5), GridSize.firstRunHome(600))
        assertEquals(GridSpec(8, true, 6), GridSize.firstRunHome(840))
    }

    @Test fun seedPrefersTheDockThenDefaultsThenApps() {
        assertEquals(listOf("a", "b", "dial", "sms"), HomeSeed.pick(listOf("a", "b"), listOf("dial", "a", "sms"), listOf("x"), 4))
        assertEquals(listOf("dial", "x", "y"), HomeSeed.pick(emptyList(), listOf("dial"), listOf("x", "y"), 4))
        assertTrue(HomeSeed.pick(emptyList(), emptyList(), emptyList(), 4).isEmpty())
    }
}
