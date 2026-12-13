package com.psyberition.indexium.data

/**
 * The apps a demo install may show. Each slot is one recognizable app: the first package that is
 * actually installed wins, and the rest are the usual substitutes (Pixel, AOSP, Samsung). Anything
 * not listed — personal apps, the real Indexium, work-profile copies — stays out of the drawer,
 * search and history.
 */
object DemoApps {
    val slots: List<List<String>> = listOf(
        listOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.samsung.android.dialer",
            "com.oneplus.dialer",
        ),
        listOf(
            "com.google.android.apps.messaging",
            "com.android.messaging",
            "com.android.mms",
            "com.samsung.android.messaging",
        ),
        listOf(
            "com.google.android.GoogleCamera",
            "com.google.android.apps.cameralite",
            "com.android.camera2",
            "com.android.camera",
            "com.sec.android.app.camera",
        ),
        listOf(
            "com.google.android.apps.photos",
            "com.google.android.apps.photosgo",
            "com.sec.android.gallery3d",
            "com.android.gallery3d",
        ),
        listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.sec.android.app.sbrowser",
        ),
        listOf("com.google.android.gm"),
        listOf("com.google.android.apps.maps"),
        listOf("com.google.android.youtube"),
        listOf(
            "com.google.android.calendar",
            "com.android.calendar",
            "com.samsung.android.calendar",
        ),
        listOf(
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.sec.android.app.clockpackage",
        ),
        listOf("com.android.settings"),
        listOf("com.android.vending"),
        listOf("com.spotify.music"),
        listOf(
            "com.google.android.calculator",
            "com.android.calculator2",
            "com.sec.android.app.popupcalculator",
        ),
        listOf(
            "com.google.android.apps.nbu.files",
            "com.sec.android.app.myfiles",
            "com.android.documentsui",
        ),
        listOf(
            "com.google.android.contacts",
            "com.android.contacts",
            "com.samsung.android.app.contacts",
            "com.motorola.contacts",
            "com.oplus.contacts",
            "com.oneplus.contacts",
        ),
        listOf("com.google.android.apps.docs"),
        listOf("com.google.android.keep"),
    )

    val allowedPackages: Set<String> = slots.flatten().toSet()

    /** Installed package for each slot, in slot order. A slot with nothing installed is skipped. */
    fun pickPackages(installed: Set<String>): List<String> =
        slots.mapNotNull { candidates -> candidates.firstOrNull { it in installed } }
}
