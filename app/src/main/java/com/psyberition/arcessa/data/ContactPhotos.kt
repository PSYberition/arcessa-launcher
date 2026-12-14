package com.psyberition.arcessa.data

import androidx.compose.runtime.Immutable

/**
 * Where one photo of a contact comes from: one raw contact (one account's copy of the person).
 * Android joins several raw contacts (Google, WhatsApp, Signal...) into one contact and shows one
 * of their photos; this names a single one. [sourceId] is the account's own id for the raw contact
 * and survives a re-sync, unlike [rawContactId], so it is what a saved pick is matched on first.
 */
@Immutable
data class PhotoSource(
    val accountType: String,
    val accountName: String,
    val sourceId: String?,
    val rawContactId: Long,
)

/** A photo a contact has, with a [fingerprint] (see [ContactPhotos.averageHash]) to tell copies apart. */
@Immutable
data class ContactPhotoOption(val source: PhotoSource, val fingerprint: Long)

/** What the contact card's picture dialog can pick. */
sealed interface PictureChoice {
    /** The picture Android picks for the contact. */
    data object Default : PictureChoice

    /** The icon of something linked to the contact. */
    data class Linked(val key: String) : PictureChoice

    /** One raw contact's photo. */
    data class Photo(val source: PhotoSource) : PictureChoice
}

/**
 * The photo the user picked for each contact, kept in the app only (nothing is written to the
 * system contacts). Keyed by contact key (the contact's lookup key), so a pick follows the contact
 * through edits and syncs; the [PhotoSource] inside is matched again by [ContactPhotos.resolve].
 */
@Immutable
data class PhotoPicks(val picks: Map<String, PhotoSource> = emptyMap()) {
    /** [source] null forgets the pick, so the contact goes back to the default photo. */
    fun with(contactKey: String, source: PhotoSource?): PhotoPicks =
        if (source == null) copy(picks = picks - contactKey) else copy(picks = picks + (contactKey to source))

    /** One line per pick: contact key, account type, account name, source id, raw contact id, tab separated. */
    fun encode(): String = picks.entries.joinToString("\n") { (key, s) ->
        listOf(key, s.accountType, s.accountName, s.sourceId.orEmpty(), s.rawContactId.toString())
            .joinToString("\t") { it.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ') }
    }

    companion object {
        /** Reads [encode]'s text; anything unreadable is skipped, so a bad save never breaks the app. */
        fun decode(text: String?): PhotoPicks {
            if (text.isNullOrBlank()) return PhotoPicks()
            val out = LinkedHashMap<String, PhotoSource>()
            for (line in text.lines()) {
                val f = line.split('\t')
                if (f.size != 5 || f[0].isEmpty()) continue
                val raw = f[4].toLongOrNull() ?: continue
                out[f[0]] = PhotoSource(f[1], f[2], f[3].ifEmpty { null }, raw)
            }
            return PhotoPicks(out)
        }
    }
}

/** The rules for picking among a contact's raw-contact photos. No Android types, so they are unit tested. */
object ContactPhotos {
    /** Two photos whose fingerprints differ by at most this many of 64 bits count as the same picture. */
    private const val SAME_PICTURE_BITS = 5

    /**
     * The photo among [available] that [pick] was made on, or null when it is gone (the raw contact was
     * removed or its account signed out), in which case the contact shows its default photo.
     *
     * Matching, most to least reliable, always within the same account: the account's own id for the
     * raw contact; the raw contact id (an account without ids); and the account's only photo when the
     * pick never had an id.
     */
    fun resolve(pick: PhotoSource, available: List<ContactPhotoOption>): ContactPhotoOption? {
        val sameAccount = available.filter { it.source.accountType == pick.accountType && it.source.accountName == pick.accountName }
        if (pick.sourceId != null) sameAccount.firstOrNull { it.source.sourceId == pick.sourceId }?.let { return it }
        sameAccount.firstOrNull { it.source.rawContactId == pick.rawContactId }?.let { return it }
        return if (pick.sourceId == null) sameAccount.singleOrNull() else null
    }

    /** True when [a] and [b] are (nearly) the same picture, such as one photo synced into two accounts. */
    fun samePicture(a: ContactPhotoOption, b: ContactPhotoOption): Boolean =
        java.lang.Long.bitCount(a.fingerprint xor b.fingerprint) <= SAME_PICTURE_BITS

    /** [options] without repeats of the same picture, first one kept. */
    fun distinct(options: List<ContactPhotoOption>): List<ContactPhotoOption> {
        val out = ArrayList<ContactPhotoOption>()
        for (o in options) if (out.none { samePicture(it, o) }) out += o
        return out
    }

    /** Whether there is anything to choose between: two or more different pictures. */
    fun hasChoice(options: List<ContactPhotoOption>): Boolean = distinct(options).size >= 2

    /** The entry of [distinct] showing the same picture as [chosen], for ticking it in the list. */
    fun selectedIn(distinct: List<ContactPhotoOption>, chosen: ContactPhotoOption?): ContactPhotoOption? =
        chosen?.let { c -> distinct.firstOrNull { it === c || samePicture(it, c) } }

    /**
     * A 64-bit hash of an 8 by 8 greyscale version of a picture ([luma] is its 64 brightness values,
     * 0..255, row by row): a bit is set where the pixel is brighter than the average.
     */
    fun averageHash(luma: IntArray): Long {
        require(luma.size == 64) { "expected 64 values" }
        val mean = luma.sum() / 64.0
        var bits = 0L
        for (i in 0 until 64) if (luma[i] > mean) bits = bits or (1L shl i)
        return bits
    }

    /** The account's name for a person: "WhatsApp", "Signal", "Google", or "Phone" for the on-device account. */
    fun accountLabel(source: PhotoSource): String {
        val known = when (source.accountType) {
            "com.google" -> "Google"
            "com.whatsapp" -> "WhatsApp"
            "org.thoughtcrime.securesms" -> "Signal"
            "org.telegram.messenger" -> "Telegram"
            "com.microsoft.office.outlook", "com.outlook.Z7" -> "Outlook"
            "com.android.exchange" -> "Exchange"
            "com.osp.app.signin" -> "Samsung"
            "", "com.android.contacts", "com.android.localphone", "com.google.android.contacts.local" -> "Phone"
            else -> null
        }
        val base = known ?: source.accountType.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        val name = source.accountName.trim()
        // The account name adds something for accounts that can have several (a Google address), not for "Phone" or an app.
        return if (name.isEmpty() || known == "Phone" || name.equals(base, ignoreCase = true) || source.accountType == "com.whatsapp" || source.accountType == "org.thoughtcrime.securesms") {
            base
        } else {
            "$base · $name"
        }
    }

    /**
     * What choosing [choice] on [contactKey] does: the picture comes from one place only, so picking a
     * linked item's icon forgets a photo pick, picking a photo forgets the linked choice, and Default forgets both.
     */
    fun choose(links: LinkState, picks: PhotoPicks, contactKey: String, choice: PictureChoice): Pair<LinkState, PhotoPicks> =
        when (choice) {
            PictureChoice.Default -> links.withPhotoChoice(contactKey, null) to picks.with(contactKey, null)
            is PictureChoice.Linked -> links.withPhotoChoice(contactKey, choice.key) to picks.with(contactKey, null)
            is PictureChoice.Photo -> links.withPhotoChoice(contactKey, null) to picks.with(contactKey, choice.source)
        }
}
