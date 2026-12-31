package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.settings.ContrastLevel

/**
 * Google-style Material 3 Teal tonal fallback palettes (used on Android 8–11 and when Dynamic
 * Color is turned off): calm cyan-teal primary accent with cool neutral surfaceContainer elevation.
 * Medium and High contrast schemes boost text contrast (>= 4.5:1), icon/outline strength (>= 3:1),
 * and container separation independently of system contrast settings (works on Android 13+).
 */
val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF006970),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9DF0F6),
    onPrimaryContainer = Color(0xFF002022),

    secondary = Color(0xFF4A6365),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8EA),
    onSecondaryContainer = Color(0xFF051F21),

    tertiary = Color(0xFF4E5F7D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5E3FF),
    onTertiaryContainer = Color(0xFF081C36),

    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),

    background = Color(0xFFF4FBFA),
    onBackground = Color(0xFF161D1D),

    surface = Color(0xFFF4FBFA),
    onSurface = Color(0xFF161D1D),
    surfaceVariant = Color(0xFFDAE5E4),
    onSurfaceVariant = Color(0xFF3F4948),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF5F4),
    surfaceContainer = Color(0xFFE8EFEF),
    surfaceContainerHigh = Color(0xFFE3E9E9),
    surfaceContainerHighest = Color(0xFFDDE4E4),

    outline = Color(0xFF5D6867),
    outlineVariant = Color(0xFFBEC9C8),
)

val FallbackLightMediumColorScheme = lightColorScheme(
    primary = Color(0xFF004F55),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF20787F),
    onPrimaryContainer = Color(0xFFFFFFFF),

    secondary = Color(0xFF314749),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF587173),
    onSecondaryContainer = Color(0xFFFFFFFF),

    tertiary = Color(0xFF324360),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF5D6D8C),
    onTertiaryContainer = Color(0xFFFFFFFF),

    error = Color(0xFF8C0009),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFDA342E),
    onErrorContainer = Color(0xFFFFFFFF),

    background = Color(0xFFF2F9F8),
    onBackground = Color(0xFF0F1616),

    surface = Color(0xFFF2F9F8),
    onSurface = Color(0xFF0F1616),
    surfaceVariant = Color(0xFFD2DDDC),
    onSurfaceVariant = Color(0xFF2B3535),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEAF1F1),
    surfaceContainer = Color(0xFFE0E8E8),
    surfaceContainerHigh = Color(0xFFD6DFDF),
    surfaceContainerHighest = Color(0xFFCCD5D5),

    outline = Color(0xFF434E4E),
    outlineVariant = Color(0xFF6A7575),
)

val FallbackLightHighColorScheme = lightColorScheme(
    primary = Color(0xFF00282B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF004F55),
    onPrimaryContainer = Color(0xFFFFFFFF),

    secondary = Color(0xFF132729),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF314749),
    onSecondaryContainer = Color(0xFFFFFFFF),

    tertiary = Color(0xFF14243E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF324360),
    onTertiaryContainer = Color(0xFFFFFFFF),

    error = Color(0xFF4E0002),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF8C0009),
    onErrorContainer = Color(0xFFFFFFFF),

    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF000000),

    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFD2DDDC),
    onSurfaceVariant = Color(0xFF121A1A),

    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF3F2),
    surfaceContainer = Color(0xFFE0E7E7),
    surfaceContainerHigh = Color(0xFFD3DCDB),
    surfaceContainerHighest = Color(0xFFC5CFCF),

    outline = Color(0xFF212B2B),
    outlineVariant = Color(0xFF3D4747),
)

val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFF80D4DA),
    onPrimary = Color(0xFF00363A),
    primaryContainer = Color(0xFF004F54),
    onPrimaryContainer = Color(0xFF9DF0F6),

    secondary = Color(0xFFB0CCCE),
    onSecondary = Color(0xFF1B3436),
    secondaryContainer = Color(0xFF324B4D),
    onSecondaryContainer = Color(0xFFCCE8EA),

    tertiary = Color(0xFFB5C7E9),
    onTertiary = Color(0xFF1F314C),
    tertiaryContainer = Color(0xFF364764),
    onTertiaryContainer = Color(0xFFD5E3FF),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),

    background = Color(0xFF0E1415),
    onBackground = Color(0xFFDEE4E4),

    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFDEE4E4),
    surfaceVariant = Color(0xFF3F4849),
    onSurfaceVariant = Color(0xFFBEC8C9),

    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF161D1E),
    surfaceContainer = Color(0xFF1A2122),
    surfaceContainerHigh = Color(0xFF252B2C),
    surfaceContainerHighest = Color(0xFF2F3637),

    outline = Color(0xFF889393),
    outlineVariant = Color(0xFF3F4849),
)

