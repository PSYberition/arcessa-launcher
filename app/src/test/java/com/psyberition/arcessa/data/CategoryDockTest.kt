package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.SettingsCategory.Cards
import com.psyberition.arcessa.data.SettingsCategory.Defaults
import com.psyberition.arcessa.data.SettingsCategory.Dock
import com.psyberition.arcessa.data.SettingsCategory.Drawer
import com.psyberition.arcessa.data.SettingsCategory.General
import com.psyberition.arcessa.data.SettingsCategory.Home
import com.psyberition.arcessa.data.SettingsCategory.Search
import com.psyberition.arcessa.data.SettingsCategory.System
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryDockTest {
    @Test
    fun perPageNeverMakesAButtonThinnerThanTall() {
        // 360 wide, 56 tall buttons, 8 gap: (360 + 8) / 64 = 5.75 -> 5.
        assertEquals(5, CategoryDock.perPage(360f, 56f, 8f))
        val n = CategoryDock.perPage(360f, 56f, 8f)
        val width = (360f - 8f * (n - 1)) / n
        assert(width >= 56f)
        assertEquals(1, CategoryDock.perPage(40f, 56f, 8f))
        assertEquals(1, CategoryDock.perPage(0f, 56f, 8f))
        // Exactly fits: 4 * 50 + 3 * 10 = 230.
        assertEquals(4, CategoryDock.perPage(230f, 50f, 10f))
    }

    @Test
    fun dockOrderIsFixed() {
        assertEquals(listOf(General, Cards, Home, Dock, Search, Drawer, Defaults, System), SettingsCategory.entries)
    }

    @Test
    fun defaultsAndSystemShareTheLastPage() {
        assertEquals(listOf(listOf(General, Cards, Home, Dock, Search), listOf(Drawer, Defaults, System)), CategoryDock.pages(5))
        assertEquals(listOf(listOf(General, Cards, Home, Dock, Search, Drawer, Defaults, System)), CategoryDock.pages(8))
        // Six fit: the first six fill page 1, Defaults and System get page 2.
        assertEquals(listOf(listOf(General, Cards, Home, Dock, Search, Drawer), listOf(Defaults, System)), CategoryDock.pages(6))
        assertEquals(listOf(listOf(General, Cards, Home), listOf(Dock, Search, Drawer), listOf(Defaults, System)), CategoryDock.pages(3))
        assertEquals(8, CategoryDock.pages(1).size)
        assertEquals(listOf(Search, Drawer, Defaults, System), CategoryDock.pages(4).last())
    }

    @Test
    fun laterPagesKeepPageOnesButtonWidth() {
        val pages = CategoryDock.pages(5)
        assertEquals((360f - 4 * 8f) / 5, CategoryDock.buttonWidth(360f, 8f, pages), 0.001f)
        assertEquals(1, CategoryDock.pageOf(pages, System))
        assertEquals(0, CategoryDock.pageOf(pages, General))
    }

    @Test
    fun searchFilterTogglesCategories() {
        val one = CategoryDock.toggle(emptySet(), Dock)
        assertEquals(setOf(Dock), one)
        assertEquals(setOf(Dock, Search), CategoryDock.toggle(one, Search))
        assertEquals(emptySet<SettingsCategory>(), CategoryDock.toggle(one, Dock))
    }
}
