package com.psyberition.arcessa.data

/**
 * The screens whose layout has its own grid size (columns) and its own name tag (labels) toggle,
 * set under Settings > Grid size. Each home page and the dock are grids like the card lists, so
 * more home pages or dock rows only need another surface or another page of the same one.
 */
enum class GridSurface(val id: String, val label: String, val labelsByDefault: Boolean) {
    Home("home", "Home pages", true),
    Dock("dock", "Dock", false),
    History("history", "History", true),
    Drawer("drawer", "App drawer", true),
    Results("results", "Search results", true),
    ;

    /** The card lists drawn by the shared bottom-up grid; the old "Single column" setting covered exactly these. */
    val isCardList: Boolean get() = this == History || this == Drawer || this == Results
}

/** One surface's choice: [columns] (null = Auto, the screen-size default) and whether names show under or beside icons. */
data class GridSpec(val columns: Int? = null, val labels: Boolean = true)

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
        if (GridSurface.entries.all { settings[it] == GridSpec(null, it.labelsByDefault) }) "Auto on every screen" else "Set per screen"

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
                GridSpec(
                    columns = GridSize.columnsKey(surface).takeIf(store::contains)?.let(store::getInt)?.takeIf { it >= 1 },
                    labels = store.getBoolean(GridSize.labelsKey(surface), surface.labelsByDefault),
                )
            },
        )
    }

    /** Saves one surface's [spec]; Auto columns are stored as no value. */
    fun save(surface: GridSurface, spec: GridSpec) {
        store.edit {
            val columns = spec.columns
            if (columns == null) remove(GridSize.columnsKey(surface)) else putInt(GridSize.columnsKey(surface), columns)
            putBoolean(GridSize.labelsKey(surface), spec.labels)
        }
    }
}
