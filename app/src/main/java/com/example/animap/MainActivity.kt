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
import androidx.compose.runtime.DisposableEffect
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
import com.example.animap.ui.auth.Role
import com.example.animap.ui.detail.ReportDetailScreen
import com.example.animap.ui.home.AppNotification
import com.example.animap.ui.home.HomeScreen
import com.example.animap.ui.home.HomeViewModel
import com.example.animap.ui.home.NotificationCategory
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.concurrent.TimeUnit

private data class PrivatePinInfo(
    val lat: Double,
    val lng: Double,
    val addressNote: String? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
                    var remoteNotifications by remember { mutableStateOf<List<AppNotification>>(emptyList()) }

                    val authVm: AuthViewModel = viewModel()
                    val authState by authVm.state.collectAsState()

                    val homeVm: HomeViewModel = viewModel()
                    val homeState by homeVm.uiState.collectAsState()

                    val firebaseAuth = remember { FirebaseAuth.getInstance() }
                    val firestore = remember { FirebaseFirestore.getInstance() }

                    val currentUser = firebaseAuth.currentUser
                    val activeUid = homeState.currentUserId.ifBlank { currentUser?.uid.orEmpty() }

                    var profileState by remember {
                        mutableStateOf(
                            ProfileUiState(
                                fullName = currentUser?.displayName.orEmpty(),
                                email = currentUser?.email.orEmpty(),
                                role = UserRole.REPORTER,
                            )
                        )
                    }

                    // Apply loaded profile right after AuthViewModel finishes sign-up / login
                    LaunchedEffect(authState.loadedProfile) {
                        val loaded = authState.loadedProfile ?: return@LaunchedEffect
                        profileState = profileState.copy(
                            fullName = loaded.displayName.ifBlank { profileState.fullName },
                            email = loaded.email.ifBlank { profileState.email },
                            role = if (loaded.role == Role.VOLUNTEER) UserRole.VOLUNTEER else UserRole.REPORTER,
                        )
                    }

                    // Live Firestore listeners for users/{uid}, users/{uid}/preferences/settings, and notifications/{uid}/items
                    DisposableEffect(activeUid) {
                        if (activeUid.isBlank()) {
                            remoteNotifications = emptyList()
                            profileState = ProfileUiState()
                            onDispose { }
                        } else {
                            val authUser = firebaseAuth.currentUser
                            profileState = profileState.copy(
                                fullName = profileState.fullName.ifBlank { authUser?.displayName.orEmpty() },
                                email = profileState.email.ifBlank { authUser?.email.orEmpty() },
                            )

                            val userReg = firestore.collection("users").document(activeUid)
                                .addSnapshotListener { snap, _ ->
                                    if (snap != null && snap.exists()) {
                                        val remoteName = snap.getString("displayName")
                                            ?: snap.getString("fullName")
                                        val remoteEmail = snap.getString("email")
                                        val remoteRole = snap.getString("role")
                                        profileState = profileState.copy(
                                            fullName = remoteName?.takeIf { it.isNotBlank() }
                                                ?: authUser?.displayName.orEmpty(),
                                            email = remoteEmail?.takeIf { it.isNotBlank() }
                                                ?: authUser?.email.orEmpty(),
                                            role = if (remoteRole.equals("volunteer", true)) {
                                                UserRole.VOLUNTEER
                                            } else {
                                                UserRole.REPORTER
                                            },
                                        )
                                    }
                                }

                            val prefReg = firestore.collection("users").document(activeUid)
                                .collection("preferences").document("settings")
                                .addSnapshotListener { snap, _ ->
                                    if (snap != null && snap.exists()) {
                                        profileState = profileState.copy(
                                            alertRadiusKm = (snap.getLong("alertRadiusKm") ?: 2L).toInt(),
                                            criticalAlertsOnly = snap.getBoolean("criticalAlertsOnly") ?: false,
                                            updatesOnMyReports = snap.getBoolean("updatesOnMyReports") ?: true,
                                            approximateLocationPublic = snap.getBoolean("approximateLocationPublic") ?: true,
                                        )
                                    }
                                }

                            val notifReg = firestore.collection("notifications").document(activeUid)
                                .collection("items")
                                .orderBy("createdAt", Query.Direction.DESCENDING)
                                .addSnapshotListener { snap, _ ->
                                    if (snap != null) {
                                        remoteNotifications = snap.documents.map { doc ->
                                            val cat = when (doc.getString("category")) {
                                                "CLAIM_UPDATE" -> NotificationCategory.CLAIM_UPDATE
                                                "CRITICAL_NEARBY" -> NotificationCategory.CRITICAL_NEARBY
                                                "RESOLVED_OUTCOME" -> NotificationCategory.RESOLVED_OUTCOME
                                                else -> NotificationCategory.CLAIM_UPDATE
                                            }
                                            AppNotification(
                                                id = doc.id,
                                                title = doc.getString("title") ?: "Report update",
                                                body = doc.getString("body") ?: "",
                                                timeLabel = formatRelativeNotifTime(doc.getTimestamp("createdAt")),
                                                category = cat,
                                                reportId = doc.getString("reportId"),
                                                isUnread = !(doc.getBoolean("read") ?: false),
                                                isOwnReportUpdate = doc.getBoolean("isOwnReportUpdate") ?: true,
                                            )
                                        }
                                    }
                                }

                            onDispose {
                                userReg.remove()
                                prefReg.remove()
                                notifReg.remove()
                            }
                        }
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

                    fun launchGoogleMapsCoords(lat: Double, lng: Double) {
                        val uri = Uri.parse("google.navigation:q=$lat,$lng")
                        val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                            setPackage("com.google.android.apps.maps")
                        }
                        if (mapIntent.resolveActivity(packageManager) != null) {
                            startActivity(mapIntent)
                        } else {
                            startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://maps.google.com/?q=$lat,$lng")
                                )
                            )
                        }
                    }

                    fun launchGoogleMaps(report: Report) {
                        launchGoogleMapsCoords(report.lat, report.lng)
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
                            vm = authVm,
                            onSignedIn = {
                                authVm.consumeSignedIn()
                                homeVm.refresh()
                                screen = afterAuth()
                            },
                            onLogInTab = { navigate("login") }
                        )

                        "login" -> {
                            LaunchedEffect(authState.signedIn) {
                                if (authState.signedIn) {
                                    authVm.consumeSignedIn()
                                    homeVm.refresh()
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
                            val fallbackNotifications = remember(homeState.allReports, activeUid, homeState.pendingSyncCount) {
                                buildNotificationsFromReports(
                                    allReports = homeState.allReports,
                                    currentUserId = activeUid,
                                    pendingSyncCount = homeState.pendingSyncCount
                                )
                            }
                            val combined = remember(remoteNotifications, fallbackNotifications, readNotificationIds) {
                                val source = if (remoteNotifications.isNotEmpty()) remoteNotifications else fallbackNotifications
                                source.map { notif ->
                                    if (notif.id in readNotificationIds) notif.copy(isUnread = false) else notif
                                }
                            }

                            NotificationsScreen(
                                notifications = combined,
                                onBack = { screen = "home" },
                                onNotificationClick = { clicked ->
                                    readNotificationIds = readNotificationIds + clicked.id
                                    if (activeUid.isNotBlank() && remoteNotifications.any { it.id == clicked.id }) {
                                        firestore.collection("notifications").document(activeUid)
                                            .collection("items").document(clicked.id)
                                            .update("read", true)
                                    }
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
                                    readNotificationIds = readNotificationIds + combined.map { it.id }
                                    if (activeUid.isNotBlank() && remoteNotifications.isNotEmpty()) {
                                        val batch = firestore.batch()
                                        remoteNotifications.filter { it.isUnread }.forEach { item ->
                                            val ref = firestore.collection("notifications").document(activeUid)
                                                .collection("items").document(item.id)
                                            batch.update(ref, "read", true)
                                        }
                                        batch.commit()
                                    }
                                },
                                onExploreNearby = { screen = "home" }
                            )
                        }

                        "report_detail" -> {
                            val activeReport = selectedReport?.let { sel ->
                                homeState.allReports.find { it.id == sel.id } ?: sel
                            }

                            if (activeReport != null) {
                                val canReadExact = activeUid.isNotBlank() &&
                                        (activeReport.reporterId == activeUid || activeReport.claimedById == activeUid)

                                var privatePin by remember(activeReport.id, canReadExact) {
                                    mutableStateOf<PrivatePinInfo?>(null)
                                }

                                LaunchedEffect(activeReport.id, canReadExact) {
                                    privatePin = if (!canReadExact || activeReport.id.isBlank()) {
                                        null
                                    } else {
                                        runCatching {
                                            val snap = firestore.collection("reports")
                                                .document(activeReport.id)
                                                .collection("private")
                                                .document("exact")
                                                .get()
                                                .await()
                                            val lat = snap.getDouble("lat")
                                            val lng = snap.getDouble("lng")
                                            if (lat != null && lng != null) {
                                                PrivatePinInfo(
                                                    lat = lat,
                                                    lng = lng,
                                                    addressNote = snap.getString("addressNote")
                                                )
                                            } else null
                                        }.getOrNull()
                                    }
                                }

                                val exactAddressLabel = remember(privatePin) {
                                    privatePin?.let { pin ->
                                        pin.addressNote?.takeIf { it.isNotBlank() }
                                            ?: String.format(Locale.US, "Exact pin (%.5f, %.5f)", pin.lat, pin.lng)
                                    }
                                }

                                ReportDetailScreen(
                                    report = activeReport,
                                    currentUserId = activeUid,
                                    exactAddress = exactAddressLabel,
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
                                            claimedById = activeUid,
                                            status = "IN_PROGRESS"
                                        )
                                        if (report.id.isNotBlank() && activeUid.isNotBlank()) {
                                            val reportRef = firestore.collection("reports").document(report.id)
                                            val batch = firestore.batch()
                                            batch.update(
                                                reportRef,
                                                mapOf(
                                                    "claimedBy" to activeUid,
                                                    "status" to "IN_PROGRESS"
                                                )
                                            )
                                            batch.set(
                                                reportRef.collection("history").document(),
                                                mapOf(
                                                    "action" to "CLAIMED",
                                                    "actorUid" to activeUid,
                                                    "note" to "Volunteer claimed report",
                                                    "createdAt" to FieldValue.serverTimestamp()
                                                )
                                            )
                                            if (report.reporterId.isNotBlank() && report.reporterId != activeUid) {
                                                val volunteerLabel = profileState.fullName.ifBlank { "A volunteer" }
                                                val notifRef = firestore.collection("notifications")
                                                    .document(report.reporterId)
                                                    .collection("items")
                                                    .document()
                                                batch.set(
                                                    notifRef,
                                                    mapOf(
                                                        "title" to "A volunteer claimed your report",
                                                        "body" to "$volunteerLabel is helping with \"${report.displayTitle}\".",
                                                        "category" to "CLAIM_UPDATE",
                                                        "reportId" to report.id,
                                                        "read" to false,
                                                        "isOwnReportUpdate" to true,
                                                        "createdAt" to FieldValue.serverTimestamp()
                                                    )
                                                )
                                            }
                                            batch.commit().addOnSuccessListener { homeVm.refresh() }
                                        }
                                    },
                                    onReleaseTask = { report ->
                                        selectedReport = report.copy(
                                            claimedById = null,
                                            status = "REPORTED"
                                        )
                                        if (report.id.isNotBlank()) {
                                            val reportRef = firestore.collection("reports").document(report.id)
                                            val batch = firestore.batch()
                                            batch.update(
                                                reportRef,
                                                mapOf(
                                                    "claimedBy" to null,
                                                    "status" to "REPORTED"
                                                )
                                            )
                                            batch.set(
                                                reportRef.collection("history").document(),
                                                mapOf(
                                                    "action" to "RELEASED",
                                                    "actorUid" to activeUid,
                                                    "note" to "Volunteer released task",
                                                    "createdAt" to FieldValue.serverTimestamp()
                                                )
                                            )
                                            batch.commit().addOnSuccessListener { homeVm.refresh() }
                                        }
                                    },
                                    onUpdateStatus = { report, action, note ->
                                        selectedReport = report.copy(status = action.name)
                                        if (report.id.isNotBlank()) {
                                            val reportRef = firestore.collection("reports").document(report.id)
                                            val updates = mutableMapOf<String, Any>(
                                                "status" to action.name
                                            )
                                            if (note.isNotBlank()) {
                                                updates["resolutionNote"] = note
                                            }
                                            val batch = firestore.batch()
                                            batch.update(reportRef, updates)
                                            batch.set(
                                                reportRef.collection("history").document(),
                                                mapOf(
                                                    "action" to action.name,
                                                    "actorUid" to activeUid,
                                                    "note" to note.trim(),
                                                    "createdAt" to FieldValue.serverTimestamp()
                                                )
                                            )
                                            if (report.reporterId.isNotBlank() && report.reporterId != activeUid) {
                                                val notifRef = firestore.collection("notifications")
                                                    .document(report.reporterId)
                                                    .collection("items")
                                                    .document()
                                                batch.set(
                                                    notifRef,
                                                    mapOf(
                                                        "title" to "Your report was marked ${action.label.lowercase()}",
                                                        "body" to (note.takeIf { it.isNotBlank() }
                                                            ?: "Update on \"${report.displayTitle}\"."),
                                                        "category" to "RESOLVED_OUTCOME",
                                                        "reportId" to report.id,
                                                        "read" to false,
                                                        "isOwnReportUpdate" to true,
                                                        "createdAt" to FieldValue.serverTimestamp()
                                                    )
                                                )
                                            }
                                            batch.commit().addOnSuccessListener { homeVm.refresh() }
                                        }
                                        screen = "home"
                                    },
                                    onNavigateToLocation = { r ->
                                        val pin = privatePin
                                        if (pin != null) {
                                            launchGoogleMapsCoords(pin.lat, pin.lng)
                                        } else {
                                            launchGoogleMaps(r)
                                        }
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { screen = "home" }
                            }
                        }

                        "tasks" -> {
                            MyTasksScreen(
                                allReports = homeState.allReports,
                                currentUserId = activeUid,
                                onSelectReport = { report ->
                                    selectedReport = report
                                    screen = "report_detail"
                                },
                                onQuickUpdateStatus = { report, action ->
                                    if (report.id.isNotBlank()) {
                                        val reportRef = firestore.collection("reports").document(report.id)
                                        val batch = firestore.batch()
                                        batch.update(reportRef, "status", action.name)
                                        batch.set(
                                            reportRef.collection("history").document(),
                                            mapOf(
                                                "action" to action.name,
                                                "actorUid" to activeUid,
                                                "note" to "Quick update from My Tasks",
                                                "createdAt" to FieldValue.serverTimestamp()
                                            )
                                        )
                                        batch.commit().addOnSuccessListener { homeVm.refresh() }
                                    }
                                },
                                onReleaseTask = { report ->
                                    if (report.id.isNotBlank()) {
                                        val reportRef = firestore.collection("reports").document(report.id)
                                        val batch = firestore.batch()
                                        batch.update(
                                            reportRef,
                                            mapOf(
                                                "claimedBy" to null,
                                                "status" to "REPORTED"
                                            )
                                        )
                                        batch.set(
                                            reportRef.collection("history").document(),
                                            mapOf(
                                                "action" to "RELEASED",
                                                "actorUid" to activeUid,
                                                "note" to "Released from My Tasks",
                                                "createdAt" to FieldValue.serverTimestamp()
                                            )
                                        )
                                        batch.commit().addOnSuccessListener { homeVm.refresh() }
                                    }
                                },
                                onNavigateToLocation = { report ->
                                    if (report.id.isNotBlank() && activeUid.isNotBlank()) {
                                        firestore.collection("reports")
                                            .document(report.id)
                                            .collection("private")
                                            .document("exact")
                                            .get()
                                            .addOnSuccessListener { snap ->
                                                val lat = snap.getDouble("lat")
                                                val lng = snap.getDouble("lng")
                                                if (lat != null && lng != null) {
                                                    launchGoogleMapsCoords(lat, lng)
                                                } else {
                                                    launchGoogleMaps(report)
                                                }
                                            }
                                            .addOnFailureListener { launchGoogleMaps(report) }
                                    } else {
                                        launchGoogleMaps(report)
                                    }
                                },
                                onExploreNearby = { screen = "home" },
                                onOpenReportForm = { screen = "report" },
                                onNavigateTab = ::goToTab
                            )
                        }

                        "profile" -> {
                            val userReportsCount = homeState.allReports.count { it.reporterId == activeUid }
                            val userRescuesCount = homeState.allReports.count {
                                it.claimedById == activeUid &&
                                        it.status.uppercase() in setOf("FED", "TREATED", "RESCUED", "RESOLVED")
                            }

                            val syncedProfileState = profileState.copy(
                                reportsCount = userReportsCount,
                                rescuesCount = userRescuesCount,
                                activeTasksCount = homeState.myTasksCount,
                                pendingSyncCount = homeState.pendingSyncCount,
                                lastSyncedLabel = homeState.lastUpdatedLabel
                            )

                            ProfileScreen(
                                state = syncedProfileState,
                                onOpenEditProfile = { screen = "edit_profile" },
                                onOpenAlertsPrivacy = { screen = "alerts_privacy" },
                                onRoleChanged = { newRole ->
                                    profileState = profileState.copy(role = newRole)
                                    val roleValue = if (newRole == UserRole.VOLUNTEER) "volunteer" else "reporter"
                                    authVm.onRole(if (newRole == UserRole.VOLUNTEER) Role.VOLUNTEER else Role.REPORTER)
                                    if (activeUid.isNotBlank()) {
                                        firestore.collection("users").document(activeUid)
                                            .set(
                                                mapOf(
                                                    "role" to roleValue,
                                                    "updatedAt" to FieldValue.serverTimestamp(),
                                                ),
                                                SetOptions.merge(),
                                            )
                                    }
                                },
                                onSyncNow = {
                                    ReportOutbox.get(applicationContext).scheduleSync()
                                    homeVm.syncNow()
                                },
                                onLogout = {
                                    firebaseAuth.signOut()
                                    authVm.resetForm()
                                    profileState = ProfileUiState()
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
                                    firebaseAuth.currentUser?.updateProfile(
                                        UserProfileChangeRequest.Builder()
                                            .setDisplayName(updated.fullName)
                                            .build()
                                    )
                                    if (activeUid.isNotBlank()) {
                                        firestore.collection("users").document(activeUid)
                                            .set(
                                                mapOf(
                                                    "displayName" to updated.fullName,
                                                    "updatedAt" to FieldValue.serverTimestamp(),
                                                ),
                                                SetOptions.merge(),
                                            )
                                    }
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
                                    if (activeUid.isNotBlank()) {
                                        firestore.collection("users").document(activeUid)
                                            .collection("preferences").document("settings")
                                            .set(
                                                mapOf(
                                                    "alertRadiusKm" to updated.alertRadiusKm,
                                                    "criticalAlertsOnly" to updated.criticalAlertsOnly,
                                                    "updatesOnMyReports" to updated.updatesOnMyReports,
                                                    "approximateLocationPublic" to updated.approximateLocationPublic,
                                                    "updatedAt" to FieldValue.serverTimestamp(),
                                                ),
                                                SetOptions.merge(),
                                            )
                                    }
                                    screen = "profile"
                                }
                            )
                        }

                        "map" -> MapScreen(
                            onNavigateTab = ::goToTab,
                            onOpenReportForm = { screen = "report" },
                            onViewDetails = { reportId ->
                                selectedReport = homeState.allReports.find { it.id == reportId }
                                if (selectedReport != null) {
                                    screen = "report_detail"
                                }
                            },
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

private fun formatRelativeNotifTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMillis = System.currentTimeMillis() - timestamp.toDate().time
    if (diffMillis < 60_000L) return "Just now"
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis)
    if (minutes < 60) return "$minutes min ago"
    val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
    if (hours < 24) return "$hours h ago"
    val days = TimeUnit.MILLISECONDS.toDays(diffMillis)
    return "$days d ago"
}