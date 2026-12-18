package com.medicamp.app

import com.medicamp.app.util.TotpHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpHelperTest {

    @Test
    fun `matches RFC 6238 SHA1 test vector`() {
        // RFC 6238 test secret "12345678901234567890" -> Base32 "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        // At t = 59s -> counter = 1 -> 94287082 -> last 6 digits = 287082
        val code = TotpHelper.generateCode(secret, timeMillis = 59_000L)
        assertEquals("287082", code)
        assertTrue(TotpHelper.verifyCode(secret, "287082", timeMillis = 59_000L))
        assertFalse(TotpHelper.verifyCode(secret, "000000", timeMillis = 59_000L))
    }

    @Test
    fun `generates valid Base32 secret and otpauth URI`() {
        val secret = TotpHelper.generateSecret()
        assertTrue(secret.length >= 32)
        val uri = TotpHelper.buildOtpAuthUri("admin@medicamp.org", secret)
        assertTrue(uri.startsWith("otpauth://totp/MEDICAMP:admin@medicamp.org?secret=$secret"))
        val code = TotpHelper.generateCode(secret)
        assertTrue(TotpHelper.verifyCode(secret, code))
    }
}
