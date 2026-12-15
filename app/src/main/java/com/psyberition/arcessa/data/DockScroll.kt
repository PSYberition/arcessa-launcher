package com.psyberition.arcessa.data

/** When a scrolling dock row (more favorites than fit) moves itself, as plain logic so it is unit tested. */
object DockScroll {
    /**
     * Whether the row snaps to its thumb end now (on first layout, and whenever its content changes
     * size). Once the user has dragged the row it stays where they left it.
     */
    fun snapsToThumbEnd(overflow: Boolean, startAtEnd: Boolean, userScrolled: Boolean): Boolean =
        overflow && startAtEnd && !userScrolled
}
