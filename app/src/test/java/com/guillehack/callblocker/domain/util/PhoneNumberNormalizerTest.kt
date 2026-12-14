package com.guillehack.callblocker.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    private val normalizer = PhoneNumberNormalizer()

    @Test
    fun `argentine AMBA formats normalize to same key and match each other`() {
        val formats = listOf(
            "+54 9 11 1234-5678",
            "+54 11 1234-5678",
            "5491112345678",
            "0054 9 11 1234 5678",
            "011 15 1234-5678",
            "(011) 15-1234-5678",
            "11 15 1234 5678",
            "11 1234-5678",
            "1112345678"
        )

        val normalizedKeys = formats.map { format ->
            val result = normalizer.normalize(format)
            assertNotNull("Expected non-null for $format", result)
            result!!.normalizedDigits
        }.toSet()

        assertEquals(setOf("541112345678"), normalizedKeys)

        val regex = normalizer.normalize("+54 9 11 1234-5678")!!.regexPattern
        for (incoming in formats) {
            assertTrue("Expected $incoming to match $regex", normalizer.matches(incoming, regex))
        }

        assertFalse(normalizer.matches("+54 9 11 9999-5678", regex))
    }

    @Test
    fun `argentine interior 3-digit area code formats normalize and match`() {
        val formats = listOf(
            "+54 9 351 123-4567",
            "0351 15 123-4567",
            "351 15 1234567",
            "3511234567"
        )

        val keys = formats.map { normalizer.normalize(it)!!.normalizedDigits }.toSet()
        assertEquals(setOf("543511234567"), keys)

        val regex = normalizer.normalize("0351 15 123-4567")!!.regexPattern
        for (incoming in formats) {
            assertTrue("Expected $incoming to match", normalizer.matches(incoming, regex))
        }
        assertFalse(normalizer.matches("+54 9 351 999-4567", regex))
    }

    @Test
    fun `argentine interior 4-digit area code formats normalize and match`() {
        val formats = listOf(
            "+54 9 2944 12-3456",
            "02944 15 12-3456",
            "2944123456"
        )

        val keys = formats.map { normalizer.normalize(it)!!.normalizedDigits }.toSet()
        assertEquals(setOf("542944123456"), keys)

        val regex = normalizer.normalize("2944123456")!!.regexPattern
        for (incoming in formats) {
            assertTrue("Expected $incoming to match", normalizer.matches(incoming, regex))
        }
    }

    @Test
    fun `local 15 without area code matches full national and international format`() {
        val result = normalizer.normalize("15 1234-5678")
        assertNotNull(result)
        assertTrue(normalizer.matches("+54 9 11 1234-5678", result!!.regexPattern))
        assertTrue(normalizer.matches("011 15 1234-5678", result.regexPattern))
        assertFalse(normalizer.matches("+54 9 11 8765-4321", result.regexPattern))
    }

    @Test
    fun `foreign international numbers normalize and match accurately`() {
        val usResult = normalizer.normalize("+1 (555) 123-4567")
        assertNotNull(usResult)
        assertEquals("15551234567", usResult!!.normalizedDigits)
        assertTrue(normalizer.matches("+1 555 123 4567", usResult.regexPattern))
        assertTrue(normalizer.matches("0015551234567", usResult.regexPattern))
        assertFalse(normalizer.matches("+54 9 11 1234-5678", usResult.regexPattern))
    }

    @Test
    fun `too short or blank input returns null`() {
        assertNull(normalizer.normalize(""))
        assertNull(normalizer.normalize("   "))
        assertNull(normalizer.normalize("12345"))
    }
}
