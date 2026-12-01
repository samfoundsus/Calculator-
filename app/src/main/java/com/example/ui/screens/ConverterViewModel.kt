package com.example.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.converter.ConverterCatalog
import com.example.converter.ConverterCategory
import com.example.converter.ConverterUnit
import com.example.data.currency.CachedCurrencyRates
import com.example.data.currency.CurrencyFetchResult
import com.example.data.currency.CurrencyRateRepository
import com.example.data.settings.CalculatorSettings
import com.example.data.settings.SettingsRepository
import com.example.math.CalculatorEngine
import com.example.math.EvaluationResult
import com.example.math.ExpressionFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveConverterField {
    TOP,
    BOTTOM
}

data class ConverterUiState(
    val category: ConverterCategory = ConverterCategory.CURRENCY,
    val availableUnits: List<ConverterUnit> = ConverterCatalog.popularCurrencies,
    val topUnit: ConverterUnit = ConverterCatalog.popularCurrencies.first(),
    val bottomUnit: ConverterUnit = ConverterCatalog.popularCurrencies[1],
    val activeField: ActiveConverterField = ActiveConverterField.TOP,
    val topDisplayText: String = "1",
    val bottomDisplayText: String = "",
    val evaluatedInputHint: String? = null,
    val isCurrencyLoading: Boolean = false,
    val currencyOfflineError: Boolean = false,
    val hasCachedCurrencyRates: Boolean = false,
    val currencyUpdatedAtMillis: Long? = null,
    val settings: CalculatorSettings = CalculatorSettings()
)

private data class ConverterWorkingState(
    val category: ConverterCategory? = null,
    val activeField: ActiveConverterField = ActiveConverterField.TOP,
    val rawInput: String = "1",
    val isRefreshingRates: Boolean = false,
    val lastRefreshOfflineError: Boolean = false
)

