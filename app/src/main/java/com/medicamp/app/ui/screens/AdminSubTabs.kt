package com.medicamp.app.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.BannerConfig
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.ExtraCampSettings
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.ui.components.StatusPill
import com.medicamp.app.ui.theme.MedicalAmber
import com.medicamp.app.ui.theme.MedicalBlue
import com.medicamp.app.ui.theme.MedicalGreen
import com.medicamp.app.util.PassExportManager

@Composable
fun AdminExportsTab(
    participants: List<ParticipantWithAttendance>,
    settings: CampSettings
) {
    val context = LocalContext.current

    val reportSpecs = listOf(
        Triple("Complete Registrations", "medicamp_all_registrations") {
            buildFullRegistrationRows(participants)
        },
        Triple("Blood Donors List", "medicamp_blood_donors") {
            buildBloodDonorRows(participants)
        },
        Triple("Blood Group Summary", "medicamp_blood_group_report") {
            buildBloodGroupSummaryRows(participants)
        },
        Triple("Department-wise Report", "medicamp_department_report") {
            buildDepartmentRows(participants, settings)
        },
        Triple("Camp Attendance Report", "medicamp_camp_attendance") {
            buildCampAttendanceRows(participants)
        },
        Triple("Doctor Attendance Report", "medicamp_doctor_attendance") {
            buildDoctorAttendanceRows(participants)
        },
        Triple("Blood Test Report", "medicamp_blood_test_report") {
            buildBloodTestRows(participants)
        }
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Local Data Exports (PDF / CSV / Excel)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Generated locally on device without Firebase Storage.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        itemsIndexed(reportSpecs) { _, (title, prefix, builder) ->
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val (headers, rows) = builder()
                                val pdf = PassExportManager.saveReportPdf(context, prefix, title, headers, rows)
                                PassExportManager.shareFile(context, pdf, "application/pdf", "Share $title (PDF)")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val (headers, rows) = builder()
                                val csv = PassExportManager.saveCsvFile(context, prefix, headers, rows, "csv")
                                PassExportManager.shareFile(context, csv, "text/csv", "Share $title (CSV)")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val (headers, rows) = builder()
                                val xls = PassExportManager.saveCsvFile(context, prefix, headers, rows, "xls")
                                PassExportManager.shareFile(context, xls, "application/vnd.ms-excel", "Share $title (Excel)")
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Excel", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

private fun buildFullRegistrationRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Reg ID", "Name", "Age", "Gender", "Mobile", "Place", "Reg BG", "Verified BG", "Donor", "Clinics", "Status")
    val rows = items.map {
        val r = it.registration
        val a = it.attendance
        listOf(
            r.registrationId, r.fullName, r.age.toString(), r.gender, r.mobile, r.place,
            r.bloodGroup, a.verifiedBloodGroup ?: "-", r.bloodDonationWillingness,
            r.selectedDepartmentNamesEn.joinToString("; "),
            if (it.isCampAttended) "Attended" else "Registered"
        )
    }
    return headers to rows
}

private fun buildBloodDonorRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Reg ID", "Name", "Mobile", "Place", "Reg BG", "Verified BG", "Blood Test")
    val rows = items.filter { it.registration.isBloodDonorWilling }.map {
        val r = it.registration
        val a = it.attendance
        listOf(
            r.registrationId, r.fullName, r.mobile, r.place, r.bloodGroup,
            a.verifiedBloodGroup ?: "Pending",
            if (a.bloodTestCompleted) "Done" else "Pending"
        )
    }
    return headers to rows
}

private fun buildBloodGroupSummaryRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Blood Group", "Registered Count", "Verified Count", "Willing Donors")
    val groups = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "unknown")
    val rows = groups.map { bg ->
        val regCount = items.count { it.registration.bloodGroup == bg }
        val verCount = items.count { it.attendance.verifiedBloodGroup == bg }
        val donorCount = items.count { it.registration.isBloodDonorWilling && (it.attendance.verifiedBloodGroup ?: it.registration.bloodGroup) == bg }
        listOf(bg, regCount.toString(), verCount.toString(), donorCount.toString())
    }
    return headers to rows
}

private fun buildDepartmentRows(items: List<ParticipantWithAttendance>, settings: CampSettings): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Dept ID", "Department", "Doctor", "Registered", "Visited")
    val rows = settings.departments.map { dept ->
        val regCount = items.count { it.registration.selectedDepartments.contains(dept.id) }
        val visitCount = items.count { it.attendance.doctorVisits[dept.id]?.visited == true }
        listOf(dept.id, dept.nameEn, dept.doctorEn, regCount.toString(), visitCount.toString())
    }
    return headers to rows
}

private fun buildCampAttendanceRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Reg ID", "Name", "Mobile", "Camp Attended", "Checked In By")
    val rows = items.map {
        listOf(
            it.registration.registrationId,
            it.registration.fullName,
            it.registration.mobile,
            if (it.isCampAttended) "YES" else "NO",
            it.attendance.campCheckedInBy ?: "-"
        )
    }
    return headers to rows
}

private fun buildDoctorAttendanceRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Reg ID", "Name", "Registered Clinics", "Completed Visits")
    val rows = items.map {
        listOf(
            it.registration.registrationId,
            it.registration.fullName,
            it.registration.selectedDepartmentNamesEn.joinToString("; "),
            "${it.attendance.completedDoctorVisitCount}/${it.registration.selectedDepartments.size.coerceAtMost(2)}"
        )
    }
    return headers to rows
}

