package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.settings.AngleUnit
import com.example.ui.theme.AppMotion
import com.example.ui.theme.LocalAppAnimationsEnabled
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat
import kotlinx.coroutines.launch

@Composable
fun ScientificPad(
    angleUnit: AngleUnit,
    isInverseMode: Boolean,
    animateShape: Boolean,
    systemAnimationsEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleAngleUnit: () -> Unit,
    onToggleInverse: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onPower: () -> Unit,
    onSquare: () -> Unit,
    onCube: () -> Unit,
    onReciprocal: () -> Unit,
    onNthRoot: () -> Unit,
    onFactorial: () -> Unit,
    onSqrt: () -> Unit,
    onInfixOperator: (String) -> Unit,
    onExp: () -> Unit,
    onRandom: () -> Unit,
    onAns: () -> Unit,
    onComma: () -> Unit,
    onOpenConstantsPicker: () -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 50.dp
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val appAnimationsEnabled = LocalAppAnimationsEnabled.current && systemAnimationsEnabled
    val view = LocalView.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (appAnimationsEnabled) {
                    it.animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    it
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("scientific_pad_pager")
        ) { page ->
            when (page) {
                0 -> ScientificPadPageOne(
                    angleUnit = angleUnit,
                    isInverseMode = isInverseMode,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    onToggleAngleUnit = onToggleAngleUnit,
                    onToggleInverse = onToggleInverse,
                    onFunction = onFunction,
                    onConstant = onConstant,
                    onPower = onPower,
                    onSquare = onSquare,
                    onFactorial = onFactorial,
                    onSqrt = onSqrt,
                    keyHeight = keyHeight
                )
                else -> ScientificPadPageTwo(
                    isInverseMode = isInverseMode,
                    animateShape = animateShape,
                    hapticsEnabled = hapticsEnabled,
                    onToggleInverse = onToggleInverse,
                    onFunction = onFunction,
                    onSquare = onSquare,
                    onCube = onCube,
                    onReciprocal = onReciprocal,
                    onNthRoot = onNthRoot,
                    onInfixOperator = onInfixOperator,
                    onExp = onExp,
                    onRandom = onRandom,
                    onAns = onAns,
                    onComma = onComma,
                    onOpenConstantsPicker = onOpenConstantsPicker,
                    keyHeight = keyHeight.coerceAtMost(48.dp)
                )
            }
        }

        // Subtle interactive page dots indicator
        val pageIndicatorDesc = stringResource(
            R.string.cd_sci_page_indicator,
            pagerState.currentPage + 1,
            pagerState.pageCount
        )
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.KEY_PRESS)
                    val targetPage = if (pagerState.currentPage == 0) 1 else 0
                    coroutineScope.launch {
                        if (appAnimationsEnabled) {
                            pagerState.animateScrollToPage(targetPage)
                        } else {
                            pagerState.scrollToPage(targetPage)
                        }
                    }
                }
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("scientific_page_dots")
                .semantics {
                    contentDescription = pageIndicatorDesc
                    role = Role.Button
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pagerState.pageCount) { index ->
                val selected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (selected) 16.dp else 6.dp,
                    animationSpec = AppMotion.expressiveSpring(appAnimationsEnabled, dampingRatio = 0.78f, stiffness = 420f),
                    label = "sci_page_dot_width"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    animationSpec = AppMotion.shortTween(appAnimationsEnabled),
                    label = "sci_page_dot_color"
                )
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (appAnimationsEnabled) dotWidth else if (selected) 16.dp else 6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}

/**
 * Page 1 of the Scientific Pad — preserved identically to v1.0/v1.1.
 */
