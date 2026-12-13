package com.psyberition.indexium.update

/** Build-specific switches for shared UI. */
object Distribution {
    /**
     * No Support / Donate link in the Play build: Google Play's payments policy restricts steering users to
     * outside payment methods, and a GitHub Sponsors link can be read that way.
     */
    const val SHOW_DONATE_LINK = false
}
