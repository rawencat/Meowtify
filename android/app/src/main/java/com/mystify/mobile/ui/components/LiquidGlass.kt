package com.mystify.mobile.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated organic aurora / liquid-glass background inspired by Apple Music iOS 26.
 * Drifting radial color blobs smoothly shift while music plays and breathe softly when paused.
 */
@Composable
fun LiquidGlassAmbientBackground(
    primaryColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val speedMs = if (isPlaying) 9500 else 18000
    val inf = rememberInfiniteTransition(label = "liquidAurora")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = speedMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val secondary = Color(
        red = (primaryColor.red * 0.72f + 0.14f).coerceIn(0f, 1f),
        green = (primaryColor.green * 0.45f + 0.05f).coerceIn(0f, 1f),
        blue = (primaryColor.blue * 0.92f + 0.12f).coerceIn(0f, 1f)
    )
    val tertiary = Color(
        red = (primaryColor.blue * 0.65f + 0.10f).coerceIn(0f, 1f),
        green = (primaryColor.red * 0.35f + 0.04f).coerceIn(0f, 1f),
        blue = (primaryColor.green * 0.85f + 0.12f).coerceIn(0f, 1f)
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF0A090D))

        val c1 = Offset(w * (0.28f + 0.22f * cos(phase)), h * (0.22f + 0.14f * sin(phase)))
        val c2 = Offset(w * (0.76f + 0.18f * sin(phase * 1.3f)), h * (0.48f + 0.18f * cos(phase)))
        val c3 = Offset(w * (0.36f + 0.25f * cos(phase + 2.1f)), h * (0.80f + 0.12f * sin(phase * 0.8f)))

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.78f), Color.Transparent),
                center = c1,
                radius = w * 0.95f * pulse
            ),
            radius = w * 0.95f * pulse,
            center = c1
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.62f), Color.Transparent),
                center = c2,
                radius = w * 0.90f
            ),
            radius = w * 0.90f,
            center = c2
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.45f), Color.Transparent),
                center = c3,
                radius = w * 0.85f * pulse
            ),
            radius = w * 0.85f * pulse,
            center = c3
        )
    }
}

/**
 * Tactile spring press scale animation for Apple Music Liquid Glass buttons & cards.
 */
fun Modifier.springBounceClick(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Frosted glass card modifier with diagonal specular rim highlight.
 */
fun Modifier.liquidGlassCard(
    shape: Shape,
    fillColor: Color = Color(0x55222228),
    highlightAlpha: Float = 0.28f
): Modifier = this
    .clip(shape)
    .background(fillColor)
    .border(
        width = 0.9.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = highlightAlpha * 0.45f)
            )
        ),
        shape = shape
    )
