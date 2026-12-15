package com.psyberition.arcessa.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Custom PIN and the lock mode must never reach Android backups or device transfers. */
class BackupRulesTest {
    private val excludedFile = HiddenLockStore.PREFS_NAME + ".xml"

    private fun xml(name: String): String {
        // Gradle runs unit tests with the module directory (app/) as the working directory.
        val file = listOf(File("src/main/res/xml/$name"), File("app/src/main/res/xml/$name")).first { it.exists() }
        return file.readText()
    }

    private fun exclusions(xml: String): List<String> =
        Regex("""<exclude\s+domain="sharedpref"\s+path="([^"]+)"\s*/>""").findAll(xml).map { it.groupValues[1] }.toList()

    @Test fun legacyBackupRulesExcludeTheLockFile() {
        assertTrue(excludedFile in exclusions(xml("backup_rules.xml")))
    }

    @Test fun cloudBackupAndDeviceTransferBothExcludeTheLockFile() {
        val rules = xml("data_extraction_rules.xml")
        val cloud = rules.substringAfter("<cloud-backup>").substringBefore("</cloud-backup>")
        val transfer = rules.substringAfter("<device-transfer>").substringBefore("</device-transfer>")
        assertTrue(excludedFile in exclusions(cloud))
        assertTrue(excludedFile in exclusions(transfer))
    }

    @Test fun theLockLivesInItsOwnFileNotTheBackedUpOne() {
        assertEquals("arcessa_hidden_lock", HiddenLockStore.PREFS_NAME)
        assertTrue(HiddenLockStore.PREFS_NAME != "arcessa")
    }

    @Test fun theManifestPointsAtBothRuleFiles() {
        val manifest = listOf(File("src/main/AndroidManifest.xml"), File("app/src/main/AndroidManifest.xml")).first { it.exists() }.readText()
        assertTrue("@xml/backup_rules" in manifest)
        assertTrue("@xml/data_extraction_rules" in manifest)
    }
}
