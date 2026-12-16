package com.psyberition.arcessa.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackTest {
    private val d = Feedback.Details("1.6.0", "Play", "15 (API 35)", "Google Pixel 9")

    @Test
    fun issueUrlUsesTheTemplateAndPrefillsFields() {
        val url = Feedback.issueUrl(d)
        assertTrue(url.startsWith("https://github.com/PSYberition/arcessa-launcher/issues/new?template=bug_report.yml&"))
        assertTrue(url.contains("version=1.6.0"))
        assertTrue(url.contains("flavor=Play"))
        assertTrue(url.contains("android=15%20%28API%2035%29"))
        assertTrue(url.contains("device=Google%20Pixel%209"))
        assertFalse(url.contains("+"))
    }

    @Test
    fun mailtoGoesToTheDeveloperWithDetails() {
        val uri = Feedback.mailto(d)
        assertTrue(uri.startsWith("mailto:dev@berition.com?subject=Arcessa%20feedback%20%281.6.0%29&body="))
        assertTrue(uri.contains("Google%20Pixel%209"))
        assertTrue(Feedback.summary(d).contains("Build: Play"))
    }

    @Test
    fun typedCountIsOneToTwelve() {
        assertEquals(1, TypedCount.parse("1"))
        assertEquals(12, TypedCount.parse(" 12 "))
        assertNull(TypedCount.parse("13"))
        assertNull(TypedCount.parse("0"))
        assertNull(TypedCount.parse("x"))
    }
}
