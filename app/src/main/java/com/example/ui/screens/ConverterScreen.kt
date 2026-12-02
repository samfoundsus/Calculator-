package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SquareFoot
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.converter.ConverterCategory
import com.example.converter.ConverterUnit
import com.example.ui.components.CalculatorKey
import com.example.ui.components.UnitPickerBottomSheet
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConverterScreen(
    viewModel: ConverterViewModel,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val animateKeys = state.settings.keyAnimations && systemAnimationsEnabled
    val hapticsEnabled = state.settings.hapticsEnabled
    val view = LocalView.current

    var pickerTargetField by remember { mutableStateOf<ActiveConverterField?>(null) }
    var swapRotationTarget by remember { mutableFloatStateOf(0f) }
    var swapCount by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapRotationTarget,
        animationSpec = AppMotion.expressiveSpring(
            enabled = appAnimationsEnabled,
            dampingRatio = 0.78f,
            stiffness = 420f
        ),
        label = "swap_icon_rotation"
    )

    LaunchedEffect(viewModel) {
        viewModel.onScreenOpened()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.converter_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("converter_back_button")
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
                        modifier = Modifier.testTag("converter_mode_switcher_button")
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
                    .widthIn(max = 580.dp)
            ) {
                // Compact category chips row (9 categories, ~32dp tall, filled selected / outlined rest)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(ConverterCategory.entries, key = { it.key }) { category ->
                        val isSelected = category == state.category
                        CompactCategoryChip(
                            label = categoryLabel(category),
                            icon = categoryIcon(category),
                            selected = isSelected,
                            onClick = {
                                PlatformCompat.performHaptic(
                                    view,
                                    hapticsEnabled,
                                    CalculatorHapticType.KEY_PRESS
                                )
                                viewModel.selectCategory(category)
                            },
                            modifier = Modifier.testTag("converter_cat_${category.key}")
                        )
                    }
                }

                // Currency freshness / offline status bar
                AnimatedVisibility(
                    visible = state.category == ConverterCategory.CURRENCY,
                    enter = AppMotion.expandVerticalEnter(appAnimationsEnabled),
                    exit = AppMotion.shrinkVerticalExit(appAnimationsEnabled)
                ) {
                    CurrencyStatusRow(
                        isLoading = state.isCurrencyLoading,
                        isOfflineError = state.currencyOfflineError,
                        hasCachedRates = state.hasCachedCurrencyRates,
                        updatedAtMillis = state.currencyUpdatedAtMillis,
                        hapticsEnabled = hapticsEnabled,
                        onRefresh = viewModel::refreshCurrencyRatesManually
                    )
                }

                // Offline + no cached rates blocker card (Currency only)
                val showOfflineNoCache = state.category == ConverterCategory.CURRENCY &&
                    !state.hasCachedCurrencyRates &&
                    !state.isCurrencyLoading &&
                    state.currencyOfflineError

                if (showOfflineNoCache) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("currency_offline_empty_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.currency_offline_no_cache_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.currency_offline_no_cache_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = viewModel::refreshCurrencyRatesManually,
                                modifier = Modifier.testTag("currency_retry_button")
                            ) {
                                Text(stringResource(R.string.update_action_retry))
                            }
                        }
                    }
                } else {
                    // Two conversion field cards + centered Swap button (moved up into freed space)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ConverterFieldCard(
                                unit = state.topUnit,
                                isCurrency = state.category == ConverterCategory.CURRENCY,
                                valueText = state.topDisplayText,
                                isActive = state.activeField == ActiveConverterField.TOP,
                                swapCount = swapCount,
                                isTopCard = true,
                                evaluatedHint = if (state.activeField == ActiveConverterField.TOP) {
                                    state.evaluatedInputHint
                                } else {
                                    null
                                },
                                unitSelectorTalkBack = stringResource(
                                    R.string.cd_select_from_unit,
                                    state.topUnit.name
                                ),
                                cardTag = "converter_top_field",
                                selectorTag = "converter_top_unit_picker",
                                onActivateField = { viewModel.selectActiveField(ActiveConverterField.TOP) },
                                onOpenUnitPicker = { pickerTargetField = ActiveConverterField.TOP }
                            )

                            ConverterFieldCard(
                                unit = state.bottomUnit,
                                isCurrency = state.category == ConverterCategory.CURRENCY,
                                valueText = state.bottomDisplayText,
                                isActive = state.activeField == ActiveConverterField.BOTTOM,
                                swapCount = swapCount,
                                isTopCard = false,
                                evaluatedHint = if (state.activeField == ActiveConverterField.BOTTOM) {
                                    state.evaluatedInputHint
                                } else {
                                    null
                                },
                                unitSelectorTalkBack = stringResource(
                                    R.string.cd_select_to_unit,
                                    state.bottomUnit.name
                                ),
                                cardTag = "converter_bottom_field",
                                selectorTag = "converter_bottom_unit_picker",
                                onActivateField = { viewModel.selectActiveField(ActiveConverterField.BOTTOM) },
                                onOpenUnitPicker = { pickerTargetField = ActiveConverterField.BOTTOM }
                            )
                        }

                        // Centered Swap FAB pill bridging both cards
                        val swapDesc = stringResource(R.string.cd_swap_units)
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) {
                                    PlatformCompat.performHaptic(
                                        view,
                                        hapticsEnabled,
                                        CalculatorHapticType.KEY_PRESS
                                    )
                                    swapRotationTarget += 180f
                                    swapCount++
                                    viewModel.swapUnits()
                                }
                                .testTag("converter_swap_button")
                                .semantics { contentDescription = swapDesc },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            tonalElevation = 3.dp,
                            shadowElevation = 2.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .rotate(if (appAnimationsEnabled) swapRotation else 0f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Expressive 4-column Converter Keypad (supports inline math like 5×12)
                ConverterKeypad(
                    animateShape = animateKeys,
                    hapticsEnabled = hapticsEnabled,
                    onDigit = viewModel::onDigit,
                    onDecimal = viewModel::onDecimalPoint,
                    onOperator = viewModel::onOperator,
                    onParentheses = viewModel::onParentheses,
                    onToggleSign = viewModel::onToggleSign,
                    onBackspace = viewModel::onBackspace,
                    onClear = viewModel::onClear,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }

    val activePicker = pickerTargetField
    if (activePicker != null) {
        val isCurrency = state.category == ConverterCategory.CURRENCY
        val currentSelectedId = if (activePicker == ActiveConverterField.TOP) {
            state.topUnit.id
        } else {
            state.bottomUnit.id
        }
        UnitPickerBottomSheet(
            title = stringResource(
                if (isCurrency) R.string.currency_picker_title else R.string.unit_picker_title
            ),
            units = state.availableUnits,
            selectedUnitId = currentSelectedId,
            isCurrency = isCurrency,
            onSelect = { unit ->
                viewModel.selectUnit(activePicker, unit)
                pickerTargetField = null
            },
            onDismiss = { pickerTargetField = null }
        )
    }
}

