package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * What the area above the dock shows while nothing is typed (Settings > Home mode). Typing always
 * switches to the search results, whatever the mode; in Grid the history also comes up when the
 * search bar is tapped. The saved ids are the ones used before the modes were renamed ("off" was the
 * History page, "free_arrange" the arranged home), so a saved mode is read as the same mode.
 */
enum class HomeMode(val id: String, val label: String, val summary: String) {
    Minimal("minimal", "Minimal", "Just your dock and the search bar. Swipe up or start typing for history"),
    History("off", "History", "Your recent apps, contacts and shortcuts above the search bar"),
    Grid("free_arrange", "Grid", "A home grid you arrange yourself, slot by slot. Long-press anything and drag it there. Tap the search bar to see your history"),
    ;

    companion object {
        /** The mode a new install starts in (see [HomeModeMigration]); existing users keep theirs. */
        val NEW_INSTALL: HomeMode = Grid

        /** What a mode nobody chose means on an existing install: the History page, as it always was. */
        val DEFAULT: HomeMode = History

        /** The mode saved as [id] (current or legacy); anything unknown (or nothing saved) is [DEFAULT]. */
        fun fromId(id: String?): HomeMode = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * The one-time home mode decision when Grid became the default for new installs. Existing users keep
 * the mode they had, including one never chosen (the History page); only a new install starts in Grid,
 * with a grid size for its screen and a first page seeded so it never opens on an empty grid.
 */
object HomeModeMigration {
    /** Set once the decision has been made, so it never runs again. */
    const val PREF_MIGRATED = "home_mode_migrated"

    /** Set on a new install until its first Grid page has been seeded (apps have to be loaded first). */
    const val PREF_SEED_PENDING = "home_seed_pending"

    /** What to write: the mode to save (null = keep what is saved), and whether this is a new install's first run. */
    data class Plan(val write: HomeMode?, val firstRun: Boolean)

    /**
     * [migrated]: the flag is set already. [savedId]: the saved mode, null when never chosen.
     * [newInstall]: nothing was stored before this launch and the app was never updated.
     */
    fun plan(migrated: Boolean, savedId: String?, newInstall: Boolean): Plan = when {
        migrated -> Plan(null, firstRun = false)
        savedId != null -> Plan(null, firstRun = false)
        newInstall -> Plan(HomeMode.NEW_INSTALL, firstRun = true)
        else -> Plan(HomeMode.DEFAULT, firstRun = false)
    }

    /** A new install: no preferences were stored before this launch and the package was never updated. */
    fun isNewInstall(prefsEmpty: Boolean, firstInstallTime: Long, lastUpdateTime: Long): Boolean =
        prefsEmpty && firstInstallTime == lastUpdateTime
}

/**
 * What a new install's first Grid page holds, so it never opens empty: the dock's favorites first, then
 * the device's default apps (phone, messages, browser, camera), then other apps, up to [count] (one
 * row of the grid). Keys are kept once, in that order; slot 0 is the thumb corner.
 */
object HomeSeed {
    fun pick(favorites: List<String>, defaults: List<String>, apps: List<String>, count: Int): List<String> =
        (favorites + defaults + apps).filter { it.isNotBlank() }.distinct().take(count.coerceAtLeast(0))
}

/**
 * The geometry of the free-arranged home page: an ordered list of items laid on a snapping grid.
 * The order follows [HandOrder]: slot 0 sits in the bottom corner on the thumb's side (bottom-right
 * for right-handed, bottom-left for left-handed); slots fill the bottom row away from the thumb, then the row above. So
 * the first items are always the easiest to reach, and the grid grows upwards only as needed.
 */
object HomeGrid {
    private const val MIN_COLUMNS = 3
    private const val MAX_COLUMNS = 8

    /** How many columns fit [widthDp] (inside [sideMarginDp] on each side) with cells at least [minCellDp] wide. */
    fun columns(widthDp: Float, minCellDp: Float, sideMarginDp: Float = 12f): Int {
        if (minCellDp <= 0f) return MIN_COLUMNS
        return ((widthDp - sideMarginDp * 2) / minCellDp).toInt().coerceIn(MIN_COLUMNS, MAX_COLUMNS)
    }

    /** The narrowest a cell may be for icons of [iconDp]: the icon plus room for a short label. */
    fun minCellWidth(iconDp: Float): Float = iconDp + 36f

    /**
     * The icon size on a grid [columns] wide across [widthDp]: [iconDp], or smaller when a chosen
     * column count makes cells narrower than [minCellWidth] asks for (never below half of [iconDp]).
     */
    fun iconSize(iconDp: Float, widthDp: Float, columns: Int, sideMarginDp: Float = 12f): Float {
        val cell = (widthDp - sideMarginDp * 2) / columns.coerceAtLeast(1)
        return minOf(iconDp, (cell - (minCellWidth(iconDp) - iconDp)).coerceAtLeast(iconDp / 2f))
    }

    /** How many whole rows of [cellDp] fit [heightDp]. */
    fun rows(heightDp: Float, cellDp: Float): Int =
        if (cellDp <= 0f || heightDp <= 0f) 0 else (heightDp / cellDp).toInt()

    /** A cell: [row] 0 is the bottom row; [column] 0 is the leftmost column. */
    data class Cell(val row: Int, val column: Int)

    /**
     * The cell of slot [index] on a grid [columns] wide, by the app's one handedness rule
     * ([HandOrder]): bottom row first, starting in the thumb corner.
     */
    fun cellOf(index: Int, columns: Int, leftHanded: Boolean): Cell {
        val cols = columns.coerceAtLeast(1)
        // Within a row the column doesn't depend on how many items follow, so the grid is sized to this one.
        val column = HandOrder.slotOf(index, index + 1, cols, leftHanded) % cols
        return Cell(row = index / cols, column = column)
    }

    /** The slot shown in [cell], the inverse of [cellOf]. */
    fun indexOf(cell: Cell, columns: Int, leftHanded: Boolean): Int {
        val cols = columns.coerceAtLeast(1)
        // In a grid of exactly cell.row + 1 rows, the cell's row is the top one (drawing row 0).
        return HandOrder.indexAt(cell.column, (cell.row + 1) * cols, cols, leftHanded)
    }

    enum class Direction { Left, Right, Up, Down }

    /**
     * The slot next to [index] on screen in [direction], among [count] filled slots, or null at an
     * edge. Used by the screen reader's Move actions, so "Move left" always moves left on screen.
     */
    fun neighbor(index: Int, direction: Direction, columns: Int, count: Int, leftHanded: Boolean): Int? {
        if (index !in 0 until count) return null
        val cols = columns.coerceAtLeast(1)
        val cell = cellOf(index, cols, leftHanded)
        val next = when (direction) {
            Direction.Left -> cell.copy(column = cell.column - 1)
            Direction.Right -> cell.copy(column = cell.column + 1)
            Direction.Up -> cell.copy(row = cell.row + 1)
            Direction.Down -> cell.copy(row = cell.row - 1)
        }
        if (next.column !in 0 until cols || next.row < 0) return null
        return indexOf(next, cols, leftHanded).takeIf { it in 0 until count }
    }
}

/** The home page's items by page: each inner list is one page in slot order. Always at least one page. */
typealias HomePages = List<List<String>>

/** Where an item sat on the home page ([page], then [index] within it), so an undo can put it back. */
data class HomeSlot(val page: Int, val index: Int)

/**
 * The rules of the home page's contents, as plain functions over stored link keys (see [ItemKeys])
 * in slot order, one list per page ([HomePages]). Pages are swiped left to right in list order (the
 * same in either hand); every function takes the page it works on.
 *
 * Hidden apps keep their place in the stored list but are never shown while hidden, so unhiding puts
 * them back where they were. That means a hidden app does not take a cell: unhiding one on a full grid
 * leaves the last item stored but past what fits, until something is removed. Nothing here touches the
 * platform.
 */
object HomeLayout {
    /** The first page, the one the launcher opens on. */
    const val FIRST_PAGE = 0

    /** The most pages the home screen may have. */
    const val MAX_PAGES = 10

    /** Stored on a line of its own between pages. No key starts with '#', so it can't clash with one. */
    const val PAGE_SEPARATOR = "#page"

    /** What a key can be resolved against right now, for [prune]. Null sets are "not known now, keep everything". */
    class Catalog(
        /** [AppEntry.linkKey] of every installed launchable app, hidden ones included. */
        val appKeys: Set<String>,
        /** Packages with an installed app. */
        val installedPackages: Set<String>,
        /** Shortcut keys, or null while shortcuts are off or not loaded. */
        val shortcutKeys: Set<String>? = null,
        /** Contact keys, or null while contacts are off or not loaded. */
        val contactKeys: Set<String>? = null,
        /** Device setting keys the launcher knows (the whole catalog, not only the searchable ones). */
        val deviceSettingKeys: Set<String> = emptySet(),
        /** Custom link keys that exist, or null while links are not loaded. */
        val customKeys: Set<String>? = null,
        /**
         * Whether a package missing from [installedPackages] is still on the device (asked of the
         * system), so an app that is only being updated or is briefly disabled keeps its place.
         */
        val stillInstalled: (String) -> Boolean = { false },
        /**
         * The user id (the part after '#' in app and shortcut keys) of the profile the launcher runs in.
         * Only keys of that user are ever pruned: [installedPackages] and [stillInstalled] describe that
         * user alone, and a work profile or Private Space that is locked or paused lists no apps for a
         * while without them being gone. Null prunes every user, which is only right when the lists cover all.
         */
        val mainUser: String? = null,
    )

    /** What [key] is stored as: a linked item counts as its contact, but a custom link stays its own tile. */
    fun canonicalKey(key: String, links: LinkState): String =
        if (ItemKeys.isCustom(key)) key else History.canonicalKey(key, links)

    /** [pages] with keys canonical, no duplicates anywhere (the first one wins), same order. At least one page. */
    fun normalize(pages: HomePages, links: LinkState): HomePages {
        val seen = HashSet<String>()
        return pages.map { page -> page.map { canonicalKey(it, links) }.filter { seen.add(it) } }.ifEmpty { listOf(emptyList()) }
    }

    /** The keys of [page] to show, in slot order: without hidden apps and shortcuts of fully hidden packages. */
    fun shownKeys(
        pages: HomePages,
        links: LinkState,
        hidden: Set<String>,
        concealedPackages: Set<String>,
        page: Int = FIRST_PAGE,
    ): List<String> =
        AppVisibility.dockKeys(normalize(pages, links).getOrElse(page) { emptyList() }, hidden, concealedPackages)

    /** The page [key] (or what it counts as) is on, or null if it is on none. */
    fun pageOf(pages: HomePages, key: String, links: LinkState): Int? {
        val canonical = canonicalKey(key, links)
        return normalize(pages, links).indexOfFirst { canonical in it }.takeIf { it >= 0 }
    }

    /** True when [key] (or what it counts as now) is on any page. */
    fun contains(pages: HomePages, key: String, links: LinkState): Boolean = pageOf(pages, key, links) != null

    /**
     * [pages] with [key] inserted on [page] at slot [at] (clamped; null = after the last), unchanged if it
     * is on a page already. A page past the end is created.
     */
    fun add(pages: HomePages, key: String, links: LinkState, at: Int? = null, page: Int = FIRST_PAGE): HomePages {
        val canonical = canonicalKey(key, links)
        val current = normalize(pages, links)
        if (current.any { canonical in it }) return current
        val target = page.coerceAtLeast(0)
        val grown = current + List((target + 1 - current.size).coerceAtLeast(0)) { emptyList<String>() }
        val onPage = grown[target]
        val index = (at ?: onPage.size).coerceIn(0, onPage.size)
        return grown.mapIndexed { i, keys -> if (i == target) keys.toMutableList().also { it.add(index, canonical) } else keys }
    }

    /** [pages] without [key] (or what counts as it), plus the slot it had (null if it wasn't there), for undo. */
    fun remove(pages: HomePages, key: String, links: LinkState): Pair<HomePages, HomeSlot?> {
        val canonical = canonicalKey(key, links)
        val current = normalize(pages, links)
        val page = current.indexOfFirst { canonical in it }
        if (page < 0) return current to null
        val index = current[page].indexOf(canonical)
        return current.mapIndexed { i, keys -> if (i == page) keys.filterIndexed { j, _ -> j != index } else keys } to HomeSlot(page, index)
    }

    /** Undo of [remove]: [key] back at [slot] (the end of the first page when it has none). */
    fun restore(pages: HomePages, key: String, slot: HomeSlot?, links: LinkState): HomePages =
        add(pages, key, links, at = slot?.index, page = slot?.page ?: FIRST_PAGE)

    /**
     * [pages] with [page] rearranged so the keys in [shown] (what is on screen there, in its new order) sit
     * in that order. Keys that are stored but not on screen (hidden apps, or ones that don't fit after a
     * rotation) keep their places. A key in [shown] that isn't stored yet (dropped in from search)
     * is inserted after the shown key before it. A key in [shown] that is stored on another page (an
     * item dragged over from a neighbouring page) moves here.
     */
    fun applyShownOrder(pages: HomePages, shown: List<String>, links: LinkState, page: Int = FIRST_PAGE): HomePages {
        val normalized = normalize(pages, links)
        val grown = normalized + List((page + 1 - normalized.size).coerceAtLeast(0)) { emptyList<String>() }
        val wanted = shown.map { canonicalKey(it, links) }.distinct()
        val moving = wanted.toSet()
        // What moves here leaves its old page; everything else there stays put.
        val cleared = grown.mapIndexed { i, keys -> if (i == page) keys else keys.filter { it !in moving } }
        val current = cleared[page].toMutableList()
        wanted.forEachIndexed { i, key ->
            if (key in current) return@forEachIndexed
            val before = wanted.subList(0, i).lastOrNull { it in current }
            current.add(if (before == null) 0 else current.indexOf(before) + 1, key)
        }
        val ordered = Favorites.applyOrder(current, wanted)
        return cleared.mapIndexed { i, keys -> if (i == page) ordered else keys }
    }

    /**
     * [pages] with [key] (or what counts as it) moved to the end of page [to] (or slot [at] there); a page
     * past the end is created. Unchanged when it is on no page or already on [to].
     */
    fun moveToPage(pages: HomePages, key: String, links: LinkState, to: Int, at: Int? = null): HomePages {
        val current = normalize(pages, links)
        val from = pageOf(current, key, links) ?: return current
        if (from == to || to < 0) return current
        val (without, _) = remove(current, key, links)
        return add(without, key, links, at = at, page = to)
    }

    /** [pages] with an empty page inserted at [at] (clamped; null = after the last). Unchanged at [MAX_PAGES]. */
    fun addPage(pages: HomePages, at: Int? = null): HomePages {
        val current = pages.ifEmpty { listOf(emptyList()) }
        if (current.size >= MAX_PAGES) return current
        val index = (at ?: current.size).coerceIn(0, current.size)
        return current.toMutableList().also { it.add(index, emptyList()) }
    }

    /**
     * [pages] without page [page], plus the keys it held (for undo). The last page left is emptied
     * instead, so there is always one page. Unchanged (and no keys) for a page that doesn't exist.
     */
    fun removePage(pages: HomePages, page: Int): Pair<HomePages, List<String>> {
        if (page !in pages.indices) return pages.ifEmpty { listOf(emptyList()) } to emptyList()
        val keys = pages[page]
        if (pages.size == 1) return listOf(emptyList<String>()) to keys
        return pages.filterIndexed { i, _ -> i != page } to keys
    }

    /** Undo of [removePage]: [keys] back as page [page] (clamped), leaving out any that is on a page again. */
    fun insertPage(pages: HomePages, page: Int, keys: List<String>, links: LinkState): HomePages {
        val current = normalize(pages, links)
        val elsewhere = current.flatten().toSet()
        val back = keys.map { canonicalKey(it, links) }.distinct().filter { it !in elsewhere }
        // The only page was emptied rather than removed: fill it again.
        if (current.size == 1 && current[0].isEmpty()) return listOf(back)
        val index = page.coerceIn(0, current.size)
        return current.toMutableList().also { it.add(index, back) }
    }

    /** [pages] with page [from] moved to position [to] (both clamped); the others keep their order. */
    fun movePage(pages: HomePages, from: Int, to: Int): HomePages {
        if (from !in pages.indices) return pages
        val target = to.coerceIn(0, pages.lastIndex)
        if (from == target) return pages
        return pages.toMutableList().also { it.add(target, it.removeAt(from)) }
    }

    /**
     * [pages] without the empty pages at the end, except up to page [keep] (the one on screen, which may
     * have just been made to drop something on). Empty pages between filled ones stay: the user removes
     * those. There is always at least one page.
     */
    fun trimEmptyTail(pages: HomePages, keep: Int = FIRST_PAGE): HomePages {
        var end = pages.size
        while (end > 1 && end - 1 > keep && pages[end - 1].isEmpty()) end--
        return if (end == pages.size) pages.ifEmpty { listOf(emptyList()) } else pages.take(end)
    }

    /**
     * Where something added from a menu goes: [preferred] (the page on screen) when it has room, else the
     * first page with room, else a new page after the last (index [shownCounts].size), or null when every
     * page is full and there are already [MAX_PAGES]. [shownCounts] is how many items each page shows.
     */
    fun pageWithRoom(shownCounts: List<Int>, capacity: Int, preferred: Int): Int? {
        if (preferred in shownCounts.indices && shownCounts[preferred] < capacity) return preferred
        val first = shownCounts.indexOfFirst { it < capacity }
        if (first >= 0) return first
        return shownCounts.size.takeIf { it < MAX_PAGES }
    }

    /**
     * [pages] without what is gone for good: uninstalled apps, shortcuts of uninstalled packages or
     * that their app removed, deleted contacts, deleted custom links and device settings the launcher no
     * longer knows. Anything that can't be checked right now (a source switched off, not loaded, or
     * another profile than [Catalog.mainUser]) is kept. Call only once apps are loaded ([Catalog.appKeys] not empty).
     */
    fun prune(pages: HomePages, catalog: Catalog): HomePages {
        if (catalog.appKeys.isEmpty()) return pages
        return pages.map { page -> page.filter { key -> !isGone(key, catalog) } }
    }

    private fun isGone(key: String, catalog: Catalog): Boolean {
        val user = catalog.mainUser
        if (user != null && (ItemKeys.isShortcut(key) || key.startsWith(ItemKeys.APP)) && userOf(key) != user) return false
        return when {
            key.startsWith(ItemKeys.APP) -> !(
                key in catalog.appKeys ||
                    appPackage(key)?.let { it in catalog.installedPackages || catalog.stillInstalled(it) } ?: false
                )
            ItemKeys.isShortcut(key) -> {
                val pkg = AppVisibility.shortcutPackage(key)
                when {
                    pkg != null && pkg !in catalog.installedPackages -> !catalog.stillInstalled(pkg)
                    catalog.shortcutKeys != null -> key !in catalog.shortcutKeys
                    else -> false
                }
            }
            ItemKeys.isContact(key) -> catalog.contactKeys?.let { key !in it } ?: false
            ItemKeys.isDeviceSetting(key) -> key !in catalog.deviceSettingKeys
            ItemKeys.isCustom(key) -> catalog.customKeys?.let { key !in it } ?: false
            else -> false
        }
    }

    /** The user id of an app or shortcut key (the part after the last '#'), or null if it has none. */
    fun userOf(key: String): String? = key.substringAfterLast('#', "").takeIf { it.isNotEmpty() }

    /** Package of an app key (`app:package/activity#user`), otherwise null. */
    fun appPackage(key: String): String? {
        val rest = AppVisibility.appKeyOf(key) ?: return null
        val slash = rest.indexOf('/')
        return rest.take(slash).takeIf { slash > 0 }
    }

    /**
     * The stored text: the keys one per line, pages told apart by a [PAGE_SEPARATOR] line. One page is
     * just the keys, which is also the format saved before pages existed.
     */
    fun encode(pages: HomePages): String = pages.joinToString("\n$PAGE_SEPARATOR\n") { it.joinToString("\n") }

    /** The pages in [text]. Text saved before pages existed (no separator line) is one page, page 0. A key is kept once. */
    fun decode(text: String?): HomePages {
        val seen = HashSet<String>()
        val pages = ArrayList<MutableList<String>>().apply { add(ArrayList()) }
        for (line in text.orEmpty().split('\n')) {
            when {
                line == PAGE_SEPARATOR -> pages.add(ArrayList())
                line.isNotBlank() && seen.add(line) -> pages.last().add(line)
            }
        }
        return pages
    }
}

/**
 * The persisted home page, in slot order per page, in the launcher's main preferences (so it is backed
 * up and restored with the favorites and other layout; see backup_rules.xml). Small, read at once.
 */
class HomeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("arcessa", Context.MODE_PRIVATE)
    private val _entries = MutableStateFlow(HomeLayout.decode(prefs.getString(PREF_HOME, null)))

    /** Stored keys per page, in slot order. */
    val entries: StateFlow<HomePages> = _entries

    fun change(transform: (HomePages) -> HomePages) {
        val before = _entries.value
        _entries.update(transform)
        if (_entries.value != before) prefs.edit().putString(PREF_HOME, HomeLayout.encode(_entries.value)).apply()
    }

    private companion object {
        const val PREF_HOME = "home_layout"
    }
}
