package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.data.settings.ContrastLevel
import com.example.data.settings.HistoryLimit
import com.example.data.settings.RatesUpdateFrequency
import com.example.data.settings.ThemeMode
import com.example.data.settings.UnitSystem
import com.example.math.ExpressionFormatter
import com.example.ui.CalculatorViewModel
import com.example.ui.UpdaterStatusMessage
import com.example.ui.components.ConnectedSegmentGroup
import com.example.ui.components.ExpressiveLoadingIndicator
import com.example.ui.components.ExpressiveSwitch
import com.example.ui.components.UnitPickerBottomSheet
import com.example.ui.components.updaterStatusText
import com.example.ui.theme.AnimatedDialogContent
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.appAnimateItemModifier
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled
import kotlinx.coroutines.launch
import java.math.BigDecimal
import kotlin.math.roundToInt

private enum class CardGroupPosition {
    TOP, MIDDLE, BOTTOM, SINGLE
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun rememberGroupedCardShape(
    position: CardGroupPosition,
    isPressed: Boolean
): Shape {
    val outerBase = 24.dp
    val innerBase = 6.dp
    val pressedInner = 16.dp
    val topTarget = when {
        isPressed -> pressedInner
        position == CardGroupPosition.TOP || position == CardGroupPosition.SINGLE -> outerBase
        else -> innerBase
    }
    val bottomTarget = when {
        isPressed -> pressedInner
        position == CardGroupPosition.BOTTOM || position == CardGroupPosition.SINGLE -> outerBase
        else -> innerBase
    }
    val top by animateDpAsState(topTarget, MaterialTheme.motionScheme.fastSpatialSpec(), label = "card_top")
    val bottom by animateDpAsState(bottomTarget, MaterialTheme.motionScheme.fastSpatialSpec(), label = "card_bottom")
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val githubRepo = BuildConfig.GITHUB_REPO.trim()
    val updatesEnabled = githubRepo.isNotEmpty()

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
    var licensesExpanded by remember { mutableStateOf(false) }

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
            LargeFlexibleTopAppBar(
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
                colors = TopAppBarDefaults.topAppBarColors(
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
                    .widthIn(max = 600.dp),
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
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        // Contrast card (matching reference screenshot 2)
                        SettingsContrastCard(
                            contrastLevel = settings.contrastLevel,
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.TOP,
                            onSelectContrast = viewModel::setContrastLevel
                        )

                        val themeLabel = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                            ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                            ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                        }
                        SettingsNavigationCard(
                            title = stringResource(R.string.settings_theme_title),
                            subtitle = themeLabel,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_theme",
                            onClick = { showThemeDialog = true }
                        )

                        SettingsSwitchCard(
                            title = stringResource(R.string.settings_dynamic_color_title),
                            subtitle = if (dynamicColorSupported) {
                                stringResource(R.string.settings_dynamic_color_subtitle)
                            } else {
                                stringResource(R.string.settings_dynamic_color_unavailable)
                            },
                            checked = dynamicColorSupported && settings.dynamicColor,
                            enabled = dynamicColorSupported,
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_dynamic_color",
                            onCheckedChange = viewModel::setDynamicColor
                        )

                        SettingsFontCard(
                            appFont = settings.appFont,
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.MIDDLE,
                            onSelectFont = viewModel::setAppFont
                        )

                        SettingsSwitchCard(
                            title = stringResource(R.string.settings_app_animations_title),
                            subtitle = if (systemAnimationsEnabled) {
                                stringResource(R.string.settings_app_animations_subtitle)
                            } else {
                                stringResource(R.string.settings_app_animations_system_off)
                            },
                            checked = settings.appAnimations && systemAnimationsEnabled,
                            enabled = systemAnimationsEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_app_animations",
                            onCheckedChange = viewModel::setAppAnimations
                        )

                        SettingsSwitchCard(
                            title = stringResource(R.string.settings_key_animations_title),
                            subtitle = if (systemAnimationsEnabled) {
                                stringResource(R.string.settings_key_animations_subtitle)
                            } else {
                                stringResource(R.string.settings_key_animations_system_off)
                            },
                            checked = settings.keyAnimations && systemAnimationsEnabled,
                            enabled = systemAnimationsEnabled,
                            hapticsEnabled = settings.hapticsEnabled,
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
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SettingsSwitchCard(
                            title = stringResource(R.string.settings_haptics_title),
                            subtitle = stringResource(R.string.settings_haptics_subtitle),
                            checked = settings.hapticsEnabled,
                            enabled = true,
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_haptics",
                            onCheckedChange = viewModel::setHapticsEnabled
                        )

                        SettingsNavigationCard(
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
                            hapticsEnabled = settings.hapticsEnabled,
                            position = CardGroupPosition.MIDDLE,
                            onSelectAngleUnit = viewModel::setAngleUnit
                        )

                        val historySizeSubtitle = settings.historyLimit.maxEntries?.let { max ->
                            stringResource(R.string.settings_history_size_entries, max)
                        } ?: stringResource(R.string.settings_history_size_unlimited)

                        SettingsNavigationCard(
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
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val currencyName = remember(settings.defaultCurrency) {
                            ConverterCatalog.popularCurrencies
                                .firstOrNull { it.id == settings.defaultCurrency }
                                ?.let { "${it.id} · ${it.name}" }
                                ?: settings.defaultCurrency
                        }
                        SettingsNavigationCard(
                            title = stringResource(R.string.settings_default_currency_title),
                            subtitle = currencyName,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_default_currency",
                            onClick = { showDefaultCurrencyPicker = true }
                        )

                        SettingsUnitSystemCard(
                            unitSystem = settings.defaultUnitSystem,
                            hapticsEnabled = settings.hapticsEnabled,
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
                            title = stringResource(R.string.settings_rates_frequency_title),
                            subtitle = frequencySubtitle,
                            position = CardGroupPosition.BOTTOM,
                            testTag = "setting_rates_frequency",
                            onClick = { showRatesFrequencyDialog = true }
                        )
                    }
                }

                // --- Section 4: Updates (hidden entirely when BuildConfig.GITHUB_REPO is empty) ---
                if (updatesEnabled) {
                    item(key = "spacer_updates_top") { Spacer(modifier = Modifier.height(24.dp)) }

                    item(key = "header_updates") {
                        SettingsSectionHeader(
                            title = stringResource(R.string.settings_section_updates),
                            modifier = appAnimateItemModifier(appAnimationsEnabled)
                        )
                    }
                    item(key = "group_updates") {
                        Column(
                            modifier = appAnimateItemModifier(appAnimationsEnabled),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val browserRelease = updaterState.browserRelease
                            val checkSubtitle = when {
                                updaterState.isChecking -> stringResource(R.string.settings_check_updates_checking)
                                browserRelease != null -> stringResource(
                                    R.string.update_version_available,
                                    browserRelease.versionName
                                )
                                updaterState.statusMessage is UpdaterStatusMessage.UpToDate ->
                                    stringResource(R.string.update_up_to_date)
                                updaterState.statusMessage != null ->
                                    updaterStatusText(updaterState.statusMessage!!)
                                else -> null
                            }

                            SettingsNavigationCard(
                                title = stringResource(R.string.settings_check_updates_title),
                                subtitle = checkSubtitle,
                                position = CardGroupPosition.TOP,
                                testTag = "setting_check_updates",
                                onClick = { viewModel.checkForUpdatesManually() },
                                trailingContent = when {
                                    updaterState.isChecking -> {
                                        { ExpressiveLoadingIndicator(size = 28.dp) }
                                    }
                                    browserRelease != null -> {
                                        {
                                            TextButton(
                                                onClick = {
                                                    try {
                                                        context.startActivity(
                                                            Intent(
                                                                Intent.ACTION_VIEW,
                                                                Uri.parse(browserRelease.apkUrl)
                                                            )
                                                        )
                                                    } catch (_: Exception) {
                                                    }
                                                },
                                                modifier = Modifier.testTag("settings_update_button")
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.update_action_update),
                                                    style = MaterialTheme.typography.labelLarge
                                                )
                                            }
                                        }
                                    }
                                    else -> null
                                }
                            )

                            SettingsSwitchCard(
                                title = stringResource(R.string.settings_auto_check_title),
                                subtitle = stringResource(R.string.settings_auto_check_subtitle),
                                checked = settings.autoCheckUpdates,
                                enabled = true,
                                highlightWhenChecked = true,
                                hapticsEnabled = settings.hapticsEnabled,
                                position = CardGroupPosition.BOTTOM,
                                testTag = "setting_auto_check_updates",
                                onCheckedChange = viewModel::setAutoCheckUpdates
                            )
                        }
                    }
                }

