package com.psyberition.indexium.data

/**
 * The home screen's first history, most recent first (the home page draws the newest card at the
 * bottom). The launcher does not store a clock time on a history row, so this order is the recency:
 * it is written once, when the demo install has no history yet, and reads as use from this session.
 * Searches are not history items; a search does not record a card.
 */
object DemoHistory {
    sealed interface Item {
        data class App(val packageName: String) : Item
        data class Contact(val name: String) : Item
    }

    private data class AppStep(val packages: List<String>)
    private data class ContactStep(val name: String)

    private val script: List<Any> = listOf(
        AppStep(listOf("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.messaging", "com.android.mms")),
        ContactStep("Marisol Quinn Ellery"),
        AppStep(listOf("com.android.chrome", "org.mozilla.firefox", "com.sec.android.app.sbrowser", "com.brave.browser")),
        AppStep(listOf("com.spotify.music", "com.google.android.apps.youtube.music", "com.apple.android.music")),
        AppStep(listOf("com.google.android.apps.maps", "com.waze")),
        ContactStep("Theo Marsh"),
        AppStep(listOf("com.google.android.GoogleCamera", "com.sec.android.app.camera", "com.android.camera2", "com.android.camera")),
        AppStep(listOf("com.google.android.youtube")),
        AppStep(listOf("com.google.android.calendar", "com.samsung.android.calendar", "com.android.calendar")),
        AppStep(listOf("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.android.gallery3d")),
        AppStep(listOf("com.google.android.dialer", "com.samsung.android.dialer", "com.android.dialer")),
        AppStep(listOf("com.google.android.gm")),
        AppStep(listOf("com.instagram.android")),
        AppStep(listOf("com.android.settings")),
    )

    /** Apps that are installed, plus the two contacts when they are in [contactNames]. Most recent first. */
    fun plan(installed: Set<String>, contactNames: Set<String>): List<Item> = script.mapNotNull { step ->
        when (step) {
            is AppStep -> step.packages.firstOrNull { it in installed }?.let { Item.App(it) }
            is ContactStep -> if (step.name in contactNames) Item.Contact(step.name) else null
            else -> null
        }
    }
}
