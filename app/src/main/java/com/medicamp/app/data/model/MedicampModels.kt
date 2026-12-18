package com.medicamp.app.data.model

/**
 * Matches `/registrations/{regKey}` from the existing MEDICAMP website RTDB schema.
 */
data class RegistrationRecord(
    val regKey: String = "",
    val registrationId: String = "",
    val qrToken: String = "",
    val fullName: String = "",
    val age: Int = 0,
    val gender: String = "prefer_not_to_say",
    val mobile: String = "",
    val email: String? = null,
    val place: String = "",
    val emergencyContact: String? = null,
    val hasMedicalConditions: Boolean = false,
    val medicalConditions: List<String> = emptyList(),
    val medicalNotes: String? = null,
    val selectedDepartments: List<String> = emptyList(),
    val selectedDepartmentNamesEn: List<String> = emptyList(),
    val selectedDepartmentNamesMl: List<String> = emptyList(),
    val bloodDonationWillingness: String = "no",
    val bloodGroup: String = "unknown",
    val privacyConsent: Boolean = true,
    val status: String = "registered",
    val language: String = "en",
    val campEdition: String = "MEDICAMP-2026",
    val createdAt: Long = 0L
) {
    val isBloodDonorWilling: Boolean
        get() = bloodDonationWillingness.equals("yes", ignoreCase = true)

    val isOnMedication: Boolean
        get() = medicalConditions.contains("on_medication") || !medicalNotes.isNullOrBlank()
}

/**
 * Stored under `/attendance/{regKey}` to extend registration records without overwriting them.
 */
data class AttendanceRecord(
    val regKey: String = "",
    val registrationId: String = "",
    val campCheckedIn: Boolean = false,
    val campCheckedInAt: Long? = null,
    val campCheckedInBy: String? = null,
    val bloodTestCompleted: Boolean = false,
    val bloodTestAt: Long? = null,
    val bloodTestBy: String? = null,
    val verifiedBloodGroup: String? = null,
    val verifiedBloodGroupAt: Long? = null,
    val verifiedBloodGroupBy: String? = null,
    val doctorVisits: Map<String, DoctorVisitRecord> = emptyMap()
) {
    val completedDoctorVisitCount: Int
        get() = doctorVisits.values.count { it.visited }
}

data class DoctorVisitRecord(
    val deptId: String = "",
    val visited: Boolean = false,
    val visitedAt: Long? = null,
    val visitedBy: String? = null
)

data class ParticipantWithAttendance(
    val registration: RegistrationRecord,
    val attendance: AttendanceRecord = AttendanceRecord(
        regKey = registration.regKey,
        registrationId = registration.registrationId,
        campCheckedIn = registration.status == "checked_in" || registration.status == "completed"
    )
) {
    val isCampAttended: Boolean
        get() = attendance.campCheckedIn ||
            registration.status == "checked_in" ||
            registration.status == "completed"
}

enum class StaffRole(val wireValue: String) {
    ADMIN("admin"),
    VOLUNTEER("volunteer");

    companion object {
        fun fromWire(value: String?): StaffRole? = when (value?.lowercase()) {
            "admin" -> ADMIN
            "volunteer" -> VOLUNTEER
            else -> null
        }
    }
}

data class StaffUser(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val role: StaffRole = StaffRole.VOLUNTEER,
    val active: Boolean = true,
    val canCorrectAttendance: Boolean = false,
    val totpEnabled: Boolean = false,
    val totpSecret: String? = null,
    val createdAt: Long = 0L,
    val createdBy: String = ""
)

