package com.psyberition.arcessa.data

/**
 * What happens when a favorite is added to a full dock: a snackbar says so and offers [ACTION], which
 * opens Settings at the Dock category's grid size card, so a row or column can be added right away.
 */
object DockFull {
    /** The snackbar's action. */
    const val ACTION = "Dock size"

    /** How long the snackbar stays. */
    const val SHOW_MILLIS = 6000L

    fun message(capacity: Int): String = "Favorites are full ($capacity)"
}

/** One "dock is full" prompt; [id] differs for each attempt, so asking again shows it again. */
data class DockFullPrompt(val capacity: Int, val id: Long)
