package com.psyberition.arcessa.data

/**
 * Whether the device can support a setting. Any setting the current device cannot support is shown
 * disabled in Settings, cannot be changed, and its info panel says "Disabled for your device"
 * followed by the reason. To add a case, add a function here, set SettingEntry.unavailableReason on
 * the row, and ignore clicks on it in the handler. The stored value of a disabled setting is never
 * changed, so it applies again once the device supports it.
 */
data class DeviceProfile(
    /** The Android version the device runs, android.os.Build.VERSION.SDK_INT. */
    val sdkInt: Int,
    /** The target SDK the app was built with. */
    val targetSdk: Int,
    /** The smallest screen width in dp, which changes when a foldable folds or unfolds. */
    val smallestScreenWidthDp: Int,
)

object SettingAvailability {
    const val DISABLED_PREFIX = "Disabled for your device"

    /** Android 16 (API 36) and newer. */
    const val LARGE_SCREEN_ORIENTATION_MIN_SDK = 36

    /** Large screens are those whose smallest width is at least 600dp. */
    const val LARGE_SCREEN_MIN_WIDTH_DP = 600

    /**
     * Why Force portrait cannot work on this device, or null when it can. From Android 16, apps that
     * target API 36 or higher have their orientation locks ignored on screens of at least sw600dp:
     * tablets, unfolded foldables and large windows. The check uses the current configuration, so it
     * follows a fold or unfold.
     */
    fun forcePortraitUnavailableReason(device: DeviceProfile): String? {
        val ignored = device.sdkInt >= LARGE_SCREEN_ORIENTATION_MIN_SDK &&
            device.targetSdk >= LARGE_SCREEN_ORIENTATION_MIN_SDK &&
            device.smallestScreenWidthDp >= LARGE_SCREEN_MIN_WIDTH_DP
        return if (ignored) {
            "Android 16 and newer lets apps on large screens and unfolded foldables rotate freely, so Arcessa can't keep this screen in portrait."
        } else {
            null
        }
    }

    /**
     * Why the "For you" surface style cannot be used on this device, or null when it can. It uses the
     * Material You colors, which exist from Android 12 (API 31). Below that the picker shows the
     * option disabled instead of hiding it.
     */
    fun forYouStyleUnavailableReason(sdkInt: Int): String? =
        if (SurfaceStyle.dynamicColorAvailable(sdkInt)) {
            null
        } else {
            "For you uses Material You colors, which need Android 12 or newer."
        }

    /**
     * Why App shortcuts can't be read, or null when they can. Android only lets the home app read other
     * apps' shortcuts, so without the default launcher role the Shortcuts page lists nothing. The stored
     * switches are not changed; they apply again once Arcessa is the default launcher.
     */
    fun shortcutsUnavailableReason(hasAccess: Boolean): String? =
        if (hasAccess) null else "Shortcuts can only be read while Arcessa is your default launcher."
}
