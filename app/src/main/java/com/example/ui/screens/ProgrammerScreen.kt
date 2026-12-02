package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.GridView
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.tools.NumberBase
import com.example.tools.ProgrammerEngine
import com.example.tools.ProgrammerOp
import com.example.ui.components.CalculatorKey
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import com.example.ui.util.rememberSystemAnimationsEnabled

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgrammerScreen(
    keyAnimations: Boolean,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit
) {
    val view = LocalView.current
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val animateKeys = keyAnimations && systemAnimationsEnabled

    var activeBaseName by rememberSaveable { mutableStateOf(NumberBase.DEC.name) }
    val activeBase = NumberBase.entries.firstOrNull { it.name == activeBaseName } ?: NumberBase.DEC

    var currentValue by rememberSaveable { mutableStateOf(0L) }
    var inputBuffer by rememberSaveable { mutableStateOf("0") }
    var accumulator by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingOpName by rememberSaveable { mutableStateOf<String?>(null) }
    var waitingForOperand by rememberSaveable { mutableStateOf(false) }
    var hasError by rememberSaveable { mutableStateOf(false) }

    val pendingOp = pendingOpName?.let { name -> ProgrammerOp.entries.firstOrNull { it.name == name } }

    fun switchBase(nextBase: NumberBase) {
        activeBaseName = nextBase.name
        inputBuffer = ProgrammerEngine.formatRaw(currentValue, nextBase)
    }

    fun clearAll() {
        currentValue = 0L
        inputBuffer = "0"
        accumulator = null
        pendingOpName = null
        waitingForOperand = false
        hasError = false
    }

    fun onDigit(ch: Char) {
        if (!activeBase.isDigitAllowed(ch)) return
        hasError = false
        val nextRaw = if (waitingForOperand || inputBuffer == "0") {
            waitingForOperand = false
            ch.toString()
        } else {
            inputBuffer + ch
        }
        val parsed = ProgrammerEngine.parse(nextRaw, activeBase)
        if (parsed != null) {
            inputBuffer = nextRaw
            currentValue = parsed
        }
    }

    fun onBackspace() {
        if (hasError) {
            clearAll()
            return
        }
        if (waitingForOperand) return
        val nextRaw = if (inputBuffer.length <= 1 || (inputBuffer.length == 2 && inputBuffer.startsWith("-"))) {
            "0"
        } else {
            inputBuffer.dropLast(1)
        }
        inputBuffer = nextRaw
        currentValue = ProgrammerEngine.parse(nextRaw, activeBase) ?: 0L
    }

    fun onToggleSign() {
        hasError = false
        currentValue = -currentValue
        inputBuffer = ProgrammerEngine.formatRaw(currentValue, activeBase)
    }

    fun onNot() {
        hasError = false
        currentValue = ProgrammerEngine.applyNot(currentValue)
        inputBuffer = ProgrammerEngine.formatRaw(currentValue, activeBase)
        waitingForOperand = false
    }

    fun onBinaryOp(op: ProgrammerOp) {
        hasError = false
        val acc = accumulator
        val prevOp = pendingOp
        if (acc != null && prevOp != null && !waitingForOperand) {
            val evaluated = ProgrammerEngine.applyBinary(acc, prevOp, currentValue)
            if (evaluated == null) {
                hasError = true
                accumulator = null
                pendingOpName = null
                waitingForOperand = true
                return
            }
            currentValue = evaluated
            inputBuffer = ProgrammerEngine.formatRaw(evaluated, activeBase)
            accumulator = evaluated
        } else {
            accumulator = currentValue
        }
        pendingOpName = op.name
        waitingForOperand = true
    }

    fun onEquals() {
        val acc = accumulator ?: return
        val op = pendingOp ?: return
        val evaluated = ProgrammerEngine.applyBinary(acc, op, currentValue)
        if (evaluated == null) {
            hasError = true
            accumulator = null
            pendingOpName = null
            waitingForOperand = true
            return
        }
        hasError = false
        currentValue = evaluated
        inputBuffer = ProgrammerEngine.formatRaw(evaluated, activeBase)
        accumulator = null
        pendingOpName = null
        waitingForOperand = true
    }

    val pendingText = if (accumulator != null && pendingOp != null) {
        "${ProgrammerEngine.formatGrouped(accumulator!!, activeBase)} ${pendingOp.symbol}"
    } else {
        ""
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.mode_programmer_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("programmer_back_button")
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
                        modifier = Modifier.testTag("programmer_mode_switcher_button")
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
                    ProgrammerDisplayCard(
                        currentValue = currentValue,
                        activeBase = activeBase,
                        pendingText = pendingText,
                        hasError = hasError,
                        hapticsEnabled = hapticsEnabled,
                        onSelectBase = ::switchBase,
                        modifier = Modifier
                            .weight(0.44f)
                            .fillMaxHeight()
                    )
                    ProgrammerKeypad(
                        activeBase = activeBase,
                        animateShape = animateKeys,
                        hapticsEnabled = hapticsEnabled,
                        onDigit = ::onDigit,
                        onBinaryOp = ::onBinaryOp,
                        onNot = ::onNot,
                        onToggleSign = ::onToggleSign,
                        onBackspace = ::onBackspace,
                        onClearAll = ::clearAll,
                        onEquals = ::onEquals,
                        modifier = Modifier
                            .weight(0.56f)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProgrammerDisplayCard(
                            currentValue = currentValue,
                            activeBase = activeBase,
                            pendingText = pendingText,
                            hasError = hasError,
                            hapticsEnabled = hapticsEnabled,
                            onSelectBase = ::switchBase,
                            modifier = Modifier.fillMaxWidth()
                        )
                        ProgrammerKeypad(
                            activeBase = activeBase,
                            animateShape = animateKeys,
                            hapticsEnabled = hapticsEnabled,
                            onDigit = ::onDigit,
                            onBinaryOp = ::onBinaryOp,
                            onNot = ::onNot,
                            onToggleSign = ::onToggleSign,
                            onBackspace = ::onBackspace,
                            onClearAll = ::clearAll,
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

@Composable
private fun ProgrammerDisplayCard(
    currentValue: Long,
    activeBase: NumberBase,
    pendingText: String,
    hasError: Boolean,
    hapticsEnabled: Boolean,
    onSelectBase: (NumberBase) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current
    val appFontFamily = LocalAppFontFamily.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.testTag("programmer_display_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (pendingText.isNotEmpty() || hasError) {
                Text(
                    text = if (hasError) stringResource(R.string.error_divide_by_zero) else pendingText,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            NumberBase.entries.forEach { base ->
                val isSelected = base == activeBase
                val formatted = ProgrammerEngine.formatGrouped(currentValue, base)
                val desc = stringResource(R.string.cd_programmer_base_row, base.label, formatted)
                val scroll = rememberScrollState()
                val rowBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    animationSpec = AppMotion.shortTween(appAnimationsEnabled),
                    label = "prog_base_bg_${base.label}"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = rowBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .semantics(mergeDescendants = true) {
                            selected = isSelected
                            contentDescription = desc
                        }
                        .clickable(role = Role.Tab) {
                            PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                            onSelectBase(base)
                        }
                        .testTag("programmer_base_${base.label.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = base.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.width(42.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(scroll),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = formatted,
                                style = TextStyle(
                                    fontFamily = appFontFamily,
                                    fontSize = if (isSelected) 22.sp else 16.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgrammerKeypad(
    activeBase: NumberBase,
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onDigit: (Char) -> Unit,
    onBinaryOp: (ProgrammerOp) -> Unit,
    onNot: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val digitBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val digitFg = MaterialTheme.colorScheme.onSurface
    val bitBg = MaterialTheme.colorScheme.surfaceContainerLow
    val bitFg = MaterialTheme.colorScheme.primary
    val opBg = MaterialTheme.colorScheme.secondaryContainer
    val opFg = MaterialTheme.colorScheme.onSecondaryContainer
    val acBg = MaterialTheme.colorScheme.primaryContainer
    val acFg = MaterialTheme.colorScheme.onPrimaryContainer
    val eqBg = MaterialTheme.colorScheme.tertiaryContainer
    val eqFg = MaterialTheme.colorScheme.onTertiaryContainer

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Bitwise row: AND, OR, XOR, NOT, <<, >>
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.85f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "AND",
                talkBackLabel = stringResource(R.string.cd_bitwise_and),
                tag = "prog_key_and",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = { onBinaryOp(ProgrammerOp.AND) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "OR",
                talkBackLabel = stringResource(R.string.cd_bitwise_or),
                tag = "prog_key_or",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = { onBinaryOp(ProgrammerOp.OR) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "XOR",
                talkBackLabel = stringResource(R.string.cd_bitwise_xor),
                tag = "prog_key_xor",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = { onBinaryOp(ProgrammerOp.XOR) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "NOT",
                talkBackLabel = stringResource(R.string.cd_bitwise_not),
                tag = "prog_key_not",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = onNot,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "<<",
                talkBackLabel = stringResource(R.string.cd_bitwise_shl),
                tag = "prog_key_shl",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = { onBinaryOp(ProgrammerOp.SHL) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = ">>",
                talkBackLabel = stringResource(R.string.cd_bitwise_shr),
                tag = "prog_key_shr",
                containerColor = bitBg,
                contentColor = bitFg,
                onClick = { onBinaryOp(ProgrammerOp.SHR) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 1: A, B, AC, ⌫, ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf('A', 'B').forEach { ch ->
                CalculatorKey(
                    label = ch.toString(),
                    talkBackLabel = stringResource(R.string.cd_hex_digit, ch.toString()),
                    tag = "prog_key_$ch",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    enabled = activeBase.isDigitAllowed(ch),
                    onClick = { onDigit(ch) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "AC",
                talkBackLabel = stringResource(R.string.cd_key_ac),
                tag = "prog_key_ac",
                containerColor = acBg,
                contentColor = acFg,
                onClick = onClearAll,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                hapticType = CalculatorHapticType.CLEAR,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "⌫",
                talkBackLabel = stringResource(R.string.cd_key_backspace),
                tag = "prog_key_backspace",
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
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
            CalculatorKey(
                label = "÷",
                talkBackLabel = stringResource(R.string.cd_key_divide),
                tag = "prog_key_div",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onBinaryOp(ProgrammerOp.DIV) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: C, 7, 8, 9, ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf('C', '7', '8', '9').forEach { ch ->
                CalculatorKey(
                    label = ch.toString(),
                    talkBackLabel = if (ch.isLetter()) {
                        stringResource(R.string.cd_hex_digit, ch.toString())
                    } else {
                        stringResource(R.string.cd_key_digit, ch.toString())
                    },
                    tag = "prog_key_$ch",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    enabled = activeBase.isDigitAllowed(ch),
                    onClick = { onDigit(ch) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 24.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "×",
                talkBackLabel = stringResource(R.string.cd_key_multiply),
                tag = "prog_key_mul",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onBinaryOp(ProgrammerOp.MUL) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: D, 4, 5, 6, −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf('D', '4', '5', '6').forEach { ch ->
                CalculatorKey(
                    label = ch.toString(),
                    talkBackLabel = if (ch.isLetter()) {
                        stringResource(R.string.cd_hex_digit, ch.toString())
                    } else {
                        stringResource(R.string.cd_key_digit, ch.toString())
                    },
                    tag = "prog_key_$ch",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    enabled = activeBase.isDigitAllowed(ch),
                    onClick = { onDigit(ch) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 24.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "−",
                talkBackLabel = stringResource(R.string.cd_key_subtract),
                tag = "prog_key_sub",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onBinaryOp(ProgrammerOp.SUB) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 4: E, 1, 2, 3, +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf('E', '1', '2', '3').forEach { ch ->
                CalculatorKey(
                    label = ch.toString(),
                    talkBackLabel = if (ch.isLetter()) {
                        stringResource(R.string.cd_hex_digit, ch.toString())
                    } else {
                        stringResource(R.string.cd_key_digit, ch.toString())
                    },
                    tag = "prog_key_$ch",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    enabled = activeBase.isDigitAllowed(ch),
                    onClick = { onDigit(ch) },
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    fontSize = 24.sp,
                    modifier = Modifier.weight(1f)
                )
            }
            CalculatorKey(
                label = "+",
                talkBackLabel = stringResource(R.string.cd_key_add),
                tag = "prog_key_add",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onBinaryOp(ProgrammerOp.ADD) },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 5: F, +/−, 0 (wide), =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "F",
                talkBackLabel = stringResource(R.string.cd_hex_digit, "F"),
                tag = "prog_key_F",
                containerColor = digitBg,
                contentColor = digitFg,
                enabled = activeBase.isDigitAllowed('F'),
                onClick = { onDigit('F') },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "+/−",
                talkBackLabel = stringResource(R.string.cd_toggle_sign),
                tag = "prog_key_sign",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = onToggleSign,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            CalculatorKey(
                label = "0",
                talkBackLabel = stringResource(R.string.cd_key_digit, "0"),
                tag = "prog_key_0",
                containerColor = digitBg,
                contentColor = digitFg,
                onClick = { onDigit('0') },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 24.sp,
                modifier = Modifier.weight(2f)
            )
            CalculatorKey(
                label = "=",
                talkBackLabel = stringResource(R.string.cd_key_equals),
                tag = "prog_key_equals",
                containerColor = eqBg,
                contentColor = eqFg,
                onClick = onEquals,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                hapticType = CalculatorHapticType.EQUALS,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
