package com.medicamp.app.data.repository

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.medicamp.app.data.model.AttendanceRecord
import com.medicamp.app.data.model.AuditLogEntry
import com.medicamp.app.data.model.BannerConfig
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.DoctorVisitRecord
import com.medicamp.app.data.model.ExtraCampSettings
import com.medicamp.app.data.model.MessageLogEntry
import com.medicamp.app.data.model.RegistrationRecord
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.model.VALID_BLOOD_GROUPS
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class MedicampRepository @Inject constructor(
    private val database: FirebaseDatabase?
) {

    fun observeRegistrations(): Flow<List<RegistrationRecord>> = callbackFlow {
        if (database == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val ref = database.getReference("registrations")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    parseRegistration(child.key.orEmpty(), child)
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                // Keep previous state or emit empty on permission revocation
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeAttendance(): Flow<Map<String, AttendanceRecord>> = callbackFlow {
        if (database == null) {
            trySend(emptyMap())
            awaitClose { }
            return@callbackFlow
        }
        val ref = database.getReference("attendance")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val map = mutableMapOf<String, AttendanceRecord>()
                for (child in snapshot.children) {
                    val key = child.key ?: continue
                    map[key] = parseAttendance(key, child)
                }
                trySend(map)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeCampSettings(): Flow<CampSettings> = callbackFlow {
        if (database == null) {
            trySend(CampSettings())
            awaitClose { }
            return@callbackFlow
        }
        val ref = database.getReference("campSettings")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val bannerSnap = snapshot.child("banner")
                val banner = BannerConfig(
                    titleEn = bannerSnap.child("titleEn").getValue(String::class.java) ?: BannerConfig().titleEn,
                    titleMl = bannerSnap.child("titleMl").getValue(String::class.java) ?: BannerConfig().titleMl,
                    subtitleEn = bannerSnap.child("subtitleEn").getValue(String::class.java) ?: "",
                    subtitleMl = bannerSnap.child("subtitleMl").getValue(String::class.java) ?: "",
                    dateEn = bannerSnap.child("dateEn").getValue(String::class.java) ?: BannerConfig().dateEn,
                    dateMl = bannerSnap.child("dateMl").getValue(String::class.java) ?: BannerConfig().dateMl,
                    venueEn = bannerSnap.child("venueEn").getValue(String::class.java) ?: BannerConfig().venueEn,
                    venueMl = bannerSnap.child("venueMl").getValue(String::class.java) ?: BannerConfig().venueMl,
                    hoursEn = bannerSnap.child("hoursEn").getValue(String::class.java) ?: BannerConfig().hoursEn,
                    hoursMl = bannerSnap.child("hoursMl").getValue(String::class.java) ?: BannerConfig().hoursMl,
                    ctaEn = bannerSnap.child("ctaEn").getValue(String::class.java) ?: BannerConfig().ctaEn,
                    ctaMl = bannerSnap.child("ctaMl").getValue(String::class.java) ?: BannerConfig().ctaMl,
                    imageUrl = bannerSnap.child("imageUrl").getValue(String::class.java) ?: "",
                    visible = bannerSnap.child("visible").getValue(Boolean::class.java) ?: true,
                    updatedAt = bannerSnap.child("updatedAt").getValue(Long::class.java) ?: 0L
                )

                val depts = snapshot.child("departments").children.mapNotNull { d ->
                    val id = d.child("id").getValue(String::class.java) ?: d.key ?: return@mapNotNull null
                    DepartmentConfig(
                        id = id,
                        order = d.child("order").getValue(Int::class.java) ?: 1,
                        nameEn = d.child("nameEn").getValue(String::class.java) ?: "",
                        nameMl = d.child("nameMl").getValue(String::class.java) ?: "",
                        descriptionEn = d.child("descriptionEn").getValue(String::class.java) ?: "",
                        descriptionMl = d.child("descriptionMl").getValue(String::class.java) ?: "",
                        doctorEn = d.child("doctorEn").getValue(String::class.java) ?: "",
                        doctorMl = d.child("doctorMl").getValue(String::class.java) ?: "",
                        roomLabel = d.child("roomLabel").getValue(String::class.java) ?: "",
                        active = d.child("active").getValue(Boolean::class.java) ?: true
                    )
                }.sortedBy { it.order }

                val extraSnap = snapshot.child("extra")
                val extra = ExtraCampSettings(
                    instructionsEn = extraSnap.child("instructionsEn").getValue(String::class.java)
                        ?: ExtraCampSettings().instructionsEn,
                    instructionsMl = extraSnap.child("instructionsMl").getValue(String::class.java)
                        ?: ExtraCampSettings().instructionsMl,
                    teamContacts = extraSnap.child("teamContacts").getValue(String::class.java) ?: "",
                    registrationOpen = extraSnap.child("registrationOpen").getValue(Boolean::class.java) ?: true
                )

                trySend(CampSettings(banner = banner, departments = depts, extra = extra))
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeStaffList(): Flow<List<StaffUser>> = callbackFlow {
        if (database == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val ref = database.getReference("staff")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    val uid = child.key ?: return@mapNotNull null
                    val role = StaffRole.fromWire(child.child("role").getValue(String::class.java))
                        ?: return@mapNotNull null
                    StaffUser(
                        uid = uid,
                        email = child.child("email").getValue(String::class.java) ?: "",
                        name = child.child("name").getValue(String::class.java) ?: "",
                        role = role,
                        active = child.child("active").getValue(Boolean::class.java) ?: false,
                        canCorrectAttendance = child.child("canCorrectAttendance").getValue(Boolean::class.java) ?: false,
                        createdAt = child.child("createdAt").getValue(Long::class.java) ?: 0L,
                        createdBy = child.child("createdBy").getValue(String::class.java) ?: ""
                    )
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    fun observeAuditLogs(regKey: String? = null): Flow<List<AuditLogEntry>> = callbackFlow {
        if (database == null) {
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        val query = if (regKey != null) {
            database.getReference("auditLogs").orderByChild("participantRegKey").equalTo(regKey)
        } else {
            database.getReference("auditLogs").limitToLast(100)
        }
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = snapshot.children.mapNotNull { child ->
                    AuditLogEntry(
                        logId = child.key ?: "",
                        participantRegKey = child.child("participantRegKey").getValue(String::class.java) ?: "",
                        registrationId = child.child("registrationId").getValue(String::class.java) ?: "",
                        action = child.child("action").getValue(String::class.java) ?: "",
                        previousValue = child.child("previousValue").getValue(String::class.java) ?: "",
                        newValue = child.child("newValue").getValue(String::class.java) ?: "",
                        changedByUid = child.child("changedByUid").getValue(String::class.java) ?: "",
                        changedByEmail = child.child("changedByEmail").getValue(String::class.java) ?: "",
                        timestamp = child.child("timestamp").getValue(Long::class.java) ?: 0L,
                        reason = child.child("reason").getValue(String::class.java) ?: ""
                    )
                }.sortedByDescending { it.timestamp }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {}
        }
        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    suspend fun markCampAttendance(
        regKey: String,
        registrationId: String,
        qrToken: String,
        staffUid: String,
        staffEmail: String
    ): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        runRtdbTransaction(db.getReference("attendance").child(regKey)) { current ->
            val checkedIn = current.child("campCheckedIn").getValue(Boolean::class.java) ?: false
            if (checkedIn) {
                throw IllegalStateException("Participant is already checked in.")
            }
            current.child("regKey").value = regKey
            current.child("registrationId").value = registrationId
            current.child("campCheckedIn").value = true
            current.child("campCheckedInAt").value = now
            current.child("campCheckedInBy").value = staffUid
            Transaction.success(current)
        }

        // Sync existing website status fields atomically
        val updates = mutableMapOf<String, Any?>(
            "registrations/$regKey/status" to "checked_in"
        )
        if (qrToken.isNotBlank()) {
            updates["qrIndex/$qrToken/status"] = "checked_in"
        }
        db.reference.updateChildren(updates).await()

        appendAuditLog(
            participantRegKey = regKey,
            registrationId = registrationId,
            action = "CAMP_CHECK_IN",
            previousValue = "registered",
            newValue = "checked_in",
            changedByUid = staffUid,
            changedByEmail = staffEmail,
            reason = "QR / Volunteer check-in"
        )
    }

    suspend fun markBloodTestAttendance(
        regKey: String,
        registrationId: String,
        staffUid: String,
        staffEmail: String
    ): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        runRtdbTransaction(db.getReference("attendance").child(regKey)) { current ->
            val checkedIn = current.child("campCheckedIn").getValue(Boolean::class.java) ?: false
            if (!checkedIn) {
                throw IllegalStateException("Camp attendance must be confirmed first.")
            }
            val alreadyDone = current.child("bloodTestCompleted").getValue(Boolean::class.java) ?: false
            if (alreadyDone) {
                throw IllegalStateException("Blood test attendance already recorded.")
            }
            current.child("bloodTestCompleted").value = true
            current.child("bloodTestAt").value = now
            current.child("bloodTestBy").value = staffUid
            Transaction.success(current)
        }

        appendAuditLog(
            participantRegKey = regKey,
            registrationId = registrationId,
            action = "BLOOD_TEST_ATTENDANCE",
            previousValue = "pending",
            newValue = "completed",
            changedByUid = staffUid,
            changedByEmail = staffEmail,
            reason = "Blood test counter check-in"
        )
    }

    suspend fun updateVerifiedBloodGroup(
        regKey: String,
        registrationId: String,
        bloodGroup: String,
        staffUid: String,
        staffEmail: String,
        reason: String = "Verified after blood test"
    ): Result<Unit> = runCatching {
        require(bloodGroup in VALID_BLOOD_GROUPS) { "Invalid blood group: $bloodGroup" }
        val db = database ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        var previousGroup = "none"
        runRtdbTransaction(db.getReference("attendance").child(regKey)) { current ->
            val bloodTestDone = current.child("bloodTestCompleted").getValue(Boolean::class.java) ?: false
            if (!bloodTestDone) {
                throw IllegalStateException("Mark blood test attendance before setting verified blood group.")
            }
            previousGroup = current.child("verifiedBloodGroup").getValue(String::class.java) ?: "none"
            current.child("verifiedBloodGroup").value = bloodGroup
            current.child("verifiedBloodGroupAt").value = now
            current.child("verifiedBloodGroupBy").value = staffUid
            Transaction.success(current)
        }

        appendAuditLog(
            participantRegKey = regKey,
            registrationId = registrationId,
            action = "VERIFIED_BLOOD_GROUP",
            previousValue = previousGroup,
            newValue = bloodGroup,
            changedByUid = staffUid,
            changedByEmail = staffEmail,
            reason = reason
        )
    }

    suspend fun markDoctorVisit(
        regKey: String,
        registrationId: String,
        deptId: String,
        selectedDepartments: List<String>,
        staffUid: String,
        staffEmail: String
    ): Result<Unit> = runCatching {
        require(deptId in selectedDepartments) {
            "Participant is not registered for department $deptId."
        }
        val db = database ?: error("Firebase not configured")
        val now = System.currentTimeMillis()
        var completedCount = 0

        runRtdbTransaction(db.getReference("attendance").child(regKey)) { current ->
            val checkedIn = current.child("campCheckedIn").getValue(Boolean::class.java) ?: false
            if (!checkedIn) {
                throw IllegalStateException("Camp attendance must be completed first.")
            }
            val visitsSnap = current.child("doctorVisits")
            val alreadyVisited = visitsSnap.child(deptId).child("visited").getValue(Boolean::class.java) ?: false
            if (alreadyVisited) {
                throw IllegalStateException("Doctor visit already marked for this department.")
            }
            val existingCount = visitsSnap.children.count {
                it.child("visited").getValue(Boolean::class.java) == true
            }
            if (existingCount >= 2) {
                throw IllegalStateException("Maximum 2 doctor visits already completed.")
            }
            visitsSnap.child(deptId).child("deptId").value = deptId
            visitsSnap.child(deptId).child("visited").value = true
            visitsSnap.child(deptId).child("visitedAt").value = now
            visitsSnap.child(deptId).child("visitedBy").value = staffUid
            completedCount = existingCount + 1
            Transaction.success(current)
        }

        if (completedCount >= selectedDepartments.size.coerceAtMost(2)) {
            db.getReference("registrations").child(regKey).child("status").setValue("completed").await()
        }

        appendAuditLog(
            participantRegKey = regKey,
            registrationId = registrationId,
            action = "DOCTOR_VISIT",
            previousValue = "$deptId:pending",
            newValue = "$deptId:visited",
            changedByUid = staffUid,
            changedByEmail = staffEmail,
            reason = "Doctor consultation completed"
        )
    }

    suspend fun adminCorrectAttendance(
        regKey: String,
        registrationId: String,
        qrToken: String,
        campCheckedIn: Boolean,
        bloodTestCompleted: Boolean,
        verifiedBloodGroup: String?,
        doctorVisits: Map<String, Boolean>,
        previousSummary: String,
        newSummary: String,
        reason: String,
        adminUid: String,
        adminEmail: String
    ): Result<Unit> = runCatching {
        require(reason.isNotBlank()) { "Correction reason is required." }
        val db = database ?: error("Firebase not configured")
        val now = System.currentTimeMillis()

        val updates = mutableMapOf<String, Any?>(
            "attendance/$regKey/regKey" to regKey,
            "attendance/$regKey/registrationId" to registrationId,
            "attendance/$regKey/campCheckedIn" to campCheckedIn,
            "attendance/$regKey/bloodTestCompleted" to bloodTestCompleted,
            "attendance/$regKey/verifiedBloodGroup" to verifiedBloodGroup?.takeIf { it in VALID_BLOOD_GROUPS },
            "registrations/$regKey/status" to if (campCheckedIn) "checked_in" else "registered"
        )
        if (qrToken.isNotBlank()) {
            updates["qrIndex/$qrToken/status"] = if (campCheckedIn) "checked_in" else "registered"
        }
        doctorVisits.forEach { (deptId, visited) ->
            updates["attendance/$regKey/doctorVisits/$deptId/deptId"] = deptId
            updates["attendance/$regKey/doctorVisits/$deptId/visited"] = visited
            if (visited) {
                updates["attendance/$regKey/doctorVisits/$deptId/visitedAt"] = now
                updates["attendance/$regKey/doctorVisits/$deptId/visitedBy"] = adminUid
            }
        }

        db.reference.updateChildren(updates).await()

        appendAuditLog(
            participantRegKey = regKey,
            registrationId = registrationId,
            action = "ADMIN_CORRECTION",
            previousValue = previousSummary,
            newValue = newSummary,
            changedByUid = adminUid,
            changedByEmail = adminEmail,
            reason = reason.trim()
        )
    }

    suspend fun saveBannerConfig(banner: BannerConfig): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val payload = mapOf(
            "titleEn" to banner.titleEn,
            "titleMl" to banner.titleMl,
            "subtitleEn" to banner.subtitleEn,
            "subtitleMl" to banner.subtitleMl,
            "dateEn" to banner.dateEn,
            "dateMl" to banner.dateMl,
            "venueEn" to banner.venueEn,
            "venueMl" to banner.venueMl,
            "hoursEn" to banner.hoursEn,
            "hoursMl" to banner.hoursMl,
            "ctaEn" to banner.ctaEn,
            "ctaMl" to banner.ctaMl,
            "imageUrl" to banner.imageUrl,
            "visible" to banner.visible,
            "updatedAt" to System.currentTimeMillis()
        )
        db.getReference("campSettings/banner").setValue(payload).await()
    }

    suspend fun saveDepartmentsConfig(departments: List<DepartmentConfig>): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val payload = departments.associate { dept ->
            dept.id to mapOf(
                "id" to dept.id,
                "order" to dept.order,
                "nameEn" to dept.nameEn,
                "nameMl" to dept.nameMl,
                "descriptionEn" to dept.descriptionEn,
                "descriptionMl" to dept.descriptionMl,
                "doctorEn" to dept.doctorEn,
                "doctorMl" to dept.doctorMl,
                "roomLabel" to dept.roomLabel,
                "active" to dept.active
            )
        }
        db.getReference("campSettings/departments").setValue(payload).await()
    }

    suspend fun saveExtraSettings(extra: ExtraCampSettings): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val payload = mapOf(
            "instructionsEn" to extra.instructionsEn,
            "instructionsMl" to extra.instructionsMl,
            "teamContacts" to extra.teamContacts,
            "registrationOpen" to extra.registrationOpen
        )
        db.getReference("campSettings/extra").setValue(payload).await()
    }

    suspend fun updateStaffStatus(uid: String, active: Boolean, role: StaffRole): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val updates = mutableMapOf<String, Any?>(
            "staff/$uid/active" to active,
            "staff/$uid/role" to role.wireValue,
            "admins/$uid" to if (active && role == StaffRole.ADMIN) true else null
        )
        db.reference.updateChildren(updates).await()
    }

    suspend fun logMessage(entry: MessageLogEntry): Result<Unit> = runCatching {
        val db = database ?: error("Firebase not configured")
        val ref = db.getReference("messageLogs").push()
        val payload = mapOf(
            "logId" to (ref.key ?: ""),
            "registrationId" to entry.registrationId,
            "mobile" to entry.mobile,
            "channel" to entry.channel,
            "messagePreview" to entry.messagePreview.take(300),
            "sentByUid" to entry.sentByUid,
            "timestamp" to System.currentTimeMillis()
        )
        ref.setValue(payload).await()
    }

    private suspend fun appendAuditLog(
        participantRegKey: String,
        registrationId: String,
        action: String,
        previousValue: String,
        newValue: String,
        changedByUid: String,
        changedByEmail: String,
        reason: String
    ) {
        val db = database ?: return
        val ref = db.getReference("auditLogs").push()
        val payload = mapOf(
            "logId" to (ref.key ?: ""),
            "participantRegKey" to participantRegKey,
            "registrationId" to registrationId,
            "action" to action,
            "previousValue" to previousValue,
            "newValue" to newValue,
            "changedByUid" to changedByUid,
            "changedByEmail" to changedByEmail,
            "timestamp" to System.currentTimeMillis(),
            "reason" to reason
        )
        ref.setValue(payload).await()
    }

    private suspend fun runRtdbTransaction(
        ref: com.google.firebase.database.DatabaseReference,
        block: (MutableData) -> Transaction.Result
    ) = suspendCancellableCoroutine { cont ->
        ref.runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                return try {
                    block(currentData)
                } catch (e: Exception) {
                    Transaction.abort()
                }
            }

            override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?
            ) {
                if (error != null) {
                    cont.resumeWithException(error.toException())
                } else if (!committed) {
                    cont.resumeWithException(IllegalStateException("Operation could not be completed. Verify prerequisites."))
                } else {
                    cont.resume(Unit)
                }
            }
        })
    }

    private fun parseRegistration(regKey: String, snap: DataSnapshot): RegistrationRecord? {
        val registrationId = snap.child("registrationId").getValue(String::class.java) ?: return null
        return RegistrationRecord(
            regKey = regKey,
            registrationId = registrationId,
            qrToken = snap.child("qrToken").getValue(String::class.java) ?: "",
            fullName = snap.child("fullName").getValue(String::class.java) ?: "",
            age = snap.child("age").getValue(Int::class.java) ?: 0,
            gender = snap.child("gender").getValue(String::class.java) ?: "prefer_not_to_say",
            mobile = snap.child("mobile").getValue(String::class.java) ?: "",
            email = snap.child("email").getValue(String::class.java),
            place = snap.child("place").getValue(String::class.java) ?: "",
            emergencyContact = snap.child("emergencyContact").getValue(String::class.java),
            hasMedicalConditions = snap.child("hasMedicalConditions").getValue(Boolean::class.java) ?: false,
            medicalConditions = snap.child("medicalConditions").children.mapNotNull { it.getValue(String::class.java) },
            medicalNotes = snap.child("medicalNotes").getValue(String::class.java),
            selectedDepartments = snap.child("selectedDepartments").children.mapNotNull { it.getValue(String::class.java) },
            selectedDepartmentNamesEn = snap.child("selectedDepartmentNamesEn").children.mapNotNull { it.getValue(String::class.java) },
            selectedDepartmentNamesMl = snap.child("selectedDepartmentNamesMl").children.mapNotNull { it.getValue(String::class.java) },
            bloodDonationWillingness = snap.child("bloodDonationWillingness").getValue(String::class.java) ?: "no",
            bloodGroup = snap.child("bloodGroup").getValue(String::class.java) ?: "unknown",
            privacyConsent = snap.child("privacyConsent").getValue(Boolean::class.java) ?: true,
            status = snap.child("status").getValue(String::class.java) ?: "registered",
            language = snap.child("language").getValue(String::class.java) ?: "en",
            campEdition = snap.child("campEdition").getValue(String::class.java) ?: "MEDICAMP-2026",
            createdAt = snap.child("createdAt").getValue(Long::class.java) ?: 0L
        )
    }

    private fun parseAttendance(regKey: String, snap: DataSnapshot): AttendanceRecord {
        val visits = mutableMapOf<String, DoctorVisitRecord>()
        for (v in snap.child("doctorVisits").children) {
            val deptId = v.key ?: continue
            visits[deptId] = DoctorVisitRecord(
                deptId = deptId,
                visited = v.child("visited").getValue(Boolean::class.java) ?: false,
                visitedAt = v.child("visitedAt").getValue(Long::class.java),
                visitedBy = v.child("visitedBy").getValue(String::class.java)
            )
        }
        return AttendanceRecord(
            regKey = regKey,
            registrationId = snap.child("registrationId").getValue(String::class.java) ?: "",
            campCheckedIn = snap.child("campCheckedIn").getValue(Boolean::class.java) ?: false,
            campCheckedInAt = snap.child("campCheckedInAt").getValue(Long::class.java),
            campCheckedInBy = snap.child("campCheckedInBy").getValue(String::class.java),
            bloodTestCompleted = snap.child("bloodTestCompleted").getValue(Boolean::class.java) ?: false,
            bloodTestAt = snap.child("bloodTestAt").getValue(Long::class.java),
            bloodTestBy = snap.child("bloodTestBy").getValue(String::class.java),
            verifiedBloodGroup = snap.child("verifiedBloodGroup").getValue(String::class.java),
            verifiedBloodGroupAt = snap.child("verifiedBloodGroupAt").getValue(Long::class.java),
            verifiedBloodGroupBy = snap.child("verifiedBloodGroupBy").getValue(String::class.java),
            doctorVisits = visits
        )
    }
}
