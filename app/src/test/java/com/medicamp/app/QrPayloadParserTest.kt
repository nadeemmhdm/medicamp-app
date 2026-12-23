package com.medicamp.app

import com.medicamp.app.util.QrPayloadParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrPayloadParserTest {

    @Test
    fun `parses website JSON QR payload accurately`() {
        val json = """
            {"app":"MEDCAMP","id":"MC-2026-00042","token":"MCQR-A1B2C3D4E5F60718293A4B5C6D7E8F90","name":"Asha","depts":["general-medicine"]}
        """.trimIndent()
        val parsed = QrPayloadParser.parse(json)
        assertTrue(parsed.isValidFormat)
        assertEquals("MC-2026-00042", parsed.registrationId)
        assertEquals("MCQR-A1B2C3D4E5F60718293A4B5C6D7E8F90", parsed.qrToken)
    }

    @Test
    fun `parses raw MCQR token and raw registration ID`() {
        val tokenResult = QrPayloadParser.parse("mcqr-a1b2c3d4e5f60718293a4b5c6d7e8f90")
        assertTrue(tokenResult.isValidFormat)
        assertEquals("MCQR-A1B2C3D4E5F60718293A4B5C6D7E8F90", tokenResult.qrToken)

        val idResult = QrPayloadParser.parse("MC-2026-00001")
        assertTrue(idResult.isValidFormat)
        assertEquals("MC-2026-00001", idResult.registrationId)
    }

    @Test
    fun `rejects invalid QR payloads and foreign app JSON`() {
        assertFalse(QrPayloadParser.parse("").isValidFormat)
        assertFalse(QrPayloadParser.parse("https://example.com/random").isValidFormat)
        val foreign = QrPayloadParser.parse("""{"app":"OTHER","id":"MC-2026-00001","token":"MCQR-1234567890ABCDEF"}""")
        assertFalse(foreign.isValidFormat)
        assertNull(foreign.registrationId)
    }

    @Test
    fun `round trips website compatible QR payload`() {
        val payload = QrPayloadParser.buildWebsiteCompatibleQrPayload(
            registrationId = "MC-2026-00099",
            qrToken = "MCQR-00112233445566778899AABBCCDDEEFF",
            fullName = "Rahul",
            selectedDepartments = listOf("cardiology", "dental")
        )
        val parsed = QrPayloadParser.parse(payload)
        assertTrue(parsed.isValidFormat)
        assertEquals("MC-2026-00099", parsed.registrationId)
        assertEquals("MCQR-00112233445566778899AABBCCDDEEFF", parsed.qrToken)
    }

    @Test
    fun acceptsWebsitePayloadAndPhIds() {
        val web = QrPayloadParser.parse("{\"app\":\"MEDICAMP\",\"id\":\"PH-260812-0042\",\"token\":\"abc\"}")
        org.junit.Assert.assertTrue(web.isValidFormat)
        org.junit.Assert.assertTrue(QrPayloadParser.parse("PH-260812-0042").isValidFormat)
    }

    @Test
    fun acceptsConfirmationLink() {
        org.junit.Assert.assertEquals("-Ab_1", QrPayloadParser.parse("https://poomukham.org/medical-camp/?id=-Ab_1").regKey)
    }
}
