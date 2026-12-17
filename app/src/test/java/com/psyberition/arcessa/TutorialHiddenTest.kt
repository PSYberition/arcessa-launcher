package com.psyberition.arcessa

import com.psyberition.arcessa.data.IconStyle
import com.psyberition.arcessa.data.SettingsCategory
import com.psyberition.arcessa.data.TutorialStore
import com.psyberition.arcessa.ui.AppInfo
import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.buildSettingEntries
import com.psyberition.arcessa.ui.filterSettings
import com.psyberition.arcessa.ui.settingsOf
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** #136: the tutorials are temporarily hidden and disabled. */
class TutorialHiddenTest {
    private fun entries() = buildSettingEntries(
        isDefaultLauncher = true,
        iconPackLabel = "System icons",
        style = IconStyle(),
        app = AppInfo("Arcessa Launcher", "1.5.0", 40, "com.psyberition.arcessa"),
        importExport = true,
    )

    @Test fun tutorialsAreGatedOff() {
        assertFalse(TutorialStore.TUTORIAL_ENABLED)
    }

    @Test fun replayTutorialRowIsHiddenFromSystem() {
        val system = settingsOf(entries(), SettingsCategory.System)
        assertTrue(system.none { it.id == SettingId.ReplayTutorial })
        assertTrue(system.any { it.id == SettingId.Reload })
    }

    @Test fun replayTutorialIsExcludedFromSettingsSearch() {
        val all = entries()
        for (query in listOf("tutorial", "replay", "tour", "introduction", "guide", "help", "basics")) {
            assertTrue(query, filterSettings(all, query).none { it.id == SettingId.ReplayTutorial })
        }
        // Other System rows are still found.
        assertTrue(filterSettings(all, "reload").any { it.id == SettingId.Reload })
    }
}
