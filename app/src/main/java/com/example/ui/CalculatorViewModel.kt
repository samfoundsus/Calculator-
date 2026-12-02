package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppConfig
import com.example.BuildConfig
import com.example.data.history.HistoryEntity
import com.example.data.history.HistoryRepository
import com.example.data.settings.AngleUnit
import com.example.data.settings.AppFont
import com.example.data.settings.CalculatorSettings
import com.example.data.settings.HistoryLimit
import com.example.data.settings.RatesUpdateFrequency
import com.example.data.settings.SettingsRepository
import com.example.data.settings.ThemeMode
import com.example.data.settings.UnitSystem
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import com.example.math.CalculatorEngine
import com.example.math.DomainErrorDetail
import com.example.math.EvaluationResult
import com.example.math.ExpressionFormatter
import com.example.math.FractionConverter
import com.example.math.FractionResult
import com.example.math.MathErrorType
import kotlin.random.Random
import com.example.updater.ApkInstallManager
import com.example.updater.GitHubReleaseClient
import com.example.updater.GitHubReleaseInfo
import com.example.updater.InstallEvent
import com.example.updater.UpdateCheckResult
import com.example.updater.UpdateErrorReason
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class CalculatorUiState(
    val rawExpression: String = "",
    val formattedExpression: String = "",
    val rawCursorPosition: Int = 0,
    val formattedCursorPosition: Int = 0,
    val cursorBlinkEpoch: Long = 0L,
    val livePreview: String = "",
    val copyableResult: String? = null,
    val errorType: MathErrorType? = null,
    val domainErrorDetail: DomainErrorDetail? = null,
    val isResultEvaluated: Boolean = false,
    val showFraction: Boolean = false,
    val fractionDisplay: String? = null,
    val isFractionUnavailable: Boolean = false,
    val canToggleFraction: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val isInverseMode: Boolean = false,
    val hasMemory: Boolean = false,
    val memoryDisplayValue: String = "",
    val settings: CalculatorSettings = CalculatorSettings(),
    val history: List<HistoryEntity> = emptyList()
)

sealed interface CalculatorEvent {
    data object EvaluationErrorHaptic : CalculatorEvent
    data object EvaluationSuccessHaptic : CalculatorEvent
}

sealed interface UpdaterStatusMessage {
    data object NotConfigured : UpdaterStatusMessage
    data object NoUpdatesAvailable : UpdaterStatusMessage
    data object UpToDate : UpdaterStatusMessage
    data class UpdateAvailable(val tagName: String) : UpdaterStatusMessage
    data class Error(val reason: UpdateErrorReason) : UpdaterStatusMessage
}

sealed interface DownloadProgressState {
    data object Idle : DownloadProgressState
    data class Downloading(val downloadedBytes: Long, val totalBytes: Long) : DownloadProgressState
    data object Installing : DownloadProgressState
    data class Failed(val reason: UpdateErrorReason) : DownloadProgressState
}

data class UpdaterUiState(
    val isChecking: Boolean = false,
    val statusMessage: UpdaterStatusMessage? = null,
    val availableRelease: GitHubReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val showPermissionRationale: Boolean = false,
    val downloadState: DownloadProgressState = DownloadProgressState.Idle
)

private data class WorkingState(
    val rawExpression: String = "",
    val cursorPosition: Int = 0,
    val cursorBlinkEpoch: Long = 0L,
    val errorType: MathErrorType? = null,
    val domainErrorDetail: DomainErrorDetail? = null,
    val isResultEvaluated: Boolean = false,
    val showFraction: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val isInverseMode: Boolean = false
)

