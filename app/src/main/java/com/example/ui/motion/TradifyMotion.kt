package com.example.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.TradifyTheme
import kotlinx.coroutines.delay

/**
 * Unified, restrained motion specs tailored for a precision fintech app.
 * No excessive bounce, 60 FPS GPU-composited transforms only, and full reduced-motion support.
 */
object TradifyMotion {
    val EaseOutExpo = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val NAV_DURATION_MS = 240
    const val SHORT_MS = 160
    const val CHART_DRAW_MS = 520
    const val NUMBER_ANIM_MS = 460

    val CalmSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun screenEnter(reduced: Boolean): EnterTransition {
        if (reduced) return EnterTransition.None
        return fadeIn(tween(NAV_DURATION_MS, easing = EaseOutExpo)) +
            slideInHorizontally(tween(NAV_DURATION_MS, easing = EaseOutExpo)) { it / 18 }
    }

    fun screenExit(reduced: Boolean): ExitTransition {
        if (reduced) return ExitTransition.None
        return fadeOut(tween(SHORT_MS, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(tween(SHORT_MS, easing = FastOutSlowInEasing)) { -it / 24 }
    }

    fun screenPopEnter(reduced: Boolean): EnterTransition {
        if (reduced) return EnterTransition.None
        return fadeIn(tween(NAV_DURATION_MS, easing = EaseOutExpo)) +
            slideInHorizontally(tween(NAV_DURATION_MS, easing = EaseOutExpo)) { -it / 24 }
    }

    fun screenPopExit(reduced: Boolean): ExitTransition {
        if (reduced) return ExitTransition.None
        return fadeOut(tween(SHORT_MS, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(tween(SHORT_MS, easing = FastOutSlowInEasing)) { it / 18 }
    }

    fun dialogEnter(reduced: Boolean): EnterTransition {
        if (reduced) return EnterTransition.None
        return fadeIn(tween(180, easing = EaseOutExpo)) +
            scaleIn(tween(200, easing = EaseOutExpo), initialScale = 0.94f)
    }

    fun dialogExit(reduced: Boolean): ExitTransition {
        if (reduced) return ExitTransition.None
        return fadeOut(tween(130)) +
            scaleOut(tween(130), targetScale = 0.96f)
    }
}

/**
 * Subtle staggered entrance modifier (GPU alpha + small translationY).
 * Automatically bypassed when reduced motion is active.
 */
fun Modifier.tradifyEntrance(index: Int = 0): Modifier = composed {
    val reduced = TradifyTheme.reducedMotion
    if (reduced) return@composed this

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val stagger = (index.coerceAtMost(6) * 32L)
        if (stagger > 0L) delay(stagger)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 300, easing = TradifyMotion.EaseOutExpo)
        )
    }
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 18f
    }
}

/**
 * Natural subtle press scale feedback for buttons and interactive cards.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.975f
): Modifier {
    val reduced = TradifyTheme.reducedMotion
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reduced && isPressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = 100, easing = TradifyMotion.EaseOutExpo),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
