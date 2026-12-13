package com.psyberition.indexium.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** The github build compiles the pass-through hooks, so demo filtering never applies there. */
class DemoModeTest {
    @Test fun normalBuildDoesNotFilterOrFake() {
        assertTrue(DemoMode.readsDeviceContacts)
        assertFalse(DemoMode.blocksShortcuts)
        assertFalse(DemoMode.contactsOnByDefault)
        val apps = listOf(SearchApp("com.example.personal", "Personal", SearchLaunch.DeepLink("https://example.com/{q}")))
        assertSame(apps, DemoMode.filterSearchApps(apps))
        val suggested = setOf("com.example.personal")
        assertSame(suggested, DemoMode.initialSearchPackages(listOf("com.android.chrome"), suggested))
    }
}
