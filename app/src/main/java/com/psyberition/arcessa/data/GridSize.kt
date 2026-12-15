package com.psyberition.arcessa.data

/**
 * The screens that render through the shared grid, each with its own grid size (columns x rows) and
 * its own name tag (labels) toggle, set under Settings > Grid size. What each screen is (placement,
 * card style, which sizes can be chosen) is its [ScreenSpec] in [ScreenSpecs].
 */
enum class GridSurface(val id: String, val label: String, val labelsByDefault: Boolean) {
    Home("home", "Home pages", true),
    Dock("dock", "Dock", false),
    History("history", "History", true),
    Drawer("drawer", "App drawer", true),
    Results("results", "Search results", true),
    HiddenApps("hidden_apps", "Hidden apps", true),
    Settings("settings", "Settings", true),
    ;

    /** The packed card lists of the shared grid whose columns can be chosen; the old "Single column" setting covered these. */
    val isCardList: Boolean get() = this == History || this == Drawer || this == Results || this == HiddenApps

    /** This screen's definition. */
    val screen: ScreenSpec get() = ScreenSpecs.of(this)

    /** Whether Settings > Grid size offers this screen (Settings is fixed at one column, with no option). */
    val configurable: Boolean get() = screen.fixedColumns == null
}

/**
 * One surface's choice: [columns] and [rows] (null = Auto, the screen-size default; rows Auto on a
 * packed list is "what fits", and the list scrolls) and whether names show with the icons.
 */
data class GridSpec(val columns: Int? = null, val labels: Boolean = true, val rows: Int? = null)

/** Every surface's [GridSpec]; a surface never changed has Auto columns and its default name tags. */
data class GridSettings(val specs: Map<GridSurface, GridSpec> = emptyMap()) {
    operator fun get(surface: GridSurface): GridSpec = specs[surface] ?: GridSpec(null, surface.labelsByDefault)

    fun with(surface: GridSurface, spec: GridSpec): GridSettings = copy(specs = specs + (surface to spec))
}

/** The rules of grid sizes: limits per form factor, the Auto value, icon scaling, and the one-time migration. */
object GridSize {
    /** Smallest widths (dp) from which a screen counts as a small tablet (or unfolded foldable) and a large tablet. */
    const val TABLET_MIN_WIDTH_DP = 600
    const val LARGE_TABLET_MIN_WIDTH_DP = 840

    const val PHONE_MAX_COLUMNS = 6
    const val TABLET_MAX_COLUMNS = 8
    const val LARGE_TABLET_MAX_COLUMNS = 10

    /** The most rows the Grid home's size picker offers; on screen the grid takes no more than fit. */
    const val MAX_HOME_ROWS = 8

    /** From this many columns a card is a tile: the icon with its name under it, instead of beside it. */
    const val TILE_MIN_COLUMNS = 3

    /** Set once the old "Single column" choice has been turned into per-surface grid sizes. */
    const val PREF_MIGRATED = "grid_size_migrated"

    fun columnsKey(surface: GridSurface): String = "grid_columns_" + surface.id
    fun labelsKey(surface: GridSurface): String = "grid_labels_" + surface.id

    /** The most columns a surface may have on a screen whose smallest width is [smallestWidthDp] (rotation does not change it). */
    fun maxColumns(smallestWidthDp: Int): Int = when {
        smallestWidthDp >= LARGE_TABLET_MIN_WIDTH_DP -> LARGE_TABLET_MAX_COLUMNS
        smallestWidthDp >= TABLET_MIN_WIDTH_DP -> TABLET_MAX_COLUMNS
        else -> PHONE_MAX_COLUMNS
    }

    /** [columns] within 1 and [maxColumns]; null (Auto) stays null. */
    fun clamp(columns: Int?, smallestWidthDp: Int): Int? = columns?.coerceIn(1, maxColumns(smallestWidthDp))

    /**
     * The columns a card list draws: the chosen number (capped for the screen), or for Auto the
     * screen-size default of the old "Single column" setting ([autoSingleColumn], see [SingleColumn]).
     */
    fun listColumns(spec: GridSpec, autoSingleColumn: Boolean, smallestWidthDp: Int): Int =
        clamp(spec.columns, smallestWidthDp) ?: if (autoSingleColumn) 1 else 2

    /** How much icons shrink at [columns] columns, so high column counts still fit: full size up to 2, a little smaller for 3-column tiles. */
    fun iconScale(columns: Int): Float = when {
        columns <= 2 -> 1f
        columns == 3 -> 0.9f
        columns == 4 -> 0.9f
        columns == 5 -> 0.8f
        columns == 6 -> 0.72f
        else -> 0.66f
    }

    /** Whether cards at [columns] columns are tiles (icon above its name) rather than icon-beside-name cards. */
    fun isTile(columns: Int): Boolean = columns >= TILE_MIN_COLUMNS

    /** The Grid size row's summary: whether every screen is still on its defaults. */
    fun summary(settings: GridSettings): String =
        if (GridSurface.entries.filter { it.configurable }.all { settings[it] == GridSpec(null, it.labelsByDefault) }) "Auto on every screen" else "Set per screen"

    /** The value shown for a columns x rows choice: "4 × 5", "4 × Auto", or "Auto". */
    fun sizeLabel(columns: Int?, rows: Int?): String = when {
        columns == null && rows == null -> "Auto"
        else -> "${columns?.toString() ?: "Auto"} × ${rows?.toString() ?: "Auto"}"
    }

