package com.psyberition.arcessa.update

/** Build-specific switches for shared UI. */
object Distribution {
    /**
     * No Support / Donate link in the Play build: Google Play's payments policy restricts steering users to
     * outside payment methods, and a GitHub Sponsors link can be read that way.
     */
    const val SHOW_DONATE_LINK = false

    /** The build's name, shown under System > Updates and in feedback reports. */
    const val NAME = "Play"

    /** What System > Updates says when this build has no updater of its own. */
    const val UPDATE_NOTE = "Updates come through Google Play."
}
