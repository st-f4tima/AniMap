package com.example.animap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.data.model.Report
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.ui.auth.AuthViewModel
import com.example.animap.ui.auth.LoginScreen
import com.example.animap.ui.auth.RegisterScreen
import com.example.animap.ui.detail.ReportDetailScreen
import com.example.animap.ui.home.HomeScreen
import com.example.animap.ui.home.HomeViewModel
import com.example.animap.ui.home.NotificationsScreen
import com.example.animap.ui.home.buildNotificationsFromReports
import com.example.animap.ui.map.MapScreen
import com.example.animap.ui.onboarding.PermissionsScreen
import com.example.animap.ui.onboarding.ReadyScreen
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.profile.AlertsPrivacyScreen
import com.example.animap.ui.profile.EditProfileScreen
import com.example.animap.ui.profile.ProfileScreen
import com.example.animap.ui.profile.ProfileUiState
import com.example.animap.ui.profile.UserRole
import com.example.animap.ui.report.flow.ReportFlowScreen
import com.example.animap.ui.tasks.MyTasksScreen
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.Cream
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force dark status & navigation bar icons over AniMap's light Cream palette
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        ReportOutbox.get(applicationContext).scheduleSync()

        setContent {
            AniMapTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    val prefs = remember { getSharedPreferences("animap", MODE_PRIVATE) }
                    fun afterAuth() = if (prefs.getBoolean("onboarded", false)) "home" else "permissions"

                    var screen by rememberSaveable {
                        mutableStateOf(
                            if (FirebaseAuth.getInstance().currentUser != null) afterAuth() else "opening"
                        )
                    }

                    var selectedReport by remember { mutableStateOf<Report?>(null) }
                    var readNotificationIds by remember { mutableStateOf(setOf<String>()) }

                    val authVm: AuthViewModel = viewModel()
                    val authState by authVm.state.collectAsState()

                    val homeVm: HomeViewModel = viewModel()
                    val homeState by homeVm.uiState.collectAsState()

                    val firebaseAuth = remember { FirebaseAuth.getInstance() }
                    val firestore = remember { FirebaseFirestore.getInstance() }

                    val currentUser = firebaseAuth.currentUser
                    var profileState by remember {
                        mutableStateOf(
                            ProfileUiState(
                                fullName = currentUser?.displayName?.takeIf { it.isNotBlank() }
                                    ?: prefs.getString("user_name", "Ana Reyes")
                                    ?: "Ana Reyes",
                                email = currentUser?.email?.takeIf { it.isNotBlank() }
                                    ?: "ana@example.com",
                                role = if (prefs.getString("user_role", "Volunteer") == "Reporter") {
                                    UserRole.REPORTER
                                } else {
                                    UserRole.VOLUNTEER
                                },
                                alertRadiusKm = prefs.getInt("alert_radius_km", 2),
                                criticalAlertsOnly = prefs.getBoolean("critical_alerts_only", false),
                                updatesOnMyReports = prefs.getBoolean("updates_on_my_reports", true),
                                approximateLocationPublic = prefs.getBoolean("approx_location_public", true)
                            )
                        )
                    }

                    fun navigate(to: String) {
                        authVm.resetForm()
                        screen = to
                    }

                    fun goToTab(tab: String) {
                        screen = when (tab) {
                            "Home" -> "home"
                            "Map" -> "map"
                            "My Tasks" -> "tasks"
                            "Profile" -> "profile"
                            else -> "home"
                        }
                    }

                    fun launchGoogleMaps(report: Report) {
                        val uri = Uri.parse("google.navigation:q=${report.lat},${report.lng}")
                        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        if (mapIntent.resolveActivity(packageManager) != null) {
                            startActivity(mapIntent)
                        } else {
                            startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://maps.google.com/?q=${report.lat},${report.lng}")
                                )
                            )
                        }
                    }

                    BackHandler(enabled = screen == "register" || screen == "login") {
                        navigate("opening")
                    }
                    BackHandler(
                        enabled = screen in listOf(
                            "report",
                            "notifications",
                            "report_detail",
                            "map",
                            "tasks",
                            "profile"
                        )
                    ) {
                        screen = "home"
                    }
                    BackHandler(enabled = screen == "edit_profile" || screen == "alerts_privacy") {
                        screen = "profile"
                    }

                    when (screen) {
                        "opening" -> OpeningScreen(
                            onGetStarted = { navigate("register") },
                            onHaveAccount = { navigate("login") }
                        )

                        "register" -> RegisterScreen(
                            onSignedIn = {
                                authVm.consumeSignedIn()
                                screen = afterAuth()
                            },
                            onLogInTab = { navigate("login") }
                        )

                        "login" -> {
                            LaunchedEffect(authState.signedIn) {
                                if (authState.signedIn) {
                                    authVm.consumeSignedIn()
                                    screen = afterAuth()
                                }
                            }
                            LoginScreen(
                                isLoading = authState.loading,
                                errorMessage = authState.errorMessage,
                                onLogin = { email, password ->
                                    authVm.onEmail(email)
                                    authVm.onPassword(password)
                                    authVm.logIn()
                                },
                                onContinueAsGuest = authVm::continueAsGuest,
                                onSwitchToSignUp = { navigate("register") },
                                onForgotPassword = { email ->
                                    authVm.onEmail(email)
                                    authVm.sendPasswordReset()
                                },
                            )
                        }

                        "permissions" -> PermissionsScreen(
                            onContinue = { screen = "ready" },
                            onMaybeLater = { screen = "ready" },
                        )

                        "ready" -> ReadyScreen(
                            role = authState.role,
                            onStart = {
                                prefs.edit().putBoolean("onboarded", true).apply()
                                screen = "home"
                            },
                        )

                        "home" -> HomeScreen(
                            viewModel = homeVm,
                            onOpenNotifications = { screen = "notifications" },
                            onOpenReportForm = { screen = "report" },
                            onSelectReport = { report ->
                                selectedReport = report
                                screen = "report_detail"
                            },
                            onNavigateTab = ::goToTab
                        )

                        "notifications" -> {
                            val uid = homeState.currentUserId.ifBlank {
                                firebaseAuth.currentUser?.uid.orEmpty()
                            }
                            val rawNotifications = remember(homeState.allReports, uid, homeState.pendingSyncCount) {
                                buildNotificationsFromReports(
                                    allReports = homeState.allReports,
                                    currentUserId = uid,
                                    pendingSyncCount = homeState.pendingSyncCount
                                )
                            }
                            val notifications = remember(rawNotifications, readNotificationIds) {
                                rawNotifications.map { notif ->
                                    if (notif.id in readNotificationIds) notif.copy(isUnread = false) else notif
                                }
                            }

                            NotificationsScreen(
                                notifications = notifications,
                                onBack = { screen = "home" },
                                onNotificationClick = { clicked ->
                                    readNotificationIds = readNotificationIds + clicked.id
                                    val linkedReport = clicked.reportId?.let { id ->
                                        homeState.allReports.find { it.id == id }
                                    }
                                    if (linkedReport != null) {
                                        selectedReport = linkedReport
                                        screen = "report_detail"
                                    } else {
                                        screen = "home"
                                    }
                                },
                                onMarkAllRead = {
                                    readNotificationIds = readNotificationIds + notifications.map { it.id }
                                },
                                onExploreNearby = { screen = "home" }
                            )
                        }

                        "report_detail" -> {
                            val activeReport = selectedReport?.let { sel ->
                                homeState.allReports.find { it.id == sel.id } ?: sel
                            }

                            if (activeReport != null) {
                                val uid = homeState.currentUserId.ifBlank {
                                    firebaseAuth.currentUser?.uid.orEmpty()
                                }

                                ReportDetailScreen(
                                    report = activeReport,
                                    currentUserId = uid,
                                    onBack = { screen = "home" },
                                    onShare = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "AniMap Alert: ${activeReport.displayTitle} (${activeReport.severityLabel})"
                                            )
                                        }
                                        startActivity(Intent.createChooser(shareIntent, "Share report"))
                                    },
                                    onClaimTask = { report ->
                                        selectedReport = report.copy(
                                            claimedById = uid,
                                            status = "IN_PROGRESS"
                                        )
                                        if (report.id.isNotBlank() && uid.isNotBlank()) {
                                            firestore.collection("reports")
                                                .document(report.id)
                                                .update(
                                                    mapOf(
                                                        "claimedBy" to uid,
                                                        "status" to "IN_PROGRESS"
                                                    )
                                                )
                                                .addOnSuccessListener { homeVm.refresh() }
                                        }
                                    },
                                    onReleaseTask = { report ->
                                        selectedReport = report.copy(
                                            claimedById = null,
                                            status = "REPORTED"
                                        )
                                        if (report.id.isNotBlank()) {
                                            firestore.collection("reports")
                                                .document(report.id)
                                                .update(
                                                    mapOf(
                                                        "claimedBy" to null,
                                                        "status" to "REPORTED"
                                                    )
                                                )
                                                .addOnSuccessListener { homeVm.refresh() }
                                        }
                                    },
                                    onUpdateStatus = { report, action, note ->
                                        selectedReport = report.copy(status = action.name)
                                        if (report.id.isNotBlank()) {
                                            val updates = mutableMapOf<String, Any>(
                                                "status" to action.name
                                            )
                                            if (note.isNotBlank()) {
                                                updates["resolutionNote"] = note
                                            }
                                            firestore.collection("reports")
                                                .document(report.id)
                                                .update(updates)
                                                .addOnSuccessListener { homeVm.refresh() }
                                        }
                                        screen = "home"
                                    },
                                    onNavigateToLocation = ::launchGoogleMaps
                                )
                            } else {
                                LaunchedEffect(Unit) { screen = "home" }
                            }
                        }

                        "tasks" -> {
                            val uid = homeState.currentUserId.ifBlank {
                                firebaseAuth.currentUser?.uid.orEmpty()
                            }

                            MyTasksScreen(
                                allReports = homeState.allReports,
                                currentUserId = uid,
                                onSelectReport = { report ->
                                    selectedReport = report
                                    screen = "report_detail"
                                },
                                onQuickUpdateStatus = { report, action ->
                                    if (report.id.isNotBlank()) {
                                        firestore.collection("reports")
                                            .document(report.id)
                                            .update("status", action.name)
                                            .addOnSuccessListener { homeVm.refresh() }
                                    }
                                },
                                onReleaseTask = { report ->
                                    if (report.id.isNotBlank()) {
                                        firestore.collection("reports")
                                            .document(report.id)
                                            .update(
                                                mapOf(
                                                    "claimedBy" to null,
                                                    "status" to "REPORTED"
                                                )
                                            )
                                            .addOnSuccessListener { homeVm.refresh() }
                                    }
                                },
                                onNavigateToLocation = ::launchGoogleMaps,
                                onExploreNearby = { screen = "home" },
                                onOpenReportForm = { screen = "report" },
                                onNavigateTab = ::goToTab
                            )
                        }

                        "profile" -> {
                            val uid = homeState.currentUserId.ifBlank {
                                firebaseAuth.currentUser?.uid.orEmpty()
                            }
                            val userReportsCount = homeState.allReports.count { it.reporterId == uid }
                            val userRescuesCount = homeState.allReports.count {
                                it.claimedById == uid &&
                                        it.status.uppercase() in setOf("FED", "TREATED", "RESCUED", "RESOLVED")
                            }

                            val syncedProfileState = profileState.copy(
                                reportsCount = if (userReportsCount > 0) userReportsCount else profileState.reportsCount,
                                rescuesCount = if (userRescuesCount > 0) userRescuesCount else profileState.rescuesCount,
                                activeTasksCount = homeState.myTasksCount,
                                pendingSyncCount = homeState.pendingSyncCount,
                                lastSyncedLabel = homeState.lastUpdatedLabel
                            )

                            ProfileScreen(
                                state = syncedProfileState,
                                onOpenEditProfile = { screen = "edit_profile" },
                                onOpenAlertsPrivacy = { screen = "alerts_privacy" },
                                onSyncNow = {
                                    ReportOutbox.get(applicationContext).scheduleSync()
                                    homeVm.syncNow()
                                },
                                onLogout = {
                                    firebaseAuth.signOut()
                                    authVm.resetForm()
                                    screen = "opening"
                                },
                                onOpenReportForm = { screen = "report" },
                                onNavigateTab = ::goToTab
                            )
                        }

                        "edit_profile" -> {
                            EditProfileScreen(
                                state = profileState,
                                onBack = { screen = "profile" },
                                onSave = { updated ->
                                    profileState = updated
                                    prefs.edit()
                                        .putString("user_name", updated.fullName)
                                        .apply()
                                    screen = "profile"
                                }
                            )
                        }

                        "alerts_privacy" -> {
                            AlertsPrivacyScreen(
                                state = profileState,
                                onBack = { screen = "profile" },
                                onSave = { updated ->
                                    profileState = updated
                                    prefs.edit()
                                        .putInt("alert_radius_km", updated.alertRadiusKm)
                                        .putBoolean("critical_alerts_only", updated.criticalAlertsOnly)
                                        .putBoolean("updates_on_my_reports", updated.updatesOnMyReports)
                                        .putBoolean("approx_location_public", updated.approximateLocationPublic)
                                        .apply()
                                    screen = "profile"
                                }
                            )
                        }

                        "map" -> MapScreen(
                            onNavigateTab = ::goToTab,
                            onOpenReportForm = { screen = "report" },
                            onViewDetails = { screen = "report_detail" },
                        )

                        "report" -> ReportFlowScreen(
                            onClose = { screen = "home" },
                            onViewTasks = { screen = "tasks" },
                        )
                    }

                    // Translucent Cream scrim behind the phone's status bar so icons stay readable while scrolling
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .background(Cream.copy(alpha = 0.88f))
                    )
                }
            }
        }
    }
}