class ConverterViewModel(
    private val currencyRepository: CurrencyRateRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val workingState = MutableStateFlow(ConverterWorkingState())

    val uiState: StateFlow<ConverterUiState> = combine(
        workingState,
        settingsRepository.settingsFlow,
        currencyRepository.cachedRates
    ) { work, settings, cachedRates ->
        val category = work.category ?: ConverterCategory.fromKey(settings.lastConverterCategory)
        val units = ConverterCatalog.unitsForCategory(
            category = category,
            availableCurrencyCodes = if (category == ConverterCategory.CURRENCY) {
                cachedRates.ratesFromUsd.keys
            } else {
                emptySet()
            }
        )

        val defaultPair = ConverterCatalog.defaultPairForCategory(
            category = category,
            defaultCurrency = settings.defaultCurrency,
            unitSystem = settings.defaultUnitSystem
        )
        val remembered = settings.rememberedUnitPairs[category.key] ?: defaultPair

        val topUnit = units.firstOrNull { it.id == remembered.first } ?: units.first()
        val bottomUnit = units.firstOrNull { it.id == remembered.second }
            ?: units.firstOrNull { it.id != topUnit.id }
            ?: units.first()

        val formattedInput = ExpressionFormatter.formatExpressionForDisplay(work.rawInput)

        // Evaluate inline math inside the active field (e.g. "5×12" -> 60)
        val eval = if (work.rawInput.isNotEmpty()) {
            CalculatorEngine.evaluate(
                expression = work.rawInput,
                angleUnit = settings.angleUnit,
                decimalPrecision = settings.decimalPrecision,
                isPreview = true
            )
        } else {
            EvaluationResult.Empty
        }

        val inputValue = (eval as? EvaluationResult.Success)?.value
        val evaluatedHint = if (
            eval is EvaluationResult.Success &&
            CalculatorEngine.shouldShowLivePreview(work.rawInput)
        ) {
            eval.displayFormatted
        } else {
            null
        }

        val sourceUnit = if (work.activeField == ActiveConverterField.TOP) topUnit else bottomUnit
        val targetUnit = if (work.activeField == ActiveConverterField.TOP) bottomUnit else topUnit

        val convertedFormatted = if (inputValue != null) {
            val converted = ConverterCatalog.convert(
                value = inputValue,
                category = category,
                fromUnitId = sourceUnit.id,
                toUnitId = targetUnit.id,
                currencyRatesFromUsd = cachedRates.ratesFromUsd
            )
            if (converted != null) {
                val precision = if (category == ConverterCategory.CURRENCY) {
                    settings.decimalPrecision.coerceAtMost(4)
                } else {
                    settings.decimalPrecision.coerceAtMost(8)
                }
                ExpressionFormatter.formatForDisplay(converted, precision)
            } else {
                "—"
            }
        } else {
            ""
        }

        val topText = if (work.activeField == ActiveConverterField.TOP) formattedInput else convertedFormatted
        val bottomText = if (work.activeField == ActiveConverterField.BOTTOM) formattedInput else convertedFormatted

        ConverterUiState(
            category = category,
            availableUnits = units,
            topUnit = topUnit,
            bottomUnit = bottomUnit,
            activeField = work.activeField,
            topDisplayText = topText,
            bottomDisplayText = bottomText,
            evaluatedInputHint = evaluatedHint,
            isCurrencyLoading = work.isRefreshingRates,
            currencyOfflineError = work.lastRefreshOfflineError,
            hasCachedCurrencyRates = cachedRates.isAvailable,
            currencyUpdatedAtMillis = cachedRates.updatedAtMillis,
            settings = settings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ConverterUiState()
    )

    fun onScreenOpened() {
        viewModelScope.launch {
            val settings = settingsRepository.settingsFlow.first()
            val cat = workingState.value.category ?: ConverterCategory.fromKey(settings.lastConverterCategory)
            if (cat == ConverterCategory.CURRENCY) {
                maybeAutoRefreshRates(settings)
            }
        }
    }

    fun selectCategory(category: ConverterCategory) {
        workingState.update {
            it.copy(
                category = category,
                activeField = ActiveConverterField.TOP,
                rawInput = "1",
                lastRefreshOfflineError = false
            )
        }
        viewModelScope.launch {
            settingsRepository.setLastConverterCategory(category.key)
            if (category == ConverterCategory.CURRENCY) {
                val settings = settingsRepository.settingsFlow.first()
                maybeAutoRefreshRates(settings)
            }
        }
    }

    fun selectActiveField(field: ActiveConverterField) {
        val current = uiState.value
        if (current.activeField == field) return
        val newRaw = when (field) {
            ActiveConverterField.TOP -> current.topDisplayText.replace(",", "").takeIf { it != "—" } ?: ""
            ActiveConverterField.BOTTOM -> current.bottomDisplayText.replace(",", "").takeIf { it != "—" } ?: ""
        }
        workingState.update {
            it.copy(
                activeField = field,
                rawInput = newRaw.ifEmpty { "0" }
            )
        }
    }

    fun selectUnit(forField: ActiveConverterField, unit: ConverterUnit) {
        val current = uiState.value
        val newTopId = if (forField == ActiveConverterField.TOP) unit.id else current.topUnit.id
        val newBottomId = if (forField == ActiveConverterField.BOTTOM) unit.id else current.bottomUnit.id

        viewModelScope.launch {
            settingsRepository.setRememberedUnitPair(
                categoryKey = current.category.key,
                fromId = newTopId,
                toId = newBottomId
            )
        }
    }

    fun swapUnits() {
        val current = uiState.value
        viewModelScope.launch {
            settingsRepository.setRememberedUnitPair(
                categoryKey = current.category.key,
                fromId = current.bottomUnit.id,
                toId = current.topUnit.id
            )
        }
    }

    fun refreshCurrencyRatesManually() {
        if (workingState.value.isRefreshingRates) return
        viewModelScope.launch {
            fetchRatesInternal()
        }
    }

    private suspend fun maybeAutoRefreshRates(settings: CalculatorSettings) {
        if (workingState.value.isRefreshingRates) return
        if (currencyRepository.shouldAutoRefresh(settings.ratesUpdateFrequency)) {
            fetchRatesInternal()
        }
    }

    private suspend fun fetchRatesInternal() {
        workingState.update { it.copy(isRefreshingRates = true, lastRefreshOfflineError = false) }
        val result = currencyRepository.refreshRates()
        workingState.update {
            it.copy(
                isRefreshingRates = false,
                lastRefreshOfflineError = result !is CurrencyFetchResult.Success
            )
        }
    }

    // --- Keypad & Inline Math Input ---

    fun onDigit(digit: String) {
        workingState.update { state ->
            val current = state.rawInput
            val updated = if (current == "0") digit else current + digit
            state.copy(rawInput = updated)
        }
    }

    fun onDecimalPoint() {
        workingState.update { state ->
            val current = state.rawInput
            val lastToken = current.takeLastWhile { it.isDigit() || it == '.' }
            if (lastToken.contains('.')) return@update state
            val needsZero = current.isEmpty() || !current.last().isDigit()
            state.copy(rawInput = if (needsZero) "${current}0." else "$current.")
        }
    }

    fun onOperator(operator: String) {
        workingState.update { state ->
            val current = state.rawInput
            if (current.isEmpty()) {
                return@update if (operator == "−") state.copy(rawInput = "−") else state
            }
            val last = current.last()
            val isBinaryOp = last == '+' || last == '−' || last == '×' || last == '÷'
            val updated = when {
                operator == "−" && (last == '×' || last == '÷' || last == '(') -> "$current−"
                current == "−" && operator != "−" -> current
                isBinaryOp -> {
                    val trimmed = current.dropLastWhile { it == '+' || it == '−' || it == '×' || it == '÷' }
                    if (trimmed.isEmpty()) if (operator == "−") "−" else "" else trimmed + operator
                }
                last == '.' -> "${current.dropLast(1)}$operator"
                else -> current + operator
            }
            state.copy(rawInput = updated)
        }
    }

    fun onParentheses() {
        workingState.update { state ->
            val current = state.rawInput
            val open = current.count { it == '(' }
            val close = current.count { it == ')' }
            val last = current.lastOrNull()
            val canClose = open > close && last != null && (last.isDigit() || last == ')')
            val token = if (canClose) ")" else "("
            val updated = if (current == "0" && token == "(") "(" else current + token
            state.copy(rawInput = updated)
        }
    }

    fun onToggleSign() {
        workingState.update { state ->
            val current = state.rawInput
            if (current.isEmpty() || current == "0") return@update state
            val updated = if (current.startsWith("−")) {
                current.drop(1)
            } else {
                "−$current"
            }
            state.copy(rawInput = updated)
        }
    }

    fun onBackspace() {
        workingState.update { state ->
            val current = state.rawInput
            if (current.isEmpty()) state else state.copy(rawInput = current.dropLast(1))
        }
    }

    fun onClear() {
        workingState.update { it.copy(rawInput = "") }
    }

    class Factory(
        private val currencyRepository: CurrencyRateRepository,
        private val settingsRepository: SettingsRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ConverterViewModel::class.java)) {
                return ConverterViewModel(currencyRepository, settingsRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
