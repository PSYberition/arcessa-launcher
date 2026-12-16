package com.psyberition.arcessa.data

/** How the hidden-apps list is protected. [stored] is what is saved. */
enum class HiddenLockMode(val stored: String, val label: String) {
    /** No lock: the default. */
    None("none", "None"),

    /** The device's own screen lock (fingerprint, face, PIN, pattern or password). */
    Device("device", "Device"),

    /** An app-only PIN, kept as a salted hash (see [PinHash]). */
    Pin("pin", "Custom PIN");

    companion object {
        fun fromStored(value: String?): HiddenLockMode? = entries.firstOrNull { it.stored == value }
    }
}

/** What choosing a lock in the picker leads to. See [HiddenAppsLock.plan]. */
enum class LockStep {
    /** Already the current lock. */
    NoChange,

    /** The device has no screen lock: send the user to Android's settings to set one up. */
    SetUpDeviceLock,

    /** Apply right away (no lock is set yet, so there is nothing to confirm). */
    Apply,

    /** Ask for the current lock first, then apply. */
    VerifyThenApply,
}

/** The outcome of [HiddenAppsLock.plan]: [askNewPin] is true when a new PIN must be entered before applying. */
data class LockPlan(val step: LockStep, val askNewPin: Boolean = false)

/**
 * The lock for the hidden-apps list (None, Device or Custom PIN; None by default). Plain logic, so it
 * is unit tested; the system prompt and the PIN dialogs live in the UI.
 *
 * A lock only applies while it can work: Device needs a secure screen lock on the phone, and Custom PIN
 * needs a saved PIN (a restored backup has none, because the PIN is never backed up). Otherwise the
 * stored choice is kept but stops applying, so the list can't become unreachable.
 */
object HiddenAppsLock {
    /** Android 11 (API 30) added BIOMETRIC_WEAK | DEVICE_CREDENTIAL to the biometric prompt. */
    const val COMBINED_AUTHENTICATORS_MIN_SDK = 30

    /** Shown with the Custom PIN option. The PIN lives only on this phone. */
    const val PIN_BACKUP_NOTE =
        "The PIN stays on this phone. It is not included in Android backups or transfers, so after a " +
            "restore your hidden apps stay hidden but are not protected until you set a new lock."

    /** Shown next to the Custom PIN option: what happens when the PIN is forgotten. */
    const val FORGOT_PIN_NOTE =
        "If you forget the PIN, your device lock can open the list. Without a device lock, clear Arcessa's " +
            "storage in Android Settings > Apps > Arcessa > Storage, which also clears the hidden list."

    /** Settings > Hidden apps lock key used before 1.4.0 (a plain on/off for the device lock). */
    const val LEGACY_PREF_DEVICE_LOCK = "hidden_apps_lock"

    /**
     * The mode to start with. A saved choice wins; otherwise someone who had the old "Require screen
     * lock for hidden apps" setting on keeps the Device lock, and everyone else starts with None.
     */
    fun initialMode(stored: String?, legacyDeviceLockOn: Boolean): HiddenLockMode =
        HiddenLockMode.fromStored(stored) ?: if (legacyDeviceLockOn) HiddenLockMode.Device else HiddenLockMode.None

    /** The mode that really applies now. */
    fun effectiveMode(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean): HiddenLockMode = when (mode) {
        HiddenLockMode.Device -> if (deviceSecure) mode else HiddenLockMode.None
        HiddenLockMode.Pin -> if (pinSet) mode else HiddenLockMode.None
        HiddenLockMode.None -> mode
    }

    /** Whether opening the hidden-apps list needs authentication. */
    fun lockActive(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean): Boolean =
        effectiveMode(mode, deviceSecure, pinSet) != HiddenLockMode.None

    /** Whether the hidden-apps list may be shown: either no lock applies, or it was unlocked this visit. */
    fun canShow(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean, unlocked: Boolean): Boolean =
        !lockActive(mode, deviceSecure, pinSet) || unlocked

    /**
     * What choosing [target] does when [current] (the effective mode) is set. Switching away from a lock,
     * and changing the PIN, ask for the current lock first; setting a first lock does not.
     */
    fun plan(current: HiddenLockMode, target: HiddenLockMode, deviceSecure: Boolean): LockPlan {
        if (target == HiddenLockMode.Device && !deviceSecure) return LockPlan(LockStep.SetUpDeviceLock)
        val askNewPin = target == HiddenLockMode.Pin
        return when {
            current == HiddenLockMode.None -> if (target == HiddenLockMode.None) LockPlan(LockStep.NoChange) else LockPlan(LockStep.Apply, askNewPin)
            current == target && target != HiddenLockMode.Pin -> LockPlan(LockStep.NoChange)
            else -> LockPlan(LockStep.VerifyThenApply, askNewPin)
        }
    }

    /**
     * Hidden apps page > Unhide all removes the lock along with the hidden list, so with a lock set it
     * has to pass that lock first, even though the page is already open. With None the confirm is enough.
     */
    fun unhideAllNeedsLock(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean): Boolean =
        lockActive(mode, deviceSecure, pinSet)

    /**
     * Settings > Factory reset: with a hidden-apps lock set (Device or Custom PIN) the reset has to pass
     * that lock first, so it can't be used to get rid of the lock and the hidden list. With None it stays
     * as it was.
     */
    fun factoryResetNeedsLock(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean): Boolean =
        lockActive(mode, deviceSecure, pinSet)

    /**
     * The line in the reset confirm dialog for the one case with no in-app way back: a Custom PIN is set
     * and the phone has no screen lock to fall back on (so a forgotten PIN can only end in a reset, which
     * now asks for that PIN).
     */
    fun factoryResetForgotPinHint(mode: HiddenLockMode, deviceSecure: Boolean, pinSet: Boolean): String? =
        if (effectiveMode(mode, deviceSecure, pinSet) == HiddenLockMode.Pin && !deviceSecure) FORGOT_PIN_STORAGE_HINT else null

    /** Shown in the reset confirm dialog; see [factoryResetForgotPinHint]. */
    const val FORGOT_PIN_STORAGE_HINT =
        "Forgot your PIN? Clear Arcessa's storage in Android Settings > Apps > Arcessa > Storage."

    /** Whether the prompt can offer biometrics and the screen lock together (API 30+). */
    fun usesCombinedAuthenticators(sdkInt: Int): Boolean = sdkInt >= COMBINED_AUTHENTICATORS_MIN_SDK
}
