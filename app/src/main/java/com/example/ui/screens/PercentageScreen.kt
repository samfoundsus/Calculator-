package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.math.ExpressionFormatter
import com.example.tools.PercentageTools
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import java.math.BigDecimal

private enum class PercentSubTool(val key: String) {
    PERCENT_OF("percent_of"),
    PERCENT_CHANGE("percent_change"),
    DISCOUNT("discount"),
    TIP_SPLIT("tip_split")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PercentageScreen(
    decimalPrecision: Int,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    var activeToolKey by rememberSaveable { mutableStateOf(PercentSubTool.PERCENT_OF.key) }
    val activeTool = PercentSubTool.entries.firstOrNull { it.key == activeToolKey } ?: PercentSubTool.PERCENT_OF

    // Sub-tool 1: Percent of value
    var pctOfPercent by rememberSaveable { mutableStateOf("") }
    var pctOfValue by rememberSaveable { mutableStateOf("") }

    // Sub-tool 2: Percent change
    var changeFrom by rememberSaveable { mutableStateOf("") }
    var changeTo by rememberSaveable { mutableStateOf("") }

    // Sub-tool 3: Discount
    var discountPrice by rememberSaveable { mutableStateOf("") }
    var discountPct by rememberSaveable { mutableStateOf("20") }

    // Sub-tool 4: Tip & Split
    var billAmount by rememberSaveable { mutableStateOf("") }
    var tipPct by rememberSaveable { mutableStateOf("15") }
    var peopleCount by rememberSaveable { mutableIntStateOf(2) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_percentage_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("percentage_back_button")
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
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onOpenModeSwitcher()
                        },
                        modifier = Modifier.testTag("percentage_mode_switcher_button")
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
                    .widthIn(max = 600.dp)
            ) {
                // Horizontal scrollable sub-tool chips with 48dp touch targets
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(PercentSubTool.entries, key = { it.key }) { tool ->
                        val isSelected = tool == activeTool
                        val label = when (tool) {
                            PercentSubTool.PERCENT_OF -> stringResource(R.string.pct_tab_of)
                            PercentSubTool.PERCENT_CHANGE -> stringResource(R.string.pct_tab_change)
                            PercentSubTool.DISCOUNT -> stringResource(R.string.pct_tab_discount)
                            PercentSubTool.TIP_SPLIT -> stringResource(R.string.pct_tab_tip)
                        }
                        AccessiblePillChip(
                            label = label,
                            selected = isSelected,
                            tag = "pct_chip_${tool.key}",
                            onClick = {
                                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                activeToolKey = tool.key
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (activeTool) {
                        PercentSubTool.PERCENT_OF -> {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = pctOfPercent,
                                        onValueChange = { pctOfPercent = sanitizeSignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_percent_label)) },
                                        suffix = { Text("%") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_of_percent_input")
                                    )
                                    OutlinedTextField(
                                        value = pctOfValue,
                                        onValueChange = { pctOfValue = sanitizeSignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_value_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_of_value_input")
                                    )
                                }
                            }

                            val p = pctOfPercent.toBigDecimalOrNull()
                            val v = pctOfValue.toBigDecimalOrNull()
                            val result = remember(p, v) {
                                if (p != null && v != null) PercentageTools.percentOf(p, v) else null
                            }

                            PercentResultCard(
                                heading = stringResource(R.string.pct_result_heading),
                                primaryValue = result?.let {
                                    ExpressionFormatter.formatForDisplay(it, decimalPrecision)
                                } ?: "—",
                                tag = "pct_of_result_card"
                            )
                        }

                        PercentSubTool.PERCENT_CHANGE -> {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = changeFrom,
                                        onValueChange = { changeFrom = sanitizeSignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_from_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_change_from_input")
                                    )
                                    OutlinedTextField(
                                        value = changeTo,
                                        onValueChange = { changeTo = sanitizeSignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_to_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_change_to_input")
                                    )
                                }
                            }

                            val fromBd = changeFrom.toBigDecimalOrNull()
                            val toBd = changeTo.toBigDecimalOrNull()
                            val isZeroBase = fromBd != null && fromBd.compareTo(BigDecimal.ZERO) == 0
                            val change = remember(fromBd, toBd) {
                                if (fromBd != null && toBd != null) {
                                    PercentageTools.percentChange(fromBd, toBd)
                                } else {
                                    null
                                }
                            }

                            val primaryText = when {
                                isZeroBase -> stringResource(R.string.pct_change_zero_error)
                                change != null -> {
                                    val prefix = if (change.isIncrease) "+" else ""
                                    "$prefix${ExpressionFormatter.formatForDisplay(change.percentChange, 4)}%"
                                }
                                else -> "—"
                            }
                            val secondaryText = change?.let {
                                val diffText = ExpressionFormatter.formatForDisplay(it.delta, decimalPrecision)
                                val kind = when {
                                    it.isIncrease -> stringResource(R.string.pct_increase_label)
                                    it.isDecrease -> stringResource(R.string.pct_decrease_label)
                                    else -> stringResource(R.string.pct_no_change_label)
                                }
                                "$kind ($diffText)"
                            }

                            PercentResultCard(
                                heading = stringResource(R.string.pct_change_heading),
                                primaryValue = primaryText,
                                secondaryLines = listOfNotNull(secondaryText),
                                tag = "pct_change_result_card"
                            )
                        }

                        PercentSubTool.DISCOUNT -> {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = discountPrice,
                                        onValueChange = { discountPrice = sanitizeUnsignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_original_price_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_discount_price_input")
                                    )
                                    OutlinedTextField(
                                        value = discountPct,
                                        onValueChange = { discountPct = sanitizeUnsignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_discount_label)) },
                                        suffix = { Text("%") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_discount_percent_input")
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(listOf("10", "15", "20", "25", "50")) { preset ->
                                            AccessiblePillChip(
                                                label = "$preset%",
                                                selected = discountPct == preset,
                                                tag = "pct_discount_preset_$preset",
                                                onClick = {
                                                    PlatformCompat.performHaptic(
                                                        view,
                                                        hapticsEnabled,
                                                        CalculatorHapticType.KEY_PRESS
                                                    )
                                                    discountPct = preset
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            val origBd = discountPrice.toBigDecimalOrNull()
                            val pctBd = discountPct.toBigDecimalOrNull()
                            val discountResult = remember(origBd, pctBd) {
                                if (origBd != null && pctBd != null) {
                                    PercentageTools.calculateDiscount(origBd, pctBd)
                                } else {
                                    null
                                }
                            }

                            PercentResultCard(
                                heading = stringResource(R.string.pct_final_price_heading),
                                primaryValue = discountResult?.finalPrice?.toPlainString() ?: "—",
                                secondaryLines = discountResult?.let {
                                    listOf(stringResource(R.string.pct_you_save, it.savings.toPlainString()))
                                } ?: emptyList(),
                                tag = "pct_discount_result_card"
                            )
                        }

                        PercentSubTool.TIP_SPLIT -> {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = billAmount,
                                        onValueChange = { billAmount = sanitizeUnsignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_bill_label)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_tip_bill_input")
                                    )
                                    OutlinedTextField(
                                        value = tipPct,
                                        onValueChange = { tipPct = sanitizeUnsignedDecimal(it) },
                                        label = { Text(stringResource(R.string.pct_tip_label)) },
                                        suffix = { Text("%") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("pct_tip_percent_input")
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(listOf("10", "15", "18", "20", "25")) { preset ->
                                            AccessiblePillChip(
                                                label = "$preset%",
                                                selected = tipPct == preset,
                                                tag = "pct_tip_preset_$preset",
                                                onClick = {
                                                    PlatformCompat.performHaptic(
                                                        view,
                                                        hapticsEnabled,
                                                        CalculatorHapticType.KEY_PRESS
                                                    )
                                                    tipPct = preset
                                                }
                                            )
                                        }
                                    }

                                    // Split between people stepper
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = stringResource(R.string.pct_split_people_label),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            FilledTonalIconButton(
                                                onClick = {
                                                    if (peopleCount > 1) {
                                                        PlatformCompat.performHaptic(
                                                            view,
                                                            hapticsEnabled,
                                                            CalculatorHapticType.KEY_PRESS
                                                        )
                                                        peopleCount--
                                                    }
                                                },
                                                enabled = peopleCount > 1,
                                                modifier = Modifier.testTag("pct_people_minus")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Remove,
                                                    contentDescription = stringResource(R.string.cd_decrease_people)
                                                )
                                            }
                                            val appFontFamily = LocalAppFontFamily.current
                                            Text(
                                                text = peopleCount.toString(),
                                                style = TextStyle(
                                                    fontFamily = appFontFamily,
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.testTag("pct_people_count")
                                            )
                                            FilledTonalIconButton(
                                                onClick = {
                                                    if (peopleCount < 99) {
                                                        PlatformCompat.performHaptic(
                                                            view,
                                                            hapticsEnabled,
                                                            CalculatorHapticType.KEY_PRESS
                                                        )
                                                        peopleCount++
                                                    }
                                                },
                                                modifier = Modifier.testTag("pct_people_plus")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = stringResource(R.string.cd_increase_people)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val billBd = billAmount.toBigDecimalOrNull()
                            val tipBd = tipPct.toBigDecimalOrNull()
                            val tipResult = remember(billBd, tipBd, peopleCount) {
                                if (billBd != null && tipBd != null) {
                                    PercentageTools.calculateTipAndSplit(billBd, tipBd, peopleCount)
                                } else {
                                    null
                                }
                            }

                            PercentResultCard(
                                heading = stringResource(R.string.pct_per_person_heading),
                                primaryValue = tipResult?.perPersonTotal?.toPlainString() ?: "—",
                                secondaryLines = tipResult?.let {
                                    listOf(
                                        stringResource(R.string.pct_total_with_tip, it.totalAmount.toPlainString()),
                                        stringResource(R.string.pct_tip_amount_line, it.tipAmount.toPlainString()),
                                        stringResource(R.string.pct_tip_per_person_line, it.perPersonTip.toPlainString())
                                    )
                                } ?: emptyList(),
                                tag = "pct_tip_result_card"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun AccessiblePillChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val shape = RoundedCornerShape(16.dp)
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "pct_chip_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "pct_chip_fg"
    )

    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.heightIn(min = 34.dp),
            shape = shape,
            color = containerColor,
            border = if (selected) {
                null
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            }
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor
                )
            }
        }
    }
}

@Composable
private fun PercentResultCard(
    heading: String,
    primaryValue: String,
    secondaryLines: List<String> = emptyList(),
    tag: String
) {
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                modifier = Modifier.semantics { heading() }
            )
            AnimatedContent(
                targetState = primaryValue,
                transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
                label = "pct_primary_value"
            ) { animatedValue ->
                Text(
                    text = animatedValue,
                    style = TextStyle(
                        fontFamily = appFontFamily,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            if (secondaryLines.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.16f)
                )
                secondaryLines.forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }
    }
}

private fun sanitizeUnsignedDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (c in raw) {
        when {
            c.isDigit() -> sb.append(c)
            c == '.' && !hasDot -> {
                sb.append(c)
                hasDot = true
            }
        }
    }
    return sb.toString().take(12)
}

private fun sanitizeSignedDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for ((i, c) in raw.withIndex()) {
        when {
            c.isDigit() -> sb.append(c)
            (c == '-' || c == '−') && i == 0 && sb.isEmpty() -> sb.append('-')
            c == '.' && !hasDot -> {
                sb.append(c)
                hasDot = true
            }
        }
    }
    return sb.toString().take(12)
}