@Composable
private fun ScientificPadPageOne(
    angleUnit: AngleUnit,
    isInverseMode: Boolean,
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onToggleAngleUnit: () -> Unit,
    onToggleInverse: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onPower: () -> Unit,
    onSquare: () -> Unit,
    onFactorial: () -> Unit,
    onSqrt: () -> Unit,
    keyHeight: Dp
) {
    val defaultContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val defaultContent = MaterialTheme.colorScheme.onSurface
    val activeContainer = MaterialTheme.colorScheme.secondary
    val activeContent = MaterialTheme.colorScheme.onSecondary
    val modeContainer = MaterialTheme.colorScheme.surfaceContainerHighest
    val modeContent = MaterialTheme.colorScheme.onSurface

    val angleLabel = if (angleUnit == AngleUnit.DEGREES) {
        stringResource(R.string.settings_angle_deg_short)
    } else {
        stringResource(R.string.settings_angle_rad_short)
    }
    val angleTalkBack = if (angleUnit == AngleUnit.DEGREES) {
        stringResource(R.string.cd_key_deg)
    } else {
        stringResource(R.string.cd_key_rad)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Deg/Rad, Inv, π, e
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = angleLabel,
                talkBackLabel = angleTalkBack,
                tag = "sci_key_angle_unit",
                containerColor = modeContainer,
                contentColor = modeContent,
                onClick = onToggleAngleUnit,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "Inv",
                talkBackLabel = stringResource(R.string.cd_key_inv),
                tag = "sci_key_inv",
                containerColor = if (isInverseMode) activeContainer else modeContainer,
                contentColor = if (isInverseMode) activeContent else modeContent,
                onClick = onToggleInverse,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "π",
                talkBackLabel = stringResource(R.string.cd_key_pi),
                tag = "sci_key_pi",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onConstant("π") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "e",
                talkBackLabel = stringResource(R.string.cd_key_e),
                tag = "sci_key_e",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onConstant("e") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }

        // Row 2: sin/sin⁻¹, cos/cos⁻¹, tan/tan⁻¹, √
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = if (isInverseMode) "sin⁻¹" else "sin",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_asin else R.string.cd_key_sin),
                tag = "sci_key_sin",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "sin⁻¹(" else "sin(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 16.sp else 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "cos⁻¹" else "cos",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_acos else R.string.cd_key_cos),
                tag = "sci_key_cos",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "cos⁻¹(" else "cos(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 16.sp else 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "tan⁻¹" else "tan",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_atan else R.string.cd_key_tan),
                tag = "sci_key_tan",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "tan⁻¹(" else "tan(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 16.sp else 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "√",
                talkBackLabel = stringResource(R.string.cd_key_sqrt),
                tag = "sci_key_sqrt",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onSqrt,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 22.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }

        // Row 3: log/10ˣ, ln/eˣ, ^/x², !
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculatorKey(
                label = if (isInverseMode) "10ˣ" else "log",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_ten_pow else R.string.cd_key_log),
                tag = "sci_key_log",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "10^(" else "log(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "eˣ" else "ln",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_e_pow else R.string.cd_key_ln),
                tag = "sci_key_ln",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "e^(" else "ln(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 18.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "x²" else "^",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_square else R.string.cd_key_power),
                tag = "sci_key_power",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = if (isInverseMode) onSquare else onPower,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "!",
                talkBackLabel = stringResource(R.string.cd_key_factorial),
                tag = "sci_key_factorial",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onFactorial,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }
    }
}

/**
 * Page 2 of the Scientific Pad — 4 rows × 5 columns with hyperbolic/inverse hyperbolic functions,
 * powers/roots, combinatorics, mod, EXP, random, floor/ceil, custom-base log, Ans, and Constants.
 */
