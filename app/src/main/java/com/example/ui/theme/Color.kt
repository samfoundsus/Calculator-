package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Clean expressive Material 3 fallback palette (used on Android 8–11 and when Dynamic Color is off).
// Carefully calibrated to preserve distinct semantic roles:
// - primaryContainer: AC key
// - secondaryContainer: Operator keys (( ), %, ÷, ×, −, +)
// - tertiaryContainer: Equals (=) key
// - surfaceContainerHigh / surfaceContainerHighest: Display area & digit keys

val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF0B57D0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FD),       // Crisp cobalt tint for AC
    onPrimaryContainer = Color(0xFF041E49),

    secondary = Color(0xFF3E5F90),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC2E7FF),     // Expressive sky-blue for operators
    onSecondaryContainer = Color(0xFF001D35),

    tertiary = Color(0xFF006C51),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4EED0),      // Mint-sage accent for '=' key
    onTertiaryContainer = Color(0xFF072711),

    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),

    background = Color(0xFFF8F9FD),
    onBackground = Color(0xFF1A1C1E),

    surface = Color(0xFFF8F9FD),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE1E5EE),
    onSurfaceVariant = Color(0xFF44474F),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F5FA),
    surfaceContainer = Color(0xFFECF0F7),
    surfaceContainerHigh = Color(0xFFE5EBF4),
    surfaceContainerHighest = Color(0xFFDDE4F0),

    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
)

val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF28467A),       // Deep royal container for AC
    onPrimaryContainer = Color(0xFFD3E3FD),

    secondary = Color(0xFF7FCFFF),
    onSecondary = Color(0xFF003355),
    secondaryContainer = Color(0xFF004A77),     // Expressive deep ocean for operators
    onSecondaryContainer = Color(0xFFC2E7FF),

    tertiary = Color(0xFF6DD58C),
    onTertiary = Color(0xFF0A3818),
    tertiaryContainer = Color(0xFF0F5223),      // Rich emerald container for '=' key
    onTertiaryContainer = Color(0xFFC4EED0),

    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),

    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),

    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF44474F),
    onSurfaceVariant = Color(0xFFC4C6D0),

    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1D2027),
    surfaceContainerHigh = Color(0xFF272B33),
    surfaceContainerHighest = Color(0xFF32363F),

    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474F),
)
