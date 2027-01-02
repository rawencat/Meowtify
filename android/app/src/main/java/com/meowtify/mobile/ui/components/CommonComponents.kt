package com.meowtify.mobile.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.AppTab
import com.meowtify.mobile.data.CollectionKind
import com.meowtify.mobile.data.CoverImageCache
import com.meowtify.mobile.data.LyricLine
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.data.UiStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.LocalUiStyle
import com.meowtify.mobile.ui.theme.LocalUiTokens
import com.meowtify.mobile.ui.theme.MeowtifyColors

@Composable
fun ProfileAvatar(
    avatarUrl: String?,
    name: String,
    size: Dp = 36.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    var bitmap by remember(avatarUrl) {
        mutableStateOf<Bitmap?>(avatarUrl?.let { CoverImageCache.getMemoryCached(it) })
    }
    LaunchedEffect(avatarUrl) {
        val url = avatarUrl
        if (!url.isNullOrBlank() && bitmap == null) {
            var loaded = CoverImageCache.load(url)
            if (loaded == null) {
                kotlinx.coroutines.delay(900L)
                loaded = CoverImageCache.load(url)
            }
            if (loaded != null) bitmap = loaded
        }
    }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color.Black,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

@Composable
fun InstrumentalDots(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "soloDots")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "soloPhase"
    )
    Row(
        modifier = modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val d = kotlin.math.abs(phase - idx).coerceAtMost(1f)
            val s = 0.85f + (1f - d) * 0.40f
            val a = 0.30f + (1f - d) * 0.70f
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .scale(s)
                    .alpha(a)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Smooth 60/120fps lyric line with real-time frame interpolation ONLY on the active line.
 * Single-line synced lyrics use native Skia soft-feathered horizontal [Brush.linearGradient]
 * (zero offscreen layer, zero hard clipRect cut). Multi-line wrapped lyrics sweep word-by-word
 * left-to-right across each line in sequence.
 */
@Composable
fun WordByWordLyricText(
    line: LyricLine,
    positionMs: Long,
    nextLineMs: Long,
    isActive: Boolean,
    isPast: Boolean,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    maxLines: Int = Int.MAX_VALUE,
    isPlaying: Boolean = true,
    playbackSpeed: Float = 1f,
    inactiveColor: Color = if (isPast) Color.White.copy(alpha = 0.64f) else Color.White.copy(alpha = 0.46f),
    modifier: Modifier = Modifier
) {
    if (!isActive) {
        Text(
            text = line.text,
            color = inactiveColor,
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = fontSize * 1.24f,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    // Smooth 60/120fps local clock strictly scoped to the active line and scaled by playbackSpeed
    val safeSpeed = playbackSpeed.coerceIn(0.5f, 2.0f)
    var smoothPosMs by remember(line.timeMs) { mutableLongStateOf(positionMs) }
    var anchorSysMs by remember(line.timeMs, positionMs) { mutableLongStateOf(android.os.SystemClock.uptimeMillis()) }
    LaunchedEffect(positionMs) {
        smoothPosMs = positionMs
        anchorSysMs = android.os.SystemClock.uptimeMillis()
    }
    LaunchedEffect(isPlaying, line.timeMs, anchorSysMs, safeSpeed) {
        if (!isPlaying) return@LaunchedEffect
        val basePos = positionMs
        val baseWall = anchorSysMs
        while (true) {
            withFrameMillis {
                val elapsedWall = (android.os.SystemClock.uptimeMillis() - baseWall).coerceIn(0L, 450L)
                smoothPosMs = basePos + (elapsedWall * safeSpeed).toLong()
            }
        }
    }

    val lineEnd = (line.endMs ?: nextLineMs).coerceAtLeast(line.timeMs + 600L)
    val durMs = (lineEnd - line.timeMs).coerceAtLeast(600L)
    val lineProgress = ((smoothPosMs - line.timeMs).toFloat() / durMs.toFloat()).coerceIn(0f, 1f)

    val dimWhite = Color.White.copy(alpha = 0.42f)

    if (line.syllables.isNotEmpty()) {
        val utf8 = remember(line.text) { line.text.toByteArray(Charsets.UTF_8) }
        val styled = buildAnnotatedString {
            line.syllables.forEachIndexed { idx, syl ->
                val startByte = syl.startByte.coerceIn(0, utf8.size)
                val endByte = (line.syllables.getOrNull(idx + 1)?.startByte ?: utf8.size).coerceIn(startByte, utf8.size)
                val chunk = String(utf8, startByte, endByte - startByte, Charsets.UTF_8)
                val sylEnd = (syl.endMs ?: line.syllables.getOrNull(idx + 1)?.startMs ?: lineEnd).coerceAtLeast(syl.startMs + 80L)
                val sylFrac = ((smoothPosMs - syl.startMs).toFloat() / (sylEnd - syl.startMs).toFloat()).coerceIn(0f, 1f)
                val alpha = when {
                    smoothPosMs >= sylEnd -> 1.0f
                    smoothPosMs >= syl.startMs -> 0.42f + 0.58f * sylFrac
                    else -> 0.42f
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) {
                    append(chunk)
                }
            }
        }
        Text(
            text = styled,
            fontSize = fontSize,
            fontWeight = fontWeight,
            lineHeight = fontSize * 1.24f,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    } else {
        var measuredWidth by remember(line.text, fontSize) { mutableFloatStateOf(0f) }
        var lineCount by remember(line.text, fontSize) { mutableIntStateOf(1) }

        if (lineCount > 1) {
            // Sequential word-by-word soft fade across wrapped lines so line 1 fills before line 2
            val wordTokens = remember(line.text) {
                val tokens = Regex("""\S+\s*""").findAll(line.text).map { it.value }.toList()
                if (tokens.isEmpty()) listOf(line.text) else tokens
            }
            val totalChars = remember(wordTokens) { wordTokens.sumOf { it.trim().length.coerceAtLeast(1) }.toFloat() }
            val styled = buildAnnotatedString {
                var acc = 0f
                wordTokens.forEach { token ->
                    val wLen = token.trim().length.coerceAtLeast(1).toFloat()
                    val wStart = acc / totalChars
                    val wEnd = (acc + wLen) / totalChars
                    val wSpan = (wEnd - wStart).coerceAtLeast(0.02f)
                    val wFrac = ((lineProgress - wStart) / wSpan).coerceIn(0f, 1f)
                    val alpha = 0.42f + 0.58f * wFrac
                    withStyle(SpanStyle(color = Color.White.copy(alpha = alpha))) {
                        append(token)
                    }
                    acc += wLen
                }
            }
            Text(
                text = styled,
                fontSize = fontSize,
                fontWeight = fontWeight,
                lineHeight = fontSize * 1.24f,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { res ->
                    if (res.lineCount != lineCount) lineCount = res.lineCount
                    val w = res.size.width.toFloat()
                    if (abs(w - measuredWidth) > 2f) measuredWidth = w
                },
                modifier = modifier
            )
        } else {
            // Native Skia single-pass soft-feathered horizontal gradient sweep
            val w = if (measuredWidth > 24f) measuredWidth else 600f
            val lead = -0.22f + 1.44f * lineProgress
            val s0 = (lead - 0.14f).coerceIn(0f, 1f)
            val s1 = (lead + 0.14f).coerceIn(0f, 1f)
            val style = when {
                s0 >= 1f -> TextStyle(color = Color.White, fontSize = fontSize, fontWeight = fontWeight, lineHeight = fontSize * 1.24f)
                s1 <= 0f -> TextStyle(color = dimWhite, fontSize = fontSize, fontWeight = fontWeight, lineHeight = fontSize * 1.24f)
                else -> {
                    val brush = Brush.linearGradient(
                        0f to Color.White,
                        s0 to Color.White,
                        s1 to dimWhite,
                        1f to dimWhite,
                        start = Offset.Zero,
                        end = Offset(w, 0f)
                    )
                    TextStyle(brush = brush, fontSize = fontSize, fontWeight = fontWeight, lineHeight = fontSize * 1.24f)
                }
            }
            Text(
                text = line.text,
                style = style,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { res ->
                    if (res.lineCount != lineCount) lineCount = res.lineCount
                    val nw = res.size.width.toFloat()
                    if (abs(nw - measuredWidth) > 2f) measuredWidth = nw
                },
                modifier = modifier
            )
        }
    }
}

@Composable
fun ArtworkBox(
    colorStart: Long,
    colorEnd: Long,
    size: Dp,
    cornerRadius: Dp = 6.dp,
    grayedOut: Boolean = false,
    icon: ImageVector = Icons.Filled.MusicNote,
    artUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val start = if (grayedOut) Color(0xFF3A3A3A) else Color(colorStart)
    val end = if (grayedOut) Color(0xFF222222) else Color(colorEnd)
    val iconTint = if (grayedOut) Color(0xFF6B6B6B) else Color.White.copy(alpha = 0.85f)

    var bitmap by remember(artUrl) {
        mutableStateOf<Bitmap?>(artUrl?.let { CoverImageCache.getMemoryCached(it) })
    }
    LaunchedEffect(artUrl) {
        val url = artUrl
        if (!url.isNullOrBlank() && bitmap == null) {
            var loaded = CoverImageCache.load(url)
            if (loaded == null) {
                kotlinx.coroutines.delay(900L)
                loaded = CoverImageCache.load(url)
            }
            if (loaded != null) bitmap = loaded
        }
    }

    val grayFilter = remember(grayedOut) {
        if (grayedOut) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else null
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(start, end))),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = grayFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (grayedOut) 0.55f else 1f)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(size * 0.42f)
            )
        }
    }
}

