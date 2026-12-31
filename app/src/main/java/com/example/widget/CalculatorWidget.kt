package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.LocalState
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.DynamicThemeColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.ui.theme.FallbackDarkColorScheme
import com.example.ui.theme.FallbackLightColorScheme
import kotlinx.coroutines.CancellationException

private const val WIDGET_TAG = "CalculatorWidget"

private object CalculatorWidgetFallbackColors {
    val colors = ColorProviders(
        light = FallbackLightColorScheme,
        dark = FallbackDarkColorScheme
    )
}

private sealed interface WidgetRenderState {
    data class Ready(
        val expressionDisplay: String,
        val preview: String,
        val error: String,
        val openAppDesc: String,
        val isExpanded: Boolean
    ) : WidgetRenderState

    data class Failed(
        val errorClassName: String
    ) : WidgetRenderState
}

class CalculatorWidget : GlanceAppWidget(
    errorUiLayout = R.layout.widget_calculator_error
) {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        // Matches minResizeWidth/minResizeHeight (160x160dp) and standard 3x3 cell layouts
        internal val COMPACT_SIZE = DpSize(160.dp, 160.dp)
        // Activates the 5-column scientific keypad on 4x3 and larger widget sizes
        internal val EXPANDED_SIZE = DpSize(260.dp, 200.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        try {
            provideContent {
                // Android 12+: use Material You dynamic wallpaper color providers.
                // Android 8–11: use the app's Material 3 light/dark fallback color scheme.
                val themeColors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    DynamicThemeColorProviders
                } else {
                    CalculatorWidgetFallbackColors.colors
                }
                GlanceTheme(colors = themeColors) {
                    CalculatorWidgetRoot()
                }
            }
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            Log.e(WIDGET_TAG, "provideGlance failed for $id", t)
            showErrorRemoteViews(context, id, t)
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable
    ) {
        Log.e(WIDGET_TAG, "Widget composition error for appWidgetId=$appWidgetId", throwable)
        pushErrorRemoteViews(context, appWidgetId, throwable)
    }

    private fun showErrorRemoteViews(context: Context, glanceId: GlanceId, throwable: Throwable) {
        try {
            val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
            pushErrorRemoteViews(context, appWidgetId, throwable)
        } catch (e: Throwable) {
            Log.e(WIDGET_TAG, "Failed to update widget with error fallback", e)
        }
    }

    private fun pushErrorRemoteViews(context: Context, appWidgetId: Int, throwable: Throwable) {
        try {
            val errorName = throwable::class.java.simpleName.ifBlank { throwable::class.java.name }
            val views = RemoteViews(context.packageName, R.layout.widget_calculator_error).apply {
                setTextViewText(R.id.widget_error_title, context.getString(R.string.widget_error_title))
                setTextViewText(R.id.widget_error_detail, errorName)
            }
            AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
        } catch (e: Throwable) {
            Log.e(WIDGET_TAG, "Failed to push RemoteViews error layout for appWidgetId=$appWidgetId", e)
        }
    }
}

private fun buildRenderState(
    context: Context,
    size: DpSize,
    rawState: Any?
): WidgetRenderState {
    return try {
        val prefs = rawState as? Preferences
        val expressionDisplay = prefs?.widgetExpressionDisplay() ?: "0"
        val preview = prefs?.get(WidgetStateKeys.PREVIEW).orEmpty()
        val error = prefs?.get(WidgetStateKeys.ERROR).orEmpty()
        val isExpanded = size.width >= CalculatorWidget.EXPANDED_SIZE.width
        val openAppDesc = context.getString(R.string.cd_widget_open_app, expressionDisplay)
        WidgetRenderState.Ready(
            expressionDisplay = expressionDisplay,
            preview = preview,
            error = error,
            openAppDesc = openAppDesc,
            isExpanded = isExpanded
        )
    } catch (t: Throwable) {
        Log.e(WIDGET_TAG, "Failed to prepare widget state", t)
        val errorName = t::class.java.simpleName.ifBlank { t::class.java.name }
        WidgetRenderState.Failed(errorClassName = errorName)
    }
}

@Composable
private fun CalculatorWidgetRoot() {
    val context = LocalContext.current
    val size = LocalSize.current
    val rawState = LocalState.current

    when (val renderState = buildRenderState(context, size, rawState)) {
        is WidgetRenderState.Ready -> CalculatorWidgetContent(context, renderState)
        is WidgetRenderState.Failed -> WidgetErrorContent(context, renderState.errorClassName)
    }
}