class CalculatorViewModel(
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val workingState = MutableStateFlow(WorkingState())

    private val _events = MutableSharedFlow<CalculatorEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<CalculatorEvent> = _events.asSharedFlow()

    private val _updaterState = MutableStateFlow(UpdaterUiState())
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()

    private val _updaterSnackbar = MutableSharedFlow<UpdaterStatusMessage>(extraBufferCapacity = 4)
    val updaterSnackbar: SharedFlow<UpdaterStatusMessage> = _updaterSnackbar.asSharedFlow()

    private var downloadJob: Job? = null
    private var launchCheckTriggered = false

    val settings: StateFlow<CalculatorSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CalculatorSettings()
        )

    val uiState: StateFlow<CalculatorUiState> = combine(
        workingState,
        settings,
        historyRepository.history
    ) { work, currentSettings, historyList ->
        val safeCursor = work.cursorPosition.coerceIn(0, work.rawExpression.length)
        val formattedExpr = ExpressionFormatter.formatExpressionForDisplay(work.rawExpression)
        val formattedCursor = ExpressionFormatter.rawToFormattedIndex(work.rawExpression, safeCursor)

        val lastAnsBd = currentSettings.lastAnswerValue?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val evaluation = if (work.errorType == null && work.rawExpression.isNotEmpty()) {
            CalculatorEngine.evaluate(
                expression = work.rawExpression,
                angleUnit = currentSettings.angleUnit,
                decimalPrecision = currentSettings.decimalPrecision,
                isPreview = !work.isResultEvaluated,
                lastAnswer = lastAnsBd
            )
        } else {
            EvaluationResult.Empty
        }

        val livePreview = when {
            work.errorType != null -> ""
            work.isResultEvaluated -> ""
            evaluation is EvaluationResult.Success &&
                CalculatorEngine.shouldShowLivePreview(work.rawExpression) -> evaluation.displayFormatted
            else -> ""
        }

        val canToggleFraction = work.errorType == null &&
            evaluation is EvaluationResult.Success &&
            (livePreview.isNotEmpty() || work.isResultEvaluated || work.rawExpression.contains('.'))

        var fractionDisplay: String? = null
        var isFractionUnavailable = false
        if (canToggleFraction && work.showFraction && evaluation is EvaluationResult.Success) {
            when (val fracResult = FractionConverter.toFraction(evaluation.value)) {
                is FractionResult.Fraction -> {
                    fractionDisplay = fracResult.formatted
                }
                is FractionResult.WholeNumber -> {
                    fractionDisplay = fracResult.formatted
                }
                FractionResult.NotSimpleFraction -> {
                    isFractionUnavailable = true
                }
            }
        }

        val copyableResult = when {
            work.errorType != null -> null
            work.showFraction && fractionDisplay != null -> fractionDisplay.replace('−', '-')
            work.isResultEvaluated && evaluation is EvaluationResult.Success -> evaluation.copyFormatted
            work.isResultEvaluated && work.rawExpression.isNotEmpty() -> work.rawExpression.replace('−', '-')
            evaluation is EvaluationResult.Success -> evaluation.copyFormatted
            else -> null
        }

        val storedMemoryBd = currentSettings.memoryValue?.toBigDecimalOrNull()
        val memoryDisplay = storedMemoryBd?.let {
            ExpressionFormatter.formatForDisplay(it, currentSettings.decimalPrecision)
        } ?: ""

        CalculatorUiState(
            rawExpression = work.rawExpression,
            formattedExpression = formattedExpr,
            rawCursorPosition = safeCursor,
            formattedCursorPosition = formattedCursor,
            cursorBlinkEpoch = work.cursorBlinkEpoch,
            livePreview = livePreview,
            copyableResult = copyableResult,
            errorType = work.errorType,
            domainErrorDetail = work.domainErrorDetail,
            isResultEvaluated = work.isResultEvaluated,
            showFraction = work.showFraction,
            fractionDisplay = fractionDisplay,
            isFractionUnavailable = isFractionUnavailable,
            canToggleFraction = canToggleFraction,
            isScientificExpanded = work.isScientificExpanded,
            isInverseMode = work.isInverseMode,
            hasMemory = storedMemoryBd != null,
            memoryDisplayValue = memoryDisplay,
            settings = currentSettings,
            history = historyList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculatorUiState()
    )

    // --- Cursor & Keypad Input Actions ---

    fun onCursorTap(formattedIndex: Int) {
        workingState.update { state ->
            val mapped = ExpressionFormatter.formattedToRawIndex(state.rawExpression, formattedIndex)
            state.copy(
                cursorPosition = mapped,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                // If user explicitly repositions cursor into an evaluated result, enter editing mode
                isResultEvaluated = if (mapped != state.rawExpression.length) false else state.isResultEvaluated
            )
        }
    }

    fun onDigit(digit: String) {
        workingState.update { state ->
            val shouldStartFresh = state.errorType != null ||
                (state.isResultEvaluated && state.cursorPosition >= state.rawExpression.length)
            if (shouldStartFresh) {
                return@update state.copy(
                    rawExpression = digit,
                    cursorPosition = digit.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)

            if (expr == "0" && cursor == 1) {
                return@update state.copy(
                    rawExpression = digit,
                    cursorPosition = digit.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val updated = expr.substring(0, cursor) + digit + expr.substring(cursor)
            state.copy(
                rawExpression = updated,
                cursorPosition = cursor + digit.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onDecimalPoint() {
        workingState.update { state ->
            val shouldStartFresh = state.errorType != null ||
                (state.isResultEvaluated && state.cursorPosition >= state.rawExpression.length)
            if (shouldStartFresh) {
                return@update state.copy(
                    rawExpression = "0.",
                    cursorPosition = 2,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)

            // Do not allow a decimal point inside an exponent (e.g. 1.5E3)
            var expScan = cursor
            while (expScan > 0 && expr[expScan - 1].isDigit()) expScan--
            if (expScan > 0 && (expr[expScan - 1] == '−' || expr[expScan - 1] == '-' || expr[expScan - 1] == '+')) {
                expScan--
            }
            if (expScan > 0 && expr[expScan - 1] == 'E') {
                return@update state
            }

            // Scan the active numeric token surrounding cursor to prevent duplicate decimal points
            var left = cursor
            while (left > 0 && (expr[left - 1].isDigit() || expr[left - 1] == '.')) left--
            var right = cursor
            while (right < expr.length && (expr[right].isDigit() || expr[right] == '.')) right++
            if (expr.substring(left, right).contains('.')) {
                return@update state
            }

            val prevChar = if (cursor > 0) expr[cursor - 1] else null
            val insertion = if (prevChar == null || !prevChar.isDigit()) "0." else "."
            val updated = expr.substring(0, cursor) + insertion + expr.substring(cursor)
            state.copy(
                rawExpression = updated,
                cursorPosition = cursor + insertion.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onOperator(operator: String) {
        workingState.update { state ->
            val expr = if (state.errorType != null) "" else state.rawExpression
            val cursor = if (state.errorType != null) 0 else state.cursorPosition.coerceIn(0, expr.length)

            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)

            if (prefix.isEmpty()) {
                return@update if (operator == "−") {
                    if (suffix.startsWith("−")) {
                        state
                    } else {
                        state.copy(
                            rawExpression = "−$suffix",
                            cursorPosition = 1,
                            cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                            errorType = null,
                            domainErrorDetail = null,
                            isResultEvaluated = false
                        )
                    }
                } else {
                    state
                }
            }

            // Allow negative exponent right after E (e.g. 1.5E−4)
            if (prefix.endsWith("E")) {
                return@update if (operator == "−") {
                    state.copy(
                        rawExpression = "${prefix}−$suffix",
                        cursorPosition = prefix.length + 1,
                        cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                        errorType = null,
                        domainErrorDetail = null,
                        isResultEvaluated = false
                    )
                } else {
                    state
                }
            }

            val wordOps = listOf(" nPr ", " nCr ", " mod ", "ⁿ√")
            val matchedWordOp = wordOps.firstOrNull { prefix.endsWith(it) }
            if (matchedWordOp != null) {
                val newPrefix = if (operator == "−") {
                    "$prefix−"
                } else {
                    prefix.dropLast(matchedWordOp.length) + operator
                }
                return@update state.copy(
                    rawExpression = newPrefix + suffix,
                    cursorPosition = newPrefix.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val last = prefix.last()
            val isBinaryOp = last == '+' || last == '−' || last == '×' || last == '÷' || last == '^'

            val newPrefix = when {
                operator == "−" && (last == '×' || last == '÷' || last == '^' || last == '(' || prefix.endsWith(", ")) -> {
                    "$prefix−"
                }
                prefix == "−" && operator != "−" -> {
                    prefix
                }
                isBinaryOp -> {
                    val trimmed = prefix.dropLastWhile {
                        it == '+' || it == '−' || it == '×' || it == '÷' || it == '^'
                    }
                    if (trimmed.isEmpty()) {
                        if (operator == "−") "−" else ""
                    } else {
                        trimmed + operator
                    }
                }
                (last == '(' || prefix.endsWith(", ")) && operator != "−" -> prefix
                last == '.' -> "${prefix.dropLast(1)}$operator"
                else -> prefix + operator
            }

            state.copy(
                rawExpression = newPrefix + suffix,
                cursorPosition = newPrefix.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onInfixOperator(operatorToken: String) {
        workingState.update { state ->
            val expr = if (state.errorType != null) "" else state.rawExpression
            val cursor = if (state.errorType != null) 0 else state.cursorPosition.coerceIn(0, expr.length)
            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)
            if (prefix.isEmpty()) return@update state

            val wordOps = listOf(" nPr ", " nCr ", " mod ", "ⁿ√")
            val matchedWordOp = wordOps.firstOrNull { prefix.endsWith(it) }
            val newPrefix = if (matchedWordOp != null) {
                prefix.dropLast(matchedWordOp.length) + operatorToken
            } else {
                val last = prefix.last()
                val validOperandEnd = last.isDigit() || last == ')' || last == 'π' ||
                    last == 'e' || last == '!' || last == '%' || prefix.endsWith("Ans")
                if (!validOperandEnd) return@update state
                prefix + operatorToken
            }

            state.copy(
                rawExpression = newPrefix + suffix,
                cursorPosition = newPrefix.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onParentheses() {
        workingState.update { state ->
            val shouldStartFresh = state.errorType != null ||
                (state.isResultEvaluated && state.cursorPosition >= state.rawExpression.length)
            if (shouldStartFresh) {
                return@update state.copy(
                    rawExpression = "(",
                    cursorPosition = 1,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)

            val openBefore = prefix.count { it == '(' }
            val closeBefore = prefix.count { it == ')' }
            val last = prefix.lastOrNull()
            val canClose = openBefore > closeBefore &&
                last != null &&
                (last.isDigit() || last == ')' || last == 'π' || last == 'e' || last == '%' ||
                    last == '!' || prefix.endsWith("Ans"))

            val nextToken = if (canClose) ")" else "("
            state.copy(
                rawExpression = prefix + nextToken + suffix,
                cursorPosition = cursor + 1,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onPercent() {
        insertPostfixAtCursor(token = "%", allowAfterFactorial = true)
    }

    fun onFactorial() {
        insertPostfixAtCursor(token = "!", allowAfterFactorial = false)
    }

    fun onSquare() {
        insertPostfixAtCursor(token = "^2", allowAfterFactorial = true)
    }

    fun onCube() {
        insertPostfixAtCursor(token = "^3", allowAfterFactorial = true)
    }

    fun onReciprocal() {
        workingState.update { state ->
            if (state.errorType != null) {
                return@update state.copy(
                    rawExpression = "1÷(",
                    cursorPosition = 3,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)

            // If user just evaluated a result, wrap it cleanly as 1÷(result)
            if (state.isResultEvaluated && cursor >= expr.length && expr.isNotEmpty()) {
                val wrapped = "1÷($expr)"
                return@update state.copy(
                    rawExpression = wrapped,
                    cursorPosition = wrapped.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)
            val hasPrecedingOperand = hasOperandBeforeCursor(prefix, allowAfterFactorial = true)
            val insertion = if (hasPrecedingOperand) "^(−1)" else "1÷("

            state.copy(
                rawExpression = prefix + insertion + suffix,
                cursorPosition = cursor + insertion.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onNthRoot() {
        workingState.update { state ->
            if (state.errorType != null) {
                return@update state.copy(
                    rawExpression = "root(",
                    cursorPosition = 5,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)

            val hasOperand = hasOperandBeforeCursor(prefix, allowAfterFactorial = true)
            val insertion = if (hasOperand) "ⁿ√" else "root("

            state.copy(
                rawExpression = prefix + insertion + suffix,
                cursorPosition = cursor + insertion.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onExp() {
        workingState.update { state ->
            if (state.errorType != null) {
                return@update state.copy(
                    rawExpression = "1E",
                    cursorPosition = 2,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)

            // Prevent duplicate 'E' inside the same number token
            var scan = cursor
            while (scan > 0 && (expr[scan - 1].isDigit() || expr[scan - 1] == '.' ||
                    expr[scan - 1] == 'E' || expr[scan - 1] == '−' || expr[scan - 1] == '-')) {
                if (expr[scan - 1] == 'E') return@update state
                if (expr[scan - 1] == '−' || expr[scan - 1] == '-') {
                    if (scan >= 2 && expr[scan - 2] == 'E') return@update state
                    break
                }
                scan--
            }

            val prevChar = prefix.lastOrNull()
            val insertion = if (prevChar != null && prevChar.isDigit()) "E" else "1E"

            state.copy(
                rawExpression = prefix + insertion + suffix,
                cursorPosition = cursor + insertion.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onRandom() {
        val randomInt = Random.nextInt(1_000_000)
        val valueStr = BigDecimal.valueOf(randomInt.toLong(), 6)
            .stripTrailingZeros()
            .toPlainString()
        insertTokenAtCursor(valueStr)
    }

    fun onAns() {
        insertTokenAtCursor("Ans")
    }

    fun onComma() {
        workingState.update { state ->
            if (state.errorType != null) return@update state
            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)
            val openCount = prefix.count { it == '(' }
            val closeCount = prefix.count { it == ')' }
            if (openCount <= closeCount || prefix.isEmpty()) return@update state
            if (prefix.endsWith("(") || prefix.endsWith(", ")) return@update state

            val token = ", "
            state.copy(
                rawExpression = prefix + token + suffix,
                cursorPosition = cursor + token.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onInsertConstantValue(insertValue: String) {
        insertTokenAtCursor(insertValue)
    }

    fun onToggleFraction() {
        workingState.update { state ->
            state.copy(showFraction = !state.showFraction)
        }
    }

    private fun hasOperandBeforeCursor(prefix: String, allowAfterFactorial: Boolean): Boolean {
        if (prefix.isEmpty()) return false
        if (prefix.endsWith("Ans")) return true
        val prev = prefix.last()
        return prev.isDigit() || prev == ')' || prev == 'π' || prev == 'e' ||
            (allowAfterFactorial && prev == '!')
    }

    private fun insertPostfixAtCursor(token: String, allowAfterFactorial: Boolean) {
        workingState.update { state ->
            val expr = if (state.errorType != null) "" else state.rawExpression
            val cursor = if (state.errorType != null) 0 else state.cursorPosition.coerceIn(0, expr.length)
            if (cursor == 0) return@update state
            val prefix = expr.substring(0, cursor)
            if (!hasOperandBeforeCursor(prefix, allowAfterFactorial)) return@update state

            val updated = prefix + token + expr.substring(cursor)
            state.copy(
                rawExpression = updated,
                cursorPosition = cursor + token.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onConstant(symbol: String) {
        insertTokenAtCursor(symbol)
    }

    fun onFunction(functionToken: String) {
        insertTokenAtCursor(functionToken)
    }

    private fun insertTokenAtCursor(token: String) {
        workingState.update { state ->
            val shouldStartFresh = state.errorType != null ||
                (state.isResultEvaluated && state.cursorPosition >= state.rawExpression.length)
            if (shouldStartFresh) {
                return@update state.copy(
                    rawExpression = token,
                    cursorPosition = token.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    domainErrorDetail = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val updated = expr.substring(0, cursor) + token + expr.substring(cursor)
            state.copy(
                rawExpression = updated,
                cursorPosition = cursor + token.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onBackspace() {
        workingState.update { state ->
            if (state.errorType != null) {
                return@update state.copy(
                    errorType = null,
                    domainErrorDetail = null,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1
                )
            }
            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            if (cursor == 0) return@update state

            val prefix = expr.substring(0, cursor)
            val suffix = expr.substring(cursor)

            val functionSuffixes = listOf(
                "sinh⁻¹(", "cosh⁻¹(", "tanh⁻¹(",
                "sin⁻¹(", "cos⁻¹(", "tan⁻¹(",
                "floor(", "sinh(", "cosh(", "tanh(",
                "ceil(", "root(", "logₓ(", "abs(",
                "sin(", "cos(", "tan(",
                "log(", "ln(", "10^(", "e^(",
                "^(−1)", " nPr ", " nCr ", " mod ",
                "Ans", "ⁿ√", ", "
            )
            val matchedSuffix = functionSuffixes.firstOrNull { prefix.endsWith(it) }
            val deleteCount = matchedSuffix?.length ?: 1
            val newPrefix = prefix.dropLast(deleteCount)

            state.copy(
                rawExpression = newPrefix + suffix,
                cursorPosition = newPrefix.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onClearAll() {
        workingState.update { state ->
            state.copy(
                rawExpression = "",
                cursorPosition = 0,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false,
                showFraction = false
            )
        }
    }

    fun onEquals() {
        val currentWork = workingState.value
        val currentSettings = settings.value
        val raw = currentWork.rawExpression
        if (raw.isEmpty()) return

        val lastAnsBd = currentSettings.lastAnswerValue?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val evaluation = CalculatorEngine.evaluate(
            expression = raw,
            angleUnit = currentSettings.angleUnit,
            decimalPrecision = currentSettings.decimalPrecision,
            isPreview = false,
            lastAnswer = lastAnsBd
        )

        when (evaluation) {
            is EvaluationResult.Success -> {
                val formattedExpr = ExpressionFormatter.formatExpressionForDisplay(raw)
                val shouldSaveToHistory = CalculatorEngine.shouldShowLivePreview(raw) &&
                    formattedExpr != evaluation.displayFormatted

                workingState.update { state ->
                    state.copy(
                        rawExpression = evaluation.expressionReady,
                        cursorPosition = evaluation.expressionReady.length,
                        cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                        errorType = null,
                        domainErrorDetail = null,
                        isResultEvaluated = true
                    )
                }
                _events.tryEmit(CalculatorEvent.EvaluationSuccessHaptic)

                viewModelScope.launch {
                    settingsRepository.setLastAnswerValue(
                        evaluation.value.stripTrailingZeros().toPlainString()
                    )
                    if (shouldSaveToHistory) {
                        historyRepository.saveCalculation(
                            expression = formattedExpr,
                            result = evaluation.displayFormatted,
                            maxEntries = currentSettings.historyLimit.maxEntries
                        )
                    }
                }
            }
            is EvaluationResult.Error -> {
                workingState.update { state ->
                    state.copy(
                        errorType = evaluation.type,
                        domainErrorDetail = evaluation.domainDetail,
                        isResultEvaluated = false
                    )
                }
                _events.tryEmit(CalculatorEvent.EvaluationErrorHaptic)
            }
            EvaluationResult.Empty, EvaluationResult.Incomplete -> Unit
        }
    }

    fun toggleScientificExpanded() {
        workingState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun setScientificExpanded(expanded: Boolean) {
        workingState.update { it.copy(isScientificExpanded = expanded) }
    }

    fun toggleInverseMode() {
        workingState.update { it.copy(isInverseMode = !it.isInverseMode) }
    }

    fun toggleAngleUnit() {
        val next = if (settings.value.angleUnit == AngleUnit.DEGREES) {
            AngleUnit.RADIANS
        } else {
            AngleUnit.DEGREES
        }
        setAngleUnit(next)
    }

    // --- Memory Keys (M+, M−, MR, MC) ---

    fun onMemoryAdd() {
        applyMemoryDelta(add = true)
    }

    fun onMemorySubtract() {
        applyMemoryDelta(add = false)
    }

    private fun applyMemoryDelta(add: Boolean) {
        val currentWork = workingState.value
        val currentSettings = settings.value
        val raw = currentWork.rawExpression
        if (raw.isEmpty() || currentWork.errorType != null) return

        val lastAnsBd = currentSettings.lastAnswerValue?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val evaluation = CalculatorEngine.evaluate(
            expression = raw,
            angleUnit = currentSettings.angleUnit,
            decimalPrecision = currentSettings.decimalPrecision,
            isPreview = false,
            lastAnswer = lastAnsBd
        )
        if (evaluation !is EvaluationResult.Success) {
            if (evaluation is EvaluationResult.Error) {
                workingState.update {
                    it.copy(
                        errorType = evaluation.type,
                        domainErrorDetail = evaluation.domainDetail
                    )
                }
                _events.tryEmit(CalculatorEvent.EvaluationErrorHaptic)
            }
            return
        }

        val mc = MathContext(34, RoundingMode.HALF_UP)
        val existing = currentSettings.memoryValue?.toBigDecimalOrNull() ?: BigDecimal.ZERO
        val updated = if (add) {
            existing.add(evaluation.value, mc)
        } else {
            existing.subtract(evaluation.value, mc)
        }

        viewModelScope.launch {
            settingsRepository.setMemoryValue(updated.stripTrailingZeros().toPlainString())
        }
    }

    fun onMemoryRecall() {
        val currentSettings = settings.value
        val stored = currentSettings.memoryValue?.toBigDecimalOrNull() ?: return
        val recallToken = ExpressionFormatter.formatForExpression(
            stored,
            currentSettings.decimalPrecision
        )

        workingState.update { state ->
            val shouldStartFresh = state.errorType != null ||
                (state.isResultEvaluated && state.cursorPosition >= state.rawExpression.length)
            if (shouldStartFresh) {
                return@update state.copy(
                    rawExpression = recallToken,
                    cursorPosition = recallToken.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    isResultEvaluated = false
                )
            }

            val expr = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, expr.length)
            val updated = expr.substring(0, cursor) + recallToken + expr.substring(cursor)
            state.copy(
                rawExpression = updated,
                cursorPosition = cursor + recallToken.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                isResultEvaluated = false
            )
        }
    }

    fun onMemoryClear() {
        viewModelScope.launch {
            settingsRepository.setMemoryValue(null)
        }
    }

    // --- History Actions ---

    fun onReuseHistoryExpression(expression: String) {
        val cleanExpr = ExpressionFormatter.stripThousandsCommas(expression)
        workingState.update { state ->
            state.copy(
                rawExpression = cleanExpr,
                cursorPosition = cleanExpr.length,
                cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                errorType = null,
                domainErrorDetail = null,
                isResultEvaluated = false
            )
        }
    }

    fun onReuseHistoryResult(result: String) {
        val cleanResult = ExpressionFormatter.stripThousandsCommas(result)
        workingState.update { state ->
            val current = state.rawExpression
            val cursor = state.cursorPosition.coerceIn(0, current.length)
            val prev = if (cursor > 0) current[cursor - 1] else null
            val shouldInsertAtCursor = !state.isResultEvaluated &&
                state.errorType == null &&
                prev != null &&
                (prev == '+' || prev == '−' || prev == '×' || prev == '÷' || prev == '^' || prev == '(' || prev == '√')

            if (shouldInsertAtCursor) {
                val updated = current.substring(0, cursor) + cleanResult + current.substring(cursor)
                state.copy(
                    rawExpression = updated,
                    cursorPosition = cursor + cleanResult.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    isResultEvaluated = false
                )
            } else {
                state.copy(
                    rawExpression = cleanResult,
                    cursorPosition = cleanResult.length,
                    cursorBlinkEpoch = state.cursorBlinkEpoch + 1,
                    errorType = null,
                    isResultEvaluated = false
                )
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }

    // --- GitHub Updater Actions ---

    fun checkForUpdatesOnLaunch() {
        if (launchCheckTriggered) return
        launchCheckTriggered = true

        viewModelScope.launch {
            val currentSettings = settingsRepository.settingsFlow.first()
            if (!currentSettings.autoCheckUpdates) return@launch

            if (AppConfig.UPDATE_REPO.isBlank()) {
                _updaterState.update {
                    it.copy(statusMessage = UpdaterStatusMessage.NotConfigured)
                }
                return@launch
            }

            val now = System.currentTimeMillis()
            val elapsed = now - currentSettings.lastUpdateCheckMs
            if (currentSettings.lastUpdateCheckMs > 0L &&
                elapsed < CalculatorSettings.UPDATE_CHECK_INTERVAL_MS
            ) {
                return@launch
            }

            performUpdateCheck(isManual = false)
        }
    }

    fun checkForUpdatesManually() {
        if (_updaterState.value.isChecking) return
        viewModelScope.launch {
            performUpdateCheck(isManual = true)
        }
    }

    private suspend fun performUpdateCheck(isManual: Boolean) {
        if (AppConfig.UPDATE_REPO.isBlank()) {
            _updaterState.update {
                it.copy(
                    isChecking = false,
                    statusMessage = UpdaterStatusMessage.NotConfigured
                )
            }
            if (isManual) {
                _updaterSnackbar.tryEmit(UpdaterStatusMessage.NotConfigured)
            }
            return
        }

        _updaterState.update { it.copy(isChecking = true) }

        val result = GitHubReleaseClient.checkLatestRelease(
            repo = AppConfig.UPDATE_REPO,
            installedVersionCode = BuildConfig.VERSION_CODE
        )
        val now = System.currentTimeMillis()

        when (result) {
            UpdateCheckResult.NotConfigured -> {
                _updaterState.update {
                    it.copy(isChecking = false, statusMessage = UpdaterStatusMessage.NotConfigured)
                }
                if (isManual) _updaterSnackbar.tryEmit(UpdaterStatusMessage.NotConfigured)
            }
            UpdateCheckResult.NoUpdatesAvailable -> {
                settingsRepository.recordUpdateCheck(now)
                _updaterState.update {
                    it.copy(
                        isChecking = false,
                        statusMessage = UpdaterStatusMessage.NoUpdatesAvailable,
                        availableRelease = null
                    )
                }
                if (isManual) _updaterSnackbar.tryEmit(UpdaterStatusMessage.NoUpdatesAvailable)
            }
            is UpdateCheckResult.UpToDate -> {
                settingsRepository.recordUpdateCheck(
                    timestampMs = now,
                    versionTag = result.latestTag,
                    changelog = result.changelog
                )
                _updaterState.update {
                    it.copy(
                        isChecking = false,
                        statusMessage = UpdaterStatusMessage.UpToDate,
                        availableRelease = null
                    )
                }
                if (isManual) _updaterSnackbar.tryEmit(UpdaterStatusMessage.UpToDate)
            }
            is UpdateCheckResult.UpdateAvailable -> {
                settingsRepository.recordUpdateCheck(
                    timestampMs = now,
                    versionTag = result.release.tagName,
                    changelog = result.release.releaseNotes
                )
                _updaterState.update {
                    it.copy(
                        isChecking = false,
                        statusMessage = UpdaterStatusMessage.UpdateAvailable(result.release.tagName),
                        availableRelease = result.release,
                        showUpdateDialog = true,
                        downloadState = DownloadProgressState.Idle
                    )
                }
            }
            is UpdateCheckResult.Error -> {
                val msg = UpdaterStatusMessage.Error(result.reason)
                _updaterState.update {
                    it.copy(isChecking = false, statusMessage = msg)
                }
                if (isManual) _updaterSnackbar.tryEmit(msg)
            }
        }
    }

    fun startUpdateDownloadAndInstall(context: Context) {
        val release = _updaterState.value.availableRelease ?: return

        if (!ApkInstallManager.canRequestPackageInstalls(context)) {
            _updaterState.update { it.copy(showPermissionRationale = true) }
            return
        }

        launchDownloadAndInstall(context.applicationContext, release)
    }

    fun onInstallPermissionReturned(context: Context) {
        val wasShowingRationale = _updaterState.value.showPermissionRationale
        _updaterState.update { it.copy(showPermissionRationale = false) }
        val release = _updaterState.value.availableRelease ?: return
        if (wasShowingRationale && ApkInstallManager.canRequestPackageInstalls(context)) {
            launchDownloadAndInstall(context.applicationContext, release)
        }
    }

    private fun launchDownloadAndInstall(appContext: Context, release: GitHubReleaseInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updaterState.update {
                it.copy(
                    showUpdateDialog = true,
                    downloadState = DownloadProgressState.Downloading(
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes
                    )
                )
            }

            val updatesDir: File = ApkInstallManager.getUpdatesDirectory(appContext)
            val downloadResult = GitHubReleaseClient.downloadApk(
                downloadUrl = release.apkDownloadUrl,
                targetDir = updatesDir,
                expectedSizeBytes = release.apkSizeBytes,
                onProgress = { downloaded, total ->
                    _updaterState.update {
                        it.copy(
                            downloadState = DownloadProgressState.Downloading(
                                downloadedBytes = downloaded,
                                totalBytes = total
                            )
                        )
                    }
                }
            )

            downloadResult.fold(
                onSuccess = { apkFile ->
                    _updaterState.update {
                        it.copy(downloadState = DownloadProgressState.Installing)
                    }
                    val installResult = ApkInstallManager.installApkViaPackageInstaller(
                        context = appContext,
                        apkFile = apkFile
                    )
                    if (installResult.isFailure) {
                        _updaterState.update {
                            it.copy(
                                downloadState = DownloadProgressState.Failed(
                                    UpdateErrorReason.INSTALL_FAILED
                                )
                            )
                        }
                    }
                },
                onFailure = {
                    _updaterState.update {
                        it.copy(
                            downloadState = DownloadProgressState.Failed(
                                UpdateErrorReason.DOWNLOAD_FAILED
                            )
                        )
                    }
                }
            )
        }
    }

    fun onInstallEvent(event: InstallEvent) {
        when (event) {
            is InstallEvent.PendingUserAction -> Unit // Handled by Activity to launch confirm intent
            InstallEvent.Success -> {
                _updaterState.update {
                    it.copy(
                        showUpdateDialog = false,
                        downloadState = DownloadProgressState.Idle
                    )
                }
            }
            InstallEvent.Cancelled -> {
                _updaterState.update {
                    it.copy(downloadState = DownloadProgressState.Idle)
                }
            }
            is InstallEvent.Failure -> {
                _updaterState.update {
                    it.copy(
                        downloadState = DownloadProgressState.Failed(UpdateErrorReason.INSTALL_FAILED)
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        downloadJob?.cancel()
        downloadJob = null
        _updaterState.update {
            it.copy(
                showUpdateDialog = false,
                showPermissionRationale = false,
                downloadState = DownloadProgressState.Idle
            )
        }
    }

    fun dismissPermissionRationale() {
        _updaterState.update { it.copy(showPermissionRationale = false) }
    }

    // --- Settings Actions (instant save to DataStore) ---

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setAppFont(font: AppFont) {
        viewModelScope.launch { settingsRepository.setAppFont(font) }
    }

    fun setAppAnimations(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAppAnimations(enabled) }
    }

    fun setKeyAnimations(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setKeyAnimations(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setDecimalPrecision(precision: Int) {
        viewModelScope.launch { settingsRepository.setDecimalPrecision(precision) }
    }

    fun setAngleUnit(unit: AngleUnit) {
        viewModelScope.launch { settingsRepository.setAngleUnit(unit) }
    }

    fun setHistoryLimit(limit: HistoryLimit) {
        viewModelScope.launch {
            settingsRepository.setHistoryLimit(limit)
            historyRepository.enforceLimit(limit.maxEntries)
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoCheckUpdates(enabled) }
    }

    fun setDefaultCurrency(currencyCode: String) {
        viewModelScope.launch { settingsRepository.setDefaultCurrency(currencyCode) }
    }

    fun setDefaultUnitSystem(system: UnitSystem) {
        viewModelScope.launch { settingsRepository.setDefaultUnitSystem(system) }
    }

    fun setRatesUpdateFrequency(frequency: RatesUpdateFrequency) {
        viewModelScope.launch { settingsRepository.setRatesUpdateFrequency(frequency) }
    }

    class Factory(
        private val historyRepository: HistoryRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalculatorViewModel::class.java)) {
                return CalculatorViewModel(historyRepository, settingsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
