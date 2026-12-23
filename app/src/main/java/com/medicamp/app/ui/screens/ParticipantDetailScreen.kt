package com.medicamp.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.AuditLogEntry
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.MessageLogEntry
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.model.VALID_BLOOD_GROUPS
import com.medicamp.app.ui.components.AnimatedGoBackButton
import com.medicamp.app.ui.components.StatusPill
import com.medicamp.app.ui.components.SwipeToConfirmSlider
import com.medicamp.app.ui.components.UiverseShareButton
import com.medicamp.app.ui.i18n.LocalAppStrings
import com.medicamp.app.ui.theme.MedicalAmber
import com.medicamp.app.ui.theme.MedicalBlue
import com.medicamp.app.ui.theme.MedicalGreen
import com.medicamp.app.ui.theme.MedicalTeal
import com.medicamp.app.util.PassExportManager
import com.medicamp.app.util.QrBitmapGenerator
import com.medicamp.app.util.QrPayloadParser
import com.medicamp.app.util.WhatsAppHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParticipantDetailScreen(
    participant: ParticipantWithAttendance,
    staff: StaffUser,
    settings: CampSettings,
    language: AppLanguage,
    auditLogs: List<AuditLogEntry>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onMarkCampAttendance: () -> Unit,
    onMarkBloodTestAttendance: () -> Unit,
    onUpdateVerifiedBloodGroup: (String) -> Unit,
    onMarkDoctorVisit: (String) -> Unit,
    onAdminCorrection: (Boolean, Boolean, String?, Map<String, Boolean>, String) -> Unit,
    onLogMessage: (MessageLogEntry) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val reg = participant.registration
    val att = participant.attendance
    val isAdmin = staff.role == StaffRole.ADMIN
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val qrBitmap = remember(reg.registrationId, reg.qrToken) {
        val payload = QrPayloadParser.buildWebsiteCompatibleQrPayload(
            reg.registrationId,
            reg.qrToken,
            reg.fullName,
            reg.selectedDepartments
        )
        QrBitmapGenerator.generate(payload, 360)
    }

    var showBloodGroupPicker by remember { mutableStateOf(false) }
    var showCorrectionDialog by remember { mutableStateOf(false) }
    var showWhatsAppPreview by remember { mutableStateOf(false) }
    var showAttendanceConfirmDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(reg.registrationId, fontFamily = FontFamily.Monospace) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin || staff.canCorrectAttendance) {
                        IconButton(onClick = { showCorrectionDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = strings.correctionTitle)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Animated Go Back Button
            AnimatedGoBackButton(onClick = onBack)

            // Identity + QR Header Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = reg.fullName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${reg.age} yrs · ${reg.gender} · ${reg.place}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Mobile: ${reg.mobile}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        StatusPill(
                            text = if (participant.isCampAttended) "ATTENDED" else "REGISTERED",
                            color = if (participant.isCampAttended) MedicalGreen else MedicalAmber
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "QR Code",
                        modifier = Modifier.size(170.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = reg.registrationId,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Registration ID", reg.registrationId))
                            Toast.makeText(context, strings.idCopied, Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = strings.copyId, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "Registered: ${dateFmt.format(Date(reg.createdAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Admin Pass & WhatsApp Actions
            if (isAdmin) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Registration Pass & Sharing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = {
                                val pdf = PassExportManager.saveIdCardPdf(context, participant, settings, language)
                                Toast.makeText(context, "Saved PDF: ${pdf.name}", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.generatePdf)
                            }
                            OutlinedButton(onClick = {
                                val png = PassExportManager.saveIdCardPng(context, participant, settings, language)
                                Toast.makeText(context, "Saved PNG: ${png.name}", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.generatePng)
                            }
                            UiverseShareButton(
                                label = strings.sharePass,
                                onClick = {
                                    val pdf = PassExportManager.saveIdCardPdf(context, participant, settings, language)
                                    PassExportManager.shareFile(context, pdf, "application/pdf", "Share MEDCAMP Pass")
                                }
                            )
                            OutlinedButton(onClick = {
                                val pdf = PassExportManager.saveIdCardPdf(context, participant, settings, language)
                                PassExportManager.printPdf(context, pdf, "MEDCAMP-${reg.registrationId}")
                            }) {
                                Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.printPass)
                            }
                            Button(
                                onClick = { showWhatsAppPreview = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MedicalTeal)
                            ) {
                                Text(strings.whatsappShare)
                            }
                        }
                    }
                }
            }

            // Medical & Blood Summary
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Medical & Blood Information", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    HorizontalDivider()
                    DetailRow("Registration Blood Group", reg.bloodGroup)
                    DetailRow("Verified Blood Group", att.verifiedBloodGroup ?: "Not tested / Pending")
                    DetailRow("Blood Donation Willingness", reg.bloodDonationWillingness.uppercase())
                    DetailRow(
                        "Medical Conditions",
                        if (!reg.hasMedicalConditions) "None reported"
                        else reg.medicalConditions.joinToString(", ").ifBlank { "Reported" }
                    )
                    DetailRow("On Medication / Notes", reg.medicalNotes?.ifBlank { "None" } ?: if (reg.isOnMedication) "Yes (see conditions)" else "None")
                    if (!reg.emergencyContact.isNullOrBlank()) {
                        DetailRow("Emergency Contact", reg.emergencyContact)
                    }
                }
            }

            // STEP 1: Camp Attendance
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Camp Attendance", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (participant.isCampAttended) {
                        Surface(
                            color = MedicalGreen.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MedicalGreen)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(strings.alreadyAttended, fontWeight = FontWeight.Bold, color = MedicalGreen)
                                    att.campCheckedInAt?.let {
                                        Text(dateFmt.format(Date(it)), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    } else {
                        SwipeToConfirmSlider(
                            label = "Swipe to Confirm Attendance →",
                            enabled = !isBusy,
                            onSwipedToEnd = { showAttendanceConfirmDialog = true }
                        )
                    }
                }
            }

            // STEP 2: Blood Test & Verified Blood Group
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bloodtype, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(6.dp))
                        Text("2. Blood Test & Verified Blood Group", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }

                    if (!participant.isCampAttended) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MedicalAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.campAttendanceRequiredFirst, style = MaterialTheme.typography.bodySmall, color = MedicalAmber)
                        }
                    }

                    if (att.bloodTestCompleted) {
                        StatusPill("Blood Test Completed", MedicalGreen)
                        att.bloodTestAt?.let {
                            Text("Tested: ${dateFmt.format(Date(it))}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = { showBloodGroupPicker = true },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (att.verifiedBloodGroup != null) {
                                    "Verified: ${att.verifiedBloodGroup} (Tap to update)"
                                } else {
                                    strings.updateVerifiedBloodGroup
                                }
                            )
                        }
                    } else {
                        Button(
                            onClick = onMarkBloodTestAttendance,
                            enabled = participant.isCampAttended && !isBusy,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.markBloodTestAttendance, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // STEP 3: Doctor Visits (Max 2 Registered Departments ONLY)
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null, tint = MedicalBlue)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "3. Registered Doctor Visits (${att.completedDoctorVisitCount}/2)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    reg.selectedDepartments.take(2).forEachIndexed { idx, deptId ->
                        val deptName = if (language == AppLanguage.ML) {
                            reg.selectedDepartmentNamesMl.getOrNull(idx) ?: deptId
                        } else {
                            reg.selectedDepartmentNamesEn.getOrNull(idx) ?: deptId
                        }
                        val visit = att.doctorVisits[deptId]
                        val visited = visit?.visited == true

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(deptName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (visited) {
                                            "Visited · ${visit?.visitedAt?.let { dateFmt.format(Date(it)) } ?: ""}"
                                        } else {
                                            "Pending consultation"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (visited) MedicalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (visited) {
                                    StatusPill("DONE", MedicalGreen)
                                } else {
                                    Button(
                                        onClick = { onMarkDoctorVisit(deptId) },
                                        enabled = participant.isCampAttended && !isBusy && att.completedDoctorVisitCount < 2
                                    ) {
                                        Text(strings.markDoctorVisit)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Audit History (Admin)
            if (isAdmin && auditLogs.isNotEmpty()) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.auditHistory, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        auditLogs.take(15).forEach { log ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${log.action}: ${log.previousValue} → ${log.newValue}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text("By ${log.changedByEmail.ifBlank { log.changedByUid }} · ${dateFmt.format(Date(log.timestamp))}", style = MaterialTheme.typography.labelSmall)
                                    if (log.reason.isNotBlank()) {
                                        Text("Reason: ${log.reason}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Camp Attendance Confirmation Modal
    if (showAttendanceConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showAttendanceConfirmDialog = false },
            title = { Text("Confirm Camp Attendance") },
            text = {
                Text("Mark ${reg.fullName} (${reg.registrationId}) as checked in to the medical camp?")
            },
            confirmButton = {
                Button(onClick = {
                    onMarkCampAttendance()
                    showAttendanceConfirmDialog = false
                }) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAttendanceConfirmDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Verified Blood Group Picker Dialog
    if (showBloodGroupPicker) {
        var selectedBg by remember { mutableStateOf(att.verifiedBloodGroup ?: "O+") }
        AlertDialog(
            onDismissRequest = { showBloodGroupPicker = false },
            title = { Text(strings.updateVerifiedBloodGroup) },
            text = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VALID_BLOOD_GROUPS.forEach { bg ->
                        FilterChip(
                            selected = selectedBg == bg,
                            onClick = { selectedBg = bg },
                            label = { Text(bg, fontWeight = FontWeight.Bold) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateVerifiedBloodGroup(selectedBg)
                    showBloodGroupPicker = false
                }) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBloodGroupPicker = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Admin Controlled Correction Dialog
    if (showCorrectionDialog) {
        var campCheckedIn by remember { mutableStateOf(participant.isCampAttended) }
        var bloodDone by remember { mutableStateOf(att.bloodTestCompleted) }
        var verifiedBg by remember { mutableStateOf(att.verifiedBloodGroup ?: "") }
        val visitStates = remember {
            mutableStateMapOf<String, Boolean>().apply {
                reg.selectedDepartments.forEach { dept ->
                    this[dept] = att.doctorVisits[dept]?.visited == true
                }
            }
        }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCorrectionDialog = false },
            title = { Text(strings.correctionTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = campCheckedIn, onCheckedChange = { campCheckedIn = it })
                        Text("Camp Attended")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = bloodDone, onCheckedChange = { bloodDone = it })
                        Text("Blood Test Completed")
                    }
                    OutlinedTextField(
                        value = verifiedBg,
                        onValueChange = { verifiedBg = it.uppercase() },
                        label = { Text("Verified Blood Group (e.g. A+, O-)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    reg.selectedDepartments.forEach { dept ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = visitStates[dept] == true,
                                onCheckedChange = { visitStates[dept] = it }
                            )
                            Text("Visited: $dept")
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(strings.reasonLabel) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdminCorrection(
                            campCheckedIn,
                            bloodDone,
                            verifiedBg.trim().ifBlank { null },
                            visitStates.toMap(),
                            reason
                        )
                        showCorrectionDialog = false
                    },
                    enabled = reason.isNotBlank()
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCorrectionDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // WhatsApp Message Preview & Send Dialog
    if (showWhatsAppPreview) {
        var message by remember {
            mutableStateOf(WhatsAppHelper.buildConfirmationMessage(participant, settings, language))
        }
        AlertDialog(
            onDismissRequest = { showWhatsAppPreview = false },
            title = { Text("WhatsApp Confirmation (${reg.mobile})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message Preview") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val pdf = PassExportManager.saveIdCardPdf(context, participant, settings, language)
                    WhatsAppHelper.sharePdfViaWhatsApp(context, pdf, message)
                    onLogMessage(
                        MessageLogEntry(
                            registrationId = reg.registrationId,
                            mobile = reg.mobile,
                            channel = "whatsapp_pdf_share",
                            messagePreview = message,
                            sentByUid = staff.uid
                        )
                    )
                    showWhatsAppPreview = false
                }) {
                    Text("Share PDF")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        WhatsAppHelper.openWhatsAppChat(context, reg.mobile, message)
                        onLogMessage(
                            MessageLogEntry(
                                registrationId = reg.registrationId,
                                mobile = reg.mobile,
                                channel = "whatsapp_chat",
                                messagePreview = message,
                                sentByUid = staff.uid
                            )
                        )
                        showWhatsAppPreview = false
                    }) {
                        Text("Open Chat")
                    }
                    TextButton(onClick = {
                        WhatsAppHelper.shareQrViaWhatsApp(context, reg.mobile, qrBitmap, message)
                        showWhatsAppPreview = false
                    }) {
                        Text("Send QR")
                    }
                    TextButton(onClick = { showWhatsAppPreview = false }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
