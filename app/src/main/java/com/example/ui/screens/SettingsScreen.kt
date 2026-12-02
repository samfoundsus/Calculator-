package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppConfig
import com.example.BuildConfig
import com.example.R
import com.example.converter.ConverterCatalog
import com.example.data.settings.AngleUnit
import com.example.data.settings.AppFont
import com.example.data.settings.CalculatorSettings
import com.example.data.settings.HistoryLimit
import com.example.data.settings.RatesUpdateFrequency
import com.example.data.settings.ThemeMode
import com.example.data.settings.UnitSystem
import com.example.math.ExpressionFormatter
import com.example.ui.CalculatorViewModel
import com.example.ui.UpdaterStatusMessage
import com.example.ui.components.UnitPickerBottomSheet
import com.example.ui.components.updaterStatusText
import com.example.ui.theme.AnimatedDialogContent
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.appAnimateItemModifier
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled
import com.example.updater.UpdateErrorReason
import kotlinx.coroutines.launch
import java.math.BigDecimal
import kotlin.math.roundToInt

private enum class CardGroupPosition {
    TOP, MIDDLE, BOTTOM, SINGLE
}

private fun groupedCardShape(position: CardGroupPosition): Shape = when (position) {
    CardGroupPosition.TOP -> RoundedCornerShape(
        topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp
    )
    CardGroupPosition.MIDDLE -> RoundedCornerShape(6.dp)
    CardGroupPosition.BOTTOM -> RoundedCornerShape(
        topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp
    )
    CardGroupPosition.SINGLE -> RoundedCornerShape(24.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: CalculatorViewModel,
    onNavigateBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updaterState by viewModel.updaterState.collectAsStateWithLifecycle()
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val dynamicColorSupported = remember { PlatformCompat.isDynamicColorSupported() }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    var showThemeDialog by remember { mutableStateOf(false) }
    var showPrecisionDialog by remember { mutableStateOf(false) }
    var showHistoryLimitDialog by remember { mutableStateOf(false) }
    var showDefaultCurrencyPicker by remember { mutableStateOf(false) }
    var showRatesFrequencyDialog by remember { mutableStateOf(false) }
    var showChangelogDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val feedbackEmail = AppConfig.FEEDBACK_EMAIL
    val noEmailMessage = stringResource(R.string.feedback_no_email_app, feedbackEmail)
    val feedbackSubject = stringResource(R.string.feedback_subject, BuildConfig.VERSION_NAME)
    val feedbackBody = stringResource(
        R.string.feedback_body,
        BuildConfig.VERSION_NAME,
        BuildConfig.VERSION_CODE,
        Build.VERSION.RELEASE ?: "Unknown",
        Build.VERSION.SDK_INT
    )

    // Surface friendly snackbar feedback for manual update checks
    LaunchedEffect(viewModel, context) {
        viewModel.updaterSnackbar.collect { status ->
            val msg = when (status) {
                UpdaterStatusMessage.NotConfigured -> context.getString(R.string.update_not_configured)
                UpdaterStatusMessage.NoUpdatesAvailable -> context.getString(R.string.update_none_available)
                UpdaterStatusMessage.UpToDate -> context.getString(R.string.update_up_to_date)
                is UpdaterStatusMessage.UpdateAvailable ->
                    context.getString(R.string.update_available_badge, status.tagName)
                is UpdaterStatusMessage.Error -> when (status.reason) {
                    UpdateErrorReason.NO_INTERNET -> context.getString(R.string.update_error_no_internet)
                    UpdateErrorReason.RATE_LIMITED -> context.getString(R.string.update_error_rate_limit)
                    UpdateErrorReason.DOWNLOAD_FAILED -> context.getString(R.string.update_error_download_failed)
                    UpdateErrorReason.INSTALL_FAILED -> context.getString(R.string.update_error_install_failed)
                    UpdateErrorReason.GENERIC -> context.getString(R.string.update_error_generic)
                }
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 32.dp
                )
            ) {
                // --- Section 1: Appearance ---
                item(key = "header_appearance") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_appearance),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_appearance") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val themeLabel = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                            ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                            ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                        }
                        SettingsNavigationCard(
                            icon = Icons.Rounded.Contrast,
                            title = stringResource(R.string.settings_theme_title),
                            subtitle = themeLabel,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_theme",
                            onClick = { showThemeDialog = true }
                        )

                        SettingsSwitchCard(
                            icon = Icons.Rounded.Palette,
                            title = stringResource(R.string.settings_dynamic_color_title),
                            subtitle = if (dynamicColorSupported) {
                                stringResource(R.string.settings_dynamic_color_subtitle)
                            } else {
                                stringResource(R.string.settings_dynamic_color_unavailable)
                            },
                            checked = dynamicColorSupported && settings.dynamicColor,
                            enabled = dynamicColorSupported,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_dynamic_color",
                            onCheckedChange = viewModel::setDynamicColor
                        )

                        SettingsFontCard(
                            appFont = settings.appFont,
                            position = CardGroupPosition.MIDDLE,
                            onSelectFont = viewModel::setAppFont
                        )

                        SettingsSwitchCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = stringResource(R.string.settings_app_animations_title),
                            subtitle = if (systemAnimationsEnabled) {
                                stringResource(R.string.settings_app_animations_subtitle)
                            } else {
                                stringResource(R.string.settings_app_animations_system_off)
                            },
                            checked = settings.appAnimations && systemAnimationsEnabled,
                            enabled = systemAnimationsEnabled,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_app_animations",
                            onCheckedChange = viewModel::setAppAnimations
                        )

                        SettingsSwitchCard(
                            icon = Icons.Rounded.Animation,
                            title = stringResource(R.string.settings_key_animations_title),
                            subtitle = if (systemAnimationsEnabled) {
                                stringResource(R.string.settings_key_animations_subtitle)
                            } else {
                                stringResource(R.string.settings_key_animations_system_off)
                            },
                            checked = settings.keyAnimations && systemAnimationsEnabled,
                            enabled = systemAnimationsEnabled,
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_key_animations",
                            onCheckedChange = viewModel::setKeyAnimations
                        )
                    }
                }

                item(key = "spacer_appearance") { Spacer(modifier = Modifier.height(24.dp)) }

                // --- Section 2: Calculator ---
                item(key = "header_calculator") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_calculator),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_calculator") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SettingsSwitchCard(
                            icon = Icons.Rounded.Vibration,
                            title = stringResource(R.string.settings_haptics_title),
                            subtitle = stringResource(R.string.settings_haptics_subtitle),
                            checked = settings.hapticsEnabled,
                            enabled = true,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_haptics",
                            onCheckedChange = viewModel::setHapticsEnabled
                        )

                        SettingsNavigationCard(
                            icon = Icons.Rounded.Pin,
                            title = stringResource(R.string.settings_precision_title),
                            subtitle = stringResource(
                                R.string.settings_precision_subtitle,
                                settings.decimalPrecision
                            ),
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_decimal_precision",
                            onClick = { showPrecisionDialog = true }
                        )

                        SettingsAngleUnitCard(
                            angleUnit = settings.angleUnit,
                            position = CardGroupPosition.MIDDLE,
                            onSelectAngleUnit = viewModel::setAngleUnit
                        )

                        val historySizeSubtitle = settings.historyLimit.maxEntries?.let { max ->
                            stringResource(R.string.settings_history_size_entries, max)
                        } ?: stringResource(R.string.settings_history_size_unlimited)

                        SettingsNavigationCard(
                            icon = Icons.Rounded.History,
                            title = stringResource(R.string.settings_history_size_title),
                            subtitle = historySizeSubtitle,
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_history_size",
                            onClick = { showHistoryLimitDialog = true }
                        )
                    }
                }

                item(key = "spacer_calculator") { Spacer(modifier = Modifier.height(24.dp)) }

                // --- Section 3: Converters ---
                item(key = "header_converters") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_converters),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_converters") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val currencyName = remember(settings.defaultCurrency) {
                            ConverterCatalog.popularCurrencies
                                .firstOrNull { it.id == settings.defaultCurrency }
                                ?.let { "${it.id} · ${it.name}" }
                                ?: settings.defaultCurrency
                        }
                        SettingsNavigationCard(
                            icon = Icons.Rounded.AttachMoney,
                            title = stringResource(R.string.settings_default_currency_title),
                            subtitle = currencyName,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_default_currency",
                            onClick = { showDefaultCurrencyPicker = true }
                        )

                        SettingsUnitSystemCard(
                            unitSystem = settings.defaultUnitSystem,
                            position = CardGroupPosition.MIDDLE,
                            onSelectUnitSystem = viewModel::setDefaultUnitSystem
                        )

                        val frequencySubtitle = when (settings.ratesUpdateFrequency) {
                            RatesUpdateFrequency.ALWAYS -> stringResource(R.string.settings_rates_freq_always)
                            RatesUpdateFrequency.HOURS_6 -> stringResource(R.string.settings_rates_freq_6h)
                            RatesUpdateFrequency.DAILY -> stringResource(R.string.settings_rates_freq_daily)
                            RatesUpdateFrequency.MANUAL -> stringResource(R.string.settings_rates_freq_manual)
                        }
                        SettingsNavigationCard(
                            icon = Icons.Rounded.Sync,
                            title = stringResource(R.string.settings_rates_frequency_title),
                            subtitle = frequencySubtitle,
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_rates_frequency",
                            onClick = { showRatesFrequencyDialog = true }
                        )
                    }
                }

                item(key = "spacer_converters") { Spacer(modifier = Modifier.height(24.dp)) }

                // --- Section 4: Updates ---
                item(key = "header_updates") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_updates),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_updates") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SettingsInfoCard(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.settings_version_title),
                            subtitle = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            position = CardGroupPosition.TOP,
                            testTag = "setting_version"
                        )

                        val checkUpdatesSubtitle = when {
                            updaterState.isChecking -> stringResource(R.string.settings_check_updates_checking)
                            updaterState.statusMessage != null -> updaterStatusText(updaterState.statusMessage!!)
                            AppConfig.UPDATE_REPO.isBlank() -> stringResource(R.string.update_not_configured)
                            else -> stringResource(R.string.settings_check_updates_subtitle)
                        }

                        SettingsNavigationCard(
                            icon = Icons.Rounded.SystemUpdate,
                            title = stringResource(R.string.settings_check_updates_title),
                            subtitle = checkUpdatesSubtitle,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_check_updates",
                            onClick = { viewModel.checkForUpdatesManually() },
                            trailingContent = if (updaterState.isChecking) {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            } else {
                                null
                            }
                        )

                        SettingsSwitchCard(
                            icon = Icons.Rounded.Schedule,
                            title = stringResource(R.string.settings_auto_check_title),
                            subtitle = stringResource(R.string.settings_auto_check_subtitle),
                            checked = settings.autoCheckUpdates,
                            enabled = true,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_auto_check_updates",
                            onCheckedChange = viewModel::setAutoCheckUpdates
                        )

                        val changelogTag = updaterState.availableRelease?.tagName
                            ?: settings.latestKnownVersionTag
                        val changelogSubtitle = if (changelogTag.isNotBlank()) {
                            stringResource(R.string.settings_changelog_subtitle_version, changelogTag)
                        } else {
                            stringResource(
                                R.string.settings_changelog_subtitle_default,
                                BuildConfig.VERSION_NAME
                            )
                        }

                        SettingsNavigationCard(
                            icon = Icons.Rounded.NewReleases,
                            title = stringResource(R.string.settings_changelog_title),
                            subtitle = changelogSubtitle,
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_latest_changelog",
                            onClick = { showChangelogDialog = true }
                        )
                    }
                }

                item(key = "spacer_updates") { Spacer(modifier = Modifier.height(24.dp)) }

                // --- Section 5: About ---
                item(key = "header_about") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_about),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_about") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SettingsNavigationCard(
                            icon = Icons.Rounded.PrivacyTip,
                            title = stringResource(R.string.settings_privacy_title),
                            subtitle = stringResource(R.string.settings_privacy_subtitle),
                            position = CardGroupPosition.TOP,
                            testTag = "setting_privacy_policy",
                            onClick = { showPrivacyDialog = true }
                        )

                        SettingsInfoCard(
                            icon = Icons.Rounded.TextFields,
                            title = stringResource(R.string.settings_about_font_title),
                            subtitle = stringResource(R.string.settings_about_font_subtitle),
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_about_font"
                        )

                        SettingsNavigationCard(
                            icon = Icons.Rounded.Feedback,
                            title = stringResource(R.string.settings_feedback_title),
                            subtitle = stringResource(R.string.settings_feedback_subtitle),
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_send_feedback",
                            onClick = {
                                val mailtoUri = Uri.parse(
                                    "mailto:${Uri.encode(feedbackEmail)}" +
                                        "?subject=${Uri.encode(feedbackSubject)}" +
                                        "&body=${Uri.encode(feedbackBody)}"
                                )
                                val intent = Intent(Intent.ACTION_SENDTO, mailtoUri)
                                try {
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    coroutineScope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(noEmailMessage)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.settings_theme_title)) },
            text = {
                AnimatedDialogContent {
                    Column {
                        val options = listOf(
                            ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                            ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                            ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
                        )
                        options.forEach { (mode, label) ->
                            DialogRadioRow(
                                label = label,
                                selected = settings.themeMode == mode,
                                onSelect = {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showPrecisionDialog) {
        var sliderValue by remember(settings.decimalPrecision) {
            mutableIntStateOf(settings.decimalPrecision)
        }
        val piSample = remember(sliderValue) {
            ExpressionFormatter.formatForDisplay(
                BigDecimal("3.14159265358979323846"),
                sliderValue
            )
        }

        AlertDialog(
            onDismissRequest = { showPrecisionDialog = false },
            title = { Text(stringResource(R.string.settings_precision_dialog_title)) },
            text = {
                AnimatedDialogContent {
                    Column {
                        Text(
                            text = stringResource(R.string.settings_precision_subtitle, sliderValue),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.settings_precision_preview, piSample),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Slider(
                            value = sliderValue.toFloat(),
                            onValueChange = {
                                val next = it.roundToInt()
                                sliderValue = next
                                viewModel.setDecimalPrecision(next)
                            },
                            valueRange = CalculatorSettings.MIN_DECIMAL_PRECISION.toFloat()..
                                CalculatorSettings.MAX_DECIMAL_PRECISION.toFloat(),
                            steps = CalculatorSettings.MAX_DECIMAL_PRECISION -
                                CalculatorSettings.MIN_DECIMAL_PRECISION - 1,
                            modifier = Modifier.testTag("decimal_precision_slider")
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrecisionDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (showHistoryLimitDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryLimitDialog = false },
            title = { Text(stringResource(R.string.settings_history_size_title)) },
            text = {
                AnimatedDialogContent {
                    Column {
                        HistoryLimit.entries.forEach { limit ->
                            val label = limit.maxEntries?.let {
                                stringResource(R.string.settings_history_size_entries, it)
                            } ?: stringResource(R.string.settings_history_size_unlimited)
                            DialogRadioRow(
                                label = label,
                                selected = settings.historyLimit == limit,
                                onSelect = {
                                    viewModel.setHistoryLimit(limit)
                                    showHistoryLimitDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryLimitDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showDefaultCurrencyPicker) {
        UnitPickerBottomSheet(
            title = stringResource(R.string.settings_default_currency_title),
            units = ConverterCatalog.popularCurrencies,
            selectedUnitId = settings.defaultCurrency,
            isCurrency = true,
            onSelect = { unit ->
                viewModel.setDefaultCurrency(unit.id)
                showDefaultCurrencyPicker = false
            },
            onDismiss = { showDefaultCurrencyPicker = false }
        )
    }

    if (showRatesFrequencyDialog) {
        AlertDialog(
            onDismissRequest = { showRatesFrequencyDialog = false },
            title = { Text(stringResource(R.string.settings_rates_frequency_title)) },
            text = {
                AnimatedDialogContent {
                    Column {
                        val options = listOf(
                            RatesUpdateFrequency.ALWAYS to stringResource(R.string.settings_rates_freq_always),
                            RatesUpdateFrequency.HOURS_6 to stringResource(R.string.settings_rates_freq_6h),
                            RatesUpdateFrequency.DAILY to stringResource(R.string.settings_rates_freq_daily),
                            RatesUpdateFrequency.MANUAL to stringResource(R.string.settings_rates_freq_manual)
                        )
                        options.forEach { (freq, label) ->
                            DialogRadioRow(
                                label = label,
                                selected = settings.ratesUpdateFrequency == freq,
                                onSelect = {
                                    viewModel.setRatesUpdateFrequency(freq)
                                    showRatesFrequencyDialog = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRatesFrequencyDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showChangelogDialog) {
        val displayVersion = updaterState.availableRelease?.tagName?.takeIf { it.isNotBlank() }
            ?: settings.latestKnownVersionTag.takeIf { it.isNotBlank() }
            ?: "v${BuildConfig.VERSION_NAME}"
        val changelogBody = updaterState.availableRelease?.releaseNotes?.takeIf { it.isNotBlank() }
            ?: settings.latestKnownChangelog.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.changelog_builtin_latest)

        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text("${stringResource(R.string.settings_changelog_title)} ($displayVersion)")
            },
            text = {
                AnimatedDialogContent {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = changelogBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChangelogDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(stringResource(R.string.settings_privacy_title)) },
            text = {
                AnimatedDialogContent {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = stringResource(R.string.privacy_policy_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = 16.dp, bottom = 8.dp, top = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun SettingsNavigationCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    position: CardGroupPosition,
    testTag: String,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val shape = groupedCardShape(position)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                val animationsEnabled = LocalAppAnimationsEnabled.current
                AnimatedContent(
                    targetState = subtitle,
                    transitionSpec = { AppMotion.subtleFadeTransition(animationsEnabled) },
                    label = "settings_nav_subtitle"
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(12.dp))
                trailingContent()
            }
        }
    }
}

@Composable
private fun SettingsInfoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    position: CardGroupPosition,
    testTag: String
) {
    val shape = groupedCardShape(position)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    position: CardGroupPosition,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val shape = groupedCardShape(position)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .alpha(if (enabled) 1f else 0.6f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsAngleUnitCard(
    angleUnit: AngleUnit,
    position: CardGroupPosition,
    onSelectAngleUnit: (AngleUnit) -> Unit
) {
    val shape = groupedCardShape(position)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_angle_unit"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Architecture,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_angle_unit_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (angleUnit == AngleUnit.DEGREES) {
                                R.string.settings_angle_deg
                            } else {
                                R.string.settings_angle_rad
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                val options = listOf(
                    AngleUnit.DEGREES to stringResource(R.string.settings_angle_deg_short),
                    AngleUnit.RADIANS to stringResource(R.string.settings_angle_rad_short)
                )
                options.forEachIndexed { index, (unit, label) ->
                    SegmentedButton(
                        selected = angleUnit == unit,
                        onClick = { onSelectAngleUnit(unit) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size
                        ),
                        modifier = Modifier.testTag("angle_unit_${unit.key}")
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialogRadioRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsUnitSystemCard(
    unitSystem: UnitSystem,
    position: CardGroupPosition,
    onSelectUnitSystem: (UnitSystem) -> Unit
) {
    val shape = groupedCardShape(position)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_default_units"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Straighten,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_default_units_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (unitSystem == UnitSystem.METRIC) {
                                R.string.settings_units_metric
                            } else {
                                R.string.settings_units_imperial
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    UnitSystem.METRIC to stringResource(R.string.settings_units_metric_short),
                    UnitSystem.IMPERIAL to stringResource(R.string.settings_units_imperial_short)
                )
                options.forEachIndexed { index, (system, label) ->
                    SegmentedButton(
                        selected = unitSystem == system,
                        onClick = { onSelectUnitSystem(system) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size
                        ),
                        modifier = Modifier.testTag("default_units_${system.key}")
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsFontCard(
    appFont: AppFont,
    position: CardGroupPosition,
    onSelectFont: (AppFont) -> Unit
) {
    val shape = groupedCardShape(position)
    val animationsEnabled = LocalAppAnimationsEnabled.current
    val subtitle = stringResource(
        if (appFont == AppFont.APP_FONT) {
            R.string.settings_font_app_subtitle
        } else {
            R.string.settings_font_system_subtitle
        }
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_font"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.TextFields,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_font_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedContent(
                        targetState = subtitle,
                        transitionSpec = { AppMotion.subtleFadeTransition(animationsEnabled) },
                        label = "settings_font_subtitle"
                    ) { text ->
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    AppFont.APP_FONT to stringResource(R.string.settings_font_app),
                    AppFont.SYSTEM to stringResource(R.string.settings_font_system)
                )
                options.forEachIndexed { index, (font, label) ->
                    SegmentedButton(
                        selected = appFont == font,
                        onClick = { onSelectFont(font) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = options.size
                        ),
                        modifier = Modifier.testTag("font_option_${font.key}")
                    ) {
                        Text(label)
                    }
                }
            }
        }
    }
}
