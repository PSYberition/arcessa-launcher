package com.psyberition.arcessa.data

import java.security.SecureRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHashTest {
    // Few iterations keep the tests fast; the format carries the count, so verify works for any.
    private val fast = 1_000

    @Test fun theRightPinVerifies() {
        val record = PinHash.create("2468", fast)
        assertTrue(PinHash.verify("2468", record))
    }

    @Test fun aWrongPinDoesNot() {
        val record = PinHash.create("2468", fast)
        assertFalse(PinHash.verify("2469", record))
        assertFalse(PinHash.verify("", record))
        assertFalse(PinHash.verify("24680", record))
    }

    @Test fun thePinIsNotInTheRecord() {
        val record = PinHash.create("918273", fast)
        assertFalse(record.contains("918273"))
    }

    @Test fun everyRecordHasItsOwnSalt() {
        val a = PinHash.create("1234", fast)
        val b = PinHash.create("1234", fast)
        assertNotEquals(a, b)
        assertTrue(PinHash.verify("1234", a))
        assertTrue(PinHash.verify("1234", b))
    }

    @Test fun recordIsVersionedAndKeepsItsIterationCount() {
        val parts = PinHash.create("1234", 1_234).split("$")
        assertEquals(4, parts.size)
        assertEquals("v1", parts[0])
        assertEquals("1234", parts[1])
    }

    @Test fun theDefaultCostIsHigh() {
        assertTrue(PinHash.DEFAULT_ITERATIONS >= 100_000)
        assertEquals("v1", PinHash.create("1234", random = SecureRandom()).substringBefore("$"))
    }

    @Test fun aMissingOrDamagedRecordNeverMatches() {
        val record = PinHash.create("1234", fast)
        assertFalse(PinHash.verify("1234", null))
        assertFalse(PinHash.verify("1234", ""))
        assertFalse(PinHash.verify("1234", "1234"))
        assertFalse(PinHash.verify("1234", record.replaceFirst("v1", "v2")))
        assertFalse(PinHash.verify("1234", record.substringBeforeLast("$") + "$" + "!!!"))
        val parts = record.split("$")
        assertFalse(PinHash.verify("1234", listOf(parts[0], "abc", parts[2], parts[3]).joinToString("$")))
        assertFalse(PinHash.verify("1234", record.substringBeforeLast("$")))
    }

    @Test fun pinsAreFourToSixteenDigits() {
        assertTrue(PinHash.isValid("1234"))
        assertTrue(PinHash.isValid("0000000000000000"))
        assertFalse(PinHash.isValid("123"))
        assertFalse(PinHash.isValid("12345678901234567"))
        assertFalse(PinHash.isValid("12a4"))
        assertFalse(PinHash.isValid("12 4"))
        assertFalse(PinHash.isValid(""))
    }
}
