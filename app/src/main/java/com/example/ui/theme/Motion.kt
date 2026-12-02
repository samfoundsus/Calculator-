package com.example.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Provides whether non-key app-wide UI animations are currently active.
 * Automatically false when either the user turns off "App animations" in Settings
 * or the system animator duration scale is set to 0.
 */
val LocalAppAnimationsEnabled = compositionLocalOf { true }

/**
 * Centralized Material 3 Expressive motion tokens (200–350 ms springs & emphasized easings).
 */
object AppMotion {
    const val SHORT_DURATION_MS = 200
    const val MEDIUM_DURATION_MS = 260
    const val SCREEN_ENTER_MS = 280
    const val SCREEN_EXIT_MS = 220

    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> expressiveSpring(
        enabled: Boolean,
        dampingRatio: Float = 0.82f,
        stiffness: Float = 420f
    ): FiniteAnimationSpec<T> = if (enabled) {
        spring(dampingRatio = dampingRatio, stiffness = stiffness)
    } else {
        snap()
    }

    fun <T> shortTween(enabled: Boolean, durationMs: Int = SHORT_DURATION_MS): FiniteAnimationSpec<T> =
        if (enabled) tween(durationMillis = durationMs, easing = StandardEasing) else snap()

    fun <T> mediumTween(enabled: Boolean, durationMs: Int = MEDIUM_DURATION_MS): FiniteAnimationSpec<T> =
        if (enabled) tween(durationMillis = durationMs, easing = EmphasizedDecelerate) else snap()

    // --- Shared-axis X transitions (e.g. opening/closing Settings) ---

    fun sharedAxisEnter(enabled: Boolean): EnterTransition {
        if (!enabled) return EnterTransition.None
        return slideInHorizontally(
            animationSpec = tween(SCREEN_ENTER_MS, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> (fullWidth * 0.14f).toInt() }
        ) + fadeIn(
            animationSpec = tween(SCREEN_ENTER_MS, easing = StandardEasing)
        )
    }

    fun sharedAxisExit(enabled: Boolean): ExitTransition {
        if (!enabled) return ExitTransition.None
        return slideOutHorizontally(
            animationSpec = tween(SCREEN_EXIT_MS, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() }
        ) + fadeOut(
            animationSpec = tween(160, easing = EmphasizedAccelerate)
        )
    }

    fun sharedAxisPopEnter(enabled: Boolean): EnterTransition {
        if (!enabled) return EnterTransition.None
        return slideInHorizontally(
            animationSpec = tween(SCREEN_ENTER_MS, easing = EmphasizedDecelerate),
            initialOffsetX = { fullWidth -> -(fullWidth * 0.10f).toInt() }
        ) + fadeIn(
            animationSpec = tween(SCREEN_ENTER_MS, easing = StandardEasing)
        )
    }

    fun sharedAxisPopExit(enabled: Boolean): ExitTransition {
        if (!enabled) return ExitTransition.None
        return slideOutHorizontally(
            animationSpec = tween(SCREEN_EXIT_MS, easing = EmphasizedAccelerate),
            targetOffsetX = { fullWidth -> (fullWidth * 0.14f).toInt() }
        ) + scaleOut(
            animationSpec = tween(SCREEN_EXIT_MS, easing = EmphasizedAccelerate),
            targetScale = 0.96f
        ) + fadeOut(
            animationSpec = tween(180, easing = EmphasizedAccelerate)
        )
    }

    // --- Fade-through transitions (switching calculator modes) ---

    fun fadeThroughEnter(enabled: Boolean): EnterTransition {
        if (!enabled) return EnterTransition.None
        return fadeIn(
            animationSpec = tween(MEDIUM_DURATION_MS, delayMillis = 40, easing = StandardEasing)
        ) + scaleIn(
            animationSpec = tween(MEDIUM_DURATION_MS, easing = EmphasizedDecelerate),
            initialScale = 0.94f
        )
    }

    fun fadeThroughExit(enabled: Boolean): ExitTransition {
        if (!enabled) return ExitTransition.None
        return fadeOut(
            animationSpec = tween(160, easing = EmphasizedAccelerate)
        ) + scaleOut(
            animationSpec = tween(180, easing = EmphasizedAccelerate),
            targetScale = 0.97f
        )
    }

    // --- Expand/collapse transitions for sheets, banners, scientific pad ---

