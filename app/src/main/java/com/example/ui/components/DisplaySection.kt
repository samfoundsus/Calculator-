package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.math.DomainErrorDetail
import com.example.math.MathErrorType
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import kotlinx.coroutines.delay

private enum class OverflowMenuAction {
    SWITCH_MODE,
    CLEAR_HISTORY,
    SETTINGS
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DisplaySection(
    formattedExpression: String,
    formattedCursorPosition: Int,
    cursorBlinkEpoch: Long,
    systemAnimationsEnabled: Boolean,
    livePreview: String,
    copyableResult: String?,
    errorType: MathErrorType?,
    domainErrorDetail: DomainErrorDetail?,
    isResultEvaluated: Boolean,
    showFraction: Boolean,
    fractionDisplay: String?,
    isFractionUnavailable: Boolean,
    canToggleFraction: Boolean,
    hasHistory: Boolean,
    hasMemory: Boolean,
    memoryDisplayValue: String,
    hapticsEnabled: Boolean,
    compactHeight: Boolean,
    onCursorTap: (Int) -> Unit,
    onToggleFraction: () -> Unit,
    onMemoryBadgeClick: () -> Unit,
    onModeSwitcherClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onClearHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val appFontFamily = LocalAppFontFamily.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current

    var overflowExpanded by remember { mutableStateOf(false) }
    var pendingOverflowAction by remember { mutableStateOf<OverflowMenuAction?>(null) }
    var isOverflowPopupAttached by remember { mutableStateOf(false) }

    val expressionScroll = rememberScrollState()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    // Execute overflow menu actions only after the DropdownMenu Popup has cleanly dismissed and
    // detached from WindowManager, preventing Popup-over-Dialog/NavHost focus and z-order freezes.
    LaunchedEffect(overflowExpanded, isOverflowPopupAttached, pendingOverflowAction) {
        val action = pendingOverflowAction ?: return@LaunchedEffect
        if (overflowExpanded) return@LaunchedEffect

        if (isOverflowPopupAttached) {
            delay(120L)
        }
        withFrameNanos { }

        pendingOverflowAction = null
        when (action) {
            OverflowMenuAction.SWITCH_MODE -> onModeSwitcherClick()
            OverflowMenuAction.CLEAR_HISTORY -> onClearHistoryClick()
            OverflowMenuAction.SETTINGS -> onSettingsClick()
        }
    }

    // Blinking cursor state: stays solid immediately on edit/tap, stops blinking if system animations are off
    var isCursorVisible by remember { mutableStateOf(true) }
    LaunchedEffect(cursorBlinkEpoch, systemAnimationsEnabled) {
        isCursorVisible = true
        if (!systemAnimationsEnabled) return@LaunchedEffect
        delay(500L)
        while (true) {
            isCursorVisible = !isCursorVisible
            delay(530L)
        }
    }

    // Keep the cursor scrolled cleanly into view whenever expression or cursor position changes
    LaunchedEffect(formattedExpression, formattedCursorPosition, textLayoutResult, appAnimationsEnabled) {
        val layout = textLayoutResult
        if (formattedCursorPosition >= formattedExpression.length) {
            if (appAnimationsEnabled) {
                expressionScroll.animateScrollTo(expressionScroll.maxValue)
            } else {
                expressionScroll.scrollTo(expressionScroll.maxValue)
            }
        } else if (layout != null && formattedExpression.isNotEmpty()) {
            val safeOffset = formattedCursorPosition.coerceIn(0, formattedExpression.length)
            val cursorRect = layout.getCursorRect(safeOffset)
            val cursorX = cursorRect.left.toInt()
            val viewportWidth = expressionScroll.viewportSize
            if (viewportWidth > 0) {
                val visibleStart = expressionScroll.value
                val visibleEnd = visibleStart + viewportWidth
                val margin = 48
                val targetScroll = when {
                    cursorX < visibleStart + margin -> (cursorX - margin).coerceAtLeast(0)
                    cursorX > visibleEnd - margin ->
                        (cursorX - viewportWidth + margin).coerceIn(0, expressionScroll.maxValue)
                    else -> null
                }
                if (targetScroll != null) {
                    if (appAnimationsEnabled) {
                        expressionScroll.animateScrollTo(targetScroll)
                    } else {
                        expressionScroll.scrollTo(targetScroll)
                    }
                }
            }
        }
    }

    val errorText = when (errorType) {
        MathErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        MathErrorType.DOMAIN_ERROR -> when (domainErrorDetail) {
            DomainErrorDetail.INVERSE_TRIG_RANGE -> stringResource(R.string.error_domain_inv_trig)
            DomainErrorDetail.LOG_NON_POSITIVE -> stringResource(R.string.error_domain_log)
            DomainErrorDetail.LOG_INVALID_BASE -> stringResource(R.string.error_domain_log_base)
            DomainErrorDetail.NEGATIVE_FACTORIAL -> stringResource(R.string.error_domain_factorial)
            DomainErrorDetail.NEGATIVE_ROOT -> stringResource(R.string.error_domain_even_root)
            DomainErrorDetail.ZERO_ROOT -> stringResource(R.string.error_domain_zero_root)
            DomainErrorDetail.TAN_UNDEFINED -> stringResource(R.string.error_domain_tan)
            DomainErrorDetail.ACOSH_RANGE -> stringResource(R.string.error_domain_acosh)
            DomainErrorDetail.ATANH_RANGE -> stringResource(R.string.error_domain_atanh)
            DomainErrorDetail.COMBINATORICS_DOMAIN -> stringResource(R.string.error_domain_combinatorics)
            DomainErrorDetail.GENERIC, null -> stringResource(R.string.error_domain)
        }
        MathErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
        MathErrorType.SYNTAX_ERROR -> stringResource(R.string.error_syntax)
        null -> null
    }

    val notSimpleFractionText = stringResource(R.string.fraction_not_simple)
    val previewLineText = when {
        errorText != null -> errorText
        showFraction && isFractionUnavailable -> notSimpleFractionText
        showFraction && fractionDisplay != null -> fractionDisplay
        else -> livePreview
    }
    val isPreviewHintMessage = errorText == null && showFraction && isFractionUnavailable

    val fontScale = LocalDensity.current.fontScale
    val expressionFontSize = remember(formattedExpression.length, compactHeight, fontScale) {
        val len = formattedExpression.length
        val base = if (compactHeight) {
            when {
                len <= 10 -> 40f
                len <= 16 -> 32f
                else -> 26f
            }
        } else {
            when {
                len <= 8 -> 62f
                len <= 12 -> 50f
                len <= 16 -> 40f
                else -> 32f
            }
        }
        val maxScale = if (compactHeight) 1.15f else 1.3f
        if (fontScale > maxScale) (base * (maxScale / fontScale)).sp else base.sp
    }

    val expressionDesc = if (formattedExpression.isEmpty()) {
        stringResource(R.string.cd_expression_empty)
    } else {
        stringResource(R.string.cd_expression_display, formattedExpression)
    }

    val previewDesc = if (previewLineText.isNotEmpty() && errorText == null && !isPreviewHintMessage) {
        stringResource(R.string.cd_result_preview, previewLineText)
    } else {
        previewLineText
    }

    val cursorColor = MaterialTheme.colorScheme.primary
    val expressionColor by animateColorAsState(
        targetValue = if (errorType != null) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = AppMotion.shortTween(appAnimationsEnabled),
        label = "expression_text_color"
    )

    val triggerOverflowAction: (OverflowMenuAction) -> Unit = { action ->
        if (overflowExpanded) {
            overflowExpanded = false
            pendingOverflowAction = action
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 12.dp,
                    top = 4.dp,
                    bottom = if (compactHeight) 10.dp else 18.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Minimal Top Action Row: Memory indicator (left) + Mode switcher, History, Overflow (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.CenterStart) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasMemory,
                        enter = AppMotion.badgeEnter(appAnimationsEnabled),
                        exit = AppMotion.badgeExit(appAnimationsEnabled)
                    ) {
                        val memDesc = stringResource(R.string.cd_memory_indicator, memoryDisplayValue)
                        Surface(
                            onClick = {
                                PlatformCompat.performHaptic(
                                    view,
                                    hapticsEnabled,
                                    CalculatorHapticType.KEY_PRESS
                                )
                                onMemoryBadgeClick()
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("memory_indicator_badge")
                                .semantics { contentDescription = memDesc }
                        ) {
                            Text(
                                text = stringResource(R.string.memory_badge_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            PlatformCompat.performHaptic(
                                view,
                                hapticsEnabled,
                                CalculatorHapticType.KEY_PRESS
                            )
                            onModeSwitcherClick()
                        },
                        modifier = Modifier.testTag("mode_switcher_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = stringResource(R.string.cd_switch_mode),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            PlatformCompat.performHaptic(
                                view,
                                hapticsEnabled,
                                CalculatorHapticType.KEY_PRESS
                            )
                            onHistoryClick()
                        },
                        modifier = Modifier.testTag("history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.cd_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box {
                        IconButton(
                            onClick = {
                                if (!overflowExpanded && pendingOverflowAction == null) {
                                    overflowExpanded = true
                                }
                            },
                            modifier = Modifier.testTag("overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // When app animations are off, unmount DropdownMenu immediately on dismiss
                        // so no popup exit animation runs. When enabled, standard M3 DropdownMenu
                        // pops in and out cleanly and pendingOverflowAction waits for popup detach.
                        if (appAnimationsEnabled || overflowExpanded) {
                            DropdownMenu(
                                expanded = overflowExpanded,
                                onDismissRequest = { overflowExpanded = false },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DisposableEffect(Unit) {
                                    isOverflowPopupAttached = true
                                    onDispose {
                                        isOverflowPopupAttached = false
                                    }
                                }

                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_switch_mode)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.GridView,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = { triggerOverflowAction(OverflowMenuAction.SWITCH_MODE) },
                                    modifier = Modifier.testTag("menu_switch_mode")
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_clear_history)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteSweep,
                                            contentDescription = null
                                        )
                                    },
                                    enabled = hasHistory,
                                    onClick = { triggerOverflowAction(OverflowMenuAction.CLEAR_HISTORY) },
                                    modifier = Modifier.testTag("menu_clear_history")
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_settings)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = { triggerOverflowAction(OverflowMenuAction.SETTINGS) },
                                    modifier = Modifier.testTag("menu_settings")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Primary Expression Display with tap-to-position blinking cursor & long-press copy
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerInput(formattedExpression, isResultEvaluated, copyableResult, hapticsEnabled) {
                        detectTapGestures(
                            onTap = {
                                if (formattedExpression.isNotEmpty()) {
                                    onCursorTap(0)
                                }
                            },
                            onLongPress = {
                                if (isResultEvaluated && copyableResult != null) {
                                    PlatformCompat.performHaptic(
                                        view,
                                        hapticsEnabled,
                                        CalculatorHapticType.LONG_PRESS
                                    )
                                    onCopyResult(copyableResult)
                                }
                            }
                        )
                    }
                    .testTag("expression_display")
                    .semantics { contentDescription = expressionDesc },
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(expressionScroll)
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedExpression.ifEmpty { " " },
                        onTextLayout = { layout -> textLayoutResult = layout },
                        style = TextStyle(
                            fontFamily = appFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = expressionFontSize,
                            lineHeight = expressionFontSize * 1.15f,
                            letterSpacing = (-0.5).sp,
                            textAlign = TextAlign.End,
                            fontFeatureSettings = "tnum"
                        ),
                        color = expressionColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .pointerInput(formattedExpression, isResultEvaluated, copyableResult, hapticsEnabled) {
                                detectTapGestures(
                                    onTap = { tapOffset ->
                                        if (formattedExpression.isEmpty()) {
                                            onCursorTap(0)
                                        } else {
                                            val layout = textLayoutResult ?: return@detectTapGestures
                                            val rawOffset = layout.getOffsetForPosition(tapOffset)
                                            onCursorTap(rawOffset)
                                        }
                                    },
                                    onLongPress = {
                                        if (isResultEvaluated && copyableResult != null) {
                                            PlatformCompat.performHaptic(
                                                view,
                                                hapticsEnabled,
                                                CalculatorHapticType.LONG_PRESS
                                            )
                                            onCopyResult(copyableResult)
                                        }
                                    }
                                )
                            }
                            .drawWithContent {
                                drawContent()
                                if (isCursorVisible) {
                                    val cursorWidthPx = 2.5.dp.toPx()
                                    val layout = textLayoutResult
                                    val cursorX: Float
                                    val topY: Float
                                    val bottomY: Float

                                    if (formattedExpression.isEmpty() || layout == null) {
                                        cursorX = size.width - cursorWidthPx
                                        topY = size.height * 0.12f
                                        bottomY = size.height * 0.88f
                                    } else {
                                        val safeIdx = formattedCursorPosition.coerceIn(
                                            0,
                                            formattedExpression.length
                                        )
                                        val rect = layout.getCursorRect(safeIdx)
                                        cursorX = rect.left.coerceIn(0f, size.width)
                                        val inset = (rect.bottom - rect.top) * 0.1f
                                        topY = (rect.top + inset).coerceAtLeast(0f)
                                        bottomY = (rect.bottom - inset).coerceAtMost(size.height)
                                    }

                                    drawRoundRect(
                                        color = cursorColor,
                                        topLeft = Offset(cursorX, topY),
                                        size = Size(cursorWidthPx, (bottomY - topY).coerceAtLeast(12f)),
                                        cornerRadius = CornerRadius(cursorWidthPx / 2f, cursorWidthPx / 2f)
                                    )
                                }
                            }
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 8.dp))

            // Result Preview / Fraction Toggle / Error Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = if (compactHeight) 36.dp else 44.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Decimal <-> Fraction toggle button next to the result
                Box(contentAlignment = Alignment.CenterStart) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = canToggleFraction,
                        enter = AppMotion.badgeEnter(appAnimationsEnabled),
                        exit = AppMotion.badgeExit(appAnimationsEnabled)
                    ) {
                        val toggleDesc = stringResource(
                            if (showFraction) R.string.cd_toggle_fraction_off else R.string.cd_toggle_fraction_on
                        )
                        val chipBg by animateColorAsState(
                            targetValue = if (showFraction) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            animationSpec = AppMotion.shortTween(appAnimationsEnabled),
                            label = "fraction_chip_bg"
                        )
                        val chipFg by animateColorAsState(
                            targetValue = if (showFraction) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = AppMotion.shortTween(appAnimationsEnabled),
                            label = "fraction_chip_fg"
                        )
                        Surface(
                            onClick = {
                                PlatformCompat.performHaptic(
                                    view,
                                    hapticsEnabled,
                                    CalculatorHapticType.KEY_PRESS
                                )
                                onToggleFraction()
                            },
                            shape = RoundedCornerShape(50),
                            color = chipBg,
                            border = if (showFraction) {
                                null
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fraction_toggle_button")
                                .semantics { contentDescription = toggleDesc }
                        ) {
                            Text(
                                text = stringResource(
                                    if (showFraction) {
                                        R.string.fraction_toggle_to_decimal
                                    } else {
                                        R.string.fraction_toggle_to_fraction
                                    }
                                ),
                                fontFamily = appFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = chipFg,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Live Result Preview / Fraction Result / Error Line (long-press to copy)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                if (previewLineText.isNotEmpty() &&
                                    errorText == null &&
                                    !isPreviewHintMessage &&
                                    copyableResult != null
                                ) {
                                    PlatformCompat.performHaptic(
                                        view,
                                        hapticsEnabled,
                                        CalculatorHapticType.LONG_PRESS
                                    )
                                    onCopyResult(copyableResult)
                                }
                            }
                        )
                        .padding(horizontal = 4.dp)
                        .testTag("result_preview_display")
                        .semantics {
                            if (previewDesc.isNotEmpty()) {
                                contentDescription = previewDesc
                            }
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedContent(
                        targetState = previewLineText,
                        transitionSpec = { AppMotion.resultTextTransition(appAnimationsEnabled) },
                        label = "preview_or_error_transition"
                    ) { textToShow ->
                        val textSize = when {
                            errorText != null -> if (compactHeight) 16.sp else 18.sp
                            isPreviewHintMessage -> if (compactHeight) 15.sp else 17.sp
                            compactHeight -> 24.sp
                            else -> 32.sp
                        }
                        val textColor = when {
                            errorText != null -> MaterialTheme.colorScheme.error
                            isPreviewHintMessage -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                            showFraction && fractionDisplay != null -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = textToShow,
                            style = TextStyle(
                                fontFamily = appFontFamily,
                                fontWeight = if (errorText != null || (showFraction && fractionDisplay != null)) {
                                    FontWeight.Medium
                                } else {
                                    FontWeight.Light
                                },
                                fontSize = textSize,
                                textAlign = TextAlign.End,
                                fontFeatureSettings = "tnum"
                            ),
                            color = textColor,
                            maxLines = if (errorText != null) 2 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