/**
 * Renders animated Spotify Canvas looping video via TextureView + muted MediaPlayer when available,
 * seamlessly falling back to the static cover [ArtworkBox] if offline, loading, or unsupported.
 */
@Composable
fun AnimatedCanvasArtwork(
    canvasUrl: String?,
    colorStart: Long,
    colorEnd: Long,
    size: Dp,
    cornerRadius: Dp = 8.dp,
    grayedOut: Boolean = false,
    isPlaying: Boolean = true,
    artUrl: String? = null,
    modifier: Modifier = Modifier
) {
    var videoReady by remember(canvasUrl) { mutableStateOf(false) }
    var videoFailed by remember(canvasUrl) { mutableStateOf(false) }
    var mediaPlayerRef by remember(canvasUrl) { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(isPlaying, videoReady, mediaPlayerRef) {
        val mp = mediaPlayerRef ?: return@LaunchedEffect
        if (!videoReady) return@LaunchedEffect
        runCatching {
            if (isPlaying && !mp.isPlaying) mp.start()
            else if (!isPlaying && mp.isPlaying) mp.pause()
        }
    }

    DisposableEffect(canvasUrl) {
        onDispose {
            runCatching { mediaPlayerRef?.release() }
            mediaPlayerRef = null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
    ) {
        ArtworkBox(
            colorStart = colorStart,
            colorEnd = colorEnd,
            size = size,
            cornerRadius = cornerRadius,
            grayedOut = grayedOut,
            artUrl = artUrl,
            modifier = Modifier.fillMaxSize()
        )
        if (!grayedOut && !canvasUrl.isNullOrBlank() && !videoFailed) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        alpha = 0f
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        setSurface(AndroidSurface(st))
                                        setVolume(0f, 0f)
                                        isLooping = true
                                        setDataSource(canvasUrl)
                                        setOnPreparedListener { player ->
                                            val vw = player.videoWidth.toFloat().coerceAtLeast(1f)
                                            val vh = player.videoHeight.toFloat().coerceAtLeast(1f)
                                            val scale = maxOf(width / vw, height / vh)
                                            val matrix = Matrix().apply {
                                                setScale(vw * scale / width, vh * scale / height, width / 2f, height / 2f)
                                            }
                                            setTransform(matrix)
                                            if (isPlaying) player.start()
                                            videoReady = true
                                            animate().alpha(1f).setDuration(360).start()
                                        }
                                        setOnErrorListener { _, _, _ ->
                                            videoFailed = true
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    mediaPlayerRef = mp
                                }.onFailure { videoFailed = true }
                            }
                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                runCatching { mediaPlayerRef?.release() }
                                mediaPlayerRef = null
                                return true
                            }
                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun iconForCollection(kind: CollectionKind, uri: String): ImageVector = when {
    kind == CollectionKind.LIKED_SONGS -> Icons.Filled.Favorite
    uri.contains("local") -> Icons.Filled.Folder
    else -> Icons.Filled.MusicNote
}

@Composable
fun OfflineBanner(
    downloadedCount: Int,
    totalCount: Int,
    isForced: Boolean,
    onGoToDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onGoToDownloads() },
        color = MeowtifyColors.OfflineBannerBg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = MeowtifyColors.OfflineBannerAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isForced) "Offline Mode (manual)" else "You're offline",
                    color = MeowtifyColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Showing $downloadedCount of $totalCount songs downloaded • Unsaved tracks are gray",
                    color = MeowtifyColors.OfflineBannerAccent.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Manage",
                color = MeowtifyColors.OfflineBannerAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DownloadCountPill(
    downloaded: Int,
    total: Int,
    isOffline: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val allDownloaded = total > 0 && downloaded == total
    val noneDownloaded = downloaded == 0

    val bgColor = when {
        allDownloaded -> accent.copy(alpha = 0.18f)
        isOffline && noneDownloaded -> Color(0xFF2B2B2B)
        else -> MeowtifyColors.SurfaceElevated
    }
    val fgColor = when {
        allDownloaded -> accent
        isOffline && noneDownloaded -> MeowtifyColors.OfflineGrayText
        else -> MeowtifyColors.TextSecondary
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (allDownloaded) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "$downloaded/$total",
            color = fgColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Spotify-style track row.
 * When [isOffline] is true and the track is NOT downloaded (or local), the entire row
 * renders in gray/dimmed style with a CloudOff indicator and disabled appearance.
 */
@Composable
fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isOffline: Boolean,
    isPlaying: Boolean = true,
    showArt: Boolean = true,
    onPlay: () -> Unit,
    onToggleDownload: () -> Unit,
    onToggleLike: () -> Unit,
    onAddToQueue: (() -> Unit)? = null
) {
    val accent = LocalAccentColor.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras
    val isAvailable = !isOffline || track.downloaded || track.isLocal
    val isGrayed = !isAvailable

    val titleColor = when {
        isGrayed -> MeowtifyColors.OfflineGrayText
        isCurrent -> accent
        else -> MeowtifyColors.TextPrimary
    }
    val subtitleColor = when {
        isGrayed -> MeowtifyColors.OfflineGraySubtext
        else -> MeowtifyColors.TextSecondary
    }

    var dragOffsetX by remember(track.uri) { mutableFloatStateOf(0f) }
    var triggeredQueue by remember(track.uri) { mutableStateOf(false) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "trackSwipeBounce"
    )
    val swipeThreshold = 135f
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (onAddToQueue != null && abs(animatedOffsetX) > 2f) env.panelColor(MeowtifyColors.Background) else Color.Transparent)
                .clickable { onPlay() }
                .padding(horizontal = 16.dp, vertical = 9.dp)
                .alpha(if (isGrayed) 0.58f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
        if (showArt) {
            ArtworkBox(
                colorStart = track.artColorStart,
                colorEnd = track.artColorEnd,
                size = 48.dp,
                cornerRadius = env.tokens.artRadius,
                grayedOut = isGrayed,
                artUrl = track.artUrl
            )
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    AnimatedEqualizerBars(color = accent, isPlaying = isPlaying, size = 13.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = track.title,
                    color = titleColor,
                    fontSize = 15.sp,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    showExtras && (track.downloaded || track.isLocal) -> {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (isGrayed) MeowtifyColors.OfflineGrayBadge else accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = "Downloaded",
                                tint = Color.Black,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    isOffline -> {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = "Not downloaded",
                            tint = MeowtifyColors.OfflineGraySubtext,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Text(
                    text = if (isGrayed) {
                        "${track.artistNames} • Not downloaded"
                    } else if (showExtras) {
                        "${track.artistNames} • ${track.durationFormatted()}"
                    } else {
                        track.artistNames
                    },
                    color = subtitleColor,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showExtras && !track.isLocal) {
            IconButton(
                onClick = onToggleDownload,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (track.downloaded) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
                    contentDescription = if (track.downloaded) "Remove download" else "Download track",
                    tint = when {
                        track.downloaded -> accent
                        isGrayed -> MeowtifyColors.OfflineGrayBadge
                        else -> MeowtifyColors.TextSecondary
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        IconButton(
            onClick = onToggleLike,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Like",
                tint = when {
                    isGrayed -> MeowtifyColors.OfflineGrayBadge
                    track.liked -> accent
                    else -> MeowtifyColors.TextSecondary
                },
                modifier = Modifier.size(19.dp)
            )
        }
        }
    }

    if (onAddToQueue == null || isGrayed) {
        rowContent()
    } else {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (animatedOffsetX > 4f) {
                val progress = (animatedOffsetX / swipeThreshold).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(accent.copy(alpha = 0.20f + 0.55f * progress))
                        .padding(start = 20.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Add to queue",
                        tint = if (progress >= 0.95f) Color.Black else accent,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(0.8f + 0.35f * progress)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                    .pointerInput(track.uri) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (triggeredQueue) {
                                    onAddToQueue()
                                }
                                dragOffsetX = 0f
                                triggeredQueue = false
                            },
                            onDragCancel = {
                                dragOffsetX = 0f
                                triggeredQueue = false
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                val next = (dragOffsetX + dragAmount * 0.72f).coerceIn(0f, swipeThreshold * 1.35f)
                                dragOffsetX = next
                                if (!triggeredQueue && next >= swipeThreshold) {
                                    triggeredQueue = true
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                } else if (triggeredQueue && next < swipeThreshold * 0.75f) {
                                    triggeredQueue = false
                                }
                            }
                        )
                    }
            ) {
                rowContent()
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    track: Track,
    isPlaying: Boolean,
    progress: Float,
    isOffline: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlay: () -> Unit,
    onToggleLike: () -> Unit,
    onDismiss: () -> Unit = {},
    onNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val tokens = LocalUiTokens.current
    val env = LocalUiEnv.current
    val isGlass = tokens.style == UiStyle.APPLE_MUSIC
    val isTidal = tokens.style == UiStyle.TIDAL
    val tintBg = when {
        isGlass -> env.panelColor(Color(0xB8222228))
        env.hasWallpaper -> env.panelColor(Color(track.artColorEnd).copy(alpha = 0.72f))
        isTidal -> Color(0xFF0A0A0C)
        else -> Color(track.artColorEnd).copy(alpha = 0.95f)
    }
    val unavailable = isOffline && !track.downloaded && !track.isLocal
    var offsetX by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(tokens.miniPlayerRadius)

    val containerModifier = modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .offset { IntOffset(offsetX.roundToInt(), 0) }
        .alpha((1f - (abs(offsetX) / 500f)).coerceIn(0.2f, 1f))
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragEnd = {
                    if (abs(offsetX) > 220f) onDismiss()
                    offsetX = 0f
                },
                onDragCancel = { offsetX = 0f }
            ) { _, dragAmount -> offsetX += dragAmount }
        }
        .padding(horizontal = if (isGlass) 22.dp else if (isTidal) 0.dp else 8.dp, vertical = if (isTidal) 0.dp else 4.dp)
        .let { m ->
            if (isGlass) {
                m.liquidGlassCard(shape = shape, fillColor = if (unavailable) MeowtifyColors.SurfaceElevated.copy(alpha = 0.7f) else tintBg, highlightAlpha = 0.30f)
                    .springBounceClick { onOpenNowPlaying() }
            } else {
                m.clip(shape).clickable { onOpenNowPlaying() }
            }
        }

    Surface(
        modifier = containerModifier,
        shape = shape,
        border = if (!isGlass && env.hasWallpaper) BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)) else null,
        color = if (isGlass) Color.Transparent else if (unavailable) MeowtifyColors.SurfaceElevated else tintBg,
        tonalElevation = if (isGlass) 0.dp else 4.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkBox(
                    colorStart = track.artColorStart,
                    colorEnd = track.artColorEnd,
                    size = 42.dp,
                    cornerRadius = 6.dp,
                    grayedOut = unavailable,
                    artUrl = track.artUrl
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = if (unavailable) MeowtifyColors.OfflineGrayText else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (unavailable) "${track.artistNames} • Offline unavailable" else track.artistNames,
                        color = if (unavailable) MeowtifyColors.OfflineGraySubtext else Color.White.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isTidal) {
                    // 1:1 TIDAL Mini Player: solid white circular Play + Next
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .springBounceClick { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = { (fadeIn(tween(140)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(100)) },
                            label = "tidalMiniPlay"
                        ) { playing ->
                            if (playing) ApplePauseIcon(Color.Black, 18.dp) else ApplePlayIcon(Color.Black, 18.dp)
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                        TidalSkipIcon(next = true, tint = Color.White, size = 21.dp)
                    }
                } else if (isGlass) {
                    // 1:1 Apple Music iOS 26 Mini Player: crisp Play/Pause + Fast Forward (no hard bar)
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).springBounceClick { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = { (fadeIn(tween(140)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(100)) },
                            label = "appleMiniPlay"
                        ) { playing ->
                            if (playing) ApplePauseIcon(Color.White, 19.dp) else ApplePlayIcon(Color.White, 20.dp)
                        }
                    }
                    Spacer(Modifier.width(2.dp))
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).springBounceClick { onNext() },
                        contentAlignment = Alignment.Center
                    ) {
                        AppleFastForwardIcon(Color.White, 21.dp)
                    }
                } else {
                    IconButton(onClick = onToggleLike, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (track.liked) accent else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(36.dp)) {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = { (fadeIn(tween(140)) + scaleIn(initialScale = 0.75f)) togetherWith fadeOut(tween(100)) },
                            label = "spotifyMiniPlay"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = if (unavailable) MeowtifyColors.OfflineGrayText else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
            if (!isGlass) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = if (unavailable) MeowtifyColors.OfflineGrayBadge else Color.White,
                    trackColor = Color.White.copy(alpha = 0.2f)
                )
            }
        }
    }
}

