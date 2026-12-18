package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.SettingsCategory.Cards
import com.psyberition.arcessa.data.SettingsCategory.Defaults
import com.psyberition.arcessa.data.SettingsCategory.Dock
import com.psyberition.arcessa.data.SettingsCategory.Drawer
import com.psyberition.arcessa.data.SettingsCategory.General
import com.psyberition.arcessa.data.SettingsCategory.History
import com.psyberition.arcessa.data.SettingsCategory.Home
import com.psyberition.arcessa.data.SettingsCategory.Organization
import com.psyberition.arcessa.data.SettingsCategory.Search
import com.psyberition.arcessa.data.SettingsCategory.System
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryDockTest {
    @Test
    fun perPageMatchesOneDockRow() {
        // Phones: 5 dock cards a row, like the dock's default.
        assertEquals(5, CategoryDock.perPage(360f, 44f))
        assertEquals(5, CategoryDock.perPage(412f, 44f))
        assertEquals(Favorites.capacity(360f, 44f), CategoryDock.perPage(360f, 44f))
        // Large icons fit fewer.
        assertEquals(Favorites.capacity(360f, 56f), CategoryDock.perPage(360f, 56f))
        assert(CategoryDock.perPage(360f, 56f) < 5)
        assertEquals(Favorites.capacity(0f, 44f), CategoryDock.perPage(0f, 44f))
    }

    @Test
    fun tenCategoriesMakeFivePlusFiveOnAPhone() {
        val pages = CategoryDock.pages(CategoryDock.perPage(412f, 44f))
        assertEquals(listOf(5, 5), pages.map { it.size })
        assertEquals(listOf(Search, Organization, Drawer, Defaults, System), pages[1])
    }

    @Test
    fun lastPartialPageStartsAtTheThumbSide() {
        val last = CategoryDock.pages(5)[1]
        // Right-handed: Search (1) far right; left-handed: Search far left.
        assertEquals(listOf(System, Defaults, Drawer, Organization, Search), HandOrder.arrange(last, leftHanded = false))
        assertEquals(listOf(Search, Organization, Drawer, Defaults, System), HandOrder.arrange(last, leftHanded = true))
    }

    @Test
    fun dockOrderIsFixed() {
        assertEquals(listOf(General, Cards, Home, History, Dock, Search, Organization, Drawer, Defaults, System), SettingsCategory.entries)
    }

    @Test
    fun defaultsAndSystemShareTheLastPage() {
        assertEquals(listOf(listOf(General, Cards, Home, History, Dock), listOf(Search, Organization, Drawer, Defaults, System)), CategoryDock.pages(5))
        assertEquals(listOf(listOf(General, Cards, Home, History, Dock, Search, Organization, Drawer), listOf(Defaults, System)), CategoryDock.pages(9))
        assertEquals(listOf(listOf(General, Cards, Home, History, Dock, Search, Organization, Drawer, Defaults, System)), CategoryDock.pages(10))
        // Seven fit: the seven others fill page 1, the last other plus Defaults and System get page 2.
        assertEquals(listOf(listOf(General, Cards, Home, History, Dock, Search, Organization), listOf(Drawer, Defaults, System)), CategoryDock.pages(7))
        // Six fit: six on page 1, the last two others plus Defaults and System on page 2.
        assertEquals(listOf(listOf(General, Cards, Home, History, Dock, Search), listOf(Organization, Drawer, Defaults, System)), CategoryDock.pages(6))
        assertEquals(listOf(listOf(General, Cards, Home), listOf(History, Dock, Search), listOf(Organization, Drawer), listOf(Defaults, System)), CategoryDock.pages(3))
        assertEquals(10, CategoryDock.pages(1).size)
        assertEquals(listOf(Defaults, System), CategoryDock.pages(4).last())
    }

    @Test
    fun laterPagesKeepPageOnesButtonWidth() {
        val pages = CategoryDock.pages(5)
        // Dock card width: the width inside the 12dp margins, split with 6dp gaps.
        assertEquals(SlotMetrics.overflowCardWidth(5, 360f, 12f, 6f), CategoryDock.buttonWidth(360f - 24f, 6f, pages), 0.001f)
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
