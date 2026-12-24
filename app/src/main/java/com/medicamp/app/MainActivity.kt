package com.medicamp.app

import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import com.medicamp.app.ui.components.AnimatedMedLogo
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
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
        window.decorView.filterTouchesWhenObscured = true // tapjacking
        setContent {
            var splash by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(2000)
                splash = false
            }
            MedicampRoot()
            androidx.compose.animation.AnimatedVisibility(visible = splash, exit = fadeOut()) { SplashScreen() }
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

    var welcome by remember { mutableStateOf<String?>(null) }
    var greeted by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(staff, totpVerifiedUid) {
        val u = staff
        if (u == null) {
            greeted = null
            java.io.File(context.cacheDir, "exports").deleteRecursively() // patient PDFs and QR images
        }
        else if (greeted != u.uid && (!u.totpEnabled || u.totpSecret.isNullOrBlank() || totpVerifiedUid == u.uid)) {
            greeted = u.uid
            welcome = u.name
            kotlinx.coroutines.delay(1600)
            welcome = null
        }
    }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val isAdmin = staff?.role == StaffRole.ADMIN
    LaunchedEffect(isAdmin) {
        if (isAdmin && android.os.Build.VERSION.SDK_INT >= 33) askNotify.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    val known = remember(isAdmin) { mutableSetOf<String>() }
    LaunchedEffect(participants, isLoading, isAdmin) {
        if (!isAdmin || isLoading) return@LaunchedEffect
        val first = known.isEmpty()
        participants.forEach {
            if (known.add(it.registration.regKey) && !first) {
                notifyRegistration(context, it.registration.fullName, it.registration.registrationId)
            }
        }
    }

    MedicampTheme(darkTheme = darkMode) {
        welcome?.let { name ->
            AlertDialog(
                onDismissRequest = { welcome = null },
                icon = { AnimatedMedLogo() },
                title = { Text("Login successful") },
                text = { Text("Welcome, $name") },
                confirmButton = {}
            )
        }
        CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbarHostState, Modifier.navigationBarsPadding()) }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "login",
                        enterTransition = { slideInHorizontally { it / 4 } + fadeIn() },
                        exitTransition = { fadeOut() },
                        popEnterTransition = { fadeIn() },
                        popExitTransition = { slideOutHorizontally { it / 4 } + fadeOut() }
                    ) {
                        composable("login") {
                            LoginScreen(
                                onOpenAbout = { navController.navigate("about") },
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

                        composable("about") {
                            com.medicamp.app.ui.screens.AboutScreen(onBack = {
                                if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
                            })
                        }
                        composable("profile") {
                            val currentStaff = staff ?: return@composable
                            ProfileScreen(
                                onOpenAbout = { navController.navigate("about") },
                                staff = currentStaff,
                                isBusy = profileBusy,
                                statusMessage = profileMessage,
                                onBack = {
                                    if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
                                },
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
                                modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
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
                                onBack = {
                                    if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navController.popBackStack()
                                },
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

private fun notifyRegistration(context: android.content.Context, name: String, id: String) {
    val manager = context.getSystemService(android.app.NotificationManager::class.java)
    manager.createNotificationChannel(
        android.app.NotificationChannel("registrations", "New registrations", android.app.NotificationManager.IMPORTANCE_HIGH)
    )
    val note = android.app.Notification.Builder(context, "registrations")
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle("New registration")
        .setContentText("$name ($id)")
        .build()
    manager.notify(id.hashCode(), note)
}

@Composable
private fun SplashScreen() {
    val grow = remember { androidx.compose.animation.core.Animatable(0.4f) }
    LaunchedEffect(Unit) {
        grow.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 200f))
    }
    val blue = androidx.compose.ui.graphics.Color(0xFF0B57D0)
    Box(
        Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.White)
            .clickable(enabled = true, onClick = {}).navigationBarsPadding()
    ) {
        androidx.compose.foundation.layout.Column(
            Modifier.align(androidx.compose.ui.Alignment.Center).graphicsLayer {
                scaleX = grow.value
                scaleY = grow.value
            },
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            AnimatedMedLogo()
            Text("MEDCAMP", color = blue, fontSize = 30.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
        }
        androidx.compose.foundation.layout.Column(
            Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(bottom = 32.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text("From", color = androidx.compose.ui.graphics.Color.Gray, fontSize = 12.sp)
            Text("NM DEV", color = blue, fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
    }
}
