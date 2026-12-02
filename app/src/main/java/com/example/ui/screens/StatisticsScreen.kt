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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.example.math.ExpressionFormatter
import com.example.tools.StatisticsEngine
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    decimalPrecision: Int,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    var rawInput by rememberSaveable { mutableStateOf("") }

    val parsedValues = remember(rawInput) { StatisticsEngine.parseNumberList(rawInput) }
    val stats = remember(parsedValues) { StatisticsEngine.calculate(parsedValues) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_statistics_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("stats_back_button")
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
                        modifier = Modifier.testTag("stats_mode_switcher_button")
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = rawInput,
                            onValueChange = { rawInput = it },
                            label = { Text(stringResource(R.string.stats_input_label)) },
                            placeholder = { Text(stringResource(R.string.stats_input_placeholder)) },
                            supportingText = {
                                Text(
                                    text = stringResource(R.string.stats_parsed_count, parsedValues.size)
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stats_number_input")
                        )

                        if (rawInput.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        PlatformCompat.performHaptic(
                                            view,
                                            hapticsEnabled,
                                            CalculatorHapticType.CLEAR
                                        )
                                        rawInput = ""
                                    },
                                    modifier = Modifier.testTag("stats_clear_button")
                                ) {
                                    Text(stringResource(R.string.action_clear))
                                }
                            }
                        }
                    }
                }

                AnimatedContent(
                    targetState = stats == null,
                    transitionSpec = { AppMotion.subtleFadeTransition(appAnimationsEnabled) },
                    label = "stats_content_state"
                ) { isEmpty ->
                    if (isEmpty || stats == null) {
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
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.stats_empty_prompt),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            val fmt = { bd: java.math.BigDecimal ->
                                ExpressionFormatter.formatForDisplay(bd, decimalPrecision.coerceAtMost(8))
                            }

                    // Primary Summary Card (Mean & Median)
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_summary_heading),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.semantics { heading() }
                            )
                            StatRow(
                                label = stringResource(R.string.stats_mean),
                                value = fmt(stats.mean),
                                emphasized = true,
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatRow(
                                label = stringResource(R.string.stats_median),
                                value = fmt(stats.median),
                                emphasized = true,
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatRow(
                                label = stringResource(R.string.stats_mode),
                                value = if (stats.hasMode) {
                                    stats.modes.joinToString(", ") { fmt(it) }
                                } else {
                                    stringResource(R.string.stats_no_mode)
                                },
                                emphasized = false,
                                textColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    // Totals & Range Card
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_basics_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_basics_heading),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.semantics { heading() }
                            )
                            StatRow(stringResource(R.string.stats_count), stats.count.toString())
                            StatRow(stringResource(R.string.stats_sum), fmt(stats.sum))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            StatRow(stringResource(R.string.stats_min), fmt(stats.min))
                            StatRow(stringResource(R.string.stats_max), fmt(stats.max))
                            StatRow(stringResource(R.string.stats_range), fmt(stats.range))
                        }
                    }

                    // Variance & Standard Deviation Card (Population & Sample)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stats_spread_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_spread_heading),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                modifier = Modifier.semantics { heading() }
                            )
                            val fg = MaterialTheme.colorScheme.onSecondaryContainer
                            StatRow(
                                label = stringResource(R.string.stats_pop_variance),
                                value = fmt(stats.populationVariance),
                                textColor = fg
                            )
                            StatRow(
                                label = stringResource(R.string.stats_pop_stddev),
                                value = fmt(stats.populationStdDev),
                                textColor = fg
                            )
                            HorizontalDivider(color = fg.copy(alpha = 0.16f))
                            StatRow(
                                label = stringResource(R.string.stats_sample_variance),
                                value = stats.sampleVariance?.let(fmt) ?: stringResource(R.string.stats_needs_two),
                                textColor = fg
                            )
                            StatRow(
                                label = stringResource(R.string.stats_sample_stddev),
                                value = stats.sampleStdDev?.let(fmt) ?: stringResource(R.string.stats_needs_two),
                                textColor = fg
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
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    emphasized: Boolean = false,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    val appFontFamily = LocalAppFontFamily.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = textColor.copy(alpha = 0.85f),
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = appFontFamily,
                fontSize = if (emphasized) 22.sp else 18.sp,
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = textColor,
            textAlign = TextAlign.End
        )
    }
}
