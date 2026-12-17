package com.medicamp.app.util

import com.medicamp.app.data.model.DashboardStats
import com.medicamp.app.data.model.ParticipantWithAttendance
import java.util.Calendar

object StatsCalculator {

    fun calculate(
        items: List<ParticipantWithAttendance>,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardStats {
        val startOfDay = startOfDayMillis(nowMillis)
        val total = items.size
        val today = items.count { it.registration.createdAt >= startOfDay }
        val attended = items.count { it.isCampAttended }
        val pending = (total - attended).coerceAtLeast(0)
        val donors = items.count { it.registration.isBloodDonorWilling }
        val bloodTests = items.count { it.attendance.bloodTestCompleted }

        var completedVisits = 0
        var expectedVisits = 0
        items.forEach { item ->
            val selectedCount = item.registration.selectedDepartments.size.coerceAtMost(2)
            expectedVisits += selectedCount
            completedVisits += item.attendance.completedDoctorVisitCount.coerceAtMost(selectedCount)
        }
        val pendingVisits = (expectedVisits - completedVisits).coerceAtLeast(0)

        return DashboardStats(
            totalRegistrations = total,
            todaysRegistrations = today,
            totalAttended = attended,
            pendingAttendance = pending,
            bloodDonors = donors,
            bloodTestsCompleted = bloodTests,
            doctorVisits = completedVisits,
            pendingDoctorVisits = pendingVisits
        )
    }

    private fun startOfDayMillis(nowMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
