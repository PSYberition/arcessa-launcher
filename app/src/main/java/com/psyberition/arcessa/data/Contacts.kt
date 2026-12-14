package com.psyberition.arcessa.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap

/** One contact in the address book. [lookupKey] is stable across edits and syncs. */
@Immutable
data class ContactEntry(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val photoThumbUri: String?,
) {
    val key: String = ItemKeys.contact(lookupKey)
    val lookupUri: Uri get() = ContactsContract.Contacts.getLookupUri(id, lookupKey)
}

@Immutable
data class ContactPhone(val number: String, val label: String)

/**
 * A postal address saved on a contact. [formatted] is the text the card shows and opens in maps;
 * [label] is Home, Work, or a custom type. A contacts source fills both directly.
 */
@Immutable
data class ContactAddress(val formatted: String, val label: String)

@Immutable
data class ContactDetails(
    val phones: List<ContactPhone>,
    val emails: List<String>,
    /** Empty when the contact has no postal address, so the card shows no address row. */
    val addresses: List<ContactAddress> = emptyList(),
)

/**
 * Phone numbers, emails and postal addresses of several contacts (one contact plus anything linked
 * to it), without repeats. Phones match on their digits, emails and addresses on the text.
 */
fun mergeContactDetails(parts: Iterable<ContactDetails>): ContactDetails {
    val phones = ArrayList<ContactPhone>()
    val emails = ArrayList<String>()
    val addresses = ArrayList<ContactAddress>()
    for (part in parts) {
        for (phone in part.phones) {
            if (phones.none { it.number.filter(Char::isDigit) == phone.number.filter(Char::isDigit) }) phones += phone
        }
        for (email in part.emails) {
            if (emails.none { it.equals(email, ignoreCase = true) }) emails += email
        }
        for (address in part.addresses) {
            if (ContactAddresses.searchQuery(address.formatted).isEmpty()) continue
            if (addresses.none { ContactAddresses.same(it.formatted, address.formatted) }) {
                addresses += address.copy(label = ContactAddresses.labelOrDefault(address.label))
            }
        }
    }
    return ContactDetails(phones, emails, addresses)
}

/**
 * Reads the address book. Every function blocks, so call them off the main thread.
 * The demo flavor subclasses this and overrides every read; those overrides must not call super.
 */
