package com.psyberition.indexium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDataTest {
    @Test fun demoHooksAreTheScreenshotBuild() {
        assertFalse(DemoMode.readsDeviceContacts)
        assertTrue(DemoMode.blocksShortcuts)
        assertTrue(DemoMode.contactsOnByDefault)
    }

    @Test fun addressBookIsFictionalAndInTheReservedNumberRange() {
        val people = DemoContacts.people
        assertTrue(people.size in 8..12)
        assertTrue(people.any { it.name == "Marisol Quinn Ellery" })
        assertTrue(people.any { it.name == "Theo Marsh" })
        assertEquals(people.size, people.map { it.lookupKey }.distinct().size)
        val number = Regex("""^\(\d{3}\) 555-01\d{2}$""")
        assertTrue(people.all { it.phones.isNotEmpty() && it.phones.all { phone -> number.matches(phone.number) } })
        assertTrue(people.all { person -> person.emails.all { it.endsWith("@example.com") } })
        val shown = DemoContacts.entries().map { it.name }
        assertEquals(shown.sortedWith(String.CASE_INSENSITIVE_ORDER), shown)
        val marisol = people.first { it.name == "Marisol Quinn Ellery" }
        val theo = people.first { it.name == "Theo Marsh" }
        assertEquals(marisol.phones, DemoContacts.details(marisol.id).phones)
        assertEquals(listOf(ContactAddress("410 West 25th Street\nNew York, NY 10001", "Work")), marisol.addresses)
        assertEquals(listOf(ContactAddress("88 King Street\nSan Francisco, CA 94107", "Home")), theo.addresses)
        assertEquals(marisol.addresses, DemoContacts.details(marisol.id).addresses)
        assertTrue(people.count { it.addresses.isNotEmpty() } >= 2)
    }

    @Test fun allowlistPicksOnePackagePerSlotAndDropsEverythingElse() {
        val flat = DemoApps.slots.flatten()
        assertEquals(flat.size, flat.toSet().size)
        val installed = setOf(
            "com.chrome.beta",
            "com.android.chrome",
            "com.whatsapp",
            "com.spotify.music",
            "com.sec.android.app.camera",
            "com.psyberition.indexium",
        )
        val picked = DemoApps.pickPackages(installed)
        assertEquals(listOf("com.sec.android.app.camera", "com.android.chrome", "com.spotify.music"), picked)
        assertTrue(DemoApps.pickPackages(emptySet()).isEmpty())
        assertFalse("com.whatsapp" in DemoApps.allowedPackages)
        assertFalse("com.psyberition.indexium" in DemoApps.allowedPackages)
    }

    @Test fun searchTargetsStayInsideTheAllowlist() {
        val personal = SearchApp("com.whatsapp", "WhatsApp", SearchLaunch.DeepLink("https://example.com/{q}"))
        val chrome = SearchApp("com.android.chrome", "Chrome", SearchLaunch.DeepLink("https://example.com/{q}"))
        assertEquals(listOf(chrome), DemoMode.filterSearchApps(listOf(personal, chrome)))
        assertEquals(
            setOf("com.android.chrome", "com.spotify.music"),
            DemoMode.initialSearchPackages(listOf("com.android.chrome", "com.spotify.music"), emptySet()),
        )
    }
}
