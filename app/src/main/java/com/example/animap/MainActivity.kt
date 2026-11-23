package com.example.animap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.animap.ui.auth.RegisterScreen
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.theme.AniMapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AniMapTheme {
                var screen by rememberSaveable { mutableStateOf("opening") }

                BackHandler(enabled = screen != "opening") { screen = "opening" }

                when (screen) {
                    "opening" -> OpeningScreen(
                        onGetStarted = { screen = "register" },
                        onHaveAccount = { screen = "register" } // change to "login" later
                    )
                    "register" -> RegisterScreen(
                        onSignedIn = { screen = "home" },
                        onLogInTab = { /* TODO: screen = "login" */ }
                    )
                    "home" -> {
                        // TODO: your map / home screen
                    }
                }
            }
        }
    }
}