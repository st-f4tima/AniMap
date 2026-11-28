package com.example.animap.ui.theme

import androidx.compose.ui.graphics.Color

// ---------- Surfaces & Outlines ----------
val Cream = Color(0xFFFCF5EE)
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceLow = Color(0xFFFAEFE3)
val SurfaceMid = Color(0xFFF6EBDD)
val SurfaceHigh = Color(0xFFF3E6D6)      // Tab tracks & elevated warm cards
val OutlineSoft = Color(0xFFE3D2BB)      // Card borders & inactive step bars
val OutlineBrown = Color(0xFF8A7766)

// ---------- Primary Blue / Teal (unchanged + deep tonal step) ----------
val BrandTeal = Color(0xFF66BBB6)
val BrandTealDark = Color(0xFF4A9993)
val BrandTealDeep = Color(0xFF266D69)    // Accessible on Cream & White for links/chips
val BrandTealTint = Color(0xFFCFEEEB)

// ---------- Secondary Warm Accents (kept for onboarding & urgency) ----------
val BrandOrange = Color(0xFFEE7F2D)
val BrandOrangeDark = Color(0xFFC4621A)

val BrandAmber = Color(0xFFEEC45E)
val BrandAmberDark = Color(0xFFC79D3B)
val BrandYellow = BrandAmber

val BrandSand = Color(0xFFE9CCAE)
val BrandSandDark = Color(0xFFBBA88F)

// ---------- Typography & Links ----------
val InkBrown = Color(0xFF2B1D14)
val InkBrownSoft = Color(0xFF5C4D40)
val InkMuted = Color(0xFF7A6555)
val BrandLink = BrandTealDeep            // Blue-teal links for the main app
val LinkOrange = Color(0xFFB4501A)       // Warm link kept for auth/onboarding

// ---------- Semantic Status ----------
val SuccessGreen = Color(0xFF1E6B3E)
val SuccessGreenTint = Color(0xFFD9F0DF)
val Success = SuccessGreen
val SuccessContainer = SuccessGreenTint

val Warning = Color(0xFF8A5A00)
val WarningContainer = Color(0xFFFFE7B0)

val ErrorRed = Color(0xFFC0262D)
val ErrorRedTint = Color(0xFFFBE9E9)
val ErrorContainer = ErrorRedTint

val Critical = Color(0xFF7A0A1F)
val CriticalContainer = Color(0xFFFFD9DE)