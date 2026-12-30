package com.meowtify.mobile.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.meowtify.mobile.data.CoverImageCache
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.data.UiStyle
import com.meowtify.mobile.ui.theme.LocalAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Modal letting the user pick lyric lines and export/share a high-res PNG card
 * styled 1:1 to the currently selected app theme (Spotify, Apple Music, or TIDAL).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricCardShareModal(
    track: Track,
    uiStyle: UiStyle,
    activeLyricIndex: Int,
    dominantColor: Color,
    formatLabel: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val accent = LocalAccentColor.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var artBitmap by remember(track.artUrl) {
        mutableStateOf<Bitmap?>(track.artUrl?.let { CoverImageCache.getMemoryCached(it) })
    }
    LaunchedEffect(track.artUrl) {
        val url = track.artUrl
        if (!url.isNullOrBlank() && artBitmap == null) {
            artBitmap = CoverImageCache.load(url)
        }
    }

    val selectedIndices = remember(track.uri) {
        mutableStateListOf<Int>().apply {
            if (track.lyrics.isNotEmpty()) {
                val start = activeLyricIndex.coerceIn(0, (track.lyrics.size - 1).coerceAtLeast(0))
                val end = (start + 3).coerceAtMost(track.lyrics.size - 1)
                for (i in start..end) add(i)
            }
        }
    }
    var busy by remember { mutableStateOf(false) }

    val selectedLines = selectedIndices.sorted().mapNotNull { track.lyrics.getOrNull(it)?.text }
    val previewColor = remember(dominantColor, uiStyle) {
        when (uiStyle) {
            UiStyle.TIDAL -> Color(0xFF0A0A0D)
            UiStyle.APPLE_MUSIC -> Color(
                red = (dominantColor.red * 0.65f).coerceIn(0.08f, 0.72f),
                green = (dominantColor.green * 0.65f).coerceIn(0.08f, 0.72f),
                blue = (dominantColor.blue * 0.65f).coerceIn(0.10f, 0.76f)
            )
            UiStyle.SPOTIFY -> Color(
                red = dominantColor.red.coerceIn(0.10f, 0.80f),
                green = dominantColor.green.coerceIn(0.10f, 0.80f),
                blue = dominantColor.blue.coerceIn(0.10f, 0.80f)
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF16161A),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Share Lyrics Card", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Text(uiStyle.label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text("Tap up to 6 lines to export as PNG", color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))

            // Live styled preview matching active UI theme
            LyricCardPreview(
                track = track,
                uiStyle = uiStyle,
                artBitmap = artBitmap,
                lines = selectedLines,
                baseColor = previewColor,
                accent = accent,
                formatLabel = formatLabel
            )

            Spacer(Modifier.height(12.dp))

            if (track.lyrics.isEmpty()) {
                Text(
                    "No synced lyrics available for this song.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                ) {
                    itemsIndexed(track.lyrics) { idx, line ->
                        val isSel = idx in selectedIndices
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) accent.copy(alpha = 0.20f) else Color.Transparent)
                                .clickable {
                                    if (isSel) selectedIndices.remove(idx)
                                    else if (selectedIndices.size < 6) selectedIndices.add(idx)
                                    else Toast.makeText(context, "Maximum 6 lines", Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = line.text,
                                color = if (isSel) Color.White else Color.White.copy(alpha = 0.72f),
                                fontSize = 13.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSel) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        if (selectedLines.isEmpty() || busy) return@OutlinedButton
                        busy = true
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                renderLyricCardBitmap(track, uiStyle, artBitmap, selectedLines, previewColor.toArgb(), accent.toArgb(), formatLabel)
                            }
                            val saved = withContext(Dispatchers.IO) { saveLyricCardPng(context, bmp, track.title) }
                            busy = false
                            Toast.makeText(
                                context,
                                if (saved != null) "Saved PNG to Pictures/Meowtify" else "Failed to save image",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    enabled = selectedLines.isNotEmpty() && !busy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (busy) "Saving..." else "Save PNG")
                }
                Button(
                    onClick = {
                        if (selectedLines.isEmpty() || busy) return@Button
                        busy = true
                        scope.launch {
                            val bmp = withContext(Dispatchers.Default) {
                                renderLyricCardBitmap(track, uiStyle, artBitmap, selectedLines, previewColor.toArgb(), accent.toArgb(), formatLabel)
                            }
                            val ok = withContext(Dispatchers.IO) { shareLyricCardPng(context, bmp, track.title) }
                            busy = false
                            if (!ok) Toast.makeText(context, "Could not share PNG", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = selectedLines.isNotEmpty() && !busy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = if (uiStyle == UiStyle.TIDAL) Color.Black else Color.White)
                ) {
                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share PNG", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LyricCardPreview(
    track: Track,
    uiStyle: UiStyle,
    artBitmap: Bitmap?,
    lines: List<String>,
    baseColor: Color,
    accent: Color,
    formatLabel: String
) {
    val shape = RoundedCornerShape(when (uiStyle) {
        UiStyle.APPLE_MUSIC -> 22.dp
        UiStyle.TIDAL -> 12.dp
        UiStyle.SPOTIFY -> 16.dp
    })
    val bgBrush = when (uiStyle) {
        UiStyle.TIDAL -> Brush.verticalGradient(listOf(Color(0xFF141418), Color(0xFF000000)))
        UiStyle.APPLE_MUSIC -> Brush.linearGradient(listOf(baseColor, Color(0xFF14131B)))
        UiStyle.SPOTIFY -> Brush.verticalGradient(listOf(baseColor, baseColor.copy(alpha = 0.85f)))
    }
    val cardBorder = when (uiStyle) {
        UiStyle.APPLE_MUSIC -> BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
        UiStyle.TIDAL -> BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f))
        UiStyle.SPOTIFY -> null
    }

    Surface(
        shape = shape,
        border = cardBorder,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(if (uiStyle == UiStyle.TIDAL) 4.dp else 8.dp))
                        .background(Color(track.artColorStart))
                ) {
                    artBitmap?.let {
                        Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.size(42.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artistNames, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (uiStyle == UiStyle.TIDAL) {
                    Surface(color = Color(0xFF0F3B3E), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            text = if (formatLabel.contains("FLAC", true)) "FLAC" else "HIGH",
                            color = Color(0xFF39E5E5),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (lines.isEmpty()) {
                Text("Select lines below…", color = Color.White.copy(alpha = 0.45f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            } else {
                Row {
                    if (uiStyle == UiStyle.TIDAL) {
                        Box(modifier = Modifier.width(3.dp).height((lines.size * 24).dp).background(Color(0xFF39E5E5)))
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        lines.forEach { l ->
                            Text(
                                text = l,
                                color = if (uiStyle == UiStyle.SPOTIFY) Color.Black else Color.White,
                                fontSize = 17.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UiStyleAppIcon(style = uiStyle, size = 18.dp)
                Text(
                    text = when (uiStyle) {
                        UiStyle.SPOTIFY -> "Spotify"
                        UiStyle.APPLE_MUSIC -> "Apple Music"
                        UiStyle.TIDAL -> "TIDAL"
                    },
                    color = if (uiStyle == UiStyle.SPOTIFY) Color.Black.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Renders a crisp high-resolution PNG Bitmap (1080px wide) matching the selected app theme.
 */
fun renderLyricCardBitmap(
    track: Track,
    uiStyle: UiStyle,
    artBitmap: Bitmap?,
    lines: List<String>,
    baseColorInt: Int,
    accentColorInt: Int,
    formatLabel: String
): Bitmap {
    val width = 1080
    val pad = 80f
    val innerW = (width - pad * 2).toInt()

    val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 62f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = if (uiStyle == UiStyle.SPOTIFY) AndroidColor.BLACK else AndroidColor.WHITE
    }
    val textStartW = if (uiStyle == UiStyle.TIDAL) innerW - 36 else innerW
    val layouts = lines.map { line ->
        StaticLayout.Builder.obtain(line, 0, line.length, lyricPaint, textStartW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(6f, 1.1f)
            .build()
    }
    val lyricsHeight = layouts.sumOf { it.height } + (layouts.size - 1).coerceAtLeast(0) * 24

    val headerH = 148f
    val footerH = 120f
    val height = (pad + headerH + 64f + lyricsHeight + 76f + footerH + pad).toInt().coerceAtLeast(720)

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cardRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
    val radius = when (uiStyle) {
        UiStyle.APPLE_MUSIC -> 64f
        UiStyle.TIDAL -> 36f
        UiStyle.SPOTIFY -> 52f
    }

    val clipPath = Path().apply { addRoundRect(cardRect, radius, radius, Path.Direction.CW) }
    canvas.save()
    canvas.clipPath(clipPath)

    // Background per theme
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    when (uiStyle) {
        UiStyle.TIDAL -> {
            bgPaint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), AndroidColor.parseColor("#16161C"), AndroidColor.BLACK, Shader.TileMode.CLAMP)
            canvas.drawRect(cardRect, bgPaint)
        }
        UiStyle.APPLE_MUSIC -> {
            bgPaint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(), baseColorInt, AndroidColor.parseColor("#121119"), Shader.TileMode.CLAMP)
            canvas.drawRect(cardRect, bgPaint)
            // Soft diagonal specular glass tint
            val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, width.toFloat(), height * 0.65f, AndroidColor.argb(46, 255, 255, 255), AndroidColor.TRANSPARENT, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(cardRect, glassPaint)
        }
        UiStyle.SPOTIFY -> {
            bgPaint.color = baseColorInt
            canvas.drawRect(cardRect, bgPaint)
        }
    }

    // Header: Rounded album artwork + Title + Artist
    val artSize = 132f
    val artRect = RectF(pad, pad, pad + artSize, pad + artSize)
    val artRadius = if (uiStyle == UiStyle.TIDAL) 12f else 22f
    canvas.save()
    val artClip = Path().apply { addRoundRect(artRect, artRadius, artRadius, Path.Direction.CW) }
    canvas.clipPath(artClip)
    if (artBitmap != null) {
        canvas.drawBitmap(artBitmap, null, artRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    } else {
        canvas.drawColor((track.artColorStart or 0xFF000000L).toInt())
    }
    canvas.restore()

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 44f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(205, 255, 255, 255)
        textSize = 34f
        typeface = Typeface.DEFAULT
    }
    val tx = pad + artSize + 34f
    canvas.drawText(ellipsize(track.title, 26), tx, pad + 56f, titlePaint)
    canvas.drawText(ellipsize(track.artistNames, 32), tx, pad + 106f, artistPaint)

    if (uiStyle == UiStyle.TIDAL) {
        val badgeText = if (formatLabel.contains("FLAC", true)) "FLAC" else "HIGH"
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#0F3B3E") }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#39E5E5")
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bw = 110f
        val bh = 46f
        val bRect = RectF(width - pad - bw, pad + 38f, width - pad, pad + 38f + bh)
        canvas.drawRoundRect(bRect, 10f, 10f, badgePaint)
        canvas.drawText(badgeText, bRect.left + 24f, bRect.top + 32f, badgeTextPaint)
    }

    // Lyrics block
    val lyricsTop = pad + headerH + 56f
    if (uiStyle == UiStyle.TIDAL) {
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#39E5E5") }
        canvas.drawRoundRect(RectF(pad, lyricsTop + 8f, pad + 10f, lyricsTop + lyricsHeight - 8f), 5f, 5f, barPaint)
    }
    var curY = lyricsTop
    val textX = if (uiStyle == UiStyle.TIDAL) pad + 36f else pad
    layouts.forEach { layout ->
        canvas.save()
        canvas.translate(textX, curY)
        layout.draw(canvas)
        canvas.restore()
        curY += layout.height + 24f
    }

    // Footer brand mark
    val footerY = height - pad - 24f
    val brandTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (uiStyle == UiStyle.SPOTIFY) AndroidColor.argb(205, 0, 0, 0) else AndroidColor.argb(215, 255, 255, 255)
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    when (uiStyle) {
        UiStyle.SPOTIFY -> {
            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(215, 0, 0, 0) }
            canvas.drawCircle(pad + 26f, footerY - 12f, 26f, logoPaint)
            val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = baseColorInt
                style = Paint.Style.STROKE
                strokeWidth = 5f
                strokeCap = Paint.Cap.ROUND
            }
            listOf(-18f to 0f, -8f to 2f, 2f to 4f).forEach { (oy, inset) ->
                val p = Path().apply {
                    moveTo(pad + 12f + inset, footerY + oy)
                    quadTo(pad + 26f, footerY + oy - 7f, pad + 40f - inset, footerY + oy + 2f)
                }
                canvas.drawPath(p, wavePaint)
            }
            canvas.drawText("Spotify", pad + 68f, footerY, brandTextPaint)
        }
        UiStyle.APPLE_MUSIC -> {
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColorInt }
            canvas.drawRoundRect(RectF(pad, footerY - 38f, pad + 52f, footerY + 14f), 14f, 14f, pillPaint)
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
            canvas.drawCircle(pad + 19f, footerY - 2f, 6.5f, notePaint)
            canvas.drawCircle(pad + 35f, footerY - 6f, 6.5f, notePaint)
            canvas.drawRect(pad + 23f, footerY - 26f, pad + 27f, footerY - 2f, notePaint)
            canvas.drawRect(pad + 39f, footerY - 30f, pad + 43f, footerY - 6f, notePaint)
            canvas.drawRect(pad + 23f, footerY - 30f, pad + 43f, footerY - 22f, notePaint)
            canvas.drawText("Apple Music", pad + 68f, footerY, brandTextPaint)
        }
        UiStyle.TIDAL -> {
            val dm = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.WHITE }
            val cx = pad + 28f
            val cy = footerY - 18f
            val d = 8.5f
            fun diamond(x: Float, y: Float) {
                val p = Path().apply {
                    moveTo(x, y - d); lineTo(x + d, y); lineTo(x, y + d); lineTo(x - d, y); close()
                }
                canvas.drawPath(p, dm)
            }
            diamond(cx - d * 2f, cy); diamond(cx, cy); diamond(cx + d * 2f, cy); diamond(cx, cy + d * 2f)
            canvas.drawText("TIDAL", pad + 72f, footerY, brandTextPaint)
        }
    }

    canvas.restore()

    // Crisp rim border on Apple Music / TIDAL
    if (uiStyle != UiStyle.SPOTIFY) {
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (uiStyle == UiStyle.APPLE_MUSIC) 4f else 2.5f
            color = if (uiStyle == UiStyle.APPLE_MUSIC) AndroidColor.argb(72, 255, 255, 255) else AndroidColor.argb(38, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(2f, 2f, width - 2f, height - 2f), radius, radius, rim)
    }

    return bitmap
}

private fun ellipsize(text: String, maxChars: Int): String =
    if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"

private fun sanitizeFileName(title: String): String =
    title.replace(Regex("[^A-Za-z0-9_-]+"), "_").take(32).ifBlank { "lyrics" }

fun saveLyricCardPng(context: Context, bitmap: Bitmap, title: String): String? {
    val fileName = "Meowtify_${sanitizeFileName(title)}_${System.currentTimeMillis()}.png"
    return runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Meowtify")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            uri.toString()
        } else {
            val dir = File(context.getExternalFilesDir(null), "Pictures/Meowtify").apply { mkdirs() }
            val f = File(dir, fileName)
            FileOutputStream(f).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            f.absolutePath
        }
    }.getOrNull()
}

fun shareLyricCardPng(context: Context, bitmap: Bitmap, title: String): Boolean {
    return runCatching {
        val dir = File(context.cacheDir, "shared_lyrics").apply { mkdirs() }
        val file = File(dir, "lyrics_${sanitizeFileName(title)}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Lyrics Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