open class ContactsSource(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    open fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /** All visible contacts with a name, sorted alphabetically. */
    open fun loadAll(): List<ContactEntry> {
        if (!hasPermission()) return emptyList()
        val projection = arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
        )
        val out = ArrayList<ContactEntry>()
        runCatching {
            resolver.query(
                ContactsContract.Contacts.CONTENT_URI, projection,
                "${ContactsContract.Contacts.IN_VISIBLE_GROUP}=1", null, null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(2)?.trim().orEmpty()
                    val lookup = c.getString(1) ?: continue
                    if (name.isEmpty()) continue
                    out += ContactEntry(c.getLong(0), lookup, name, c.getString(3))
                }
            }
        }
        return out.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }

    /** Phone numbers, emails and postal addresses of one contact. */
    open fun details(contact: ContactEntry): ContactDetails {
        if (!hasPermission()) return ContactDetails(emptyList(), emptyList())
        val phones = ArrayList<ContactPhone>()
        val emails = ArrayList<String>()
        val addresses = ArrayList<ContactAddress>()
        runCatching {
            val phone = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            resolver.query(
                phone,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.TYPE,
                    ContactsContract.CommonDataKinds.Phone.LABEL,
                ),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID}=?", arrayOf(contact.id.toString()), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val number = c.getString(0)?.trim().orEmpty()
                    if (number.isEmpty() || phones.any { it.number.filter(Char::isDigit) == number.filter(Char::isDigit) }) continue
                    val label = ContactsContract.CommonDataKinds.Phone
                        .getTypeLabel(context.resources, c.getInt(1), c.getString(2)).toString()
                    phones += ContactPhone(number, label)
                }
            }
        }
        runCatching {
            resolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS),
                "${ContactsContract.CommonDataKinds.Email.CONTACT_ID}=?", arrayOf(contact.id.toString()), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val address = c.getString(0)?.trim().orEmpty()
                    if (address.isNotEmpty() && address !in emails) emails += address
                }
            }
        }
        // StructuredPostal is part of the contacts provider, so READ_CONTACTS already covers it.
        runCatching {
            val postal = ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_URI
            resolver.query(
                postal,
                arrayOf(
                    ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS,
                    ContactsContract.CommonDataKinds.StructuredPostal.TYPE,
                    ContactsContract.CommonDataKinds.StructuredPostal.LABEL,
                    ContactsContract.CommonDataKinds.StructuredPostal.STREET,
                    ContactsContract.CommonDataKinds.StructuredPostal.POBOX,
                    ContactsContract.CommonDataKinds.StructuredPostal.NEIGHBORHOOD,
                    ContactsContract.CommonDataKinds.StructuredPostal.CITY,
                    ContactsContract.CommonDataKinds.StructuredPostal.REGION,
                    ContactsContract.CommonDataKinds.StructuredPostal.POSTCODE,
                    ContactsContract.CommonDataKinds.StructuredPostal.COUNTRY,
                ),
                "${ContactsContract.CommonDataKinds.StructuredPostal.CONTACT_ID}=?",
                arrayOf(contact.id.toString()),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val shown = ContactAddresses.display(
                        formatted = c.getString(0),
                        street = c.getString(3),
                        poBox = c.getString(4),
                        neighborhood = c.getString(5),
                        city = c.getString(6),
                        region = c.getString(7),
                        postcode = c.getString(8),
                        country = c.getString(9),
                    ) ?: continue
                    if (addresses.any { ContactAddresses.same(it.formatted, shown) }) continue
                    val typeLabel = runCatching {
                        ContactsContract.CommonDataKinds.StructuredPostal
                            .getTypeLabel(context.resources, c.getInt(1), c.getString(2))
                            .toString()
                    }.getOrDefault("")
                    addresses += ContactAddress(shown, ContactAddresses.labelOrDefault(typeLabel))
                }
            }
        }
        return ContactDetails(phones, emails, addresses)
    }

    /**
     * The contact's picture as a square bitmap of [sizePx] (circle cropping is left to the UI),
     * or an initial on a colour when the contact has none.
     */
    open fun avatar(contact: ContactEntry, sizePx: Int, highRes: Boolean = false): Bitmap {
        val photo = photo(contact, highRes)
        if (photo != null) return circleCrop(photo, sizePx)
        return initialAvatar(contact.name, sizePx)
    }

    /** The contact's own photo, or null when it has none (the avatar then shows an initial). */
    open fun photo(contact: ContactEntry, highRes: Boolean = false): Bitmap? = runCatching {
        ContactsContract.Contacts.openContactPhotoInputStream(resolver, contact.lookupUri, highRes)?.use {
            BitmapFactory.decodeStream(it)
        }
    }.getOrNull()

    /**
     * Every photo the contact has, one per raw contact (Google, WhatsApp, Signal...), each with an
     * account and a fingerprint to tell copies of one picture apart. Empty without permission.
     * Pass the result through [ContactPhotos.distinct] to see what there is to choose between.
     */
    open fun photoOptions(contact: ContactEntry): List<ContactPhotoOption> {
        if (!hasPermission()) return emptyList()
        val rawContacts = HashMap<Long, PhotoSource>()
        runCatching {
            resolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                arrayOf(
                    ContactsContract.RawContacts._ID,
                    ContactsContract.RawContacts.ACCOUNT_TYPE,
                    ContactsContract.RawContacts.ACCOUNT_NAME,
                    ContactsContract.RawContacts.SOURCE_ID,
                ),
                "${ContactsContract.RawContacts.CONTACT_ID}=? AND ${ContactsContract.RawContacts.DELETED}=0",
                arrayOf(contact.id.toString()),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    rawContacts[id] = PhotoSource(c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getString(3), id)
                }
            }
        }
        val out = ArrayList<ContactPhotoOption>()
        runCatching {
            resolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.Data.RAW_CONTACT_ID, ContactsContract.CommonDataKinds.Photo.PHOTO),
                "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                arrayOf(contact.id.toString(), ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val source = rawContacts[c.getLong(0)] ?: continue
                    val bytes = c.getBlob(1) ?: continue
                    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
                    out += ContactPhotoOption(source, fingerprint(bitmap))
                    bitmap.recycle()
                }
            }
        }
        return out
    }

    /**
     * The photo of the raw contact [source] names, or null when it is gone (callers then fall back
     * to the default photo). [highRes] reads the full photo instead of the thumbnail.
     */
    open fun photoOf(contact: ContactEntry, source: PhotoSource, highRes: Boolean = false): Bitmap? {
        val option = ContactPhotos.resolve(source, photoOptions(contact)) ?: return null
        val rawId = option.source.rawContactId
        if (highRes) {
            val full = runCatching {
                val uri = Uri.withAppendedPath(
                    ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, rawId),
                    ContactsContract.RawContacts.DisplayPhoto.CONTENT_DIRECTORY,
                )
                resolver.openAssetFileDescriptor(uri, "r")?.use { fd ->
                    fd.createInputStream().use { BitmapFactory.decodeStream(it) }
                }
            }.getOrNull()
            if (full != null) return full
        }
        return runCatching {
            resolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Photo.PHOTO),
                "${ContactsContract.Data.RAW_CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                arrayOf(rawId.toString(), ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE),
                null,
            )?.use { c ->
                if (c.moveToFirst()) c.getBlob(0)?.let { BitmapFactory.decodeByteArray(it, 0, it.size) } else null
            }
        }.getOrNull()
    }

    /** [photoOf] as a round avatar of [sizePx], or the contact's default avatar when that photo is gone. */
    fun avatarOf(contact: ContactEntry, source: PhotoSource, sizePx: Int, highRes: Boolean = false): Bitmap {
        val photo = photoOf(contact, source, highRes) ?: return avatar(contact, sizePx, highRes)
        return circleCrop(photo, sizePx)
    }

    private fun fingerprint(bitmap: Bitmap): Long {
        val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
        val pixels = IntArray(64)
        small.getPixels(pixels, 0, 8, 0, 0, 8, 8)
        if (small !== bitmap) small.recycle()
        return ContactPhotos.averageHash(
            IntArray(64) { i ->
                val p = pixels[i]
                (Color.red(p) * 299 + Color.green(p) * 587 + Color.blue(p) * 114) / 1000
            },
        )
    }

    private fun circleCrop(src: Bitmap, sizePx: Int): Bitmap {
        val side = minOf(src.width, src.height)
        val square = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
        val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
        val out = createBitmap(sizePx, sizePx)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.BitmapShader(scaled, android.graphics.Shader.TileMode.CLAMP, android.graphics.Shader.TileMode.CLAMP)
        }
        Canvas(out).drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint)
        if (square !== src) square.recycle()
        if (scaled !== square) scaled.recycle()
        return out
    }

    companion object {
        /** A round avatar with the name's initial on a colour picked from the name. */
        fun initialAvatar(name: String, sizePx: Int): Bitmap {
            val out = createBitmap(sizePx, sizePx)
            val canvas = Canvas(out)
            val hue = Math.floorMod(name.lowercase().hashCode(), 360).toFloat()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.HSVToColor(floatArrayOf(hue, 0.42f, 0.62f)) }
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f, paint)
            val initial = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "?"
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = sizePx * 0.48f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val y = sizePx / 2f - (text.descent() + text.ascent()) / 2f
            canvas.drawText(initial, sizePx / 2f, y, text)
            return out
        }
    }
}
