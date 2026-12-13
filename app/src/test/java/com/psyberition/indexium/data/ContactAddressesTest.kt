package com.psyberition.indexium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactAddressesTest {
    @Test fun formattedAddressWinsOverStructuredParts() {
        assertEquals(
            "1 Road\nTown",
            ContactAddresses.display("  1 Road\nTown  ", street = "ignored", city = "Elsewhere"),
        )
    }

    @Test fun blankFormattedAddressIsBuiltFromStructuredParts() {
        assertEquals(
            "1 Road\nPO Box 12\nOld Town\nSpringfield, IL 62704\nUSA",
            ContactAddresses.display(
                formatted = "  ",
                street = "1 Road",
                poBox = "PO Box 12",
                neighborhood = "Old Town",
                city = "Springfield",
                region = "IL",
                postcode = "62704",
                country = "USA",
            ),
        )
    }

    @Test fun aPartialAddressKeepsOnlyThePartsThatWereSaved() {
        assertEquals("CA 90210", ContactAddresses.display(null, region = "CA", postcode = "90210"))
        assertEquals("Town", ContactAddresses.display(null, city = " Town "))
    }

    @Test fun nothingSavedMeansNoAddress() {
        assertNull(ContactAddresses.display(null))
        assertNull(ContactAddresses.display(" \n ", street = "  ", city = "", country = null))
    }

    @Test fun aMissingTypeLabelBecomesAddress() {
        assertEquals("Home", ContactAddresses.labelOrDefault(" Home "))
        assertEquals("Address", ContactAddresses.labelOrDefault("  "))
        assertEquals("Address", ContactAddresses.labelOrDefault(null))
    }

    @Test fun addressesMatchIgnoringCaseAndSpacing() {
        assertTrue(ContactAddresses.same("10 Downing\nStreet", "10  downing street"))
        assertFalse(ContactAddresses.same("10 Downing Street", "11 Downing Street"))
    }

    @Test fun geoUriEncodesTheAddressForAMapsApp() {
        assertEquals(
            "geo:0,0?q=10%20Downing%20Street%2C%20London",
            ContactAddresses.geoUri("10 Downing Street,\nLondon"),
        )
        assertEquals("geo:0,0?q=Apt%20%234", ContactAddresses.geoUri("Apt #4"))
        assertEquals("geo:0,0?q=Caf%C3%A9%20Street", ContactAddresses.geoUri("Café Street"))
    }

    @Test fun webFallbackUriEncodesTheSameQuery() {
        assertEquals(
            "https://maps.google.com/maps?q=10%20Downing%20Street%2C%20London",
            ContactAddresses.webFallbackUri("10 Downing Street,\nLondon"),
        )
        assertEquals("", ContactAddresses.searchQuery(" \n "))
    }

    @Test fun aBlankAddressIsDroppedAndABlankLabelBecomesAddress() {
        val merged = mergeContactDetails(
            listOf(
                ContactDetails(
                    emptyList(),
                    emptyList(),
                    listOf(ContactAddress("  \n", "Home"), ContactAddress("1 Road", "  ")),
                ),
            ),
        )
        assertEquals(listOf(ContactAddress("1 Road", "Address")), merged.addresses)
    }

    @Test fun aContactWithNoAddressAddsNoAddress() {
        assertEquals(emptyList<ContactAddress>(), ContactDetails(emptyList(), emptyList()).addresses)
        val merged = mergeContactDetails(
            listOf(ContactDetails(emptyList(), emptyList()), ContactDetails(listOf(ContactPhone("555", "Mobile")), emptyList())),
        )
        assertEquals(emptyList<ContactAddress>(), merged.addresses)
        assertEquals(listOf("555"), merged.phones.map { it.number })
    }

    @Test fun mergeDropsRepeatPhonesEmailsAndAddresses() {
        val own = ContactDetails(
            phones = listOf(ContactPhone("555-0100", "Mobile"), ContactPhone("(555) 0100", "Home")),
            emails = listOf("a@example.com"),
            addresses = listOf(ContactAddress("10 Downing Street", "Home")),
        )
        val linked = ContactDetails(
            phones = listOf(ContactPhone("5550100", "Work"), ContactPhone("555-0199", "Mobile")),
            emails = listOf("A@example.com", "b@example.com"),
            addresses = listOf(
                ContactAddress("10  downing\nstreet", "Work"),
                ContactAddress("11 Downing Street", "Other"),
            ),
        )
        val merged = mergeContactDetails(listOf(own, linked))
        assertEquals(listOf("555-0100", "555-0199"), merged.phones.map { it.number })
        assertEquals(listOf("Mobile", "Mobile"), merged.phones.map { it.label })
        assertEquals(listOf("a@example.com", "b@example.com"), merged.emails)
        assertEquals(listOf("10 Downing Street", "11 Downing Street"), merged.addresses.map { it.formatted })
        assertEquals(listOf("Home", "Other"), merged.addresses.map { it.label })
    }
}
