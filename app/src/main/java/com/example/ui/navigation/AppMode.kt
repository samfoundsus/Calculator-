package com.example.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R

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
    @DrawableRes val iconRes: Int
) {
    CALCULATOR(
        route = "calculator",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_calculator_title,
        subtitleRes = R.string.mode_calculator_subtitle,
        iconRes = R.drawable.ic_calculate
    ),
    CONVERTER(
        route = "converter",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_converter_title,
        subtitleRes = R.string.mode_converter_subtitle,
        iconRes = R.drawable.ic_swap_horiz
    ),
    BMI(
        route = "bmi",
        group = AppModeGroup.CALCULATORS,
        titleRes = R.string.mode_bmi_title,
        subtitleRes = R.string.mode_bmi_subtitle,
        iconRes = R.drawable.ic_monitor_weight
    ),
    DATE(
        route = "date_calculator",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_date_title,
        subtitleRes = R.string.mode_date_subtitle,
        iconRes = R.drawable.ic_calendar_month
    ),
    AGE(
        route = "age_calculator",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_age_title,
        subtitleRes = R.string.mode_age_subtitle,
        iconRes = R.drawable.ic_cake
    ),
    PERCENTAGE(
        route = "percentage_tools",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_percentage_title,
        subtitleRes = R.string.mode_percentage_subtitle,
        iconRes = R.drawable.ic_percent
    ),
    PROGRAMMER(
        route = "programmer",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_programmer_title,
        subtitleRes = R.string.mode_programmer_subtitle,
        iconRes = R.drawable.ic_code
    ),
    STATISTICS(
        route = "statistics",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_statistics_title,
        subtitleRes = R.string.mode_statistics_subtitle,
        iconRes = R.drawable.ic_bar_chart
    ),
    COMPLEX(
        route = "complex",
        group = AppModeGroup.MORE_TOOLS,
        titleRes = R.string.mode_complex_title,
        subtitleRes = R.string.mode_complex_subtitle,
        iconRes = R.drawable.ic_imaginary_i
    )
}
