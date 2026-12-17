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

    /** Packages whose every launcher activity is hidden, so their shortcuts reveal them too. */
    private fun concealedPackages(hidden: Set<String>): Set<String> {
        if (hidden.isEmpty()) return emptySet()
        val launcherApps = app.getSystemService(android.content.pm.LauncherApps::class.java) ?: return emptySet()
        val activities = runCatching {
            launcherApps.profiles.flatMap { user ->
                launcherApps.getActivityList(null, user).map { it.componentName.packageName to (it.componentName.flattenToString() + "#" + user.hashCode()) }
            }
        }.getOrDefault(emptyList())
        return AppVisibility.fullyHiddenPackages(activities, hidden)
    }

    /** The settings as a backup file. Hidden apps are left out everywhere they are named. */
    fun export(appVersion: String): String {
        val hidden = hidden()
        val concealed = concealedPackages(hidden)
        val files = SettingsBackup.FILES.associateWith { file -> SettingsBackup.exportable(file, values(file), hidden, concealed) }
        return SettingsBackup.encode(SettingsBackup.Backup(appVersion, files))
    }

    /** Whether the user ticked "Don't show again" on the security notice. */
    fun noticeHidden(): Boolean = prefs(SettingsBackup.MAIN).getBoolean(SettingsBackup.PREF_NOTICE_HIDDEN, false)

    fun hideNotice() {
        prefs(SettingsBackup.MAIN).edit().putBoolean(SettingsBackup.PREF_NOTICE_HIDDEN, true).apply()
    }

    /** Why an import was refused, or that it was applied. */
    enum class ImportResult { Ok, NotBackup, Empty, WrongType }

    /**
     * Replaces the settings with those in [text]. Nothing is changed unless [ImportResult.Ok] is returned:
     * [ImportResult.NotBackup] when [text] isn't a readable Arcessa settings file, [ImportResult.Empty] when
     * it holds no settings, and [ImportResult.WrongType] when a known setting in it has the wrong type.
     * Unknown keys are dropped. Hidden apps, their lock and PIN, and the history are never changed.
     */
    fun import(text: String): ImportResult {
        val backup = SettingsBackup.decode(text) ?: return ImportResult.NotBackup
        if (SettingsBackup.check(text) == SettingsBackup.ReadResult.Empty) return ImportResult.Empty
        val hidden = hidden()
        val concealed = concealedPackages(hidden)
        val plans = LinkedHashMap<String, Map<String, SettingsBackup.Value?>>()
        for (file in SettingsBackup.FILES) {
            // A prefs file missing from the backup is left untouched.
            val incoming = backup.files[file] ?: continue
            val current = values(file)
            for ((key, value) in incoming) {
                // Checked against the schema, whether or not the key is stored yet.
                val expected = SettingsBackup.expectedKind(file, key) ?: continue
                if (!SettingsBackup.accepts(file, key, value)) return ImportResult.WrongType
            }
            plans[file] = SettingsBackup.plan(file, current, incoming, hidden, concealed)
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
        return ImportResult.Ok
    }
}
