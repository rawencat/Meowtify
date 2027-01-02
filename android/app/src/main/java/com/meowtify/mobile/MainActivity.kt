package com.meowtify.mobile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.meowtify.mobile.data.AppReleaseInfo
import com.meowtify.mobile.data.AppTab
import com.meowtify.mobile.data.AppUpdater
import com.meowtify.mobile.data.EqConfig
import com.meowtify.mobile.data.LibrarySort
import com.meowtify.mobile.data.OfflineRepository
import com.meowtify.mobile.data.UiStyle
import com.meowtify.mobile.ui.components.BottomNavBar
import com.meowtify.mobile.ui.components.CollectionDetailVariant
import com.meowtify.mobile.ui.components.HomeVariant
import com.meowtify.mobile.ui.components.LibraryVariant
import com.meowtify.mobile.ui.components.LiquidGlassAmbientBackground
import com.meowtify.mobile.ui.components.MiniPlayerBar
import com.meowtify.mobile.ui.components.SearchVariant
import com.meowtify.mobile.ui.screens.DownloadsScreen
import com.meowtify.mobile.ui.screens.modals.FirstSetupLoginModal
import com.meowtify.mobile.ui.screens.modals.UpdateDialog
import kotlinx.coroutines.launch
import com.meowtify.mobile.ui.screens.ListeningStatsScreen
import com.meowtify.mobile.ui.screens.NowPlayingSheet
import com.meowtify.mobile.ui.screens.ProfileSideDrawer
import com.meowtify.mobile.ui.screens.SettingsScreen
import com.meowtify.mobile.ui.theme.MeowtifyColors
import com.meowtify.mobile.ui.theme.MeowtifyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var repository: OfflineRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        repository = OfflineRepository(applicationContext)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
        MeowtifyMediaService.callbacks = object : MeowtifyMediaService.Callbacks {
            override fun onTogglePlayPause() = repository.togglePlayPause()
            override fun onNext() = repository.skipNext()
            override fun onPrev() = repository.skipPrev()
            override fun onToggleLike() {
                repository.state.value.currentTrack()?.uri?.let { repository.toggleLike(it) }
            }
            override fun onSeekTo(positionMs: Long) = repository.seekTo(positionMs)
        }

        setContent {
            val state by repository.state.collectAsState()
            MeowtifyTheme(
                accentPreset = state.accentPreset,
                uiStyle = state.uiStyle,
                customAccentArgb = state.customAccentArgb,
                hasWallpaper = state.customWallpaperPath != null,
                wallpaperCardAlpha = state.wallpaperCardAlpha,
                showMeowtifyExtras = state.showMeowtifyExtras
            ) {
                MeowtifyMobileApp(repository = repository)
            }
        }
    }

    override fun onDestroy() {
        MeowtifyMediaService.callbacks = null
        MeowtifyMediaService.stop(applicationContext)
        super.onDestroy()
        if (::repository.isInitialized) {
            repository.release()
        }
    }
}

