package com.psyberition.arcessa.update

/** Build-specific switches for shared UI. */
object Distribution {
    /** Shows the Support / Donate row on the Credits page. */
    const val SHOW_DONATE_LINK = true

    /** The build's name, shown under System > Updates and in feedback reports. */
    const val NAME = "Demo"

    /** What System > Updates says when this build has no updater of its own. */
    const val UPDATE_NOTE = "The demo build doesn't update itself."
}
