package com.psyberition.arcessa.data


/**
 * The Settings categories (1.6), in dock order. Each has its own colourful icon (#119; see the settings UI).
 */
enum class SettingsCategory(val id: String, val label: String) {
    General("general", "General"),
    Cards("cards", "Cards"),
    Home("home", "Home"),
    History("history", "History"),
    Dock("dock", "Dock"),
    Search("search", "Search"),
    /** Tags and the folders they back (#160). */
    Organization("organization", "Organization"),
    Drawer("drawer", "Drawer"),
    Defaults("defaults", "Defaults"),
    System("system", "System"),
    ;

    val letter: String get() = label.take(1)

    companion object {
        /** The two categories that always share the last dock page. */
        val LastPage = listOf(Defaults, System)

        fun byId(id: String?): SettingsCategory? = entries.firstOrNull { it.id == id }
    }
}

/**
 * The category dock above the Settings search bar: how many buttons fit a page, how the categories
 * split into pages, and how wide each button is. Buttons are dock app cards (#135), so a page holds
 * what one dock row holds ([Favorites.capacity]): 5 on a phone. Pure, so it is unit tested.
 */
object CategoryDock {
    /**
     * Buttons per page on a screen [screenWidthDp] wide with dock icons of [iconDp]: as many as fit one
     * dock row by default. At least one.
     */
    fun perPage(screenWidthDp: Float, iconDp: Float): Int = Favorites.capacity(screenWidthDp, iconDp).coerceAtLeast(1)

    /**
     * [categories] (dock order) split into pages of at most [perPage]. Defaults and System go on the
     * last page together: they are appended to the last page of the others when both fit, and get a
     * page of their own otherwise (one page each when only one button fits).
     */
    fun pages(perPage: Int, categories: List<SettingsCategory> = SettingsCategory.entries): List<List<SettingsCategory>> {
        val per = perPage.coerceAtLeast(1)
        val tail = categories.filter { it in SettingsCategory.LastPage }
        val head = categories.filter { it !in SettingsCategory.LastPage }
        val pages = head.chunked(per).map { it.toMutableList() }.toMutableList()
        if (tail.isEmpty()) return pages
        val last = pages.lastOrNull()
        if (last != null && last.size + tail.size <= per) {
            last.addAll(tail)
        } else {
            pages.addAll(tail.chunked(per).map { it.toMutableList() })
        }
        return pages
    }

    /** The page holding [category], or 0. */
    fun pageOf(pages: List<List<SettingsCategory>>, category: SettingsCategory): Int =
        pages.indexOfFirst { category in it }.coerceAtLeast(0)

    /**
     * One button's width: page 1's buttons share the full [width] (with [gap] between them); later
     * pages keep that width, so their buttons line up with page 1 from the thumb corner.
     */
    fun buttonWidth(width: Float, gap: Float, pages: List<List<SettingsCategory>>): Float {
        val first = pages.firstOrNull()?.size ?: 1
        return ((width - gap * (first - 1)) / first).coerceAtLeast(0f)
    }

    /**
     * Searching: the categories tapped while a search is active filter the results. Tapping one adds it
     * or takes it away again; with none selected, every result shows.
     */
    fun toggle(selected: Set<SettingsCategory>, tapped: SettingsCategory): Set<SettingsCategory> =
        if (tapped in selected) selected - tapped else selected + tapped
}
