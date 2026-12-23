package com.medicamp.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicamp.app.data.model.AuditLogEntry
import com.medicamp.app.data.model.BannerConfig
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DashboardStats
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.ExtraCampSettings
import com.medicamp.app.data.model.MessageLogEntry
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.repository.AuthRepository
import com.medicamp.app.data.repository.MedicampRepository
import com.medicamp.app.util.QrPayloadParser
import com.medicamp.app.util.StatsCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SortOrder { NEWEST, OLDEST, NAME_ASC, ID_ASC }
enum class AttendanceFilter { ALL, ATTENDED, PENDING }
enum class AgeFilter { ALL, UNDER_18, ADULT_18_59, SENIOR_60_PLUS }

data class RegistrationFilterState(
    val query: String = "",
    val bloodGroup: String = "ALL",
    val departmentId: String = "ALL",
    val attendance: AttendanceFilter = AttendanceFilter.ALL,
    val ageFilter: AgeFilter = AgeFilter.ALL,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val pageLimit: Int = 30
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MedicampViewModel @Inject constructor(
    private val repository: MedicampRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _retryTrigger = MutableStateFlow(0)
    private val authSession = combine(
        authRepository.observeAuthStaff(),
        _retryTrigger
    ) { staff, _ -> staff }

    val databaseError: StateFlow<String?> = repository.databaseError
    val isLoadingRegistrations: StateFlow<Boolean> = repository.isLoadingRegistrations

    val participants: StateFlow<List<ParticipantWithAttendance>> = authSession
        .flatMapLatest { staff ->
            if (staff == null) {
                repository.clearDatabaseError()
                flowOf(emptyList())
            } else {
                combine(
                    repository.observeRegistrations(),
                    repository.observeAttendance()
                ) { regs, attMap ->
                    regs.map { reg ->
                        val att = attMap[reg.regKey] ?: com.medicamp.app.data.model.AttendanceRecord(
                            regKey = reg.regKey,
                            registrationId = reg.registrationId,
                            campCheckedIn = reg.status == "checked_in" || reg.status == "completed"
                        )
                        ParticipantWithAttendance(reg, att)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<DashboardStats> = participants
        .map { StatsCalculator.calculate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val campSettings: StateFlow<CampSettings> = repository.observeCampSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CampSettings())

    val staffList: StateFlow<List<StaffUser>> = authSession
        .flatMapLatest { staff ->
            if (staff?.role == StaffRole.ADMIN) {
                repository.observeStaffList()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntry>> = authSession
        .flatMapLatest { staff ->
            if (staff?.role == StaffRole.ADMIN) {
                repository.observeAuditLogs()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun retrySync() {
        repository.clearDatabaseError()
        _retryTrigger.value += 1
    }

    private val _filterState = MutableStateFlow(RegistrationFilterState())
    val filterState: StateFlow<RegistrationFilterState> = _filterState.asStateFlow()

    val filteredParticipants: StateFlow<List<ParticipantWithAttendance>> = combine(
        participants,
        _filterState
    ) { list, filter ->
        val q = filter.query.trim().lowercase()
        val filtered = list.filter { item ->
            val reg = item.registration
            val matchesQuery = q.isEmpty() ||
                reg.fullName.lowercase().contains(q) ||
                reg.registrationId.lowercase().contains(q) ||
                reg.mobile.contains(q) ||
                reg.place.lowercase().contains(q)

            val effectiveBg = item.attendance.verifiedBloodGroup ?: reg.bloodGroup
            val matchesBg = filter.bloodGroup == "ALL" ||
                reg.bloodGroup.equals(filter.bloodGroup, true) ||
                effectiveBg.equals(filter.bloodGroup, true)

            val matchesDept = filter.departmentId == "ALL" ||
                reg.selectedDepartments.contains(filter.departmentId)

            val matchesAtt = when (filter.attendance) {
                AttendanceFilter.ALL -> true
                AttendanceFilter.ATTENDED -> item.isCampAttended
                AttendanceFilter.PENDING -> !item.isCampAttended
            }

            val matchesAge = when (filter.ageFilter) {
                AgeFilter.ALL -> true
                AgeFilter.UNDER_18 -> reg.age < 18
                AgeFilter.ADULT_18_59 -> reg.age in 18..59
                AgeFilter.SENIOR_60_PLUS -> reg.age >= 60
            }

            matchesQuery && matchesBg && matchesDept && matchesAtt && matchesAge
        }

        val sorted = when (filter.sortOrder) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.registration.createdAt }
            SortOrder.OLDEST -> filtered.sortedBy { it.registration.createdAt }
            SortOrder.NAME_ASC -> filtered.sortedBy { it.registration.fullName.lowercase() }
            SortOrder.ID_ASC -> filtered.sortedBy { it.registration.registrationId }
        }
        sorted.take(filter.pageLimit)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _recentScans = MutableStateFlow<List<ParticipantWithAttendance>>(emptyList())
    val recentScans: StateFlow<List<ParticipantWithAttendance>> = _recentScans.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun updateFilter(transform: (RegistrationFilterState) -> RegistrationFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun loadMore() {
        updateFilter { it.copy(pageLimit = it.pageLimit + 30) }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun findParticipantByQrOrId(rawInput: String): ParticipantWithAttendance? {
        val parsed = QrPayloadParser.parse(rawInput)
        val list = participants.value
        val match = list.firstOrNull { item ->
            val reg = item.registration
            (parsed.regKey != null && reg.regKey == parsed.regKey) ||
            (!parsed.qrToken.isNullOrBlank() && reg.qrToken.equals(parsed.qrToken, ignoreCase = true)) ||
                (!parsed.registrationId.isNullOrBlank() && reg.registrationId.equals(parsed.registrationId, ignoreCase = true)) ||
                reg.qrToken.equals(rawInput.trim(), ignoreCase = true) ||
                reg.registrationId.equals(rawInput.trim(), ignoreCase = true) ||
                reg.registrationId.equals("PH-" + rawInput.trim(), ignoreCase = true)
        }
        if (match != null) {
            _recentScans.value = (listOf(match) + _recentScans.value.filterNot {
                it.registration.regKey == match.registration.regKey
            }).take(15)
        }
        return match
    }

    fun markCampAttendance(participant: ParticipantWithAttendance, staff: StaffUser) {
        viewModelScope.launch {
            _isBusy.value = true
            val reg = participant.registration
            repository.markCampAttendance(
                regKey = reg.regKey,
                registrationId = reg.registrationId,
                qrToken = reg.qrToken,
                staffUid = staff.uid,
                staffEmail = staff.email
            ).onSuccess {
                _actionMessage.value = "Camp attendance confirmed for ${reg.registrationId}"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to mark attendance"
            }
            _isBusy.value = false
        }
    }

    fun markBloodTestAttendance(participant: ParticipantWithAttendance, staff: StaffUser) {
        viewModelScope.launch {
            _isBusy.value = true
            val reg = participant.registration
            repository.markBloodTestAttendance(
                regKey = reg.regKey,
                registrationId = reg.registrationId,
                staffUid = staff.uid,
                staffEmail = staff.email
            ).onSuccess {
                _actionMessage.value = "Blood test attendance recorded for ${reg.registrationId}"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to mark blood test"
            }
            _isBusy.value = false
        }
    }

    fun updateVerifiedBloodGroup(
        participant: ParticipantWithAttendance,
        bloodGroup: String,
        staff: StaffUser,
        reason: String = "Verified after blood test"
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val reg = participant.registration
            repository.updateVerifiedBloodGroup(
                regKey = reg.regKey,
                registrationId = reg.registrationId,
                bloodGroup = bloodGroup,
                staffUid = staff.uid,
                staffEmail = staff.email,
                reason = reason
            ).onSuccess {
                _actionMessage.value = "Verified blood group updated to $bloodGroup"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to update blood group"
            }
            _isBusy.value = false
        }
    }

    fun markDoctorVisit(
        participant: ParticipantWithAttendance,
        deptId: String,
        staff: StaffUser
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val reg = participant.registration
            repository.markDoctorVisit(
                regKey = reg.regKey,
                registrationId = reg.registrationId,
                deptId = deptId,
                selectedDepartments = reg.selectedDepartments,
                staffUid = staff.uid,
                staffEmail = staff.email
            ).onSuccess {
                _actionMessage.value = "Doctor visit recorded for $deptId"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to mark doctor visit"
            }
            _isBusy.value = false
        }
    }

    fun adminCorrectAttendance(
        participant: ParticipantWithAttendance,
        campCheckedIn: Boolean,
        bloodTestCompleted: Boolean,
        verifiedBloodGroup: String?,
        doctorVisits: Map<String, Boolean>,
        reason: String,
        admin: StaffUser
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val reg = participant.registration
            val att = participant.attendance
            val prev = "camp=${att.campCheckedIn},blood=${att.bloodTestCompleted},bg=${att.verifiedBloodGroup ?: "none"}"
            val next = "camp=$campCheckedIn,blood=$bloodTestCompleted,bg=${verifiedBloodGroup ?: "none"}"
            repository.adminCorrectAttendance(
                regKey = reg.regKey,
                registrationId = reg.registrationId,
                qrToken = reg.qrToken,
                campCheckedIn = campCheckedIn,
                bloodTestCompleted = bloodTestCompleted,
                verifiedBloodGroup = verifiedBloodGroup,
                doctorVisits = doctorVisits,
                previousSummary = prev,
                newSummary = next,
                reason = reason,
                adminUid = admin.uid,
                adminEmail = admin.email
            ).onSuccess {
                _actionMessage.value = "Correction saved & logged to audit trail"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Correction failed"
            }
            _isBusy.value = false
        }
    }

    fun saveBanner(banner: BannerConfig) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveBannerConfig(banner)
                .onSuccess { _actionMessage.value = "Camp banner settings saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save banner" }
            _isBusy.value = false
        }
    }

    fun saveDepartments(departments: List<DepartmentConfig>) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveDepartmentsConfig(departments)
                .onSuccess { _actionMessage.value = "Departments updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save departments" }
            _isBusy.value = false
        }
    }

    fun saveExtraSettings(extra: ExtraCampSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveExtraSettings(extra)
                .onSuccess { _actionMessage.value = "Camp instructions & contacts saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save settings" }
            _isBusy.value = false
        }
    }

    fun createStaff(name: String, email: String, password: String, role: StaffRole, adminUid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            authRepository.createStaffAccount(name, email, password, role, adminUid)
                .onSuccess { _actionMessage.value = "Staff account created for ${it.email}" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to create staff" }
            _isBusy.value = false
        }
    }

    fun updateStaffStatus(uid: String, active: Boolean, role: StaffRole) {
        viewModelScope.launch {
            repository.updateStaffStatus(uid, active, role)
                .onSuccess { _actionMessage.value = "Staff account updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun logMessage(entry: MessageLogEntry) {
        viewModelScope.launch {
            repository.logMessage(entry)
        }
    }

    fun submitWalkInRegistration(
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
        onSuccess: (com.medicamp.app.data.model.RegistrationRecord) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitWalkInRegistration(
                fullName = fullName,
                age = age,
                gender = gender,
                mobile = mobile,
                place = place,
                email = email,
                emergencyContact = emergencyContact,
                bloodGroup = bloodGroup,
                bloodDonationWillingness = bloodDonationWillingness,
                hasMedicalConditions = hasMedicalConditions,
                medicalConditions = medicalConditions,
                medicalNotes = medicalNotes,
                selectedDepartments = selectedDepartments,
                languageCode = languageCode
            ).onSuccess { created ->
                _actionMessage.value = "Registered ${created.registrationId}"
                onSuccess(created)
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Registration failed"
            }
            _isBusy.value = false
        }
    }
}