@Composable
private fun WidgetErrorContent(context: Context, errorClassName: String) {
    val outerModifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .applyWidgetCornerRadius(24.dp, useSystemRadiusOnS = true)
        .clickable(actionStartActivity<MainActivity>())
        .padding(16.dp)

    Column(
        modifier = outerModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = context.getString(R.string.widget_error_title),
            style = TextStyle(
                color = GlanceTheme.colors.error,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = errorClassName,
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            ),
            maxLines = 3
        )
    }
}

@Composable
private fun CalculatorWidgetContent(
    context: Context,
    state: WidgetRenderState.Ready
) {
    val isExpanded = state.isExpanded
    val expressionDisplay = state.expressionDisplay
    val error = state.error
    val preview = state.preview

    val outerModifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .applyWidgetCornerRadius(24.dp, useSystemRadiusOnS = true)
        .padding(10.dp)

    Column(modifier = outerModifier) {
        // Display surface — tapping opens the full Calculator app
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surface)
                .applyWidgetCornerRadius(18.dp, useSystemRadiusOnS = false)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = state.openAppDesc }
                .padding(horizontal = 12.dp, vertical = if (isExpanded) 10.dp else 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = expressionDisplay,
                style = TextStyle(
                    color = if (error.isNotEmpty()) {
                        GlanceTheme.colors.error
                    } else {
                        GlanceTheme.colors.onSurface
                    },
                    fontSize = if (expressionDisplay.length > 12) 17.sp else if (isExpanded) 24.sp else 21.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End
                ),
                maxLines = 1
            )
            val subText = error.ifEmpty { preview }
            if (subText.isNotEmpty() || isExpanded) {
                Text(
                    text = subText.ifEmpty { " " },
                    style = TextStyle(
                        color = if (error.isNotEmpty()) {
                            GlanceTheme.colors.error
                        } else {
                            GlanceTheme.colors.onSurfaceVariant
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Keypad grid matching app color roles:
        // AC -> primaryContainer, Operators -> secondaryContainer, '=' -> tertiaryContainer, Digits -> surfaceVariant
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        ) {
            if (isExpanded) {
                ExpandedWidgetKeypad(context)
            } else {
                CompactWidgetKeypad(context)
            }
        }
    }
}

private fun GlanceModifier.applyWidgetCornerRadius(
    fallbackRadius: androidx.compose.ui.unit.Dp,
    useSystemRadiusOnS: Boolean
): GlanceModifier {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (useSystemRadiusOnS) {
            this.cornerRadius(android.R.dimen.system_app_widget_background_radius)
        } else {
            this.cornerRadius(fallbackRadius)
        }
    } else {
        this.cornerRadius(fallbackRadius)
    }
}

