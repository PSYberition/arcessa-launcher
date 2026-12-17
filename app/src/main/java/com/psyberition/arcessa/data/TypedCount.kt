package com.psyberition.arcessa.data

/** A grid count typed into a grid size window (1.6): a whole number from 1 to [MAX], for columns and rows alike. */
object TypedCount {
    const val MAX = 12

    /** The typed count, or null when [text] isn't a number from 1 to [MAX]. */
    fun parse(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..MAX }
}
