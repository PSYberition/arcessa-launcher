package com.psyberition.arcessa.data

import android.content.Context
import android.graphics.Bitmap

/**
 * The demo address book. Avatars are the same initial tiles the real app draws for a contact with
 * no photo (a muted colour from the name, and the first letter), and that tile is also the photo
 * so "Colored cards" takes a pastel from it. This class never calls through to the contacts provider.
 */
class DemoContactsSource(context: Context) : ContactsSource(context) {
    override fun hasPermission(): Boolean = true

    override fun loadAll(): List<ContactEntry> = DemoContacts.entries()

    override fun details(contact: ContactEntry): ContactDetails = DemoContacts.details(contact.id)

    override fun photo(contact: ContactEntry, highRes: Boolean): Bitmap =
        ContactsSource.initialAvatar(contact.name, if (highRes) 384 else 96)

    override fun photoOptions(contact: ContactEntry): List<ContactPhotoOption> = DemoContacts.photoOptions(contact.id)

    /** Each demo photo is the initial tile in a different colour, so the picker has something to show. */
    override fun photoOf(contact: ContactEntry, source: PhotoSource, highRes: Boolean): Bitmap? {
        val option = ContactPhotos.resolve(source, photoOptions(contact)) ?: return null
        return ContactsSource.initialAvatar(contact.name + option.source.accountType, if (highRes) 384 else 96)
    }

    override fun avatar(contact: ContactEntry, sizePx: Int, highRes: Boolean): Bitmap =
        ContactsSource.initialAvatar(contact.name, sizePx)
}
