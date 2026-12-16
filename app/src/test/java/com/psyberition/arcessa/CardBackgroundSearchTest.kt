package com.psyberition.arcessa

import com.psyberition.arcessa.data.CardBackground
import com.psyberition.arcessa.data.IconStyle
import com.psyberition.arcessa.ui.AppInfo
import com.psyberition.arcessa.ui.SettingId
import com.psyberition.arcessa.ui.SettingKind
import com.psyberition.arcessa.ui.buildSettingEntries
import com.psyberition.arcessa.ui.filterSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardBackgroundSearchTest {
    private fun entries(mode: CardBackground = CardBackground.Surface) = buildSettingEntries(
        isDefaultLauncher = true,
        iconPackLabel = "System icons",
        style = IconStyle(cardBackground = mode),
        app = AppInfo("Arcessa Launcher", "1.5.0", 40, "com.psyberition.arcessa"),
    )

    @Test fun searchingTheOldNamesStillFindsCardBackground() {
        for (query in listOf("colored", "coloured", "full card", "card background", "adaptive", "custom color")) {
            val hits = filterSettings(entries(), query).filter { it.kind != SettingKind.Header }
            assertTrue("query=$query", hits.any { it.id == SettingId.CardBackground })
        }
    }

    @Test fun theRowIsAChoiceShowingTheCurrentOption() {
        val row = entries(CardBackground.Adaptive).first { it.id == SettingId.CardBackground }
        assertEquals("Card background", row.title)
        assertEquals(SettingKind.Choice, row.kind)
        assertEquals("Adaptive", row.subtitle)
    }

    @Test fun theDockGridSizeHelpNoLongerMentionsColoredCards() {
        val dock = entries().first { it.id == SettingId.gridCard(com.psyberition.arcessa.data.GridSurface.Dock) }
        assertTrue(dock.description.orEmpty().contains("Card background"))
        assertTrue(!dock.description.orEmpty().contains("Colored cards"))
    }
}
