package com.medicamp.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicamp.app.data.model.StaffRole
import com.medicamp.app.ui.i18n.LocalAppStrings
import com.medicamp.app.ui.i18n.stringsFor
import com.medicamp.app.ui.screens.AdminDashboardScreen
import com.medicamp.app.ui.screens.LoginScreen
import com.medicamp.app.ui.screens.ParticipantDetailScreen
import com.medicamp.app.ui.screens.ProfileScreen
import com.medicamp.app.ui.screens.QrScannerScreen
import com.medicamp.app.ui.screens.VolunteerDashboardScreen
import com.medicamp.app.ui.theme.MedicampTheme
import com.medicamp.app.ui.viewmodel.MainViewModel
import com.medicamp.app.ui.viewmodel.MedicampViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedicampRoot()
        }
    }
}

@Composable
fun MedicampRoot(
    mainViewModel: MainViewModel = hiltViewModel(),
    medicampViewModel: MedicampViewModel = hiltViewModel()
) {
    val staff by mainViewModel.currentStaff.collectAsStateWithLifecycle()
    val totpVerifiedUid by mainViewModel.totpVerifiedUid.collectAsStateWithLifecycle()
    val isOnline by mainViewModel.isOnline.collectAsStateWithLifecycle()
    val language by mainViewModel.language.collectAsStateWithLifecycle()
    val darkMode by mainViewModel.darkMode.collectAsStateWithLifecycle()
    val loginState by mainViewModel.loginState.collectAsStateWithLifecycle()
    val profileMessage by mainViewModel.profileMessage.collectAsStateWithLifecycle()
    val profileBusy by mainViewModel.profileBusy.collectAsStateWithLifecycle()

    val participants by medicampViewModel.participants.collectAsStateWithLifecycle()
    val filteredParticipants by medicampViewModel.filteredParticipants.collectAsStateWithLifecycle()
    val filterState by medicampViewModel.filterState.collectAsStateWithLifecycle()
    val stats by medicampViewModel.stats.collectAsStateWithLifecycle()
    val settings by medicampViewModel.campSettings.collectAsStateWithLifecycle()
    val staffList by medicampViewModel.staffList.collectAsStateWithLifecycle()
    val auditLogs by medicampViewModel.auditLogs.collectAsStateWithLifecycle()
    val recentScans by medicampViewModel.recentScans.collectAsStateWithLifecycle()
    val actionMessage by medicampViewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by medicampViewModel.isBusy.collectAsStateWithLifecycle()
    val isLoading by medicampViewModel.isLoadingRegistrations.collectAsStateWithLifecycle()
    val databaseError by medicampViewModel.databaseError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            medicampViewModel.clearMessage()
        }
    }

    LaunchedEffect(staff, totpVerifiedUid) {
        val currentRoute = navController.currentDestination?.route
        val currentStaff = staff
        val needsTotp = currentStaff != null &&
            currentStaff.totpEnabled &&
            !currentStaff.totpSecret.isNullOrBlank() &&
            totpVerifiedUid != currentStaff.uid

        when {
            currentStaff == null || needsTotp -> {
                if (currentRoute != "login") {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            currentStaff.role == StaffRole.ADMIN -> {
                if (currentRoute == "login" || currentRoute == null) {
                    navController.navigate("admin") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            }
            currentStaff.role == StaffRole.VOLUNTEER -> {
                if (currentRoute == "login" || currentRoute == null) {
                    navController.navigate("volunteer") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            }
        }
    }

    MedicampTheme(darkTheme = darkMode) {
        CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "login"
                    ) {
                        composable("login") {
                            LoginScreen(
                                loginState = loginState,
                                language = language,
                                onToggleLanguage = mainViewModel::toggleLanguage,
                                onSignIn = mainViewModel::signIn,
                                onVerifyTotp = mainViewModel::verifyLoginTotp,
                                onCancelTotp = mainViewModel::signOut,
                                onForgotPassword = mainViewModel::sendPasswordReset,
                                onClearMessage = mainViewModel::clearLoginMessage
                            )
                        }

                        composable("profile") {
                            val currentStaff = staff ?: return@composable
                            ProfileScreen(
                                staff = currentStaff,
                                isBusy = profileBusy,
                                statusMessage = profileMessage,
                                onBack = { navController.popBackStack() },
                                onChangePassword = mainViewModel::changePassword,
                                onDeleteAccount = mainViewModel::deleteAccount,
                                onEnableTotp = mainViewModel::enableTotp,
                                onDisableTotp = mainViewModel::disableTotp,
                                onSignOut = mainViewModel::signOut,
                                onClearMessage = mainViewModel::clearProfileMessage
                            )
                        }

                        composable("admin") {
                            val currentStaff = staff ?: return@composable
                            if (currentStaff.role != StaffRole.ADMIN) return@composable
                            AdminDashboardScreen(
                                staff = currentStaff,
                                stats = stats,
                                allParticipants = participants,
                                filteredParticipants = filteredParticipants,
                                filterState = filterState,
                                settings = settings,
                                staffList = staffList,
                                isOnline = isOnline,
                                isLoading = isLoading,
                                databaseError = databaseError,
                                isBusy = isBusy,
                                language = language,
                                onToggleLanguage = mainViewModel::toggleLanguage,
                                onToggleDarkMode = mainViewModel::toggleDarkMode,
                                onOpenProfile = { navController.navigate("profile") },
                                onSignOut = mainViewModel::signOut,
                                onUpdateFilter = medicampViewModel::updateFilter,
                                onLoadMore = medicampViewModel::loadMore,
                                onOpenParticipant = { item ->
                                    navController.navigate("participant/${item.registration.regKey}")
                                },
                                onOpenQrScanner = { navController.navigate("scanner") },
                                onSaveBanner = medicampViewModel::saveBanner,
                                onSaveDepartments = medicampViewModel::saveDepartments,
                                onSaveExtra = medicampViewModel::saveExtraSettings,
                                onCreateStaff = { name, email, pass, role ->
                                    medicampViewModel.createStaff(name, email, pass, role, currentStaff.uid)
                                },
                                onToggleStaff = { member ->
                                    medicampViewModel.updateStaffStatus(member.uid, !member.active, member.role)
                                },
                                onSubmitWalkIn = { fullName, age, gender, mobile, place, email, emergency, bg, donor, hasCond, conds, notes, depts, onSuccess ->
                                    medicampViewModel.submitWalkInRegistration(
                                        fullName, age, gender, mobile, place, email, emergency, bg, donor,
                                        hasCond, conds, notes, depts, language.code, onSuccess
                                    )
                                },
                                onOpenCreatedRecord = { rec ->
                                    navController.navigate("participant/${rec.regKey}")
                                }
                            )
                        }

                        composable("volunteer") {
                            val currentStaff = staff ?: return@composable
                            VolunteerDashboardScreen(
                                staff = currentStaff,
                                participants = participants,
                                recentScans = recentScans,
                                settings = settings,
                                isOnline = isOnline,
                                isLoading = isLoading,
                                databaseError = databaseError,
                                isBusy = isBusy,
                                language = language,
                                onToggleLanguage = mainViewModel::toggleLanguage,
                                onToggleDarkMode = mainViewModel::toggleDarkMode,
                                onOpenProfile = { navController.navigate("profile") },
                                onSignOut = mainViewModel::signOut,
                                lookupParticipant = medicampViewModel::findParticipantByQrOrId,
                                onOpenParticipant = { item ->
                                    navController.navigate("participant/${item.registration.regKey}")
                                },
                                onSubmitWalkIn = { fullName, age, gender, mobile, place, email, emergency, bg, donor, hasCond, conds, notes, depts, onSuccess ->
                                    medicampViewModel.submitWalkInRegistration(
                                        fullName, age, gender, mobile, place, email, emergency, bg, donor,
                                        hasCond, conds, notes, depts, language.code, onSuccess
                                    )
                                },
                                onOpenCreatedRecord = { rec ->
                                    navController.navigate("participant/${rec.regKey}")
                                }
                            )
                        }

                        composable("scanner") {
                            QrScannerScreen(
                                onParticipantMatched = { item ->
                                    navController.navigate("participant/${item.registration.regKey}") {
                                        popUpTo("scanner") { inclusive = true }
                                    }
                                },
                                lookupParticipant = medicampViewModel::findParticipantByQrOrId
                            )
                        }

                        composable(
                            route = "participant/{regKey}",
                            arguments = listOf(navArgument("regKey") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val currentStaff = staff ?: return@composable
                            val regKey = backStackEntry.arguments?.getString("regKey") ?: return@composable
                            val participant = participants.firstOrNull { it.registration.regKey == regKey }
                                ?: return@composable

                            ParticipantDetailScreen(
                                participant = participant,
                                staff = currentStaff,
                                settings = settings,
                                language = language,
                                auditLogs = auditLogs.filter { it.participantRegKey == regKey },
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onMarkCampAttendance = {
                                    medicampViewModel.markCampAttendance(participant, currentStaff)
                                },
                                onMarkBloodTestAttendance = {
                                    medicampViewModel.markBloodTestAttendance(participant, currentStaff)
                                },
                                onUpdateVerifiedBloodGroup = { bg ->
                                    medicampViewModel.updateVerifiedBloodGroup(participant, bg, currentStaff)
                                },
                                onMarkDoctorVisit = { deptId ->
                                    medicampViewModel.markDoctorVisit(participant, deptId, currentStaff)
                                },
                                onAdminCorrection = { camp, blood, bg, visits, reason ->
                                    medicampViewModel.adminCorrectAttendance(
                                        participant = participant,
                                        campCheckedIn = camp,
                                        bloodTestCompleted = blood,
                                        verifiedBloodGroup = bg,
                                        doctorVisits = visits,
                                        reason = reason,
                                        admin = currentStaff
                                    )
                                },
                                onLogMessage = medicampViewModel::logMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
