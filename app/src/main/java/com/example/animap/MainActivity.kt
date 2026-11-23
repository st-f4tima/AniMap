package com.example.animap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.ui.auth.AuthViewModel
import com.example.animap.ui.auth.LoginScreen
import com.example.animap.ui.auth.RegisterScreen
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.theme.AniMapTheme
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AniMapTheme {
                // Skip auth if a Firebase session (including a guest) already exists.
                var screen by rememberSaveable {
                    mutableStateOf(
                        if (FirebaseAuth.getInstance().currentUser != null) "home" else "opening"
                    )
                }

                // Same instance is shared with RegisterScreen if it also calls viewModel()
                // from this activity.
                val authVm: AuthViewModel = viewModel()
                val authState by authVm.state.collectAsState()

                fun navigate(to: String) {
                    authVm.resetForm()
                    screen = to
                }

                // Back goes to "opening" only from the auth screens. From "home" it exits the app.
                BackHandler(enabled = screen == "register" || screen == "login") {
                    navigate("opening")
                }

                when (screen) {
                    "opening" -> OpeningScreen(
                        onGetStarted = { navigate("register") },
                        onHaveAccount = { navigate("login") }
                    )

                    "register" -> RegisterScreen(
                        onSignedIn = {
                            authVm.consumeSignedIn()
                            screen = "home"
                        },
                        onLogInTab = { navigate("login") }
                    )

                    "login" -> {
                        LaunchedEffect(authState.signedIn) {
                            if (authState.signedIn) {
                                authVm.consumeSignedIn()
                                screen = "home"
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

                    "home" -> {
                        // TODO: your map / home screen
                    }
                }
            }
        }
    }
}