@Composable
fun BottomNavBar(
    selectedTab: AppTab,
    isOffline: Boolean,
    hasActiveDownload: Boolean,
    onSelect: (AppTab) -> Unit
) {
    val accent = LocalAccentColor.current
    val tokens = LocalUiTokens.current
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras
    val isApple = tokens.isFloatingNav

    if (tokens.isTidalNav) {
        // 1:1 TIDAL pure black 4-icon bottom nav bar with dark rounded active pill (imgs 1-5)
        val tidalTabs = listOf(AppTab.HOME, AppTab.DOWNLOADS, AppTab.SEARCH, AppTab.LIBRARY)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (env.hasWallpaper) Color.Black.copy(alpha = (env.wallpaperCardAlpha + 0.25f).coerceAtMost(0.92f)) else Color.Black)
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            tidalTabs.forEach { tab ->
                val selected = tab == selectedTab
                val tint = if (selected) Color.White else tokens.navInactiveFg
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) tokens.navActivePill else Color.Transparent)
                        .springBounceClick { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    when (tab) {
                        AppTab.HOME -> TidalHomeIcon(tint = tint, size = 23.dp)
                        AppTab.DOWNLOADS -> TidalBellIcon(tint = tint, size = 22.dp)
                        AppTab.SEARCH -> SpotifySearchIcon(selected = selected, tint = tint, size = 22.dp)
                        AppTab.LIBRARY -> TidalCollectionIcon(tint = tint, size = 22.dp)
                    }
                    if (tab == AppTab.DOWNLOADS && hasActiveDownload) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 17.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                }
            }
        }
        return
    }

    if (isApple) {
        // Apple Music iOS 26 floating Liquid Glass tab pill with specular rim & bounce click
        val appleTabs = if (showExtras) {
            listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.SEARCH, AppTab.DOWNLOADS)
        } else {
            listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.SEARCH)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 22.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassCard(
                        shape = RoundedCornerShape(32.dp),
                        fillColor = if (env.hasWallpaper) env.panelColor(Color(0xC01E1E24)) else Color(0xC61E1E24),
                        highlightAlpha = 0.34f
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    appleTabs.forEach { tab ->
                        val selected = tab == selectedTab
                        val tint by animateColorAsState(
                            targetValue = if (selected) accent else Color.White.copy(alpha = 0.78f),
                            animationSpec = tween(220),
                            label = "appleNavTint"
                        )
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent,
                            animationSpec = tween(220),
                            label = "appleNavPill"
                        )
                        val tabScale by animateFloatAsState(
                            targetValue = if (selected) 1.04f else 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "appleNavScale"
                        )
                        val shortLabel = when (tab) {
                            AppTab.LIBRARY -> "Library"
                            else -> tab.label
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .scale(tabScale)
                                .clip(RoundedCornerShape(24.dp))
                                .background(pillBg)
                                .springBounceClick { onSelect(tab) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (tab) {
                                AppTab.HOME -> AppleHomeIcon(selected = selected, tint = tint, size = 22.dp)
                                AppTab.LIBRARY -> AppleLibraryIcon(selected = selected, tint = tint, size = 22.dp)
                                AppTab.SEARCH -> SpotifySearchIcon(selected = selected, tint = tint, size = 21.dp)
                                AppTab.DOWNLOADS -> Icon(
                                    imageVector = if (selected) Icons.Filled.DownloadDone else Icons.Outlined.Download,
                                    contentDescription = shortLabel,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = shortLabel,
                                color = tint,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // 1:1 Spotify bottom nav bar (3 native tabs in Pure mode, 4 tabs when extras/offline enabled)
    val spotifyTabs = if (showExtras) {
        listOf(AppTab.HOME, AppTab.SEARCH, AppTab.LIBRARY, AppTab.DOWNLOADS)
    } else {
        listOf(AppTab.HOME, AppTab.SEARCH, AppTab.LIBRARY)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (env.hasWallpaper) {
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A0A0A).copy(alpha = 0.45f),
                            Color(0xFF0A0A0A).copy(alpha = 0.85f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            MeowtifyColors.Background.copy(alpha = 0.94f),
                            MeowtifyColors.BackgroundDeep
                        )
                    )
                }
            )
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(top = 8.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        spotifyTabs.forEach { tab ->
            val selected = tab == selectedTab
            val color = when {
                selected -> Color.White
                tab == AppTab.DOWNLOADS && isOffline -> MeowtifyColors.OfflineBannerAccent
                else -> MeowtifyColors.TextSecondary
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    when (tab) {
                        AppTab.HOME -> SpotifyHomeIcon(selected = selected, tint = color, size = 24.dp)
                        AppTab.SEARCH -> SpotifySearchIcon(selected = selected, tint = color, size = 24.dp)
                        AppTab.LIBRARY -> SpotifyLibraryIcon(selected = selected, tint = color, size = 24.dp)
                        AppTab.DOWNLOADS -> Icon(
                            imageVector = when {
                                hasActiveDownload -> Icons.Filled.Download
                                selected -> Icons.Filled.DownloadDone
                                else -> Icons.Outlined.Download
                            },
                            contentDescription = tab.label,
                            tint = color,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (tab == AppTab.DOWNLOADS && hasActiveDownload) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (tab == AppTab.LIBRARY) "Your Library" else tab.label,
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}
