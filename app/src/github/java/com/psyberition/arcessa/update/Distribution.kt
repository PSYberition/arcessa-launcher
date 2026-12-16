package com.psyberition.arcessa.update

/** Build-specific switches for shared UI. */
object Distribution {
    /** Shows the Support / Donate row on the Credits page. */
    const val SHOW_DONATE_LINK = true

    /** The build's name, shown under System > Updates and in feedback reports. */
    const val NAME = "GitHub"

    /** What System > Updates says when this build has no updater of its own. */
    const val UPDATE_NOTE = "Updates come from GitHub releases."
}