                item(key = "spacer_about") { Spacer(modifier = Modifier.height(24.dp)) }

                // --- Section 5: About (matching reference screenshot 3) ---
                item(key = "header_about") {
                    SettingsSectionHeader(
                        title = stringResource(R.string.settings_section_about),
                        modifier = appAnimateItemModifier(appAnimationsEnabled)
                    )
                }
                item(key = "group_about") {
                    Column(
                        modifier = appAnimateItemModifier(appAnimationsEnabled),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SettingsInfoCard(
                            title = stringResource(R.string.settings_version_title),
                            subtitle = BuildConfig.VERSION_NAME,
                            position = CardGroupPosition.TOP,
                            testTag = "setting_version"
                        )

                        SettingsInfoCard(
                            title = stringResource(R.string.settings_build_date_title),
                            subtitle = BuildConfig.BUILD_DATE,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_build_date"
                        )

                        SettingsExpandableCard(
                            title = stringResource(R.string.settings_licenses_title),
                            expandedBody = stringResource(R.string.settings_licenses_body),
                            expanded = licensesExpanded,
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_open_source_licenses",
                            onToggle = { licensesExpanded = !licensesExpanded }
                        )

                        if (updatesEnabled) {
                            SettingsNavigationCard(
                                title = stringResource(R.string.settings_source_code_title),
                                subtitle = "github.com/$githubRepo",
                                position = CardGroupPosition.MIDDLE,
                                testTag = "setting_source_code",
                                onClick = {
                                    try {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://github.com/$githubRepo")
                                            )
                                        )
                                    } catch (_: Exception) {
                                    }
                                }
                            )
                        }