    /**
     * The Grid home's size on a new install, for the screen (smallest width [smallestWidthDp]): 4 x 5 on a
     * phone, the size most launchers start with; 6 x 5 on a small tablet or unfolded foldable; 8 x 6 on
     * a large tablet. Rows never exceed what fits; the home grid caps them on screen.
     */
    fun firstRunHome(smallestWidthDp: Int): GridSpec = when {
        smallestWidthDp >= LARGE_TABLET_MIN_WIDTH_DP -> GridSpec(columns = 8, labels = true, rows = 6)
        smallestWidthDp >= TABLET_MIN_WIDTH_DP -> GridSpec(columns = 6, labels = true, rows = 5)
        else -> GridSpec(columns = 4, labels = true, rows = 5)
    }

    /** Set once the hidden apps list has its own grid size, copied from the app drawer it followed until now. */
    const val PREF_HIDDEN_MIGRATED = "grid_hidden_migrated"

    fun rowsKey(surface: GridSurface): String = "grid_rows_" + surface.id

    /** The value shown for a choice: "Auto" or the number of columns. */
    fun columnsLabel(columns: Int?): String = columns?.toString() ?: "Auto"

    /** The next choice up ([up]) or down from [columns]: Auto, then 1 up to [max]. Null at the ends means Auto. */
    fun step(columns: Int?, up: Boolean, max: Int): Int? = when {
        up -> if (columns == null) 1 else (columns + 1).coerceAtMost(max)
        columns == null -> null
        columns <= 1 -> null
        else -> columns - 1
    }

    /**
     * The grid sizes that keep an existing layout exactly as it was. The old setting was one
     * "Single column" switch for every card list: on (true) is 1 column, off (false) is 2, and never
     * set (null) followed the screen size, which is what Auto still does. Home and the dock had no
     * such setting and keep Auto.
     */
    fun migrate(singleColumnChoice: Boolean?): Map<GridSurface, Int> {
        if (singleColumnChoice == null) return emptyMap()
        val columns = if (singleColumnChoice) 1 else 2
        return GridSurface.entries.filter { it.isCardList }.associateWith { columns }
    }
}

/** Where grid settings are kept; SharedPreferences in the app, a map in tests. */
interface GridStore {
    fun contains(key: String): Boolean
    fun getInt(key: String): Int
    fun getBoolean(key: String, default: Boolean): Boolean
    fun edit(block: GridStoreEditor.() -> Unit)
}

interface GridStoreEditor {
    fun putInt(key: String, value: Int)
    fun putBoolean(key: String, value: Boolean)
    fun remove(key: String)
}

/** Loads and saves [GridSettings], running the one-time migration from the old "Single column" choice first. */
class GridSettingsStore(private val store: GridStore) {
    /**
     * The saved settings. The first time (no [GridSize.PREF_MIGRATED] yet) the old choice
     * ([singleColumnChoice], null when never set) is written as per-surface grid sizes, then the
     * flag is set so it never runs again and later changes are never overwritten.
     */
    fun load(singleColumnChoice: Boolean?): GridSettings {
        migrateHiddenApps()
        if (!store.getBoolean(GridSize.PREF_MIGRATED, false)) {
            val migrated = GridSize.migrate(singleColumnChoice)
            store.edit {
                for ((surface, columns) in migrated) {
                    // A value already there (from a newer build that was rolled back) wins.
                    if (!store.contains(GridSize.columnsKey(surface))) putInt(GridSize.columnsKey(surface), columns)
                }
                putBoolean(GridSize.PREF_MIGRATED, true)
            }
        }
        return GridSettings(
            GridSurface.entries.associateWith { surface ->
                val fixed = surface.screen.fixedColumns
                if (fixed != null) {
                    GridSpec(columns = fixed, labels = surface.labelsByDefault)
                } else {
                    GridSpec(
                        columns = GridSize.columnsKey(surface).takeIf(store::contains)?.let(store::getInt)?.takeIf { it >= 1 },
                        labels = store.getBoolean(GridSize.labelsKey(surface), surface.labelsByDefault),
                        rows = GridSize.rowsKey(surface).takeIf(store::contains)?.let(store::getInt)?.takeIf { it >= 1 },
                    )
                }
            },
        )
    }

    /**
     * The hidden apps list drew with the app drawer's grid size and name tags. The first time it has its
     * own, the drawer's saved choices are copied to it, so it looks the same; later changes are its own.
     */
    private fun migrateHiddenApps() {
        if (store.getBoolean(GridSize.PREF_HIDDEN_MIGRATED, false)) return
        val drawer = GridSurface.Drawer
        val hidden = GridSurface.HiddenApps
        store.edit {
            if (store.contains(GridSize.columnsKey(drawer)) && !store.contains(GridSize.columnsKey(hidden))) {
                putInt(GridSize.columnsKey(hidden), store.getInt(GridSize.columnsKey(drawer)))
            }
            if (store.contains(GridSize.labelsKey(drawer)) && !store.contains(GridSize.labelsKey(hidden))) {
                putBoolean(GridSize.labelsKey(hidden), store.getBoolean(GridSize.labelsKey(drawer), drawer.labelsByDefault))
            }
            putBoolean(GridSize.PREF_HIDDEN_MIGRATED, true)
        }
    }

    /** Saves one surface's [spec]; Auto columns are stored as no value. */
    fun save(surface: GridSurface, spec: GridSpec) {
        if (surface.screen.fixedColumns != null) return
        store.edit {
            val columns = spec.columns
            if (columns == null) remove(GridSize.columnsKey(surface)) else putInt(GridSize.columnsKey(surface), columns)
            val rows = spec.rows
            if (rows == null) remove(GridSize.rowsKey(surface)) else putInt(GridSize.rowsKey(surface), rows)
            putBoolean(GridSize.labelsKey(surface), spec.labels)
        }
    }
}
