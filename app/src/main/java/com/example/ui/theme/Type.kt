package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Downloadable Google Font provider using official Google Play Services certificates.
 * No font file is bundled in the APK.
 */
private val googleFontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

private val googleSansFlexFont = GoogleFont("Google Sans Flex")
private val robotoFlexFont = GoogleFont("Roboto Flex")

/**
 * Primary family "Google Sans Flex" (weights 400, 500, 600), with "Roboto Flex"
 * (weights 400, 500, 600) fallback when unavailable, then platform sans-serif.
 * Never blocks or crashes offline.
 */
val GoogleSansFontFamily: FontFamily = FontFamily(
    Font(googleFont = googleSansFlexFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = googleSansFlexFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = googleSansFlexFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
    Font(googleFont = robotoFlexFont, fontProvider = googleFontProvider, weight = FontWeight.Normal),
    Font(googleFont = robotoFlexFont, fontProvider = googleFontProvider, weight = FontWeight.Medium),
    Font(googleFont = robotoFlexFont, fontProvider = googleFontProvider, weight = FontWeight.SemiBold),
)

/**
 * Active font family provided by [CalculatorTheme] so displays and keys update instantly
 * when switching between the downloadable app font and the device's system font.
 */
val LocalAppFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

/**
 * Calm "Compact Expressive" typography scale:
 * - Large top app bar title: 30sp, weight 500
 * - Section headers: 13sp, weight 500 (applied with primary color)
 * - Titles: 16sp, weight 500
 * - Body / supporting: 14sp, weight 400
 * - Buttons / chips / tabs: 13sp, weight 500
 * - Captions: 12sp minimum, weight 400
 * - Max weight 600, no wide letter spacing, no ALL CAPS.
 */
fun calculatorTypography(fontFamily: FontFamily): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 56.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 40.sp,
        lineHeight = 48.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )
)

val GoogleSansTypography: Typography = calculatorTypography(GoogleSansFontFamily)
val SystemTypography: Typography = calculatorTypography(FontFamily.SansSerif)
