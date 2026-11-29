package com.example.animap.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.animap.R

// Reserved exclusively for the opening / splash screen
val OpeningFontFamily = FontFamily(
    Font(R.font.otomanopee_one_regular, FontWeight.Normal)
)

// Used for headings, titles, and buttons
val TitleFontFamily = FontFamily(
    Font(R.font.winky_sans_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.winky_sans_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.winky_sans_semi_bold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.winky_sans_semi_bold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.winky_sans_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.winky_sans_bold_italic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.winky_sans_extra_bold, FontWeight.ExtraBold, FontStyle.Normal),
    Font(R.font.winky_sans_extra_bold_italic, FontWeight.ExtraBold, FontStyle.Italic),
)

// Used for body text and small captions
val BodyFontFamily = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.nunito_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.nunito_semi_bold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.nunito_semi_bold_italic, FontWeight.SemiBold, FontStyle.Italic),
    Font(R.font.nunito_bold, FontWeight.Bold, FontStyle.Normal),
    Font(R.font.nunito_bold_italic, FontWeight.Bold, FontStyle.Italic),
    Font(R.font.nunito_extra_bold, FontWeight.ExtraBold, FontStyle.Normal),
    Font(R.font.nunito_extra_bold_italic, FontWeight.ExtraBold, FontStyle.Italic),
)

val Typography = Typography(
    // Opening / hero display styles (Otomanopee One - Regular)
    displayLarge = TextStyle(fontFamily = OpeningFontFamily, fontWeight = FontWeight.Normal, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = 0.sp),
    displayMedium = TextStyle(fontFamily = OpeningFontFamily, fontWeight = FontWeight.Normal, fontSize = 38.sp, lineHeight = 46.sp, letterSpacing = 0.sp),
    displaySmall = TextStyle(fontFamily = OpeningFontFamily, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 42.sp, letterSpacing = 0.sp),

    // Headings (Winky Sans - Bold)
    headlineLarge = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.sp),
    headlineMedium = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp, letterSpacing = 0.sp),
    headlineSmall = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),

    // Titles (Winky Sans - SemiBold)
    titleLarge = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = 0.sp),
    titleMedium = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),

    // Body copy (Nunito - Regular)
    bodyLarge = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.3.sp),
    bodyMedium = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.2.sp),
    bodySmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp),

    // Buttons & controls (Winky Sans - Regular) + small helper labels (Nunito - Medium)
    labelLarge = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = TitleFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontFamily = BodyFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
)