package com.psyberition.arcessa.data

import android.content.Context
import java.io.File

/**
 * Short, skippable tutorials. Each tutorial has an id and a "seen" flag in the "arcessa"
 * preferences (so Factory reset clears it and it shows again, like on a fresh install). A tutorial
 * is offered the first time its screen opens; advanced features can add their own ids later.
 */
class TutorialStore(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * First start of a version that has tutorials: if the basics flag was never written, an install
     * that already has stored data is an upgrade and counts as seen, so existing users don't get the
     * tour. A fresh install (or one after Factory reset) leaves it unseen.
     */
    fun settleBasics() {
        // Demo builds mark the tours seen on a fresh start. Real builds do nothing here.
        DemoMode.onFreshStart(prefs)
        if (prefs.contains(seenKey(BASICS))) return
        prefs.edit().putBoolean(seenKey(BASICS), hasExistingData(File(app.applicationInfo.dataDir))).apply()
    }

    fun isSeen(id: String): Boolean = prefs.getBoolean(seenKey(id), false)

    fun markSeen(id: String) = prefs.edit().putBoolean(seenKey(id), true).apply()

    fun reset(id: String) = prefs.edit().putBoolean(seenKey(id), false).apply()

    companion object {
        const val BASICS = "basics"

        /**
         * #136: the current tutorials are temporarily hidden and disabled until they are reworked.
         * While false, no tutorial auto-launches (basics or tag editor) or can be replayed, and the
         * "Replay tutorial" row is left out of Settings > System and Settings search. The tutorial
         * code and the seen flags (including import/export) stay as they are; set this back to true
         * to restore the tutorials.
         */
        const val TUTORIAL_ENABLED = false

        /** The tag editor's own short tutorial, shown the first time it is opened. */
        const val TAG_EDITOR = "tag_editor"
        private const val PREFS = "arcessa"

        fun seenKey(id: String) = "tutorial_seen_$id"

        /** Whether the basics tour starts out seen: the stored flag, or [existingData] when never written. */
        fun initialBasicsSeen(storedSeen: Boolean?, existingData: Boolean): Boolean = storedSeen ?: existingData

        /**
         * True when this install has stored something before: a shared_prefs file with at least one
         * entry (settings, history, favorites, names, tags, updater state), or a cached icon pack.
         */
        fun hasExistingData(dataDir: File): Boolean {
            val prefsHaveEntries = File(dataDir, "shared_prefs").listFiles().orEmpty().any { file ->
                file.isFile && file.name.endsWith(".xml") &&
                    runCatching { ENTRY.containsMatchIn(file.readText()) }.getOrDefault(false)
            }
            val iconPackCache = File(dataDir, "files/iconpacks").listFiles().orEmpty().isNotEmpty()
            return prefsHaveEntries || iconPackCache
        }

        private val ENTRY = Regex("<(string|int|long|float|boolean|set)[\\s>]")
    }
}
