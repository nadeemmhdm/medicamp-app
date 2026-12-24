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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class MedicampRepository @Inject constructor(
    private val database: FirebaseDatabase?
) {

    private val _databaseError = MutableStateFlow<String?>(null)
    val databaseError: StateFlow<String?> = _databaseError.asStateFlow()

    private val _isLoadingRegistrations = MutableStateFlow(true)
    val isLoadingRegistrations: StateFlow<Boolean> = _isLoadingRegistrations.asStateFlow()

    fun clearDatabaseError() {
        _databaseError.value = null
    }

    fun observeRegistrations(): Flow<List<RegistrationRecord>> = callbackFlow {
        if (database == null) {
            _isLoadingRegistrations.value = false
            _databaseError.value = "Firebase Realtime Database is not configured."
            trySend(emptyList())
            awaitClose { }
            return@callbackFlow
        }
        _isLoadingRegistrations.value = true
        val ref = database.getReference("registrations")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                _databaseError.value = null
                _isLoadingRegistrations.value = false
                val list = snapshot.children.mapNotNull { child ->
                    try {
                        parseRegistration(child.key.orEmpty(), child)
                    } catch (_: Exception) {
                        null
                    }
                }.sortedByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                _isLoadingRegistrations.value = false
                _databaseError.value = "Database error (${error.code}): ${error.message}"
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
                        ?: snapshot.child("confirmationMessage").child("instructionsEn").getValue(String::class.java)
                        ?: ExtraCampSettings().instructionsEn,
                    instructionsMl = extraSnap.child("instructionsMl").getValue(String::class.java)
                        ?: snapshot.child("confirmationMessage").child("instructionsMl").getValue(String::class.java)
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

    suspend fun submitWalkInRegistration(
        fullName: String,
        age: Int,
        gender: String,
        mobile: String,
        place: String,
        email: String?,
        emergencyContact: String?,
        bloodGroup: String,
        bloodDonationWillingness: String,
        hasMedicalConditions: Boolean,
        medicalConditions: List<String>,
        medicalNotes: String?,
        selectedDepartments: List<DepartmentConfig>,
        languageCode: String,
        campEdition: String = "MEDCAMP-2026"
    ): Result<RegistrationRecord> = runCatching {
        val db = database ?: error("Firebase not configured")
        val normalizedMobile = mobile.filter { it.isDigit() }.let {
            when {
                it.length == 12 && it.startsWith("91") -> it.drop(2)
                it.length == 11 && it.startsWith("0") -> it.drop(1)
                else -> it
            }
        }
        require(Regex("^[6-9][0-9]{9}$").matches(normalizedMobile)) {
            "Enter a valid 10-digit Indian mobile number starting with 6–9."
        }
        require(fullName.trim().length >= 2) { "Full name must be at least 2 characters." }
        require(age in 1..120) { "Age must be between 1 and 120." }
        require(place.trim().length >= 2) { "Place / Ward must be at least 2 characters." }
        require(selectedDepartments.size in 1..2) { "Select 1 or 2 active departments." }

        val dedupeInput = "${campEdition.trim().uppercase()}|$normalizedMobile|${
            fullName.trim().lowercase().replace(Regex("\\s+"), " ")
        }"
        val digest = MessageDigest.getInstance("SHA-256").digest(dedupeInput.toByteArray(Charsets.UTF_8))
        val dedupeKey = digest.joinToString("") { "%02x".format(it) }

        var seq = (System.currentTimeMillis() % 90000L + 10000L).toInt()
        try {
            val counterRef = db.getReference("counters/registrationSeq")
            runRtdbTransaction(counterRef) { current ->
                val cur = (current.value as? Number)?.toInt() ?: 0
                val next = if (cur > 0) cur + 1 else 1
                current.value = next
                seq = next
                Transaction.success(current)
            }
        } catch (_: Exception) {
            // Fallback sequence already computed
        }

        val year = Calendar.getInstance().get(Calendar.YEAR)
        val registrationId = "PH-$year-${seq.toString().padStart(5, '0')}"

        val randomBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val qrToken = "MCQR-" + randomBytes.joinToString("") { "%02X".format(it) }

        val regRef = db.getReference("registrations").push()
        val regKey = regRef.key ?: error("Could not allocate registration key")
        val now = System.currentTimeMillis()

        val deptIds = selectedDepartments.map { it.id }
        val deptEn = selectedDepartments.map { it.nameEn }
        val deptMl = selectedDepartments.map { it.nameMl }

        val regPayload = mutableMapOf<String, Any?>(
            "registrationId" to registrationId,
            "qrToken" to qrToken,
            "fullName" to fullName.trim(),
            "age" to age,
            "gender" to gender,
            "mobile" to normalizedMobile,
            "place" to place.trim(),
            "hasMedicalConditions" to hasMedicalConditions,
            "medicalConditions" to if (hasMedicalConditions) medicalConditions else emptyList<String>(),
            "selectedDepartments" to deptIds,
            "selectedDepartmentNamesEn" to deptEn,
            "selectedDepartmentNamesMl" to deptMl,
            "bloodDonationWillingness" to bloodDonationWillingness,
            "bloodGroup" to bloodGroup,
            "privacyConsent" to true,
            "status" to "registered",
            "language" to languageCode,
            "campEdition" to campEdition,
            "createdAt" to now
        )
        if (!email.isNullOrBlank()) regPayload["email"] = email.trim()
        if (!emergencyContact.isNullOrBlank()) regPayload["emergencyContact"] = emergencyContact.trim()
        if (hasMedicalConditions && !medicalNotes.isNullOrBlank()) regPayload["medicalNotes"] = medicalNotes.trim()

        val updates = mapOf<String, Any?>(
            "registrations/$regKey" to regPayload,
            "registrationLocks/$dedupeKey" to mapOf(
                "registrationId" to registrationId,
                "createdAt" to now
            ),
            "qrIndex/$qrToken" to mapOf(
                "registrationId" to registrationId,
                "regKey" to regKey,
                "status" to "registered",
                "createdAt" to now
            )
        )
        try {
            db.reference.updateChildren(updates).await()
        } catch (e: Exception) {
            if (e.message?.contains("permission", ignoreCase = true) != true) throw e
            error("Not saved. This name and mobile may already be registered, or the database rules need updating.")
        }

        RegistrationRecord(
            regKey = regKey,
            registrationId = registrationId,
            qrToken = qrToken,
            fullName = fullName.trim(),
            age = age,
            gender = gender,
            mobile = normalizedMobile,
            email = email?.trim()?.ifBlank { null },
            place = place.trim(),
            emergencyContact = emergencyContact?.trim()?.ifBlank { null },
            hasMedicalConditions = hasMedicalConditions,
            medicalConditions = if (hasMedicalConditions) medicalConditions else emptyList(),
            medicalNotes = if (hasMedicalConditions) medicalNotes?.trim()?.ifBlank { null } else null,
            selectedDepartments = deptIds,
            selectedDepartmentNamesEn = deptEn,
            selectedDepartmentNamesMl = deptMl,
            bloodDonationWillingness = bloodDonationWillingness,
            bloodGroup = bloodGroup,
            privacyConsent = true,
            status = "registered",
            language = languageCode,
            campEdition = campEdition,
            createdAt = now
        )
    }

    private fun DataSnapshot.safeString(fallback: String = ""): String =
        (value as? String) ?: value?.toString() ?: fallback

    private fun DataSnapshot.safeInt(fallback: Int = 0): Int = when (val v = value) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull() ?: fallback
        else -> fallback
    }

    private fun DataSnapshot.safeLong(fallback: Long = 0L): Long = when (val v = value) {
        is Number -> v.toLong()
        is String -> v.toLongOrNull() ?: fallback
        else -> fallback
    }

    private fun DataSnapshot.safeBoolean(fallback: Boolean = false): Boolean = when (val v = value) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> fallback
    }

    private fun DataSnapshot.safeStringList(): List<String> =
        children.mapNotNull { it.value?.toString() }

    private fun parseRegistration(regKey: String, snap: DataSnapshot): RegistrationRecord? {
        val registrationId = snap.child("registrationId").value?.toString() ?: return null
        return RegistrationRecord(
            regKey = regKey,
            registrationId = registrationId,
            qrToken = snap.child("qrToken").safeString(),
            fullName = snap.child("fullName").safeString(),
            age = snap.child("age").safeInt(),
            gender = snap.child("gender").safeString("prefer_not_to_say"),
            mobile = snap.child("mobile").safeString(),
            email = snap.child("email").value?.toString(),
            place = snap.child("place").safeString(),
            emergencyContact = snap.child("emergencyContact").value?.toString(),
            hasMedicalConditions = snap.child("hasMedicalConditions").safeBoolean(false),
            medicalConditions = snap.child("medicalConditions").safeStringList(),
            medicalNotes = snap.child("medicalNotes").value?.toString(),
            selectedDepartments = snap.child("selectedDepartments").safeStringList(),
            selectedDepartmentNamesEn = snap.child("selectedDepartmentNamesEn").safeStringList(),
            selectedDepartmentNamesMl = snap.child("selectedDepartmentNamesMl").safeStringList(),
            bloodDonationWillingness = snap.child("bloodDonationWillingness").safeString("no"),
            bloodGroup = snap.child("bloodGroup").safeString("unknown"),
            privacyConsent = snap.child("privacyConsent").safeBoolean(true),
            status = snap.child("status").safeString("registered"),
            language = snap.child("language").safeString("en"),
            campEdition = snap.child("campEdition").safeString("MEDCAMP-2026"),
            createdAt = snap.child("createdAt").safeLong(0L)
        )
    }

    private fun parseAttendance(regKey: String, snap: DataSnapshot): AttendanceRecord {
        val visits = mutableMapOf<String, DoctorVisitRecord>()
        for (v in snap.child("doctorVisits").children) {
            val deptId = v.key ?: continue
            visits[deptId] = DoctorVisitRecord(
                deptId = deptId,
                visited = v.child("visited").safeBoolean(false),
                visitedAt = v.child("visitedAt").value?.let { (it as? Number)?.toLong() },
                visitedBy = v.child("visitedBy").value?.toString()
            )
        }
        return AttendanceRecord(
            regKey = regKey,
            registrationId = snap.child("registrationId").safeString(),
            campCheckedIn = snap.child("campCheckedIn").safeBoolean(false),
            campCheckedInAt = snap.child("campCheckedInAt").value?.let { (it as? Number)?.toLong() },
            campCheckedInBy = snap.child("campCheckedInBy").value?.toString(),
            bloodTestCompleted = snap.child("bloodTestCompleted").safeBoolean(false),
            bloodTestAt = snap.child("bloodTestAt").value?.let { (it as? Number)?.toLong() },
            bloodTestBy = snap.child("bloodTestBy").value?.toString(),
            verifiedBloodGroup = snap.child("verifiedBloodGroup").value?.toString(),
            verifiedBloodGroupAt = snap.child("verifiedBloodGroupAt").value?.let { (it as? Number)?.toLong() },
            verifiedBloodGroupBy = snap.child("verifiedBloodGroupBy").value?.toString(),
            doctorVisits = visits
        )
    }
}
