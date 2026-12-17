package com.psyberition.arcessa.data

/** A store page that System > Updates can link to (#85). */
enum class StorePage(val label: String, val failureToast: String) {
    Play("View on Google Play", "Nothing on this device can open Google Play"),
    Fdroid("View on F-Droid", "No browser found to open F-Droid"),
    Github("View releases on GitHub", "No browser found to open GitHub"),
}

/**
 * System > Updates (#85): which store page this build links to. The build flavor decides first, so the
 * Play build always links to Play and the F-Droid build to F-Droid. Only the GitHub build (which can be
 * sideloaded or installed by a store or another updater) looks at [installer], the package that installed
 * it: Google Play or F-Droid pick their page, anything else (or unknown) falls back to GitHub releases.
 * The demo build links to GitHub releases. Pure, so it is unit tested.
 */
object StoreLink {
    /** The published package; the demo build's ".demo" suffix is not a store listing. */
    const val PACKAGE = "com.psyberition.arcessa"

    const val PLAY_INSTALLER = "com.android.vending"
    val FDROID_INSTALLERS = setOf("org.fdroid.fdroid", "org.fdroid.basic")

    fun page(buildName: String, installer: String?): StorePage = when (buildName) {
        "Play" -> StorePage.Play
        "F-Droid" -> StorePage.Fdroid
        "GitHub" -> when (installer) {
            PLAY_INSTALLER -> StorePage.Play
            in FDROID_INSTALLERS -> StorePage.Fdroid
            else -> StorePage.Github
        }
        else -> StorePage.Github
    }

    /** The links to try in order: Play opens its app first, then the web listing. */
    fun urls(page: StorePage): List<String> = when (page) {
        StorePage.Play -> listOf("market://details?id=" + PACKAGE, "https://play.google.com/store/apps/details?id=" + PACKAGE)
        StorePage.Fdroid -> listOf("https://f-droid.org/packages/" + PACKAGE + "/")
        StorePage.Github -> listOf("https://github.com/PSYberition/arcessa-launcher/releases/latest")
    }

    /** True when this build reads the installer to pick its page. */
    fun usesInstaller(buildName: String): Boolean = buildName == "GitHub"
}