@Composable
private fun MeowtifyMobileApp(repository: OfflineRepository) {
    val state by repository.state.collectAsState()
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var openCollectionUri by remember { mutableStateOf<String?>(null) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showProfileDrawer by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var loginModalDismissed by remember { mutableStateOf(false) }
    var forceShowLoginModal by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val appContext = LocalContext.current
    val uiScope = rememberCoroutineScope()

    var pendingUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var updateDownloading by remember { mutableStateOf(false) }
    var updateBytesDone by remember { mutableStateOf(0L) }
    var updateBytesTotal by remember { mutableStateOf(0L) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var updateNeedsPerm by remember { mutableStateOf(false) }

    val triggerUpdateCheck: (Boolean) -> Unit = { manual ->
        uiScope.launch {
            val res = AppUpdater.checkForUpdate()
            res.onSuccess { info ->
                if (info != null) {
                    updateError = null
                    updateNeedsPerm = !AppUpdater.canInstallPackages(appContext)
                    pendingUpdate = info
                } else if (manual) {
                    snackbarHostState.showSnackbar("Meowtify ${AppUpdater.currentVersion()} is up to date")
                }
            }.onFailure { err ->
                if (manual) {
                    snackbarHostState.showSnackbar("Update check failed: ${err.message ?: "network error"}")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        triggerUpdateCheck(false)
    }

    val notifContext = androidx.compose.ui.platform.LocalContext.current
    val liveTrack = state.currentTrack()
    val notifBucket = state.player.positionMs / 5000L
    LaunchedEffect(
        liveTrack?.uri,
        liveTrack?.title,
        liveTrack?.artistNames,
        liveTrack?.artUrl,
        liveTrack?.liked,
        state.player.isPlaying,
        state.player.eq.speed,
        notifBucket
    ) {
        if (liveTrack == null) {
            MeowtifyMediaService.stop(notifContext)
        } else {
            val dominant = liveTrack.artUrl?.let { url ->
                com.meowtify.mobile.data.CoverImageCache.getMemoryCached(url)?.let {
                    com.meowtify.mobile.data.CoverImageCache.extractDominantColor(it)
                }
            } ?: liveTrack.artColorStart.toInt()
            MeowtifyMediaService.update(
                context = notifContext,
                title = liveTrack.title,
                artist = liveTrack.artistNames,
                album = state.player.contextLabel,
                artUrl = liveTrack.artUrl,
                isPlaying = state.player.isPlaying,
                isLiked = liveTrack.liked,
                positionMs = state.player.positionMs,
                durationMs = liveTrack.durationMs,
                speed = state.player.eq.speed,
                accentColor = dominant
            )
        }
    }

    // Async decode custom wallpaper image with safe downsampling so Main thread & RAM stay happy
    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(state.customWallpaperPath) {
        val rawPath = state.customWallpaperPath?.substringBefore("?")
        wallpaperBitmap = if (rawPath != null) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(rawPath, bounds)
                    var sample = 1
                    while ((bounds.outWidth / sample) > 1440 || (bounds.outHeight / sample) > 2560) {
                        sample *= 2
                    }
                    BitmapFactory.decodeFile(rawPath, BitmapFactory.Options().apply { inSampleSize = sample })
                }.getOrNull()
            }
        } else null
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        repository.clearStatusMessage()
    }

    // Back navigation stack: NowPlaying -> Drawer -> Stats -> Settings -> Playlist -> Home -> Exit
    BackHandler(
        enabled = showNowPlaying || showProfileDrawer || showStats || showSettings || openCollectionUri != null || selectedTab != AppTab.HOME
    ) {
        when {
            showNowPlaying -> showNowPlaying = false
            showProfileDrawer -> showProfileDrawer = false
            showStats -> showStats = false
            showSettings -> showSettings = false
            openCollectionUri != null -> openCollectionUri = null
            selectedTab != AppTab.HOME -> selectedTab = AppTab.HOME
        }
    }

    val openCollection = openCollectionUri?.let { uri -> state.collections.find { it.uri == uri } }
    LaunchedEffect(openCollectionUri) {
        repository.setActiveCollection(openCollectionUri)
    }
    val currentTrack = state.currentTrack()

    val openPlaylist: (String) -> Unit = { uri ->
        showSettings = false
        showStats = false
        showProfileDrawer = false
        openCollectionUri = uri
        repository.loadRealCollectionTracks(uri)
    }

    val eqPresetList = remember { EqConfig.PRESETS.keys.toList() }
    val isApple = state.uiStyle == UiStyle.APPLE_MUSIC
    val isTidal = state.uiStyle == UiStyle.TIDAL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isApple || isTidal) MeowtifyColors.AppleBackground else MeowtifyColors.Background)
    ) {
        // Subtle animated Liquid Glass aurora backdrop for Apple Music when enabled & no custom wallpaper is set
        if (isApple && state.lyricsLiquidBg && wallpaperBitmap == null) {
            val auroraBase = currentTrack?.let { androidx.compose.ui.graphics.Color(it.artColorStart) }
                ?: androidx.compose.ui.graphics.Color(0xFFFA2D48)
            LiquidGlassAmbientBackground(
                primaryColor = auroraBase,
                isPlaying = state.player.isPlaying,
                modifier = Modifier.fillMaxSize().alpha(0.32f)
            )
        }

        // Global Custom Wallpaper backdrop with adjustable blur + dim overlay
        wallpaperBitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .let { m ->
                        if (state.wallpaperBlurDp > 0f && Build.VERSION.SDK_INT >= 31) {
                            m.blur(state.wallpaperBlurDp.dp)
                        } else m
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = state.wallpaperDim))
            )
        }

        // Main content area
        when {
            showStats -> ListeningStatsScreen(
                stats = state.stats,
                onBack = { showStats = false }
            )

            showSettings -> SettingsScreen(
                state = state,
                onBack = { showSettings = false },
                onUpdateConfig = { repository.updateDownloadConfig(it) },
                onSelectAccent = { repository.setAccentPreset(it) },
                onSelectUiStyle = { repository.setUiStyle(it) },
                onSelectAppIcon = { repository.setAppIcon(it) },
                onSetEqPreset = { repository.setEqPreset(it) },
                onSetEqEnabled = { repository.setEqEnabled(it) },
                onSetEqBand = { idx, gain -> repository.setEqBand(idx, gain) },
                onSetPitch = { repository.setPitchSemitones(it) },
                onSetSpeed = { repository.setPlaybackSpeed(it) },
                onSetLinkPitchSpeed = { repository.setLinkPitchSpeed(it) },
                onToggleEffectFlag = { repository.toggleEqEffectFlag(it) },
                onSetReverbMix = { repository.setReverbMix(it) },
                onSetRotation8d = { repository.setRotation8dSecs(it) },
                onApplyDspPreset = { preset, add -> repository.applyDspPreset(preset, add) },
                onSetEffect = { repository.setEqEffect(it) },
                onResetSpeedPitch = { repository.resetSpeedAndPitch() },
                onPickWallpaper = { repository.setCustomWallpaper(it) },
                onSetWallpaperDim = { repository.setWallpaperDim(it) },
                onSetWallpaperBlur = { repository.setWallpaperBlur(it) },
                onSetWallpaperCardAlpha = { repository.setWallpaperCardAlpha(it) },
                onClearWallpaper = { repository.clearCustomWallpaper() },
                onSetCustomAccentArgb = { repository.setCustomAccentArgb(it) },
                onSetShowMeowtifyExtras = { repository.setShowMeowtifyExtras(it) },
                onSetLyricsLiquidBg = { repository.setLyricsLiquidBg(it) },
                onSetLyricsDepthBlur = { repository.setLyricsDepthBlur(it) },
                onSetLyricsCascadeScroll = { repository.setLyricsCascadeScroll(it) },
                onSetLyricsSoloDots = { repository.setLyricsSoloDots(it) },
                onOpenDownloads = {
                    showSettings = false
                    openCollectionUri = null
                    selectedTab = AppTab.DOWNLOADS
                },
                onToggleGridView = { repository.toggleLibraryGridView() },
                onStartSpotifyLogin = {
                    showSettings = false
                    forceShowLoginModal = true
                    repository.startSpotifyDeviceLogin()
                },
                onLogoutSpotify = { repository.logoutSpotify() },
                onRefreshLibrary = { repository.refreshRealLibrary() },
                onClearCache = { repository.clearCache() },
                onClearAllDownloads = { repository.clearAllDownloads() },
                onCheckUpdates = { triggerUpdateCheck(true) }
            )

            openCollection != null -> {
                CollectionDetailVariant(
                    style = state.uiStyle,
                    collection = openCollection,
                    state = state,
                    onBack = { openCollectionUri = null },
                    onPlayTrack = { track ->
                        repository.playTrack(
                            trackUri = track.uri,
                            contextUris = openCollection.trackUris,
                            contextLabel = openCollection.title,
                            contextUri = openCollection.uri
                        )
                    },
                    onPlayAll = { shuffle ->
                        val playable = state.tracksFor(openCollection).filter { state.canPlay(it) }
                        val pick = if (shuffle) playable.randomOrNull() else playable.firstOrNull()
                        if (pick != null) {
                            repository.playTrack(
                                trackUri = pick.uri,
                                contextUris = openCollection.trackUris,
                                contextLabel = openCollection.title,
                                contextUri = openCollection.uri
                            )
                        }
                    },
                    onToggleCollectionDownload = { repository.toggleCollectionDownload(openCollection.uri) },
                    onCancelDownload = { repository.cancelActiveDownload() },
                    onToggleTrackDownload = { track -> repository.toggleTrackDownload(track.uri) },
                    onToggleLike = { track -> repository.toggleLike(track.uri) },
                    onAddToQueue = { track -> repository.addToQueue(track.uri) },
                    onGoToDownloads = {
                        openCollectionUri = null
                        selectedTab = AppTab.DOWNLOADS
                    }
                )
            }

            else -> AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                label = "tabTransition"
            ) { tab ->
                when (tab) {
                    AppTab.HOME -> HomeVariant(
                        style = state.uiStyle,
                        state = state,
                        onOpenCollection = { openPlaylist(it.uri) },
                        onGoToDownloads = { selectedTab = AppTab.DOWNLOADS },
                        onToggleOfflineMode = {
                            repository.updateDownloadConfig { it.copy(forceOfflineMode = !it.forceOfflineMode) }
                        },
                        onSelectAccent = { repository.setAccentPreset(it) },
                        onOpenSettings = { showSettings = true },
                        onOpenProfileDrawer = { showProfileDrawer = true },
                        onOpenLibrary = { selectedTab = AppTab.LIBRARY },
                        onPlayTrack = { repository.playTrack(it.uri) }
                    )

                    AppTab.SEARCH -> SearchVariant(
                        style = state.uiStyle,
                        state = state,
                        onPlayTrack = { repository.playTrack(it.uri) },
                        onToggleDownload = { repository.toggleTrackDownload(it.uri) },
                        onToggleLike = { repository.toggleLike(it.uri) },
                        onGoToDownloads = { selectedTab = AppTab.DOWNLOADS },
                        onOpenProfileDrawer = { showProfileDrawer = true },
                        onOpenStats = { showStats = true }
                    )

                    AppTab.LIBRARY -> LibraryVariant(
                        style = state.uiStyle,
                        state = state,
                        onOpenCollection = { openPlaylist(it.uri) },
                        onSetFilter = { repository.setLibraryFilter(it) },
                        onCycleSort = {
                            val next = when (state.librarySort) {
                                LibrarySort.RECENTS -> LibrarySort.ALPHABETICAL
                                LibrarySort.ALPHABETICAL -> LibrarySort.DOWNLOADED
                                LibrarySort.DOWNLOADED -> LibrarySort.RECENTS
                            }
                            repository.setLibrarySort(next)
                        },
                        onToggleGridView = { repository.toggleLibraryGridView() },
                        onGoToDownloads = { selectedTab = AppTab.DOWNLOADS },
                        onOpenSettings = { showSettings = true },
                        onOpenProfileDrawer = { showProfileDrawer = true }
                    )

                    AppTab.DOWNLOADS -> DownloadsScreen(
                        state = state,
                        onUpdateConfig = { repository.updateDownloadConfig(it) },
                        onToggleCollectionDownload = { repository.toggleCollectionDownload(it.uri) },
                        onOpenCollection = { openPlaylist(it.uri) },
                        onCancelActiveDownload = { repository.cancelActiveDownload() },
                        onClearAllDownloads = { repository.clearAllDownloads() },
                        onStartSpotifyLogin = {
                            forceShowLoginModal = true
                            repository.startSpotifyDeviceLogin()
                        },
                        onLogoutSpotify = { repository.logoutSpotify() },
                        onRefreshLibrary = { repository.refreshRealLibrary() }
                    )
                }
            }
        }

        // Docked swipe-dismissible Mini Player + Bottom Navigation Bar
        Column(modifier = Modifier.align(Alignment.BottomCenter)) {
            if (currentTrack != null && !showNowPlaying) {
                val progress = if (currentTrack.durationMs > 0) {
                    state.player.positionMs.toFloat() / currentTrack.durationMs.toFloat()
                } else 0f
                MiniPlayerBar(
                    track = currentTrack,
                    isPlaying = state.player.isPlaying,
                    progress = progress,
                    isOffline = state.isOffline,
                    onOpenNowPlaying = { showNowPlaying = true },
                    onTogglePlay = { repository.togglePlayPause() },
                    onToggleLike = { repository.toggleLike(currentTrack.uri) },
                    onDismiss = { repository.dismissLastPlayback() },
                    onNext = { repository.skipNext() }
                )
            }
            BottomNavBar(
                selectedTab = selectedTab,
                isOffline = state.isOffline,
                hasActiveDownload = state.activeDownload != null,
                onSelect = { tab ->
                    showSettings = false
                    showStats = false
                    openCollectionUri = null
                    selectedTab = tab
                }
            )
        }

        // Snackbar above mini player + gesture bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 140.dp)
        )

        // Profile Side Drawer (Image 1: PFP, Stats, Friends, Messages/Chats)
        AnimatedVisibility(
            visible = showProfileDrawer,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it })
        ) {
            ProfileSideDrawer(
                state = state,
                onDismiss = { showProfileDrawer = false },
                onOpenStats = {
                    showProfileDrawer = false
                    showStats = true
                },
                onOpenRecents = {
                    showProfileDrawer = false
                    openCollectionUri = null
                    selectedTab = AppTab.HOME
                },
                onOpenSettings = {
                    showProfileDrawer = false
                    showSettings = true
                },
                onOpenDownloads = {
                    showProfileDrawer = false
                    openCollectionUri = null
                    selectedTab = AppTab.DOWNLOADS
                },
                onOpenLogin = {
                    showProfileDrawer = false
                    forceShowLoginModal = true
                },
                onSendChatMessage = { threadId, text -> repository.sendChatMessage(threadId, text) }
            )
        }

        // Full-Screen Now Playing Sheet (Spotify Normal OR Apple Music 2026)
        AnimatedVisibility(
            visible = showNowPlaying && currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            if (currentTrack != null) {
                NowPlayingSheet(
                    state = state,
                    track = currentTrack,
                    onDismiss = { showNowPlaying = false },
                    onTogglePlay = { repository.togglePlayPause() },
                    onSeek = { repository.seekTo(it) },
                    onSetVolume = { repository.setVolume(it) },
                    onPrev = { repository.skipPrev() },
                    onNext = { repository.skipNext() },
                    onToggleShuffle = { repository.toggleShuffle() },
                    onCycleRepeat = { repository.cycleRepeat() },
                    onToggleLike = { repository.toggleLike(currentTrack.uri) },
                    onToggleDownload = { repository.toggleTrackDownload(currentTrack.uri) },
                    onPlayTrack = { repository.playTrack(it.uri) },
                    onRemoveFromQueue = { repository.removeFromQueue(it) },
                    onUndoRemoveQueue = { repository.undoRemoveFromQueue() },
                    onCycleEq = {
                        val idx = eqPresetList.indexOf(state.player.eq.preset)
                        repository.setEqPreset(eqPresetList[(idx + 1) % eqPresetList.size])
                    },
                    onSetSleepTimerMinutes = { repository.setSleepTimerMinutes(it) },
                    onSetSleepEndOfTrack = { repository.setSleepEndOfTrack() },
                    onRefreshDevices = { repository.refreshConnectDevices() },
                    onSelectDevice = { repository.transferToDevice(it) },
                    onSetPitch = { repository.setPitchSemitones(it) },
                    onSetSpeed = { repository.setPlaybackSpeed(it) },
                    onSetLinkPitchSpeed = { repository.setLinkPitchSpeed(it) },
                    onToggleEffectFlag = { repository.toggleEqEffectFlag(it) },
                    onSetReverbMix = { repository.setReverbMix(it) },
                    onSetRotation8d = { repository.setRotation8dSecs(it) },
                    onApplyDspPreset = { preset, add -> repository.applyDspPreset(preset, add) },
                    onSetEffect = { repository.setEqEffect(it) },
                    onResetSpeedPitch = { repository.resetSpeedAndPitch() }
                )
            }
        }

        // First-setup Spotify Device-Code Login Modal (opens Spotify app directly if installed)
        val shouldShowLogin = (forceShowLoginModal && !state.auth.loggedIn) ||
            (state.auth.sessionChecked && !state.auth.loggedIn && !loginModalDismissed)
        if (shouldShowLogin) {
            FirstSetupLoginModal(
                auth = state.auth,
                onStartLogin = { repository.startSpotifyDeviceLogin() },
                onSkipOffline = {
                    loginModalDismissed = true
                    forceShowLoginModal = false
                }
            )
        }

        val upd = pendingUpdate
        if (upd != null) {
            UpdateDialog(
                release = upd,
                isDownloading = updateDownloading,
                downloadedBytes = updateBytesDone,
                totalBytes = updateBytesTotal,
                error = updateError,
                needsPermission = updateNeedsPerm,
                onConfirm = {
                    if (!AppUpdater.canInstallPackages(appContext)) {
                        updateNeedsPerm = true
                        AppUpdater.openInstallPermissionSettings(appContext)
                        return@UpdateDialog
                    }
                    updateNeedsPerm = false
                    updateError = null
                    updateDownloading = true
                    updateBytesDone = 0L
                    updateBytesTotal = upd.apkSize
                    uiScope.launch {
                        val res = AppUpdater.downloadApk(appContext, upd) { done, total ->
                            updateBytesDone = done
                            updateBytesTotal = total
                        }
                        updateDownloading = false
                        res.onSuccess { apk ->
                            pendingUpdate = null
                            runCatching { AppUpdater.launchInstaller(appContext, apk) }
                                .onFailure { err ->
                                    snackbarHostState.showSnackbar("Could not open installer: ${err.message}")
                                }
                        }.onFailure { err ->
                            updateError = err.message ?: "Download failed"
                        }
                    }
                },
                onDismiss = { pendingUpdate = null }
            )
        }
    }
}
