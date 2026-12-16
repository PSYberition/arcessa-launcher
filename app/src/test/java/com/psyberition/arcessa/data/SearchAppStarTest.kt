package com.psyberition.arcessa.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchAppStarTest {
    @Test
    fun starringADisabledAppEnablesIt() {
        assertTrue(SearchAppStar.enableOnStar("com.duck", setOf("com.google")))
        assertFalse(SearchAppStar.enableOnStar("com.google", setOf("com.google")))
    }

    @Test
    fun theStarredAppCantBeTurnedOff() {
        assertNotNull(SearchAppStar.disableBlockedReason("com.google", turningOn = false, starredPackage = "com.google"))
        assertNull(SearchAppStar.disableBlockedReason("com.google", turningOn = true, starredPackage = "com.google"))
        assertNull(SearchAppStar.disableBlockedReason("com.duck", turningOn = false, starredPackage = "com.google"))
    }
}
