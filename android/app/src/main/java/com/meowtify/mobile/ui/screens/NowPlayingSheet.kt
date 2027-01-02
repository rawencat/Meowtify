package com.meowtify.mobile.ui.screens

import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DevicesOther
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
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
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meowtify.mobile.data.ConnectDevice
import com.meowtify.mobile.data.CoverImageCache
import com.meowtify.mobile.data.DspPreset
import com.meowtify.mobile.data.EqConfig
import com.meowtify.mobile.data.MeowtifyUiState
import com.meowtify.mobile.data.RepeatMode as PlayerRepeatMode
import com.meowtify.mobile.data.Track
import com.meowtify.mobile.data.UiStyle
import com.meowtify.mobile.ui.components.AnimatedCanvasArtwork
import com.meowtify.mobile.ui.components.AppleAirPlayIcon
import com.meowtify.mobile.ui.components.AppleFastForwardIcon
import com.meowtify.mobile.ui.components.AppleFastRewindIcon
import com.meowtify.mobile.ui.components.AppleLyricsBubbleIcon
import com.meowtify.mobile.ui.components.ApplePauseIcon
import com.meowtify.mobile.ui.components.ApplePlayIcon
import com.meowtify.mobile.ui.components.AppleQueueIcon
import com.meowtify.mobile.ui.components.ArtworkBox
import com.meowtify.mobile.ui.components.InstrumentalDots
import com.meowtify.mobile.ui.components.LiquidGlassAmbientBackground
import com.meowtify.mobile.ui.components.LyricCardShareModal
import com.meowtify.mobile.ui.components.ProfileAvatar
import com.meowtify.mobile.ui.components.SpotifyDevicesIcon
import com.meowtify.mobile.ui.components.SpotifyQueueIcon
import com.meowtify.mobile.ui.components.SpotifyShareIcon
import com.meowtify.mobile.ui.components.SpotifyShuffleIcon
import com.meowtify.mobile.ui.components.TidalLinesQueueIcon
import com.meowtify.mobile.ui.components.TidalMicIcon
import com.meowtify.mobile.ui.components.TidalSkipIcon
import com.meowtify.mobile.ui.components.TidalSparklesIcon
import com.meowtify.mobile.ui.components.WordByWordLyricText
import com.meowtify.mobile.ui.components.liquidGlassCard
import com.meowtify.mobile.ui.components.springBounceClick
import com.meowtify.mobile.ui.screens.modals.ConnectDevicesModal
import com.meowtify.mobile.ui.screens.modals.SleepTimerModal
import com.meowtify.mobile.ui.theme.LocalAccentColor
import com.meowtify.mobile.ui.theme.LocalUiEnv
import com.meowtify.mobile.ui.theme.LocalUiStyle
import com.meowtify.mobile.ui.theme.MeowtifyColors

