package com.psyberition.arcessa.data

import android.content.Context
import android.content.SharedPreferences

/**
 * System > Import / Export (#72): reads the stored settings into a [SettingsBackup] and writes an import
 * back. Only [SettingsBackup.FILES] are opened; the hidden-apps lock file is never touched.
 */
class SettingsBackupStore(context: Context) {
    private val app = context.applicationContext

    private fun prefs(file: String): SharedPreferences = app.getSharedPreferences(file, Context.MODE_PRIVATE)

    private fun values(file: String): Map<String, SettingsBackup.Value> =
        prefs(file).all.mapNotNull { (key, raw) -> SettingsBackup.Value.of(raw)?.let { key to it } }.toMap()

    private fun hidden(): Set<String> =
        AppVisibility.decode(prefs(SettingsBackup.MAIN).getString(AppVisibilityStore.PREF_HIDDEN, null))

    /** The settings as a backup file. */
    fun export(appVersion: String): String {
        val hidden = hidden()
        val files = SettingsBackup.FILES.associateWith { file -> SettingsBackup.exportable(file, values(file), hidden) }
        return SettingsBackup.encode(SettingsBackup.Backup(appVersion, files))
    }

    /** Whether the user ticked "Don't show again" on the security notice. */
    fun noticeHidden(): Boolean = prefs(SettingsBackup.MAIN).getBoolean(SettingsBackup.PREF_NOTICE_HIDDEN, false)

    fun hideNotice() {
        prefs(SettingsBackup.MAIN).edit().putBoolean(SettingsBackup.PREF_NOTICE_HIDDEN, true).apply()
    }

    /**
     * Replaces the settings with those in [text]. Returns false, with nothing changed, when [text] isn't a
     * readable Arcessa settings file or when a setting in it has a different type than the stored one.
     * Hidden apps, their lock and PIN, and the history are never changed.
     */
    fun import(text: String): Boolean {
        val backup = SettingsBackup.decode(text) ?: return false
        val hidden = hidden()
        val plans = LinkedHashMap<String, Map<String, SettingsBackup.Value?>>()
        for (file in SettingsBackup.FILES) {
            val current = values(file)
            val incoming = backup.files[file].orEmpty()
            for ((key, value) in incoming) {
                val existing = current[key] ?: continue
                if (existing::class != value::class) return false
            }
            plans[file] = SettingsBackup.plan(file, current, incoming, hidden)
        }
        for ((file, plan) in plans) {
            val edit = prefs(file).edit()
            for ((key, value) in plan) {
                when (value) {
                    null -> edit.remove(key)
                    is SettingsBackup.Value.B -> edit.putBoolean(key, value.v)
                    is SettingsBackup.Value.I -> edit.putInt(key, value.v)
                    is SettingsBackup.Value.L -> edit.putLong(key, value.v)
                    is SettingsBackup.Value.F -> edit.putFloat(key, value.v)
                    is SettingsBackup.Value.S -> edit.putString(key, value.v)
                    is SettingsBackup.Value.Strings -> edit.putStringSet(key, value.v)
                }
            }
            // Committed, not applied: the app restarts right after.
            edit.commit()
        }
        return true
    }
}
