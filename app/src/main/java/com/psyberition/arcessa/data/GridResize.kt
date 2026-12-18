package com.psyberition.arcessa.data

/** Helpers for a grid that changed size (Home pages, the dock), so the notice with Undo can say what moved. */
object GridResize {
    /** How many keys of [before] are in a different page or slot in [after] (a key that is gone counts as moved). */
    fun moved(before: List<List<String>>, after: List<List<String>>): Int {
        fun places(pages: List<List<String>>): Map<String, Pair<Int, Int>> {
            val out = HashMap<String, Pair<Int, Int>>()
            pages.forEachIndexed { p, keys -> keys.forEachIndexed { i, key -> if (key != HomeLayout.EMPTY && key != HomeLayout.KEPT_LINE && key != HomeLayout.HOME_LINE) out[key] = p to i } }
            return out
        }
        val was = places(before)
        val now = places(after)
        return was.count { (key, place) -> now[key] != place }
    }

    /** The notice's text for [moved] items. */
    fun message(what: String, moved: Int): String =
        if (moved == 1) "1 $what moved to fit the new size" else "$moved $what moved to fit the new size"
}
