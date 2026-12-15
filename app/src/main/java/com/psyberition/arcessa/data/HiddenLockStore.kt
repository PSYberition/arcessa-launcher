package com.psyberition.arcessa.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    private val pinMutex = Mutex()

    /**
     * Checks [pin] against the saved PIN, with the wrong-PIN throttling of [PinThrottle]: while a wait
     * is running the PIN is not checked and the answer carries the time left. Off the main thread;
     * one check at a time, so two taps can't skip the count.
     */
    suspend fun verifyPin(pin: String): PinResult = pinMutex.withLock {
        withContext(Dispatchers.Default) {
            val record = prefs.getString(KEY_PIN, null)
            val left = pinWaitMs()
            when {
                record == null -> PinResult(false)
                left > 0L -> PinResult(false, left)
                PinHash.verify(pin, record) -> {
                    saveThrottle(ThrottleState())
                    PinResult(true)
                }
                else -> {
                    val next = PinThrottle.afterWrong(loadThrottle(), wallNow(), elapsedNow(), bootCount())
                    saveThrottle(next)
                    PinResult(false, PinThrottle.remainingMs(next, wallNow(), elapsedNow(), bootCount()))
                }
            }
        }
    }

    /** How long the PIN is blocked for after wrong tries, in ms; 0 when it can be entered. */
    fun pinWaitMs(): Long = PinThrottle.remainingMs(loadThrottle(), wallNow(), elapsedNow(), bootCount())

    private fun wallNow() = System.currentTimeMillis()
    private fun elapsedNow() = SystemClock.elapsedRealtime()
    private fun bootCount() = Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private fun loadThrottle() = ThrottleState(
        failures = prefs.getInt(KEY_FAILURES, 0),
        waitMs = prefs.getLong(KEY_WAIT_MS, 0L),
        startedWall = prefs.getLong(KEY_STARTED_WALL, 0L),
        startedElapsed = prefs.getLong(KEY_STARTED_ELAPSED, 0L),
        bootCount = prefs.getInt(KEY_BOOT, 0),
    )

    /** Written with commit(): a wrong try must be on disk before the next one, even if the app dies. */
    private fun saveThrottle(state: ThrottleState) {
        prefs.edit()
            .putInt(KEY_FAILURES, state.failures)
            .putLong(KEY_WAIT_MS, state.waitMs)
            .putLong(KEY_STARTED_WALL, state.startedWall)
            .putLong(KEY_STARTED_ELAPSED, state.startedElapsed)
            .putInt(KEY_BOOT, state.bootCount)
            .commit()
    }

    private fun save(mode: HiddenLockMode, pinRecord: String?) {
        // A new lock (or none) starts with a clean count.
        saveThrottle(ThrottleState())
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
        private const val KEY_FAILURES = "pin_failures"
        private const val KEY_WAIT_MS = "pin_wait_ms"
        private const val KEY_STARTED_WALL = "pin_wait_started_wall"
        private const val KEY_STARTED_ELAPSED = "pin_wait_started_elapsed"
        private const val KEY_BOOT = "pin_wait_boot"
    }
}
