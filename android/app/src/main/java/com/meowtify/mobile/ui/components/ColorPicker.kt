package com.meowtify.mobile.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full interactive HSV Accent Color Picker (replaces preset chips like Aurora/Meowtify).
 * Includes a 2D saturation/value box, rainbow hue bar, live hex readout, and reset button.
 */
@Composable
fun AccentColorPicker(
    currentColor: Color,
    isCustom: Boolean,
    onColorChanged: (Long) -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hsvInit = remember(currentColor.toArgb()) {
        FloatArray(3).also { AndroidColor.colorToHSV(currentColor.toArgb(), it) }
    }
    var hue by remember { mutableFloatStateOf(hsvInit[0]) }
    var sat by remember { mutableFloatStateOf(hsvInit[1]) }
    var value by remember { mutableFloatStateOf(hsvInit[2]) }

    fun emit() {
        val argb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)).toLong() and 0xFFFFFFFFL
        onColorChanged(argb)
    }

    // Sync sliders back to theme default when user resets or switches UI style while not custom
    androidx.compose.runtime.LaunchedEffect(isCustom, currentColor.toArgb()) {
        if (!isCustom) {
            val resetHsv = FloatArray(3).also { AndroidColor.colorToHSV(currentColor.toArgb(), it) }
            hue = resetHsv[0]
            sat = resetHsv[1]
            value = resetHsv[2]
        }
    }

    val previewColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    val hexLabel = "#%06X".format(previewColor.toArgb() and 0xFFFFFF)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewColor)
                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Accent Color", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (isCustom) hexLabel else "$hexLabel • Theme default",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 11.sp
                    )
                }
            }
            if (isCustom) {
                Text(
                    text = "Reset",
                    color = previewColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onResetDefault() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 2D Saturation / Value plane
        val pureHueColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(RoundedCornerShape(10.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        sat = (offset.x / size.width).coerceIn(0f, 1f)
                        value = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                        emit()
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sat = (change.position.x / size.width).coerceIn(0f, 1f)
                        value = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                        emit()
                    }
                }
        ) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, pureHueColor)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val thumb = Offset(sat * size.width, (1f - value) * size.height)
            drawCircle(Color.Black.copy(alpha = 0.55f), radius = 11.dp.toPx(), center = thumb, style = Stroke(3.dp.toPx()))
            drawCircle(Color.White, radius = 9.dp.toPx(), center = thumb, style = Stroke(2.2.dp.toPx()))
        }

        Spacer(Modifier.height(10.dp))

        // Rainbow Hue bar
        val hueColors = remember {
            listOf(
                Color.Red, Color.Yellow, Color.Green,
                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        hue = ((offset.x / size.width).coerceIn(0f, 1f)) * 360f
                        emit()
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                        emit()
                    }
                }
        ) {
            drawRect(Brush.horizontalGradient(hueColors))
            val hx = (hue / 360f).coerceIn(0f, 1f) * size.width
            drawCircle(Color.Black.copy(alpha = 0.5f), radius = 10.dp.toPx(), center = Offset(hx, size.height / 2f), style = Stroke(3.dp.toPx()))
            drawCircle(Color.White, radius = 8.5.dp.toPx(), center = Offset(hx, size.height / 2f), style = Stroke(2.2.dp.toPx()))
        }
    }
}
