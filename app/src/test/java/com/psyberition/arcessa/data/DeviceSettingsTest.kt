package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceSettingsTest {
    private val all = DeviceSettings.catalog

    private fun labels(query: String) = DeviceSettings.search(all, query).map { it.label }

    @Test fun findsTheNamedPages() {
        assertEquals("Wi-Fi", labels("wi-fi").first())
        assertEquals("Bluetooth", labels("bluetooth").first())
        assertEquals("Battery", labels("battery").first())
        assertEquals("Display", labels("display").first())
        assertEquals("Developer options", labels("developer options").first())
        assertEquals("About phone", labels("about phone").first())
        assertEquals("Date & time", labels("date").first())
    }

    @Test fun ignoresCase() {
        assertEquals(labels("bluetooth"), labels("BLUETOOTH"))
        assertEquals(labels("bluetooth"), labels("BlueTooth"))
    }

    @Test fun matchesPartsOfTheLabel() {
        assertTrue("Bluetooth" in labels("blue"))
        assertTrue("Developer options" in labels("dev"))
        assertTrue("Date & time" in labels("time"))
    }

    @Test fun matchesSynonyms() {
        assertTrue("Wi-Fi" in labels("wifi"))
        assertTrue("Wi-Fi" in labels("internet"))
        assertTrue("Mobile data" in labels("cellular"))
        assertTrue("Airplane mode" in labels("flight"))
        assertTrue("Security" in labels("fingerprint"))
        assertTrue("Storage" in labels("space"))
        assertTrue("Language" in labels("region"))
    }

    @Test fun everyWordMustMatch() {
        assertEquals(listOf("Airplane mode"), labels("airplane mode"))
        assertTrue(labels("wifi banana").isEmpty())
    }

    @Test fun labelsStartingWithTheQueryComeFirst() {
        val result = labels("app")
        assertEquals("Apps", result.first())
        assertTrue("App info" in result)
        assertTrue(result.indexOf("App info") < result.indexOf("Default apps"))
    }

    @Test fun appInfoIsThisAppsOwnPage() {
        val info = all.first { it.id == "app_info" }
        assertTrue(info.ownPackage)
        assertTrue("App info" in labels("arcessa"))
        assertFalse(all.filter { it.id != "app_info" }.any { it.ownPackage })
    }

    @Test fun blankOrOneLetterQueriesFindNothing() {
        assertTrue(labels("").isEmpty())
        assertTrue(labels("   ").isEmpty())
        assertTrue(labels("a").isEmpty())
    }

    @Test fun onlyWhatTheDeviceCanOpenIsSearched() {
        val available = all.filter { it.id in setOf("wifi", "display") }
        assertEquals(listOf("Wi-Fi"), DeviceSettings.search(available, "wi").map { it.label })
        assertTrue(DeviceSettings.search(available, "bluetooth").isEmpty())
        assertTrue(DeviceSettings.search(emptyList(), "wifi").isEmpty())
    }

    @Test fun theTableCoversTheExpectedPagesWithUniqueIds() {
        val wanted = listOf(
            "Wi-Fi", "Bluetooth", "Display", "Battery", "App info", "Security", "Developer options", "Sound",
            "Notifications", "Location", "Storage", "Date & time", "Accessibility", "Language", "Mobile data",
            "Airplane mode", "NFC", "Apps", "Privacy", "About phone",
        )
        assertTrue(wanted.all { w -> all.any { it.label == w } })
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.key }.toSet().size)
        assertTrue(all.all { it.actions.isNotEmpty() && it.key.startsWith(ItemKeys.DEVICE_SETTING) })
        assertTrue(all.all { ItemKeys.isDeviceSetting(it.key) })
    }
}
