package com.psyberition.indexium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVisibilityTest {
    private val phone = "com.phone/.Main#1"
    private val mail = "com.mail/.Main#1"
    private val mailAlias = "com.mail/.Compose#1"
    private val maps = "com.maps/.Main#1"
    private val none = LinkState()

    @Test fun encodeDecodeRoundTripsAndIgnoresBlanks() {
        val keys = setOf(mail, phone)
        assertEquals(keys, AppVisibility.decode(AppVisibility.encode(keys)))
        assertEquals(setOf(mail), AppVisibility.decode("\n  $mail \n\n"))
        assertEquals(emptySet<String>(), AppVisibility.decode(null))
        // Stable order, so a rewrite does not churn the saved value.
        assertEquals("$mail\n$phone", AppVisibility.encode(setOf(phone, mail)))
    }

    @Test fun hiddenAppsLeaveTheDrawerAndSearchList() {
        val apps = listOf(phone, mail, maps)
        assertEquals(listOf(phone, maps), AppVisibility.visibleItems(apps, setOf(mail)) { it })
        assertEquals(listOf(mail), AppVisibility.hiddenItems(apps, setOf(mail)) { it })
        // A typed query is applied to the visible list only, so an explicit search cannot find it.
        val visible = AppVisibility.visibleItems(apps, setOf(mail)) { it }
        assertEquals(emptyList<String>(), visible.filter { "mail" in it })
        assertEquals(listOf(phone), visible.filter { "phone" in it })
    }

    @Test fun hiddenAndVisibleKeepOrder() {
        val apps = listOf(phone, mail, mailAlias, maps)
        val hidden = setOf(mail, mailAlias)
        assertEquals(listOf(phone, maps), AppVisibility.visibleItems(apps, hidden) { it })
        assertEquals(listOf(mail, mailAlias), AppVisibility.hiddenItems(apps, hidden) { it })
    }

    @Test fun excludeFromHistoryDoesNotHideTheApp() {
        val apps = listOf(phone, mail)
        assertEquals(apps, AppVisibility.visibleItems(apps, emptySet()) { it })
        assertTrue(AppVisibility.hiddenItems(apps, emptySet()) { it }.isEmpty())
        assertFalse(AppVisibility.recordsHistory(ItemKeys.APP + mail, emptySet(), setOf(mail)))
    }

    @Test fun hiddenAppIsOutOfHistoryWithoutTheExcludeFlag() {
        assertFalse(AppVisibility.recordsHistory(ItemKeys.APP + mail, hidden = setOf(mail), excluded = emptySet()))
        assertTrue(AppVisibility.recordsHistory(ItemKeys.APP + phone, hidden = setOf(mail), excluded = emptySet()))
        assertTrue(AppVisibility.recordsHistory("contact:alex", hidden = setOf(mail), excluded = setOf(mail)))
    }

    @Test fun unhidingDoesNotClearASeparateExclude() {
        // The exclude set is left as the user set it. Unhiding only empties the hidden set.
        val excluded = setOf(mail)
        assertFalse(AppVisibility.recordsHistory(ItemKeys.APP + mail, hidden = emptySet(), excluded = excluded))
    }

    @Test fun unhidingRecordsAgainWhenTheAppWasNotExcluded() {
        assertTrue(AppVisibility.recordsHistory(ItemKeys.APP + mail, hidden = emptySet(), excluded = emptySet()))
    }

    @Test fun hidingPurgesTheAppAndItsShortcutsOnlyWhenThePackageIsFullyHidden() {
        val dm = "shortcut:com.mail/dm-alex#1"
        val stored = listOf(ItemKeys.APP + mail, dm, ItemKeys.APP + maps, "contact:alex")
        assertEquals(
            listOf(ItemKeys.APP + maps, "contact:alex"),
            AppVisibility.purgeOnHide(stored, ItemKeys.APP + mail, "com.mail", packageFullyHidden = true, none),
        )
        // The other mail activity is still visible, so its shortcuts stay.
        assertEquals(
            listOf(dm, ItemKeys.APP + maps, "contact:alex"),
            AppVisibility.purgeOnHide(stored, ItemKeys.APP + mail, "com.mail", packageFullyHidden = false, none),
        )
    }

    @Test fun historyAndDockDropHiddenAppsButTheDockKeepsExcludedOnes() {
        val keys = listOf(ItemKeys.APP + mail, ItemKeys.APP + maps, "contact:alex", "shortcut:com.mail/dm#1")
        assertEquals(
            listOf("contact:alex"),
            AppVisibility.historyKeys(keys, hidden = setOf(mail), excluded = setOf(maps), concealedPackages = setOf("com.mail")),
        )
        assertEquals(
            listOf(ItemKeys.APP + maps, "contact:alex"),
            AppVisibility.dockKeys(keys, hidden = setOf(mail), concealedPackages = setOf("com.mail")),
        )
        // Excluding maps from history does not take it off the dock.
        assertEquals(keys, AppVisibility.dockKeys(keys, hidden = emptySet()))
    }

    @Test fun fullyHiddenPackageNeedsEveryActivityHidden() {
        val rows = listOf("com.mail" to mail, "com.mail" to mailAlias, "com.phone" to phone)
        assertEquals(emptySet<String>(), AppVisibility.fullyHiddenPackages(rows, setOf(mail)))
        assertEquals(setOf("com.mail"), AppVisibility.fullyHiddenPackages(rows, setOf(mail, mailAlias)))
        assertEquals(emptySet<String>(), AppVisibility.fullyHiddenPackages(rows, emptySet()))
    }

    @Test fun reinstallOfTheSameActivityStaysHiddenAndAMissingKeyShowsNothing() {
        val hidden = AppVisibility.decode(AppVisibility.encode(setOf(mail)))
        val reinstalled = listOf(phone, mail)
        assertEquals(listOf(phone), AppVisibility.visibleItems(reinstalled, hidden) { it })
        assertEquals(listOf(mail), AppVisibility.hiddenItems(reinstalled, hidden) { it })
        // Uninstalled and not back yet: the stored key matches no card and does not crash.
        assertEquals(listOf(phone), AppVisibility.visibleItems(listOf(phone), setOf("com.gone/.Main#1")) { it })
        assertTrue(AppVisibility.hiddenItems(listOf(phone), setOf("com.gone/.Main#1")) { it }.isEmpty())
    }

    @Test fun pendingDropsAreNotRestoredWhenHistoryFinishesLoading() {
        val saved = listOf(ItemKeys.APP + mail, "shortcut:com.mail/dm#1", ItemKeys.APP + maps)
        val kept = saved.filter { AppVisibility.keepsAfterPending(it, exact = setOf(ItemKeys.APP + mail), shortcutPackages = setOf("com.mail")) }
        assertEquals(listOf(ItemKeys.APP + maps), kept)
        assertEquals("com.mail", AppVisibility.shortcutPackage("shortcut:com.mail/dm#1"))
        assertEquals(null, AppVisibility.shortcutPackage(ItemKeys.APP + mail))
    }

    @Test fun historyPageStillHidesFavoritesAndThenHiddenApps() {
        val stored = listOf(ItemKeys.APP + mail, ItemKeys.APP + phone, "contact:alex")
        val page = History.historyPageKeys(stored, none, favorites = listOf(ItemKeys.APP + phone), showFavorites = false)
        assertEquals(listOf("contact:alex"), AppVisibility.historyKeys(page, hidden = setOf(mail), excluded = emptySet()))
    }
}