    fun expandVerticalEnter(enabled: Boolean): EnterTransition {
        if (!enabled) return EnterTransition.None
        return expandVertically(
            animationSpec = spring<IntSize>(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(animationSpec = tween(SHORT_DURATION_MS, easing = StandardEasing))
    }

    fun shrinkVerticalExit(enabled: Boolean): ExitTransition {
        if (!enabled) return ExitTransition.None
        return shrinkVertically(
            animationSpec = spring<IntSize>(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeOut(animationSpec = tween(160, easing = EmphasizedAccelerate))
    }

    fun badgeEnter(enabled: Boolean): EnterTransition {
        if (!enabled) return EnterTransition.None
        return fadeIn(animationSpec = tween(SHORT_DURATION_MS)) +
            scaleIn(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                initialScale = 0.86f
            )
    }

    fun badgeExit(enabled: Boolean): ExitTransition {
        if (!enabled) return ExitTransition.None
        return fadeOut(animationSpec = tween(150)) +
            scaleOut(animationSpec = tween(150), targetScale = 0.86f)
    }

    // --- Result / value text change transition ---

    fun resultTextTransition(enabled: Boolean): ContentTransform {
        if (!enabled) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        return (fadeIn(animationSpec = tween(180, easing = StandardEasing)) +
            slideInVertically(
                animationSpec = tween(200, easing = EmphasizedDecelerate),
                initialOffsetY = { it / 4 }
            )) togetherWith (fadeOut(animationSpec = tween(130, easing = EmphasizedAccelerate)) +
            slideOutVertically(
                animationSpec = tween(150, easing = EmphasizedAccelerate),
                targetOffsetY = { -it / 5 }
            ))
    }

    fun subtleFadeTransition(enabled: Boolean): ContentTransform {
        if (!enabled) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        return fadeIn(animationSpec = tween(200, easing = StandardEasing)) togetherWith
            fadeOut(animationSpec = tween(140, easing = EmphasizedAccelerate))
    }

    fun swapFieldTransition(enabled: Boolean, fromTop: Boolean): ContentTransform {
        if (!enabled) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        val enterDirection = if (fromTop) 1 else -1
        return (fadeIn(animationSpec = tween(200, easing = StandardEasing)) +
            slideInVertically(
                animationSpec = spring<IntOffset>(dampingRatio = 0.82f, stiffness = 420f),
                initialOffsetY = { (it * 0.35f * enterDirection).toInt() }
            )) togetherWith (fadeOut(animationSpec = tween(140, easing = EmphasizedAccelerate)) +
            slideOutVertically(
                animationSpec = tween(160, easing = EmphasizedAccelerate),
                targetOffsetY = { -(it * 0.25f * enterDirection).toInt() }
            ))
    }
}

/**
 * Applies smooth Material 3 Expressive appear/placement/remove animations to LazyColumn items
 * when [enabled] is true, and disables them cleanly when false.
 */
fun LazyItemScope.appAnimateItemModifier(enabled: Boolean): Modifier {
    return if (enabled) {
        Modifier.animateItem(
            fadeInSpec = tween(AppMotion.SHORT_DURATION_MS, easing = AppMotion.StandardEasing),
            placementSpec = spring(dampingRatio = 0.85f, stiffness = 440f),
            fadeOutSpec = tween(180, easing = AppMotion.EmphasizedAccelerate)
        )
    } else {
        Modifier
    }
}

/**
 * Gently animates dialog body content with a subtle M3 scale + fade pop-in when app animations
 * are enabled, and renders instantly without delay when disabled.
 */
@Composable
fun AnimatedDialogContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = LocalAppAnimationsEnabled.current
    var visible by remember { mutableStateOf(!animationsEnabled) }

    LaunchedEffect(animationsEnabled) {
        visible = true
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = AppMotion.expressiveSpring(animationsEnabled, dampingRatio = 0.8f, stiffness = 460f),
        label = "dialog_content_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = AppMotion.shortTween(animationsEnabled, durationMs = 200),
        label = "dialog_content_alpha"
    )

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = if (animationsEnabled) scale else 1f
            scaleY = if (animationsEnabled) scale else 1f
            this.alpha = if (animationsEnabled) alpha else 1f
            transformOrigin = TransformOrigin.Center
        }
    ) {
        content()
    }
}
