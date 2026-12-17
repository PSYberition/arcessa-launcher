package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The home's empty-space long-press menu (#145). */
class HomeMenuTest {
    @Test
    fun gridAndHistoryOfferAddWidgetAndWallpaper() {
        val both = listOf(HomeMenuItem.AddWidget, HomeMenuItem.Wallpaper)
        assertEquals(both, HomeMenu.items(HomeMode.Grid))
        assertEquals(both, HomeMenu.items(HomeMode.History))
    }

    @Test
    fun minimalOffersWallpaperOnlyUntilItsHistoryIsShown() {
        assertEquals(listOf(HomeMenuItem.Wallpaper), HomeMenu.items(HomeMode.Minimal))
        assertEquals(listOf(HomeMenuItem.AddWidget, HomeMenuItem.Wallpaper), HomeMenu.items(HomeMode.Minimal, minimalHistoryShown = true))
    }

    @Test
    fun addWidgetTargetsTheActiveScreenType() {
        assertEquals(WidgetSurface.Grid, HomeMenu.widgetSurface(HomeMode.Grid))
        assertEquals(WidgetSurface.History, HomeMenu.widgetSurface(HomeMode.History))
        assertEquals(WidgetSurface.History, HomeMenu.widgetSurface(HomeMode.Minimal))
    }
}