private fun buildBloodTestRows(items: List<ParticipantWithAttendance>): Pair<List<String>, List<List<String>>> {
    val headers = listOf("Reg ID", "Name", "Blood Test Done", "Reg BG", "Verified BG")
    val rows = items.map {
        listOf(
            it.registration.registrationId,
            it.registration.fullName,
            if (it.attendance.bloodTestCompleted) "YES" else "NO",
            it.registration.bloodGroup,
            it.attendance.verifiedBloodGroup ?: "-"
        )
    }
    return headers to rows
}

@Composable
fun AdminSettingsTab(
    settings: CampSettings,
    isBusy: Boolean,
    onSaveBanner: (BannerConfig) -> Unit,
    onSaveDepartments: (List<DepartmentConfig>) -> Unit,
    onSaveExtra: (ExtraCampSettings) -> Unit
) {
    var banner by remember(settings.banner) { mutableStateOf(settings.banner) }
    var extra by remember(settings.extra) { mutableStateOf(settings.extra) }
    val depts = remember(settings.departments) {
        mutableStateListOf<DepartmentConfig>().apply { addAll(settings.departments) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Camp Settings (Synced with Website)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Camp Banner & Details", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = banner.titleEn, onValueChange = { banner = banner.copy(titleEn = it) }, label = { Text("Camp Name (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = banner.titleMl, onValueChange = { banner = banner.copy(titleMl = it) }, label = { Text("Camp Name (ML)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = banner.dateEn, onValueChange = { banner = banner.copy(dateEn = it) }, label = { Text("Camp Date (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = banner.venueEn, onValueChange = { banner = banner.copy(venueEn = it) }, label = { Text("Location / Venue (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = banner.imageUrl, onValueChange = { banner = banner.copy(imageUrl = it) }, label = { Text("Banner Image URL") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Show Hero Banner on Website")
                    Switch(checked = banner.visible, onCheckedChange = { banner = banner.copy(visible = it) })
                }
                Button(onClick = { onSaveBanner(banner) }, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Banner Settings")
                }
            }
        }

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Instructions, Contacts & Registration", fontWeight = FontWeight.Bold)
                OutlinedTextField(value = extra.instructionsEn, onValueChange = { extra = extra.copy(instructionsEn = it) }, label = { Text("Camp Instructions (EN)") }, supportingText = { Text("WhatsApp style: *bold* _italic_ ~strike~") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = extra.instructionsMl, onValueChange = { extra = extra.copy(instructionsMl = it) }, label = { Text("Camp Instructions (ML)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = extra.teamContacts, onValueChange = { extra = extra.copy(teamContacts = it) }, label = { Text("Team Contact Numbers") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Registration Open")
                    Switch(checked = extra.registrationOpen, onCheckedChange = { extra = extra.copy(registrationOpen = it) })
                }
                Button(onClick = { onSaveExtra(extra) }, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("Save Instructions & Contacts")
                }
            }
        }

        Card(shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("10 Doctor Departments", fontWeight = FontWeight.Bold)
                depts.forEachIndexed { idx, dept ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${dept.order}. ${dept.id} (${dept.roomLabel})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = dept.nameEn,
                            onValueChange = { depts[idx] = dept.copy(nameEn = it) },
                            label = { Text("Department Name (EN)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dept.doctorEn,
                            onValueChange = { depts[idx] = dept.copy(doctorEn = it) },
                            label = { Text("Doctor Name (EN)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Active", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = dept.active, onCheckedChange = { depts[idx] = dept.copy(active = it) })
                        }
                        HorizontalDivider()
                    }
                }
                Button(onClick = { onSaveDepartments(depts.toList()) }, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("Save 10 Departments")
                }
            }
        }
    }
}

@Composable
fun AdminStaffTab(
    staffList: List<StaffUser>,
    currentAdminUid: String,
    isBusy: Boolean,
    onCreateStaff: (String, String, String, StaffRole) -> Unit,
    onToggleStaff: (StaffUser) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Staff Accounts (${staffList.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Button(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add Staff")
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(staffList, key = { _, item -> item.uid }) { _, member ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.name.ifBlank { member.email }, fontWeight = FontWeight.Bold)
                            Text(member.email, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(member.role.wireValue.uppercase(), MedicalBlue)
                                StatusPill(
                                    if (member.active) "ACTIVE" else "DISABLED",
                                    if (member.active) MedicalGreen else MedicalAmber
                                )
                            }
                        }
                        if (member.uid != currentAdminUid) {
                            Switch(
                                checked = member.active,
                                onCheckedChange = { onToggleStaff(member) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(StaffRole.VOLUNTEER) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Provision Staff Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Initial Password (min 6 chars)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = role == StaffRole.VOLUNTEER,
                            onClick = { role = StaffRole.VOLUNTEER },
                            label = { Text("Volunteer") }
                        )
                        FilterChip(
                            selected = role == StaffRole.ADMIN,
                            onClick = { role = StaffRole.ADMIN },
                            label = { Text("Admin") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateStaff(name, email, password, role)
                        showCreateDialog = false
                    },
                    enabled = !isBusy && name.isNotBlank() && email.isNotBlank() && password.length >= 6
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
