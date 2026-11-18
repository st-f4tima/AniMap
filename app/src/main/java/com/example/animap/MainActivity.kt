package com.example.animap

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.animap.ui.opening.OpeningScreen
import com.example.animap.ui.theme.AniMapTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AniMapTheme {
                OpeningScreen(onGetStarted = { /* navigation comes later */ })
            }
        }
    }
}