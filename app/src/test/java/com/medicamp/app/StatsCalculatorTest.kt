package com.medicamp.app

import com.medicamp.app.data.model.AttendanceRecord
import com.medicamp.app.data.model.DoctorVisitRecord
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.RegistrationRecord
import com.medicamp.app.util.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun `computes all 8 dashboard metrics accurately`() {
        val now = 1_766_000_000_000L
        val items = listOf(
            ParticipantWithAttendance(
                registration = RegistrationRecord(
                    regKey = "k1",
                    registrationId = "MC-2026-00001",
                    selectedDepartments = listOf("general-medicine", "cardiology"),
                    bloodDonationWillingness = "yes",
                    createdAt = now
                ),
                attendance = AttendanceRecord(
                    regKey = "k1",
                    campCheckedIn = true,
                    bloodTestCompleted = true,
                    verifiedBloodGroup = "O+",
                    doctorVisits = mapOf(
                        "general-medicine" to DoctorVisitRecord("general-medicine", visited = true)
                    )
                )
            ),
            ParticipantWithAttendance(
                registration = RegistrationRecord(
                    regKey = "k2",
                    registrationId = "MC-2026-00002",
                    selectedDepartments = listOf("dental"),
                    bloodDonationWillingness = "no",
                    createdAt = now - 86_400_000L * 3
                ),
                attendance = AttendanceRecord(regKey = "k2", campCheckedIn = false)
            )
        )

        val stats = StatsCalculator.calculate(items, nowMillis = now)
        assertEquals(2, stats.totalRegistrations)
        assertEquals(1, stats.todaysRegistrations)
        assertEquals(1, stats.totalAttended)
        assertEquals(1, stats.pendingAttendance)
        assertEquals(1, stats.bloodDonors)
        assertEquals(1, stats.bloodTestsCompleted)
        assertEquals(1, stats.doctorVisits)
        assertEquals(2, stats.pendingDoctorVisits)
    }
}
