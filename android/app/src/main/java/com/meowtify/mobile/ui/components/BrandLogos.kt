package com.meowtify.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.meowtify.mobile.data.AppIconChoice
import com.meowtify.mobile.data.UiStyle

/**
 * Crisp vector/canvas app brand icons for the UI Style selector in Settings:
 * Spotify, Apple Music 2026, and TIDAL.
 */
@Composable
fun UiStyleAppIcon(style: UiStyle, size: Dp = 42.dp) {
    when (style) {
        UiStyle.SPOTIFY -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1DB954)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.68f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val stroke1 = Stroke(width = h * 0.11f, cap = StrokeCap.Round)
                    val stroke2 = Stroke(width = h * 0.095f, cap = StrokeCap.Round)
                    val stroke3 = Stroke(width = h * 0.08f, cap = StrokeCap.Round)

                    val p1 = Path().apply {
                        moveTo(w * 0.10f, h * 0.30f)
                        quadraticTo(w * 0.50f, h * 0.15f, w * 0.90f, h * 0.34f)
                    }
                    val p2 = Path().apply {
                        moveTo(w * 0.16f, h * 0.53f)
                        quadraticTo(w * 0.50f, h * 0.40f, w * 0.84f, h * 0.56f)
                    }
                    val p3 = Path().apply {
                        moveTo(w * 0.22f, h * 0.74f)
                        quadraticTo(w * 0.50f, h * 0.64f, w * 0.78f, h * 0.76f)
                    }
                    drawPath(p1, Color.Black, style = stroke1)
                    drawPath(p2, Color.Black, style = stroke2)
                    drawPath(p3, Color.Black, style = stroke3)
                }
            }
        }

        UiStyle.APPLE_MUSIC -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFFFF5C75), Color(0xFFFA233B))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                AppleDoubleNoteIcon(tint = Color.White, size = size * 0.68f)
            }
        }

        UiStyle.TIDAL -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black)
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.64f)) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height * 0.36f
                    val d = this.size.width * 0.16f

                    fun drawDiamond(center: Offset) {
                        val path = Path().apply {
                            moveTo(center.x, center.y - d)
                            lineTo(center.x + d, center.y)
                            lineTo(center.x, center.y + d)
                            lineTo(center.x - d, center.y)
                            close()
                        }
                        drawPath(path, Color.White)
                    }
                    // Signature TIDAL 4-diamond logo
                    drawDiamond(Offset(cx - d * 2f, cy))
                    drawDiamond(Offset(cx, cy))
                    drawDiamond(Offset(cx + d * 2f, cy))
                    drawDiamond(Offset(cx, cy + d * 2f))
                }
            }
        }
    }
}

/** Brand icon graphics for the decoupled App Icon selector in Settings. */
@Composable
fun AppIconGraphic(choice: AppIconChoice, size: Dp = 42.dp) {
    when (choice) {
        AppIconChoice.SPOTIFY -> UiStyleAppIcon(UiStyle.SPOTIFY, size)
        AppIconChoice.APPLE_MUSIC -> UiStyleAppIcon(UiStyle.APPLE_MUSIC, size)
        AppIconChoice.TIDAL -> UiStyleAppIcon(UiStyle.TIDAL, size)
        AppIconChoice.GLASS -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF7B5CFF), Color(0xFF28204F))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.56f)) {
                    val cx = this.size.width / 2f
                    val cy = this.size.height / 2f
                    val r = this.size.width * 0.42f
                    val star = Path().apply {
                        moveTo(cx, cy - r)
                        quadraticTo(cx, cy, cx + r, cy)
                        quadraticTo(cx, cy, cx, cy + r)
                        quadraticTo(cx, cy, cx - r, cy)
                        quadraticTo(cx, cy, cx, cy - r)
                        close()
                    }
                    drawPath(star, Color.White)
                }
            }
        }
    }
}
