package com.psyberition.arcessa.ui

import com.psyberition.arcessa.data.filterByLabel
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Search-to-hide in the hidden apps drawer (#125): while typing, the search runs over the visible
 * apps only, matching names and tags like the app drawer and the tagging UI.
 */
class HiddenDrawerSearchTest {
    private data class App(val key: String, val label: String, val hidden: Boolean = false, val tags: List<String> = emptyList())

    private val apps = listOf(
        App("a", "Calculator"),
        App("b", "Camera", hidden = true),
        App("c", "Calendar"),
        App("d", "Maps", tags = listOf("Travel")),
    )

    /** The same split the screen makes: blank lists hidden apps, typing lists matching visible apps. */
    private fun shown(query: String): List<String> {
        val source = if (query.isBlank()) apps.filter { it.hidden } else apps.filter { !it.hidden }
        return (if (query.isBlank()) source else filterByLabel(source, query, { it.label }, tags = { it.tags })).map { it.key }
    }

    @Test
    fun blankQueryListsTheHiddenApps() {
        assertEquals(listOf("b"), shown(""))
        assertEquals(listOf("b"), shown("   "))
    }

    @Test
    fun typingSearchesVisibleAppsByNameAndTag() {
        assertEquals(listOf("a", "c"), shown("ca").sorted())
        assertEquals(listOf("d"), shown("travel"))
    }

    @Test
    fun typingNeverListsAlreadyHiddenApps() {
        assertEquals(emptyList<String>(), shown("camera"))
    }

    @Test
    fun noMatchGivesNothing() {
        assertEquals(emptyList<String>(), shown("zzz"))
    }
}
