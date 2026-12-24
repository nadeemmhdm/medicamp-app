package com.medicamp.app

import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.util.PassExportManager
import com.medicamp.app.util.WhatsAppHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsAppAndCsvTest {

    @Test
    fun `normalizes Indian mobile numbers for WhatsApp`() {
        assertEquals("919876543210", WhatsAppHelper.normalizeIndianWhatsAppNumber("9876543210"))
        assertEquals("919876543210", WhatsAppHelper.normalizeIndianWhatsAppNumber("+91 98765-43210"))
        assertEquals("919876543210", WhatsAppHelper.normalizeIndianWhatsAppNumber("09876543210"))
    }

    @Test
    fun `escapes CSV values per RFC 4180`() {
        assertEquals("Plain", PassExportManager.csvEscape("Plain"))
        assertEquals("\"Thrissur, Kerala\"", PassExportManager.csvEscape("Thrissur, Kerala"))
        assertEquals("\"He said \"\"Hi\"\"\"", PassExportManager.csvEscape("He said \"Hi\""))
    }

    @Test
    fun `parses staff roles safely`() {
        assertEquals(StaffRole.ADMIN, StaffRole.fromWire("admin"))
        assertEquals(StaffRole.VOLUNTEER, StaffRole.fromWire("VOLUNTEER"))
        assertNull(StaffRole.fromWire("superadmin"))
    }

    @Test
    fun csvBlocksFormulas() {
        org.junit.Assert.assertEquals("'=1+1", PassExportManager.csvEscape("=1+1"))
    }
}
