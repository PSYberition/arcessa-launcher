package com.psyberition.arcessa.data

/**
 * Search > Search apps (1.6) merges the old Default search into the app list: each app has a toggle
 * and a star, and exactly one app is starred (the default search).
 */
object SearchAppStar {
    /** Starring [packageName]: it becomes the default, and is turned on first when it was off. */
    fun enableOnStar(packageName: String, enabled: Set<String>): Boolean = packageName !in enabled

    /** Why a toggle can't be turned off, or null when it can: the starred app always stays on. */
    fun disableBlockedReason(packageName: String, turningOn: Boolean, starredPackage: String?): String? =
        if (!turningOn && packageName == starredPackage) "This is your default search. Star another app first to turn this one off" else null
}
