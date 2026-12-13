package com.psyberition.indexium.data

/**
 * Postal addresses on a contact: the text the card shows, how duplicates are recognized, and the
 * maps links a tap opens. A contacts source (including a fake one) can fill [ContactAddress]
 * directly; [display] is only for turning provider columns into that text.
 */
object ContactAddresses {
    /**
     * The address text for the card. The provider's formatted address is used when it has one;
     * otherwise the structured parts are joined, one line per piece (city, region and postcode share
     * a line). Null when nothing was saved, so the card draws no row.
     */
    fun display(
        formatted: String?,
        street: String? = null,
        poBox: String? = null,
        neighborhood: String? = null,
        city: String? = null,
        region: String? = null,
        postcode: String? = null,
        country: String? = null,
    ): String? {
        formatted?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        val regionAndCode = listOf(region, postcode).map { it.clean() }.filter { it.isNotEmpty() }.joinToString(" ")
        val cityLine = listOf(city.clean(), regionAndCode).filter { it.isNotEmpty() }.joinToString(", ")
        val lines = listOf(street.clean(), poBox.clean(), neighborhood.clean(), cityLine, country.clean())
            .filter { it.isNotEmpty() }
        return lines.joinToString("\n").takeIf { it.isNotEmpty() }
    }

    /** Home, Work, a custom type, or "Address" when the provider gave no label. */
    fun labelOrDefault(typeLabel: String?): String = typeLabel?.trim()?.takeIf { it.isNotEmpty() } ?: "Address"

    /** True when two addresses are the same aside from case and spacing. */
    fun same(a: String, b: String): Boolean = searchQuery(a).equals(searchQuery(b), ignoreCase = true)

    /** The address as a single-line maps query. Blank when there is nothing to search for. */
    fun searchQuery(address: String): String = address.trim().replace(WHITESPACE, " ")

    /** `geo:0,0?q=<encoded address>`, handled by the user's maps app. */
    fun geoUri(address: String): String = "geo:0,0?q=${encodeQueryComponent(searchQuery(address))}"

    /** A browser maps search, used when nothing handles [geoUri]. */
    fun webFallbackUri(address: String): String =
        "https://maps.google.com/maps?q=${encodeQueryComponent(searchQuery(address))}"

    private fun String?.clean(): String = this?.trim().orEmpty()

    private val WHITESPACE = Regex("\\s+")
}