@Composable
private fun ScientificPadPageTwo(
    isInverseMode: Boolean,
    animateShape: Boolean,
    hapticsEnabled: Boolean,
    onToggleInverse: () -> Unit,
    onFunction: (String) -> Unit,
    onSquare: () -> Unit,
    onCube: () -> Unit,
    onReciprocal: () -> Unit,
    onNthRoot: () -> Unit,
    onInfixOperator: (String) -> Unit,
    onExp: () -> Unit,
    onRandom: () -> Unit,
    onAns: () -> Unit,
    onComma: () -> Unit,
    onOpenConstantsPicker: () -> Unit,
    keyHeight: Dp
) {
    val defaultContainer = MaterialTheme.colorScheme.surfaceContainerLow
    val defaultContent = MaterialTheme.colorScheme.onSurface
    val activeContainer = MaterialTheme.colorScheme.secondary
    val activeContent = MaterialTheme.colorScheme.onSecondary
    val modeContainer = MaterialTheme.colorScheme.surfaceContainerHighest
    val modeContent = MaterialTheme.colorScheme.onSurface
    val accentContainer = MaterialTheme.colorScheme.secondaryContainer
    val accentContent = MaterialTheme.colorScheme.onSecondaryContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Inv, sinh/sinh⁻¹, cosh/cosh⁻¹, tanh/tanh⁻¹, Const
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "Inv",
                talkBackLabel = stringResource(R.string.cd_key_inv),
                tag = "sci_key_inv_p2",
                containerColor = if (isInverseMode) activeContainer else modeContainer,
                contentColor = if (isInverseMode) activeContent else modeContent,
                onClick = onToggleInverse,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "sinh⁻¹" else "sinh",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_asinh else R.string.cd_key_sinh),
                tag = "sci_key_sinh",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "sinh⁻¹(" else "sinh(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 12.sp else 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "cosh⁻¹" else "cosh",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_acosh else R.string.cd_key_cosh),
                tag = "sci_key_cosh",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "cosh⁻¹(" else "cosh(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 12.sp else 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = if (isInverseMode) "tanh⁻¹" else "tanh",
                talkBackLabel = stringResource(if (isInverseMode) R.string.cd_key_atanh else R.string.cd_key_tanh),
                tag = "sci_key_tanh",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction(if (isInverseMode) "tanh⁻¹(" else "tanh(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = if (isInverseMode) 12.sp else 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = stringResource(R.string.sci_key_constants),
                talkBackLabel = stringResource(R.string.cd_key_constants),
                tag = "sci_key_constants",
                containerColor = accentContainer,
                contentColor = accentContent,
                onClick = onOpenConstantsPicker,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }

        // Row 2: x², x³, 1/x, ⁿ√x, |x|
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "x²",
                talkBackLabel = stringResource(R.string.cd_key_square),
                tag = "sci_key_x_squared",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onSquare,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "x³",
                talkBackLabel = stringResource(R.string.cd_key_cube),
                tag = "sci_key_x_cubed",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onCube,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 16.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "1/x",
                talkBackLabel = stringResource(R.string.cd_key_reciprocal),
                tag = "sci_key_reciprocal",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onReciprocal,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "ⁿ√x",
                talkBackLabel = stringResource(R.string.cd_key_nth_root),
                tag = "sci_key_nth_root",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onNthRoot,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "|x|",
                talkBackLabel = stringResource(R.string.cd_key_abs),
                tag = "sci_key_abs",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction("abs(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 15.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }

        // Row 3: nPr, nCr, mod, EXP, Rand
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "nPr",
                talkBackLabel = stringResource(R.string.cd_key_npr),
                tag = "sci_key_npr",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onInfixOperator(" nPr ") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "nCr",
                talkBackLabel = stringResource(R.string.cd_key_ncr),
                tag = "sci_key_ncr",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onInfixOperator(" nCr ") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "mod",
                talkBackLabel = stringResource(R.string.cd_key_mod),
                tag = "sci_key_mod",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onInfixOperator(" mod ") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "EXP",
                talkBackLabel = stringResource(R.string.cd_key_exp),
                tag = "sci_key_exp",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onExp,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = stringResource(R.string.sci_key_rand),
                talkBackLabel = stringResource(R.string.cd_key_rand),
                tag = "sci_key_rand",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = onRandom,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }

        // Row 4: floor, ceil, logₓ, comma, Ans
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalculatorKey(
                label = "floor",
                talkBackLabel = stringResource(R.string.cd_key_floor),
                tag = "sci_key_floor",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction("floor(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 13.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "ceil",
                talkBackLabel = stringResource(R.string.cd_key_ceil),
                tag = "sci_key_ceil",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction("ceil(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "logₓ",
                talkBackLabel = stringResource(R.string.cd_key_log_base),
                tag = "sci_key_log_base",
                containerColor = defaultContainer,
                contentColor = defaultContent,
                onClick = { onFunction("logₓ(") },
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = ",",
                talkBackLabel = stringResource(R.string.cd_key_comma),
                tag = "sci_key_comma",
                containerColor = modeContainer,
                contentColor = modeContent,
                onClick = onComma,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
            CalculatorKey(
                label = "Ans",
                talkBackLabel = stringResource(R.string.cd_key_ans),
                tag = "sci_key_ans",
                containerColor = modeContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                onClick = onAns,
                animateShape = animateShape,
                hapticsEnabled = hapticsEnabled,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .height(keyHeight)
            )
        }
    }
}
