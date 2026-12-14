package com.psyberition.arcessa.data

/**
 * A fixed address book for screenshots. Names are fictional, numbers are in the reserved
 * 555-01xx block, and mail uses example.com. Nothing here is read from the phone.
 */
object DemoContacts {
    data class Person(
        val id: Long,
        val lookupKey: String,
        val name: String,
        val phones: List<ContactPhone>,
        val emails: List<String>,
        val addresses: List<ContactAddress> = emptyList(),
    )

    val people: List<Person> = listOf(
        Person(
            1, "demo-marisol", "Marisol Quinn Ellery",
            listOf(ContactPhone("(212) 555-0101", "Mobile"), ContactPhone("(212) 555-0111", "Work")),
            listOf("marisol.ellery@example.com"),
            listOf(ContactAddress("410 West 25th Street\nNew York, NY 10001", "Work")),
        ),
        Person(
            2, "demo-theo", "Theo Marsh",
            listOf(ContactPhone("(415) 555-0102", "Mobile")),
            listOf("theo.marsh@example.com"),
            listOf(ContactAddress("88 King Street\nSan Francisco, CA 94107", "Home")),
        ),
        Person(
            3, "demo-priya", "Priya Raman",
            listOf(ContactPhone("(312) 555-0103", "Mobile"), ContactPhone("(312) 555-0113", "Home")),
            listOf("priya.raman@example.com"),
        ),
        Person(
            4, "demo-jonah", "Jonah Ellis",
            listOf(ContactPhone("(617) 555-0104", "Mobile")),
            listOf("jonah.ellis@example.com"),
        ),
        Person(
            5, "demo-camille", "Camille Okonkwo",
            listOf(ContactPhone("(206) 555-0105", "Mobile")),
            listOf("camille.okonkwo@example.com"),
        ),
        Person(
            6, "demo-henrik", "Henrik Dahl",
            listOf(ContactPhone("(503) 555-0106", "Mobile"), ContactPhone("(503) 555-0116", "Work")),
            listOf("henrik.dahl@example.com"),
        ),
        Person(
            7, "demo-naomi", "Naomi Feld",
            listOf(ContactPhone("(718) 555-0107", "Mobile")),
            emptyList(),
        ),
        Person(
            8, "demo-andre", "Andre Silva",
            listOf(ContactPhone("(305) 555-0108", "Mobile")),
            listOf("andre.silva@example.com"),
        ),
        Person(
            9, "demo-lila", "Lila Cho",
            listOf(ContactPhone("(512) 555-0109", "Mobile"), ContactPhone("(512) 555-0119", "Home")),
            listOf("lila.cho@example.com"),
        ),
        Person(
            10, "demo-samir", "Samir Haddad",
            listOf(ContactPhone("(202) 555-0110", "Mobile")),
            listOf("samir.haddad@example.com"),
        ),
    )

    fun entries(): List<ContactEntry> = people.map { person ->
        ContactEntry(person.id, person.lookupKey, person.name, photoThumbUri = null)
    }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    /**
     * Priya has two photos (Google and WhatsApp), so the demo shows the picture picker. The other
     * contacts have none, and the README contact card (Marisol) shows no picker button.
     */
    fun photoOptions(id: Long): List<ContactPhotoOption> =
        if (id == PRIYA_ID) {
            listOf(
                ContactPhotoOption(PhotoSource("com.google", "priya.raman@example.com", "g-priya", 301), 0x00FF_00FF_00FF_00FFL),
                ContactPhotoOption(PhotoSource("com.whatsapp", "(312) 555-0103", "w-priya", 302), 0x0F0F_0F0F_0F0F_0F0FL.inv()),
            )
        } else {
            emptyList()
        }

    private const val PRIYA_ID = 3L

    fun details(id: Long): ContactDetails {
        val person = people.firstOrNull { it.id == id } ?: return ContactDetails(emptyList(), emptyList())
        return ContactDetails(person.phones, person.emails, person.addresses)
    }
}
