package com.medicamp.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.RegistrationRecord
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.ui.components.DatabaseStatusCard
import com.medicamp.app.ui.components.MedicampBottomNavBar
import com.medicamp.app.ui.components.NavTabItem
import com.medicamp.app.ui.components.OfflineStatusBanner
import com.medicamp.app.ui.components.StatusPill
import com.medicamp.app.ui.i18n.LocalAppStrings
import com.medicamp.app.ui.theme.MedicalAmber
import com.medicamp.app.ui.theme.MedicalBlue
import com.medicamp.app.ui.theme.MedicalGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VolunteerDashboardScreen(
    staff: StaffUser,
    participants: List<ParticipantWithAttendance>,
    recentScans: List<ParticipantWithAttendance>,
    settings: CampSettings,
    isOnline: Boolean,
    isLoading: Boolean,
    databaseError: String?,
    isBusy: Boolean,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit,
    lookupParticipant: (String) -> ParticipantWithAttendance?,
    onOpenParticipant: (ParticipantWithAttendance) -> Unit,
    onSubmitWalkIn: (
        String, Int, String, String, String, String?, String?, String, String,
        Boolean, List<String>, String?, List<DepartmentConfig>, (RegistrationRecord) -> Unit
    ) -> Unit,
    onOpenCreatedRecord: (RegistrationRecord) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val isTablet = LocalConfiguration.current.screenWidthDp >= 720

    val tabs = listOf(
        NavTabItem("Scan", Icons.Default.QrCodeScanner),
        NavTabItem("Register", Icons.Default.PersonAdd),
        NavTabItem("Check-in", Icons.Default.CheckCircle),
        NavTabItem("Blood", Icons.Default.Bloodtype),
        NavTabItem("Doctors", Icons.Default.LocalHospital)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.appTitle, fontWeight = FontWeight.Bold)
                        Text(
                            "${strings.volunteerRoleLabel} · ${staff.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleLanguage) {
                        Icon(Icons.Default.Translate, contentDescription = "Language")
                    }
                    IconButton(onClick = onToggleDarkMode) {
                        Icon(Icons.Default.DarkMode, contentDescription = "Theme")
                    }
                    IconButton(onClick = onOpenProfile) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile & 2FA")
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout)
                    }
                }
            )
        },
        bottomBar = {
            if (!isTablet) {
                MedicampBottomNavBar(
                    items = tabs,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    ) { padding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isTablet) {
                NavigationRail {
                    tabs.forEachIndexed { index, item ->
                        NavigationRailItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                OfflineStatusBanner(isOnline = isOnline)

                Crossfade(targetState = selectedTab, label = "volunteerTab") { tab ->
                    when (tab) {
                        0 -> QrScannerScreen(
                            onParticipantMatched = onOpenParticipant,
                            lookupParticipant = lookupParticipant,
                            modifier = Modifier.fillMaxSize()
                        )
                        1 -> WalkInRegistrationScreen(
                            settings = settings,
                            language = language,
                            isBusy = isBusy,
                            onSubmit = onSubmitWalkIn,
                            onOpenCreatedParticipant = onOpenCreatedRecord
                        )
                        2 -> {
                            var showRecentOnly by remember { mutableStateOf(false) }
                            val list = if (showRecentOnly) recentScans else participants.filter { it.isCampAttended }
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = !showRecentOnly,
                                        onClick = { showRecentOnly = false },
                                        label = { Text("Checked-in (${participants.count { it.isCampAttended }})") }
                                    )
                                    FilterChip(
                                        selected = showRecentOnly,
                                        onClick = { showRecentOnly = true },
                                        label = { Text("Recent Scans (${recentScans.size})") }
                                    )
                                }
                                VolunteerListTab(
                                    title = if (showRecentOnly) strings.recentScans else strings.todayCheckIns,
                                    items = list,
                                    isLoading = isLoading,
                                    databaseError = databaseError,
                                    emptyMessage = if (showRecentOnly) "No QR scans in this session yet." else strings.noData,
                                    onOpen = onOpenParticipant
                                )
                            }
                        }
                        3 -> VolunteerListTab(
                            title = strings.bloodTest,
                            items = participants.filter { it.isCampAttended },
                            isLoading = isLoading,
                            databaseError = databaseError,
                            emptyMessage = "Check in participants first to mark blood test attendance.",
                            onOpen = onOpenParticipant,
                            showBloodStatus = true
                        )
                        4 -> VolunteerListTab(
                            title = strings.doctorVisits,
                            items = participants.filter { it.isCampAttended },
                            isLoading = isLoading,
                            databaseError = databaseError,
                            emptyMessage = "Check in participants first to mark doctor visits.",
                            onOpen = onOpenParticipant,
                            showDoctorStatus = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VolunteerListTab(
    title: String,
    items: List<ParticipantWithAttendance>,
    isLoading: Boolean,
    databaseError: String?,
    emptyMessage: String,
    onOpen: (ParticipantWithAttendance) -> Unit,
    showBloodStatus: Boolean = false,
    showDoctorStatus: Boolean = false
) {
    if (items.isEmpty()) {
        DatabaseStatusCard(
            isLoading = isLoading,
            errorMessage = databaseError,
            isEmpty = true,
            emptyMessage = emptyMessage
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "$title (${items.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
        }
        items(items, key = { it.registration.regKey }) { item ->
            val reg = item.registration
            val att = item.attendance
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(item) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reg.fullName, fontWeight = FontWeight.Bold)
                        Text(
                            "${reg.registrationId} · ${reg.mobile}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            reg.selectedDepartmentNamesEn.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when {
                        showBloodStatus -> StatusPill(
                            text = if (att.bloodTestCompleted) att.verifiedBloodGroup ?: "TESTED" else "PENDING",
                            color = if (att.bloodTestCompleted) MedicalGreen else MedicalAmber
                        )
                        showDoctorStatus -> StatusPill(
                            text = "${att.completedDoctorVisitCount}/${reg.selectedDepartments.size.coerceAtMost(2)} VISITS",
                            color = if (att.completedDoctorVisitCount >= reg.selectedDepartments.size.coerceAtMost(2)) {
                                MedicalGreen
                            } else {
                                MedicalBlue
                            }
                        )
                        else -> StatusPill(
                            text = if (item.isCampAttended) "ATTENDED" else "REGISTERED",
                            color = if (item.isCampAttended) MedicalGreen else MedicalAmber
                        )
                    }
                }
            }
        }
    }
}
