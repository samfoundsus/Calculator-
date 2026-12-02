package com.example.widget

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.example.data.settings.AngleUnit
import com.example.math.CalculatorEngine
import com.example.math.EvaluationResult
import com.example.math.ExpressionFormatter
import com.example.math.MathErrorType
import kotlinx.coroutines.CancellationException

private const val WIDGET_ACTION_TAG = "CalculatorWidgetAction"

object WidgetStateKeys {
    val EXPRESSION = stringPreferencesKey("widget_expression")
    val PREVIEW = stringPreferencesKey("widget_preview")
    val ERROR = stringPreferencesKey("widget_error")
    val JUST_EVALUATED = booleanPreferencesKey("widget_just_evaluated")

    val ACTION_TYPE = ActionParameters.Key<String>("action_type")
    val ACTION_VALUE = ActionParameters.Key<String>("action_value")

    const val TYPE_DIGIT = "digit"
    const val TYPE_OPERATOR = "operator"
    const val TYPE_FUNCTION = "function"
    const val TYPE_DECIMAL = "decimal"
    const val TYPE_PARENS = "parens"
    const val TYPE_PERCENT = "percent"
    const val TYPE_BACKSPACE = "backspace"
    const val TYPE_CLEAR = "clear"
    const val TYPE_EQUALS = "equals"
}

class CalculatorWidgetActionCallback : ActionCallback {

    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        try {
            handleAction(context, glanceId, parameters)
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Log.e(WIDGET_ACTION_TAG, "Widget action failed for $glanceId", t)
        }
    }

    private suspend fun handleAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val actionType = parameters[WidgetStateKeys.ACTION_TYPE] ?: return
        val actionValue = parameters[WidgetStateKeys.ACTION_VALUE].orEmpty()

        updateAppWidgetState(
            context = context,
            definition = PreferencesGlanceStateDefinition,
            glanceId = glanceId
        ) { prefs ->
            prefs.toMutablePreferences().apply {
                val currentExpr = this[WidgetStateKeys.EXPRESSION].orEmpty()
                val justEvaluated = this[WidgetStateKeys.JUST_EVALUATED] ?: false

                var nextExpr = currentExpr
                var nextEvaluated = false
                var nextError = ""

                when (actionType) {
                    WidgetStateKeys.TYPE_CLEAR -> {
                        nextExpr = ""
                    }
                    WidgetStateKeys.TYPE_BACKSPACE -> {
                        nextExpr = if (currentExpr.endsWith("√(")) {
                            currentExpr.dropLast(2)
                        } else if (currentExpr.isNotEmpty()) {
                            currentExpr.dropLast(1)
                        } else {
                            ""
                        }
                    }
                    WidgetStateKeys.TYPE_DIGIT -> {
                        nextExpr = if (justEvaluated) actionValue else currentExpr + actionValue
                    }
                    WidgetStateKeys.TYPE_DECIMAL -> {
                        val base = if (justEvaluated) "" else currentExpr
                        val lastToken = base.takeLastWhile { it.isDigit() || it == '.' }
                        if (!lastToken.contains('.')) {
                            nextExpr = if (lastToken.isEmpty()) "${base}0." else "$base."
                        } else {
                            nextExpr = base
                        }
                    }
                    WidgetStateKeys.TYPE_OPERATOR -> {
                        val base = currentExpr
                        if (base.isEmpty()) {
                            if (actionValue == "−") nextExpr = "−"
                        } else {
                            val last = base.last()
                            nextExpr = if (last in charArrayOf('+', '−', '×', '÷', '^')) {
                                base.dropLast(1) + actionValue
                            } else {
                                base + actionValue
                            }
                        }
                    }
                    WidgetStateKeys.TYPE_FUNCTION -> {
                        nextExpr = if (justEvaluated && actionValue != "^") {
                            actionValue
                        } else {
                            currentExpr + actionValue
                        }
                    }
                    WidgetStateKeys.TYPE_PARENS -> {
                        val base = if (justEvaluated) "" else currentExpr
                        val open = base.count { it == '(' }
                        val close = base.count { it == ')' }
                        val last = base.lastOrNull()
                        val ch = if (open > close && last != null &&
                            (last.isDigit() || last == ')' || last == '%' || last == 'π')
                        ) {
                            ")"
                        } else {
                            "("
                        }
                        nextExpr = base + ch
                    }
                    WidgetStateKeys.TYPE_PERCENT -> {
                        if (currentExpr.isNotEmpty()) {
                            val last = currentExpr.last()
                            if (last.isDigit() || last == ')' || last == 'π') {
                                nextExpr = "$currentExpr%"
                            }
                        }
                    }
                    WidgetStateKeys.TYPE_EQUALS -> {
                        when (val eval = CalculatorEngine.evaluate(currentExpr, AngleUnit.DEGREES, isPreview = false)) {
                            is EvaluationResult.Success -> {
                                nextExpr = ExpressionFormatter.formatForExpression(eval.value, 10)
                                nextEvaluated = true
                            }
                            is EvaluationResult.Error -> {
                                nextError = errorMessage(eval.type)
                            }
                            EvaluationResult.Incomplete, EvaluationResult.Empty -> Unit
                        }
                    }
                }

                this[WidgetStateKeys.EXPRESSION] = nextExpr
                this[WidgetStateKeys.JUST_EVALUATED] = nextEvaluated
                this[WidgetStateKeys.ERROR] = nextError

                if (nextError.isNotEmpty() || nextExpr.isEmpty() || nextEvaluated) {
                    this[WidgetStateKeys.PREVIEW] = ""
                } else {
                    val preview = CalculatorEngine.evaluate(nextExpr, AngleUnit.DEGREES, isPreview = true)
                    this[WidgetStateKeys.PREVIEW] = when (preview) {
                        is EvaluationResult.Success -> {
                            val formatted = ExpressionFormatter.formatForDisplay(preview.value, 10)
                            if (formatted == ExpressionFormatter.formatExpressionForDisplay(nextExpr)) "" else formatted
                        }
                        else -> ""
                    }
                }
            }
        }

        CalculatorWidget().update(context, glanceId)
    }

    private fun errorMessage(type: MathErrorType): String = when (type) {
        MathErrorType.DIVIDE_BY_ZERO -> "Can't divide by 0"
        MathErrorType.DOMAIN_ERROR -> "Domain error"
        MathErrorType.OVERFLOW -> "Overflow"
        MathErrorType.SYNTAX_ERROR -> "Format error"
    }
}

internal fun Preferences.widgetExpressionDisplay(): String {
    val raw = this[WidgetStateKeys.EXPRESSION].orEmpty()
    return if (raw.isEmpty()) "0" else ExpressionFormatter.formatExpressionForDisplay(raw)
}
