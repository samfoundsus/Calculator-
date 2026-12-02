package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.tools.DateAgeCalculator
import com.example.ui.theme.AnimatedDialogContent
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class DatePickerTarget {
    DIFF_START,
    DIFF_END,
    OFFSET_START
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateCalculatorScreen(
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    val today = remember { LocalDate.now() }

    // 0 = Difference between dates, 1 = Add / Subtract
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    var startEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var endEpochDay by rememberSaveable { mutableLongStateOf(today.plusMonths(1).toEpochDay()) }

    var offsetStartEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var isAddMode by rememberSaveable { mutableStateOf(true) }
    var yearsInput by rememberSaveable { mutableStateOf("0") }
    var monthsInput by rememberSaveable { mutableStateOf("0") }
    var daysInput by rememberSaveable { mutableStateOf("30") }

    var activePicker by remember { mutableStateOf<DatePickerTarget?>(null) }

    val startDate = remember(startEpochDay) { LocalDate.ofEpochDay(startEpochDay) }
    val endDate = remember(endEpochDay) { LocalDate.ofEpochDay(endEpochDay) }
    val offsetStartDate = remember(offsetStartEpochDay) { LocalDate.ofEpochDay(offsetStartEpochDay) }

    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val fullDateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }

    val difference = remember(startDate, endDate) {
        DateAgeCalculator.calculateDateDifference(startDate, endDate)
    }

    val shiftedDate = remember(offsetStartDate, yearsInput, monthsInput, daysInput, isAddMode) {
        DateAgeCalculator.addOrSubtract(
            start = offsetStartDate,
            years = yearsInput.toLongOrNull() ?: 0L,
            months = monthsInput.toLongOrNull() ?: 0L,
            days = daysInput.toLongOrNull() ?: 0L,
            add = isAddMode
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_date_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("date_back_button")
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
                        modifier = Modifier.testTag("date_mode_switcher_button")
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Mode selector: Difference vs Add / Subtract
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    val tabs = listOf(
                        stringResource(R.string.date_tab_difference),
                        stringResource(R.string.date_tab_add_sub)
                    )
                    tabs.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = tabIndex == index,
                            onClick = {
                                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                tabIndex = index
                            },
                            shape = SegmentedButtonDefaults.itemShape(index, tabs.size),
                            modifier = Modifier.testTag("date_tab_$index")
                        ) {
                            Text(
                                text = label,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (tabIndex == 0) {
                    // Date difference cards
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DateSelectorRow(
                                label = stringResource(R.string.date_from_label),
                                formattedDate = startDate.format(dateFormatter),
                                tag = "date_diff_start",
                                onClick = {
                                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                    activePicker = DatePickerTarget.DIFF_START
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                IconButton(
                                    onClick = {
                                        PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                        val tmp = startEpochDay
                                        startEpochDay = endEpochDay
                                        endEpochDay = tmp
                                    },
                                    modifier = Modifier.testTag("date_swap_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = stringResource(R.string.cd_date_swap),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }

                            DateSelectorRow(
                                label = stringResource(R.string.date_to_label),
                                formattedDate = endDate.format(dateFormatter),
                                tag = "date_diff_end",
                                onClick = {
                                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                    activePicker = DatePickerTarget.DIFF_END
                                }
                            )
                        }
                    }

                    // Difference Result Card
                    val summaryText = formatPeriodSummary(
                        years = difference.years,
                        months = difference.months,
                        days = difference.days
                    )
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("date_diff_result_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.date_difference_heading),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.semantics { heading() }
                            )
                            AnimatedContent(
                                targetState = summaryText,
                                transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
                                label = "date_diff_summary"
                            ) { animatedSummary ->
                                Text(
                                    text = animatedSummary,
                                    style = TextStyle(
                                        fontFamily = appFontFamily,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.16f)
                            )
                            Text(
                                text = stringResource(R.string.date_total_days_value, difference.totalDays),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.date_total_weeks_value,
                                    difference.totalWeeks,
                                    difference.remainingWeekDays
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                            if (difference.isEndBeforeStart) {
                                Text(
                                    text = stringResource(R.string.date_end_before_start_note),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                } else {
                    // Add / Subtract from date
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            DateSelectorRow(
                                label = stringResource(R.string.date_start_label),
                                formattedDate = offsetStartDate.format(dateFormatter),
                                tag = "date_offset_start",
                                onClick = {
                                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                    activePicker = DatePickerTarget.OFFSET_START
                                }
                            )

                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                            ) {
                                val ops = listOf(
                                    true to stringResource(R.string.date_action_add),
                                    false to stringResource(R.string.date_action_subtract)
                                )
                                ops.forEachIndexed { idx, (add, label) ->
                                    SegmentedButton(
                                        selected = isAddMode == add,
                                        onClick = {
                                            PlatformCompat.performHaptic(
                                                view,
                                                hapticsEnabled,
                                                CalculatorHapticType.KEY_PRESS
                                            )
                                            isAddMode = add
                                        },
                                        shape = SegmentedButtonDefaults.itemShape(idx, ops.size),
                                        modifier = Modifier.testTag(if (add) "date_op_add" else "date_op_sub")
                                    ) {
                                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = yearsInput,
                                    onValueChange = { yearsInput = sanitizeNonNegativeInt(it, 4) },
                                    label = { Text(stringResource(R.string.date_years_label), maxLines = 1) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("date_offset_years")
                                )
                                OutlinedTextField(
                                    value = monthsInput,
                                    onValueChange = { monthsInput = sanitizeNonNegativeInt(it, 4) },
                                    label = { Text(stringResource(R.string.date_months_label), maxLines = 1) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("date_offset_months")
                                )
                                OutlinedTextField(
                                    value = daysInput,
                                    onValueChange = { daysInput = sanitizeNonNegativeInt(it, 5) },
                                    label = { Text(stringResource(R.string.date_days_label), maxLines = 1) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("date_offset_days")
                                )
                            }
                        }
                    }

                    // Resulting date card
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("date_offset_result_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.date_result_heading),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.semantics { heading() }
                            )
                            AnimatedContent(
                                targetState = shiftedDate.format(fullDateFormatter),
                                transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
                                label = "date_offset_result"
                            ) { animatedDate ->
                                Text(
                                    text = animatedDate,
                                    style = TextStyle(
                                        fontFamily = appFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    val target = activePicker
    if (target != null) {
        val initialDate = when (target) {
            DatePickerTarget.DIFF_START -> startDate
            DatePickerTarget.DIFF_END -> endDate
            DatePickerTarget.OFFSET_START -> offsetStartDate
        }
        MaterialDatePickerModal(
            initialDate = initialDate,
            onConfirm = { picked ->
                when (target) {
                    DatePickerTarget.DIFF_START -> startEpochDay = picked.toEpochDay()
                    DatePickerTarget.DIFF_END -> endEpochDay = picked.toEpochDay()
                    DatePickerTarget.OFFSET_START -> offsetStartEpochDay = picked.toEpochDay()
                }
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
internal fun DateSelectorRow(
    label: String,
    formattedDate: String,
    tag: String,
    onClick: () -> Unit
) {
    val desc = stringResource(R.string.cd_pick_date, label, formattedDate)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .semantics(mergeDescendants = true) { contentDescription = desc }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MaterialDatePickerModal(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val initialUtcMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    var dismissed by remember { mutableStateOf(false) }

    DatePickerDialog(
        onDismissRequest = {
            if (!dismissed) {
                dismissed = true
                onDismiss()
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (dismissed) return@TextButton
                    dismissed = true
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onConfirm(picked)
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(stringResource(R.string.action_done))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (!dismissed) {
                        dismissed = true
                        onDismiss()
                    }
                }
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    ) {
        AnimatedDialogContent {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
internal fun formatPeriodSummary(years: Int, months: Int, days: Int): String {
    val parts = buildList {
        if (years > 0) add(stringResource(R.string.date_unit_years, years))
        if (months > 0) add(stringResource(R.string.date_unit_months, months))
        if (days > 0 || isEmpty()) add(stringResource(R.string.date_unit_days, days))
    }
    return parts.joinToString(", ")
}

private fun sanitizeNonNegativeInt(raw: String, maxDigits: Int): String {
    return raw.filter { it.isDigit() }.take(maxDigits)
}