                        SettingsNavigationCard(
                            title = stringResource(R.string.settings_privacy_title),
                            subtitle = stringResource(R.string.settings_privacy_subtitle),
                            position = CardGroupPosition.MIDDLE,
                            testTag = "setting_privacy_policy",
                            onClick = { showPrivacyDialog = true }
                        )

                        SettingsNavigationCard(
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
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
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
        val view = LocalView.current
        val piSample = remember(sliderValue) {
            ExpressionFormatter.formatForDisplay(
                BigDecimal("3.14159265358979323846"),
                sliderValue
            )
        }

        AlertDialog(
            onDismissRequest = { showPrecisionDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_precision_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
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
                                if (next != sliderValue) {
                                    sliderValue = next
                                    PlatformCompat.performHaptic(
                                        view,
                                        settings.hapticsEnabled,
                                        CalculatorHapticType.KEY_PRESS
                                    )
                                    viewModel.setDecimalPrecision(next)
                                }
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
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_history_size_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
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
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_rates_frequency_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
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
        val displayVersion = updaterState.browserRelease?.tagName?.takeIf { it.isNotBlank() }
            ?: settings.latestKnownVersionTag.takeIf { it.isNotBlank() }
            ?: "v${BuildConfig.VERSION_NAME}"
        val changelogBody = updaterState.browserRelease?.releaseNotes?.takeIf { it.isNotBlank() }
            ?: settings.latestKnownChangelog.takeIf { it.isNotBlank() }
            ?: stringResource(R.string.changelog_builtin_latest)

        AlertDialog(
            onDismissRequest = { showChangelogDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "${stringResource(R.string.settings_changelog_title)} ($displayVersion)",
                    style = MaterialTheme.typography.headlineSmall
                )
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
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = stringResource(R.string.settings_privacy_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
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
private fun SettingsContrastCard(
    contrastLevel: ContrastLevel,
    hapticsEnabled: Boolean,
    position: CardGroupPosition,
    onSelectContrast: (ContrastLevel) -> Unit
) {
    val shape = rememberGroupedCardShape(position = position, isPressed = false)
    val animationsEnabled = LocalAppAnimationsEnabled.current
    val subtitle = stringResource(
        when (contrastLevel) {
            ContrastLevel.DEFAULT -> R.string.settings_contrast_desc_default
            ContrastLevel.MEDIUM -> R.string.settings_contrast_desc_medium
            ContrastLevel.HIGH -> R.string.settings_contrast_desc_high
        }
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setting_contrast"),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_contrast_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = { AppMotion.subtleFadeTransition(animationsEnabled) },
                label = "settings_contrast_subtitle"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            ConnectedSegmentGroup(
                options = listOf(
                    ContrastLevel.DEFAULT to stringResource(R.string.settings_contrast_default),
                    ContrastLevel.MEDIUM to stringResource(R.string.settings_contrast_medium),
                    ContrastLevel.HIGH to stringResource(R.string.settings_contrast_high)
                ),
                selectedOption = contrastLevel,
                onSelect = onSelectContrast,
                hapticsEnabled = hapticsEnabled,
                tagPrefix = "contrast_option",
                keyForOption = { it.key }
            )
        }
    }
}

@Composable
private fun SettingsNavigationCard(
    title: String,
    subtitle: String?,
    position: CardGroupPosition,
    testTag: String,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = rememberGroupedCardShape(position = position, isPressed = isPressed)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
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
    title: String,
    subtitle: String,
    position: CardGroupPosition,
    testTag: String
) {
    val shape = rememberGroupedCardShape(position = position, isPressed = false)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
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

@Composable
private fun SettingsExpandableCard(
    title: String,
    expandedBody: String,
    expanded: Boolean,
    position: CardGroupPosition,
    testTag: String,
    onToggle: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = rememberGroupedCardShape(position = position, isPressed = isPressed)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Button,
                onClick = onToggle
            )
            .testTag(testTag),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            AnimatedVisibility(visible = expanded) {
                Text(
                    text = expandedBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    position: CardGroupPosition,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    highlightWhenChecked: Boolean = false
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shape = rememberGroupedCardShape(position = position, isPressed = isPressed)
    val bgColor by animateColorAsState(
        targetValue = if (highlightWhenChecked && checked && enabled) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "switch_card_bg"
    )
    val titleColor = if (highlightWhenChecked && checked && enabled) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (highlightWhenChecked && checked && enabled) {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                role = Role.Switch,
                onClick = {
                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                    onCheckedChange(!checked)
                }
            )
            .testTag(testTag),
        shape = shape,
        color = bgColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .alpha(if (enabled) 1f else 0.55f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            ExpressiveSwitch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun SettingsAngleUnitCard(
    angleUnit: AngleUnit,
    hapticsEnabled: Boolean,
    position: CardGroupPosition,
    onSelectAngleUnit: (AngleUnit) -> Unit
) {
    val shape = rememberGroupedCardShape(position = position, isPressed = false)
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
            Spacer(modifier = Modifier.height(12.dp))
            ConnectedSegmentGroup(
                options = listOf(
                    AngleUnit.DEGREES to stringResource(R.string.settings_angle_deg_short),
                    AngleUnit.RADIANS to stringResource(R.string.settings_angle_rad_short)
                ),
                selectedOption = angleUnit,
                onSelect = onSelectAngleUnit,
                hapticsEnabled = hapticsEnabled,
                tagPrefix = "angle_unit",
                keyForOption = { it.key }
            )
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

@Composable
private fun SettingsUnitSystemCard(
    unitSystem: UnitSystem,
    hapticsEnabled: Boolean,
    position: CardGroupPosition,
    onSelectUnitSystem: (UnitSystem) -> Unit
) {
    val shape = rememberGroupedCardShape(position = position, isPressed = false)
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
            Spacer(modifier = Modifier.height(12.dp))
            ConnectedSegmentGroup(
                options = listOf(
                    UnitSystem.METRIC to stringResource(R.string.settings_units_metric_short),
                    UnitSystem.IMPERIAL to stringResource(R.string.settings_units_imperial_short)
                ),
                selectedOption = unitSystem,
                onSelect = onSelectUnitSystem,
                hapticsEnabled = hapticsEnabled,
                tagPrefix = "default_units",
                keyForOption = { it.key }
            )
        }
    }
}

@Composable
private fun SettingsFontCard(
    appFont: AppFont,
    hapticsEnabled: Boolean,
    position: CardGroupPosition,
    onSelectFont: (AppFont) -> Unit
) {
    val shape = rememberGroupedCardShape(position = position, isPressed = false)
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
            Spacer(modifier = Modifier.height(12.dp))
            ConnectedSegmentGroup(
                options = listOf(
                    AppFont.APP_FONT to stringResource(R.string.settings_font_app),
                    AppFont.SYSTEM to stringResource(R.string.settings_font_system)
                ),
                selectedOption = appFont,
                onSelect = onSelectFont,
                hapticsEnabled = hapticsEnabled,
                tagPrefix = "font_option",
                keyForOption = { it.key }
            )
        }
    }
}
