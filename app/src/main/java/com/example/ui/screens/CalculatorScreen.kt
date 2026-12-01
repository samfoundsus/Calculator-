package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.CalculatorEvent
import com.example.ui.CalculatorUiState
import com.example.ui.CalculatorViewModel
import com.example.ui.components.CalculatorKey
import com.example.ui.components.ConstantsPickerBottomSheet
import com.example.ui.components.DisplaySection
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.ScientificPad
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled
import kotlinx.coroutines.launch

@Composable
fun CalculatorScreen(
    viewModel: CalculatorViewModel,
    onOpenModeSwitcher: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val effectiveKeyAnimations = state.settings.keyAnimations && systemAnimationsEnabled

    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showConstantsSheet by remember { mutableStateOf(false) }

    val copiedMessage = stringResource(R.string.snackbar_copied)
    val clearedMessage = stringResource(R.string.snackbar_history_cleared)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CalculatorEvent.EvaluationErrorHaptic -> {
                    PlatformCompat.performHaptic(
                        view,
                        state.settings.hapticsEnabled,
                        CalculatorHapticType.ERROR
                    )
                }
                CalculatorEvent.EvaluationSuccessHaptic -> {
                    PlatformCompat.performHaptic(
                        view,
                        state.settings.hapticsEnabled,
                        CalculatorHapticType.EQUALS
                    )
                }
            }
        }
    }

    val copyToClipboard: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Calculator result", value))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideOrLandscape = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
            val isShortViewport = maxHeight < 520.dp

            if (isWideOrLandscape) {
                WideCalculatorLayout(
                    state = state,
                    animateShape = effectiveKeyAnimations,
                    systemAnimationsEnabled = systemAnimationsEnabled,
                    isShortViewport = isShortViewport,
                    viewModel = viewModel,
                    onModeSwitcherClick = onOpenModeSwitcher,
                    onHistoryClick = { showHistorySheet = true },
                    onClearHistoryClick = { showClearHistoryDialog = true },
                    onSettingsClick = onOpenSettings,
                    onOpenConstantsPicker = { showConstantsSheet = true },
                    onCopyResult = copyToClipboard
                )
            } else {
                PortraitCalculatorLayout(
                    state = state,
                    animateShape = effectiveKeyAnimations,
                    systemAnimationsEnabled = systemAnimationsEnabled,
                    viewModel = viewModel,
                    onModeSwitcherClick = onOpenModeSwitcher,
                    onHistoryClick = { showHistorySheet = true },
                    onClearHistoryClick = { showClearHistoryDialog = true },
                    onSettingsClick = onOpenSettings,
                    onOpenConstantsPicker = { showConstantsSheet = true },
                    onCopyResult = copyToClipboard
                )
            }
        }
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            currentExpression = state.formattedExpression,
            livePreview = state.livePreview,
            copyableCurrentResult = state.copyableResult,
            history = state.history,
            hapticsEnabled = state.settings.hapticsEnabled,
            onDismiss = { showHistorySheet = false },
            onReuseExpression = viewModel::onReuseHistoryExpression,
            onReuseResult = viewModel::onReuseHistoryResult,
            onCopyResult = copyToClipboard
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.dialog_clear_history_title)) },
            text = { Text(stringResource(R.string.dialog_clear_history_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        viewModel.clearHistory()
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(clearedMessage)
                        }
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearHistoryDialog = false },
                    modifier = Modifier.testTag("cancel_clear_history_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showConstantsSheet) {
        ConstantsPickerBottomSheet(
            hapticsEnabled = state.settings.hapticsEnabled,
            onSelectConstant = { constant ->
                viewModel.onInsertConstantValue(constant.insertValue)
                showConstantsSheet = false
            },
            onDismiss = { showConstantsSheet = false }
        )
    }
}