private enum class PlayerSubView { ART, LYRICS, QUEUE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingSheet(
    state: MeowtifyUiState,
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
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepEndOfTrack: () -> Unit = {},
    onRefreshDevices: () -> Unit = {},
    onSelectDevice: (ConnectDevice) -> Unit = {},
    onSetPitch: (Float) -> Unit = {},
    onSetSpeed: (Float) -> Unit = {},
    onSetLinkPitchSpeed: (Boolean) -> Unit = {},
    onToggleEffectFlag: (Int) -> Unit = {},
    onSetReverbMix: (Float) -> Unit = {},
    onSetRotation8d: (Float) -> Unit = {},
    onApplyDspPreset: (DspPreset, Boolean) -> Unit = { _, _ -> },
    onSetEffect: (Int) -> Unit = {},
    onResetSpeedPitch: () -> Unit = {}
) {
    val accent = LocalAccentColor.current
    val uiStyle = LocalUiStyle.current
    val isAppleMusic = uiStyle == UiStyle.APPLE_MUSIC
    val isTidal = uiStyle == UiStyle.TIDAL
    val context = LocalContext.current

    var subView by remember { mutableStateOf(PlayerSubView.ART) }
    var showMoreModal by remember { mutableStateOf(false) }
    var showFxModal by remember { mutableStateOf(false) }
    var showTimerModal by remember { mutableStateOf(false) }
    var showDevicesModal by remember { mutableStateOf(false) }
    var showLyricShareModal by remember { mutableStateOf(false) }
    var showTranslations by remember { mutableStateOf(true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    // Dynamic ambient color extracted from album cover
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

    val topBg = Color(extractedColor)
    val midBg = Color(
        red = (topBg.red * 0.56f).coerceIn(0f, 1f),
        green = (topBg.green * 0.56f).coerceIn(0f, 1f),
        blue = (topBg.blue * 0.56f).coerceIn(0f, 1f)
    )
    val bottomBg = Color(
        red = (topBg.red * 0.25f).coerceIn(0f, 1f),
        green = (topBg.green * 0.25f).coerceIn(0f, 1f),
        blue = (topBg.blue * 0.25f).coerceIn(0f, 1f)
    )

    // Authentic Apple Music play/pause scale bounce on artwork
    val artworkScale by animateFloatAsState(
        targetValue = if (isAppleMusic && !state.player.isPlaying) 0.86f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "artScale"
    )

    BackHandler(enabled = showLyricShareModal || showMoreModal || showFxModal || showTimerModal || showDevicesModal || subView != PlayerSubView.ART) {
        when {
            showLyricShareModal -> showLyricShareModal = false
            showFxModal -> showFxModal = false
            showMoreModal -> showMoreModal = false
            showTimerModal -> showTimerModal = false
            showDevicesModal -> showDevicesModal = false
            else -> subView = PlayerSubView.ART
        }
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
                if (isAppleMusic) {
                    Brush.verticalGradient(colors = listOf(Color(0xFF0A090D), Color(0xFF0A090D)))
                } else {
                    Brush.verticalGradient(colors = listOf(topBg, midBg, bottomBg))
                }
            )
    ) {
        if (state.lyricsLiquidBg && (isAppleMusic || subView == PlayerSubView.LYRICS)) {
            LiquidGlassAmbientBackground(
                primaryColor = topBg,
                isPlaying = state.player.isPlaying,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (isTidal) {
            TidalNowPlayingPlayer(
                state = state,
                track = track,
                subView = subView,
                activeLyricIndex = activeLyricIndex,
                displayPosMs = displayPosMs,
                durMs = durMs,
                accent = accent,
                formatMs = formatMs,
                onSetSubView = { subView = it },
                onOpenMoreModal = { showMoreModal = true },
                onOpenFxModal = { showFxModal = true },
                onOpenDevicesModal = {
                    onRefreshDevices()
                    showDevicesModal = true
                },
                onTogglePlay = onTogglePlay,
                onSeekDrag = { isDraggingSlider = true; dragPositionMs = it },
                onSeekFinish = { onSeek(dragPositionMs.toLong()); isDraggingSlider = false },
                onSeek = onSeek,
                onPrev = onPrev,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onCycleRepeat = onCycleRepeat,
                onToggleLike = onToggleLike,
                onPlayTrack = onPlayTrack,
                onRemoveFromQueue = onRemoveFromQueue,
                onUndoRemoveQueue = onUndoRemoveQueue
            )
        } else if (isAppleMusic) {
            AppleMusic2026Player(
                state = state,
                track = track,
                subView = subView,
                showTranslations = showTranslations,
                activeLyricIndex = activeLyricIndex,
                displayPosMs = displayPosMs,
                durMs = durMs,
                artworkScale = artworkScale,
                accent = accent,
                formatMs = formatMs,
                onSetSubView = { subView = it },
                onOpenMoreModal = { showMoreModal = true },
                onOpenFxModal = { showFxModal = true },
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
                onCycleEq = {
                    onRefreshDevices()
                    showDevicesModal = true
                },
                onPlayTrack = onPlayTrack,
                onRemoveFromQueue = onRemoveFromQueue,
                onUndoRemoveQueue = onUndoRemoveQueue
            )
        } else {
            SpotifyNormalPlayer(
                state = state,
                track = track,
                subView = subView,
                activeLyricIndex = activeLyricIndex,
                displayPosMs = displayPosMs,
                durMs = durMs,
                accent = accent,
                formatMs = formatMs,
                onSetSubView = { subView = it },
                onOpenMoreModal = { showMoreModal = true },
                onOpenFxModal = { showFxModal = true },
                onDismiss = onDismiss,
                onTogglePlay = onTogglePlay,
                onSeekDrag = { isDraggingSlider = true; dragPositionMs = it },
                onSeekFinish = { onSeek(dragPositionMs.toLong()); isDraggingSlider = false },
                onSeek = onSeek,
                onPrev = onPrev,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onCycleSleepTimer = { showTimerModal = true },
                onToggleLike = onToggleLike,
                onCycleEq = {
                    onRefreshDevices()
                    showDevicesModal = true
                },
                onShare = shareTrack,
                onPlayTrack = onPlayTrack,
                onRemoveFromQueue = onRemoveFromQueue,
                onUndoRemoveQueue = onUndoRemoveQueue
            )
        }

        // Sleep Timer Modal Bottom Sheet
        if (showTimerModal) {
            SleepTimerModal(
                currentMinutes = state.player.sleepTimerMinutes,
                sleepEndOfTrack = state.player.sleepEndOfTrack,
                onSelectMinutes = onSetSleepTimerMinutes,
                onSelectEndOfTrack = onSetSleepEndOfTrack,
                onDismiss = { showTimerModal = false }
            )
        }

        // Spotify Connect Devices Modal Bottom Sheet
        if (showDevicesModal) {
            ConnectDevicesModal(
                devices = state.connectDevices,
                isLoading = state.isLoadingDevices,
                onRefresh = onRefreshDevices,
                onSelectDevice = onSelectDevice,
                onDismiss = { showDevicesModal = false }
            )
        }

        // Lyric Card PNG Screenshot / Export Modal (styled to active theme)
        if (showLyricShareModal) {
            LyricCardShareModal(
                track = track,
                uiStyle = uiStyle,
                activeLyricIndex = activeLyricIndex,
                dominantColor = topBg,
                formatLabel = state.player.formatLabel,
                onDismiss = { showLyricShareModal = false }
            )
        }

        // Dedicated quick Speed, Presets & Multi-FX bottom sheet
        if (showFxModal) {
            val fxSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showFxModal = false },
                sheetState = fxSheetState,
                containerColor = if (isAppleMusic) Color(0xF51C1C22) else Color(0xFF18181A),
                contentColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                var combineMode by remember { mutableStateOf(false) }
                val eq = state.player.eq
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Speed, null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Speed, Presets & FX", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(
                            "Reset",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onResetSpeedPitch() }.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    EqConfig.DSP_PRESETS.chunked(4).forEach { rowPresets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            rowPresets.forEach { preset ->
                                val sel = kotlin.math.abs(eq.speed - preset.speed) < 0.025f &&
                                    eq.linkPitchSpeed == preset.linkPitchSpeed &&
                                    (if (preset.id == "normal") eq.effectMask == 0 else (eq.effectMask and preset.addMask) == preset.addMask)
                                Surface(
                                    color = if (sel) accent else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).clickable { onApplyDspPreset(preset, combineMode && preset.id != "normal") }
                                ) {
                                    Text(
                                        preset.label,
                                        color = if (sel) Color.Black else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = if (eq.linkPitchSpeed) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, if (eq.linkPitchSpeed) accent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.weight(1f).clickable { onSetLinkPitchSpeed(!eq.linkPitchSpeed) }
                        ) {
                            Text(if (eq.linkPitchSpeed) "Vinyl Link: ON" else "Vinyl Link: OFF", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp))
                        }
                        Surface(
                            color = if (combineMode) accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, if (combineMode) accent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.weight(1f).clickable { combineMode = !combineMode }
                        ) {
                            Text(if (combineMode) "Combine FX: ON" else "Replace FX", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Speed", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, modifier = Modifier.width(52.dp))
                        ThinScrubBar(
                            value = eq.speed,
                            valueRange = 0.5f..2.0f,
                            onValueChange = onSetSpeed,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            trackHeight = 4.dp,
                            thumbSize = 13.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("%.2fx".format(eq.speed), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Pitch", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, modifier = Modifier.width(52.dp))
                        ThinScrubBar(
                            value = eq.pitchSemitones,
                            valueRange = -12f..12f,
                            onValueChange = onSetPitch,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                            trackHeight = 4.dp,
                            thumbSize = 13.dp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("%+.1fst".format(eq.pitchSemitones), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
                    }
                    if (eq.hasEffect(EqConfig.FX_REVERB)) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Reverb", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, modifier = Modifier.width(52.dp))
                            ThinScrubBar(
                                value = eq.reverbMix,
                                valueRange = 0f..0.75f,
                                onValueChange = onSetReverbMix,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                trackHeight = 4.dp,
                                thumbSize = 13.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("${(eq.reverbMix * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
                        }
                    }
                    if (eq.hasEffect(EqConfig.FX_8D)) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("8D Spin", color = Color.White.copy(alpha = 0.78f), fontSize = 12.5.sp, modifier = Modifier.width(52.dp))
                            ThinScrubBar(
                                value = eq.rotation8dSecs,
                                valueRange = 4f..16f,
                                onValueChange = onSetRotation8d,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                                trackHeight = 4.dp,
                                thumbSize = 13.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("%.1fs".format(eq.rotation8dSecs), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Combine Effects", color = Color.White.copy(alpha = 0.75f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    EqConfig.EFFECT_FLAGS.chunked(4).forEach { rowFx ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                            rowFx.forEach { (flag, fxName) ->
                                val sel = eq.hasEffect(flag)
                                Surface(
                                    color = if (sel) accent else Color.White.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f).clickable { onToggleEffectFlag(flag) }
                                ) {
                                    Text(
                                        fxName,
                                        color = if (sel) Color.Black else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real Modal Bottom Sheet for the 3-dots menu (with Speed, Pitch, Effects, Actions)
        if (showMoreModal) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showMoreModal = false },
                sheetState = sheetState,
                containerColor = if (isAppleMusic) Color(0xF51C1C22) else Color(0xFF1E1E1E),
                contentColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                TrackOptionsModalContent(
                    state = state,
                    track = track,
                    accent = accent,
                    onClose = { showMoreModal = false },
                    onToggleLike = onToggleLike,
                    onToggleDownload = onToggleDownload,
                    onShare = shareTrack,
                    onOpenLyrics = {
                        showMoreModal = false
                        subView = PlayerSubView.LYRICS
                    },
                    onShareLyricCard = {
                        showMoreModal = false
                        showLyricShareModal = true
                    },
                    onCycleRepeat = onCycleRepeat,
                    onToggleShuffle = onToggleShuffle,
                    onCycleEq = onCycleEq,
                    onCycleSleepTimer = {
                        showMoreModal = false
                        showTimerModal = true
                    },
                    onSetPitch = onSetPitch,
                    onSetSpeed = onSetSpeed,
                    onSetLinkPitchSpeed = onSetLinkPitchSpeed,
                    onToggleEffectFlag = onToggleEffectFlag,
                    onSetReverbMix = onSetReverbMix,
                    onSetRotation8d = onSetRotation8d,
                    onApplyDspPreset = onApplyDspPreset,
                    onSetEffect = onSetEffect,
                    onResetSpeedPitch = onResetSpeedPitch
                )
            }
        }
    }
}

@Composable
private fun TrackOptionsModalContent(
    state: MeowtifyUiState,
    track: Track,
    accent: Color,
    onClose: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenLyrics: () -> Unit,
    onShareLyricCard: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleEq: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSetPitch: (Float) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetLinkPitchSpeed: (Boolean) -> Unit,
    onToggleEffectFlag: (Int) -> Unit,
    onSetReverbMix: (Float) -> Unit,
    onSetRotation8d: (Float) -> Unit,
    onApplyDspPreset: (DspPreset, Boolean) -> Unit,
    onSetEffect: (Int) -> Unit,
    onResetSpeedPitch: () -> Unit
) {
    val eq = state.player.eq
    var combineMode by remember { mutableStateOf(true) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        // Track header inside modal
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
            ArtworkBox(
                colorStart = track.artColorStart,
                colorEnd = track.artColorEnd,
                size = 52.dp,
                cornerRadius = 10.dp,
                artUrl = track.artUrl
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artistNames, color = Color.White.copy(alpha = 0.68f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        // Quick 2-column Favorite + Share pill cards (matching Image 2 Apple Music sheet!)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).clickable { onToggleLike(); onClose() }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, null, tint = if (track.liked) accent else Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(if (track.liked) "Favourited" else "Favourite", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).clickable { onShare(); onClose() }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Share, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(4.dp))
                    Text("Share", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Live Speed, Pitch & Combinable Multi-FX Studio directly inside Now Playing modal
        Surface(
            color = Color.White.copy(alpha = 0.07f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.10f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Speed, null, tint = accent, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed & FX", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (eq.linkPitchSpeed) "Vinyl sync · pitch follows speed" else "Independent · pitch & speed separate",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable { onResetSpeedPitch() }
                    ) {
                        Text(
                            "Reset",
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                // Industry-standard presets (2 crisp rows of 4 balanced chips)
                Text(
                    "PRESETS",
                    color = Color.White.copy(alpha = 0.48f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                EqConfig.DSP_PRESETS.chunked(4).forEach { rowPresets ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val sel = kotlin.math.abs(eq.speed - preset.speed) < 0.025f &&
                                eq.linkPitchSpeed == preset.linkPitchSpeed &&
                                (if (preset.id == "normal") eq.effectMask == 0 else (eq.effectMask and preset.addMask) == preset.addMask)
                            Surface(
                                color = if (sel) accent else Color.White.copy(alpha = 0.09f),
                                shape = RoundedCornerShape(10.dp),
                                border = if (sel) null else BorderStroke(0.6.dp, Color.White.copy(alpha = 0.10f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onApplyDspPreset(preset, combineMode && preset.id != "normal") }
                            ) {
                                Text(
                                    preset.label,
                                    color = if (sel) Color.Black else Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // Segmented mode toggle: Vinyl Sync vs Independent + Stack FX toggle
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = if (eq.linkPitchSpeed) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, if (eq.linkPitchSpeed) accent else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.weight(1f).clickable { onSetLinkPitchSpeed(!eq.linkPitchSpeed) }
                    ) {
                        Text(
                            if (eq.linkPitchSpeed) "Vinyl Link: ON" else "Independent",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                            maxLines = 1
                        )
                    }
                    Surface(
                        color = if (combineMode) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, if (combineMode) accent else Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.weight(1f).clickable { combineMode = !combineMode }
                    ) {
                        Text(
                            if (combineMode) "Combine FX: ON" else "Replace FX",
                            color = if (combineMode) Color.White else Color.White.copy(alpha = 0.72f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Speed", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.width(46.dp))
                    Slider(
                        value = eq.speed,
                        onValueChange = onSetSpeed,
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f).height(24.dp)
                    )
                    Text("%.2fx".format(eq.speed), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pitch", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.width(46.dp))
                    Slider(
                        value = eq.pitchSemitones,
                        onValueChange = onSetPitch,
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier.weight(1f).height(24.dp)
                    )
                    Text("%+.1f st".format(eq.pitchSemitones), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                }
                if (eq.hasEffect(EqConfig.FX_REVERB)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Reverb", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.width(46.dp))
                        Slider(
                            value = eq.reverbMix,
                            onValueChange = onSetReverbMix,
                            valueRange = 0f..0.75f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f).height(24.dp)
                        )
                        Text("${(eq.reverbMix * 100).toInt()}%", color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                    }
                }
                if (eq.hasEffect(EqConfig.FX_8D)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("8D Spin", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, modifier = Modifier.width(46.dp))
                        Slider(
                            value = eq.rotation8dSecs,
                            onValueChange = onSetRotation8d,
                            valueRange = 4f..16f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.weight(1f).height(24.dp)
                        )
                        Text("%.1fs".format(eq.rotation8dSecs), color = Color.White, fontSize = 11.sp, modifier = Modifier.width(48.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Combine Effects", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                EqConfig.EFFECT_FLAGS.chunked(4).forEach { rowFx ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        rowFx.forEach { (flag, fxName) ->
                            val sel = eq.hasEffect(flag)
                            Surface(
                                color = if (sel) accent else Color.White.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).clickable { onToggleEffectFlag(flag) }
                            ) {
                                Text(fxName, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        ModalActionRow(Icons.Filled.FormatQuote, "View Synced Lyrics", onClick = onOpenLyrics)
        ModalActionRow(Icons.Filled.Share, "Share Lyrics Card (PNG)", tint = accent, onClick = onShareLyricCard)
        ModalActionRow(Icons.Filled.GraphicEq, "Equalizer Preset: ${eq.preset}") { onCycleEq() }
        ModalActionRow(Icons.Filled.Shuffle, "Shuffle: ${if (state.player.shuffle) "On" else "Off"}") { onToggleShuffle() }
        ModalActionRow(
            if (state.player.repeatMode == PlayerRepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            "Repeat: ${state.player.repeatMode.name}"
        ) { onCycleRepeat() }
        ModalActionRow(
            Icons.Outlined.Timer,
            if (state.player.sleepTimerMinutes == 0) "Sleep Timer: Off" else "Sleep Timer: ${state.player.sleepTimerMinutes} min"
        ) { onCycleSleepTimer() }
        if (!track.isLocal) {
            ModalActionRow(
                icon = if (track.downloaded) Icons.Filled.DeleteOutline else Icons.Filled.ArrowDownward,
                title = if (track.downloaded) "Remove Download" else "Download for Offline",
                tint = if (track.downloaded) MeowtifyColors.Danger else Color.White
            ) {
                onToggleDownload()
                onClose()
            }
        }
    }
}

@Composable
private fun ModalActionRow(icon: ImageVector, title: String, tint: Color = Color.White, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(title, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SpotifyNormalPlayer(
    state: MeowtifyUiState,
    track: Track,
    subView: PlayerSubView,
    activeLyricIndex: Int,
    displayPosMs: Long,
    durMs: Long,
    accent: Color,
    formatMs: (Long) -> String,
    onSetSubView: (PlayerSubView) -> Unit,
    onOpenMoreModal: () -> Unit,
    onOpenFxModal: () -> Unit,
    onDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekDrag: (Float) -> Unit,
    onSeekFinish: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onToggleLike: () -> Unit,
    onCycleEq: () -> Unit,
    onShare: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    val lyricsCardColor = Color(0xFF0B355B)
    val env = LocalUiEnv.current
    val showExtras = env.showMeowtifyExtras

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { if (subView != PlayerSubView.ART) onSetSubView(PlayerSubView.ART) else onDismiss() },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (state.isOffline) "Playing from Offline" else "Playing from Playlist", color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp)
                Text(state.player.contextLabel.ifBlank { track.albumName.ifBlank { if (showExtras) "Meowtify" else "Music" } }, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onOpenMoreModal, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = subView,
                transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(160)) },
                label = "spotifySubView"
            ) { view ->
                when (view) {
                    PlayerSubView.ART -> {
                        AnimatedCanvasArtwork(
                            canvasUrl = if (state.isOffline) null else track.canvasUrl,
                            colorStart = track.artColorStart,
                            colorEnd = track.artColorEnd,
                            size = 360.dp,
                            cornerRadius = 8.dp,
                            grayedOut = !state.canPlay(track),
                            isPlaying = state.player.isPlaying,
                            artUrl = track.artUrl,
                            modifier = Modifier.fillMaxWidth(0.95f).aspectRatio(1f).shadow(14.dp, RoundedCornerShape(8.dp))
                        )
                    }
                    PlayerSubView.LYRICS -> FullLyricsPanel(
                    track = track,
                    positionMs = state.player.positionMs,
                    activeIndex = activeLyricIndex,
                    isPlaying = state.player.isPlaying,
                    playbackSpeed = state.player.eq.speed,
                    showTranslations = true,
                    cardColor = if (state.lyricsLiquidBg) Color.Transparent else lyricsCardColor,
                    isGlass = false,
                    enableDepthBlur = state.lyricsDepthBlur,
                    enableCascadeScroll = state.lyricsCascadeScroll,
                    enableSoloDots = state.lyricsSoloDots,
                    onSeek = onSeek
                )
                    PlayerSubView.QUEUE -> QueuePanel(state, accent, false, onPlayTrack, onRemoveFromQueue, onUndoRemoveQueue)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artistNames, color = Color.White.copy(alpha = 0.72f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.size(28.dp).clip(CircleShape).clickable { onToggleLike() }, contentAlignment = Alignment.Center) {
                if (track.liked) {
                    Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, contentDescription = "Liked", tint = Color.Black, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = "Like", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(26.dp))
                }
            }
        }

        ThinScrubBar(
            value = displayPosMs.toFloat().coerceIn(0f, durMs.toFloat()),
            valueRange = 0f..durMs.toFloat(),
            onValueChange = onSeekDrag,
            onValueChangeFinished = onSeekFinish,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.28f),
            trackHeight = 3.5.dp,
            thumbSize = 11.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(displayPosMs), color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
            Text(formatMs(durMs), color = Color.White.copy(alpha = 0.68f), fontSize = 11.sp)
        }

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(CircleShape).clickable { onToggleShuffle() }.padding(6.dp)) {
                SpotifyShuffleIcon(tint = if (state.player.shuffle) accent else Color.White.copy(alpha = 0.88f), size = 23.dp)
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (state.player.shuffle) accent else Color.Transparent))
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(46.dp)) {
                TidalSkipIcon(next = false, tint = Color.White.copy(alpha = 0.90f), size = 34.dp)
            }
            Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(Color.White).springBounceClick { onTogglePlay() }, contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = state.player.isPlaying,
                    transitionSpec = { (fadeIn(tween(140)) + scaleIn(initialScale = 0.72f)) togetherWith fadeOut(tween(100)) },
                    label = "spotifyPlayMorph"
                ) { playing ->
                    if (playing) ApplePauseIcon(Color.Black, 28.dp) else ApplePlayIcon(Color.Black, 28.dp)
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(46.dp)) {
                TidalSkipIcon(next = true, tint = Color.White.copy(alpha = 0.92f), size = 34.dp)
            }
            val timerActive = state.player.sleepTimerMinutes > 0 || state.player.sleepEndOfTrack
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(CircleShape).clickable { onCycleSleepTimer() }.padding(6.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = "Timer", tint = if (timerActive) accent else Color.White.copy(alpha = 0.88f), modifier = Modifier.size(23.dp))
                Spacer(Modifier.height(2.dp))
                Box(Modifier.size(4.dp).clip(CircleShape).background(if (timerActive) accent else Color.Transparent))
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCycleEq, modifier = Modifier.size(34.dp)) {
                SpotifyDevicesIcon(tint = Color.White.copy(alpha = 0.88f), size = 21.dp)
            }
            Spacer(Modifier.weight(1f))
            val fxActive = state.player.eq.effectMask != 0 || kotlin.math.abs(state.player.eq.speed - 1f) >= 0.01f || kotlin.math.abs(state.player.eq.pitchSemitones) >= 0.05f
            Box {
                IconButton(onClick = onOpenFxModal, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = "Speed & FX",
                        tint = if (fxActive) accent else Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (fxActive) {
                    Box(Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp).size(6.dp).clip(CircleShape).background(accent))
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                SpotifyShareIcon(tint = Color.White.copy(alpha = 0.85f), size = 20.dp)
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { onSetSubView(if (subView == PlayerSubView.QUEUE) PlayerSubView.ART else PlayerSubView.QUEUE) }, modifier = Modifier.size(34.dp)) {
                SpotifyQueueIcon(tint = if (subView == PlayerSubView.QUEUE) accent else Color.White.copy(alpha = 0.85f), size = 22.dp)
            }
        }

        Spacer(Modifier.height(6.dp))

        // 4-paragraph live WORD-BY-WORD Lyrics preview card
        Surface(
            color = lyricsCardColor,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
            modifier = Modifier.fillMaxWidth().clickable { onSetSubView(if (subView == PlayerSubView.LYRICS) PlayerSubView.ART else PlayerSubView.LYRICS) }
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(if (subView == PlayerSubView.LYRICS) "Back to artwork" else "Lyrics preview", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (subView != PlayerSubView.LYRICS && track.lyrics.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val start = (activeLyricIndex - 1).coerceAtLeast(0)
                    val window = track.lyrics.subList(start, (start + 4).coerceAtMost(track.lyrics.size))
                    window.forEachIndexed { offset, line ->
                        val realIdx = start + offset
                        val nextMs = track.lyrics.getOrNull(realIdx + 1)?.timeMs ?: (line.timeMs + 4_000L)
                        WordByWordLyricText(
                            line = line,
                            positionMs = if (realIdx == activeLyricIndex) state.player.positionMs else 0L,
                            nextLineMs = nextMs,
                            isActive = realIdx == activeLyricIndex,
                            isPast = realIdx < activeLyricIndex,
                            isPlaying = state.player.isPlaying,
                            playbackSpeed = state.player.eq.speed,
                            fontSize = 19.sp,
                            fontWeight = if (realIdx == activeLyricIndex) FontWeight.ExtraBold else FontWeight.Bold,
                            maxLines = 2,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ThinScrubBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit = {},
    activeTrackColor: Color = Color.White,
    inactiveTrackColor: Color = Color.White.copy(alpha = 0.25f),
    trackHeight: Dp = 3.5.dp,
    thumbSize: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val touchHeight = if (thumbSize > 0.dp) maxOf(24.dp, thumbSize + 12.dp) else 22.dp

    BoxWithConstraints(
        modifier = modifier
            .height(touchHeight)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + ratio * span)
                    onValueChangeFinished()
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() }
                ) { change, _ ->
                    change.consume()
                    val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + ratio * span)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(inactiveTrackColor)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(frac)
                .height(trackHeight)
                .clip(RoundedCornerShape(trackHeight / 2))
                .background(activeTrackColor)
        )
        if (thumbSize > 0.dp) {
            val thumbOffsetX = (maxWidth - thumbSize) * frac
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .size(thumbSize)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(activeTrackColor)
            )
        }
    }
}

@Composable
private fun AppleMusic2026Player(
    state: MeowtifyUiState,
    track: Track,
    subView: PlayerSubView,
    showTranslations: Boolean,
    activeLyricIndex: Int,
    displayPosMs: Long,
    durMs: Long,
    artworkScale: Float,
    accent: Color,
    formatMs: (Long) -> String,
    onSetSubView: (PlayerSubView) -> Unit,
    onOpenMoreModal: () -> Unit,
    onOpenFxModal: () -> Unit,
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
    onCycleEq: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Subtle iOS 26 grabber pill
        Box(
            modifier = Modifier
                .padding(top = 10.dp, bottom = 18.dp)
                .width(38.dp)
                .height(4.5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.38f))
                .clickable { onDismiss() }
        )

        // Clean Apple Music 2026 animated swap between Artwork, Lyrics & Queue
        AnimatedContent(
            targetState = subView,
            transitionSpec = { (fadeIn(tween(260)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(180)) },
            label = "appleSubView",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { view ->
            if (view == PlayerSubView.ART) {
                Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(0.4f))
                    // Signature Apple Music floating rounded square art (plays animated Canvas if available)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .scale(artworkScale)
                            .shadow(32.dp, RoundedCornerShape(14.dp), ambientColor = Color.Black, spotColor = Color.Black)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AnimatedCanvasArtwork(
                            canvasUrl = if (state.isOffline) null else track.canvasUrl,
                            colorStart = track.artColorStart,
                            colorEnd = track.artColorEnd,
                            size = 400.dp,
                            cornerRadius = 14.dp,
                            grayedOut = !state.canPlay(track),
                            isPlaying = state.player.isPlaying,
                            artUrl = track.artUrl,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.weight(0.8f))

                    // Clean left-aligned Title + Artist & frosted Star / More circles
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(1.dp))
                            Text(track.artistNames, color = Color.White.copy(alpha = 0.65f), fontSize = 17.sp, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .liquidGlassCard(CircleShape, fillColor = Color.White.copy(alpha = 0.14f), highlightAlpha = 0.28f)
                                .springBounceClick { onToggleLike() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, contentDescription = "Favourite", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .liquidGlassCard(CircleShape, fillColor = Color.White.copy(alpha = 0.14f), highlightAlpha = 0.28f)
                                .springBounceClick { onOpenMoreModal() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.MoreHoriz, contentDescription = "More options", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Compact mini header matching Apple Music 2026 Lyrics / Queue view (Images 3 & 4)
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        ArtworkBox(colorStart = track.artColorStart, colorEnd = track.artColorEnd, size = 48.dp, cornerRadius = 8.dp, artUrl = track.artUrl)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artistNames, color = Color.White.copy(alpha = 0.68f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .liquidGlassCard(CircleShape, fillColor = Color.White.copy(alpha = 0.14f), highlightAlpha = 0.28f)
                                .springBounceClick { onToggleLike() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (track.liked) Icons.Filled.Star else Icons.Outlined.StarOutline, null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        if (view == PlayerSubView.LYRICS) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .liquidGlassCard(CircleShape, fillColor = Color.White.copy(alpha = 0.14f), highlightAlpha = 0.28f)
                                    .springBounceClick { onToggleTranslations() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Translate, null, tint = if (showTranslations) Color.White else Color.White.copy(alpha = 0.45f), modifier = Modifier.size(17.dp))
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .liquidGlassCard(CircleShape, fillColor = Color.White.copy(alpha = 0.14f), highlightAlpha = 0.28f)
                                    .springBounceClick { onOpenMoreModal() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.MoreHoriz, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (view) {
                            PlayerSubView.LYRICS -> FullLyricsPanel(
                                track = track,
                                positionMs = state.player.positionMs,
                                activeIndex = activeLyricIndex,
                                isPlaying = state.player.isPlaying,
                                playbackSpeed = state.player.eq.speed,
                                showTranslations = showTranslations,
                                cardColor = Color.Transparent,
                                isGlass = true,
                                enableDepthBlur = state.lyricsDepthBlur,
                                enableCascadeScroll = state.lyricsCascadeScroll,
                                enableSoloDots = state.lyricsSoloDots,
                                onSeek = onSeek
                            )
                            PlayerSubView.QUEUE -> QueuePanel(state, accent, true, onPlayTrack, onRemoveFromQueue, onUndoRemoveQueue)
                            else -> {}
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // Sleek Apple Music thumb-less progress bar
        ThinScrubBar(
            value = displayPosMs.toFloat().coerceIn(0f, durMs.toFloat()),
            valueRange = 0f..durMs.toFloat(),
            onValueChange = onSeekDrag,
            onValueChangeFinished = onSeekFinish,
            activeTrackColor = Color.White.copy(alpha = 0.88f),
            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            trackHeight = 5.dp,
            thumbSize = 0.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(displayPosMs), color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            if (state.player.eq.speed != 1.0f || state.player.eq.pitchSemitones != 0f) {
                Text(
                    "%.2fx • %+.1fst".format(state.player.eq.speed, state.player.eq.pitchSemitones),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp
                )
            }
            Text("-${formatMs((durMs - displayPosMs).coerceAtLeast(0))}", color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(18.dp))

        // Bold Apple Music centered transport controls with spring press bounce & 1:1 rounded icons
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(60.dp).clip(CircleShape).springBounceClick { onPrev() }, contentAlignment = Alignment.Center) {
                AppleFastRewindIcon(tint = Color.White, size = 40.dp)
            }
            Box(modifier = Modifier.size(72.dp).clip(CircleShape).springBounceClick { onTogglePlay() }, contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = state.player.isPlaying,
                    transitionSpec = { (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f)) togetherWith fadeOut(tween(100)) },
                    label = "applePlayMorph"
                ) { playing ->
                    if (playing) ApplePauseIcon(tint = Color.White, size = 48.dp) else ApplePlayIcon(tint = Color.White, size = 48.dp)
                }
            }
            Box(modifier = Modifier.size(60.dp).clip(CircleShape).springBounceClick { onNext() }, contentAlignment = Alignment.Center) {
                AppleFastForwardIcon(tint = Color.White, size = 40.dp)
            }
        }

        Spacer(Modifier.height(16.dp))

        // Minimal Apple Music speaker volume slider
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
            ThinScrubBar(
                value = state.player.volume,
                valueRange = 0f..1f,
                onValueChange = onSetVolume,
                activeTrackColor = Color.White.copy(alpha = 0.85f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                trackHeight = 5.dp,
                thumbSize = 0.dp,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
            )
            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
        }

        Spacer(Modifier.height(18.dp))

        // Bottom 3-icon Apple Music Liquid Glass capsule (Lyrics | AirPlay/Devices | Queue)
        Box(
            modifier = Modifier
                .padding(bottom = 12.dp)
                .liquidGlassCard(
                    shape = RoundedCornerShape(28.dp),
                    fillColor = Color(0x401C1C22),
                    highlightAlpha = 0.30f
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (subView == PlayerSubView.LYRICS) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                        .springBounceClick { onSetSubView(if (subView == PlayerSubView.LYRICS) PlayerSubView.ART else PlayerSubView.LYRICS) },
                    contentAlignment = Alignment.Center
                ) {
                    AppleLyricsBubbleIcon(
                        selected = subView == PlayerSubView.LYRICS,
                        tint = if (subView == PlayerSubView.LYRICS) Color.White else Color.White.copy(alpha = 0.78f),
                        size = 22.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .springBounceClick { onCycleEq() },
                    contentAlignment = Alignment.Center
                ) {
                    AppleAirPlayIcon(tint = Color.White.copy(alpha = 0.82f), size = 22.dp)
                }
                val appleFxOn = state.player.eq.effectMask != 0 || kotlin.math.abs(state.player.eq.speed - 1f) >= 0.01f || kotlin.math.abs(state.player.eq.pitchSemitones) >= 0.05f
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (appleFxOn) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                        .springBounceClick { onOpenFxModal() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Speed, contentDescription = "Speed & FX", tint = if (appleFxOn) accent else Color.White.copy(alpha = 0.82f), modifier = Modifier.size(21.dp))
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (subView == PlayerSubView.QUEUE) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                        .springBounceClick { onSetSubView(if (subView == PlayerSubView.QUEUE) PlayerSubView.ART else PlayerSubView.QUEUE) },
                    contentAlignment = Alignment.Center
                ) {
                    AppleQueueIcon(
                        tint = if (subView == PlayerSubView.QUEUE) Color.White else Color.White.copy(alpha = 0.78f),
                        size = 22.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun TidalNowPlayingPlayer(
    state: MeowtifyUiState,
    track: Track,
    subView: PlayerSubView,
    activeLyricIndex: Int,
    displayPosMs: Long,
    durMs: Long,
    accent: Color,
    formatMs: (Long) -> String,
    onSetSubView: (PlayerSubView) -> Unit,
    onOpenMoreModal: () -> Unit,
    onOpenFxModal: () -> Unit,
    onOpenDevicesModal: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekDrag: (Float) -> Unit,
    onSeekFinish: () -> Unit,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onUndoRemoveQueue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top-left overlapping artist avatars (exact TIDAL img 6)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val initials = track.artistNames.split(",", " ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "A" }
            Box(modifier = Modifier.width(66.dp).height(40.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .align(Alignment.CenterStart),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                ArtworkBox(
                    colorStart = track.artColorStart,
                    colorEnd = track.artColorEnd,
                    size = 38.dp,
                    cornerRadius = 19.dp,
                    artUrl = track.artUrl,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
            Spacer(Modifier.weight(1f))
        }

        // Main Artwork / Lyrics / Queue
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = subView,
                transitionSpec = { (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(160)) },
                label = "tidalSubView"
            ) { view ->
                when (view) {
                    PlayerSubView.ART -> {
                        AnimatedCanvasArtwork(
                            canvasUrl = if (state.isOffline) null else track.canvasUrl,
                            colorStart = track.artColorStart,
                            colorEnd = track.artColorEnd,
                            size = 380.dp,
                            cornerRadius = 6.dp,
                            grayedOut = !state.canPlay(track),
                            isPlaying = state.player.isPlaying,
                            artUrl = track.artUrl,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).shadow(20.dp, RoundedCornerShape(6.dp))
                        )
                    }
                    PlayerSubView.LYRICS -> FullLyricsPanel(
                        track = track,
                        positionMs = state.player.positionMs,
                        activeIndex = activeLyricIndex,
                        isPlaying = state.player.isPlaying,
                        playbackSpeed = state.player.eq.speed,
                        showTranslations = true,
                        cardColor = if (state.lyricsLiquidBg) Color.Transparent else Color.Black.copy(alpha = 0.25f),
                        isGlass = true,
                        enableDepthBlur = state.lyricsDepthBlur,
                        enableCascadeScroll = state.lyricsCascadeScroll,
                        enableSoloDots = state.lyricsSoloDots,
                        onSeek = onSeek
                    )
                    PlayerSubView.QUEUE -> QueuePanel(state, accent, true, onPlayTrack, onRemoveFromQueue, onUndoRemoveQueue)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Album name above bold Title + [E] + Artist + Heart outline right (exact TIDAL img 6)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                if (track.albumName.isNotBlank()) {
                    Text(
                        text = track.albumName,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (track.explicit) {
                        Spacer(Modifier.width(6.dp))
                        Surface(color = Color.White.copy(alpha = 0.85f), shape = RoundedCornerShape(3.dp)) {
                            Text("E", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.artistNames,
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleLike) {
                Icon(
                    imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Like",
                    tint = Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 1:1 TIDAL scrubber bar: sleek white progress line + VERTICAL rounded pill thumb!
        val frac = (displayPosMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .pointerInput(durMs) {
                    detectTapGestures { offset ->
                        val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeek((ratio * durMs).toLong())
                    }
                }
                .pointerInput(durMs) {
                    detectHorizontalDragGestures(
                        onDragEnd = { onSeekFinish() },
                        onDragCancel = { onSeekFinish() }
                    ) { change, _ ->
                        change.consume()
                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onSeekDrag(ratio * durMs)
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.25f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                if (frac > 0.01f) Spacer(Modifier.weight(frac))
                Box(
                    modifier = Modifier
                        .width(4.5.dp)
                        .height(17.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
                if (frac < 0.99f) Spacer(Modifier.weight(1f - frac))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatMs(displayPosMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            Surface(
                color = Color(0x40D4A017),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.5.dp, Color(0x88FFD166))
            ) {
                Text(
                    text = state.player.formatLabel.ifBlank { "24-BIT 44.1KHZ FLAC" }.uppercase(),
                    color = Color(0xFFFFD166),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(formatMs(durMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
        }

        Spacer(Modifier.height(16.dp))

        // 5-icon TIDAL transport row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle", tint = if (state.player.shuffle) Color(0xFF39E5E5) else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = onPrev, modifier = Modifier.size(48.dp)) {
                TidalSkipIcon(next = false, tint = Color.White, size = 30.dp)
            }
            IconButton(onClick = onTogglePlay, modifier = Modifier.size(64.dp)) {
                AnimatedContent(
                    targetState = state.player.isPlaying,
                    transitionSpec = { (fadeIn(tween(150)) + scaleIn(initialScale = 0.72f)) togetherWith fadeOut(tween(100)) },
                    label = "tidalPlayMorph"
                ) { playing ->
                    if (playing) ApplePauseIcon(tint = Color.White, size = 40.dp) else ApplePlayIcon(tint = Color.White, size = 40.dp)
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                TidalSkipIcon(next = true, tint = Color.White, size = 30.dp)
            }
            IconButton(onClick = onCycleRepeat) {
                Icon(
                    if (state.player.repeatMode == PlayerRepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = "Repeat",
                    tint = if (state.player.repeatMode != PlayerRepeatMode.OFF) Color(0xFF39E5E5) else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Exact 5 bottom frosted circular buttons from real TIDAL screenshot:
        // Left: Queue (4 lines) | Sparkles (Speed/FX) | Mic (Lyrics)  —  Right: Device | More
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TidalCircleContentBtn(subView == PlayerSubView.QUEUE, {
                    onSetSubView(if (subView == PlayerSubView.QUEUE) PlayerSubView.ART else PlayerSubView.QUEUE)
                }) { TidalLinesQueueIcon(tint = Color.White, size = 20.dp) }
                TidalCircleContentBtn(state.player.eq.effectMask != 0 || state.player.eq.speed != 1f || kotlin.math.abs(state.player.eq.pitchSemitones) >= 0.05f, {
                    onOpenFxModal()
                }) { TidalSparklesIcon(tint = Color.White, size = 20.dp) }
                TidalCircleContentBtn(subView == PlayerSubView.LYRICS, {
                    onSetSubView(if (subView == PlayerSubView.LYRICS) PlayerSubView.ART else PlayerSubView.LYRICS)
                }) { TidalMicIcon(tint = Color.White, size = 20.dp) }
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TidalCircleContentBtn(false, { onOpenDevicesModal() }) {
                    SpotifyDevicesIcon(tint = Color.White, size = 19.dp)
                }
                TidalCircleContentBtn(false, { onOpenMoreModal() }) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = "More", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun TidalCircleContentBtn(active: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f))
            .springBounceClick { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun FullLyricsPanel(
    track: Track,
    positionMs: Long,
    activeIndex: Int,
    isPlaying: Boolean,
    playbackSpeed: Float = 1f,
    showTranslations: Boolean,
    cardColor: Color,
    isGlass: Boolean,
    enableDepthBlur: Boolean = true,
    enableCascadeScroll: Boolean = true,
    enableSoloDots: Boolean = true,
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
            val isScrolling = listState.isScrollInProgress
            LazyColumn(
                state = listState,
                modifier = Modifier.padding(horizontal = if (isGlass) 4.dp else 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                itemsIndexed(track.lyrics, key = { idx, _ -> idx }) { index, line ->
                    val nextTime = track.lyrics.getOrNull(index + 1)?.timeMs ?: (line.timeMs + 4_000L)
                    val isActive = index == activeIndex
                    val isPast = index < activeIndex
                    val distance = kotlin.math.abs(index - activeIndex)
                    // Only compute gap indicator for the single active line
                    val isInstrumentalGap = enableSoloDots &&
                        isActive &&
                        (nextTime - line.timeMs >= 5_000L) &&
                        (positionMs - line.timeMs >= 2_800L) &&
                        (nextTime - positionMs >= 900L)

                    // Only allocate cascade animation when enabled & close to focus
                    val cascadeY = if (enableCascadeScroll && distance <= 5) {
                        val anim by animateFloatAsState(
                            targetValue = (index - activeIndex).coerceIn(-3, 4) * 3f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = (360f - (distance * 50f))),
                            label = "lyricCascade"
                        )
                        anim
                    } else 0f

                    // Skip expensive RenderEffect blur while finger/fling scrolling to lock 60/120fps!
                    val blurDp = if (enableDepthBlur && !isScrolling && Build.VERSION.SDK_INT >= 31 && !isActive && distance >= 2) {
                        if (distance == 2) 0.7.dp else 1.3.dp
                    } else 0.dp

                    val targetAlpha = when {
                        isActive -> 1f
                        distance == 1 -> if (isPast) 0.74f else 0.64f
                        distance == 2 -> if (isPast) 0.58f else 0.50f
                        else -> if (isPast) 0.48f else 0.40f
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationY = cascadeY
                                alpha = targetAlpha
                            }
                            .let { m -> if (blurDp > 0.dp) m.blur(blurDp) else m }
                            .clickable { onSeek(line.timeMs) }
                    ) {
                        WordByWordLyricText(
                            line = line,
                            // Pass live positionMs ONLY to the active line so other rows stay memoized!
                            positionMs = if (isActive) positionMs else 0L,
                            nextLineMs = nextTime,
                            isActive = isActive,
                            isPast = isPast,
                            isPlaying = isPlaying,
                            playbackSpeed = playbackSpeed,
                            fontSize = if (isGlass) 31.sp else 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            // Prevent double-alpha multiplication with Column's targetAlpha!
                            inactiveColor = Color.White
                        )
                        if (isInstrumentalGap) {
                            InstrumentalDots(color = Color.White.copy(alpha = 0.85f))
                        }
                        if (showTranslations && !line.backgroundWords.isNullOrBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(line.backgroundWords, color = Color.White.copy(alpha = 0.65f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        if (showTranslations && !line.translation.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(line.translation, color = Color.White.copy(alpha = 0.55f), fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(
    state: MeowtifyUiState,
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
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onPlayTrack(qt) }.padding(6.dp).alpha(if (grayed) 0.5f else 1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkBox(colorStart = qt.artColorStart, colorEnd = qt.artColorEnd, size = 42.dp, cornerRadius = 6.dp, grayedOut = grayed, artUrl = qt.artUrl)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(qt.title, color = if (grayed) MeowtifyColors.OfflineGrayText else Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(if (grayed) "${qt.artistNames} • Not downloaded" else qt.artistNames, color = if (grayed) MeowtifyColors.OfflineGraySubtext else Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1)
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
