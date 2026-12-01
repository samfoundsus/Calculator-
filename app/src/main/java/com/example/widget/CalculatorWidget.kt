package com.example.widget

import android.content.Context
import android.os.Build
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
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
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

private object CalculatorWidgetFallbackColors {
    val colors = ColorProviders(
        light = FallbackLightColorScheme,
        dark = FallbackDarkColorScheme
    )
}

class CalculatorWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        private val COMPACT_SIZE = DpSize(180.dp, 200.dp)
        private val EXPANDED_SIZE = DpSize(280.dp, 260.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            // Android 12+: use built-in dynamic GlanceTheme.colors backed by system wallpaper resources
            // (zero hardcoded colors; updates automatically when wallpaper or light/dark theme changes).
            // Android 8–11: use the app's Material 3 fallback light/dark color scheme.
            GlanceTheme(
                colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    GlanceTheme.colors
                } else {
                    CalculatorWidgetFallbackColors.colors
                }
            ) {
                CalculatorWidgetContent()
            }
        }
    }
}

@Composable
private fun CalculatorWidgetContent() {
    val context = LocalContext.current
    val size = LocalSize.current
    val prefs = currentState<Preferences>()

    val expressionDisplay = prefs.widgetExpressionDisplay()
    val preview = prefs[WidgetStateKeys.PREVIEW].orEmpty()
    val error = prefs[WidgetStateKeys.ERROR].orEmpty()
    val isExpanded = size.width >= 260.dp

    val outerModifier = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .background(GlanceTheme.colors.widgetBackground)
        .let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                it.cornerRadius(android.R.dimen.system_app_widget_background_radius)
            } else {
                it.cornerRadius(24.dp)
            }
        }
        .padding(10.dp)

    Column(modifier = outerModifier) {
        // Display surface — tapping opens the full Calculator app
        val openAppDesc = context.getString(R.string.cd_widget_open_app, expressionDisplay)
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surface)
                .cornerRadius(18.dp)
                .clickable(actionStartActivity<MainActivity>())
                .semantics { contentDescription = openAppDesc }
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
                    fontSize = if (expressionDisplay.length > 12) 18.sp else if (isExpanded) 24.sp else 22.sp,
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