@Composable
private fun CompactCategoryChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
        label = "chip_container_color"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "chip_content_color"
    )
    val chipScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1f,
        animationSpec = AppMotion.expressiveSpring(appAnimationsEnabled, dampingRatio = 0.78f, stiffness = 460f),
        label = "chip_scale"
    )
    val border = if (selected) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                contentDescription = label
            },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = if (appAnimationsEnabled) chipScale else 1f
                    scaleY = if (appAnimationsEnabled) chipScale else 1f
                }
                .heightIn(min = 32.dp)
                .clip(shape),
            shape = shape,
            color = containerColor,
            border = border
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CurrencyStatusRow(
    isLoading: Boolean,
    isOfflineError: Boolean,
    hasCachedRates: Boolean,
    updatedAtMillis: Long?,
    hapticsEnabled: Boolean,
    onRefresh: () -> Unit
) {
    val view = LocalView.current
    val updatedAgoText = formatUpdatedAgo(updatedAtMillis)
    val statusText = when {
        isLoading -> stringResource(R.string.currency_updating)
        isOfflineError && hasCachedRates && updatedAgoText != null ->
            stringResource(R.string.currency_offline_using_cache, updatedAgoText)
        updatedAgoText != null -> updatedAgoText
        else -> ""
    }

    if (statusText.isEmpty() && !isLoading) return

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            color = if (isOfflineError) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.testTag("currency_status_text")
        )

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(12.dp)
                    .size(18.dp),
                strokeWidth = 2.dp
            )
        } else {
            IconButton(
                onClick = {
                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                    onRefresh()
                },
                modifier = Modifier.testTag("currency_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.cd_refresh_rates),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ConverterFieldCard(
    unit: ConverterUnit,
    isCurrency: Boolean,
    valueText: String,
    isActive: Boolean,
    swapCount: Int,
    isTopCard: Boolean,
    evaluatedHint: String?,
    unitSelectorTalkBack: String,
    cardTag: String,
    selectorTag: String,
    onActivateField: () -> Unit,
    onOpenUnitPicker: () -> Unit
) {
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    val scrollState = rememberScrollState()
    LaunchedEffect(valueText) {
        if (appAnimationsEnabled) {
            scrollState.animateScrollTo(scrollState.maxValue)
        } else {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    val shape = RoundedCornerShape(24.dp)
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "converter_card_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "converter_card_border"
    )
    val border = if (isActive) {
        BorderStroke(1.5.dp, borderColor)
    } else {
        null
    }

    var lastNonNullHint by remember { mutableStateOf("") }
    if (evaluatedHint != null) {
        lastNonNullHint = evaluatedHint
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onActivateField)
            .testTag(cardTag),
        shape = shape,
        color = containerColor,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            AnimatedContent(
                targetState = Triple(unit, swapCount, isCurrency),
                transitionSpec = {
                    AppMotion.swapFieldTransition(
                        enabled = appAnimationsEnabled,
                        fromTop = isTopCard
                    )
                },
                label = "converter_field_swap"
            ) { (shownUnit, _, shownIsCurrency) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tappable searchable unit/currency selector pill
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClick = onOpenUnitPicker)
                            .testTag(selectorTag)
                            .semantics { contentDescription = unitSelectorTalkBack },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (shownIsCurrency) shownUnit.id else shownUnit.symbol,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = shownUnit.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 152.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Value / expression display
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(scrollState),
                        horizontalArrangement = Arrangement.End
                    ) {
                        val displayString = valueText.ifEmpty { "0" }
                        val fontSize = when {
                            valueText.length <= 9 -> 34.sp
                            valueText.length <= 14 -> 26.sp
                            else -> 22.sp
                        }
                        val valueColor = if (valueText.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        } else if (isActive) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        val valueStyle = TextStyle(
                            fontFamily = appFontFamily,
                            fontSize = fontSize,
                            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Light,
                            textAlign = TextAlign.End,
                            fontFeatureSettings = "tnum"
                        )
                        if (isActive) {
                            Text(
                                text = displayString,
                                style = valueStyle,
                                color = valueColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        } else {
                            AnimatedContent(
                                targetState = displayString,
                                transitionSpec = {
                                    AppMotion.subtleFadeTransition(appAnimationsEnabled)
                                },
                                label = "converter_result_text"
                            ) { animatedValue ->
                                Text(
                                    text = animatedValue,
                                    style = valueStyle,
                                    color = valueColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = evaluatedHint != null,
                enter = AppMotion.expandVerticalEnter(appAnimationsEnabled),
                exit = AppMotion.shrinkVerticalExit(appAnimationsEnabled)
            ) {
                Column {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.converter_math_hint, evaluatedHint ?: lastNonNullHint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("converter_math_hint")
                    )
                }
            }
        }
    }
}

@Composable
private fun ConverterKeypad(
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onParentheses: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val digitBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val digitFg = MaterialTheme.colorScheme.onSurface
    val opBg = MaterialTheme.colorScheme.secondaryContainer
    val opFg = MaterialTheme.colorScheme.onSecondaryContainer
    val acBg = MaterialTheme.colorScheme.primaryContainer
    val acFg = MaterialTheme.colorScheme.onPrimaryContainer

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: AC, ( ), +/−, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = "AC",
                talkBackLabel = stringResource(R.string.cd_key_ac),
                tag = "conv_key_ac",
                containerColor = acBg,
                contentColor = acFg,
                onClick = onClear,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                hapticType = CalculatorHapticType.CLEAR,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "( )",
                talkBackLabel = stringResource(R.string.cd_key_parens),
                tag = "conv_key_parens",
                containerColor = opBg,
                contentColor = opFg,
                onClick = onParentheses,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "+/−",
                talkBackLabel = stringResource(R.string.cd_toggle_sign),
                tag = "conv_key_sign",
                containerColor = opBg,
                contentColor = opFg,
                onClick = onToggleSign,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "÷",
                talkBackLabel = stringResource(R.string.cd_key_divide),
                tag = "conv_key_divide",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator("÷") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: 7, 8, 9, ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("7", "8", "9").forEach { d ->
                CalculatorKey(
                    label = d,
                    talkBackLabel = stringResource(R.string.cd_key_digit, d),
                    tag = "conv_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onDigit(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "×",
                talkBackLabel = stringResource(R.string.cd_key_multiply),
                tag = "conv_key_multiply",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator("×") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("4", "5", "6").forEach { d ->
                CalculatorKey(
                    label = d,
                    talkBackLabel = stringResource(R.string.cd_key_digit, d),
                    tag = "conv_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onDigit(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "−",
                talkBackLabel = stringResource(R.string.cd_key_subtract),
                tag = "conv_key_subtract",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator("−") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 4: 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1", "2", "3").forEach { d ->
                CalculatorKey(
                    label = d,
                    talkBackLabel = stringResource(R.string.cd_key_digit, d),
                    tag = "conv_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onDigit(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "+",
                talkBackLabel = stringResource(R.string.cd_key_add),
                tag = "conv_key_add",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator("+") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 5: 0 (wide), ., ⌫
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = "0",
                talkBackLabel = stringResource(R.string.cd_key_digit, "0"),
                tag = "conv_key_0",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = { onDigit("0") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 28.sp,
                modifier = Modifier.weight(2f)
            )
            CalculatorKey(
                label = ".",
                talkBackLabel = stringResource(R.string.cd_key_decimal),
                tag = "conv_key_decimal",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = onDecimal,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "⌫",
                talkBackLabel = stringResource(R.string.cd_key_backspace),
                tag = "conv_key_backspace",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onBackspace,
                onLongClick = onClear,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                modifier = Modifier.weight(1f),
                iconContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun formatUpdatedAgo(updatedAtMillis: Long?): String? {
    if (updatedAtMillis == null || updatedAtMillis <= 0L) return null
    val elapsedMs = (System.currentTimeMillis() - updatedAtMillis).coerceAtLeast(0L)
    val minutes = elapsedMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 1L -> stringResource(R.string.currency_updated_just_now)
        hours < 1L -> stringResource(R.string.currency_updated_minutes_ago, minutes)
        days < 1L -> stringResource(R.string.currency_updated_hours_ago, hours)
        else -> stringResource(R.string.currency_updated_days_ago, days)
    }
}

@Composable
private fun categoryLabel(category: ConverterCategory): String = when (category) {
    ConverterCategory.CURRENCY -> stringResource(R.string.category_currency)
    ConverterCategory.LENGTH -> stringResource(R.string.category_length)
    ConverterCategory.WEIGHT -> stringResource(R.string.category_weight)
    ConverterCategory.TEMPERATURE -> stringResource(R.string.category_temperature)
    ConverterCategory.AREA -> stringResource(R.string.category_area)
    ConverterCategory.VOLUME -> stringResource(R.string.category_volume)
    ConverterCategory.SPEED -> stringResource(R.string.category_speed)
    ConverterCategory.TIME -> stringResource(R.string.category_time)
    ConverterCategory.DATA -> stringResource(R.string.category_data)
}

private fun categoryIcon(category: ConverterCategory): ImageVector = when (category) {
    ConverterCategory.CURRENCY -> Icons.Rounded.AttachMoney
    ConverterCategory.LENGTH -> Icons.Rounded.Straighten
    ConverterCategory.WEIGHT -> Icons.Rounded.Scale
    ConverterCategory.TEMPERATURE -> Icons.Rounded.Thermostat
    ConverterCategory.AREA -> Icons.Rounded.SquareFoot
    ConverterCategory.VOLUME -> Icons.Rounded.LocalDrink
    ConverterCategory.SPEED -> Icons.Rounded.Speed
    ConverterCategory.TIME -> Icons.Rounded.Schedule
    ConverterCategory.DATA -> Icons.Rounded.Storage
}
