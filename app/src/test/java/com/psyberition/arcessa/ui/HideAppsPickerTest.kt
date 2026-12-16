package com.psyberition.arcessa.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The hidden apps drawer's add picker: search filtering and multi-select (#112). */
class HideAppsPickerTest {
    private data class App(val key: String, val label: String, val tags: List<String> = emptyList())

    private val apps = listOf(
        App("a", "Calculator"),
        App("b", "Camera"),
        App("c", "Calendar"),
        App("d", "Maps", tags = listOf("Travel")),
    )

    private fun filter(query: String) = HideAppsPicker.filter(apps, query, { it.label }, { it.tags }).map { it.key }

    @Test
    fun blankQueryListsEveryVisibleApp() {
        assertEquals(listOf("a", "b", "c", "d"), filter(""))
        assertEquals(listOf("a", "b", "c", "d"), filter("   "))
    }

    @Test
    fun queryMatchesNamesAndTags() {
        assertEquals(listOf("a", "b", "c"), filter("ca").sorted())
        assertEquals(listOf("d"), filter("travel"))
        assertEquals(emptyList<String>(), filter("zzz"))
    }

    @Test
    fun togglePicksAndUnpicks() {
        var selected = emptySet<String>()
        selected = HideAppsPicker.toggle(selected, "b")
        selected = HideAppsPicker.toggle(selected, "c")
        assertEquals(setOf("b", "c"), selected)
        selected = HideAppsPicker.toggle(selected, "b")
        assertEquals(setOf("c"), selected)
    }

    @Test
    fun confirmHidesEveryPickedAppEvenWhenFilteredOut() {
        val selected = setOf("c", "a", "gone")
        assertEquals(listOf("a", "c"), HideAppsPicker.toHide(apps.map { it.key }, selected))
    }

    @Test
    fun confirmWithNothingPickedExplainsWhy() {
        assertNotNull(HideAppsPicker.confirmBlockedReason(emptySet()))
        assertNull(HideAppsPicker.confirmBlockedReason(setOf("a")))
    }
}
