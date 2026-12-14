package com.example

import com.example.data.security.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun persianDigitsNormalizeCorrectly() {
        assertEquals("09123456789", PasswordHasher.normalizePersianDigits("۰۹۱۲۳۴۵۶۷۸۹"))
        assertTrue(PasswordHasher.isValidIranianMobile("۰۹۱۲۳۴۵۶۷۸۹"))
        assertFalse(PasswordHasher.isValidIranianMobile("08123456789"))
    }

    @Test
    fun httpsUrlValidationRejectsCleartextAndPrivateIps() {
        assertTrue(PasswordHasher.isValidHttpsUrl("https://hamyarroosta.ir"))
        assertFalse(PasswordHasher.isValidHttpsUrl("http://hamyarroosta.ir"))
        assertFalse(PasswordHasher.isValidHttpsUrl("https://127.0.0.1"))
        assertFalse(PasswordHasher.isValidHttpsUrl("https://192.168.1.10"))
    }
}