@Composable
private fun ColumnScope.CompactWidgetKeypad(context: Context) {
    val digitBg = GlanceTheme.colors.surfaceVariant
    val digitFg = GlanceTheme.colors.onSurfaceVariant
    val opBg = GlanceTheme.colors.secondaryContainer
    val opFg = GlanceTheme.colors.onSecondaryContainer
    val acBg = GlanceTheme.colors.primaryContainer
    val acFg = GlanceTheme.colors.onPrimaryContainer
    val eqBg = GlanceTheme.colors.tertiaryContainer
    val eqFg = GlanceTheme.colors.onTertiaryContainer

    // Row 1: AC, ( ), %, ÷
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("AC", context.getString(R.string.cd_key_ac), acBg, acFg, WidgetStateKeys.TYPE_CLEAR, "", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("( )", context.getString(R.string.cd_key_parens), opBg, opFg, WidgetStateKeys.TYPE_PARENS, "", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("%", context.getString(R.string.cd_key_percent), opBg, opFg, WidgetStateKeys.TYPE_PERCENT, "", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("÷", context.getString(R.string.cd_key_divide), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "÷", false)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 2: 7, 8, 9, ×
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("7", context.getString(R.string.cd_key_digit, "7"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "7", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("8", context.getString(R.string.cd_key_digit, "8"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "8", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("9", context.getString(R.string.cd_key_digit, "9"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "9", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("×", context.getString(R.string.cd_key_multiply), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "×", false)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 3: 4, 5, 6, −
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("4", context.getString(R.string.cd_key_digit, "4"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "4", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("5", context.getString(R.string.cd_key_digit, "5"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "5", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("6", context.getString(R.string.cd_key_digit, "6"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "6", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("−", context.getString(R.string.cd_key_subtract), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "−", false)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 4: 1, 2, 3, +
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("1", context.getString(R.string.cd_key_digit, "1"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "1", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("2", context.getString(R.string.cd_key_digit, "2"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "2", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("3", context.getString(R.string.cd_key_digit, "3"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "3", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("+", context.getString(R.string.cd_key_add), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "+", false)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 5: 0, ., ⌫, =
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("0", context.getString(R.string.cd_key_digit, "0"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "0", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey(".", context.getString(R.string.cd_key_decimal), digitBg, digitFg, WidgetStateKeys.TYPE_DECIMAL, ".", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("⌫", context.getString(R.string.cd_key_backspace), digitBg, digitFg, WidgetStateKeys.TYPE_BACKSPACE, "", false)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("=", context.getString(R.string.cd_key_equals), eqBg, eqFg, WidgetStateKeys.TYPE_EQUALS, "", false)
    }
}

@Composable
private fun ColumnScope.ExpandedWidgetKeypad(context: Context) {
    val digitBg = GlanceTheme.colors.surfaceVariant
    val digitFg = GlanceTheme.colors.onSurfaceVariant
    val sciBg = GlanceTheme.colors.surface
    val sciFg = GlanceTheme.colors.primary
    val opBg = GlanceTheme.colors.secondaryContainer
    val opFg = GlanceTheme.colors.onSecondaryContainer
    val acBg = GlanceTheme.colors.primaryContainer
    val acFg = GlanceTheme.colors.onPrimaryContainer
    val eqBg = GlanceTheme.colors.tertiaryContainer
    val eqFg = GlanceTheme.colors.onTertiaryContainer

    // Row 1: π, AC, ( ), %, ÷
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("π", context.getString(R.string.cd_key_pi), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "π", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("AC", context.getString(R.string.cd_key_ac), acBg, acFg, WidgetStateKeys.TYPE_CLEAR, "", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("( )", context.getString(R.string.cd_key_parens), opBg, opFg, WidgetStateKeys.TYPE_PARENS, "", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("%", context.getString(R.string.cd_key_percent), opBg, opFg, WidgetStateKeys.TYPE_PERCENT, "", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("÷", context.getString(R.string.cd_key_divide), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "÷", true)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 2: √, 7, 8, 9, ×
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("√", context.getString(R.string.cd_key_sqrt), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "√(", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("7", context.getString(R.string.cd_key_digit, "7"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "7", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("8", context.getString(R.string.cd_key_digit, "8"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "8", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("9", context.getString(R.string.cd_key_digit, "9"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "9", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("×", context.getString(R.string.cd_key_multiply), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "×", true)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 3: ^, 4, 5, 6, −
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("^", context.getString(R.string.cd_key_power), sciBg, sciFg, WidgetStateKeys.TYPE_OPERATOR, "^", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("4", context.getString(R.string.cd_key_digit, "4"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "4", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("5", context.getString(R.string.cd_key_digit, "5"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "5", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("6", context.getString(R.string.cd_key_digit, "6"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "6", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("−", context.getString(R.string.cd_key_subtract), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "−", true)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 4: !, 1, 2, 3, +
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("!", context.getString(R.string.cd_key_factorial), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "!", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("1", context.getString(R.string.cd_key_digit, "1"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "1", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("2", context.getString(R.string.cd_key_digit, "2"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "2", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("3", context.getString(R.string.cd_key_digit, "3"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "3", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("+", context.getString(R.string.cd_key_add), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "+", true)
    }
    Spacer(GlanceModifier.height(5.dp))

    // Row 5: e, 0, ., ⌫, =
    WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
        WidgetKey("e", context.getString(R.string.cd_key_e), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "e", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("0", context.getString(R.string.cd_key_digit, "0"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "0", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey(".", context.getString(R.string.cd_key_decimal), digitBg, digitFg, WidgetStateKeys.TYPE_DECIMAL, ".", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("⌫", context.getString(R.string.cd_key_backspace), digitBg, digitFg, WidgetStateKeys.TYPE_BACKSPACE, "", true)
        Spacer(GlanceModifier.width(5.dp))
        WidgetKey("=", context.getString(R.string.cd_key_equals), eqBg, eqFg, WidgetStateKeys.TYPE_EQUALS, "", true)
    }
}

@Composable
private fun WidgetKeyRow(
    modifier: GlanceModifier = GlanceModifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun RowScope.WidgetKey(
    label: String,
    talkBack: String,
    backgroundColor: ColorProvider,
    contentColor: ColorProvider,
    actionType: String,
    actionValue: String,
    isExpanded: Boolean
) {
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .background(backgroundColor)
            .applyWidgetCornerRadius(22.dp, useSystemRadiusOnS = false)
            .clickable(
                actionRunCallback<CalculatorWidgetActionCallback>(
                    actionParametersOf(
                        WidgetStateKeys.ACTION_TYPE to actionType,
                        WidgetStateKeys.ACTION_VALUE to actionValue
                    )
                )
            )
            .semantics { contentDescription = talkBack },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = contentColor,
                fontSize = when {
                    label.length > 2 -> 13.sp
                    isExpanded -> 16.sp
                    else -> 17.sp
                },
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}
