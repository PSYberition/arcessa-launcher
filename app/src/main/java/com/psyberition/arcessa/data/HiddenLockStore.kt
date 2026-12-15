package com.psyberition.arcessa.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * The saved hidden-apps lock: the mode and, for Custom PIN, the PIN's hash.
 *
 * It has its own preferences file, [PREFS_NAME], which is excluded from Android backup and device
 * transfer (see res/xml/backup_rules.xml and data_extraction_rules.xml). A restored phone therefore
 * starts with no lock and no PIN, while the hidden list itself (in the main preferences) comes along.
 */
class HiddenLockStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _mode: MutableStateFlow<HiddenLockMode>
    private val _pinSet: MutableStateFlow<Boolean>

    init {
        // The pre-1.4.0 device-lock setting lived in the main preferences. Carry it over once, then drop it.
        val main = app.getSharedPreferences("arcessa", Context.MODE_PRIVATE)
        val legacyOn = main.getBoolean(HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK, false)
        var mode = HiddenAppsLock.initialMode(prefs.getString(KEY_MODE, null), legacyOn)
        val pinSet = prefs.getString(KEY_PIN, null) != null
        // Custom PIN without a PIN (a damaged file) is no lock at all.
        if (mode == HiddenLockMode.Pin && !pinSet) mode = HiddenLockMode.None
        if (prefs.getString(KEY_MODE, null) != mode.stored) prefs.edit().putString(KEY_MODE, mode.stored).apply()
        if (main.contains(HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK)) {
            main.edit().remove(HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK).apply()
        }
        _mode = MutableStateFlow(mode)
        _pinSet = MutableStateFlow(pinSet)
    }

    /** The saved choice. Whether it applies right now is [HiddenAppsLock.effectiveMode]. */
    val mode: StateFlow<HiddenLockMode> = _mode.asStateFlow()

    /** Whether a PIN hash is saved. */
    val pinSet: StateFlow<Boolean> = _pinSet.asStateFlow()

    /** No lock. Any saved PIN is deleted. */
    fun setNone() = save(HiddenLockMode.None, pinRecord = null)

    /** The device's screen lock. Any saved PIN is deleted. */
    fun setDevice() = save(HiddenLockMode.Device, pinRecord = null)

    /** Custom PIN. Hashes off the main thread; [pin] must satisfy [PinHash.isValid]. */
    suspend fun setPin(pin: String) {
        val record = withContext(Dispatchers.Default) { PinHash.create(pin) }
        save(HiddenLockMode.Pin, record)
    }

    /** Whether [pin] is the saved PIN. Off the main thread. */
    suspend fun verifyPin(pin: String): Boolean {
        val record = prefs.getString(KEY_PIN, null)
        return withContext(Dispatchers.Default) { PinHash.verify(pin, record) }
    }

    private fun save(mode: HiddenLockMode, pinRecord: String?) {
        prefs.edit().apply {
            putString(KEY_MODE, mode.stored)
            if (pinRecord == null) remove(KEY_PIN) else putString(KEY_PIN, pinRecord)
        }.apply()
        _pinSet.value = pinRecord != null
        _mode.value = mode
    }

    companion object {
        /** Excluded from backup: the rules name `$PREFS_NAME.xml`. */
        const val PREFS_NAME = "arcessa_hidden_lock"
        private const val KEY_MODE = "mode"
        private const val KEY_PIN = "pin_hash"
    }
}
