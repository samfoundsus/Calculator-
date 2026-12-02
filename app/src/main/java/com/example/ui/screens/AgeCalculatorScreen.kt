package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.tools.DateAgeCalculator
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class AgePickerTarget {
    BIRTH_DATE,
    AS_OF_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgeCalculatorScreen(
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    val today = remember { LocalDate.now() }

    var birthEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var asOfEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var activePicker by remember { mutableStateOf<AgePickerTarget?>(null) }

    val birthDate = remember(birthEpochDay) { birthEpochDay?.let { LocalDate.ofEpochDay(it) } }
    val asOfDate = remember(asOfEpochDay) { LocalDate.ofEpochDay(asOfEpochDay) }

    val mediumDateFmt = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val fullDateFmt = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }

    val ageResult = remember(birthDate, asOfDate) {
        birthDate?.let { DateAgeCalculator.calculateAge(it, asOfDate) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_age_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("age_back_button")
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
                        modifier = Modifier.testTag("age_mode_switcher_button")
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
                .navigationBarsPadding(),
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
                            label = stringResource(R.string.age_birth_date_label),
                            formattedDate = birthDate?.format(mediumDateFmt)
                                ?: stringResource(R.string.age_pick_birth_date_hint),
                            tag = "age_birth_date_picker",
                            onClick = {
                                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                activePicker = AgePickerTarget.BIRTH_DATE
                            }
                        )
                        DateSelectorRow(
                            label = stringResource(R.string.age_as_of_date_label),
                            formattedDate = asOfDate.format(mediumDateFmt),
                            tag = "age_as_of_date_picker",
                            onClick = {
                                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                                activePicker = AgePickerTarget.AS_OF_DATE
                            }
                        )
                    }
                }

                when {
                    birthDate == null -> {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.age_empty_prompt),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    ageResult == null -> {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("age_invalid_card")
                        ) {
                            Text(
                                text = stringResource(R.string.age_future_birth_error),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }

                    else -> {
                        // Exact Age Card
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("age_result_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.age_exact_heading),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    modifier = Modifier.semantics { heading() }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    AgeMetricColumn(
                                        value = ageResult.years.toString(),
                                        label = stringResource(R.string.date_years_label),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AgeMetricColumn(
                                        value = ageResult.months.toString(),
                                        label = stringResource(R.string.date_months_label),
                                        modifier = Modifier.weight(1f)
                                    )
                                    AgeMetricColumn(
                                        value = ageResult.days.toString(),
                                        label = stringResource(R.string.date_days_label),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f)
                                )

                                Text(
                                    text = stringResource(R.string.age_total_days_lived, ageResult.totalDaysLived),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // Next Birthday Countdown Card
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("age_next_birthday_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.age_next_birthday_heading),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val countdownText = if (ageResult.isBirthdayToday) {
                                        stringResource(R.string.age_birthday_today)
                                    } else {
                                        stringResource(
                                            R.string.age_days_until_birthday,
                                            ageResult.daysUntilNextBirthday
                                        )
                                    }
                                    AnimatedContent(
                                        targetState = countdownText,
                                        transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
                                        label = "age_birthday_countdown"
                                    ) { animatedCountdown ->
                                        Text(
                                            text = animatedCountdown,
                                            style = TextStyle(
                                                fontFamily = appFontFamily,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = ageResult.nextBirthdayDate.format(fullDateFmt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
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
        val initial = when (target) {
            AgePickerTarget.BIRTH_DATE -> birthDate ?: today.minusYears(25)
            AgePickerTarget.AS_OF_DATE -> asOfDate
        }
        MaterialDatePickerModal(
            initialDate = initial,
            onConfirm = { picked ->
                when (target) {
                    AgePickerTarget.BIRTH_DATE -> birthEpochDay = picked.toEpochDay()
                    AgePickerTarget.AS_OF_DATE -> asOfEpochDay = picked.toEpochDay()
                }
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun AgeMetricColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val appFontFamily = LocalAppFontFamily.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = value,
            transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
            label = "age_metric_value"
        ) { animatedValue ->
            Text(
                text = animatedValue,
                style = TextStyle(
                    fontFamily = appFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        )
    }
}