@Composable
private fun PortraitCalculatorLayout(
    state: CalculatorUiState,
    animateShape: Boolean,
    systemAnimationsEnabled: Boolean,
    viewModel: CalculatorViewModel,
    onModeSwitcherClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onClearHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenConstantsPicker: () -> Unit,
    onCopyResult: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Big Display at the top
        DisplaySection(
            formattedExpression = state.formattedExpression,
            formattedCursorPosition = state.formattedCursorPosition,
            cursorBlinkEpoch = state.cursorBlinkEpoch,
            systemAnimationsEnabled = systemAnimationsEnabled,
            livePreview = state.livePreview,
            copyableResult = state.copyableResult,
            errorType = state.errorType,
            domainErrorDetail = state.domainErrorDetail,
            isResultEvaluated = state.isResultEvaluated,
            showFraction = state.showFraction,
            fractionDisplay = state.fractionDisplay,
            isFractionUnavailable = state.isFractionUnavailable,
            canToggleFraction = state.canToggleFraction,
            hasHistory = state.history.isNotEmpty(),
            hasMemory = state.hasMemory,
            memoryDisplayValue = state.memoryDisplayValue,
            hapticsEnabled = state.settings.hapticsEnabled,
            compactHeight = state.isScientificExpanded,
            onCursorTap = viewModel::onCursorTap,
            onToggleFraction = viewModel::onToggleFraction,
            onMemoryBadgeClick = viewModel::onMemoryRecall,
            onModeSwitcherClick = onModeSwitcherClick,
            onHistoryClick = onHistoryClick,
            onClearHistoryClick = onClearHistoryClick,
            onSettingsClick = onSettingsClick,
            onCopyResult = onCopyResult,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (state.isScientificExpanded) 0.24f else 0.31f)
        )

        // Interactive pull/tap handle to slide in Scientific pad + Memory row + Basic keypad
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .weight(if (state.isScientificExpanded) 0.76f else 0.69f)
                .navigationBarsPadding()
        ) {
            ScientificVerticalHandle(
                expanded = state.isScientificExpanded,
                hapticsEnabled = state.settings.hapticsEnabled,
                animateChevron = systemAnimationsEnabled,
                onToggle = viewModel::toggleScientificExpanded,
                onSetExpanded = viewModel::setScientificExpanded
            )

            // Smooth sliding Scientific pad
            AnimatedVisibility(
                visible = state.isScientificExpanded,
                enter = if (systemAnimationsEnabled) {
                    expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn()
                } else {
                    expandVertically()
                },
                exit = if (systemAnimationsEnabled) {
                    shrinkVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeOut()
                } else {
                    shrinkVertically()
                }
            ) {
                ScientificPad(
                    angleUnit = state.settings.angleUnit,
                    isInverseMode = state.isInverseMode,
                    animateShape = animateShape,
                    systemAnimationsEnabled = systemAnimationsEnabled,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onToggleAngleUnit = viewModel::toggleAngleUnit,
                    onToggleInverse = viewModel::toggleInverseMode,
                    onFunction = viewModel::onFunction,
                    onConstant = viewModel::onConstant,
                    onPower = { viewModel.onOperator("^") },
                    onSquare = viewModel::onSquare,
                    onCube = viewModel::onCube,
                    onReciprocal = viewModel::onReciprocal,
                    onNthRoot = viewModel::onNthRoot,
                    onFactorial = viewModel::onFactorial,
                    onSqrt = { viewModel.onFunction("√(") },
                    onInfixOperator = viewModel::onInfixOperator,
                    onExp = viewModel::onExp,
                    onRandom = viewModel::onRandom,
                    onAns = viewModel::onAns,
                    onComma = viewModel::onComma,
                    onOpenConstantsPicker = onOpenConstantsPicker,
                    keyHeight = 48.dp
                )
            }

            // Memory row: MC, MR, M+, M−
            MemoryKeyRow(
                hasMemory = state.hasMemory,
                animateShape = animateShape,
                hapticsEnabled = state.settings.hapticsEnabled,
                onMemoryClear = viewModel::onMemoryClear,
                onMemoryRecall = viewModel::onMemoryRecall,
                onMemoryAdd = viewModel::onMemoryAdd,
                onMemorySubtract = viewModel::onMemorySubtract,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
            )

            // 4-column Basic Keypad
            BasicKeypad(
                animateShape = animateShape,
                hapticsEnabled = state.settings.hapticsEnabled,
                compactKeys = state.isScientificExpanded,
                onClearAll = viewModel::onClearAll,
                onParentheses = viewModel::onParentheses,
                onPercent = viewModel::onPercent,
                onOperator = viewModel::onOperator,
                onDigit = viewModel::onDigit,
                onDecimal = viewModel::onDecimalPoint,
                onBackspace = viewModel::onBackspace,
                onEquals = viewModel::onEquals,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun WideCalculatorLayout(
    state: CalculatorUiState,
    animateShape: Boolean,
    systemAnimationsEnabled: Boolean,
    isShortViewport: Boolean,
    viewModel: CalculatorViewModel,
    onModeSwitcherClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onClearHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onOpenConstantsPicker: () -> Unit,
    onCopyResult: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        DisplaySection(
            formattedExpression = state.formattedExpression,
            formattedCursorPosition = state.formattedCursorPosition,
            cursorBlinkEpoch = state.cursorBlinkEpoch,
            systemAnimationsEnabled = systemAnimationsEnabled,
            livePreview = state.livePreview,
            copyableResult = state.copyableResult,
            errorType = state.errorType,
            domainErrorDetail = state.domainErrorDetail,
            isResultEvaluated = state.isResultEvaluated,
            showFraction = state.showFraction,
            fractionDisplay = state.fractionDisplay,
            isFractionUnavailable = state.isFractionUnavailable,
            canToggleFraction = state.canToggleFraction,
            hasHistory = state.history.isNotEmpty(),
            hasMemory = state.hasMemory,
            memoryDisplayValue = state.memoryDisplayValue,
            hapticsEnabled = state.settings.hapticsEnabled,
            compactHeight = isShortViewport,
            onCursorTap = viewModel::onCursorTap,
            onToggleFraction = viewModel::onToggleFraction,
            onMemoryBadgeClick = viewModel::onMemoryRecall,
            onModeSwitcherClick = onModeSwitcherClick,
            onHistoryClick = onHistoryClick,
            onClearHistoryClick = onClearHistoryClick,
            onSettingsClick = onSettingsClick,
            onCopyResult = onCopyResult,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (isShortViewport) 0.30f else 0.32f)
        )

        // Wide / Landscape / Tablet keypad area: Scientific pad permanently shown beside Basic pad
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (isShortViewport) 0.70f else 0.68f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .testTag("permanent_scientific_panel"),
                contentAlignment = Alignment.Center
            ) {
                ScientificPad(
                    angleUnit = state.settings.angleUnit,
                    isInverseMode = state.isInverseMode,
                    animateShape = animateShape,
                    systemAnimationsEnabled = systemAnimationsEnabled,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onToggleAngleUnit = viewModel::toggleAngleUnit,
                    onToggleInverse = viewModel::toggleInverseMode,
                    onFunction = viewModel::onFunction,
                    onConstant = viewModel::onConstant,
                    onPower = { viewModel.onOperator("^") },
                    onSquare = viewModel::onSquare,
                    onCube = viewModel::onCube,
                    onReciprocal = viewModel::onReciprocal,
                    onNthRoot = viewModel::onNthRoot,
                    onFactorial = viewModel::onFactorial,
                    onSqrt = { viewModel.onFunction("√(") },
                    onInfixOperator = viewModel::onInfixOperator,
                    onExp = viewModel::onExp,
                    onRandom = viewModel::onRandom,
                    onAns = viewModel::onAns,
                    onComma = viewModel::onComma,
                    onOpenConstantsPicker = onOpenConstantsPicker,
                    keyHeight = if (isShortViewport) 48.dp else 56.dp
                )
            }

            Column(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight()
            ) {
                MemoryKeyRow(
                    hasMemory = state.hasMemory,
                    animateShape = animateShape,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onMemoryClear = viewModel::onMemoryClear,
                    onMemoryRecall = viewModel::onMemoryRecall,
                    onMemoryAdd = viewModel::onMemoryAdd,
                    onMemorySubtract = viewModel::onMemorySubtract,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                BasicKeypad(
                    animateShape = animateShape,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    compactKeys = true,
                    onClearAll = viewModel::onClearAll,
                    onParentheses = viewModel::onParentheses,
                    onPercent = viewModel::onPercent,
                    onOperator = viewModel::onOperator,
                    onDigit = viewModel::onDigit,
                    onDecimal = viewModel::onDecimalPoint,
                    onBackspace = viewModel::onBackspace,
                    onEquals = viewModel::onEquals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScientificVerticalHandle(
    expanded: Boolean,
    hapticsEnabled: Boolean,
    animateChevron: Boolean,
    onToggle: () -> Unit,
    onSetExpanded: (Boolean) -> Unit
) {
    val view = LocalView.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scientific_chevron_rotation"
    )
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    val label = stringResource(
        if (expanded) R.string.cd_collapse_scientific else R.string.cd_expand_scientific
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                onToggle()
            }
            .pointerInput(expanded) {
                detectVerticalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                        if (cumulativeDrag > 28f && !expanded) {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onSetExpanded(true)
                            cumulativeDrag = 0f
                        } else if (cumulativeDrag < -28f && expanded) {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onSetExpanded(false)
                            cumulativeDrag = 0f
                        }
                    }
                )
            }
            .testTag("scientific_pad_handle")
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (animateChevron) rotation else if (expanded) 180f else 0f)
            )
        }
    }
}