data class BannerConfig(
    val titleEn: String = "Community Multi-Specialty Medical Camp 2026",
    val titleMl: String = "സൗജന്യ മൾട്ടി-സ്പെഷ്യാലിറ്റി മെഡിക്കൽ ക്യാമ്പ് 2026",
    val subtitleEn: String = "",
    val subtitleMl: String = "",
    val dateEn: String = "Sunday, 18 January 2026",
    val dateMl: String = "2026 ജനുവരി 18, ഞായറാഴ്ച",
    val venueEn: String = "Town Community Pavilion, Thrissur",
    val venueMl: String = "ടൗൺ കമ്മ്യൂണിറ്റി പവിലിയൻ, തൃശ്ശൂർ",
    val hoursEn: String = "8:30 AM – 2:00 PM",
    val hoursMl: String = "രാവിലെ 8:30 – ഉച്ചയ്ക്ക് 2:00",
    val ctaEn: String = "Complete Registration",
    val ctaMl: String = "രജിസ്ട്രേഷൻ ആരംഭിക്കുക",
    val imageUrl: String = "",
    val visible: Boolean = true,
    val updatedAt: Long = 0L
)

data class DepartmentConfig(
    val id: String = "",
    val order: Int = 1,
    val nameEn: String = "",
    val nameMl: String = "",
    val descriptionEn: String = "",
    val descriptionMl: String = "",
    val doctorEn: String = "",
    val doctorMl: String = "",
    val roomLabel: String = "",
    val active: Boolean = true
)

data class ExtraCampSettings(
    val instructionsEn: String = "Please bring your Registration ID / QR Pass and arrive 15 minutes before your slot.",
    val instructionsMl: String = "ദയവായി നിങ്ങളുടെ രജിസ്ട്രേഷൻ ഐഡി / ക്യുആർ പാസ് കൊണ്ടുവരിക.",
    val teamContacts: String = "",
    val registrationOpen: Boolean = true
)

data class CampSettings(
    val banner: BannerConfig = BannerConfig(),
    val departments: List<DepartmentConfig> = emptyList(),
    val extra: ExtraCampSettings = ExtraCampSettings()
)

data class AuditLogEntry(
    val logId: String = "",
    val participantRegKey: String = "",
    val registrationId: String = "",
    val action: String = "",
    val previousValue: String = "",
    val newValue: String = "",
    val changedByUid: String = "",
    val changedByEmail: String = "",
    val timestamp: Long = 0L,
    val reason: String = ""
)

data class MessageLogEntry(
    val logId: String = "",
    val registrationId: String = "",
    val mobile: String = "",
    val channel: String = "whatsapp_intent",
    val messagePreview: String = "",
    val sentByUid: String = "",
    val timestamp: Long = 0L
)

data class DashboardStats(
    val totalRegistrations: Int = 0,
    val todaysRegistrations: Int = 0,
    val totalAttended: Int = 0,
    val pendingAttendance: Int = 0,
    val bloodDonors: Int = 0,
    val bloodTestsCompleted: Int = 0,
    val doctorVisits: Int = 0,
    val pendingDoctorVisits: Int = 0
)

enum class AppLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ML("ml", "മലയാളം")
}

val VALID_BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
val REGISTRATION_BLOOD_GROUPS = VALID_BLOOD_GROUPS + "unknown"

data class MedicalConditionOption(
    val key: String,
    val labelEn: String,
    val labelMl: String
)

val MEDICAL_CONDITION_OPTIONS = listOf(
    MedicalConditionOption("diabetes", "Diabetes", "പ്രമേഹം (Diabetes)"),
    MedicalConditionOption("hypertension", "High Blood Pressure", "ഉയർന്ന രക്തസമ്മർദ്ദം (BP)"),
    MedicalConditionOption("asthma", "Asthma / Breathing Issues", "ആസ്ത്മ / ശ്വാസതടസ്സം"),
    MedicalConditionOption("heart_disease", "Heart Condition", "ഹൃദയസംബന്ധമായ അസുഖം"),
    MedicalConditionOption("thyroid", "Thyroid Disorder", "തൈറോയ്ഡ് പ്രശ്നം"),
    MedicalConditionOption("kidney_care", "Kidney Condition", "വൃക്കരോഗം"),
    MedicalConditionOption("allergies", "Drug / Food Allergies", "മരുന്ന് / ഭക്ഷണ അലർജി"),
    MedicalConditionOption("on_medication", "Currently Taking Medication", "നിലവിൽ മരുന്നുകൾ കഴിക്കുന്നു")
)
