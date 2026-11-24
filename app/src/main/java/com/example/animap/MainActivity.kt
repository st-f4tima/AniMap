package com.example.animap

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
import com.example.animap.ui.home.HomeScreen
import com.example.animap.ui.map.MapScreen
import com.example.animap.ui.onboarding.PermissionsScreen
import com.example.animap.ui.onboarding.ReadyScreen
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.report.flow.ReportFlowScreen
import com.example.animap.ui.theme.AniMapTheme
import com.google.firebase.auth.FirebaseAuth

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
                        onOpenNotifications = { screen = "notifications" },
                        onOpenReportForm = { screen = "report" },
                        onSelectReport = { report ->
                            selectedReport = report
                            screen = "report_detail"
                        },
                        onNavigateTab = ::goToTab
                    )

                    "map" -> MapScreen(
                        onNavigateTab = ::goToTab,
                        onOpenReportForm = { screen = "report" },
                        onViewDetails = { screen = "report_detail" }, // wire the report id in later
                    )

                    "report" -> ReportFlowScreen(
                        onClose = { screen = "home" },
                        onViewTasks = { screen = "home" }, // point at your My Tasks screen when it exists
                    )
                }
            }
        }
    }
}