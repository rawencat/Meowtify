package com.mystify.mobile.ui.components

import android.graphics.Bitmap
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import com.mystify.mobile.data.AppTab
import com.mystify.mobile.data.CollectionKind
import com.mystify.mobile.data.CoverImageCache
import com.mystify.mobile.data.LyricLine
import com.mystify.mobile.data.Track
import com.mystify.mobile.data.UiStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.LocalUiStyle
import com.mystify.mobile.ui.theme.LocalUiTokens
import com.mystify.mobile.ui.theme.MystifyColors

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
        if (!avatarUrl.isNullOrBlank() && bitmap == null) {
            bitmap = CoverImageCache.load(avatarUrl)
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

/**
 * Renders a lyric line with progressive word-by-word highlight and smooth sweeping gradient.
 * Uses real syllable timings when available, falling back to smooth linear sweep across the line.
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
    modifier: Modifier = Modifier
) {
    if (!isActive) {
        Text(
            text = line.text,
            color = if (isPast) Color.White.copy(alpha = 0.56f) else Color.White.copy(alpha = 0.34f),
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    val lineEnd = (line.endMs ?: nextLineMs).coerceAtLeast(line.timeMs + 600L)
    val lineProgress = ((positionMs - line.timeMs).toFloat() / (lineEnd - line.timeMs).toFloat()).coerceIn(0f, 1f)

    if (line.syllables.isNotEmpty()) {
        val utf8 = line.text.toByteArray(Charsets.UTF_8)
        val styled = buildAnnotatedString {
            line.syllables.forEachIndexed { idx, syl ->
                val startByte = syl.startByte.coerceIn(0, utf8.size)
                val endByte = (line.syllables.getOrNull(idx + 1)?.startByte ?: utf8.size).coerceIn(startByte, utf8.size)
                val chunk = String(utf8, startByte, endByte - startByte, Charsets.UTF_8)
                val sylEnd = syl.endMs ?: line.syllables.getOrNull(idx + 1)?.startMs ?: lineEnd
                val color = when {
                    positionMs >= sylEnd -> Color.White
                    positionMs >= syl.startMs -> Color.White.copy(alpha = 0.92f)
                    else -> Color.White.copy(alpha = 0.38f)
                }
                withStyle(SpanStyle(color = color)) {
                    append(chunk)
                }
            }
        }
        Text(
            text = styled,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
    } else {
        val split = lineProgress.coerceIn(0.05f, 0.99f)
        val brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.White,
                split to Color.White,
                (split + 0.14f).coerceAtMost(1f) to Color.White.copy(alpha = 0.38f),
                1f to Color.White.copy(alpha = 0.34f)
            ),
            start = Offset.Zero,
            end = Offset(900f, 0f)
        )
        Text(
            text = line.text,
            style = TextStyle(brush = brush, fontSize = fontSize, fontWeight = fontWeight),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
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
        if (!artUrl.isNullOrBlank() && bitmap == null) {
            bitmap = CoverImageCache.load(artUrl)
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
        color = MystifyColors.OfflineBannerBg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = MystifyColors.OfflineBannerAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isForced) "Offline Mode (manual)" else "You're offline",
                    color = MystifyColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Showing $downloadedCount of $totalCount songs downloaded • Unsaved tracks are gray",
                    color = MystifyColors.OfflineBannerAccent.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Manage",
                color = MystifyColors.OfflineBannerAccent,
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
        else -> MystifyColors.SurfaceElevated
    }
    val fgColor = when {
        allDownloaded -> accent
        isOffline && noneDownloaded -> MystifyColors.OfflineGrayText
        else -> MystifyColors.TextSecondary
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
    showArt: Boolean = true,
    onPlay: () -> Unit,
    onToggleDownload: () -> Unit,
    onToggleLike: () -> Unit
) {
    val accent = LocalAccentColor.current
    val isAvailable = !isOffline || track.downloaded || track.isLocal
    val isGrayed = !isAvailable

    val titleColor = when {
        isGrayed -> MystifyColors.OfflineGrayText
        isCurrent -> accent
        else -> MystifyColors.TextPrimary
    }
    val subtitleColor = when {
        isGrayed -> MystifyColors.OfflineGraySubtext
        else -> MystifyColors.TextSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                cornerRadius = 4.dp,
                grayedOut = isGrayed,
                artUrl = track.artUrl
            )
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    track.downloaded || track.isLocal -> {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (isGrayed) MystifyColors.OfflineGrayBadge else accent),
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
                            tint = MystifyColors.OfflineGraySubtext,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                }
                Text(
                    text = if (isGrayed) {
                        "${track.artistNames} • Not downloaded"
                    } else {
                        "${track.artistNames} • ${track.durationFormatted()}"
                    },
                    color = subtitleColor,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!track.isLocal) {
            IconButton(
                onClick = onToggleDownload,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = if (track.downloaded) Icons.Filled.CheckCircle else Icons.Filled.ArrowDownward,
                    contentDescription = if (track.downloaded) "Remove download" else "Download track",
                    tint = when {
                        track.downloaded -> accent
                        isGrayed -> MystifyColors.OfflineGrayBadge
                        else -> MystifyColors.TextSecondary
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
                    isGrayed -> MystifyColors.OfflineGrayBadge
                    track.liked -> accent
                    else -> MystifyColors.TextSecondary
                },
                modifier = Modifier.size(19.dp)
            )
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
    val isGlass = tokens.style == UiStyle.APPLE_MUSIC
    val isTidal = tokens.style == UiStyle.TIDAL
    val tintBg = when {
        isTidal -> Color(0xFF0A0A0C)
        isGlass -> Color(0xCC242428)
        else -> Color(track.artColorEnd).copy(alpha = 0.95f)
    }
    val unavailable = isOffline && !track.downloaded && !track.isLocal
    var offsetX by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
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
            .clip(RoundedCornerShape(tokens.miniPlayerRadius))
            .clickable { onOpenNowPlaying() },
        shape = RoundedCornerShape(tokens.miniPlayerRadius),
        border = if (isGlass) BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)) else null,
        color = if (unavailable) MystifyColors.SurfaceElevated else tintBg,
        tonalElevation = if (isGlass) 10.dp else 4.dp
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
                        color = if (unavailable) MystifyColors.OfflineGrayText else Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (unavailable) "${track.artistNames} • Offline unavailable" else track.artistNames,
                        color = if (unavailable) MystifyColors.OfflineGraySubtext else Color.White.copy(alpha = 0.78f),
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
                            .clickable { onTogglePlay() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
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
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (unavailable) MystifyColors.OfflineGrayText else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = if (unavailable) MystifyColors.OfflineGrayBadge else Color.White,
                trackColor = Color.White.copy(alpha = 0.2f)
            )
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
    val isApple = tokens.isFloatingNav

    if (tokens.isTidalNav) {
        // 1:1 TIDAL pure black 4-icon bottom nav bar with dark rounded active pill (imgs 1-5)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val icon = when (tab) {
                    AppTab.HOME -> Icons.Outlined.Home
                    AppTab.DOWNLOADS -> Icons.Outlined.Download
                    AppTab.SEARCH -> Icons.Outlined.Search
                    AppTab.LIBRARY -> Icons.Outlined.LibraryMusic
                }
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) tokens.navActivePill else Color.Transparent)
                        .clickable { onSelect(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) Color.White else tokens.navInactiveFg,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
        return
    }

    if (isApple) {
        // Apple Music iOS 26 floating Liquid Glass tab pill (Image 5)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(horizontal = 22.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color(0xCC1E1E22),
                shape = RoundedCornerShape(32.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                tonalElevation = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        val icon = when (tab) {
                            AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                            AppTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                            AppTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                            AppTab.DOWNLOADS -> if (selected) Icons.Filled.DownloadDone else Icons.Outlined.Download
                        }
                        val shortLabel = when (tab) {
                            AppTab.LIBRARY -> "Library"
                            else -> tab.label
                        }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onSelect(tab) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = shortLabel,
                                tint = if (selected) accent else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = shortLabel,
                                color = if (selected) accent else Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MystifyColors.Background.copy(alpha = 0.94f),
                        MystifyColors.BackgroundDeep
                    )
                )
            )
            .navigationBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(top = 6.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                AppTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                AppTab.LIBRARY -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                AppTab.DOWNLOADS -> when {
                    hasActiveDownload -> Icons.Filled.Download
                    selected -> Icons.Filled.DownloadDone
                    else -> Icons.Outlined.Download
                }
            }
            val color = when {
                selected -> Color.White
                tab == AppTab.DOWNLOADS && isOffline -> MystifyColors.OfflineBannerAccent
                else -> MystifyColors.TextSecondary
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = color,
                        modifier = Modifier.size(24.dp)
                    )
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
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = color,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
