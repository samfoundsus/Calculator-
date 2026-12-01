package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.converter.BmiCategory
import com.example.converter.BmiResult
import com.example.converter.ConverterCatalog
import com.example.data.settings.UnitSystem
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BmiScreen(
    defaultUnitSystem: UnitSystem,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()

    var unitSystemKey by rememberSaveable(defaultUnitSystem) { mutableStateOf(defaultUnitSystem.key) }
    val unitSystem = UnitSystem.fromKey(unitSystemKey)

    var heightCm by rememberSaveable { mutableStateOf("") }
    var heightFeet by rememberSaveable { mutableStateOf("") }
    var heightInches by rememberSaveable { mutableStateOf("") }
    var weightKg by rememberSaveable { mutableStateOf("") }
    var weightLb by rememberSaveable { mutableStateOf("") }

    val bmiResult: BmiResult? = remember(unitSystem, heightCm, heightFeet, heightInches, weightKg, weightLb) {
        if (unitSystem == UnitSystem.METRIC) {
            ConverterCatalog.calculateBmi(
                unitSystem = UnitSystem.METRIC,
                heightCmOrFeet = heightCm.toBigDecimalOrNull(),
                weightKgOrLb = weightKg.toBigDecimalOrNull()
            )
        } else {
            ConverterCatalog.calculateBmi(
                unitSystem = UnitSystem.IMPERIAL,
                heightCmOrFeet = heightFeet.toBigDecimalOrNull(),
                heightInches = heightInches.toBigDecimalOrNull(),
                weightKgOrLb = weightLb.toBigDecimalOrNull()
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.bmi_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("bmi_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            PlatformCompat.performHaptic(
                                view,
                                hapticsEnabled,
                                CalculatorHapticType.KEY_PRESS
                            )
                            onOpenModeSwitcher()
                        },
                        modifier = Modifier.testTag("bmi_mode_switcher_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.cd_switch_mode)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Metric / Imperial Segmented Toggle
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    val options = listOf(
                        UnitSystem.METRIC to stringResource(R.string.bmi_unit_metric),
                        UnitSystem.IMPERIAL to stringResource(R.string.bmi_unit_imperial)
                    )
                    options.forEachIndexed { index, (system, label) ->
                        SegmentedButton(
                            selected = unitSystem == system,
                            onClick = {
                                PlatformCompat.performHaptic(
                                    view,
                                    hapticsEnabled,
                                    CalculatorHapticType.KEY_PRESS
                                )
                                unitSystemKey = system.key
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            modifier = Modifier.testTag("bmi_system_${system.key}")
                        ) {
                            Text(
                                text = label,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Inputs Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (unitSystem == UnitSystem.METRIC) {
                            OutlinedTextField(
                                value = heightCm,
                                onValueChange = { heightCm = sanitizeDecimalInput(it) },
                                label = { Text(stringResource(R.string.bmi_height_cm)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_height_cm_input")
                            )
                            OutlinedTextField(
                                value = weightKg,
                                onValueChange = { weightKg = sanitizeDecimalInput(it) },
                                label = { Text(stringResource(R.string.bmi_weight_kg)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_weight_kg_input")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = heightFeet,
                                    onValueChange = { heightFeet = sanitizeDecimalInput(it, allowDecimal = false) },
                                    label = { Text(stringResource(R.string.bmi_height_ft)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bmi_height_ft_input")
                                )
                                OutlinedTextField(
                                    value = heightInches,
                                    onValueChange = { heightInches = sanitizeDecimalInput(it) },
                                    label = { Text(stringResource(R.string.bmi_height_in)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bmi_height_in_input")
                                )
                            }
                            OutlinedTextField(
                                value = weightLb,
                                onValueChange = { weightLb = sanitizeDecimalInput(it) },
                                label = { Text(stringResource(R.string.bmi_weight_lb)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bmi_weight_lb_input")
                            )
                        }

                        val hasAnyInput = heightCm.isNotEmpty() || heightFeet.isNotEmpty() ||
                            heightInches.isNotEmpty() || weightKg.isNotEmpty() || weightLb.isNotEmpty()
                        if (hasAnyInput) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        heightCm = ""
                                        heightFeet = ""
                                        heightInches = ""
                                        weightKg = ""
                                        weightLb = ""
                                    },
                                    modifier = Modifier.testTag("bmi_reset_button")
                                ) {
                                    Text(stringResource(R.string.bmi_clear))
                                }
                            }
                        }
                    }
                }

                // Result Card
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bmi_result_card")
                ) {
                    AnimatedContent(
                        targetState = bmiResult,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "bmi_result_transition"
                    ) { result ->
                        if (result == null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.bmi_enter_values),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            BmiResultContent(
                                result = result,
                                unitSystem = unitSystem,
                                animateIndicator = systemAnimationsEnabled
                            )
                        }
                    }
                }

                // Short "Not medical advice" disclaimer card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bmi_disclaimer_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.bmi_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun BmiResultContent(
    result: BmiResult,
    unitSystem: UnitSystem,
    animateIndicator: Boolean
) {
    val (categoryText, badgeBg, badgeFg) = when (result.category) {
        BmiCategory.UNDERWEIGHT -> Triple(
            stringResource(R.string.bmi_category_underweight),
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        BmiCategory.NORMAL -> Triple(
            stringResource(R.string.bmi_category_normal),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        BmiCategory.OVERWEIGHT -> Triple(
            stringResource(R.string.bmi_category_overweight),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        BmiCategory.OBESE -> Triple(
            stringResource(R.string.bmi_category_obese),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
    }

    // Map BMI (12..40) onto normalized 0f..1f gauge position
    val rawFraction = ((result.bmi.toFloat() - 12f) / (40f - 12f)).coerceIn(0.02f, 0.98f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "bmi_gauge_fraction"
    )
    val effectiveFraction = if (animateIndicator) animatedFraction else rawFraction

    val healthyRangeText = if (unitSystem == UnitSystem.METRIC) {
        stringResource(
            R.string.bmi_healthy_range_kg,
            result.healthyMinWeight.toPlainString(),
            result.healthyMaxWeight.toPlainString()
        )
    } else {
        stringResource(
            R.string.bmi_healthy_range_lb,
            result.healthyMinWeight.toPlainString(),
            result.healthyMaxWeight.toPlainString()
        )
    }

    val underColor = MaterialTheme.colorScheme.secondary
    val normalColor = MaterialTheme.colorScheme.tertiary
    val overColor = MaterialTheme.colorScheme.primary
    val obeseColor = MaterialTheme.colorScheme.error
    val markerRingColor = MaterialTheme.colorScheme.surface
    val markerCoreColor = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = result.formattedBmi,
            style = TextStyle(
                fontFamily = OutfitFontFamily,
                fontSize = 60.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("bmi_value_text")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(50),
            color = badgeBg
        ) {
            Text(
                text = categoryText,
                style = MaterialTheme.typography.titleSmall,
                color = badgeFg,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("bmi_category_badge")
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Segmented visual BMI scale bar (12..18.5..25..30..40)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        ) {
            val barHeight = 10.dp.toPx()
            val topY = (size.height - barHeight) / 2f
            val gap = 4.dp.toPx()
            val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

            val span = 28f // 40 - 12
            val w1 = size.width * ((18.5f - 12f) / span) - gap
            val w2 = size.width * ((25f - 18.5f) / span) - gap
            val w3 = size.width * ((30f - 25f) / span) - gap
            val w4 = size.width - (w1 + w2 + w3 + gap * 3f)

            var x = 0f
            drawRoundRect(underColor, Offset(x, topY), Size(w1.coerceAtLeast(0f), barHeight), radius)
            x += w1 + gap
            drawRoundRect(normalColor, Offset(x, topY), Size(w2.coerceAtLeast(0f), barHeight), radius)
            x += w2 + gap
            drawRoundRect(overColor, Offset(x, topY), Size(w3.coerceAtLeast(0f), barHeight), radius)
            x += w3 + gap
            drawRoundRect(obeseColor, Offset(x, topY), Size(w4.coerceAtLeast(0f), barHeight), radius)

            val markerX = size.width * effectiveFraction
            val centerY = size.height / 2f
            drawCircle(
                color = markerRingColor,
                radius = 10.dp.toPx(),
                center = Offset(markerX, centerY)
            )
            drawCircle(
                color = markerCoreColor,
                radius = 6.5.dp.toPx(),
                center = Offset(markerX, centerY)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("18.5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("25.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("30.0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = healthyRangeText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun sanitizeDecimalInput(raw: String, allowDecimal: Boolean = true): String {
    val sb = StringBuilder()
    var hasDot = false
    for (c in raw) {
        when {
            c.isDigit() -> sb.append(c)
            allowDecimal && c == '.' && !hasDot -> {
                sb.append(c)
                hasDot = true
            }
        }
    }
    return sb.toString().take(6)
}
