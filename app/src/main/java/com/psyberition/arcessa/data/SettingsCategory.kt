package com.psyberition.arcessa.data

import kotlin.math.floor

/**
 * The Settings categories (1.6), in dock order. [letter] is the button's glyph until a category has
 * its own icon (General, Cards, History and System do; see the settings UI).
 */
enum class SettingsCategory(val id: String, val label: String) {
    General("general", "General"),
    Cards("cards", "Cards"),
    Home("home", "Home"),
    History("history", "History"),
    Dock("dock", "Dock"),
    Search("search", "Search"),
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
 * The category dock above the Settings search bar: how many square-or-wider buttons fit, how the
 * categories split into pages, and how wide each button is. Pure, so it is unit tested.
 */
object CategoryDock {
    /**
     * Buttons per page: n = floor((width + gap) / (height + gap)), so a button is never thinner than it
     * is tall. At least one.
     */
    fun perPage(width: Float, height: Float, gap: Float): Int {
        if (width <= 0f || height <= 0f) return 1
        return floor((width + gap) / (height + gap)).toInt().coerceAtLeast(1)
    }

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
