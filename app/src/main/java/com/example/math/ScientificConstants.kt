package com.example.math

import androidx.annotation.StringRes
import com.example.R

data class ScientificConstant(
    val id: String,
    val symbol: String,
    @StringRes val nameResId: Int,
    /** Value formatted for direct insertion into the calculator expression. */
    val insertValue: String,
    /** Human-readable value displayed in the constants picker. */
    val displayValue: String,
    val unit: String
)

object ScientificConstants {
    val all: List<ScientificConstant> = listOf(
        ScientificConstant(
            id = "speed_of_light",
            symbol = "c",
            nameResId = R.string.const_speed_of_light,
            insertValue = "299792458",
            displayValue = "299,792,458",
            unit = "m/s"
        ),
        ScientificConstant(
            id = "standard_gravity",
            symbol = "g",
            nameResId = R.string.const_standard_gravity,
            insertValue = "9.80665",
            displayValue = "9.80665",
            unit = "m/s²"
        ),
        ScientificConstant(
            id = "gravitational_constant",
            symbol = "G",
            nameResId = R.string.const_gravitational_constant,
            insertValue = "6.6743E−11",
            displayValue = "6.6743 × 10⁻¹¹",
            unit = "m³/(kg·s²)"
        ),
        ScientificConstant(
            id = "planck_constant",
            symbol = "h",
            nameResId = R.string.const_planck_constant,
            insertValue = "6.62607015E−34",
            displayValue = "6.62607015 × 10⁻³⁴",
            unit = "J·s"
        ),
        ScientificConstant(
            id = "reduced_planck",
            symbol = "ħ",
            nameResId = R.string.const_reduced_planck,
            insertValue = "1.054571817E−34",
            displayValue = "1.054571817 × 10⁻³⁴",
            unit = "J·s"
        ),
        ScientificConstant(
            id = "avogadro_number",
            symbol = "Nₐ",
            nameResId = R.string.const_avogadro,
            insertValue = "6.02214076E23",
            displayValue = "6.02214076 × 10²³",
            unit = "mol⁻¹"
        ),
        ScientificConstant(
            id = "boltzmann_constant",
            symbol = "kB",
            nameResId = R.string.const_boltzmann,
            insertValue = "1.380649E−23",
            displayValue = "1.380649 × 10⁻²³",
            unit = "J/K"
        ),
        ScientificConstant(
            id = "electron_mass",
            symbol = "mₑ",
            nameResId = R.string.const_electron_mass,
            insertValue = "9.1093837015E−31",
            displayValue = "9.1093837015 × 10⁻³¹",
            unit = "kg"
        ),
        ScientificConstant(
            id = "proton_mass",
            symbol = "mₚ",
            nameResId = R.string.const_proton_mass,
            insertValue = "1.67262192369E−27",
            displayValue = "1.67262192369 × 10⁻²⁷",
            unit = "kg"
        ),
        ScientificConstant(
            id = "elementary_charge",
            symbol = "e₀",
            nameResId = R.string.const_elementary_charge,
            insertValue = "1.602176634E−19",
            displayValue = "1.602176634 × 10⁻¹⁹",
            unit = "C"
        ),
        ScientificConstant(
            id = "molar_gas_constant",
            symbol = "R",
            nameResId = R.string.const_gas_constant,
            insertValue = "8.314462618",
            displayValue = "8.314462618",
            unit = "J/(mol·K)"
        ),
        ScientificConstant(
            id = "golden_ratio",
            symbol = "φ",
            nameResId = R.string.const_golden_ratio,
            insertValue = "1.6180339887",
            displayValue = "1.6180339887",
            unit = ""
        )
    )
}
