package com.medicamp.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.MEDICAL_CONDITION_OPTIONS
import com.medicamp.app.data.model.REGISTRATION_BLOOD_GROUPS
import com.medicamp.app.data.model.RegistrationRecord
import com.medicamp.app.ui.theme.MedicalGreen
import com.medicamp.app.util.QrBitmapGenerator
import com.medicamp.app.util.QrPayloadParser

private val FALLBACK_DEPARTMENTS = listOf(
    DepartmentConfig("general-medicine", 1, "General Medicine", "ജനറൽ മെഡിസിൻ"),
    DepartmentConfig("cardiology", 2, "Cardiology", "കാർഡിയോളജി"),
    DepartmentConfig("pediatrics", 3, "Pediatrics", "പീഡിയാട്രിക്സ്"),
    DepartmentConfig("orthopedics", 4, "Orthopedics", "ഓർത്തോപീഡിക്സ്"),
    DepartmentConfig("gynecology", 5, "Gynecology & Obstetrics", "ഗൈനക്കോളജി"),
    DepartmentConfig("ophthalmology", 6, "Ophthalmology", "ഒഫ്താൽമോളജി"),
    DepartmentConfig("dermatology", 7, "Dermatology", "ഡെർമറ്റോളജി"),
    DepartmentConfig("ent", 8, "ENT", "ഇ.എൻ.ടി"),
    DepartmentConfig("dental", 9, "Dental Care", "ദന്തരോഗ വിഭാഗം"),
    DepartmentConfig("diabetology", 10, "Diabetology", "ഡയബറ്റോളജി")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalkInRegistrationScreen(
    settings: CampSettings,
    language: AppLanguage,
    isBusy: Boolean,
    onSubmit: (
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
        onSuccess: (RegistrationRecord) -> Unit
    ) -> Unit,
    onOpenCreatedParticipant: (RegistrationRecord) -> Unit
) {
    val activeDepts = remember(settings.departments) {
        (settings.departments.ifEmpty { FALLBACK_DEPARTMENTS }).filter { it.active }
    }

    var createdRecord by remember { mutableStateOf<RegistrationRecord?>(null) }

    var fullName by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("male") }
    var mobile by remember { mutableStateOf("") }
    var place by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("unknown") }
    var bloodDonation by remember { mutableStateOf("no") }
    var hasConditions by remember { mutableStateOf(false) }
    val selectedConditions = remember { mutableStateListOf<String>() }
    var medicalNotes by remember { mutableStateOf("") }
    val selectedDeptIds = remember { mutableStateListOf<String>() }
    var privacyConsent by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun resetForm() {
        fullName = ""
        ageText = ""
        mobile = ""
        place = ""
        email = ""
        emergencyContact = ""
        bloodGroup = "unknown"
        bloodDonation = "no"
        hasConditions = false
        selectedConditions.clear()
        medicalNotes = ""
        selectedDeptIds.clear()
        validationError = null
        createdRecord = null
    }

    if (createdRecord != null) {
        val rec = createdRecord!!
        val qrBitmap = remember(rec.registrationId, rec.qrToken) {
            val payload = QrPayloadParser.buildWebsiteCompatibleQrPayload(
                rec.registrationId,
                rec.qrToken,
                rec.fullName,
                rec.selectedDepartments
            )
            QrBitmapGenerator.generate(payload, 360)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MedicalGreen, modifier = Modifier.size(48.dp))
                    Text("Live Registration Complete", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = "Pass QR", modifier = Modifier.size(200.dp))
                    Text(
                        rec.registrationId,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                    Text("${rec.fullName} · ${rec.age}y · ${rec.mobile}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        rec.selectedDepartmentNamesEn.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onOpenCreatedParticipant(rec) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open & Check In Now")
                    }
                    OutlinedButton(
                        onClick = { resetForm() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Register Another Participant")
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    if (language == AppLanguage.ML) "തത്സമയ രജിസ്ട്രേഷൻ" else "Live Walk-In Registration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Syncs directly to the shared MEDICAMP Firebase database",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Personal Details", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Age *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it.filter(Char::isDigit).take(10) },
                        label = { Text("Mobile (10 digits) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(2f)
                    )
                }
                Text("Gender *", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("male" to "Male", "female" to "Female", "other" to "Other", "prefer_not_to_say" to "Prefer not to say").forEach { (key, label) ->
                        FilterChip(
                            selected = gender == key,
                            onClick = { gender = key },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("Place / Ward / Panchayath *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Emergency Contact (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("2. Medical & Blood Details", fontWeight = FontWeight.Bold)
                Text("Blood Group *", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    REGISTRATION_BLOOD_GROUPS.forEach { bg ->
                        FilterChip(
                            selected = bloodGroup == bg,
                            onClick = { bloodGroup = bg },
                            label = { Text(if (bg == "unknown") "Unknown" else bg) }
                        )
                    }
                }
                Text("Willing to Donate Blood? *", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("yes" to "Yes", "no" to "No", "maybe" to "Maybe").forEach { (k, label) ->
                        FilterChip(
                            selected = bloodDonation == k,
                            onClick = { bloodDonation = k },
                            label = { Text(label) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasConditions, onCheckedChange = { hasConditions = it })
                    Text("Has existing medical conditions / allergies")
                }
                AnimatedVisibility(visible = hasConditions) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MEDICAL_CONDITION_OPTIONS.forEach { opt ->
                                val selected = opt.key in selectedConditions
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) selectedConditions.remove(opt.key)
                                        else selectedConditions.add(opt.key)
                                    },
                                    label = { Text(if (language == AppLanguage.ML) opt.labelMl else opt.labelEn) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = medicalNotes,
                            onValueChange = { medicalNotes = it },
                            label = { Text("Medication / Symptom Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("3. Doctor Departments (Select 1–2) *", fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeDepts.forEach { dept ->
                        val isSelected = dept.id in selectedDeptIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    selectedDeptIds.remove(dept.id)
                                } else if (selectedDeptIds.size < 2) {
                                    selectedDeptIds.add(dept.id)
                                }
                            },
                            label = { Text(if (language == AppLanguage.ML) dept.nameMl else dept.nameEn) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = privacyConsent, onCheckedChange = { privacyConsent = it })
                    Text("Participant consents to camp registration & medical screening *", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (validationError != null) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Button(
            onClick = {
                val age = ageText.toIntOrNull()
                when {
                    fullName.trim().length < 2 -> validationError = "Full name must be at least 2 characters."
                    age == null || age !in 1..120 -> validationError = "Age must be between 1 and 120."
                    !Regex("^[6-9][0-9]{9}$").matches(mobile) -> validationError = "Enter a valid 10-digit Indian mobile number."
                    place.trim().length < 2 -> validationError = "Place / Ward is required."
                    selectedDeptIds.isEmpty() -> validationError = "Select at least 1 doctor department."
                    !privacyConsent -> validationError = "Privacy consent is required."
                    else -> {
                        validationError = null
                        val chosenDepts = activeDepts.filter { it.id in selectedDeptIds }
                        onSubmit(
                            fullName,
                            age,
                            gender,
                            mobile,
                            place,
                            email.ifBlank { null },
                            emergencyContact.ifBlank { null },
                            bloodGroup,
                            bloodDonation,
                            hasConditions,
                            selectedConditions.toList(),
                            medicalNotes.ifBlank { null },
                            chosenDepts
                        ) { record ->
                            createdRecord = record
                        }
                    }
                }
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text("Complete Live Registration", fontWeight = FontWeight.Bold)
            }
        }
    }
}
