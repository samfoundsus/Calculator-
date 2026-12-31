package com.example

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.settings.ContrastLevel
import com.example.ui.theme.fallbackColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ContrastSchemeTest {

    private fun relativeLuminance(color: Color): Double {
        fun linearize(channel: Float): Double {
            val c = channel.toDouble()
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)
    }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertSchemeContrast(scheme: ColorScheme, label: String, requireStrongOutline: Boolean) {
        val textChecks = listOf(
            "onBackground/background" to (scheme.onBackground to scheme.background),
            "onSurface/surface" to (scheme.onSurface to scheme.surface),
            "onSurface/surfaceContainerHigh" to (scheme.onSurface to scheme.surfaceContainerHigh),
            "onSurfaceVariant/surface" to (scheme.onSurfaceVariant to scheme.surface),
            "onSurfaceVariant/surfaceContainerHigh" to (scheme.onSurfaceVariant to scheme.surfaceContainerHigh),
            "onPrimary/primary" to (scheme.onPrimary to scheme.primary),
            "onPrimaryContainer/primaryContainer" to (scheme.onPrimaryContainer to scheme.primaryContainer),
            "onSecondary/secondary" to (scheme.onSecondary to scheme.secondary),
            "onSecondaryContainer/secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
            "onTertiary/tertiary" to (scheme.onTertiary to scheme.tertiary),
            "onTertiaryContainer/tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
            "onError/error" to (scheme.onError to scheme.error),
            "onErrorContainer/errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            "primary/surface" to (scheme.primary to scheme.surface),
            "primary/surfaceContainerHigh" to (scheme.primary to scheme.surfaceContainerHigh),
        )

        for ((pairName, colors) in textChecks) {
            val ratio = contrastRatio(colors.first, colors.second)
            assertTrue(
                "$label $pairName contrast %.2f < 4.5".format(ratio),
                ratio >= 4.5
            )
        }

        val outlineRatio = contrastRatio(scheme.outline, scheme.surfaceContainerHigh)
        val minOutline = if (requireStrongOutline) 3.0 else 2.5
        assertTrue(
            "$label outline/surfaceContainerHigh contrast %.2f < %.1f".format(outlineRatio, minOutline),
            outlineRatio >= minOutline
        )
    }

    @Test
    fun allFallbackSchemesMeetContrastTargets() {
        for (dark in listOf(false, true)) {
            for (level in ContrastLevel.entries) {
                val scheme = fallbackColorScheme(darkTheme = dark, contrastLevel = level)
                val label = "${if (dark) "Dark" else "Light"}/${level.name}"
                assertSchemeContrast(
                    scheme = scheme,
                    label = label,
                    requireStrongOutline = level != ContrastLevel.DEFAULT
                )
            }
        }
    }

    @Test
    fun mediumAndHighRaiseContrastMonotonically() {
        for (dark in listOf(false, true)) {
            val def = fallbackColorScheme(dark, ContrastLevel.DEFAULT)
            val med = fallbackColorScheme(dark, ContrastLevel.MEDIUM)
            val high = fallbackColorScheme(dark, ContrastLevel.HIGH)

            val defText = contrastRatio(def.onSurfaceVariant, def.surfaceContainerHigh)
            val medText = contrastRatio(med.onSurfaceVariant, med.surfaceContainerHigh)
            val highText = contrastRatio(high.onSurfaceVariant, high.surfaceContainerHigh)
            assertTrue("Medium text contrast ($medText) should exceed Default ($defText)", medText > defText)
            assertTrue("High text contrast ($highText) should exceed Medium ($medText)", highText > medText)

            val defOutline = contrastRatio(def.outline, def.surfaceContainerHigh)
            val medOutline = contrastRatio(med.outline, med.surfaceContainerHigh)
            val highOutline = contrastRatio(high.outline, high.surfaceContainerHigh)
            assertTrue("Medium outline ($medOutline) should exceed Default ($defOutline)", medOutline > defOutline)
            assertTrue("High outline ($highOutline) should exceed Medium ($medOutline)", highOutline > medOutline)
        }
    }
}
