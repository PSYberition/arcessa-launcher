package com.psyberition.arcessa.data

/** What the home screen's empty-space long-press menu offers (#145). */
enum class HomeMenuItem { AddWidget, Wallpaper }

object HomeMenu {
    /**
     * The entries of the empty-space menu on the home of [mode]. Every home with widgets (Grid pages, the
     * History home) offers Add widget and Wallpaper. Minimal's hidden home is bare by design, so holding it
     * offers Wallpaper only; once its history is revealed ([minimalHistoryShown]) it is the History home.
     */
    fun items(mode: HomeMode, minimalHistoryShown: Boolean = false): List<HomeMenuItem> =
        if (mode == HomeMode.Minimal && !minimalHistoryShown) listOf(HomeMenuItem.Wallpaper)
        else listOf(HomeMenuItem.AddWidget, HomeMenuItem.Wallpaper)

    /** Where Add widget from the menu puts the widget: the Grid home's page on screen, or the History home's grid. */
    fun widgetSurface(mode: HomeMode): WidgetSurface = if (mode == HomeMode.Grid) WidgetSurface.Grid else WidgetSurface.History
}
