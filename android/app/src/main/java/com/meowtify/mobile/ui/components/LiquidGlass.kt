package com.meowtify.mobile.ui.components

import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

private fun rotateAnalogousHue(base: Color, deltaDeg: Float, satScale: Float, valScale: Float): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(base.toArgb(), hsv)
    hsv[0] = ((hsv[0] + deltaDeg) % 360f + 360f) % 360f
    hsv[1] = (hsv[1] * satScale).coerceIn(0.14f, 0.72f)
    hsv[2] = (hsv[2] * valScale).coerceIn(0.28f, 0.78f)
    return Color(AndroidColor.HSVToColor(hsv))
}

/**
 * Seamless GPU-lightweight animated aurora / liquid-glass background.
 * Each radial gradient sits strictly inside an oversized square box with radius = 0.48 * size
 * so alpha reaches 0 before the box edge, eliminating rectangular seams under any pan/scale.
 */
@Composable
fun LiquidGlassAmbientBackground(
    primaryColor: Color,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val speedMs = if (isPlaying) 14000 else 24000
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
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val (baseBg, blob1, blob2, blob3) = remember(primaryColor) {
        val b = rotateAnalogousHue(primaryColor, 0f, 0.65f, 0.28f).let {
            Color(
                red = it.red * 0.72f + 0.03f,
                green = it.green * 0.72f + 0.03f,
                blue = it.blue * 0.72f + 0.04f,
                alpha = 1f
            )
        }
        val c1 = rotateAnalogousHue(primaryColor, 0f, 1.05f, 1.05f)
        val c2 = rotateAnalogousHue(primaryColor, 28f, 0.90f, 0.92f)
        val c3 = rotateAnalogousHue(primaryColor, -26f, 0.85f, 0.82f)
        arrayOf(b, c1, c2, c3)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(baseBg),
        contentAlignment = Alignment.Center
    ) {
        val blobSize = maxOf(maxWidth, maxHeight) * 1.18f

        // Blob 1: smooth top-left drift (strictly fades to alpha 0 before edge)
        Box(
            modifier = Modifier
                .requiredSize(blobSize)
                .graphicsLayer {
                    val vw = maxWidth.toPx()
                    val vh = maxHeight.toPx()
                    translationX = vw * (-0.28f + 0.18f * cos(phase))
                    translationY = vh * (-0.26f + 0.12f * sin(phase))
                    scaleX = pulse
                    scaleY = pulse
                }
                .drawWithCache {
                    val brush = Brush.radialGradient(
                        0.00f to blob1.copy(alpha = 0.56f),
                        0.40f to blob1.copy(alpha = 0.30f),
                        0.74f to blob1.copy(alpha = 0.07f),
                        1.00f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.48f
                    )
                    onDrawBehind { drawCircle(brush, radius = size.minDimension * 0.48f) }
                }
        )
        // Blob 2: smooth middle-right drift (analogous +28° hue)
        Box(
            modifier = Modifier
                .requiredSize(blobSize)
                .graphicsLayer {
                    val vw = maxWidth.toPx()
                    val vh = maxHeight.toPx()
                    translationX = vw * (0.30f + 0.16f * sin(phase * 1.15f))
                    translationY = vh * (0.04f + 0.14f * cos(phase * 0.9f))
                    scaleX = 1.04f
                    scaleY = 1.04f
                }
                .drawWithCache {
                    val brush = Brush.radialGradient(
                        0.00f to blob2.copy(alpha = 0.44f),
                        0.42f to blob2.copy(alpha = 0.22f),
                        0.75f to blob2.copy(alpha = 0.05f),
                        1.00f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.48f
                    )
                    onDrawBehind { drawCircle(brush, radius = size.minDimension * 0.48f) }
                }
        )
        // Blob 3: smooth lower-left drift (analogous -26° hue)
        Box(
            modifier = Modifier
                .requiredSize(blobSize)
                .graphicsLayer {
                    val vw = maxWidth.toPx()
                    val vh = maxHeight.toPx()
                    translationX = vw * (-0.12f + 0.20f * cos(phase + 2.2f))
                    translationY = vh * (0.30f + 0.12f * sin(phase * 0.8f))
                    scaleX = pulse * 0.96f
                    scaleY = pulse * 0.96f
                }
                .drawWithCache {
                    val brush = Brush.radialGradient(
                        0.00f to blob3.copy(alpha = 0.36f),
                        0.44f to blob3.copy(alpha = 0.18f),
                        0.76f to blob3.copy(alpha = 0.04f),
                        1.00f to Color.Transparent,
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.48f
                    )
                    onDrawBehind { drawCircle(brush, radius = size.minDimension * 0.48f) }
                }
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
