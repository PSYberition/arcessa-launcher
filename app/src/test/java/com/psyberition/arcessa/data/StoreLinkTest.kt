package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #85: System > Updates links to the store page picked by flavor, refined by the installer only for GitHub builds. */
class StoreLinkTest {
    @Test fun storeBuildsAlwaysLinkToTheirOwnStore() {
        for (installer in listOf(null, "com.android.vending", "org.fdroid.fdroid", "dev.imranr.obtainium")) {
            assertEquals(installer, StorePage.Play, StoreLink.page("Play", installer))
            assertEquals(installer, StorePage.Fdroid, StoreLink.page("F-Droid", installer))
        }
        assertFalse(StoreLink.usesInstaller("Play"))
        assertFalse(StoreLink.usesInstaller("F-Droid"))
    }

    @Test fun githubBuildFollowsTheInstallerAndFallsBackToReleases() {
        assertTrue(StoreLink.usesInstaller("GitHub"))
        assertEquals(StorePage.Play, StoreLink.page("GitHub", "com.android.vending"))
        assertEquals(StorePage.Fdroid, StoreLink.page("GitHub", "org.fdroid.fdroid"))
        assertEquals(StorePage.Fdroid, StoreLink.page("GitHub", "org.fdroid.basic"))
        assertEquals(StorePage.Github, StoreLink.page("GitHub", "dev.imranr.obtainium"))
        assertEquals(StorePage.Github, StoreLink.page("GitHub", "com.google.android.packageinstaller"))
        assertEquals(StorePage.Github, StoreLink.page("GitHub", null))
    }

    @Test fun demoBuildLinksToGithubReleases() {
        assertEquals(StorePage.Github, StoreLink.page("Demo", "com.android.vending"))
    }

    @Test fun linksUseThePublishedPackageAndPlayFallsBackToTheWeb() {
        assertEquals(
            listOf("market://details?id=com.psyberition.arcessa", "https://play.google.com/store/apps/details?id=com.psyberition.arcessa"),
            StoreLink.urls(StorePage.Play),
        )
        assertEquals(listOf("https://f-droid.org/packages/com.psyberition.arcessa/"), StoreLink.urls(StorePage.Fdroid))
        assertEquals(listOf("https://github.com/PSYberition/arcessa-launcher/releases/latest"), StoreLink.urls(StorePage.Github))
        for (page in StorePage.entries) assertTrue(page.failureToast.isNotBlank())
    }
}
