package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Clean vector italic lowercase "i" matching Material Rounded icons (24dp viewport, rounded strokes).
 */
private val ImaginaryUnitIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ImaginaryUnit",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Dot above italic "i"
        path(fill = SolidColor(Color.Black)) {
            moveTo(13.6f, 3.75f)
            arcTo(1.45f, 1.45f, 0f, isMoreThanHalf = true, isPositiveArc = true, 13.6f, 6.65f)
            arcTo(1.45f, 1.45f, 0f, isMoreThanHalf = true, isPositiveArc = true, 13.6f, 3.75f)
            close()
        }
        // Slanted italic stem with subtle rounded mathematical serifs
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9.6f, 9.8f)
            lineTo(12.6f, 9.8f)
            lineTo(10.6f, 17.6f)
            quadTo(10.2f, 19.2f, 11.8f, 19.2f)
            quadTo(13.2f, 19.2f, 14.3f, 17.9f)
        }
    }.build()
}

enum class AppModeGroup(@StringRes val titleRes: Int) {
    CALCULATORS(R.string.mode_group_calculators),
    MORE_TOOLS(R.string.mode_group_more_tools)
}

/**
 * Extensible registry of app modes displayed in the Mode Switcher bottom sheet.
 * Modes are grouped under "Calculators" and "More tools".
 */
enum class AppMode(
    val route: String,
    val group: AppModeGroup,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector
) {
    CALCULATOR(
        route = "calculator",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_calculator_title,
        subtitleRes = R.string.mode_calculator_subtitle,
        icon = Icons.Rounded.Calculate
    ),
    CONVERTER(
        route = "converter",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_converter_title,
        subtitleRes = R.string.mode_converter_subtitle,
        icon = Icons.Rounded.SwapHoriz
    ),
    BMI(
        route = "bmi",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_bmi_title,
        subtitleRes = R.string.mode_bmi_subtitle,
        icon = Icons.Rounded.MonitorWeight
    ),
    DATE(
        route = "date_calculator",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_date_title,
        subtitleRes = R.string.mode_date_subtitle,
        icon = Icons.Rounded.CalendarMonth
    ),
    AGE(
        route = "age_calculator",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_age_title,
        subtitleRes = R.string.mode_age_subtitle,
        icon = Icons.Rounded.Cake
    ),
    PERCENTAGE(
        route = "percentage_tools",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_percentage_title,
        subtitleRes = R.string.mode_percentage_subtitle,
        icon = Icons.Rounded.Percent
    ),
    PROGRAMMER(
        route = "programmer",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_programmer_title,
        subtitleRes = R.string.mode_programmer_subtitle,
        icon = Icons.Rounded.Code
    ),
    STATISTICS(
        route = "statistics",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_statistics_title,
        subtitleRes = R.string.mode_statistics_subtitle,
        icon = Icons.Rounded.BarChart
    ),
    COMPLEX(
        route = "complex",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_complex_title,
        subtitleRes = R.string.mode_complex_subtitle,
        icon = ImaginaryUnitIcon
    )
}
