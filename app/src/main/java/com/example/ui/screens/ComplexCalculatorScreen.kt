package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.settings.AngleUnit
import com.example.tools.ComplexEngine
import com.example.tools.ComplexErrorType
import com.example.tools.ComplexEvalResult
import com.example.tools.ComplexNumber
import com.example.ui.components.CalculatorKey
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ComplexCalculatorScreen(
    defaultAngleUnit: AngleUnit,
    decimalPrecision: Int,
    keyAnimations: Boolean,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val animateKeys = keyAnimations && systemAnimationsEnabled
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.snackbar_copied)

    var expression by rememberSaveable { mutableStateOf("") }
    var cursorPos by rememberSaveable { mutableIntStateOf(0) }
    var blinkEpoch by remember { mutableLongStateOf(0L) }
    var explicitError by rememberSaveable { mutableStateOf<ComplexErrorType?>(null) }
    var angleUnitKey by rememberSaveable(defaultAngleUnit) { mutableStateOf(defaultAngleUnit.key) }
    val angleUnit = AngleUnit.fromKey(angleUnitKey)

    val liveEval = remember(expression) {
        ComplexEngine.evaluate(expression, isPreview = true)
    }

    val displayedValue: ComplexNumber? = (liveEval as? ComplexEvalResult.Success)?.value
    val activeError: ComplexErrorType? = explicitError ?: (liveEval as? ComplexEvalResult.Error)?.type

    fun insertAtCursor(text: String) {
        val pos = cursorPos.coerceIn(0, expression.length)
        expression = expression.substring(0, pos) + text + expression.substring(pos)
        cursorPos = pos + text.length
        explicitError = null
        blinkEpoch++
    }

    fun onParentheses() {
        val pos = cursorPos.coerceIn(0, expression.length)
        val before = expression.substring(0, pos)
        val openCount = before.count { it == '(' }
        val closeCount = before.count { it == ')' }
        val last = before.lastOrNull()
        val insert = if (openCount > closeCount && last != null &&
            (last.isDigit() || last == ')' || last == 'i')
        ) {
            ")"
        } else {
            "("
        }
        insertAtCursor(insert)
    }

    fun onBackspace() {
        val pos = cursorPos.coerceIn(0, expression.length)
        if (pos == 0) return
        expression = expression.substring(0, pos - 1) + expression.substring(pos)
        cursorPos = pos - 1
        explicitError = null
        blinkEpoch++
    }

    fun onClearAll() {
        expression = ""
        cursorPos = 0
        explicitError = null
        blinkEpoch++
    }

    fun onEquals() {
        when (val result = ComplexEngine.evaluate(expression, isPreview = false)) {
            is ComplexEvalResult.Success -> {
                val formatted = result.value.formatRectangular(decimalPrecision.coerceAtMost(8))
                expression = formatted.replace(" ", "")
                cursorPos = expression.length
                explicitError = null
                blinkEpoch++
            }
            is ComplexEvalResult.Error -> {
                explicitError = result.type
                PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.ERROR)
            }
            ComplexEvalResult.Incomplete -> Unit
        }
    }

    val copyValue: (String) -> Unit = { value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Complex result", value))
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_complex_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("complex_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_navigate_back)
                        )
                    }
                },
                actions = {
                    Surface(
                        onClick = {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            angleUnitKey = if (angleUnit == AngleUnit.DEGREES) {
                                AngleUnit.RADIANS.key
                            } else {
                                AngleUnit.DEGREES.key
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                            .testTag("complex_angle_toggle")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(
                                    if (angleUnit == AngleUnit.DEGREES) {
                                        R.string.settings_angle_deg_short
                                    } else {
                                        R.string.settings_angle_rad_short
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onOpenModeSwitcher()
                        },
                        modifier = Modifier.testTag("complex_mode_switcher_button")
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            val isWide = maxWidth >= 600.dp && maxWidth > maxHeight
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ComplexDisplayPanel(
                        expression = expression,
                        cursorPos = cursorPos,
                        blinkEpoch = blinkEpoch,
                        systemAnimationsEnabled = systemAnimationsEnabled,
                        result = displayedValue,
                        errorType = activeError,
                        angleUnit = angleUnit,
                        decimalPrecision = decimalPrecision,
                        hapticsEnabled = hapticsEnabled,
                        onCursorTap = { newPos ->
                            cursorPos = newPos.coerceIn(0, expression.length)
                            blinkEpoch++
                        },
                        onCopy = copyValue,
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxHeight()
                    )
                    ComplexKeypad(
                        animateShape = animateKeys,
                        hapticsEnabled = hapticsEnabled,
                        onInsert = ::insertAtCursor,
                        onParentheses = ::onParentheses,
                        onBackspace = ::onBackspace,
                        onClearAll = ::onClearAll,
                        onEquals = ::onEquals,
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 580.dp)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ComplexDisplayPanel(
                            expression = expression,
                            cursorPos = cursorPos,
                            blinkEpoch = blinkEpoch,
                            systemAnimationsEnabled = systemAnimationsEnabled,
                            result = displayedValue,
                            errorType = activeError,
                            angleUnit = angleUnit,
                            decimalPrecision = decimalPrecision,
                            hapticsEnabled = hapticsEnabled,
                            onCursorTap = { newPos ->
                                cursorPos = newPos.coerceIn(0, expression.length)
                                blinkEpoch++
                            },
                            onCopy = copyValue,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ComplexKeypad(
                            animateShape = animateKeys,
                            hapticsEnabled = hapticsEnabled,
                            onInsert = ::insertAtCursor,
                            onParentheses = ::onParentheses,
                            onBackspace = ::onBackspace,
                            onClearAll = ::onClearAll,
                            onEquals = ::onEquals,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComplexDisplayPanel(
    expression: String,
    cursorPos: Int,
    blinkEpoch: Long,
    systemAnimationsEnabled: Boolean,
    result: ComplexNumber?,
    errorType: ComplexErrorType?,
    angleUnit: AngleUnit,
    decimalPrecision: Int,
    hapticsEnabled: Boolean,
    onCursorTap: (Int) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    val exprScroll = rememberScrollState()
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var cursorVisible by remember { mutableStateOf(true) }
    val cursorColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(blinkEpoch, systemAnimationsEnabled) {
        cursorVisible = true
        if (!systemAnimationsEnabled) return@LaunchedEffect
        delay(500L)
        while (true) {
            cursorVisible = !cursorVisible
            delay(530L)
        }
    }

    LaunchedEffect(expression, cursorPos) {
        if (cursorPos >= expression.length) {
            exprScroll.animateScrollTo(exprScroll.maxValue)
        }
    }

    val rectText = result?.formatRectangular(decimalPrecision.coerceAtMost(8))
    val polarText = result?.formatPolar(angleUnit, decimalPrecision.coerceAtMost(6))
    val errorText = when (errorType) {
        ComplexErrorType.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        ComplexErrorType.OVERFLOW -> stringResource(R.string.error_overflow)
        ComplexErrorType.SYNTAX_ERROR -> stringResource(R.string.error_syntax)
        null -> null
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.testTag("complex_display_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Expression row with tap-to-move blinking cursor
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("complex_expression_display"),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(exprScroll)
                        .padding(end = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    val exprFont = when {
                        expression.length <= 12 -> 34.sp
                        expression.length <= 20 -> 26.sp
                        else -> 22.sp
                    }
                    Text(
                        text = expression.ifEmpty { " " },
                        onTextLayout = { textLayout = it },
                        style = TextStyle(
                            fontFamily = appFontFamily,
                            fontSize = exprFont,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (errorText != null) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .pointerInput(expression) {
                                detectTapGestures { offset ->
                                    if (expression.isEmpty()) {
                                        onCursorTap(0)
                                    } else {
                                        val layout = textLayout ?: return@detectTapGestures
                                        onCursorTap(layout.getOffsetForPosition(offset))
                                    }
                                }
                            }
                            .drawWithContent {
                                drawContent()
                                if (cursorVisible) {
                                    val w = 2.5.dp.toPx()
                                    val layout = textLayout
                                    val x: Float
                                    val top: Float
                                    val bottom: Float
                                    if (expression.isEmpty() || layout == null) {
                                        x = size.width - w
                                        top = size.height * 0.12f
                                        bottom = size.height * 0.88f
                                    } else {
                                        val rect = layout.getCursorRect(cursorPos.coerceIn(0, expression.length))
                                        x = rect.left.coerceIn(0f, size.width)
                                        top = rect.top.coerceAtLeast(0f)
                                        bottom = rect.bottom.coerceAtMost(size.height)
                                    }
                                    drawRoundRect(
                                        color = cursorColor,
                                        topLeft = Offset(x, top),
                                        size = Size(w, (bottom - top).coerceAtLeast(12f)),
                                        cornerRadius = CornerRadius(w / 2f, w / 2f)
                                    )
                                }
                            }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            if (errorText != null) {
                Text(
                    text = errorText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Rectangular form (a + bi)
                val rectDesc = if (rectText != null) {
                    stringResource(R.string.cd_complex_rectangular, rectText)
                } else {
                    stringResource(R.string.complex_rectangular_label)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                if (rectText != null) {
                                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.LONG_PRESS)
                                    onCopy(rectText)
                                }
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("complex_rect_result")
                        .semantics(mergeDescendants = true) { contentDescription = rectDesc },
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(R.string.complex_rectangular_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = rectText ?: "0",
                        transitionSpec = { AppMotion.subtleFadeTransition(appAnimationsEnabled) },
                        label = "complex_rect_text"
                    ) { animatedRect ->
                        Text(
                            text = animatedRect,
                            style = TextStyle(
                                fontFamily = appFontFamily,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.End
                        )
                    }
                }

                // Polar form (magnitude ∠ angle)
                val polarDesc = if (polarText != null) {
                    stringResource(R.string.cd_complex_polar, polarText)
                } else {
                    stringResource(R.string.complex_polar_label)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                if (polarText != null) {
                                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.LONG_PRESS)
                                    onCopy(polarText)
                                }
                            }
                        )
                        .padding(vertical = 2.dp)
                        .testTag("complex_polar_result")
                        .semantics(mergeDescendants = true) { contentDescription = polarDesc },
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(R.string.complex_polar_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AnimatedContent(
                        targetState = polarText ?: "0 ∠ 0°",
                        transitionSpec = { AppMotion.subtleFadeTransition(appAnimationsEnabled) },
                        label = "complex_polar_text"
                    ) { animatedPolar ->
                        Text(
                            text = animatedPolar,
                            style = TextStyle(
                                fontFamily = appFontFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplexKeypad(
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onInsert: (String) -> Unit,
    onParentheses: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val digitBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val digitFg = MaterialTheme.colorScheme.onSurface
    val opBg = MaterialTheme.colorScheme.secondaryContainer
    val opFg = MaterialTheme.colorScheme.onSecondaryContainer
    val acBg = MaterialTheme.colorScheme.primaryContainer
    val acFg = MaterialTheme.colorScheme.onPrimaryContainer
    val eqBg = MaterialTheme.colorScheme.tertiaryContainer
    val eqFg = MaterialTheme.colorScheme.onTertiaryContainer
    val iBg = MaterialTheme.colorScheme.primary
    val iFg = MaterialTheme.colorScheme.onPrimary

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: AC, i, ^, √
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = "AC",
                talkBackLabel = stringResource(R.string.cd_key_ac),
                tag = "complex_key_ac",
                containerColor = acBg,
                contentColor = acFg,
                onClick = onClearAll,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                hapticType = CalculatorHapticType.CLEAR,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "i",
                talkBackLabel = stringResource(R.string.cd_key_imaginary),
                tag = "complex_key_i",
                containerColor = iBg,
                contentColor = iFg,
                onClick = { onInsert("i") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "^",
                talkBackLabel = stringResource(R.string.cd_key_power),
                tag = "complex_key_pow",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("^") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "√",
                talkBackLabel = stringResource(R.string.cd_key_sqrt),
                tag = "complex_key_sqrt",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("√(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: 7, 8, 9, ÷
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
                    tag = "complex_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onInsert(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "÷",
                talkBackLabel = stringResource(R.string.cd_key_divide),
                tag = "complex_key_div",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("÷") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: 4, 5, 6, ×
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
                    tag = "complex_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onInsert(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "×",
                talkBackLabel = stringResource(R.string.cd_key_multiply),
                tag = "complex_key_mul",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("×") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 4: 1, 2, 3, −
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
                    tag = "complex_key_$d",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = { onInsert(d) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 28.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "−",
                talkBackLabel = stringResource(R.string.cd_key_subtract),
                tag = "complex_key_sub",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("−") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 5: ( ), 0, ., +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = "( )",
                talkBackLabel = stringResource(R.string.cd_key_parens),
                tag = "complex_key_parens",
                containerColor = opBg,
                contentColor = opFg,
                onClick = onParentheses,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "0",
                talkBackLabel = stringResource(R.string.cd_key_digit, "0"),
                tag = "complex_key_0",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = { onInsert("0") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 28.sp,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = ".",
                talkBackLabel = stringResource(R.string.cd_key_decimal),
                tag = "complex_key_dot",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = { onInsert(".") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 28.sp,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "+",
                talkBackLabel = stringResource(R.string.cd_key_add),
                tag = "complex_key_add",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onInsert("+") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 6: ⌫ and wide =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = "⌫",
                talkBackLabel = stringResource(R.string.cd_key_backspace),
                tag = "complex_key_backspace",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = onBackspace,
                onLongClick = onClearAll,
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
            CalculatorKey(
                label = "=",
                talkBackLabel = stringResource(R.string.cd_key_equals),
                tag = "complex_key_equals",
                containerColor = eqBg,
                contentColor = eqFg,
                onClick = onEquals,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                hapticType = CalculatorHapticType.EQUALS,
                fontSize = 28.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(3f)
            )
        }
    }
}
