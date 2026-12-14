package com.psyberition.arcessa.data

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

    @Test fun oneDemoContactHasTwoDifferentPhotosForThePicker() {
        val withChoice = DemoContacts.people.filter { ContactPhotos.hasChoice(DemoContacts.photoOptions(it.id)) }
        assertEquals(listOf("Priya Raman"), withChoice.map { it.name })
        // The README's contact card (Marisol) must not grow a picker button.
        val marisol = DemoContacts.people.first { it.name == "Marisol Quinn Ellery" }
        assertTrue(DemoContacts.photoOptions(marisol.id).isEmpty())
        val priya = withChoice.single()
        val options = DemoContacts.photoOptions(priya.id)
        assertEquals(options.size, options.map { it.source.rawContactId }.distinct().size)
        // A saved pick finds its photo again, and the demo source never reads the real address book.
        val pick = options.last().source
        assertEquals(options.last(), ContactPhotos.resolve(pick, options))
    }

    @Test fun drawerKeepsMainstreamAppsAndDropsSensitiveOnes() {
        assertTrue(DemoApps.allowPackages.size > 100)
        assertTrue("com.whatsapp" in DemoApps.allowPackages)
        assertTrue("com.instagram.android" in DemoApps.allowPackages)
        assertTrue("org.fdroid.fdroid" in DemoApps.allowPackages)
        assertFalse(DemoApps.isDenied("com.spotify.music", "Spotify"))
        assertFalse(DemoApps.isDenied("com.google.android.apps.photos", "Photos"))
        assertTrue(DemoApps.isDenied("com.psyberition.arcessa", "Arcessa Launcher"))
        assertTrue(DemoApps.isDenied("com.psyberition.arcessa.demo", "Arcessa Demo"))
        assertTrue(DemoApps.isDenied("com.chase.sig.android", "Chase"))
        assertTrue(DemoApps.isDenied("com.x8bit.bitwarden", "Bitwarden"))
        assertTrue(DemoApps.isDenied("com.example.app", "Sample"))
        assertTrue(DemoApps.isDenied("com.tools.notes", "Berition Notes"))
        assertTrue(DemoApps.isDenied("com.demiarch.tool", "Tool"))
        assertTrue(DemoApps.allowPackages.none { DemoApps.isDenied(it, it) })
        assertEquals(DemoApps.CARDS_PER_SCREEN, DemoApps.cardsPerScreen())
        assertTrue(DemoApps.MIN_DRAWER_APPS >= DemoApps.CARDS_PER_SCREEN)
    }

    @Test fun sparsePhoneFillsToAScreenAndAHalfWithoutSensitiveApps() {
        val few = listOf(
            DemoApps.Listed("com.android.chrome", "Chrome"),
            DemoApps.Listed("com.spotify.music", "Spotify"),
        )
        val bad = listOf(
            DemoApps.Listed("com.chase.sig.android", "Chase"),
            DemoApps.Listed("com.psyberition.arcessa.demo", "Arcessa Demo"),
            DemoApps.Listed("com.example.debug", "Debug"),
        )
        val filler = (1..40).map { DemoApps.Listed("com.tools.app$it", "Tool $it") }
        val chosen = DemoApps.choose(few + bad + filler)
        assertEquals(DemoApps.MIN_DRAWER_APPS, chosen.size)
        assertTrue("com.android.chrome" in chosen)
        assertTrue("com.spotify.music" in chosen)
        assertTrue(chosen.none { DemoApps.isDenied(it) })
    }

    @Test fun stockedPhoneShowsEveryMainstreamApp() {
        val typical = listOf(
            "com.google.android.dialer",
            "com.google.android.apps.messaging",
            "com.google.android.GoogleCamera",
            "com.google.android.apps.photos",
            "com.android.chrome",
            "com.google.android.gm",
            "com.google.android.apps.maps",
            "com.google.android.youtube",
            "com.google.android.calendar",
            "com.google.android.deskclock",
            "com.android.settings",
            "com.android.vending",
            "com.google.android.calculator",
            "com.google.android.apps.nbu.files",
            "com.google.android.contacts",
            "com.google.android.apps.docs",
            "com.google.android.apps.docs.editors.docs",
            "com.google.android.apps.docs.editors.sheets",
            "com.google.android.apps.docs.editors.slides",
            "com.google.android.keep",
            "com.google.android.apps.tasks",
            "com.google.android.apps.tachyon",
            "com.google.android.apps.translate",
            "com.google.android.apps.authenticator2",
            "com.google.android.apps.walletnfcrel",
            "com.google.android.apps.weather",
            "com.google.android.apps.youtube.music",
            "com.google.android.apps.fitness",
            "com.google.android.videos",
            "com.google.android.apps.podcasts",
            "com.google.android.apps.recorder",
            "com.google.android.apps.wellbeing",
            "com.google.android.googlequicksearchbox",
            "com.google.android.apps.bard",
            "com.google.android.play.games",
            "com.google.android.apps.chromecast.app",
            "com.google.android.apps.magazines",
            "com.spotify.music",
            "com.netflix.mediaclient",
            "com.instagram.android",
            "com.whatsapp",
            "org.telegram.messenger",
            "com.discord",
            "com.reddit.frontpage",
            "com.twitter.android",
            "com.amazon.mShop.android.shopping",
            "com.ubercab",
            "com.duolingo",
            "com.fitbit.FitbitMobile",
            "org.mozilla.firefox",
            "org.videolan.vlc",
            "md.obsidian",
            "notion.id",
            "com.Slack",
            "org.fdroid.fdroid",
        )
        val installed = typical.map { DemoApps.Listed(it, it.substringAfterLast('.')) }
        val shown = DemoApps.choose(installed)
        val screens = shown.size.toFloat() / DemoApps.cardsPerScreen()
        assertTrue("drawer would show ${shown.size} apps (${screens} screens)", shown.size >= DemoApps.MIN_DRAWER_APPS)
        assertTrue(shown.all { it in DemoApps.allowPackages })
    }

    @Test fun fakeHistoryMixesAppsAndTheTwoContacts() {
        val installed = setOf(
            "com.google.android.apps.messaging",
            "com.android.chrome",
            "com.spotify.music",
            "com.google.android.apps.maps",
            "com.google.android.GoogleCamera",
            "com.google.android.youtube",
            "com.google.android.calendar",
            "com.google.android.apps.photos",
            "com.google.android.dialer",
            "com.google.android.gm",
            "com.instagram.android",
            "com.android.settings",
        )
        val names = setOf("Marisol Quinn Ellery", "Theo Marsh", "Priya Raman")
        val plan = DemoHistory.plan(installed, names)
        assertEquals(DemoHistory.Item.App("com.google.android.apps.messaging"), plan.first())
        assertTrue(plan.contains(DemoHistory.Item.Contact("Marisol Quinn Ellery")))
        assertTrue(plan.contains(DemoHistory.Item.Contact("Theo Marsh")))
        assertFalse(plan.contains(DemoHistory.Item.Contact("Priya Raman")))
        val marisol = plan.indexOf(DemoHistory.Item.Contact("Marisol Quinn Ellery"))
        val theo = plan.indexOf(DemoHistory.Item.Contact("Theo Marsh"))
        assertTrue(marisol in 1..2)
        assertTrue(theo > marisol)
        assertEquals(14, plan.size)
    }

    @Test fun searchTargetsStayInsideTheAllowlist() {
        val bank = SearchApp("com.chase.sig.android", "Chase", SearchLaunch.DeepLink("https://example.com/{q}"))
        val chrome = SearchApp("com.android.chrome", "Chrome", SearchLaunch.DeepLink("https://example.com/{q}"))
        assertEquals(listOf(chrome), DemoMode.filterSearchApps(listOf(bank, chrome)))
        assertEquals(
            setOf("com.android.chrome"),
            DemoMode.initialSearchPackages(listOf("com.android.chrome", "com.spotify.music"), setOf("com.android.chrome")),
        )
    }
}
