package com.psyberition.indexium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NewAppsTest {
    private val mail = "com.mail#0"
    private val chat = "com.chat#0"
    private val maps = "com.maps#0"

    @Test fun firstCheckRemembersEverythingAndAddsNothing() {
        assertTrue(NewApps.newPackageIds(null, setOf(mail, chat)).isEmpty())
        assertEquals(setOf(mail, chat), NewApps.nextSeen(null, setOf(mail, chat)))
    }

    @Test fun aPackageNotSeenBeforeIsNew() {
        assertEquals(listOf(maps), NewApps.newPackageIds(setOf(mail, chat), setOf(mail, chat, maps)))
    }

    @Test fun updatesOfKnownPackagesAreNotNew() {
        assertTrue(NewApps.newPackageIds(setOf(mail, chat), setOf(mail, chat)).isEmpty())
    }

    @Test fun severalNewPackagesComeBackSorted() {
        assertEquals(listOf(chat, maps), NewApps.newPackageIds(setOf(mail), setOf(mail, maps, chat)))
    }

    @Test fun anUninstalledPackageIsForgottenSoReinstallingItIsNew() {
        val afterUninstall = NewApps.nextSeen(setOf(mail, chat), setOf(mail))
        assertEquals(setOf(mail), afterUninstall)
        assertEquals(listOf(chat), NewApps.newPackageIds(afterUninstall, setOf(mail, chat)))
    }

    @Test fun anEmptyListIsTreatedAsNotLoaded() {
        assertEquals(setOf(mail), NewApps.nextSeen(setOf(mail), emptySet()))
        assertTrue(NewApps.newPackageIds(setOf(mail), emptySet()).isEmpty())
    }

    @Test fun workProfileCopyIsItsOwnPackageId() {
        assertEquals(listOf("com.mail#1"), NewApps.newPackageIds(setOf(mail), setOf(mail, "com.mail#1")))
    }

    @Test fun encodeAndDecodeRoundTrip() {
        val ids = setOf(mail, chat, maps)
        assertEquals(ids, NewApps.decode(NewApps.encode(ids)))
        assertTrue(NewApps.decode(null).isEmpty())
    }

    @Test fun hiddenAndExcludedAppsAreStillKeptOutOfHistory() {
        val hidden = setOf("com.maps/.Main#0")
        val excluded = setOf("com.chat/.Main#0")
        assertEquals(false, AppVisibility.recordsHistory("app:com.maps/.Main#0", hidden, excluded))
        assertEquals(false, AppVisibility.recordsHistory("app:com.chat/.Main#0", hidden, excluded))
        assertEquals(true, AppVisibility.recordsHistory("app:com.mail/.Main#0", hidden, excluded))
    }

    @Test fun anAppListedLateIsStillNewOnTheNextReload() {
        // The install callback can arrive before the launcher activity is listed: the first reload
        // sees nothing new, and the follow-up reload (or the one on resume) finds it.
        val seen = setOf(mail, chat)
        val firstReload = NewApps.nextSeen(seen, setOf(mail, chat))
        assertTrue(NewApps.newPackageIds(seen, setOf(mail, chat)).isEmpty())
        assertEquals(listOf(maps), NewApps.newPackageIds(firstReload, setOf(mail, chat, maps)))
    }

    @Test fun aReloadOnResumeDoesNotAddAppsAlreadySeen() {
        val seen = setOf(mail, chat, maps)
        assertTrue(NewApps.newPackageIds(seen, setOf(mail, chat, maps)).isEmpty())
    }
}
