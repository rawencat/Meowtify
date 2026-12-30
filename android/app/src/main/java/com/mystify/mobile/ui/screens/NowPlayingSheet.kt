package com.mystify.mobile.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mystify.mobile.data.CoverImageCache
import com.mystify.mobile.data.MystifyUiState
import com.mystify.mobile.data.RepeatMode as PlayerRepeatMode
import com.mystify.mobile.data.Track
import com.mystify.mobile.data.UiStyle
import com.mystify.mobile.ui.components.ArtworkBox
import com.mystify.mobile.ui.components.WordByWordLyricText
import com.mystify.mobile.ui.theme.LocalAccentColor
import com.mystify.mobile.ui.theme.LocalUiStyle
import com.mystify.mobile.ui.theme.MystifyColors

private enum class PlayerSubView { ART, LYRICS, QUEUE }

@Composable
fun NowPlayingSheet(
    state: MystifyUiState,
    track: Track,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit,
    onCycleEq: () -> Unit,
    onCycleSleepTimer: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val isAppleMusic = LocalUiStyle.current == UiStyle.APPLE_MUSIC
    val context = LocalContext.current

    var subView by remember { mutableStateOf(PlayerSubView.ART) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showTranslations by remember { mutableStateOf(true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    // Dynamic ambient color extracted from current album cover
    var extractedColor by remember(track.uri) { mutableIntStateOf(0xFF425565.toInt()) }
    LaunchedEffect(track.uri, track.artUrl) {
        val url = track.artUrl
        if (!url.isNullOrBlank()) {
            val bmp = CoverImageCache.getMemoryCached(url) ?: CoverImageCache.load(url)
            if (bmp != null) {
                extractedColor = CoverImageCache.extractDominantColor(bmp)
            }
        } else {
            extractedColor = (track.artColorStart or 0xFF000000L).toInt()
        }
    }

    // Animated artwork motion when song has a Canvas/animated artwork & is playing
    val hasAnimatedArt = !track.canvasUrl.isNullOrBlank() && state.player.isPlaying
    val motionScale = if (hasAnimatedArt) {
        val inf = rememberInfiniteTransition(label = "canvasMotion")
        val s by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(5500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "canvasScale"
        )
        s
    } else 1.0f

    val topBg = Color(extractedColor)
    val midBg = Color(
        red = (topBg.red * 0.62f).coerceIn(0f, 1f),
        green = (topBg.green * 0.62f).coerceIn(0f, 1f),
        blue = (topBg.blue * 0.62f).coerceIn(0f, 1f)
    )
    val bottomBg = Color(
        red = (topBg.red * 0.34f).coerceIn(0f, 1f),
        green = (topBg.green * 0.34f).coerceIn(0f, 1f),
        blue = (topBg.blue * 0.34f).coerceIn(0f, 1f)
    )

    BackHandler(enabled = subView != PlayerSubView.ART) {
        subView = PlayerSubView.ART
    }

    val displayPosMs = if (isDraggingSlider) dragPositionMs.toLong() else state.player.positionMs
    val durMs = track.durationMs.coerceAtLeast(1000L)
    val formatMs = { ms: Long ->
        val s = (ms / 1000).coerceAtLeast(0)
        "%d:%02d".format(s / 60, s % 60)
    }

    val activeLyricIndex = remember(track.lyrics, state.player.positionMs) {
        track.lyrics.indexOfLast { it.timeMs <= state.player.positionMs }.coerceAtLeast(0)
    }

    val shareTrack: () -> Unit = {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${track.title} — ${track.artistNames}")
        }
        runCatching { context.startActivity(Intent.createChooser(send, "Share track")) }
    }

    // Consume ALL touch & scroll events so playlists behind can NEVER scroll
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
            .pointerInput(Unit) { detectVerticalDragGestures { _, _ -> } }
            .background(
                Brush.verticalGradient(
                    colors = if (isAppleMusic) {
                        listOf(
                            topBg.copy(alpha = 0.96f),
                            midBg.copy(alpha = 0.95f),
                            Color(0xFF141118)
                        )
                    } else {
                        listOf(topBg, midBg, bottomBg)
                    }
                )
            )
    ) {
        if (isAppleMusic) {
            AppleMusic2026Player(
                state = state,
                track = track,
                subView = subView,
                showMoreMenu = showMoreMenu,
                showTranslations = showTranslations,
                activeLyricIndex = activeLyricIndex,
                displayPosMs = displayPosMs,
                durMs = durMs,
                motionScale = motionScale,
                hasAnimatedArt = hasAnimatedArt,
                accent = accent,
                formatMs = formatMs,
                onSetSubView = { subView = it },
                onSetMoreMenu = { showMoreMenu = it },
                onToggleTranslations = { showTranslations = !showTranslations },
                onDismiss = onDismiss,
                onTogglePlay = onTogglePlay,
                onSeekDrag = { isDraggingSlider = true; dragPositionMs = it },
                onSeekFinish = { onSeek(dragPositionMs.toLong()); isDraggingSlider = false },
                onSeek = onSeek,
                onSetVolume = onSetVolume,
                onPrev = onPrev,
                onNext = onNext,
                onToggleLike = onToggleLike,
                onToggleDownload = onToggleDownload,
                onCycleEq = onCycleEq,
                onShare = shareTrack,
                onPlayTrack = onPlayTrack,
                onRemoveFromQueue = onRemoveFromQueue,
                onUndoRemoveQueue = onUndoRemoveQueue
            )
        } else {
            SpotifyNormalPlayer(
                state = state,
                track = track,
                subView = subView,
                showMoreMenu = showMoreMenu,
                activeLyricIndex = activeLyricIndex,
                displayPosMs = displayPosMs,
                durMs = durMs,
                motionScale = motionScale,
                hasAnimatedArt = hasAnimatedArt,
                accent = accent,
                formatMs = formatMs,
                onSetSubView = { subView = it },
                onSetMoreMenu = { showMoreMenu = it },
                onDismiss = onDismiss,
                onTogglePlay = onTogglePlay,
                onSeekDrag = { isDraggingSlider = true; dragPositionMs = it },
                onSeekFinish = { onSeek(dragPositionMs.toLong()); isDraggingSlider = false },
                onSeek = onSeek,
                onPrev = onPrev,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleLike = onToggleLike,
                onToggleDownload = onToggleDownload,
                onCycleEq = onCycleEq,
                onCycleSleepTimer = onCycleSleepTimer,
                onShare = shareTrack,
                onPlayTrack = onPlayTrack,
                onRemoveFromQueue = onRemoveFromQueue,
                onUndoRemoveQueue = onUndoRemoveQueue
            )
        }
    }
}

@Composable
private fun SpotifyNormalPlayer(
    state: MystifyUiState,
    track: Track,
    subView: PlayerSubView,
    showMoreMenu: Boolean,
    activeLyricIndex: Int,
    displayPosMs: Long,
    durMs: Long,
    motionScale: Float,
    hasAnimatedArt: Boolean,
    accent: Color,
    formatMs: (Long) -> String,
    onSetSubView: (PlayerSubView) -> Unit,
    onSetMoreMenu: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekDrag: (Float) -> Unit,
    onSeekFinish: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onCycleEq: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onShare: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    val lyricsCardColor = Color(0xFF0B355B)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header: chevron | Playing from Playlist / Name | 3 dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (subView != PlayerSubView.ART) onSetSubView(PlayerSubView.ART) else onDismiss() },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (state.isOffline) "Playing from Offline" else "Playing from Playlist",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.5.sp
                )
                Text(
                    text = state.player.contextLabel.ifBlank { track.albumName.ifBlank { "Mystify" } },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { onSetMoreMenu(true) }, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { onSetMoreMenu(false) },
                    containerColor = MystifyColors.SurfaceElevated
                ) {
                    if (!track.isLocal) {
                        DropdownMenuItem(
                            text = { Text(if (track.downloaded) "Remove download" else "Download song", color = Color.White) },
                            onClick = { onSetMoreMenu(false); onToggleDownload() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Repeat: ${state.player.repeatMode.name}", color = Color.White) },
                        onClick = { onSetMoreMenu(false); onCycleRepeat() }
                    )
                    DropdownMenuItem(
                        text = { Text("Equalizer: ${state.player.eq.preset}", color = Color.White) },
                        onClick = { onSetMoreMenu(false); onCycleEq() }
                    )
                }
            }
        }

        // Center content: Artwork / Full Lyrics / Queue
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (subView) {
                PlayerSubView.ART -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .aspectRatio(1f)
                            .shadow(14.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        ArtworkBox(
                            colorStart = track.artColorStart,
                            colorEnd = track.artColorEnd,
                            size = 360.dp,
                            cornerRadius = 8.dp,
                            grayedOut = !state.canPlay(track),
                            artUrl = track.artUrl,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(motionScale)
                        )
                        if (hasAnimatedArt) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text("MOTION", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                            }
                        }
                    }
                }

                PlayerSubView.LYRICS -> FullLyricsPanel(
                    track = track,
                    positionMs = state.player.positionMs,
                    activeIndex = activeLyricIndex,
                    showTranslations = true,
                    cardColor = lyricsCardColor,
                    isGlass = false,
                    onSeek = onSeek
                )

                PlayerSubView.QUEUE -> QueuePanel(
                    state = state,
                    accent = accent,
                    isGlass = false,
                    onPlayTrack = onPlayTrack,
                    onRemoveFromQueue = onRemoveFromQueue,
                    onUndoRemoveQueue = onUndoRemoveQueue
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Track title + artist + green check circle
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artistNames, color = Color.White.copy(alpha = 0.72f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onToggleLike() },
                contentAlignment = Alignment.Center
            ) {
                if (track.liked) {
                    Box(
                        modifier = Modifier.size(26.dp).clip(CircleShape).background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Liked", tint = Color.Black, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = "Like", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
                }
            }
        }

        // Scrubber
        Slider(
            value = displayPosMs.toFloat().coerceIn(0f, durMs.toFloat()),
            onValueChange = onSeekDrag,
            onValueChangeFinished = onSeekFinish,
            valueRange = 0f..durMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier.fillMaxWidth().height(24.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(displayPosMs), color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
            Text(formatMs(durMs), color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
        }

        // 5-button transport row
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(CircleShape).clickable { onToggleShuffle() }.padding(6.dp)) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (state.player.shuffle) accent else Color.White.copy(alpha = 0.88f), modifier = Modifier.size(23.dp))
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (state.player.shuffle) accent else Color.Transparent))
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(46.dp)) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Prev", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(40.dp))
            }
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White).clickable { onTogglePlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (state.player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = "Play/Pause", tint = Color.Black, modifier = Modifier.size(34.dp))
            }
            IconButton(onClick = onNext, modifier = Modifier.size(46.dp)) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(40.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(CircleShape).clickable { onCycleSleepTimer() }.padding(6.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = "Timer", tint = if (state.player.sleepTimerMinutes > 0) accent else Color.White.copy(alpha = 0.88f), modifier = Modifier.size(23.dp))
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (state.player.sleepTimerMinutes > 0) accent else Color.Transparent))
            }
        }

        // Bottom utility icons
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCycleEq, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.DevicesOther, contentDescription = "EQ", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = { onSetSubView(if (subView == PlayerSubView.QUEUE) PlayerSubView.ART else PlayerSubView.QUEUE) },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = if (subView == PlayerSubView.QUEUE) accent else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
            }
        }

        Spacer(Modifier.height(6.dp))

        // 4-paragraph live WORD-BY-WORD Lyrics preview card with progressive gradient!
        Surface(
            color = lyricsCardColor,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSetSubView(if (subView == PlayerSubView.LYRICS) PlayerSubView.ART else PlayerSubView.LYRICS) }
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = if (subView == PlayerSubView.LYRICS) "Back to artwork" else "Lyrics preview",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (subView != PlayerSubView.LYRICS && track.lyrics.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val start = (activeLyricIndex - 1).coerceAtLeast(0)
                    val window = track.lyrics.subList(start, (start + 4).coerceAtMost(track.lyrics.size))
                    window.forEachIndexed { offset, line ->
                        val realIdx = start + offset
                        val nextMs = track.lyrics.getOrNull(realIdx + 1)?.timeMs ?: (line.timeMs + 4_000L)
                        WordByWordLyricText(
                            line = line,
                            positionMs = state.player.positionMs,
                            nextLineMs = nextMs,
                            isActive = realIdx == activeLyricIndex,
                            isPast = realIdx < activeLyricIndex,
                            fontSize = 15.5.sp,
                            fontWeight = if (realIdx == activeLyricIndex) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun AppleMusic2026Player(
    state: MystifyUiState,
    track: Track,
    subView: PlayerSubView,
    showMoreMenu: Boolean,
    showTranslations: Boolean,
    activeLyricIndex: Int,
    displayPosMs: Long,
    durMs: Long,
    motionScale: Float,
    hasAnimatedArt: Boolean,
    accent: Color,
    formatMs: (Long) -> String,
    onSetSubView: (PlayerSubView) -> Unit,
    onSetMoreMenu: (Boolean) -> Unit,
    onToggleTranslations: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekDrag: (Float) -> Unit,
    onSeekFinish: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onCycleEq: () -> Unit,
    onShare: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Apple Music drag handle pill
        Box(
            modifier = Modifier
                .padding(top = 8.dp, bottom = 10.dp)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.4f))
                .clickable { onDismiss() }
        )

        if (subView == PlayerSubView.ART) {
            Spacer(Modifier.height(6.dp))
            // Large rounded floating art with breathing motion if animated art exists
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .shadow(28.dp, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            ) {
                ArtworkBox(
                    colorStart = track.artColorStart,
                    colorEnd = track.artColorEnd,
                    size = 380.dp,
                    cornerRadius = 16.dp,
                    grayedOut = !state.canPlay(track),
                    artUrl = track.artUrl,
                    modifier = Modifier.fillMaxSize().scale(motionScale)
                )
            }
            Spacer(Modifier.height(24.dp))
            // Left-aligned title/artist + Favorite Star + frosted "..." pill
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artistNames, color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorite",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Box {
                    IconButton(
                        onClick = { onSetMoreMenu(true) },
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Filled.MoreHoriz, contentDescription = "More", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    // Frosted glass Apple Music 2026 dropdown menu (Image 2)
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { onSetMoreMenu(false) },
                        containerColor = Color(0xE628222F)
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (track.liked) "Unfavourite" else "Favourite", color = Color.White) },
                            leadingIcon = { Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, null, tint = Color.White) },
                            onClick = { onSetMoreMenu(false); onToggleLike() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Song…", color = Color.White) },
                            leadingIcon = { Icon(Icons.Filled.Share, null, tint = Color.White) },
                            onClick = { onSetMoreMenu(false); onShare() }
                        )
                        DropdownMenuItem(
                            text = { Text("Lyrics View", color = Color.White) },
                            leadingIcon = { Icon(Icons.Filled.FormatQuote, null, tint = Color.White) },
                            onClick = { onSetMoreMenu(false); onSetSubView(PlayerSubView.LYRICS) }
                        )
                        DropdownMenuItem(
                            text = { Text("Equalizer: ${state.player.eq.preset}", color = Color.White) },
                            leadingIcon = { Icon(Icons.Filled.DevicesOther, null, tint = Color.White) },
                            onClick = { onSetMoreMenu(false); onCycleEq() }
                        )
                        if (!track.isLocal) {
                            DropdownMenuItem(
                                text = { Text(if (track.downloaded) "Remove Download" else "Download Song", color = if (track.downloaded) MystifyColors.Danger else Color.White) },
                                leadingIcon = { Icon(if (track.downloaded) Icons.Filled.DeleteOutline else Icons.Filled.ArrowDownward, null, tint = if (track.downloaded) MystifyColors.Danger else Color.White) },
                                onClick = { onSetMoreMenu(false); onToggleDownload() }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        } else {
            // Compact mini header matching Apple Music 2026 Lyrics view (Images 3 & 4)
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                ArtworkBox(
                    colorStart = track.artColorStart,
                    colorEnd = track.artColorEnd,
                    size = 46.dp,
                    cornerRadius = 8.dp,
                    artUrl = track.artUrl
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artistNames, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onToggleLike, modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                    Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                if (subView == PlayerSubView.LYRICS) {
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onToggleTranslations, modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                        Icon(Icons.Filled.Translate, null, tint = if (showTranslations) Color.White else Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (subView) {
                    PlayerSubView.LYRICS -> FullLyricsPanel(
                        track = track,
                        positionMs = state.player.positionMs,
                        activeIndex = activeLyricIndex,
                        showTranslations = showTranslations,
                        cardColor = Color.Transparent,
                        isGlass = true,
                        onSeek = onSeek
                    )
                    PlayerSubView.QUEUE -> QueuePanel(
                        state = state,
                        accent = accent,
                        isGlass = true,
                        onPlayTrack = onPlayTrack,
                        onRemoveFromQueue = onRemoveFromQueue,
                        onUndoRemoveQueue = onUndoRemoveQueue
                    )
                    else -> {}
                }
            }
        }

        // Apple Music thin scrubber with elapsed and "-remaining"
        Slider(
            value = displayPosMs.toFloat().coerceIn(0f, durMs.toFloat()),
            onValueChange = onSeekDrag,
            onValueChangeFinished = onSeekFinish,
            valueRange = 0f..durMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.White.copy(alpha = 0.88f),
                inactiveTrackColor = Color.White.copy(alpha = 0.24f)
            ),
            modifier = Modifier.fillMaxWidth().height(20.dp)
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(displayPosMs), color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
            if (hasAnimatedArt) {
                Text("Motion Art", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
            }
            Text("-${formatMs((durMs - displayPosMs).coerceAtLeast(0))}", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
        }

        Spacer(Modifier.height(8.dp))

        // Apple Music bold centered transport row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrev, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.FastRewind, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(40.dp))
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(66.dp)) {
                Icon(
                    imageVector = if (state.player.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(52.dp)
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                Icon(Icons.Filled.FastForward, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(40.dp))
            }
        }

        Spacer(Modifier.height(6.dp))

        // Apple Music Volume slider with speaker icons
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
            Slider(
                value = state.player.volume,
                onValueChange = onSetVolume,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.Transparent,
                    activeTrackColor = Color.White.copy(alpha = 0.85f),
                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                ),
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(20.dp)
            )
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(18.dp))
        }

        Spacer(Modifier.height(10.dp))

        // Bottom 3 Apple Music glass icons: Lyrics | Output/EQ | Queue
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (subView == PlayerSubView.LYRICS) Color.White.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onSetSubView(if (subView == PlayerSubView.LYRICS) PlayerSubView.ART else PlayerSubView.LYRICS) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.FormatQuote, contentDescription = "Lyrics", tint = if (subView == PlayerSubView.LYRICS) Color.White else Color.White.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
            }
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { onCycleEq() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.DevicesOther, contentDescription = "Audio & EQ", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (subView == PlayerSubView.QUEUE) Color.White.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onSetSubView(if (subView == PlayerSubView.QUEUE) PlayerSubView.ART else PlayerSubView.QUEUE) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = if (subView == PlayerSubView.QUEUE) Color.White else Color.White.copy(alpha = 0.72f), modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun FullLyricsPanel(
    track: Track,
    positionMs: Long,
    activeIndex: Int,
    showTranslations: Boolean,
    cardColor: Color,
    isGlass: Boolean,
    onSeek: (Long) -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex > 0) {
            runCatching { listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0)) }
        }
    }

    Surface(
        color = if (isGlass) Color.Transparent else cardColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp)
    ) {
        if (track.lyrics.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text("No synced lyrics available for this song.", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(horizontal = if (isGlass) 4.dp else 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                itemsIndexed(track.lyrics) { index, line ->
                    val nextTime = track.lyrics.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 4_000L)
                    val isActive = index == activeIndex
                    val isPast = index < activeIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeek(line.timeMs) }
                            .alpha(if (isActive) 1f else if (isPast) 0.58f else 0.42f)
                    ) {
                        WordByWordLyricText(
                            line = line,
                            positionMs = positionMs,
                            nextLineMs = nextTime,
                            isActive = isActive,
                            isPast = isPast,
                            fontSize = if (isGlass) 26.sp else 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (showTranslations && !line.backgroundWords.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = line.backgroundWords,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (showTranslations && !line.translation.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = line.translation,
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(
    state: MystifyUiState,
    accent: Color,
    isGlass: Boolean,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    Surface(
        color = if (isGlass) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.35f),
        shape = RoundedCornerShape(16.dp),
        border = if (isGlass) BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)) else null,
        modifier = Modifier.fillMaxSize().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Up Next (${state.player.queueUris.size})", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (state.player.lastRemovedQueue != null) {
                    Surface(color = accent, shape = RoundedCornerShape(8.dp), modifier = Modifier.clickable { onUndoRemoveQueue() }) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Undo", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(state.player.queueUris) { idx, uri ->
                    val qt = state.tracks[uri] ?: return@itemsIndexed
                    val grayed = !state.canPlay(qt)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPlayTrack(qt) }
                            .padding(6.dp)
                            .alpha(if (grayed) 0.5f else 1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkBox(colorStart = qt.artColorStart, colorEnd = qt.artColorEnd, size = 42.dp, cornerRadius = 6.dp, grayedOut = grayed, artUrl = qt.artUrl)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(qt.title, color = if (grayed) MystifyColors.OfflineGrayText else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (grayed) "${qt.artistNames} • Not downloaded" else qt.artistNames, color = if (grayed) MystifyColors.OfflineGraySubtext else Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1)
                        }
                        IconButton(onClick = { onRemoveFromQueue(idx) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove", tint = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }
    }
}