@Composable
private fun ScientificHorizontalHandle(
    expanded: Boolean,
    hapticsEnabled: Boolean,
    animateChevron: Boolean,
    onToggle: () -> Unit,
    onSetExpanded: (Boolean) -> Unit
) {
    val view = LocalView.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "scientific_horizontal_chevron_rotation"
    )
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    val label = stringResource(
        if (expanded) R.string.cd_collapse_scientific else R.string.cd_expand_scientific
    )

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 48.dp)
            .padding(vertical = 24.dp, horizontal = 4.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable {
                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                onToggle()
            }
            .pointerInput(expanded) {
                detectHorizontalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        cumulativeDrag += dragAmount
                        if (cumulativeDrag < -28f && !expanded) {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onSetExpanded(true)
                            cumulativeDrag = 0f
                        } else if (cumulativeDrag > 28f && expanded) {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onSetExpanded(false)
                            cumulativeDrag = 0f
                        }
                    }
                )
            }
            .testTag("scientific_pad_handle")
            .semantics {
                contentDescription = label
                role = Role.Button
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowLeft,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .rotate(if (animateChevron) rotation else if (expanded) 180f else 0f)
        )
    }
}

@Composable
private fun BasicKeypad(
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    compactKeys: Boolean,
    onClearAll: () -> Unit,
    onParentheses: () -> Unit,
    onPercent: () -> Unit,
    onOperator: (String) -> Unit,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val digitContainer = MaterialTheme.colorScheme.surfaceContainerHighest
    val digitContent = MaterialTheme.colorScheme.onSurface

    val operatorContainer = MaterialTheme.colorScheme.secondaryContainer
    val operatorContent = MaterialTheme.colorScheme.onSecondaryContainer

    val acContainer = MaterialTheme.colorScheme.primaryContainer
    val acContent = MaterialTheme.colorScheme.onPrimaryContainer

    val equalsContainer = MaterialTheme.colorScheme.tertiaryContainer
    val equalsContent = MaterialTheme.colorScheme.onTertiaryContainer

    val spacing = if (compactKeys) 8.dp else 12.dp
    val digitFontSize = if (compactKeys) 26.sp else 32.sp
    val opFontSize = if (compactKeys) 26.sp else 30.sp
    val acFontSize = if (compactKeys) 22.sp else 26.sp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Row 1: AC, ( ), %, ÷
        KeypadRow(spacing = spacing, modifier = Modifier.weight(1f)) {
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "AC",
                    talkBackLabel = stringResource(R.string.cd_key_ac),
                    tag = "key_ac",
                    containerColor = acContainer,
                    contentColor = acContent,
                    onClick = onClearAll,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    hapticType = CalculatorHapticType.CLEAR,
                    fontSize = acFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "( )",
                    talkBackLabel = stringResource(R.string.cd_key_parens),
                    tag = "key_parens",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = onParentheses,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = if (compactKeys) 22.sp else 26.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "%",
                    talkBackLabel = stringResource(R.string.cd_key_percent),
                    tag = "key_percent",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = onPercent,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "÷",
                    talkBackLabel = stringResource(R.string.cd_key_divide),
                    tag = "key_divide",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = { onOperator("÷") },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Row 2: 7, 8, 9, ×
        KeypadRow(spacing = spacing, modifier = Modifier.weight(1f)) {
            listOf("7", "8", "9").forEach { digit ->
                RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                    CalculatorKey(
                        label = digit,
                        talkBackLabel = stringResource(R.string.cd_key_digit, digit),
                        tag = "key_$digit",
                        containerColor = digitContainer,
                        contentColor = digitContent,
                        onClick = { onDigit(digit) },
                        animateShape = animateShape,
                        hapticsEnabled = hapticsEnabled,
                        fontSize = digitFontSize,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "×",
                    talkBackLabel = stringResource(R.string.cd_key_multiply),
                    tag = "key_multiply",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = { onOperator("×") },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Row 3: 4, 5, 6, −
        KeypadRow(spacing = spacing, modifier = Modifier.weight(1f)) {
            listOf("4", "5", "6").forEach { digit ->
                RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                    CalculatorKey(
                        label = digit,
                        talkBackLabel = stringResource(R.string.cd_key_digit, digit),
                        tag = "key_$digit",
                        containerColor = digitContainer,
                        contentColor = digitContent,
                        onClick = { onDigit(digit) },
                        animateShape = animateShape,
                        hapticsEnabled = hapticsEnabled,
                        fontSize = digitFontSize,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "−",
                    talkBackLabel = stringResource(R.string.cd_key_subtract),
                    tag = "key_subtract",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = { onOperator("−") },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Row 4: 1, 2, 3, +
        KeypadRow(spacing = spacing, modifier = Modifier.weight(1f)) {
            listOf("1", "2", "3").forEach { digit ->
                RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                    CalculatorKey(
                        label = digit,
                        talkBackLabel = stringResource(R.string.cd_key_digit, digit),
                        tag = "key_$digit",
                        containerColor = digitContainer,
                        contentColor = digitContent,
                        onClick = { onDigit(digit) },
                        animateShape = animateShape,
                        hapticsEnabled = hapticsEnabled,
                        fontSize = digitFontSize,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "+",
                    talkBackLabel = stringResource(R.string.cd_key_add),
                    tag = "key_add",
                    containerColor = operatorContainer,
                    contentColor = operatorContent,
                    onClick = { onOperator("+") },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Row 5: 0, ., ⌫, =
        KeypadRow(spacing = spacing, modifier = Modifier.weight(1f)) {
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "0",
                    talkBackLabel = stringResource(R.string.cd_key_digit, "0"),
                    tag = "key_0",
                    containerColor = digitContainer,
                    contentColor = digitContent,
                    onClick = { onDigit("0") },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = digitFontSize,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = ".",
                    talkBackLabel = stringResource(R.string.cd_key_decimal),
                    tag = "key_decimal",
                    containerColor = digitContainer,
                    contentColor = digitContent,
                    onClick = onDecimal,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = digitFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "⌫",
                    talkBackLabel = stringResource(R.string.cd_key_backspace),
                    tag = "key_backspace",
                    containerColor = digitContainer,
                    contentColor = digitContent,
                    onClick = onBackspace,
                    onLongClick = onClearAll,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.fillMaxSize(),
                    iconContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = null,
                            modifier = Modifier.size(if (compactKeys) 24.dp else 28.dp)
                        )
                    }
                )
            }
            RoundKeyCell(compactKeys = compactKeys, modifier = Modifier.weight(1f)) {
                CalculatorKey(
                    label = "=",
                    talkBackLabel = stringResource(R.string.cd_key_equals),
                    tag = "key_equals",
                    containerColor = equalsContainer,
                    contentColor = equalsContent,
                    onClick = onEquals,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    hapticType = CalculatorHapticType.EQUALS,
                    fontSize = opFontSize,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun KeypadRow(
    spacing: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun RoundKeyCell(
    compactKeys: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        if (compactKeys) {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        } else {
            Box(
                modifier = Modifier
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    .fillMaxSize()
            ) {
                content()
            }
        }
    }
}

@Composable
private fun MemoryKeyRow(
    hasMemory: Boolean,
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val activeContent = MaterialTheme.colorScheme.onSurfaceVariant
    val mutedContent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CalculatorKey(
            label = "MC",
            talkBackLabel = stringResource(R.string.cd_memory_clear),
            tag = "key_mc",
            containerColor = activeContainer,
            contentColor = if (hasMemory) activeContent else mutedContent,
            onClick = { if (hasMemory) onMemoryClear() },
            animateShape = animateShape && hasMemory,
            hapticsEnabled = hapticsEnabled && hasMemory,
            hapticType = CalculatorHapticType.CLEAR,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        )
        CalculatorKey(
            label = "MR",
            talkBackLabel = stringResource(R.string.cd_memory_recall),
            tag = "key_mr",
            containerColor = activeContainer,
            contentColor = if (hasMemory) MaterialTheme.colorScheme.primary else mutedContent,
            onClick = { if (hasMemory) onMemoryRecall() },
            animateShape = animateShape && hasMemory,
            hapticsEnabled = hapticsEnabled && hasMemory,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        )
        CalculatorKey(
            label = "M+",
            talkBackLabel = stringResource(R.string.cd_memory_add),
            tag = "key_m_plus",
            containerColor = activeContainer,
            contentColor = activeContent,
            onClick = onMemoryAdd,
            animateShape = animateShape,
            hapticsEnabled = hapticsEnabled,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        )
        CalculatorKey(
            label = "M−",
            talkBackLabel = stringResource(R.string.cd_memory_subtract),
            tag = "key_m_minus",
            containerColor = activeContainer,
            contentColor = activeContent,
            onClick = onMemorySubtract,
            animateShape = animateShape,
            hapticsEnabled = hapticsEnabled,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        )
    }
}
