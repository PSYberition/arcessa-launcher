package com.psyberition.arcessa.data

/**
 * Home screen folders (#143). A folder is a tag shown as a tile on the Grid home: the tag is the single
 * source of truth for what is in it, so tagging an app anywhere puts it in every folder of that tag, and
 * renaming the tag renames the folder.
 *
 * A folder tile is stored in the home layout like any other item, as the key [PREFIX] + tag. Tags are
 * cleaned ([cleanTag]: lowercase, no commas or line breaks), so a folder key is always one line and never
 * starts with '#', which keeps it clear of the layout's own marker lines (#page, #empty and any other
 * '#' marker). Taking a tile off Home never touches the tag; only deleting the tag takes its tiles away.
 */
object HomeFolders {
    const val PREFIX = "folder:"

    /** The name a new folder starts with; later ones get a number ("folder 2"). */
    const val NEW_NAME = "folder"

    fun key(tag: String): String = PREFIX + tag

    fun isFolder(key: String): Boolean = key.startsWith(PREFIX)

    /** The tag of folder key [key], or null when it isn't one or names no valid tag. */
    fun tagOf(key: String): String? {
        if (!isFolder(key)) return null
        val tag = key.removePrefix(PREFIX)
        return tag.takeIf { it.isNotEmpty() && cleanTag(it) == it }
    }

    /** A folder key that can't be read back as a tag (a damaged or hand-edited file). */
    fun isMalformed(key: String): Boolean = isFolder(key) && tagOf(key) == null

    /** A free name for a new folder among [existing] tags: [NEW_NAME], then "folder 2", "folder 3"... */
    fun newName(existing: Collection<String>): String {
        val taken = existing.toHashSet()
        if (NEW_NAME !in taken) return NEW_NAME
        var n = 2
        while ("$NEW_NAME $n" in taken) n++
        return "$NEW_NAME $n"
    }

    /** [pages] with every tile of folder [old] now showing [new] (the tag was renamed); nothing moves. */
    fun renamed(pages: HomePages, old: String, new: String): HomePages {
        if (old == new) return pages
        val from = key(old)
        val to = key(new)
        return pages.map { page -> page.map { if (it == from) to else it } }
    }

    /** [pages] without the tiles of folder [tag] (the tag was deleted); each leaves its slot empty. */
    fun withoutTag(pages: HomePages, tag: String): HomePages {
        val gone = key(tag)
        return pages.map { page -> HomeLayout.trimSlots(page.map { if (it == gone) HomeLayout.EMPTY else it }) }
    }

    /** The saved layout [text] with folder keys that name no valid tag left as empty slots (on import). */
    fun sanitizeLayout(text: String): String {
        val pages = HomeLayout.decode(text)
        if (pages.none { page -> page.any(::isMalformed) }) return text
        return HomeLayout.encode(pages.map { page -> page.map { if (isMalformed(it)) HomeLayout.EMPTY else it } })
    }

    /** The apps of a folder in the order its preview and overlay list them: by the name shown. */
    fun <T> contents(apps: List<T>, tag: String, tagsOf: (T) -> List<String>, label: (T) -> String): List<T> =
        apps.filter { tag in tagsOf(it) }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, label))

    /** How many apps the tile's mini grid shows (2 x 2). */
    const val PREVIEW_COUNT = 4

    /**
     * Dropping an app on another app on Home (#143 review): hovering over the CENTER of the other app for
     * [FOLDER_DWELL_MS] arms making a folder of the two. A quick drop, or one on the edge, swaps them.
     */
    const val FOLDER_DWELL_MS = 500L

    /** The center zone of a slot, as a share of its width and height (0.5: the middle half of each). */
    const val FOLDER_CENTER_FRACTION = 0.5f

    /** Whether ([x], [y]) is in the center zone of the slot ([left], [top]) to ([right], [bottom]). */
    fun inCenterZone(
        x: Float,
        y: Float,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        fraction: Float = FOLDER_CENTER_FRACTION,
    ): Boolean {
        val halfW = (right - left) * fraction / 2f
        val halfH = (bottom - top) * fraction / 2f
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        return kotlin.math.abs(x - cx) <= halfW && kotlin.math.abs(y - cy) <= halfH
    }

    /**
     * Whether releasing an app over another app makes a folder of the two: only when it was held over the
     * center zone ([inCenter]) for at least [dwellMs] ([hoveredMs]). Otherwise the two swap, and no tag is made.
     */
    fun createsFolder(inCenter: Boolean, hoveredMs: Long, dwellMs: Long = FOLDER_DWELL_MS): Boolean =
        inCenter && hoveredMs >= dwellMs

    /**
     * The saved dock [text] with folder keys that name no valid tag left as empty slots (on import), as
     * [sanitizeLayout] does for Home.
     */
    fun sanitizeDock(text: String): String {
        val slots = Favorites.decode(text)
        if (slots.none(::isMalformed)) return text
        return Favorites.encode(slots.map { if (isMalformed(it)) HomeLayout.EMPTY else it })
    }

    /** Dock [stored] with every tile of folder [old] now showing [new] (the tag was renamed). */
    fun renamedDock(stored: List<String>, old: String, new: String): List<String> =
        if (old == new) stored else stored.map { if (it == key(old)) key(new) else it }

    /**
     * Home [pages] and dock [dock] after app [appKey] was dragged into a folder (#158): the app lives in the
     * folder now, so its own slot on Home or in the dock is left empty (nothing else moves). The drop's
     * reorder report can't do this itself: [HomeLayout.applySlots] keeps a stored key that is missing from
     * the slots on screen (it takes it for a hidden or not yet loaded item) and puts it back in its slot.
     */
    fun movedIntoFolder(pages: HomePages, dock: List<String>, appKey: String, links: LinkState): Pair<HomePages, List<String>> =
        HomeLayout.remove(pages, appKey, links).first to Favorites.remove(dock, appKey, links)

    /** Dock [stored] without the tiles of folder [tag] (the tag was deleted); each leaves its slot empty. */
    fun withoutTagDock(stored: List<String>, tag: String): List<String> {
        val gone = key(tag)
        if (gone !in stored) return stored
        return HomeLayout.trimSlots(stored.map { if (it == gone) HomeLayout.EMPTY else it })
    }
}
