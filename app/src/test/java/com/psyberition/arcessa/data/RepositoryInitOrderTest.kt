package com.psyberition.arcessa.data

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards against declaration-order crashes in AppRepository's constructor (the vc 52 launch crash:
 * migrateLinkLabelsCleared ran from an initializer declared above prefs, so prefs was still null).
 * The unit tests can't construct AppRepository (it needs Android, and the project has no Robolectric),
 * so this checks the source order instead.
 */
class RepositoryInitOrderTest {
    private fun source(): List<String> {
        val candidates = listOf(
            "src/main/java/com/psyberition/arcessa/data/AppRepository.kt",
            "app/src/main/java/com/psyberition/arcessa/data/AppRepository.kt",
        ).map(::File)
        return (candidates.firstOrNull { it.exists() } ?: error("AppRepository.kt not found")).readLines()
    }

    private fun declaredAt(lines: List<String>, name: String): Int =
        lines.indexOfFirst { Regex("^    (private |internal )?va[lr] " + name + "\\b").containsMatchIn(it) }.also {
            assertTrue(name + " is declared", it >= 0)
        }

    @Test fun prefsAndNamePrefsAreDeclaredBeforeTheLinkLabelMigrationRuns() {
        val lines = source()
        val prefs = declaredAt(lines, "prefs")
        val namePrefs = declaredAt(lines, "namePrefs")
        val call = lines.indexOfFirst { it.trim() == "migrateLinkLabelsCleared()" }
        assertTrue("migration call found", call >= 0)
        assertTrue("prefs (line " + (prefs + 1) + ") must be declared before migrateLinkLabelsCleared() runs (line " + (call + 1) + ")", prefs < call)
        assertTrue("namePrefs must be declared before the migration runs", namePrefs < call)
    }

    @Test fun noPropertyInitializerAbovePrefsReadsPrefs() {
        val lines = source()
        val prefs = declaredAt(lines, "prefs")
        val decl = Regex("^    (private |internal )?(va[lr]|fun) ")
        for (i in 0 until prefs) {
            if (!Regex("^    (private |internal )?va[lr] ").containsMatchIn(lines[i])) continue
            var text = lines[i]
            var k = i + 1
            while (k < prefs && !decl.containsMatchIn(lines[k])) { text += "\n" + lines[k]; k++ }
            val reads = Regex("\\bprefs\\.").containsMatchIn(text) || text.contains("migrateLinkLabelsCleared()")
            assertTrue("initializer at line " + (i + 1) + " reads prefs before it is declared", !reads)
        }
    }
}
