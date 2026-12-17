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



}
