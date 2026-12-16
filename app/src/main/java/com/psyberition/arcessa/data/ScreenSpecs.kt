package com.psyberition.arcessa.data

/**
 * How a screen places its items on the shared grid. Both go through [HandOrder]: the bottom row
 * first, starting in the thumb corner.
 */
enum class GridPlacement {
    /** An ordered list filled bottom-up with no gaps; it scrolls when it holds more than fits. */
    Packed,

    /** A fixed columns x rows grid of slots; each item keeps the slot it was put in, and slots may be empty. */
    Free,
}

/** How a screen draws one item. */
enum class CardStyle {
    /** A card with the icon beside the name; from [GridSize.TILE_MIN_COLUMNS] columns a tile with the name under the icon. */
    Card,

    /** An icon with its name tag under it, over the wallpaper, or on a filled card with Colored cards on. */
    Icon,
}

/**
 * One screen's definition on the shared grid: how it places items, how it draws them, and which parts
 * of its grid size can be chosen. The user's choices for it are its [GridSpec].
 */
data class ScreenSpec(
    val surface: GridSurface,
    val placement: GridPlacement,
    val cardStyle: CardStyle,
    /** Columns no setting can change (Settings is always one column); null when they can be chosen. */
    val fixedColumns: Int? = null,
    /** Whether rows can be chosen; packed lists always fill what fits and scroll. */
    val rowsChoosable: Boolean = false,
)

/** Every screen's [ScreenSpec], one section per screen. */
object ScreenSpecs {
    // Home in Grid mode: free placement on a fixed columns x rows grid of slots, per page.
    val home = ScreenSpec(GridSurface.Home, GridPlacement.Free, CardStyle.Icon, rowsChoosable = true)

    // The dock: free placement like a home page, rows of icons stacking upwards (see [DockRows], [DockSlots]).
    val dock = ScreenSpec(GridSurface.Dock, GridPlacement.Free, CardStyle.Icon, rowsChoosable = true)

    // History, also the home page in History mode.
    val history = ScreenSpec(GridSurface.History, GridPlacement.Packed, CardStyle.Card)

    // The app drawer.
    val drawer = ScreenSpec(GridSurface.Drawer, GridPlacement.Packed, CardStyle.Card)

    // Search results.
    val results = ScreenSpec(GridSurface.Results, GridPlacement.Packed, CardStyle.Card)

    // The hidden apps list.
    val hiddenApps = ScreenSpec(GridSurface.HiddenApps, GridPlacement.Packed, CardStyle.Card)

    // Settings: one column, with no option for it.
    val settings = ScreenSpec(GridSurface.Settings, GridPlacement.Packed, CardStyle.Card, fixedColumns = 1)

    fun of(surface: GridSurface): ScreenSpec = when (surface) {
        GridSurface.Home -> home
        GridSurface.Dock -> dock
        GridSurface.History -> history
        GridSurface.Drawer -> drawer
        GridSurface.Results -> results
        GridSurface.HiddenApps -> hiddenApps
        GridSurface.Settings -> settings
    }

    /** The grid size the hidden apps list draws with: the app drawer's, or the search results' while searching within it. */
    fun hiddenAppsGridSurface(searching: Boolean): GridSurface = if (searching) GridSurface.Results else GridSurface.Drawer

    /**
     * The columns a packed card list draws: fixed for Settings, otherwise the chosen number (capped for
     * the screen) or Auto's screen-size default (see [GridSize.listColumns]).
     */
    fun listColumns(surface: GridSurface, spec: GridSpec, autoSingleColumn: Boolean, smallestWidthDp: Int): Int =
        surface.screen.fixedColumns ?: GridSize.listColumns(spec, autoSingleColumn, smallestWidthDp)
}
