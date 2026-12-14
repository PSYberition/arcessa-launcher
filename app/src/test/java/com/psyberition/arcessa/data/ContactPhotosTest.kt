package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactPhotosTest {
    private val google = PhotoSource("com.google", "me@gmail.com", "g-1", 11)
    private val whatsapp = PhotoSource("com.whatsapp", "+1 212 555 0101", "w-1", 12)
    private val signal = PhotoSource("org.thoughtcrime.securesms", "", "s-1", 13)

    private fun photo(source: PhotoSource, fingerprint: Long) = ContactPhotoOption(source, fingerprint)

    private val a = 0x00FF00FF00FF00FFL
    private val b = a.inv()

    @Test fun twoDifferentPicturesAreAChoiceOneIsNot() {
        assertTrue(ContactPhotos.hasChoice(listOf(photo(google, a), photo(whatsapp, b))))
        assertFalse(ContactPhotos.hasChoice(listOf(photo(google, a))))
        assertFalse(ContactPhotos.hasChoice(emptyList()))
    }

    @Test fun theSamePictureSyncedTwiceIsNotAChoice() {
        // Same picture saved by two accounts: a few bits of difference from re-compression.
        val nearly = a xor 0b101L
        val options = listOf(photo(google, a), photo(whatsapp, nearly), photo(signal, b))
        val distinct = ContactPhotos.distinct(options)
        assertEquals(listOf(google, signal), distinct.map { it.source })
        assertFalse(ContactPhotos.hasChoice(options.take(2)))
        assertTrue(ContactPhotos.hasChoice(options))
    }

    @Test fun pickFollowsTheAccountsOwnIdWhenTheRawContactIdChanges() {
        val pick = whatsapp
        // After a re-sync the same WhatsApp contact has a new raw contact id.
        val after = listOf(photo(google.copy(rawContactId = 40), a), photo(whatsapp.copy(rawContactId = 41), b))
        assertSame(after[1], ContactPhotos.resolve(pick, after))
    }

    @Test fun pickFallsBackToDefaultWhenItsRawContactIsGone() {
        val remaining = listOf(photo(google, a), photo(signal, b))
        assertNull(ContactPhotos.resolve(whatsapp, remaining))
        assertNull(ContactPhotos.resolve(whatsapp, emptyList()))
    }

    @Test fun pickDoesNotJumpToAnotherAccount() {
        // Same id text in a different account is a different person's raw contact.
        val other = photo(google.copy(accountName = "work@example.com"), a)
        assertNull(ContactPhotos.resolve(google, listOf(other)))
        // And a pick for one account never lands on another account's lone photo.
        assertNull(ContactPhotos.resolve(whatsapp.copy(sourceId = null), listOf(photo(google, a))))
    }

    @Test fun accountsWithoutIdsMatchOnTheRawContactIdThenOnTheOnlyPhoto() {
        val local = PhotoSource("", "", null, 7)
        val two = listOf(photo(local, a), photo(local.copy(rawContactId = 8), b))
        assertEquals(7L, ContactPhotos.resolve(local, two)!!.source.rawContactId)
        // The raw contact id changed but the account has one photo: that is the photo.
        val moved = listOf(photo(local.copy(rawContactId = 99), a))
        assertEquals(99L, ContactPhotos.resolve(local, moved)!!.source.rawContactId)
        // With two photos in the account and no id to go on, it is not guessed.
        val ambiguous = listOf(photo(local.copy(rawContactId = 98), a), photo(local.copy(rawContactId = 99), b))
        assertNull(ContactPhotos.resolve(local, ambiguous))
    }

    @Test fun theTickedRowIsTheOneShowingTheChosenPicture() {
        val options = listOf(photo(google, a), photo(whatsapp, a xor 1L), photo(signal, b))
        val distinct = ContactPhotos.distinct(options)
        // The pick is on the copy that was folded into the first one: the first row is ticked.
        assertSame(distinct[0], ContactPhotos.selectedIn(distinct, options[1]))
        assertSame(distinct[1], ContactPhotos.selectedIn(distinct, options[2]))
        assertNull(ContactPhotos.selectedIn(distinct, null))
    }

    @Test fun picksSurviveSavingAndLoading() {
        val picks = PhotoPicks().with("contact:abc", whatsapp).with("contact:def", PhotoSource("", "", null, 5))
        assertEquals(picks, PhotoPicks.decode(picks.encode()))
        assertEquals(PhotoPicks(), PhotoPicks.decode(null))
        assertEquals(PhotoPicks(), PhotoPicks.decode(""))
        assertEquals(PhotoPicks(), PhotoPicks().encode().let(PhotoPicks::decode))
    }

    @Test fun badSavedTextIsSkippedNotFatal() {
        val good = PhotoPicks().with("contact:abc", google)
        val text = "garbage\n" + good.encode() + "\ncontact:x\tt\tn\ts\tnot-a-number\n\t\t\t\t1"
        assertEquals(good, PhotoPicks.decode(text))
    }

    @Test fun oddCharactersInAccountNamesDoNotBreakTheFormat() {
        val odd = PhotoSource("com.example", "name\twith\ttabs\nand lines", "id", 3)
        val back = PhotoPicks.decode(PhotoPicks().with("contact:k", odd).encode()).picks["contact:k"]!!
        assertEquals("name with tabs and lines", back.accountName)
        assertEquals(3L, back.rawContactId)
    }

    @Test fun defaultForgetsThePick() {
        val picks = PhotoPicks().with("contact:abc", google)
        assertTrue(picks.with("contact:abc", null).picks.isEmpty())
        assertEquals(picks, picks.with("contact:other", null))
    }

    @Test fun theLookupKeyIsWhatKeepsAPickWithItsContact() {
        // Picks are keyed by the contact key (lookup key based), so a different contact never gets it.
        val picks = PhotoPicks().with(ItemKeys.contact("0r1-2A"), google)
        assertEquals(google, picks.picks[ItemKeys.contact("0r1-2A")])
        assertNull(picks.picks[ItemKeys.contact("0r9-9Z")])
    }

    @Test fun onePictureSourceAtATime() {
        val contact = "contact:alex"
        val dm = "shortcut:discord/dm-alex"
        val links = LinkState().link(contact, dm)
        val none = PhotoPicks()

        val (l1, p1) = ContactPhotos.choose(links, none, contact, PictureChoice.Linked(dm))
        assertEquals(dm, l1.photoChoice[contact])
        assertTrue(p1.picks.isEmpty())

        val (l2, p2) = ContactPhotos.choose(l1, p1, contact, PictureChoice.Photo(google))
        assertTrue(l2.photoChoice.isEmpty())
        assertEquals(google, p2.picks[contact])

        val (l3, p3) = ContactPhotos.choose(l2, p2, contact, PictureChoice.Linked(dm))
        assertEquals(dm, l3.photoChoice[contact])
        assertTrue(p3.picks.isEmpty())

        val (l4, p4) = ContactPhotos.choose(l3, ContactPhotos.choose(l3, p3, contact, PictureChoice.Photo(whatsapp)).second, contact, PictureChoice.Default)
        assertTrue(l4.photoChoice.isEmpty())
        assertTrue(p4.picks.isEmpty())
    }

    @Test fun photoPicksOnLinkedContactsAreIndependent() {
        val (_, picks) = ContactPhotos.choose(LinkState(), PhotoPicks(), "contact:a", PictureChoice.Photo(google))
        val (_, both) = ContactPhotos.choose(LinkState(), picks, "contact:b", PictureChoice.Photo(signal))
        assertEquals(google, both.picks["contact:a"])
        assertEquals(signal, both.picks["contact:b"])
        assertNotEquals(both.picks["contact:a"], both.picks["contact:b"])
    }

    @Test fun averageHashSetsTheBrighterThanAverageBits() {
        val flat = IntArray(64) { 100 }
        assertEquals(0L, ContactPhotos.averageHash(flat))
        val half = IntArray(64) { if (it < 32) 0 else 255 }
        assertEquals(0xFFFFFFFFL shl 32, ContactPhotos.averageHash(half))
        // Brightness changes (the same picture a bit lighter) keep the hash close.
        val lighter = IntArray(64) { half[it] / 2 + 20 }
        assertEquals(ContactPhotos.averageHash(half), ContactPhotos.averageHash(lighter))
    }

    @Test fun accountLabelsNameTheAppOrAccount() {
        assertEquals("WhatsApp", ContactPhotos.accountLabel(whatsapp))
        assertEquals("Signal", ContactPhotos.accountLabel(signal))
        assertEquals("Google · me@gmail.com", ContactPhotos.accountLabel(google))
        assertEquals("Phone", ContactPhotos.accountLabel(PhotoSource("", "", null, 1)))
        assertEquals("Phone", ContactPhotos.accountLabel(PhotoSource("com.android.contacts", "Phone", null, 1)))
        assertEquals("Fastmail · me@fastmail.com", ContactPhotos.accountLabel(PhotoSource("com.fastmail", "me@fastmail.com", "x", 1)))
    }
}
