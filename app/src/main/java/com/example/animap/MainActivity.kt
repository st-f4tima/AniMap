package com.example.animap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.data.model.Report
import com.example.animap.data.outbox.ReportOutbox
import com.example.animap.ui.auth.AuthViewModel
import com.example.animap.ui.auth.LoginScreen
import com.example.animap.ui.auth.RegisterScreen
import com.example.animap.ui.detail.ReportDetailScreen
import com.example.animap.ui.home.HomeScreen
import com.example.animap.ui.home.HomeViewModel
import com.example.animap.ui.map.MapScreen
import com.example.animap.ui.onboarding.PermissionsScreen
import com.example.animap.ui.onboarding.ReadyScreen
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.profile.ProfileScreen
import com.example.animap.ui.profile.ProfileUiState
import com.example.animap.ui.profile.UserRole
import com.example.animap.ui.report.flow.ReportFlowScreen
import com.example.animap.ui.tasks.MyTasksScreen
import com.example.animap.ui.theme.AniMapTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Retry any leftover reports after an app update or reboot
        ReportOutbox.get(applicationContext).scheduleSync()

        setContent {
            AniMapTheme {
                val prefs = remember { getSharedPreferences("animap", MODE_PRIVATE) }
                fun afterAuth() = if (prefs.getBoolean("onboarded", false)) "home" else "permissions"

                var screen by rememberSaveable {
                    mutableStateOf(
                        if (FirebaseAuth.getInstance().currentUser != null) afterAuth() else "opening"
                    )
                }

                // Holds the selected report when navigating to a detail view
                var selectedReport by remember { mutableStateOf<Report?>(null) }

                val authVm: AuthViewModel = viewModel()
                val authState by authVm.state.collectAsState()

                // Shared HomeViewModel so Home, ReportDetail, and Profile stay synced
                val homeVm: HomeViewModel = viewModel()
                val homeState by homeVm.uiState.collectAsState()

                val firebaseAuth = remember { FirebaseAuth.getInstance() }
                val firestore = remember { FirebaseFirestore.getInstance() }

                // Profile UI state backed by SharedPreferences & FirebaseAuth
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

                // Back goes to "opening" from auth screens, or back to "home" from home sub-screens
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
                                        status = "CLAIMED"
                                    )
                                    if (report.id.isNotBlank() && uid.isNotBlank()) {
                                        firestore.collection("reports")
                                            .document(report.id)
                                            .update(
                                                mapOf(
                                                    "claimedBy" to uid,
                                                    "status" to "CLAIMED"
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
                                onNavigateToLocation = { report ->
                                    val uri = Uri.parse(
                                        "google.navigation:q=${report.lat},${report.lng}"
                                    )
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
                            onNavigateToLocation = { report ->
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
                            },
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
                            fullName = firebaseAuth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                                ?: profileState.fullName,
                            email = firebaseAuth.currentUser?.email?.takeIf { it.isNotBlank() }
                                ?: profileState.email,
                            reportsCount = if (userReportsCount > 0) userReportsCount else profileState.reportsCount,
                            rescuesCount = if (userRescuesCount > 0) userRescuesCount else profileState.rescuesCount,
                            activeTasksCount = homeState.myTasksCount,
                            pendingSyncCount = homeState.pendingSyncCount,
                            lastSyncedLabel = homeState.lastUpdatedLabel
                        )

                        ProfileScreen(
                            state = syncedProfileState,
                            onRoleChanged = { newRole ->
                                profileState = profileState.copy(role = newRole)
                                prefs.edit().putString("user_role", newRole.label).apply()
                            },
                            onAlertRadiusChanged = { radius ->
                                profileState = profileState.copy(alertRadiusKm = radius)
                                prefs.edit().putInt("alert_radius_km", radius).apply()
                            },
                            onCriticalAlertsToggled = { enabled ->
                                profileState = profileState.copy(criticalAlertsOnly = enabled)
                                prefs.edit().putBoolean("critical_alerts_only", enabled).apply()
                            },
                            onUpdatesOnReportsToggled = { enabled ->
                                profileState = profileState.copy(updatesOnMyReports = enabled)
                                prefs.edit().putBoolean("updates_on_my_reports", enabled).apply()
                            },
                            onApproximateLocationToggled = { enabled ->
                                profileState = profileState.copy(approximateLocationPublic = enabled)
                                prefs.edit().putBoolean("approx_location_public", enabled).apply()
                            },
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

                    "map" -> MapScreen(
                        onNavigateTab = ::goToTab,
                        onOpenReportForm = { screen = "report" },
                        onViewDetails = { screen = "report_detail" },
                    )

                    "report" -> ReportFlowScreen(
                        onClose = { screen = "home" },
                        onViewTasks = { screen = "home" },
                    )
                }
            }
        }
    }
}