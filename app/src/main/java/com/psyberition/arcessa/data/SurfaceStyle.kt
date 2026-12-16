package com.psyberition.arcessa.data

enum class SurfaceStyle(val label: String, val description: String) {
    Amoled("Amoled", "Solid black"),
    Dark("Dark", "Translucent black"),
    Transparent("Transparent", "No fill"),
    Light("Light", "Translucent white"),
    Flashbang("Flashbang", "Solid white"),
    ForYou("For you", "Material You colors from your wallpaper"),
    ;

    /** True when text and icons on the surface are dark. */
    val isLight: Boolean get() = this == Light || this == Flashbang

    companion object {
        /** The default on devices without Material You colors, and the fallback for a stored ForYou there. */
        val Default = Dark

        /** Material You dynamic colors exist from Android 12 (API 31). */
        const val DYNAMIC_COLOR_MIN_SDK = 31

        fun dynamicColorAvailable(sdkInt: Int): Boolean = sdkInt >= DYNAMIC_COLOR_MIN_SDK

        /** The style used when the user never chose one: For you on Android 12+, Dark below. */
        fun defaultFor(sdkInt: Int): SurfaceStyle = if (dynamicColorAvailable(sdkInt)) ForYou else Default

        /** The styles offered in the picker; For you is hidden below Android 12. */
        fun available(sdkInt: Int): List<SurfaceStyle> = entries.filter { it != ForYou || dynamicColorAvailable(sdkInt) }

        /**
         * The style to use. An explicit [stored] choice always wins, except a stored For you on a
         * device below Android 12, which falls back to [Default]. The key is only written when the
         * user picks a style, so a missing key means never set and gets [defaultFor].
         */
        /** The saved Border toggle: whether surfaces and cards get an outline, whatever the surface style. Off by default. */
        const val PREF_BORDER = "surface_border"

        /** Opacity of the outline the Border toggle draws, in the surface's text colour. */
        const val BORDER_ALPHA = 0.35f

        /**
         * The one-time Border migration. Border did not exist before, so a missing [borderSaved] means it was
         * never set. An existing user who had Transparent saved keeps that style's old faint outline by getting
         * Border on; everyone else (a fresh install, or another saved style) gets Border off. Once Border is
         * saved, the saved choice is returned as is and never overridden. The result is written on first load,
         * so the migration runs only once.
         */
        fun migrateBorder(borderSaved: Boolean?, storedStyle: String?): Boolean =
            borderSaved ?: (storedStyle == Transparent.name)

        fun resolve(stored: String?, sdkInt: Int): SurfaceStyle {
            val chosen = entries.firstOrNull { it.name == stored } ?: return defaultFor(sdkInt)
            return if (chosen == ForYou && !dynamicColorAvailable(sdkInt)) Default else chosen
        }
    }
}
