package com.psyberition.arcessa.data

import com.psyberition.arcessa.data.SettingsBackup.Value
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Shortcut and custom link labels can't be renamed (#106): migration keys and the import drop. */
class LinkLabelsTest {
    @Test fun onlyShortcutAndCustomLinkKeysAreLinkLabels() {
        assertTrue(LinkLabels.isLinkLabel("shortcut:com.discord/dm1#0"))
        assertTrue(LinkLabels.isLinkLabel(ItemKeys.custom("x1")))
        assertFalse(LinkLabels.isLinkLabel(ItemKeys.contact("abc")))
        assertFalse(LinkLabels.isLinkLabel("com.example/.Main#0"))
        assertFalse(LinkLabels.isLinkLabel(ItemKeys.APP + "com.example/.Main#0"))
    }

    @Test fun importDropsLinkAndShortcutLabelOverridesButKeepsAppAndContactRenames() {
        val incoming = mapOf(
            "shortcut:com.discord/dm1#0" to Value.S("Discord pal"),
            ItemKeys.custom("x1") to Value.S("My link"),
            ItemKeys.contact("abc") to Value.S("Ally"),
            "com.example/.Main#0" to Value.S("Example"),
        )
        val plan = SettingsBackup.plan("arcessa_app_names", emptyMap(), incoming, emptySet())
        assertFalse("shortcut:com.discord/dm1#0" in plan)
        assertFalse(ItemKeys.custom("x1") in plan)
        assertTrue(ItemKeys.contact("abc") in plan)
        assertTrue("com.example/.Main#0" in plan)
    }
}
