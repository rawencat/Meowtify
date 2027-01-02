package com.meowtify.mobile.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class MeowtifyUiState(
    val tracks: Map<String, Track> = emptyMap(),
    val collections: List<PlaylistCollection> = emptyList(),
    val downloadConfig: DownloadConfig = DownloadConfig(),
    val hasNetworkConnection: Boolean = true,
    val activeDownload: DownloadTask? = null,
    val player: PlayerSnapshot = PlayerSnapshot(),
    val accentPreset: AccentPreset = AccentPreset.SPOTIFY_GREEN,
    val uiStyle: UiStyle = UiStyle.SPOTIFY,
    val appIcon: AppIconChoice = AppIconChoice.SPOTIFY,
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val librarySort: LibrarySort = LibrarySort.RECENTS,
    val libraryGridView: Boolean = false,
    val statusMessage: String? = null,
    val auth: AuthInfo = AuthInfo(),
    val isLoadingLibrary: Boolean = false,
    val isLoadingCollection: Boolean = false,
    val recentCollectionUris: List<String> = emptyList(),
    val pinnedStorageBytes: Long = 0L,
    val friends: List<FriendActivityItem> = emptyList(),
    val chats: List<ChatThread> = emptyList(),
    val stats: ListeningStats = ListeningStats(),
    val lastPlaybackDismissed: Boolean = false,
    val customWallpaperPath: String? = null,
    val wallpaperDim: Float = 0.42f,
    val wallpaperBlurDp: Float = 8f,
    val wallpaperCardAlpha: Float = 0.42f,
    val customAccentArgb: Long? = null,
    val showMeowtifyExtras: Boolean = false,
    val lyricsLiquidBg: Boolean = true,
    val lyricsDepthBlur: Boolean = true,
    val lyricsCascadeScroll: Boolean = true,
    val lyricsSoloDots: Boolean = true,
    val connectDevices: List<ConnectDevice> = emptyList(),
    val isLoadingDevices: Boolean = false
) {
    /** Top 4 recently opened playlists (falls back to first 4 library items). */
    val recentFourCollections: List<PlaylistCollection>
        get() {
            val byUri = collections.associateBy { it.uri }
            val ordered = recentCollectionUris.mapNotNull { byUri[it] }
            return (ordered + collections).distinctBy { it.uri }.take(4)
        }

    val isOffline: Boolean
        get() = !hasNetworkConnection || downloadConfig.forceOfflineMode

    val totalTracksCount: Int
        get() = if (tracks.isNotEmpty()) tracks.size else collections.sumOf { it.knownTotalCount }

    val downloadedTracksCount: Int
        get() = if (tracks.isNotEmpty()) {
            tracks.values.count { it.downloaded || it.isLocal }
        } else {
            collections.sumOf { it.knownDownloadedCount }
        }

    val usedStorageMb: Float
        get() = pinnedStorageBytes / (1024f * 1024f)

    fun tracksFor(collection: PlaylistCollection): List<Track> =
        collection.trackUris.mapNotNull { tracks[it] }

    fun downloadedCountFor(collection: PlaylistCollection): Int =
        if (collection.trackUris.isNotEmpty()) {
            tracksFor(collection).count { it.downloaded || it.isLocal }
        } else {
            collection.knownDownloadedCount
        }

    fun totalCountFor(collection: PlaylistCollection): Int =
        if (collection.trackUris.isNotEmpty()) {
            collection.trackUris.size
        } else {
            collection.knownTotalCount
        }

    fun canPlay(track: Track): Boolean =
        !isOffline || track.downloaded || track.isLocal

    fun currentTrack(): Track? =
        if (lastPlaybackDismissed) null else player.currentTrackUri?.let { tracks[it] }
}

class OfflineRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val configFile = File(context.filesDir, "download_config.json")
    private val recentsFile = File(context.filesDir, "recents.json")
    private val uiPrefsFile = File(context.filesDir, "ui_prefs.json")
    private val lastPlaybackFile = File(context.filesDir, "last_playback.json")
    private val statsFile = File(context.filesDir, "listening_stats.json")
    private val chatsFile = File(context.filesDir, "chats.json")
    private val eqFile = File(context.filesDir, "eq.json")
    private val wallpaperFile = File(context.filesDir, "custom_wallpaper.jpg")
    private val lyricsCacheDir = File(context.filesDir, "lyrics_cache").apply { mkdirs() }

    private val _state = MutableStateFlow(MeowtifyUiState())
    val state: StateFlow<MeowtifyUiState> = _state.asStateFlow()

    private var downloadJob: Job? = null
    private var playbackJob: Job? = null
    private var autoSyncJob: Job? = null
    private var activeCollectionUri: String? = null
    private var loginJob: Job? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null
    private val playCounts = mutableMapOf<String, Int>()
    private val artistCounts = mutableMapOf<String, Int>()
    private var totalPlays = 0
    private var totalMinutes = 0

    init {
        MeowtifyNative.initAndroidContext(context.applicationContext)
        MeowtifyNative.initDataDir(context.filesDir.absolutePath)
        CoverImageCache.init(context.applicationContext)
        PageCache.init(context.applicationContext)

        val savedConfig = loadConfig()
        val savedRecents = loadRecents()
        val savedUiStyle = loadUiStyle()
        val savedAppIcon = loadAppIcon()
        val savedEq = loadEq()
        val savedLast = loadLastPlayback()
        loadStats()
        val savedChats = loadChats()
        val pinnedBytes = runCatching { MeowtifyNative.pinnedSizeBytes() }.getOrDefault(0L)

        // Restore cached library immediately with NO mock data flash
        val cachedLibRaw = PageCache.get("library_v3")
        val initialTracks = mutableMapOf<String, Track>()
        if (savedLast != null) {
            initialTracks[savedLast.first.uri] = savedLast.first
        }

        _state.value = MeowtifyUiState(
            tracks = initialTracks,
            downloadConfig = savedConfig,
            hasNetworkConnection = checkCurrentNetwork(),
            uiStyle = savedUiStyle,
            appIcon = savedAppIcon,
            recentCollectionUris = savedRecents,
            pinnedStorageBytes = pinnedBytes,
            chats = savedChats,
            stats = buildStatsSnapshot(),
            customWallpaperPath = wallpaperFile.takeIf { it.exists() }?.absolutePath,
            wallpaperDim = loadWallpaperDim(),
            wallpaperBlurDp = loadWallpaperBlur(),
            wallpaperCardAlpha = loadWallpaperCardAlpha(),
            customAccentArgb = loadCustomAccentArgb(),
            showMeowtifyExtras = loadShowMeowtifyExtras(),
            lyricsLiquidBg = loadUiBool("lyrics_liquid_bg", true),
            lyricsDepthBlur = loadUiBool("lyrics_depth_blur", true),
            lyricsCascadeScroll = loadUiBool("lyrics_cascade_scroll", true),
            lyricsSoloDots = loadUiBool("lyrics_solo_dots", true),
            player = PlayerSnapshot(
                currentTrackUri = savedLast?.first?.uri,
                contextLabel = savedLast?.second ?: "Liked Songs",
                positionMs = savedLast?.third ?: 0L,
                isPlaying = false,
                eq = savedEq
            )
        )

        if (cachedLibRaw != null) {
            applyLibraryJson(cachedLibRaw, showToast = false)
        }

        MeowtifyNative.setAudioQuality(savedConfig.quality.ordinal)
        registerConnectivityMonitor()
        startPlaybackTicker()
        startAutoLibrarySync()
        restoreSpotifySession()
    }

    /** Tracks the currently viewed playlist/collection so auto-sync updates it immediately. */
    fun setActiveCollection(collectionUri: String?) {
        activeCollectionUri = collectionUri
    }

    /** Periodically syncs Spotify library & active playlist so external changes appear automatically. */
    private fun startAutoLibrarySync() {
        autoSyncJob?.cancel()
        autoSyncJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(20_000L)
                val s = _state.value
                if (!s.auth.loggedIn || s.isOffline) continue
                runCatching {
                    val libRaw = MeowtifyNative.loadLibrary()
                    val libObj = JSONObject(libRaw)
                    if (libObj.optBoolean("ok", false)) {
                        PageCache.put("library_v3", libRaw)
                        applyLibraryJson(libRaw, showToast = false)
                    }
                }
                val openUri = activeCollectionUri
                if (!openUri.isNullOrBlank()) {
                    runCatching {
                        val colRaw = MeowtifyNative.loadCollection(openUri)
                        val colObj = JSONObject(colRaw)
                        if (colObj.optBoolean("ok", false)) {
                            PageCache.put("col_v3_$openUri", colRaw)
                            applyCollectionJson(openUri, colRaw)
                        }
                    }
                }
            }
        }
    }

    private fun restoreSpotifySession() {
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.restoreSession()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            if (obj != null && obj.optBoolean("logged_in", false)) {
                val user = obj.optString("username").ifBlank { "Spotify User" }
                _state.update {
                    it.copy(
                        auth = AuthInfo(
                            loggedIn = true,
                            username = user,
                            displayName = user,
                            sessionChecked = true
                        )
                    )
                }
                // Apply saved EQ right away on the spawned player
                val eq = _state.value.player.eq
                applyNativeEq(eq)
                loadProfile()
                refreshRealLibrary()
                loadFriends()
            } else {
                _state.update {
                    it.copy(auth = it.auth.copy(sessionChecked = true, loggedIn = false))
                }
            }
        }
    }

    fun loadProfile() {
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.loadProfile()
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@launch
            if (obj.has("error")) return@launch
            val display = obj.optString("display_name").ifBlank { obj.optString("username") }
            val avatar = obj.optString("avatar_url").takeIf { it.isNotBlank() }
            _state.update { s ->
                s.copy(
                    auth = s.auth.copy(
                        displayName = display.ifBlank { s.auth.displayName },
                        avatarUrl = avatar ?: s.auth.avatarUrl
                    )
                )
            }
        }
    }

    fun loadFriends() {
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.loadFriends()
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@launch
            val arr = obj.optJSONArray("friends") ?: return@launch
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val f = arr.getJSONObject(i)
                    add(
                        FriendActivityItem(
                            userName = f.optString("user_name"),
                            userAvatar = f.optString("user_avatar").takeIf { it.isNotBlank() },
                            trackTitle = f.optString("track_title"),
                            artistNames = f.optString("artist_names"),
                            trackUri = f.optString("track_uri"),
                            artUrl = f.optString("art_url").takeIf { it.isNotBlank() },
                            contextName = f.optString("context_name"),
                            playing = f.optBoolean("playing", false),
                            timestamp = f.optLong("timestamp", 0L)
                        )
                    )
                }
            }
            _state.update { s ->
                val mergedChats = if (s.chats.isEmpty() && items.isNotEmpty()) {
                    items.take(8).map { fr ->
                        ChatThread(
                            id = "friend:${fr.userName}",
                            name = fr.userName,
                            avatarUrl = fr.userAvatar,
                            lastMessage = "Listening to ${fr.trackTitle} — ${fr.artistNames}",
                            dateLabel = if (fr.playing) "Now" else "Recent",
                            sharedTrack = "${fr.trackTitle} — ${fr.artistNames}"
                        )
                    }
                } else s.chats
                s.copy(friends = items, chats = mergedChats)
            }
        }
    }

    fun sendChatMessage(threadId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val msg = ChatMessage(text = trimmed, fromMe = true, timeLabel = "Now")
        _state.update { s ->
            val updated = s.chats.map { th ->
                if (th.id == threadId) {
                    th.copy(
                        lastMessage = trimmed,
                        dateLabel = "Now",
                        unreadCount = 0,
                        messages = th.messages + msg
                    )
                } else th
            }
            s.copy(chats = updated)
        }
        saveChats(_state.value.chats)
    }

    fun startSpotifyDeviceLogin() {
        loginJob?.cancel()
        _state.update {
            it.copy(auth = it.auth.copy(deviceAuth = DeviceAuthState(isLoading = true)))
        }
        loginJob = scope.launch(Dispatchers.IO) {
            val clientId = "65b708073fc0480ea92a077233ca87bd"
            val scopes = "streaming playlist-read-private playlist-modify-private playlist-modify-public ugc-image-upload user-read-private user-read-email user-library-read user-follow-read user-follow-modify user-read-playback-state user-modify-playback-state app-remote-control"
            val ua = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

            fun postForm(urlStr: String, formBody: String): Pair<Int, String> {
                val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 10000
                    readTimeout = 15000
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                    setRequestProperty("User-Agent", ua)
                    setRequestProperty("Connection", "close")
                }
                return try {
                    conn.outputStream.use { it.write(formBody.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                    code to body
                } finally {
                    conn.disconnect()
                }
            }

            // Use Android's native HttpURLConnection (OS DNS, TLS, IPv4/IPv6 & Wi-Fi/cellular handoff)
            val authResp = runCatching {
                val form = "client_id=$clientId&scope=${java.net.URLEncoder.encode(scopes, "UTF-8")}"
                postForm("https://accounts.spotify.com/oauth2/device/authorize", form)
            }.getOrNull()

            val obj = if (authResp != null && authResp.first == 200) {
                runCatching { JSONObject(authResp.second) }.getOrNull()
            } else {
                // Fallback to Rust bridge if needed
                runCatching { JSONObject(MeowtifyNative.startDeviceLogin()) }.getOrNull()
            }
            val err = obj?.optString("error").orEmpty()
            if (obj == null || err.isNotBlank() || obj.optString("device_code").isBlank()) {
                val detail = when {
                    err.isNotBlank() -> err
                    authResp != null && authResp.first != 200 -> "Spotify returned HTTP ${authResp.first}"
                    else -> "Could not reach Spotify login. Check your connection."
                }
                _state.update {
                    it.copy(auth = it.auth.copy(deviceAuth = DeviceAuthState(error = detail)))
                }
                return@launch
            }
            val deviceCode = obj.optString("device_code")
            val userCode = obj.optString("user_code")
            val url = obj.optString("verification_uri_complete").ifBlank { obj.optString("verification_uri") }
            val intervalMs = (obj.optLong("interval", 5L).coerceAtLeast(2L)) * 1000L

            _state.update {
                it.copy(
                    auth = it.auth.copy(
                        deviceAuth = DeviceAuthState(
                            isLoading = false,
                            userCode = userCode,
                            verificationUrl = url,
                            deviceCode = deviceCode
                        )
                    )
                )
            }

            var pollIntervalMs = intervalMs
            val expiresAtMs = System.currentTimeMillis() + (obj.optLong("expires_in", 300L) * 1000L)
            val pollForm = "grant_type=${java.net.URLEncoder.encode("urn:ietf:params:oauth:grant-type:device_code", "UTF-8")}" +
                "&device_code=${java.net.URLEncoder.encode(deviceCode, "UTF-8")}" +
                "&client_id=$clientId"

            while (isActive) {
                if (System.currentTimeMillis() >= expiresAtMs) {
                    _state.update {
                        it.copy(
                            auth = it.auth.copy(
                                deviceAuth = DeviceAuthState(error = "Login expired. Try again.")
                            )
                        )
                    }
                    return@launch
                }
                delay(pollIntervalMs)
                val tokenResp = runCatching {
                    postForm("https://accounts.spotify.com/api/token", pollForm)
                }.getOrNull()

                if (tokenResp == null) {
                    // Network switched while app was in Spotify; retry quietly until deadline
                    continue
                }
                val (statusCode, rawBody) = tokenResp
                val bodyJson = runCatching { JSONObject(rawBody) }.getOrNull()
                if (statusCode == 200 && bodyJson != null && bodyJson.optString("access_token").isNotBlank()) {
                    val access = bodyJson.optString("access_token")
                    val refresh = bodyJson.optString("refresh_token")
                    val expiresIn = bodyJson.optLong("expires_in", 3600L)
                    val grantedScope = bodyJson.optString("scope", "")

                    val attachRaw = MeowtifyNative.attachDeviceSession(access, refresh, expiresIn, grantedScope)
                    val attach = runCatching { JSONObject(attachRaw) }.getOrNull()
                    if (attach?.optString("status") == "approved") {
                        val user = attach.optString("username").ifBlank { "Spotify User" }
                        _state.update {
                            it.copy(
                                auth = AuthInfo(
                                    loggedIn = true,
                                    username = user,
                                    displayName = user,
                                    sessionChecked = true
                                ),
                                statusMessage = "Signed in as $user"
                            )
                        }
                        applyNativeEq(_state.value.player.eq)
                        loadProfile()
                        refreshRealLibrary()
                        loadFriends()
                    } else {
                        _state.update {
                            it.copy(
                                auth = it.auth.copy(
                                    deviceAuth = DeviceAuthState(
                                        error = attach?.optString("error").orEmpty().ifBlank { "Failed to save Spotify session" }
                                    )
                                )
                            )
                        }
                    }
                    return@launch
                }

                when (bodyJson?.optString("error")) {
                    "authorization_pending", "" -> continue
                    "slow_down" -> {
                        pollIntervalMs = (pollIntervalMs + 5000L).coerceAtMost(30000L)
                    }
                    "expired_token", "access_denied" -> {
                        _state.update {
                            it.copy(
                                auth = it.auth.copy(
                                    deviceAuth = DeviceAuthState(error = "Login ${bodyJson.optString("error").replace('_', ' ')}")
                                )
                            )
                        }
                        return@launch
                    }
                    else -> {
                        if (statusCode == 408 || statusCode == 429 || statusCode >= 500) continue
                        val desc = bodyJson?.optString("error_description").orEmpty()
                            .ifBlank { bodyJson?.optString("error").orEmpty() }
                            .ifBlank { "Spotify login failed (HTTP $statusCode)" }
                        _state.update {
                            it.copy(auth = it.auth.copy(deviceAuth = DeviceAuthState(error = desc)))
                        }
                        return@launch
                    }
                }
            }
        }
    }

    fun logoutSpotify() {
        scope.launch(Dispatchers.IO) {
            MeowtifyNative.logout()
            PageCache.clear()
            _state.update {
                it.copy(
                    auth = AuthInfo(loggedIn = false, sessionChecked = true),
                    collections = emptyList(),
                    tracks = emptyMap(),
                    friends = emptyList(),
                    statusMessage = "Signed out of Spotify"
                )
            }
        }
    }

    fun refreshRealLibrary() {
        scope.launch(Dispatchers.IO) {
            PageCache.get("library_v3")?.let { cached ->
                applyLibraryJson(cached, showToast = false)
            }
            if (_state.value.isOffline) return@launch
            _state.update { it.copy(isLoadingLibrary = true) }
            val raw = MeowtifyNative.loadLibrary()
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            val cols = obj?.optJSONArray("collections")
            if (cols != null && cols.length() > 0) {
                PageCache.put("library_v3", raw)
                applyLibraryJson(raw, showToast = true)
            }
            refreshPinnedBytes()
            _state.update { it.copy(isLoadingLibrary = false) }
        }
    }

    private fun applyLibraryJson(raw: String, showToast: Boolean) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val cols = obj.optJSONArray("collections") ?: return
        if (cols.length() == 0) return
        val parsedCols = mutableListOf<PlaylistCollection>()
        val existingByUri = _state.value.collections.associateBy { it.uri }
        for (i in 0 until cols.length()) {
            val c = cols.getJSONObject(i)
            val uri = c.optString("uri")
            val kind = when (c.optString("kind")) {
                "LIKED_SONGS" -> CollectionKind.LIKED_SONGS
                "ALBUM" -> CollectionKind.ALBUM
                else -> CollectionKind.PLAYLIST
            }
            val color = c.optLong("color", 0xFF1DB954L) or 0xFF000000L
            val artUrl = c.optString("art_url").takeIf { it.isNotBlank() }
            val knownDl = c.optInt("downloaded_count", 0)
            val knownTotal = c.optInt("total_count", 0)
            val existing = existingByUri[uri]
            parsedCols.add(
                PlaylistCollection(
                    uri = uri,
                    title = c.optString("title"),
                    subtitle = c.optString("subtitle"),
                    owner = c.optString("owner").ifBlank { "Spotify" },
                    kind = kind,
                    artColorStart = color,
                    artColorEnd = 0xFF121212L,
                    artUrl = artUrl ?: existing?.artUrl,
                    trackUris = existing?.trackUris ?: emptyList(),
                    downloadEnabled = knownDl > 0 || (existing?.downloadEnabled == true),
                    knownTotalCount = maxOf(knownTotal, existing?.knownTotalCount ?: 0),
                    knownDownloadedCount = maxOf(knownDl, existing?.knownDownloadedCount ?: 0)
                )
            )
        }
        _state.update {
            it.copy(
                collections = parsedCols,
                statusMessage = if (showToast) "Synced ${parsedCols.size} items from Spotify" else it.statusMessage
            )
        }
    }

    fun markCollectionOpened(collectionUri: String) {
        val next = (listOf(collectionUri) + _state.value.recentCollectionUris)
            .distinct()
            .take(12)
        _state.update { it.copy(recentCollectionUris = next) }
        scope.launch(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray()
                next.forEach { arr.put(it) }
                recentsFile.writeText(arr.toString())
            }
        }
    }

    fun loadRealCollectionTracks(collectionUri: String) {
        markCollectionOpened(collectionUri)
        val cacheKey = "col:$collectionUri"
        scope.launch(Dispatchers.IO) {
            val cached = PageCache.get(cacheKey)
            if (cached != null) {
                applyCollectionJson(collectionUri, cached)
            } else {
                _state.update { it.copy(isLoadingCollection = true) }
            }
            if (!_state.value.isOffline && _state.value.auth.loggedIn) {
                val raw = MeowtifyNative.loadCollection(collectionUri)
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                if (obj?.optJSONArray("tracks") != null) {
                    PageCache.put(cacheKey, raw)
                    applyCollectionJson(collectionUri, raw)
                }
            }
            _state.update { it.copy(isLoadingCollection = false) }
        }
    }

    private fun applyCollectionJson(collectionUri: String, raw: String) {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val arr = obj.optJSONArray("tracks") ?: return
        val newTracks = mutableMapOf<String, Track>()
        val uris = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val t = arr.getJSONObject(i)
            val uri = t.optString("uri")
            if (uri.isBlank()) continue
            val color = t.optLong("color", 0xFF1DB954L) or 0xFF000000L
            val isLocal = t.optBoolean("is_local", false)
            // Always verify actual pinned status directly from Rust AudioCache
            val pinned = isLocal || t.optBoolean("downloaded", false) || MeowtifyNative.isTrackPinned(uri)
            val artUrl = t.optString("art_url").takeIf { it.isNotBlank() }
            val existing = _state.value.tracks[uri]
            newTracks[uri] = Track(
                uri = uri,
                title = t.optString("title"),
                artistNames = t.optString("artist_names"),
                albumName = t.optString("album_name"),
                durationMs = t.optLong("duration_ms", 0L),
                artColorStart = color,
                artColorEnd = 0xFF181818L,
                artUrl = artUrl ?: existing?.artUrl,
                canvasUrl = existing?.canvasUrl,
                explicit = t.optBoolean("explicit", false),
                isLocal = isLocal,
                downloaded = pinned,
                liked = existing?.liked ?: (collectionUri == "spotify:collection:tracks"),
                lyrics = existing?.lyrics ?: emptyList(),
                rawJson = t.optJSONObject("raw")?.toString() ?: existing?.rawJson
            )
            uris.add(uri)
        }
        val collectionArtUrl = obj.optString("art_url").takeIf { it.isNotBlank() }
        val dlCount = newTracks.values.count { it.downloaded || it.isLocal }
        if (uris.isNotEmpty()) {
            _state.update { s ->
                s.copy(
                    tracks = s.tracks + newTracks,
                    collections = s.collections.map {
                        if (it.uri == collectionUri) {
                            it.copy(
                                trackUris = uris,
                                artUrl = collectionArtUrl ?: it.artUrl,
                                knownTotalCount = uris.size,
                                knownDownloadedCount = dlCount,
                                downloadEnabled = dlCount == uris.size
                            )
                        } else it
                    }
                )
            }
        }
    }

    fun clearCache() {
        scope.launch(Dispatchers.IO) {
            CoverImageCache.clear()
            PageCache.clear()
            _state.update { it.copy(statusMessage = "Cleared image & page cache") }
        }
    }

    private fun refreshPinnedBytes() {
        val bytes = runCatching { MeowtifyNative.pinnedSizeBytes() }.getOrDefault(0L)
        _state.update { it.copy(pinnedStorageBytes = bytes) }
    }

    private fun checkCurrentNetwork(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Throwable) {
            true
        }
    }

    private fun registerConnectivityMonitor() {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _state.update { it.copy(hasNetworkConnection = true) }
                }

                override fun onLost(network: Network) {
                    val stillOnline = checkCurrentNetwork()
                    _state.update {
                        it.copy(
                            hasNetworkConnection = stillOnline,
                            statusMessage = if (!stillOnline) "No connection — switched to offline library" else null
                        )
                    }
                }
            }
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, cb)
            connectivityCallback = cb
        } catch (_: Throwable) {
        }
    }

    private fun startPlaybackTicker() {
        playbackJob?.cancel()
        var lastNativeError: String? = null
        var lastObservedUri: String? = null
        var lastPersistMs = 0L
        var lastPresenceMs = 0L
        playbackJob = scope.launch {
            while (isActive) {
                delay(250L)
                val nowWall = System.currentTimeMillis()
                // Enforce active sleep timer countdown
                val timerEnd = _state.value.player.sleepTimerEndMs
                if (timerEnd > 0L && nowWall >= timerEnd) {
                    _state.update {
                        it.copy(
                            player = it.player.copy(sleepTimerMinutes = 0, sleepTimerEndMs = 0L, isPlaying = false),
                            statusMessage = "Sleep timer finished — playback paused"
                        )
                    }
                    withContext(Dispatchers.IO) { MeowtifyNative.togglePause() }
                }

                val snap = _state.value
                val current = snap.player.currentTrackUri?.let { snap.tracks[it] } ?: continue
                if (snap.auth.loggedIn && current.rawJson != null) {
                    val raw = withContext(Dispatchers.IO) { MeowtifyNative.playerSnapshot() }
                    val obj = runCatching { JSONObject(raw) }.getOrNull()
                    if (obj != null && obj.optBoolean("active", false)) {
                        val nativeErr = obj.optString("error").takeIf { it.isNotBlank() && it != "null" }
                        val errToShow = if (nativeErr != null && nativeErr != lastNativeError) {
                            lastNativeError = nativeErr
                            nativeErr
                        } else null

                        val liveUri = obj.optString("uri")
                        val liveTitle = obj.optString("title")
                        val liveArtists = obj.optString("artist_names")
                        val liveAlbum = obj.optString("album_name")
                        val liveArtUrl = obj.optString("art_url").takeIf { it.isNotBlank() }
                        val liveColor = obj.optLong("color", 0xFF455A64L) or 0xFF000000L
                        val liveDuration = obj.optLong("duration_ms", 0L)
                        val liveCtxLabel = obj.optString("context_label").takeIf { it.isNotBlank() }
                        val liveCtxUri = obj.optString("context_uri")
                        val liveFormat = obj.optString("format_label").takeIf { it.isNotBlank() }
                        val liveShuffle = obj.optBoolean("shuffle", snap.player.shuffle)
                        val liveRepeat = when (obj.optString("repeat")) {
                            "Context" -> RepeatMode.ALL
                            "Track" -> RepeatMode.ONE
                            else -> RepeatMode.OFF
                        }
                        val posMs = obj.optLong("position_ms", snap.player.positionMs)
                        val isPlaying = obj.optBoolean("playing", false) && !obj.optBoolean("paused", false)
                        val trackChanged = liveUri.isNotBlank() && liveUri != lastObservedUri

                        if (trackChanged) {
                            // End-of-track sleep timer check
                            if (snap.player.sleepEndOfTrack && lastObservedUri != null) {
                                _state.update {
                                    it.copy(
                                        player = it.player.copy(sleepEndOfTrack = false, sleepTimerMinutes = 0, isPlaying = false),
                                        statusMessage = "Sleep timer: stopped after track"
                                    )
                                }
                                withContext(Dispatchers.IO) { MeowtifyNative.togglePause() }
                            }
                            lastObservedUri = liveUri
                            lastNativeError = null
                            loadLyricsForTrack(liveUri)
                            loadCanvasForTrack(liveUri)
                            recordPlay(liveTitle.ifBlank { current.title }, liveArtists.ifBlank { current.artistNames })
                        }

                        // Report REAL live Spotify Connect state + protobuf presence so Spotify & Discord update!
                        if (snap.auth.loggedIn && liveUri.isNotBlank() && (trackChanged || nowWall - lastPresenceMs > 8_000L)) {
                            lastPresenceMs = nowWall
                            val trackMeta = snap.tracks[liveUri]
                            val repTitle = liveTitle.ifBlank { trackMeta?.title ?: "" }
                            val repArtist = liveArtists.ifBlank { trackMeta?.artistNames ?: "" }
                            val repAlbum = liveAlbum.ifBlank { trackMeta?.albumName ?: "" }
                            val repArt = liveArtUrl ?: trackMeta?.artUrl ?: ""
                            val repDur = if (liveDuration > 0L) liveDuration else (trackMeta?.durationMs ?: 0L)
                            scope.launch(Dispatchers.IO) {
                                MeowtifyNative.reportPresenceV2(
                                    trackUri = liveUri,
                                    contextUri = liveCtxUri,
                                    title = repTitle,
                                    artist = repArtist,
                                    album = repAlbum,
                                    artUrl = repArt,
                                    durationMs = repDur,
                                    positionMs = posMs,
                                    isPlaying = isPlaying
                                )
                            }
                        }

                        _state.update { s ->
                            val existing = if (liveUri.isNotBlank()) s.tracks[liveUri] else null
                            val updatedTracks = if (liveUri.isNotBlank() && liveTitle.isNotBlank() &&
                                (existing == null || (existing.artUrl.isNullOrBlank() && liveArtUrl != null))
                            ) {
                                s.tracks + (liveUri to Track(
                                    uri = liveUri,
                                    title = liveTitle,
                                    artistNames = liveArtists,
                                    albumName = liveAlbum,
                                    durationMs = if (liveDuration > 0L) liveDuration else (existing?.durationMs ?: 180_000L),
                                    artColorStart = liveColor,
                                    artColorEnd = 0xFF181818L,
                                    artUrl = liveArtUrl ?: existing?.artUrl,
                                    canvasUrl = existing?.canvasUrl,
                                    downloaded = existing?.downloaded ?: false,
                                    liked = existing?.liked ?: false,
                                    lyrics = existing?.lyrics ?: emptyList(),
                                    rawJson = existing?.rawJson
                                ))
                            } else s.tracks

                            s.copy(
                                tracks = updatedTracks,
                                player = s.player.copy(
                                    currentTrackUri = if (liveUri.isNotBlank()) liveUri else s.player.currentTrackUri,
                                    contextLabel = liveCtxLabel ?: s.player.contextLabel,
                                    contextUri = liveCtxUri.ifBlank { s.player.contextUri },
                                    formatLabel = liveFormat ?: s.player.formatLabel,
                                    positionMs = posMs,
                                    isPlaying = isPlaying || obj.optBoolean("audio_loading", false),
                                    shuffle = liveShuffle,
                                    repeatMode = liveRepeat
                                ),
                                statusMessage = errToShow ?: s.statusMessage
                            )
                        }

                        val now = System.currentTimeMillis()
                        if (now - lastPersistMs > 4_000L) {
                            lastPersistMs = now
                            saveLastPlayback()
                        }
                    }
                }
            }
        }
    }

    private fun lyricsFileFor(trackUri: String): File {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(trackUri.toByteArray())
            .take(16)
            .joinToString("") { "%02x".format(it) }
        return File(lyricsCacheDir, "$digest.json")
    }

    private fun parseLyricsJson(raw: String): List<LyricLine> {
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val linesArr = obj.optJSONArray("lines") ?: return emptyList()
        return buildList {
            for (i in 0 until linesArr.length()) {
                val item = linesArr.getJSONObject(i)
                val words = item.optString("words")
                if (words.isBlank()) continue
                val sylArr = item.optJSONArray("syllables")
                val syllables = buildList {
                    if (sylArr != null) {
                        for (j in 0 until sylArr.length()) {
                            val sy = sylArr.getJSONObject(j)
                            add(
                                LyricSyllable(
                                    startByte = sy.optInt("start", 0),
                                    startMs = sy.optLong("start_ms", 0L),
                                    endMs = if (sy.isNull("end_ms")) null else sy.optLong("end_ms")
                                )
                            )
                        }
                    }
                }
                add(
                    LyricLine(
                        timeMs = item.optLong("start_ms", 0L),
                        text = words,
                        endMs = if (item.isNull("end_ms")) null else item.optLong("end_ms"),
                        syllables = syllables,
                        translation = item.optString("translation").takeIf { it.isNotBlank() && it != "null" },
                        backgroundWords = item.optString("background_words").takeIf { it.isNotBlank() && it != "null" }
                    )
                )
            }
        }
    }

    private fun saveLyricsToDisk(trackUri: String, raw: String) {
        if (raw.isBlank()) return
        runCatching {
            val file = lyricsFileFor(trackUri)
            if (parseLyricsJson(raw).isNotEmpty()) {
                file.writeText(raw)
            }
        }
    }

    private fun loadLyricsFromDisk(trackUri: String): List<LyricLine> {
        return runCatching {
            val file = lyricsFileFor(trackUri)
            if (file.exists() && file.length() > 0L) parseLyricsJson(file.readText()) else emptyList()
        }.getOrDefault(emptyList())
    }

    private fun cacheLyricsForTrackBlocking(trackUri: String) {
        if (!_state.value.auth.loggedIn || _state.value.isOffline) return
        val file = lyricsFileFor(trackUri)
        if (file.exists() && file.length() > 0L) return
        runCatching {
            val raw = MeowtifyNative.loadLyrics(trackUri)
            saveLyricsToDisk(trackUri, raw)
        }
    }

    private fun loadLyricsForTrack(trackUri: String) {
        scope.launch(Dispatchers.IO) {
            // Always try offline cached lyrics first (works with zero connection!)
            val cached = loadLyricsFromDisk(trackUri)
            if (cached.isNotEmpty()) {
                _state.update { s ->
                    val existing = s.tracks[trackUri] ?: return@update s
                    s.copy(tracks = s.tracks + (trackUri to existing.copy(lyrics = cached)))
                }
                return@launch
            }
            if (!_state.value.auth.loggedIn || _state.value.isOffline) return@launch
            val raw = MeowtifyNative.loadLyrics(trackUri)
            val parsed = parseLyricsJson(raw)
            if (parsed.isNotEmpty()) {
                saveLyricsToDisk(trackUri, raw)
                _state.update { s ->
                    val existing = s.tracks[trackUri] ?: return@update s
                    s.copy(tracks = s.tracks + (trackUri to existing.copy(lyrics = parsed)))
                }
            }
        }
    }

    private fun loadCanvasForTrack(trackUri: String) {
        if (!_state.value.auth.loggedIn || _state.value.isOffline) return
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.loadCanvas(trackUri)
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@launch
            val url = obj.optString("url").takeIf { it.isNotBlank() } ?: return@launch
            _state.update { s ->
                val existing = s.tracks[trackUri] ?: return@update s
                s.copy(tracks = s.tracks + (trackUri to existing.copy(canvasUrl = url)))
            }
        }
    }

    fun playTrack(
        trackUri: String,
        contextUris: List<String>? = null,
        contextLabel: String? = null,
        contextUri: String? = null
    ) {
        val s = _state.value
        val track = s.tracks[trackUri] ?: return
        if (!s.canPlay(track)) {
            _state.update {
                it.copy(statusMessage = "\"${track.title}\" is not downloaded for offline playback")
            }
            return
        }
        if (s.auth.loggedIn && track.rawJson != null) {
            scope.launch(Dispatchers.IO) {
                val contextRaw = contextUris?.mapNotNull { s.tracks[it]?.rawJson }
                if (contextRaw != null && contextRaw.size > 1) {
                    val startIdx = contextUris.indexOf(trackUri).coerceAtLeast(0)
                    val arr = JSONArray()
                    contextRaw.forEach { arr.put(JSONObject(it)) }
                    MeowtifyNative.playContextJson(
                        label = contextLabel ?: s.player.contextLabel,
                        uri = contextUri ?: "",
                        tracksJson = arr.toString(),
                        start = startIdx
                    )
                } else {
                    MeowtifyNative.playTrackJson(track.rawJson)
                }
            }
        }
        _state.update { curr ->
            val newQueue = contextUris
                ?.filter { it != trackUri }
                ?: curr.player.queueUris.filter { it != trackUri }
            curr.copy(
                lastPlaybackDismissed = false,
                player = curr.player.copy(
                    currentTrackUri = trackUri,
                    contextLabel = contextLabel ?: curr.player.contextLabel,
                    isPlaying = true,
                    positionMs = 0L,
                    queueUris = newQueue
                )
            )
        }
        loadLyricsForTrack(trackUri)
        loadCanvasForTrack(trackUri)
        saveLastPlayback()
    }

    fun dismissLastPlayback() {
        _state.update {
            it.copy(
                lastPlaybackDismissed = true,
                player = it.player.copy(isPlaying = false)
            )
        }
        scope.launch(Dispatchers.IO) {
            MeowtifyNative.togglePause()
            runCatching { lastPlaybackFile.delete() }
        }
    }

    fun togglePlayPause() {
        val currentState = _state.value
        val curTrack = currentState.currentTrack() ?: return
        if (!currentState.player.isPlaying && !currentState.canPlay(curTrack)) {
            _state.update { it.copy(statusMessage = "\"${curTrack.title}\" isn't downloaded") }
            return
        }
        if (currentState.auth.loggedIn && curTrack.rawJson != null) {
            scope.launch(Dispatchers.IO) {
                val snapRaw = MeowtifyNative.playerSnapshot()
                val snapObj = runCatching { JSONObject(snapRaw) }.getOrNull()
                val nativeUri = snapObj?.optString("uri").orEmpty()
                if (nativeUri.isBlank()) {
                    MeowtifyNative.playTrackJson(curTrack.rawJson)
                    if (currentState.player.positionMs > 0L) {
                        delay(200L)
                        MeowtifyNative.seekMs(currentState.player.positionMs)
                    }
                } else {
                    MeowtifyNative.togglePause()
                }
            }
        }
        _state.update { s ->
            s.copy(player = s.player.copy(isPlaying = !s.player.isPlaying))
        }
    }

    fun seekTo(positionMs: Long) {
        val s0 = _state.value
        val cur = s0.currentTrack()
        if (s0.auth.loggedIn && cur?.rawJson != null) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.seekMs(positionMs) }
        }
        _state.update { s ->
            val max = s.currentTrack()?.durationMs ?: 0L
            s.copy(player = s.player.copy(positionMs = positionMs.coerceIn(0L, max)))
        }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _state.update { it.copy(player = it.player.copy(volume = v)) }
        scope.launch(Dispatchers.IO) { MeowtifyNative.setVolume(v) }
    }

    fun skipNext() {
        val s0 = _state.value
        if (s0.auth.loggedIn && s0.currentTrack()?.rawJson != null) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.next() }
        }
    }

    fun skipPrev() {
        val s0 = _state.value
        if (s0.auth.loggedIn && s0.currentTrack()?.rawJson != null) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.previous() }
        }
    }

    fun toggleShuffle() {
        if (_state.value.auth.loggedIn) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.toggleShuffle() }
        }
        _state.update { it.copy(player = it.player.copy(shuffle = !it.player.shuffle)) }
    }

    fun cycleRepeat() {
        if (_state.value.auth.loggedIn) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.cycleRepeat() }
        }
        _state.update { s ->
            val next = when (s.player.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            s.copy(player = s.player.copy(repeatMode = next))
        }
    }

    fun toggleLike(trackUri: String) {
        val track = _state.value.tracks[trackUri] ?: return
        val nowLiked = !track.liked
        _state.update { s ->
            s.copy(
                tracks = s.tracks + (trackUri to track.copy(liked = nowLiked)),
                statusMessage = if (nowLiked) "Saved to Liked Songs" else "Removed from Liked Songs"
            )
        }
        if (_state.value.auth.loggedIn) {
            scope.launch(Dispatchers.IO) { MeowtifyNative.setTrackLiked(trackUri, nowLiked) }
        }
    }

    fun addToQueue(trackUri: String) {
        val track = _state.value.tracks[trackUri] ?: return
        _state.update { s ->
            val list = s.player.queueUris.toMutableList()
            list.add(trackUri)
            s.copy(
                player = s.player.copy(queueUris = list),
                statusMessage = "Added \"${track.title}\" to queue"
            )
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { s ->
            val list = s.player.queueUris.toMutableList()
            if (index !in list.indices) return@update s
            val removed = list.removeAt(index)
            s.copy(player = s.player.copy(queueUris = list, lastRemovedQueue = index to removed))
        }
    }

    fun undoRemoveFromQueue() {
        _state.update { s ->
            val (idx, uri) = s.player.lastRemovedQueue ?: return@update s
            val list = s.player.queueUris.toMutableList()
            list.add(idx.coerceIn(0, list.size), uri)
            s.copy(player = s.player.copy(queueUris = list, lastRemovedQueue = null))
        }
    }

    // Real 6-band Equalizer wired to meowtify-player::PlayerCommand::SetEqualizer
    fun setEqPreset(preset: String) {
        val gains = EqConfig.PRESETS[preset] ?: return
        val next = _state.value.player.eq.copy(enabled = true, preset = preset, gains = gains)
        updateEq(next)
    }

    fun setEqEnabled(enabled: Boolean) {
        updateEq(_state.value.player.eq.copy(enabled = enabled))
    }

    fun setEqBand(index: Int, gainDb: Float) {
        val gains = _state.value.player.eq.gains.toMutableList()
        if (index !in gains.indices) return
        gains[index] = gainDb.coerceIn(-6f, 6f)
        updateEq(_state.value.player.eq.copy(enabled = true, preset = "Custom", gains = gains))
    }

    fun setPitchSemitones(semitones: Float) {
        val clamped = semitones.coerceIn(-12f, 12f)
        // Switching pitch manually unlinks from varispeed so user gets exact independent control
        updateEq(_state.value.player.eq.copy(pitchSemitones = clamped, linkPitchSpeed = false))
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val cur = _state.value.player.eq
        val linkedPitch = if (cur.linkPitchSpeed) {
            (12.0 * kotlin.math.ln(clamped.toDouble()) / kotlin.math.ln(2.0)).toFloat().coerceIn(-12f, 12f)
        } else cur.pitchSemitones
        updateEq(cur.copy(speed = clamped, pitchSemitones = linkedPitch))
    }

    fun setLinkPitchSpeed(linked: Boolean) {
        val cur = _state.value.player.eq
        val pitch = if (linked) {
            (12.0 * kotlin.math.ln(cur.speed.toDouble()) / kotlin.math.ln(2.0)).toFloat().coerceIn(-12f, 12f)
        } else cur.pitchSemitones
        updateEq(cur.copy(linkPitchSpeed = linked, pitchSemitones = pitch))
    }

    fun toggleEqEffectFlag(flag: Int) {
        val cur = _state.value.player.eq
        val nextMask = cur.effectMask xor flag
        updateEq(cur.copy(effectMask = nextMask))
    }

    fun setReverbMix(mix: Float) {
        val cur = _state.value.player.eq
        val clamped = mix.coerceIn(0f, 0.75f)
        val nextMask = if (clamped > 0.02f) cur.effectMask or EqConfig.FX_REVERB else cur.effectMask
        updateEq(cur.copy(reverbMix = clamped, effectMask = nextMask))
    }

    fun setRotation8dSecs(secs: Float) {
        val cur = _state.value.player.eq
        updateEq(cur.copy(rotation8dSecs = secs.coerceIn(4f, 16f)))
    }

    fun applyDspPreset(preset: DspPreset, additive: Boolean = false) {
        val cur = _state.value.player.eq
        val newMask = if (preset.id == "normal") 0 else if (additive) (cur.effectMask or preset.addMask) else preset.addMask
        val newRev = if (preset.reverbMix > 0f) preset.reverbMix else if (additive) cur.reverbMix else 0.35f
        updateEq(
            cur.copy(
                speed = preset.speed,
                pitchSemitones = preset.pitchSemitones,
                linkPitchSpeed = preset.linkPitchSpeed,
                effectMask = newMask,
                reverbMix = newRev,
                rotation8dSecs = preset.rotation8dSecs
            )
        )
    }

    fun setEqEffect(effectIndex: Int) {
        val flag = when (effectIndex) {
            1 -> EqConfig.FX_UNDERWATER
            2 -> EqConfig.FX_WAVE
            3 -> EqConfig.FX_LOFI
            4 -> EqConfig.FX_PHONE
            5 -> EqConfig.FX_ECHO
            6 -> EqConfig.FX_CHORUS
            7 -> EqConfig.FX_REVERB
            else -> 0
        }
        if (flag == 0) {
            updateEq(_state.value.player.eq.copy(effectMask = 0, effectIndex = 0))
        } else {
            val cur = _state.value.player.eq
            updateEq(cur.copy(effectMask = cur.effectMask xor flag, effectIndex = effectIndex.coerceIn(0, 7)))
        }
    }

    fun resetSpeedAndPitch() {
        updateEq(
            _state.value.player.eq.copy(
                pitchSemitones = 0f,
                speed = 1.0f,
                linkPitchSpeed = true,
                effectMask = 0,
                reverbMix = 0.35f,
                rotation8dSecs = 8.0f,
                effectIndex = 0
            )
        )
    }

    fun setCustomWallpaper(uri: android.net.Uri) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    wallpaperFile.outputStream().use { out -> inp.copyTo(out) }
                }
                val tsPath = "${wallpaperFile.absolutePath}?t=${System.currentTimeMillis()}"
                _state.update { it.copy(customWallpaperPath = tsPath, statusMessage = "Custom wallpaper applied") }
            }.onFailure {
                _state.update { it.copy(statusMessage = "Could not load wallpaper image") }
            }
        }
    }

    fun setWallpaperDim(dim: Float) {
        val d = dim.coerceIn(0.05f, 0.90f)
        _state.update { it.copy(wallpaperDim = d) }
        saveUiPrefs()
    }

    fun setWallpaperBlur(blurDp: Float) {
        val b = blurDp.coerceIn(0f, 24f)
        _state.update { it.copy(wallpaperBlurDp = b) }
        saveUiPrefs()
    }

    fun setWallpaperCardAlpha(alpha: Float) {
        val a = alpha.coerceIn(0.16f, 0.85f)
        _state.update { it.copy(wallpaperCardAlpha = a) }
        saveUiPrefs()
    }

    fun setCustomAccentArgb(argb: Long?) {
        _state.update { it.copy(customAccentArgb = argb) }
        saveUiPrefs()
    }

    fun setShowMeowtifyExtras(show: Boolean) {
        _state.update { it.copy(showMeowtifyExtras = show) }
        saveUiPrefs()
    }

    fun setLyricsLiquidBg(on: Boolean) {
        _state.update { it.copy(lyricsLiquidBg = on) }
        saveUiPrefs()
    }

    fun setLyricsDepthBlur(on: Boolean) {
        _state.update { it.copy(lyricsDepthBlur = on) }
        saveUiPrefs()
    }

    fun setLyricsCascadeScroll(on: Boolean) {
        _state.update { it.copy(lyricsCascadeScroll = on) }
        saveUiPrefs()
    }

    fun setLyricsSoloDots(on: Boolean) {
        _state.update { it.copy(lyricsSoloDots = on) }
        saveUiPrefs()
    }

    fun clearCustomWallpaper() {
        scope.launch(Dispatchers.IO) {
            runCatching { wallpaperFile.delete() }
            _state.update { it.copy(customWallpaperPath = null, statusMessage = "Wallpaper removed") }
        }
    }

    private fun updateEq(eq: EqConfig) {
        _state.update { it.copy(player = it.player.copy(eq = eq)) }
        scope.launch(Dispatchers.IO) {
            applyNativeEq(eq)
            saveEq(eq)
        }
    }

    private fun applyNativeEq(eq: EqConfig) {
        val arr = JSONArray()
        eq.gains.forEach { arr.put(it.toDouble()) }
        MeowtifyNative.configureDspV2(
            enabled = eq.enabled,
            gainsJson = arr.toString(),
            pitchSemitones = eq.pitchSemitones,
            speed = eq.speed,
            linkPitchSpeed = eq.linkPitchSpeed,
            effectMask = eq.effectMask,
            reverbMix = eq.reverbMix,
            rotation8dSecs = eq.rotation8dSecs
        )
    }

    fun setUiStyle(style: UiStyle) {
        _state.update { it.copy(uiStyle = style) }
        saveUiPrefs()
    }

    fun setAppIcon(icon: AppIconChoice) {
        _state.update { it.copy(appIcon = icon, statusMessage = "App icon updated to ${icon.label}") }
        saveUiPrefs()
        applyLauncherIcon(icon)
    }

    private fun applyLauncherIcon(icon: AppIconChoice) {
        runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val basePkg = "com.meowtify.mobile"
            val aliases = mapOf(
                AppIconChoice.SPOTIFY to android.content.ComponentName(pkg, "$basePkg.IconSpotify"),
                AppIconChoice.TIDAL to android.content.ComponentName(pkg, "$basePkg.IconTidal"),
                AppIconChoice.APPLE_MUSIC to android.content.ComponentName(pkg, "$basePkg.IconApple"),
                AppIconChoice.GLASS to android.content.ComponentName(pkg, "$basePkg.IconGlass")
            )
            aliases.forEach { (choice, cn) ->
                val stateFlag = if (choice == icon) {
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    cn,
                    stateFlag,
                    android.content.pm.PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    private fun saveUiPrefs() {
        val s = _state.value
        scope.launch(Dispatchers.IO) {
            runCatching {
                val obj = JSONObject()
                    .put("ui_style", s.uiStyle.name)
                    .put("app_icon", s.appIcon.name)
                    .put("wallpaper_dim", s.wallpaperDim.toDouble())
                    .put("wallpaper_blur", s.wallpaperBlurDp.toDouble())
                    .put("wallpaper_card_alpha", s.wallpaperCardAlpha.toDouble())
                    .put("show_meowtify_extras", s.showMeowtifyExtras)
                    .put("lyrics_liquid_bg", s.lyricsLiquidBg)
                    .put("lyrics_depth_blur", s.lyricsDepthBlur)
                    .put("lyrics_cascade_scroll", s.lyricsCascadeScroll)
                    .put("lyrics_solo_dots", s.lyricsSoloDots)
                if (s.customAccentArgb != null) {
                    obj.put("custom_accent_argb", s.customAccentArgb)
                }
                uiPrefsFile.writeText(obj.toString())
            }
        }
    }

    private fun loadWallpaperDim(): Float = runCatching {
        if (!uiPrefsFile.exists()) return 0.42f
        JSONObject(uiPrefsFile.readText()).optDouble("wallpaper_dim", 0.42).toFloat().coerceIn(0.05f, 0.90f)
    }.getOrDefault(0.42f)

    private fun loadWallpaperBlur(): Float = runCatching {
        if (!uiPrefsFile.exists()) return 8f
        JSONObject(uiPrefsFile.readText()).optDouble("wallpaper_blur", 8.0).toFloat().coerceIn(0f, 24f)
    }.getOrDefault(8f)

    private fun loadWallpaperCardAlpha(): Float = runCatching {
        if (!uiPrefsFile.exists()) return 0.42f
        JSONObject(uiPrefsFile.readText()).optDouble("wallpaper_card_alpha", 0.42).toFloat().coerceIn(0.16f, 0.85f)
    }.getOrDefault(0.42f)

    private fun loadCustomAccentArgb(): Long? = runCatching {
        if (!uiPrefsFile.exists()) return null
        val o = JSONObject(uiPrefsFile.readText())
        if (o.has("custom_accent_argb")) o.getLong("custom_accent_argb") else null
    }.getOrNull()

    private fun loadShowMeowtifyExtras(): Boolean = loadUiBool("show_meowtify_extras", false)

    private fun loadUiBool(key: String, defaultValue: Boolean): Boolean = runCatching {
        if (!uiPrefsFile.exists()) return defaultValue
        JSONObject(uiPrefsFile.readText()).optBoolean(key, defaultValue)
    }.getOrDefault(defaultValue)

    fun setSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            _state.update {
                it.copy(
                    player = it.player.copy(sleepTimerMinutes = 0, sleepTimerEndMs = 0L, sleepEndOfTrack = false),
                    statusMessage = "Sleep timer turned off"
                )
            }
            return
        }
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        _state.update {
            it.copy(
                player = it.player.copy(sleepTimerMinutes = minutes, sleepTimerEndMs = endMs, sleepEndOfTrack = false),
                statusMessage = "Sleep timer set for $minutes min"
            )
        }
    }

    fun setSleepEndOfTrack() {
        _state.update {
            it.copy(
                player = it.player.copy(sleepTimerMinutes = -1, sleepTimerEndMs = 0L, sleepEndOfTrack = true),
                statusMessage = "Playback will stop at end of this track"
            )
        }
    }

    fun refreshConnectDevices() {
        _state.update { it.copy(isLoadingDevices = true) }
        val thisPhone = ConnectDevice(
            id = "this_phone",
            name = "This phone (Meowtify)",
            type = "Smartphone",
            isActive = true,
            isThisPhone = true,
            volumePercent = (_state.value.player.volume * 100).toInt()
        )
        scope.launch(Dispatchers.IO) {
            val list = mutableListOf(thisPhone)
            if (_state.value.auth.loggedIn && !_state.value.isOffline) {
                val raw = MeowtifyNative.listDevices()
                val obj = runCatching { JSONObject(raw) }.getOrNull()
                val arr = obj?.optJSONArray("devices")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val d = arr.getJSONObject(i)
                        val id = d.optString("id")
                        if (id.isNotBlank()) {
                            list.add(
                                ConnectDevice(
                                    id = id,
                                    name = d.optString("name", "Spotify Device"),
                                    type = d.optString("type", "Speaker"),
                                    isActive = d.optBoolean("is_active", false),
                                    isThisPhone = false,
                                    volumePercent = d.optInt("volume_percent", 100)
                                )
                            )
                        }
                    }
                }
            }
            _state.update { it.copy(connectDevices = list, isLoadingDevices = false) }
        }
    }

    fun transferToDevice(device: ConnectDevice) {
        if (device.isThisPhone) {
            _state.update {
                it.copy(
                    connectDevices = it.connectDevices.map { d -> d.copy(isActive = d.isThisPhone) },
                    statusMessage = "Playing on This phone (Meowtify)"
                )
            }
            return
        }
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.transferPlayback(device.id)
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            if (obj?.optBoolean("ok", false) == true) {
                _state.update {
                    it.copy(
                        connectDevices = it.connectDevices.map { d -> d.copy(isActive = d.id == device.id) },
                        statusMessage = "Transferred playback to ${device.name}"
                    )
                }
            } else {
                _state.update {
                    it.copy(statusMessage = obj?.optString("error") ?: "Could not transfer to ${device.name}")
                }
            }
        }
    }

    fun cycleSleepTimer() {
        val next = when (_state.value.player.sleepTimerMinutes) {
            0 -> 15
            15 -> 30
            30 -> 60
            else -> 0
        }
        setSleepTimerMinutes(next)
    }

    // -----------------------------------------------------------------------
    // REAL Offline Downloads (verifies actual Rust AudioCache pinning!)
    // -----------------------------------------------------------------------

    fun toggleTrackDownload(trackUri: String) {
        val s = _state.value
        val track = s.tracks[trackUri] ?: return
        if (track.downloaded) {
            scope.launch(Dispatchers.IO) {
                MeowtifyNative.removeTrackDownload(trackUri)
                refreshPinnedBytes()
            }
            _state.update { curr ->
                val updated = curr.tracks + (trackUri to track.copy(downloaded = false, sizeMb = 0f))
                curr.copy(tracks = updated, statusMessage = "Removed download for \"${track.title}\"")
            }
            return
        }
        if (s.isOffline) {
            _state.update { it.copy(statusMessage = "Disable Offline Mode to download") }
            return
        }
        scope.launch(Dispatchers.IO) {
            _state.update { it.copy(statusMessage = "Downloading \"${track.title}\"...") }
            val raw = MeowtifyNative.downloadTrack(trackUri)
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            if (obj != null && obj.optBoolean("ok", false)) {
                val bytes = obj.optLong("bytes", 0L)
                val mb = bytes / (1024f * 1024f)
                cacheLyricsForTrackBlocking(trackUri)
                refreshPinnedBytes()
                _state.update { curr ->
                    val existing = curr.tracks[trackUri] ?: return@update curr
                    curr.copy(
                        tracks = curr.tracks + (trackUri to existing.copy(downloaded = true, sizeMb = mb)),
                        statusMessage = "Downloaded \"${existing.title}\" (${"%.1f".format(mb)} MB)"
                    )
                }
            } else {
                val err = obj?.optString("error").orEmpty().ifBlank { "Download failed" }
                _state.update { it.copy(statusMessage = err) }
            }
        }
    }

    fun toggleCollectionDownload(collectionUri: String) {
        val s = _state.value
        val collection = s.collections.find { it.uri == collectionUri } ?: return
        val tracks = s.tracksFor(collection)
        val currentlyAllDone = tracks.isNotEmpty() && tracks.all { it.downloaded || it.isLocal }

        if (currentlyAllDone) {
            cancelActiveDownload()
            scope.launch(Dispatchers.IO) {
                tracks.forEach { if (!it.isLocal) MeowtifyNative.removeTrackDownload(it.uri) }
                refreshPinnedBytes()
            }
            _state.update { curr ->
                val updatedTracks = curr.tracks.toMutableMap()
                tracks.forEach { if (!it.isLocal) updatedTracks[it.uri] = it.copy(downloaded = false, sizeMb = 0f) }
                curr.copy(
                    tracks = updatedTracks,
                    collections = curr.collections.map {
                        if (it.uri == collectionUri) it.copy(downloadEnabled = false, knownDownloadedCount = 0) else it
                    },
                    statusMessage = "Removed offline downloads for \"${collection.title}\""
                )
            }
            return
        }

        if (s.isOffline) {
            _state.update { it.copy(statusMessage = "Cannot download while offline") }
            return
        }

        startRealCollectionDownload(collection)
    }

    private fun startRealCollectionDownload(collection: PlaylistCollection) {
        downloadJob?.cancel()
        downloadJob = scope.launch(Dispatchers.IO) {
            // Ensure we have the track list first
            if (collection.trackUris.isEmpty()) {
                val rawCol = MeowtifyNative.loadCollection(collection.uri)
                applyCollectionJson(collection.uri, rawCol)
            }
            val latestCol = _state.value.collections.find { it.uri == collection.uri } ?: return@launch
            val tracks = _state.value.tracksFor(latestCol)
            val missing = tracks.filter { !it.downloaded && !it.isLocal }
            if (missing.isEmpty()) {
                saveOfflineSnapshot(latestCol, tracks)
                _state.update { it.copy(statusMessage = "\"${latestCol.title}\" is already downloaded") }
                return@launch
            }

            var done = tracks.size - missing.size
            var failed = 0
            val total = tracks.size
            val limitBytes = _state.value.downloadConfig.storageLimitMb.toLong() * 1024L * 1024L

            _state.update {
                it.copy(
                    activeDownload = DownloadTask(
                        collectionUri = latestCol.uri,
                        collectionTitle = latestCol.title,
                        done = done,
                        total = total,
                        currentTrackTitle = missing.first().title
                    )
                )
            }

            var lastError = ""
            var consecutiveOffline = 0
            for (track in missing) {
                if (!isActive) break
                if (_state.value.downloadConfig.forceOfflineMode) break
                if (!checkCurrentNetwork()) {
                    consecutiveOffline += 1
                    if (consecutiveOffline <= 3) {
                        delay(1500L)
                        if (!checkCurrentNetwork()) continue
                    } else {
                        lastError = "No internet connection"
                        break
                    }
                } else {
                    consecutiveOffline = 0
                }
                if (limitBytes > 0L && MeowtifyNative.pinnedSizeBytes() >= limitBytes) {
                    _state.update {
                        it.copy(
                            activeDownload = null,
                            statusMessage = "Storage limit reached (${_state.value.downloadConfig.storageLimitMb / 1024} GB)"
                        )
                    }
                    return@launch
                }
                _state.update { curr ->
                    curr.copy(
                        activeDownload = curr.activeDownload?.copy(
                            done = done,
                            total = total,
                            currentTrackTitle = track.title
                        )
                    )
                }
                var downloadedOk = false
                var trackMb = 0f
                var attempt = 0
                while (attempt < 3 && isActive) {
                    attempt += 1
                    val raw = MeowtifyNative.downloadTrack(track.uri)
                    val obj = runCatching { JSONObject(raw) }.getOrNull()
                    if (obj != null && obj.optBoolean("ok", false)) {
                        trackMb = obj.optLong("bytes", 0L) / (1024f * 1024f)
                        downloadedOk = true
                        break
                    }
                    val err = obj?.optString("error").orEmpty()
                    lastError = err.ifBlank { "Download error" }
                    val isRateLimit = err.contains("429") || err.contains("rate", ignoreCase = true) || err.contains("too many", ignoreCase = true)
                    if (attempt < 3) {
                        delay(if (isRateLimit) 1800L * attempt else 450L * attempt)
                    }
                }
                if (downloadedOk) {
                    cacheLyricsForTrackBlocking(track.uri)
                    done += 1
                    _state.update { curr ->
                        val existing = curr.tracks[track.uri] ?: track
                        curr.copy(
                            tracks = curr.tracks + (track.uri to existing.copy(downloaded = true, sizeMb = trackMb)),
                            collections = curr.collections.map {
                                if (it.uri == latestCol.uri) it.copy(knownDownloadedCount = done, knownTotalCount = total) else it
                            },
                            activeDownload = curr.activeDownload?.copy(done = done)
                        )
                    }
                } else {
                    failed += 1
                }
                // Gentle pacing prevents Spotify CDN 429 rate-limits on long playlists
                delay(110L)
            }

            val finalTracks = _state.value.tracksFor(latestCol)
            saveOfflineSnapshot(latestCol, finalTracks)
            refreshPinnedBytes()
            _state.update {
                it.copy(
                    activeDownload = null,
                    statusMessage = when {
                        failed == 0 && lastError.isBlank() -> "Downloaded \"${latestCol.title}\" ($done/$total songs)"
                        lastError.isNotBlank() -> "Downloaded $done/$total songs ($failed failed · $lastError)"
                        else -> "Downloaded $done/$total songs ($failed failed)"
                    }
                )
            }
        }
    }

    private fun saveOfflineSnapshot(collection: PlaylistCollection, tracks: List<Track>) {
        runCatching {
            val rawTracks = JSONArray()
            tracks.forEach { t -> t.rawJson?.let { rawTracks.put(JSONObject(it)) } }
            val plJson = JSONObject()
                .put("uri", MeowtifyNative.canonicalUri(collection.uri))
                .put("title", collection.title)
                .put("description", collection.subtitle)
                .put("owner", collection.owner)
                .put("owner_id", "")
                .put("tracks", rawTracks)
                .put("uids", JSONArray())
                .put("total_tracks", tracks.size)
                .put("total_ms", tracks.sumOf { it.durationMs })
                .put("followers", 0)
            MeowtifyNative.saveOfflinePlaylist(plJson.toString())
        }
    }

    fun cancelActiveDownload() {
        downloadJob?.cancel()
        downloadJob = null
        _state.update { it.copy(activeDownload = null) }
    }

    fun clearAllDownloads() {
        cancelActiveDownload()
        scope.launch(Dispatchers.IO) {
            MeowtifyNative.removeAllPins()
            refreshPinnedBytes()
        }
        _state.update { curr ->
            val updatedTracks = curr.tracks.mapValues { (_, t) ->
                if (t.isLocal) t else t.copy(downloaded = false, sizeMb = 0f)
            }
            curr.copy(
                tracks = updatedTracks,
                collections = curr.collections.map { it.copy(downloadEnabled = false, knownDownloadedCount = 0) },
                pinnedStorageBytes = 0L,
                statusMessage = "Cleared all offline downloads"
            )
        }
    }

    fun updateDownloadConfig(transform: (DownloadConfig) -> DownloadConfig) {
        _state.update { curr ->
            val nextConfig = transform(curr.downloadConfig)
            val msg = when {
                nextConfig.forceOfflineMode && !curr.downloadConfig.forceOfflineMode ->
                    "Offline Mode enabled — non-downloaded tracks are grayed out"
                !nextConfig.forceOfflineMode && curr.downloadConfig.forceOfflineMode ->
                    "Back online — full streaming enabled"
                else -> curr.statusMessage
            }
            curr.copy(downloadConfig = nextConfig, statusMessage = msg)
        }
        saveConfig(_state.value.downloadConfig)
        MeowtifyNative.setAudioQuality(_state.value.downloadConfig.quality.ordinal)
    }

    fun setAccentPreset(preset: AccentPreset) {
        _state.update { it.copy(accentPreset = preset) }
    }

    fun createSpotifyPlaylist(name: String, trackUris: List<String>) {
        if (!_state.value.auth.loggedIn || _state.value.isOffline) return
        scope.launch(Dispatchers.IO) {
            val arr = JSONArray()
            trackUris.forEach { arr.put(it) }
            val raw = MeowtifyNative.createPlaylist(name, arr.toString())
            val obj = runCatching { JSONObject(raw) }.getOrNull()
            if (obj?.optBoolean("ok", false) == true) {
                _state.update { it.copy(statusMessage = "Created playlist \"$name\"") }
                refreshRealLibrary()
            } else {
                _state.update { it.copy(statusMessage = obj?.optString("error") ?: "Could not create playlist") }
            }
        }
    }

    fun playFirstSearchMatch(query: String) {
        if (!_state.value.auth.loggedIn || _state.value.isOffline) return
        scope.launch(Dispatchers.IO) {
            val raw = MeowtifyNative.search(query)
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@launch
            val tracks = obj.optJSONArray("tracks") ?: return@launch
            if (tracks.length() == 0) return@launch
            val t = tracks.getJSONObject(0)
            val uri = t.optString("uri").ifBlank { return@launch }
            val track = Track(
                uri = uri,
                title = t.optString("title"),
                artistNames = t.optString("artist_names"),
                albumName = t.optString("album_name"),
                durationMs = t.optLong("duration_ms", 180_000L),
                artColorStart = t.optLong("color", 0xFF1DB954L) or 0xFF000000L,
                artColorEnd = 0xFF181818L,
                artUrl = t.optString("art_url").takeIf { it.isNotBlank() },
                rawJson = t.optJSONObject("raw")?.toString()
            )
            _state.update { s -> s.copy(tracks = s.tracks + (uri to track)) }
            withContext(Dispatchers.Main) {
                playTrack(uri, contextLabel = "Search")
            }
        }
    }

    fun setLibraryFilter(filter: LibraryFilter) {
        _state.update { it.copy(libraryFilter = filter) }
    }

    fun setLibrarySort(sort: LibrarySort) {
        _state.update { it.copy(librarySort = sort) }
    }

    fun toggleLibraryGridView() {
        _state.update { it.copy(libraryGridView = !it.libraryGridView) }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    // -----------------------------------------------------------------------
    // Persistence helpers (all JSON I/O kept off Main thread)
    // -----------------------------------------------------------------------

    private fun saveLastPlayback() {
        val s = _state.value
        val cur = s.player.currentTrackUri?.let { s.tracks[it] } ?: return
        val label = s.player.contextLabel
        val pos = s.player.positionMs
        scope.launch(Dispatchers.IO) {
            runCatching {
                val obj = JSONObject()
                    .put("uri", cur.uri)
                    .put("title", cur.title)
                    .put("artist_names", cur.artistNames)
                    .put("album_name", cur.albumName)
                    .put("duration_ms", cur.durationMs)
                    .put("art_url", cur.artUrl ?: "")
                    .put("color", cur.artColorStart)
                    .put("downloaded", cur.downloaded)
                    .put("liked", cur.liked)
                    .put("context_label", label)
                    .put("position_ms", pos)
                    .put("raw_json", cur.rawJson ?: "")
                lastPlaybackFile.writeText(obj.toString())
            }
        }
    }

    private fun loadLastPlayback(): Triple<Track, String, Long>? {
        return runCatching {
            if (!lastPlaybackFile.exists()) return null
            val o = JSONObject(lastPlaybackFile.readText())
            val uri = o.optString("uri").ifBlank { return null }
            val track = Track(
                uri = uri,
                title = o.optString("title"),
                artistNames = o.optString("artist_names"),
                albumName = o.optString("album_name"),
                durationMs = o.optLong("duration_ms", 180_000L),
                artColorStart = o.optLong("color", 0xFF455A64L),
                artColorEnd = 0xFF181818L,
                artUrl = o.optString("art_url").takeIf { it.isNotBlank() },
                downloaded = o.optBoolean("downloaded", false) || MeowtifyNative.isTrackPinned(uri),
                liked = o.optBoolean("liked", false),
                rawJson = o.optString("raw_json").takeIf { it.isNotBlank() }
            )
            Triple(track, o.optString("context_label", "Liked Songs"), o.optLong("position_ms", 0L))
        }.getOrNull()
    }

    private fun recordPlay(title: String, artist: String) {
        if (title.isBlank()) return
        totalPlays += 1
        totalMinutes += 3
        playCounts[title] = (playCounts[title] ?: 0) + 1
        if (artist.isNotBlank()) artistCounts[artist] = (artistCounts[artist] ?: 0) + 1
        val snap = buildStatsSnapshot()
        _state.update { it.copy(stats = snap) }
        saveStats()
    }

    private fun buildStatsSnapshot(): ListeningStats = ListeningStats(
        totalPlays = totalPlays,
        totalMinutes = totalMinutes,
        topTracks = playCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value },
        topArtists = artistCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }
    )

    private fun saveStats() {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val obj = JSONObject()
                    .put("total_plays", totalPlays)
                    .put("total_minutes", totalMinutes)
                    .put("tracks", JSONObject(playCounts as Map<*, *>))
                    .put("artists", JSONObject(artistCounts as Map<*, *>))
                statsFile.writeText(obj.toString())
            }
        }
    }

    private fun loadStats() {
        runCatching {
            if (!statsFile.exists()) return
            val obj = JSONObject(statsFile.readText())
            totalPlays = obj.optInt("total_plays", 0)
            totalMinutes = obj.optInt("total_minutes", 0)
            obj.optJSONObject("tracks")?.let { t ->
                t.keys().forEach { k -> playCounts[k] = t.optInt(k, 0) }
            }
            obj.optJSONObject("artists")?.let { a ->
                a.keys().forEach { k -> artistCounts[k] = a.optInt(k, 0) }
            }
        }
    }

    private fun saveEq(eq: EqConfig) {
        runCatching {
            val arr = JSONArray()
            eq.gains.forEach { arr.put(it.toDouble()) }
            val obj = JSONObject()
                .put("enabled", eq.enabled)
                .put("preset", eq.preset)
                .put("gains", arr)
                .put("pitch", eq.pitchSemitones.toDouble())
                .put("speed", eq.speed.toDouble())
                .put("link", eq.linkPitchSpeed)
                .put("mask", eq.effectMask)
                .put("rev_mix", eq.reverbMix.toDouble())
                .put("rot_8d", eq.rotation8dSecs.toDouble())
                .put("effect", eq.effectIndex)
            eqFile.writeText(obj.toString())
        }
    }

    private fun loadEq(): EqConfig {
        return runCatching {
            if (!eqFile.exists()) return EqConfig()
            val obj = JSONObject(eqFile.readText())
            val arr = obj.optJSONArray("gains")
            val gains = if (arr != null && arr.length() == 6) {
                List(6) { arr.optDouble(it, 0.0).toFloat() }
            } else listOf(0f, 0f, 0f, 0f, 0f, 0f)
            val legacyIdx = obj.optInt("effect", 0)
            val mask = if (obj.has("mask")) obj.optInt("mask", 0) else when (legacyIdx) {
                1 -> EqConfig.FX_UNDERWATER
                2 -> EqConfig.FX_WAVE
                3 -> EqConfig.FX_LOFI
                4 -> EqConfig.FX_PHONE
                5 -> EqConfig.FX_ECHO
                6 -> EqConfig.FX_CHORUS
                7 -> EqConfig.FX_REVERB
                else -> 0
            }
            EqConfig(
                enabled = obj.optBoolean("enabled", true),
                preset = obj.optString("preset", "Balanced"),
                gains = gains,
                pitchSemitones = obj.optDouble("pitch", 0.0).toFloat(),
                speed = obj.optDouble("speed", 1.0).toFloat(),
                linkPitchSpeed = obj.optBoolean("link", true),
                effectMask = mask,
                reverbMix = obj.optDouble("rev_mix", 0.35).toFloat(),
                rotation8dSecs = obj.optDouble("rot_8d", 8.0).toFloat(),
                effectIndex = legacyIdx
            )
        }.getOrDefault(EqConfig())
    }

    private fun saveChats(list: List<ChatThread>) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray()
                list.forEach { th ->
                    val msgs = JSONArray()
                    th.messages.forEach { m ->
                        msgs.put(JSONObject().put("text", m.text).put("from_me", m.fromMe).put("time", m.timeLabel))
                    }
                    arr.put(
                        JSONObject()
                            .put("id", th.id)
                            .put("name", th.name)
                            .put("avatar", th.avatarUrl ?: "")
                            .put("last", th.lastMessage)
                            .put("date", th.dateLabel)
                            .put("msgs", msgs)
                    )
                }
                chatsFile.writeText(arr.toString())
            }
        }
    }

    private fun loadChats(): List<ChatThread> {
        return runCatching {
            if (!chatsFile.exists()) return emptyList()
            val arr = JSONArray(chatsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val msgsArr = o.optJSONArray("msgs")
                    val msgs = buildList {
                        if (msgsArr != null) {
                            for (j in 0 until msgsArr.length()) {
                                val m = msgsArr.getJSONObject(j)
                                add(ChatMessage(m.optString("text"), m.optBoolean("from_me", true), m.optString("time")))
                            }
                        }
                    }
                    add(
                        ChatThread(
                            id = o.optString("id"),
                            name = o.optString("name"),
                            avatarUrl = o.optString("avatar").takeIf { it.isNotBlank() },
                            lastMessage = o.optString("last"),
                            dateLabel = o.optString("date"),
                            messages = msgs
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun loadRecents(): List<String> = runCatching {
        if (!recentsFile.exists()) return emptyList()
        val arr = JSONArray(recentsFile.readText())
        buildList {
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
    }.getOrDefault(emptyList())

    private fun saveConfig(config: DownloadConfig) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val obj = JSONObject()
                    .put("quality", config.quality.name)
                    .put("wifi_only", config.wifiOnly)
                    .put("auto_download_liked", config.autoDownloadLiked)
                    .put("auto_sync_reconnect", config.autoSyncOnReconnect)
                    .put("force_offline", config.forceOfflineMode)
                    .put("storage_limit_mb", config.storageLimitMb)
                configFile.writeText(obj.toString())
            }
        }
    }

    private fun loadConfig(): DownloadConfig = runCatching {
        if (!configFile.exists()) return DownloadConfig()
        val obj = JSONObject(configFile.readText())
        val qName = obj.optString("quality", AudioQuality.VERY_HIGH.name)
        DownloadConfig(
            quality = runCatching { AudioQuality.valueOf(qName) }.getOrDefault(AudioQuality.VERY_HIGH),
            wifiOnly = obj.optBoolean("wifi_only", true),
            autoDownloadLiked = obj.optBoolean("auto_download_liked", false),
            autoSyncOnReconnect = obj.optBoolean("auto_sync_reconnect", true),
            forceOfflineMode = obj.optBoolean("force_offline", false),
            storageLimitMb = obj.optInt("storage_limit_mb", 10240)
        )
    }.getOrDefault(DownloadConfig())

    private fun loadUiStyle(): UiStyle = runCatching {
        if (!uiPrefsFile.exists()) return UiStyle.SPOTIFY
        val name = JSONObject(uiPrefsFile.readText()).optString("ui_style", UiStyle.SPOTIFY.name)
        runCatching { UiStyle.valueOf(name) }.getOrDefault(UiStyle.SPOTIFY)
    }.getOrDefault(UiStyle.SPOTIFY)

    private fun loadAppIcon(): AppIconChoice = runCatching {
        if (!uiPrefsFile.exists()) return AppIconChoice.SPOTIFY
        val name = JSONObject(uiPrefsFile.readText()).optString("app_icon", AppIconChoice.SPOTIFY.name)
        runCatching { AppIconChoice.valueOf(name) }.getOrDefault(AppIconChoice.SPOTIFY)
    }.getOrDefault(AppIconChoice.SPOTIFY)

    fun release() {
        downloadJob?.cancel()
        playbackJob?.cancel()
        autoSyncJob?.cancel()
        saveLastPlayback()
        connectivityCallback?.let {
            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                cm.unregisterNetworkCallback(it)
            }
        }
    }
}