val FallbackDarkMediumColorScheme = darkColorScheme(
    primary = Color(0xFF90E2E8),
    onPrimary = Color(0xFF002023),
    primaryContainer = Color(0xFF499DA3),
    onPrimaryContainer = Color(0xFF000000),

    secondary = Color(0xFFC0DCDF),
    onSecondary = Color(0xFF0D2325),
    secondaryContainer = Color(0xFF7B9698),
    onSecondaryContainer = Color(0xFF000000),

    tertiary = Color(0xFFC5D7F9),
    onTertiary = Color(0xFF11213A),
    tertiaryContainer = Color(0xFF7F91B1),
    onTertiaryContainer = Color(0xFF000000),

    error = Color(0xFFFFCEC7),
    onError = Color(0xFF370001),
    errorContainer = Color(0xFFFF5449),
    onErrorContainer = Color(0xFF000000),

    background = Color(0xFF0A1011),
    onBackground = Color(0xFFEEF4F4),

    surface = Color(0xFF0A1011),
    onSurface = Color(0xFFEEF4F4),
    surfaceVariant = Color(0xFF394243),
    onSurfaceVariant = Color(0xFFD4DEDF),

    surfaceContainerLowest = Color(0xFF05090A),
    surfaceContainerLow = Color(0xFF12191A),
    surfaceContainer = Color(0xFF1B2223),
    surfaceContainerHigh = Color(0xFF272E2F),
    surfaceContainerHighest = Color(0xFF333B3C),

    outline = Color(0xFFA4B0B0),
    outlineVariant = Color(0xFF7B8787),
)

val FallbackDarkHighColorScheme = darkColorScheme(
    primary = Color(0xFFCFFBFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF80D4DA),
    onPrimaryContainer = Color(0xFF000000),

    secondary = Color(0xFFE1FAFC),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFFB0CCCE),
    onSecondaryContainer = Color(0xFF000000),

    tertiary = Color(0xFFEBF1FF),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFFB5C7E9),
    onTertiaryContainer = Color(0xFF000000),

    error = Color(0xFFFFECE9),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFFFFB4AB),
    onErrorContainer = Color(0xFF000000),

    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),

    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF323B3C),
    onSurfaceVariant = Color(0xFFEEF5F5),

    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101617),
    surfaceContainer = Color(0xFF1A2122),
    surfaceContainerHigh = Color(0xFF252D2E),
    surfaceContainerHighest = Color(0xFF323B3C),

    outline = Color(0xFFE0ECEC),
    outlineVariant = Color(0xFFB2BEBE),
)

fun fallbackColorScheme(darkTheme: Boolean, contrastLevel: ContrastLevel): ColorScheme =
    when (contrastLevel) {
        ContrastLevel.DEFAULT -> if (darkTheme) FallbackDarkColorScheme else FallbackLightColorScheme
        ContrastLevel.MEDIUM -> if (darkTheme) FallbackDarkMediumColorScheme else FallbackLightMediumColorScheme
        ContrastLevel.HIGH -> if (darkTheme) FallbackDarkHighColorScheme else FallbackLightHighColorScheme
    }

/**
 * Adjusts any dynamic color scheme (Android 12+) to honor the in-app Contrast preference
 * independently of the system contrast setting (so Medium and High work on Android 13+).
 */
fun applyContrastAdjustment(
    base: ColorScheme,
    darkTheme: Boolean,
    contrastLevel: ContrastLevel
): ColorScheme {
    if (contrastLevel == ContrastLevel.DEFAULT) return base

    val isHigh = contrastLevel == ContrastLevel.HIGH
    val fgTarget = if (darkTheme) Color.White else Color.Black
    val bgTarget = if (darkTheme) Color.Black else Color.White
    val textBoost = if (isHigh) 1.0f else 0.45f
    val secondaryTextBoost = if (isHigh) 0.85f else 0.40f
    val outlineBoost = if (isHigh) 0.80f else 0.45f
    val containerSepBoost = if (isHigh) 0.35f else 0.16f

    return base.copy(
        primary = lerp(base.primary, fgTarget, if (isHigh) 0.35f else 0.16f),
        onPrimary = lerp(base.onPrimary, if (darkTheme) Color.Black else Color.White, if (isHigh) 0.85f else 0.4f),
        onPrimaryContainer = lerp(base.onPrimaryContainer, fgTarget, textBoost),
        onSecondaryContainer = lerp(base.onSecondaryContainer, fgTarget, textBoost),
        onTertiaryContainer = lerp(base.onTertiaryContainer, fgTarget, textBoost),
        onErrorContainer = lerp(base.onErrorContainer, fgTarget, textBoost),
        background = lerp(base.background, bgTarget, if (isHigh) 0.8f else 0.25f),
        surface = lerp(base.surface, bgTarget, if (isHigh) 0.8f else 0.25f),
        onBackground = lerp(base.onBackground, fgTarget, textBoost),
        onSurface = lerp(base.onSurface, fgTarget, textBoost),
        onSurfaceVariant = lerp(base.onSurfaceVariant, fgTarget, secondaryTextBoost),
        surfaceContainerLowest = lerp(base.surfaceContainerLowest, bgTarget, if (isHigh) 0.9f else 0.3f),
        surfaceContainerLow = lerp(base.surfaceContainerLow, bgTarget, containerSepBoost),
        surfaceContainerHigh = lerp(base.surfaceContainerHigh, fgTarget, if (darkTheme) 0.08f else 0.05f),
        surfaceContainerHighest = lerp(base.surfaceContainerHighest, fgTarget, if (darkTheme) 0.14f else 0.09f),
        outline = lerp(base.outline, fgTarget, outlineBoost),
        outlineVariant = lerp(base.outlineVariant, fgTarget, outlineBoost * 0.85f),
    )
}
