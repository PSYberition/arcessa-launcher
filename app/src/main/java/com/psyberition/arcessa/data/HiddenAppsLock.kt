package com.psyberition.arcessa.data

/**
 * The optional screen lock for the hidden-apps list ("Require screen lock for hidden apps", off by
 * default). Plain logic, so it is unit tested; showing the system prompt lives in the UI.
 *
 * The lock only applies while the device has a secure screen lock. If the user removes the screen
 * lock, the stored setting is kept but stops applying, so the list cannot become unreachable.
 */
object HiddenAppsLock {
    /** Why the setting is disabled when the device has no screen lock. */
    const val NO_SCREEN_LOCK_REASON = "No screen lock is set up on this device"

    /** Android 11 (API 30) added BIOMETRIC_WEAK | DEVICE_CREDENTIAL to the biometric prompt. */
    const val COMBINED_AUTHENTICATORS_MIN_SDK = 30

    /** Whether opening the hidden-apps list (or turning the setting off) must ask for authentication. */
    fun lockActive(settingOn: Boolean, deviceSecure: Boolean): Boolean = settingOn && deviceSecure

    /** The disabled reason for the setting row, or null when the device can use it. */
    fun unavailableReason(deviceSecure: Boolean): String? =
        if (deviceSecure) null else NO_SCREEN_LOCK_REASON

    /** Whether the hidden-apps list may be shown: either the lock is off, or it was unlocked this visit. */
    fun canShow(settingOn: Boolean, deviceSecure: Boolean, unlocked: Boolean): Boolean =
        !lockActive(settingOn, deviceSecure) || unlocked

    /** Whether the prompt can offer biometrics and the screen lock together (API 30+). */
    fun usesCombinedAuthenticators(sdkInt: Int): Boolean = sdkInt >= COMBINED_AUTHENTICATORS_MIN_SDK
}
