package com.psyberition.arcessa.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockScrollTest {
    @Test fun snapsToTheThumbEndUntilTheUserHasScrolled() {
        assertTrue(DockScroll.snapsToThumbEnd(overflow = true, startAtEnd = true, userScrolled = false))
        // The list changed while the user was scrolled: stay put.
        assertFalse(DockScroll.snapsToThumbEnd(overflow = true, startAtEnd = true, userScrolled = true))
    }

    @Test fun neverSnapsWithoutOverflowOrWhenTheStartIsNotAtTheEnd() {
        assertFalse(DockScroll.snapsToThumbEnd(overflow = false, startAtEnd = true, userScrolled = false))
        assertFalse(DockScroll.snapsToThumbEnd(overflow = true, startAtEnd = false, userScrolled = false))
    }
}
