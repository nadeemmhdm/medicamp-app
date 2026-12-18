package com.medicamp.app.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medicamp.app.data.model.AppLanguage
import com.medicamp.app.data.model.BannerConfig
import com.medicamp.app.data.model.CampSettings
import com.medicamp.app.data.model.DashboardStats
import com.medicamp.app.data.model.DepartmentConfig
import com.medicamp.app.data.model.ExtraCampSettings
import com.medicamp.app.data.model.ParticipantWithAttendance
import com.medicamp.app.data.model.RegistrationRecord
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.data.model.StaffUser
import com.medicamp.app.data.model.VALID_BLOOD_GROUPS
import com.medicamp.app.ui.components.DatabaseStatusCard
import com.medicamp.app.ui.components.MedicampBottomNavBar
import com.medicamp.app.ui.components.NavTabItem
import com.medicamp.app.ui.components.OfflineStatusBanner
import com.medicamp.app.ui.components.StatCard
import com.medicamp.app.ui.components.StatusPill
import com.medicamp.app.ui.i18n.LocalAppStrings
import com.medicamp.app.ui.theme.MedicalAmber
import com.medicamp.app.ui.theme.MedicalBlue
import com.medicamp.app.ui.theme.MedicalGreen
import com.medicamp.app.ui.theme.MedicalRed
import com.medicamp.app.ui.theme.MedicalTeal
import com.medicamp.app.ui.viewmodel.AgeFilter
import com.medicamp.app.ui.viewmodel.AttendanceFilter
import com.medicamp.app.ui.viewmodel.RegistrationFilterState
import com.medicamp.app.ui.viewmodel.SortOrder
import com.medicamp.app.util.PassExportManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    staff: StaffUser,
    stats: DashboardStats,
    allParticipants: List<ParticipantWithAttendance>,
    filteredParticipants: List<ParticipantWithAttendance>,
    filterState: RegistrationFilterState,
    settings: CampSettings,
    staffList: List<StaffUser>,
    isOnline: Boolean,
    isLoading: Boolean,
    databaseError: String?,
    isBusy: Boolean,
    language: AppLanguage,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateFilter: ((RegistrationFilterState) -> RegistrationFilterState) -> Unit,
    onLoadMore: () -> Unit,
    onOpenParticipant: (ParticipantWithAttendance) -> Unit,
    onOpenQrScanner: () -> Unit,
    onSaveBanner: (BannerConfig) -> Unit,
    onSaveDepartments: (List<DepartmentConfig>) -> Unit,
    onSaveExtra: (ExtraCampSettings) -> Unit,
    onCreateStaff: (String, String, String, StaffRole) -> Unit,
    onToggleStaff: (StaffUser) -> Unit,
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
        NavTabItem("Home", Icons.Default.Dashboard),
        NavTabItem("Patients", Icons.Default.People),
        NavTabItem("Donors", Icons.Default.Bloodtype),
        NavTabItem("Exports", Icons.Default.Download),
        NavTabItem("Manage", Icons.Default.Settings)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(strings.appTitle, fontWeight = FontWeight.Bold)
                        Text(
                            "${strings.adminRoleLabel} · ${staff.name}",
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = onOpenQrScanner,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = strings.scanQr)
            }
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

                Crossfade(targetState = selectedTab, label = "adminTab") { tab ->
                    when (tab) {
                        0 -> AdminOverviewTab(
                            stats = stats,
                            settings = settings,
                            isLoading = isLoading,
                            databaseError = databaseError,
                            onNavigateTab = { selectedTab = it }
                        )
                        1 -> AdminParticipantsTab(
                            items = filteredParticipants,
                            totalCount = allParticipants.size,
                            isLoading = isLoading,
                            databaseError = databaseError,
                            filterState = filterState,
                            settings = settings,
                            onUpdateFilter = onUpdateFilter,
                            onLoadMore = onLoadMore,
                            onOpen = onOpenParticipant
                        )
                        2 -> AdminBloodDonorsTab(
                            items = allParticipants.filter { it.registration.isBloodDonorWilling },
                            settings = settings,
                            isLoading = isLoading,
                            databaseError = databaseError,
                            onOpen = onOpenParticipant
                        )
                        3 -> AdminExportsTab(participants = allParticipants, settings = settings)
                        4 -> AdminManageHubTab(
                            settings = settings,
                            staffList = staffList,
                            currentAdminUid = staff.uid,
                            isBusy = isBusy,
                            language = language,
                            onSaveBanner = onSaveBanner,
                            onSaveDepartments = onSaveDepartments,
                            onSaveExtra = onSaveExtra,
                            onCreateStaff = onCreateStaff,
                            onToggleStaff = onToggleStaff,
                            onSubmitWalkIn = onSubmitWalkIn,
                            onOpenCreatedRecord = onOpenCreatedRecord
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminManageHubTab(
    settings: CampSettings,
    staffList: List<StaffUser>,
    currentAdminUid: String,
    isBusy: Boolean,
    language: AppLanguage,
    onSaveBanner: (BannerConfig) -> Unit,
    onSaveDepartments: (List<DepartmentConfig>) -> Unit,
    onSaveExtra: (ExtraCampSettings) -> Unit,
    onCreateStaff: (String, String, String, StaffRole) -> Unit,
    onToggleStaff: (StaffUser) -> Unit,
    onSubmitWalkIn: (
        String, Int, String, String, String, String?, String?, String, String,
        Boolean, List<String>, String?, List<DepartmentConfig>, (RegistrationRecord) -> Unit
    ) -> Unit,
    onOpenCreatedRecord: (RegistrationRecord) -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Camp Settings") })
            FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Staff (${staffList.size})") })
            FilterChip(selected = subTab == 2, onClick = { subTab = 2 }, label = { Text("Walk-In Register") })
        }
        when (subTab) {
            0 -> AdminSettingsTab(
                settings = settings,
                isBusy = isBusy,
                onSaveBanner = onSaveBanner,
                onSaveDepartments = onSaveDepartments,
                onSaveExtra = onSaveExtra
            )
            1 -> AdminStaffTab(
                staffList = staffList,
                currentAdminUid = currentAdminUid,
                isBusy = isBusy,
                onCreateStaff = onCreateStaff,
                onToggleStaff = onToggleStaff
            )
            2 -> WalkInRegistrationScreen(
                settings = settings,
                language = language,
                isBusy = isBusy,
                onSubmit = onSubmitWalkIn,
                onOpenCreatedParticipant = onOpenCreatedRecord
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    stats: DashboardStats,
    settings: CampSettings,
    isLoading: Boolean,
    databaseError: String?,
    onNavigateTab: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!databaseError.isNullOrBlank() || (isLoading && stats.totalRegistrations == 0)) {
            item {
                DatabaseStatusCard(
                    isLoading = isLoading,
                    errorMessage = databaseError,
                    isEmpty = false,
                    emptyMessage = ""
                )
            }
        }
        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(settings.banner.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${settings.banner.dateEn} · ${settings.banner.venueEn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(strings.totalRegistrations, stats.totalRegistrations.toString(), Icons.Default.Group, MedicalBlue, Modifier.weight(1f))
                StatCard(strings.todaysRegistrations, stats.todaysRegistrations.toString(), Icons.Default.Today, MedicalTeal, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(strings.totalAttended, stats.totalAttended.toString(), Icons.Default.CheckCircle, MedicalGreen, Modifier.weight(1f))
                StatCard(strings.pendingAttendance, stats.pendingAttendance.toString(), Icons.Default.HourglassTop, MedicalAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(strings.bloodDonorsCount, stats.bloodDonors.toString(), Icons.Default.Bloodtype, MedicalRed, Modifier.weight(1f))
                StatCard(strings.bloodTestsCompleted, stats.bloodTestsCompleted.toString(), Icons.Default.Science, MedicalTeal, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(strings.doctorVisitsCount, stats.doctorVisits.toString(), Icons.Default.LocalHospital, MedicalBlue, Modifier.weight(1f))
                StatCard(strings.pendingDoctorVisits, stats.pendingDoctorVisits.toString(), Icons.Default.HourglassTop, MedicalAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onNavigateTab(1) }, modifier = Modifier.weight(1f)) {
                    Text("View Patients", maxLines = 1)
                }
                OutlinedButton(onClick = { onNavigateTab(3) }, modifier = Modifier.weight(1f)) {
                    Text("Export Reports", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AdminParticipantsTab(
    items: List<ParticipantWithAttendance>,
    totalCount: Int,
    isLoading: Boolean,
    databaseError: String?,
    filterState: RegistrationFilterState,
    settings: CampSettings,
    onUpdateFilter: ((RegistrationFilterState) -> RegistrationFilterState) -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (ParticipantWithAttendance) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            OutlinedTextField(
                value = filterState.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                label = { Text(strings.searchHint, maxLines = 1) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AttendanceFilter.entries.forEach { att ->
                    FilterChip(
                        selected = filterState.attendance == att,
                        onClick = { onUpdateFilter { it.copy(attendance = att) } },
                        label = { Text(att.name) }
                    )
                }
                AgeFilter.entries.forEach { age ->
                    if (age != AgeFilter.ALL) {
                        FilterChip(
                            selected = filterState.ageFilter == age,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(ageFilter = if (it.ageFilter == age) AgeFilter.ALL else age)
                                }
                            },
                            label = { Text(age.name.replace("_", " ")) }
                        )
                    }
                }
                VALID_BLOOD_GROUPS.forEach { bg ->
                    FilterChip(
                        selected = filterState.bloodGroup == bg,
                        onClick = {
                            onUpdateFilter {
                                it.copy(bloodGroup = if (it.bloodGroup == bg) "ALL" else bg)
                            }
                        },
                        label = { Text(bg) }
                    )
                }
                settings.departments.forEach { dept ->
                    FilterChip(
                        selected = filterState.departmentId == dept.id,
                        onClick = {
                            onUpdateFilter {
                                it.copy(departmentId = if (it.departmentId == dept.id) "ALL" else dept.id)
                            }
                        },
                        label = { Text(dept.nameEn) }
                    )
                }
                SortOrder.entries.forEach { sort ->
                    FilterChip(
                        selected = filterState.sortOrder == sort,
                        onClick = { onUpdateFilter { it.copy(sortOrder = sort) } },
                        label = { Text("Sort: ${sort.name}") }
                    )
                }
            }
        }

        if (items.isEmpty()) {
            DatabaseStatusCard(
                isLoading = isLoading,
                errorMessage = databaseError,
                isEmpty = true,
                emptyMessage = if (totalCount == 0) "No registrations in database yet." else "No participants match your current filters."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.registration.regKey }) { item ->
                    val reg = item.registration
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
                                    "${reg.registrationId} · ${reg.mobile} · ${reg.age}y",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "BG: ${item.attendance.verifiedBloodGroup ?: reg.bloodGroup} · ${reg.selectedDepartmentNamesEn.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = if (item.isCampAttended) "ATTENDED" else "PENDING",
                                color = if (item.isCampAttended) MedicalGreen else MedicalAmber
                            )
                        }
                    }
                }
                if (items.size < totalCount) {
                    item {
                        OutlinedButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                            Text("Load More (${items.size}/$totalCount)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBloodDonorsTab(
    items: List<ParticipantWithAttendance>,
    settings: CampSettings,
    isLoading: Boolean,
    databaseError: String?,
    onOpen: (ParticipantWithAttendance) -> Unit
) {
    val context = LocalContext.current
    var selectedBg by remember { mutableStateOf("ALL") }
    var selectedDept by remember { mutableStateOf("ALL") }

    val filtered = remember(items, selectedBg, selectedDept) {
        items.filter { item ->
            val bg = item.attendance.verifiedBloodGroup ?: item.registration.bloodGroup
            val matchesBg = selectedBg == "ALL" || bg.equals(selectedBg, true) || item.registration.bloodGroup.equals(selectedBg, true)
            val matchesDept = selectedDept == "ALL" || item.registration.selectedDepartments.contains(selectedDept)
            matchesBg && matchesDept
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Willing Blood Donors (${filtered.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = {
                val headers = listOf("Reg ID", "Name", "Mobile", "Reg BG", "Verified BG", "Blood Test")
                val rows = filtered.map {
                    listOf(
                        it.registration.registrationId,
                        it.registration.fullName,
                        it.registration.mobile,
                        it.registration.bloodGroup,
                        it.attendance.verifiedBloodGroup ?: "Pending",
                        if (it.attendance.bloodTestCompleted) "Done" else "Pending"
                    )
                }
                val csv = PassExportManager.saveCsvFile(context, "medicamp_donors", headers, rows)
                PassExportManager.shareFile(context, csv, "text/csv", "Export Blood Donors")
            }) {
                Text("Export CSV")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = selectedBg == "ALL", onClick = { selectedBg = "ALL" }, label = { Text("All BG") })
            VALID_BLOOD_GROUPS.forEach { bg ->
                FilterChip(selected = selectedBg == bg, onClick = { selectedBg = bg }, label = { Text(bg) })
            }
            settings.departments.forEach { dept ->
                FilterChip(
                    selected = selectedDept == dept.id,
                    onClick = { selectedDept = if (selectedDept == dept.id) "ALL" else dept.id },
                    label = { Text(dept.nameEn) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            DatabaseStatusCard(
                isLoading = isLoading,
                errorMessage = databaseError,
                isEmpty = true,
                emptyMessage = "No willing blood donors found."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.registration.regKey }) { item ->
                    val reg = item.registration
                    val att = item.attendance
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reg.fullName, fontWeight = FontWeight.Bold)
                                Text("${reg.registrationId} · ${reg.mobile}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                Text(
                                    "Reg BG: ${reg.bloodGroup} | Verified: ${att.verifiedBloodGroup ?: "Pending"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            StatusPill(
                                text = if (att.bloodTestCompleted) "TESTED" else "NOT TESTED",
                                color = if (att.bloodTestCompleted) MedicalGreen else MedicalAmber
                            )
                        }
                    }
                }
            }
        }
    }
}
