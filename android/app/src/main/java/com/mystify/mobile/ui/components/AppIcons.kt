package com.mystify.mobile.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 1:1 vector/Canvas replicas of native Spotify, Apple Music (iOS 26), and TIDAL icons.
 * Drawn directly at crisp sub-pixel precision so they match the real apps.
 */

// ---------------------------------------------------------------------------
// SPOTIFY 1:1 Icons
// ---------------------------------------------------------------------------

@Composable
fun SpotifyHomeIcon(selected: Boolean, tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.14f, h * 0.36f)
            lineTo(w * 0.14f, h * 0.88f)
            lineTo(w * 0.40f, h * 0.88f)
            lineTo(w * 0.40f, h * 0.58f)
            lineTo(w * 0.60f, h * 0.58f)
            lineTo(w * 0.60f, h * 0.88f)
            lineTo(w * 0.86f, h * 0.88f)
            lineTo(w * 0.86f, h * 0.36f)
            close()
        }
        if (selected) {
            drawPath(path, tint, style = Fill)
        } else {
            drawPath(path, tint, style = Stroke(width = w * 0.085f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun SpotifySearchIcon(selected: Boolean, tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val stroke = if (selected) w * 0.125f else w * 0.085f
        val r = w * 0.30f
        val cx = w * 0.44f
        val cy = w * 0.44f
        drawCircle(tint, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(w * 0.87f, w * 0.87f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** Exact Spotify "Your Library" icon: 2 upright books + 1 leaning book on the right. */
@Composable
fun SpotifyLibraryIcon(selected: Boolean, tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = if (selected) w * 0.115f else w * 0.085f
        drawLine(tint, Offset(w * 0.18f, h * 0.15f), Offset(w * 0.18f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.40f, h * 0.15f), Offset(w * 0.40f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.60f, h * 0.22f), Offset(w * 0.84f, h * 0.86f), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

/** Exact Spotify Connect speaker-on-base icon. */
@Composable
fun SpotifyDevicesIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.08f
        // Monitor / receiver behind
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.14f),
            size = Size(w * 0.56f, h * 0.44f),
            cornerRadius = CornerRadius(w * 0.07f),
            style = Stroke(sw)
        )
        drawLine(tint, Offset(w * 0.22f, h * 0.72f), Offset(w * 0.42f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
        // Speaker pill on bottom-right
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.54f, h * 0.34f),
            size = Size(w * 0.36f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Fill
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.54f, h * 0.34f),
            size = Size(w * 0.36f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.08f),
            style = Stroke(sw)
        )
        drawCircle(tint, radius = w * 0.085f, center = Offset(w * 0.72f, h * 0.68f), style = Stroke(sw * 0.85f))
        drawCircle(tint, radius = w * 0.03f, center = Offset(w * 0.72f, h * 0.48f))
    }
}

// ---------------------------------------------------------------------------
// APPLE MUSIC (iOS 26) 1:1 Icons
// ---------------------------------------------------------------------------

@Composable
fun AppleHomeIcon(selected: Boolean, tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.12f, h * 0.46f)
            lineTo(w * 0.20f, h * 0.46f)
            lineTo(w * 0.20f, h * 0.84f)
            quadraticTo(w * 0.20f, h * 0.88f, w * 0.26f, h * 0.88f)
            lineTo(w * 0.74f, h * 0.88f)
            quadraticTo(w * 0.80f, h * 0.88f, w * 0.80f, h * 0.84f)
            lineTo(w * 0.80f, h * 0.46f)
            lineTo(w * 0.88f, h * 0.46f)
            close()
        }
        if (selected) {
            drawPath(path, tint, style = Fill)
        } else {
            drawPath(path, tint, style = Stroke(w * 0.075f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        }
    }
}

/** Stacked Apple Music Library cards with mini musical note. */
@Composable
fun AppleLibraryIcon(selected: Boolean, tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.07f
        drawLine(tint, Offset(w * 0.24f, h * 0.14f), Offset(w * 0.76f, h * 0.14f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.24f), Offset(w * 0.82f, h * 0.24f), strokeWidth = sw, cap = StrokeCap.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.34f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = if (selected) Fill else Stroke(sw)
        )
        val noteColor = if (selected) Color(0xFF1C1C1E) else tint
        drawCircle(noteColor, radius = w * 0.075f, center = Offset(w * 0.44f, h * 0.70f))
        drawLine(noteColor, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.47f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
        drawLine(noteColor, Offset(w * 0.50f, h * 0.47f), Offset(w * 0.62f, h * 0.51f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
    }
}

/** Exact Apple AirPlay audio triangle + concentric waves icon. */
@Composable
fun AppleAirPlayIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.075f
        val cx = w * 0.50f
        val cy = h * 0.44f
        drawArc(tint, startAngle = 140f, sweepAngle = 260f, useCenter = false, topLeft = Offset(cx - w * 0.38f, cy - w * 0.38f), size = Size(w * 0.76f, w * 0.76f), style = Stroke(sw, cap = StrokeCap.Round))
        drawArc(tint, startAngle = 145f, sweepAngle = 250f, useCenter = false, topLeft = Offset(cx - w * 0.24f, cy - w * 0.24f), size = Size(w * 0.48f, w * 0.48f), style = Stroke(sw, cap = StrokeCap.Round))
        drawCircle(tint, radius = w * 0.06f, center = Offset(cx, cy))
        val tri = Path().apply {
            moveTo(cx, h * 0.60f)
            lineTo(cx - w * 0.24f, h * 0.88f)
            lineTo(cx + w * 0.24f, h * 0.88f)
            close()
        }
        drawPath(tri, tint, style = Fill)
    }
}

/** Exact Apple Music lyrics speech bubble with quote marks. */
@Composable
fun AppleLyricsBubbleIcon(selected: Boolean, tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.08f
        val bubble = Path().apply {
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.78f, h * 0.16f)
            quadraticTo(w * 0.90f, h * 0.16f, w * 0.90f, h * 0.28f)
            lineTo(w * 0.90f, h * 0.62f)
            quadraticTo(w * 0.90f, h * 0.74f, w * 0.78f, h * 0.74f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.24f, h * 0.88f)
            lineTo(w * 0.28f, h * 0.74f)
            lineTo(w * 0.22f, h * 0.74f)
            quadraticTo(w * 0.10f, h * 0.74f, w * 0.10f, h * 0.62f)
            lineTo(w * 0.10f, h * 0.28f)
            quadraticTo(w * 0.10f, h * 0.16f, w * 0.22f, h * 0.16f)
            close()
        }
        if (selected) {
            drawPath(bubble, tint, style = Fill)
        } else {
            drawPath(bubble, tint, style = Stroke(sw, join = StrokeJoin.Round))
        }
        val quoteTint = if (selected) Color(0xFF1C1C1E) else tint
        // Two crisp quotation marks
        drawCircle(quoteTint, w * 0.065f, Offset(w * 0.39f, h * 0.42f))
        drawLine(quoteTint, Offset(w * 0.43f, h * 0.43f), Offset(w * 0.37f, h * 0.56f), strokeWidth = sw * 0.7f, cap = StrokeCap.Round)
        drawCircle(quoteTint, w * 0.065f, Offset(w * 0.61f, h * 0.42f))
        drawLine(quoteTint, Offset(w * 0.65f, h * 0.43f), Offset(w * 0.59f, h * 0.56f), strokeWidth = sw * 0.7f, cap = StrokeCap.Round)
    }
}

/** Exact Apple Music bulleted list queue icon. */
@Composable
fun AppleQueueIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        listOf(0.28f, 0.50f, 0.72f).forEach { y ->
            drawCircle(tint, w * 0.055f, Offset(w * 0.18f, h * y))
            drawLine(tint, Offset(w * 0.33f, h * y), Offset(w * 0.88f, h * y), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

// ---------------------------------------------------------------------------
// TIDAL 1:1 Icons (matching screenshots 1–6)
// ---------------------------------------------------------------------------

/** Exact TIDAL Home eighth-note icon. */
@Composable
fun TidalHomeIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.085f
        drawCircle(tint, radius = w * 0.135f, center = Offset(w * 0.36f, h * 0.72f), style = Stroke(sw))
        drawLine(tint, Offset(w * 0.49f, h * 0.72f), Offset(w * 0.49f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.49f, h * 0.18f), Offset(w * 0.78f, h * 0.30f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Exact TIDAL Bell icon (Downloads/Activity tab). */
@Composable
fun TidalBellIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.08f
        val bell = Path().apply {
            moveTo(w * 0.24f, h * 0.68f)
            lineTo(w * 0.24f, h * 0.44f)
            cubicTo(w * 0.24f, h * 0.22f, w * 0.76f, h * 0.22f, w * 0.76f, h * 0.44f)
            lineTo(w * 0.76f, h * 0.68f)
            lineTo(w * 0.84f, h * 0.76f)
            lineTo(w * 0.16f, h * 0.76f)
            close()
        }
        drawPath(bell, tint, style = Stroke(sw, join = StrokeJoin.Round, cap = StrokeCap.Round))
        drawArc(tint, startAngle = 0f, sweepAngle = 180f, useCenter = false, topLeft = Offset(w * 0.42f, h * 0.74f), size = Size(w * 0.16f, h * 0.14f), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** Exact TIDAL Collection icon: 3 bars (`| | /`) matching screenshots 1–5! */
@Composable
fun TidalCollectionIcon(tint: Color, size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        drawLine(tint, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Square)
        drawLine(tint, Offset(w * 0.46f, h * 0.20f), Offset(w * 0.46f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Square)
        drawLine(tint, Offset(w * 0.74f, h * 0.20f), Offset(w * 0.64f, h * 0.82f), strokeWidth = sw, cap = StrokeCap.Square)
    }
}

// ---------------------------------------------------------------------------
// Live Animated Equalizer Bars (shown next to active playing track)
// ---------------------------------------------------------------------------

@Composable
fun AnimatedEqualizerBars(color: Color, isPlaying: Boolean, size: Dp = 16.dp) {
    val inf = rememberInfiniteTransition(label = "eqBars")
    val b1 by inf.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val b2 by inf.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val b3 by inf.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.25f, 0.45f, 0.30f)
    Canvas(modifier = Modifier.size(size)) {
        val barW = this.size.width * 0.22f
        val gap = this.size.width * 0.17f
        heights.forEachIndexed { idx, frac ->
            val bh = this.size.height * frac
            val x = idx * (barW + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, this.size.height - bh),
                size = Size(barW, bh),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
    }
}
