package com.tradealarm.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

object AdmiraltyMotion {
    const val TAB_DURATION_MS = 220
    const val PRICE_FLASH_DECAY_MS = 450
    const val PRICE_FLASH_THROTTLE_MS = 600L
    const val PRESS_SCALE = 0.985f

    val DetentSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

/**
 * Returns a transient tonal background color that briefly flashes when [price] ticks up or down,
 * throttled to prevent strobing on rapid WebSocket updates.
 */
@Composable
fun rememberPriceTickFlashColor(
    price: Double,
    bullishTint: Color,
    bearishTint: Color
): State<Color> {
    val animationsEnabled = rememberAnimationsEnabled()
    var lastPrice by remember { mutableDoubleStateOf(price) }
    var lastFlashMs by remember { mutableLongStateOf(0L) }
    var flashTarget by remember { mutableStateOf(Color.Transparent) }
    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(price, animationsEnabled) {
        if (!animationsEnabled || price <= 0.0) {
            lastPrice = price
            return@LaunchedEffect
        }
        val prev = lastPrice
        lastPrice = price
        if (prev > 0.0 && price != prev) {
            val now = System.currentTimeMillis()
            if (now - lastFlashMs >= AdmiraltyMotion.PRICE_FLASH_THROTTLE_MS) {
                lastFlashMs = now
                flashTarget = if (price > prev) bullishTint else bearishTint
                flashAlpha.snapTo(1f)
                flashAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = AdmiraltyMotion.PRICE_FLASH_DECAY_MS,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        }
    }

    val resolved = if (flashAlpha.value > 0.01f) {
        flashTarget.copy(alpha = flashTarget.alpha * flashAlpha.value)
    } else {
        Color.Transparent
    }
    return animateColorAsState(
        targetValue = resolved,
        animationSpec = tween(durationMillis = 80),
        label = "priceTickFlash"
    )
}

fun Modifier.pressDetent(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    val animationsEnabled = rememberAnimationsEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (enabled && animationsEnabled && isPressed) AdmiraltyMotion.PRESS_SCALE else 1f
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = AdmiraltyMotion.DetentSpring,
        label = "pressDetent"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
