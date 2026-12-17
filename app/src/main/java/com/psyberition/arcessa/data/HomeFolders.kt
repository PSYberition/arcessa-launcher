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
}
