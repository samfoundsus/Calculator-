package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppFontFamily
import com.example.ui.util.CalculatorHapticType
import com.example.ui.util.PlatformCompat

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorKey(
    label: String,
    talkBackLabel: String,
    tag: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    animateShape: Boolean = true,
    hapticsEnabled: Boolean = true,
    hapticType: CalculatorHapticType = CalculatorHapticType.KEY_PRESS,
    fontSize: TextUnit = 30.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    iconContent: (@Composable () -> Unit)? = null
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val targetCornerPercent = if (enabled && isPressed && animateShape) 24 else 50
    val cornerPercent by animateIntAsState(
        targetValue = targetCornerPercent,
        animationSpec = if (animateShape) {
            spring(
                dampingRatio = 0.55f,
                stiffness = Spring.StiffnessMedium
            )
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "key_corner_morph"
    )

    val targetScale = if (enabled && isPressed && animateShape) 0.94f else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (animateShape) {
            spring(
                dampingRatio = 0.6f,
                stiffness = Spring.StiffnessMediumLow
            )
        } else {
            spring(stiffness = Spring.StiffnessHigh)
        },
        label = "key_press_scale"
    )

    val effectiveCorner = if (animateShape) cornerPercent else 50
    val effectiveScale = if (animateShape) scale else 1f
    val shape = RoundedCornerShape(percent = effectiveCorner)

    // Keep key labels crisp and unclipped even at 200% system font scale while still honoring accessibility scaling
    val fontScale = LocalDensity.current.fontScale
    val safeFontSize = remember(fontSize, fontScale) {
        val maxAllowedScale = 1.25f
        if (fontScale > maxAllowedScale) {
            (fontSize.value * (maxAllowedScale / fontScale)).sp
        } else {
            fontSize
        }
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .alpha(if (enabled) 1f else 0.36f)
            .graphicsLayer {
                scaleX = effectiveScale
                scaleY = effectiveScale
            }
            .clip(shape)
            .testTag(tag)
            .semantics(mergeDescendants = true) {
                contentDescription = talkBackLabel
                role = Role.Button
                if (!enabled) disabled()
            }
            .combinedClickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                onClick = {
                    PlatformCompat.performHaptic(view, hapticsEnabled, hapticType)
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        PlatformCompat.performHaptic(view, hapticsEnabled, CalculatorHapticType.LONG_PRESS)
                        longAction()
                    }
                }
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (iconContent != null) {
                CompositionLocalProvider(LocalContentColor provides contentColor) {
                    iconContent()
                }
            } else {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = LocalAppFontFamily.current,
                        fontWeight = fontWeight,
                        fontSize = safeFontSize,
                        textAlign = TextAlign.Center,
                        fontFeatureSettings = "tnum"
                    ),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}