@Composable
private fun CompactWidgetKeypad(context: Context) {
    val digitBg = GlanceTheme.colors.surfaceVariant
    val digitFg = GlanceTheme.colors.onSurfaceVariant
    val opBg = GlanceTheme.colors.secondaryContainer
    val opFg = GlanceTheme.colors.onSecondaryContainer
    val acBg = GlanceTheme.colors.primaryContainer
    val acFg = GlanceTheme.colors.onPrimaryContainer
    val eqBg = GlanceTheme.colors.tertiaryContainer
    val eqFg = GlanceTheme.colors.onTertiaryContainer

    Column(modifier = GlanceModifier.fillMaxSize()) {
        // Row 1: AC, ( ), %, ÷
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("AC", context.getString(R.string.cd_key_ac), acBg, acFg, WidgetStateKeys.TYPE_CLEAR, "")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("( )", context.getString(R.string.cd_key_parens), opBg, opFg, WidgetStateKeys.TYPE_PARENS, "")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("%", context.getString(R.string.cd_key_percent), opBg, opFg, WidgetStateKeys.TYPE_PERCENT, "")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("÷", context.getString(R.string.cd_key_divide), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "÷")
        }
        Spacer(GlanceModifier.height(5.dp))

        // Row 2: 7, 8, 9, ×
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("7", context.getString(R.string.cd_key_digit, "7"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "7")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("8", context.getString(R.string.cd_key_digit, "8"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "8")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("9", context.getString(R.string.cd_key_digit, "9"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "9")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("×", context.getString(R.string.cd_key_multiply), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "×")
        }
        Spacer(GlanceModifier.height(5.dp))

        // Row 3: 4, 5, 6, −
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("4", context.getString(R.string.cd_key_digit, "4"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "4")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("5", context.getString(R.string.cd_key_digit, "5"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "5")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("6", context.getString(R.string.cd_key_digit, "6"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "6")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("−", context.getString(R.string.cd_key_subtract), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "−")
        }
        Spacer(GlanceModifier.height(5.dp))

        // Row 4: 1, 2, 3, +
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("1", context.getString(R.string.cd_key_digit, "1"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "1")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("2", context.getString(R.string.cd_key_digit, "2"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "2")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("3", context.getString(R.string.cd_key_digit, "3"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "3")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("+", context.getString(R.string.cd_key_add), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "+")
        }
        Spacer(GlanceModifier.height(5.dp))

        // Row 5: 0, ., ⌫, =
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("0", context.getString(R.string.cd_key_digit, "0"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "0")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey(".", context.getString(R.string.cd_key_decimal), digitBg, digitFg, WidgetStateKeys.TYPE_DECIMAL, ".")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("⌫", context.getString(R.string.cd_key_backspace), digitBg, digitFg, WidgetStateKeys.TYPE_BACKSPACE, "")
            Spacer(GlanceModifier.width(5.dp))
            WidgetKey("=", context.getString(R.string.cd_key_equals), eqBg, eqFg, WidgetStateKeys.TYPE_EQUALS, "")
        }
    }
}

@Composable
private fun ExpandedWidgetKeypad(context: Context) {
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

    Column(modifier = GlanceModifier.fillMaxSize()) {
        // Row 1: π, AC, ( ), %, ÷
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("π", context.getString(R.string.cd_key_pi), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "π")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("AC", context.getString(R.string.cd_key_ac), acBg, acFg, WidgetStateKeys.TYPE_CLEAR, "")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("( )", context.getString(R.string.cd_key_parens), opBg, opFg, WidgetStateKeys.TYPE_PARENS, "")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("%", context.getString(R.string.cd_key_percent), opBg, opFg, WidgetStateKeys.TYPE_PERCENT, "")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("÷", context.getString(R.string.cd_key_divide), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "÷")
        }
        Spacer(GlanceModifier.height(6.dp))

        // Row 2: √, 7, 8, 9, ×
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("√", context.getString(R.string.cd_key_sqrt), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "√(")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("7", context.getString(R.string.cd_key_digit, "7"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "7")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("8", context.getString(R.string.cd_key_digit, "8"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "8")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("9", context.getString(R.string.cd_key_digit, "9"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "9")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("×", context.getString(R.string.cd_key_multiply), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "×")
        }
        Spacer(GlanceModifier.height(6.dp))

        // Row 3: ^, 4, 5, 6, −
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("^", context.getString(R.string.cd_key_power), sciBg, sciFg, WidgetStateKeys.TYPE_OPERATOR, "^")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("4", context.getString(R.string.cd_key_digit, "4"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "4")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("5", context.getString(R.string.cd_key_digit, "5"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "5")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("6", context.getString(R.string.cd_key_digit, "6"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "6")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("−", context.getString(R.string.cd_key_subtract), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "−")
        }
        Spacer(GlanceModifier.height(6.dp))

        // Row 4: !, 1, 2, 3, +
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("!", context.getString(R.string.cd_key_factorial), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "!")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("1", context.getString(R.string.cd_key_digit, "1"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "1")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("2", context.getString(R.string.cd_key_digit, "2"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "2")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("3", context.getString(R.string.cd_key_digit, "3"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "3")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("+", context.getString(R.string.cd_key_add), opBg, opFg, WidgetStateKeys.TYPE_OPERATOR, "+")
        }
        Spacer(GlanceModifier.height(6.dp))

        // Row 5: e, 0, ., ⌫, =
        WidgetKeyRow(modifier = GlanceModifier.defaultWeight()) {
            WidgetKey("e", context.getString(R.string.cd_key_e), sciBg, sciFg, WidgetStateKeys.TYPE_FUNCTION, "e")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("0", context.getString(R.string.cd_key_digit, "0"), digitBg, digitFg, WidgetStateKeys.TYPE_DIGIT, "0")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey(".", context.getString(R.string.cd_key_decimal), digitBg, digitFg, WidgetStateKeys.TYPE_DECIMAL, ".")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("⌫", context.getString(R.string.cd_key_backspace), digitBg, digitFg, WidgetStateKeys.TYPE_BACKSPACE, "")
            Spacer(GlanceModifier.width(6.dp))
            WidgetKey("=", context.getString(R.string.cd_key_equals), eqBg, eqFg, WidgetStateKeys.TYPE_EQUALS, "")
        }
    }
}

@Composable
private fun WidgetKeyRow(
    modifier: ModifierOrGlance = GlanceModifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

private typealias ModifierOrGlance = GlanceModifier

@Composable
private fun RowScope.WidgetKey(
    label: String,
    talkBack: String,
    backgroundColor: ColorProvider,
    contentColor: ColorProvider,
    actionType: String,
    actionValue: String
) {
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .fillMaxHeight()
            .background(backgroundColor)
            .cornerRadius(22.dp)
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
                fontSize = if (label.length > 2) 14.sp else 17.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}
