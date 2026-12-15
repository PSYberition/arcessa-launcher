package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutChoicesTest {
    private fun key(pkg: String, id: String, user: Int = 0) = "shortcut:${pkg}/${id}#${user}"
    private val dm = key("chat.app", "dm_1")
    private val dm2 = key("chat.app", "dm_2")
    private val note = key("notes.app", "new")
    private val all = listOf(dm, dm2, note)

    private fun shown(choices: ShortcutChoices, global: Boolean = true) = ShortcutChoices.visible(all, global, choices) { it }

    // ---- Migration ----

    @Test fun updateKeepsEverythingOn() {
        // Nothing stored yet (an update from before this page), or something unreadable: all on.
        for (stored in listOf(null, "", "   ", "garbage", "x:y")) {
            val choices = ShortcutChoices.decode(stored)
            assertEquals(all, shown(choices))
        }
    }

    @Test fun globalSwitchKeepsItsOldPreference() {
        assertNotEquals("search_shortcuts", ShortcutChoices.PREF)
        assertEquals("shortcut_choices", ShortcutChoices.PREF)
    }

    @Test fun globalOffKeepsTheChoices() {
        val choices = ShortcutChoices().withApp("notes.app#0", false).withShortcut(dm, false)
        assertTrue(shown(choices, global = false).isEmpty())
        // Back on: the same choices apply, nothing was lost.
        assertEquals(listOf(dm2), shown(choices, global = true))
    }

    @Test fun choicesSurviveTheRoundTrip() {
        val choices = ShortcutChoices().withApp("notes.app#0", false).withShortcut(dm, false).withShortcut(key("a", "id/with#odd"), false)
        assertEquals(choices, ShortcutChoices.decode(choices.encode()))
        assertEquals(ShortcutChoices(), ShortcutChoices.decode(ShortcutChoices().encode()))
    }

    // ---- Global, app and shortcut switches combined ----

    @Test fun shortcutOffHidesOnlyThatShortcut() {
        assertEquals(listOf(dm2, note), shown(ShortcutChoices().withShortcut(dm, false)))
    }

    @Test fun appOffHidesItsShortcutsButKeepsTheirOwnChoice() {
        val choices = ShortcutChoices().withShortcut(dm2, false).withApp("chat.app#0", false)
        assertEquals(listOf(note), shown(choices))
        assertFalse(choices.isAppOn("chat.app#0"))
        // The shortcut's own switch is untouched while its app is off.
        assertFalse(choices.isShortcutOn(dm2))
        assertTrue(choices.isShortcutOn(dm))
        // Turning the app back on brings dm back; dm2 stays off.
        assertEquals(listOf(dm, note), shown(choices.withApp("chat.app#0", true)))
    }

    @Test fun turningThingsBackOnRestoresThem() {
        val off = ShortcutChoices().withShortcut(dm, false).withApp("notes.app#0", false)
        assertEquals(all, shown(off.withShortcut(dm, true).withApp("notes.app#0", true)))
    }

    @Test fun userIsPartOfTheKey() {
        val work = key("chat.app", "dm_1", user = 10)
        val choices = ShortcutChoices().withApp("chat.app#0", false)
        assertFalse(choices.isVisible(dm))
        // The same package in another profile is its own app.
        assertTrue(choices.isVisible(work))
        // And the same id in another profile is its own shortcut.
        assertTrue(ShortcutChoices().withShortcut(dm, false).isVisible(work))
    }

    @Test fun appKeyComesFromTheShortcutKey() {
        assertEquals("chat.app#0", ShortcutChoices.appKeyOf(dm))
        assertEquals("a.b#10", ShortcutChoices.appKeyOf(key("a.b", "x#y/z", user = 10)))
        assertNull(ShortcutChoices.appKeyOf("app:com.x/.Main#0"))
        assertEquals("chat.app#0", ShortcutChoices.appKey("chat.app", 0))
    }

    // ---- Filtering history and search lists ----

    @Test fun historyAndSearchKeysAreFilteredTheSameWay() {
        // A history holds app, contact and shortcut keys; only the off shortcuts drop out of what is shown.
        val history = listOf("app:com.x/.Main#0", dm, "contact:1", note, dm2)
        val choices = ShortcutChoices().withApp("chat.app#0", false)
        val shownHistory = history.filter { !it.startsWith("shortcut:") || choices.isVisible(it) }
        assertEquals(listOf("app:com.x/.Main#0", "contact:1", note), shownHistory)
        // The stored history itself is not edited by switching something off.
        assertEquals(5, history.size)
    }

    // ---- Apps and shortcuts that appear or disappear ----

    @Test fun newAppsAndShortcutsStartOn() {
        val choices = ShortcutChoices().withApp("notes.app#0", false)
        assertTrue(choices.isVisible(key("brand.new", "first")))
        assertTrue(choices.isVisible(key("chat.app", "published_later")))
    }

    @Test fun offChoiceOfAGoneShortcutIsKeptWhileItsAppIsInstalled() {
        val choices = ShortcutChoices().withShortcut(dm, false)
        val installed = setOf("chat.app#0", "notes.app#0")
        assertEquals(choices, choices.pruned(installed, mainUser = "0"))
    }

    @Test fun choicesOfAnUninstalledAppAreForgotten() {
        val choices = ShortcutChoices().withApp("gone.app#0", false).withShortcut(key("gone.app", "x"), false)
            .withShortcut(dm, false).withApp("notes.app#0", false)
        val pruned = choices.pruned(setOf("chat.app#0", "notes.app#0"), mainUser = "0")
        assertEquals(setOf("notes.app#0"), pruned.offApps)
        assertEquals(setOf(dm), pruned.offShortcuts)
    }

    @Test fun nothingIsForgottenBeforeTheAppListIsLoadedOrForAnotherProfile() {
        val choices = ShortcutChoices().withApp("gone.app#0", false)
        assertEquals(choices, choices.pruned(emptySet(), mainUser = "0"))
        // A paused work profile or a locked Private Space: its apps are missing from the list, not uninstalled.
        val work = ShortcutChoices().withApp("chat.app#10", false).withShortcut(key("chat.app", "dm", user = 10), false)
        assertEquals(work, work.pruned(setOf("notes.app#0"), mainUser = "0"))
    }

    // ---- Page and Settings row ----

    @Test fun summaryTellsTheState() {
        assertEquals("Off", ShortcutChoices.summary(globalOn = false, hasAccess = true, appsOff = 3, shortcutsOff = 1))
        assertEquals("Needs default launcher", ShortcutChoices.summary(true, hasAccess = false, appsOff = 0, shortcutsOff = 0))
        assertEquals("On", ShortcutChoices.summary(true, true, 0, 0))
        assertEquals("On, 2 apps off", ShortcutChoices.summary(true, true, 2, 0))
        assertEquals("On, 1 app off", ShortcutChoices.summary(true, true, 1, 0))
        assertEquals("On, 1 shortcut off", ShortcutChoices.summary(true, true, 0, 1))
        assertEquals("On, 2 apps, 3 shortcuts off", ShortcutChoices.summary(true, true, 2, 3))
    }

    @Test fun offCountsOnlyCountWhatExists() {
        val choices = ShortcutChoices().withApp("chat.app#0", false).withApp("gone.app#0", false)
            .withShortcut(dm, false) // its app is off too, so it is not counted twice
            .withShortcut(note, false)
            .withShortcut(key("gone.app", "x"), false)
        assertEquals(1 to 1, choices.offCounts(all))
        assertEquals(0 to 0, ShortcutChoices().offCounts(all))
    }

    @Test fun rowsAreDisabledWithAReason() {
        assertEquals("App shortcuts are off", ShortcutChoices.disabledReason(globalOn = false, appOff = false))
        assertEquals("App shortcuts are off", ShortcutChoices.disabledReason(globalOn = false, appOff = true))
        assertEquals("The app is off", ShortcutChoices.disabledReason(globalOn = true, appOff = true))
        assertNull(ShortcutChoices.disabledReason(globalOn = true, appOff = false))
    }

    @Test fun appsAreSortedByNameAndShortcutsByLabel() {
        data class S(val app: String, val label: String, val id: String)
        val items = listOf(S("zeta", "b", "1"), S("Alpha", "Zed", "2"), S("alpha", "apple", "3"), S("Mid", "x", "4"))
        // Same app label in different packages stay separate apps.
        val groups = ShortcutChoices.groupByApp(items, { "pkg." + it.app.lowercase() + if (it.app == "alpha") "2" else "" }, { it.app }, { it.label })
        assertEquals(listOf("Alpha", "alpha", "Mid", "zeta"), groups.map { it.appLabel })
        val alpha = ShortcutChoices.groupByApp(listOf(S("Alpha", "Zed", "2"), S("Alpha", "apple", "3")), { it.app }, { it.app }, { it.label })
        assertEquals(listOf("apple", "Zed"), alpha.single().items.map { it.label })
    }

    @Test fun missingDefaultLauncherIsExplainedWithoutChangingAnything() {
        assertNull(SettingAvailability.shortcutsUnavailableReason(hasAccess = true))
        assertTrue(SettingAvailability.shortcutsUnavailableReason(hasAccess = false)!!.contains("default launcher"))
    }
}
