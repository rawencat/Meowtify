package com.meowtify.mobile.data

import android.content.Context

/**
 * Full JNI bridge to `libmeowtify_android.so`, directly linking:
 * - `meowtify-core` (OAuth 2.0 device login, Pathfinder/SpClient catalog, profile, friends, canvas, lyrics, downloads)
 * - `meowtify-audio` (Ogg/FLAC/MP3 decoders + cpal Android AAudio output + 6-band EQ DSP)
 * - `meowtify-player` (Queue, shuffle, repeat, gapless playback, state snapshots)
 */
object MeowtifyNative {
    val isLoaded: Boolean = try {
        System.loadLibrary("meowtify_android")
        true
    } catch (_: Throwable) {
        false
    }

    // Init & Metadata
    private external fun nativeInitAndroidContext(context: Context)
    private external fun nativeInitDataDir(dir: String)
    private external fun nativeEngineVersion(): String
    private external fun nativeCanonicalUri(uri: String): String
    private external fun nativeExportFileBase(artists: String, title: String): String
    private external fun nativeDeviceId(): String
    private external fun nativeHasStoredSession(): Boolean

    // Auth (OAuth 2.0 Device Flow)
    private external fun nativeRestoreSession(): String
    private external fun nativeStartDeviceLogin(): String
    private external fun nativePollDeviceLogin(deviceCode: String): String
    private external fun nativeAttachDeviceSession(
        accessToken: String,
        refreshToken: String,
        expiresInSecs: Long,
        scope: String
    ): String
    private external fun nativeLogout(): String

    // Profile, Friends, Canvas, Actions
    private external fun nativeLoadProfile(): String
    private external fun nativeLoadFriends(): String
    private external fun nativeLoadCanvas(trackUri: String): String
    private external fun nativeSetTrackLiked(trackUri: String, liked: Boolean): Boolean
    private external fun nativeCreatePlaylist(name: String, trackUrisJson: String): String

    // Catalog & Lyrics
    private external fun nativeLoadLibrary(): String
    private external fun nativeLoadCollection(uri: String): String
    private external fun nativeSearch(query: String): String
    private external fun nativeLoadLyrics(trackUri: String): String

    // Offline Downloads & Manifest
    private external fun nativeSetAudioQuality(qualityIndex: Int)
    private external fun nativeDownloadTrack(trackUri: String): String
    private external fun nativeSaveOfflinePlaylist(collectionJson: String): Boolean
    private external fun nativeRemoveTrackDownload(trackUri: String)
    private external fun nativeIsTrackPinned(trackUri: String): Boolean
    private external fun nativePinnedSizeBytes(): Long
    private external fun nativeRemoveAllPins()
    private external fun nativeCountDownloaded(tracksJson: String): Int
    private external fun nativeLoadOfflineManifest(): String
    private external fun nativeBuildOfflineReport(manifestJson: String): String

    // Playback Engine & Equalizer
    private external fun nativePlayTrackJson(trackJson: String): Boolean
    private external fun nativePlayContextJson(label: String, uri: String, tracksJson: String, start: Int): Boolean
    private external fun nativeTogglePause()
    private external fun nativeNext()
    private external fun nativePrevious()
    private external fun nativeSeekMs(positionMs: Long)
    private external fun nativeToggleShuffle()
    private external fun nativeCycleRepeat()
    private external fun nativeSetVolume(volume: Float)
    private external fun nativeSetEqualizer(enabled: Boolean, gainsJson: String)
    private external fun nativeConfigureDsp(enabled: Boolean, gainsJson: String, pitchSemitones: Float, effectIndex: Int)
    private external fun nativeConfigureDspV2(
        enabled: Boolean,
        gainsJson: String,
        pitchSemitones: Float,
        speed: Float,
        linkPitchSpeed: Boolean,
        effectMask: Int,
        reverbMix: Float,
        rotation8dSecs: Float
    )
    private external fun nativeListDevices(): String
    private external fun nativeTransferPlayback(deviceId: String): String
    private external fun nativeReportPresence(trackUri: String, contextUri: String, positionMs: Long, isPlaying: Boolean): Boolean
    private external fun nativeReportPresenceV2(
        trackUri: String,
        contextUri: String,
        title: String,
        artist: String,
        album: String,
        artUrl: String,
        durationMs: Long,
        positionMs: Long,
        isPlaying: Boolean
    ): Boolean
    private external fun nativePlayerSnapshot(): String

    fun initAndroidContext(context: Context) {
        if (isLoaded) runCatching { nativeInitAndroidContext(context.applicationContext) }
    }

    fun initDataDir(dir: String) {
        if (isLoaded) runCatching { nativeInitDataDir(dir) }
    }

    fun engineVersion(): String =
        if (isLoaded) runCatching { nativeEngineVersion() }.getOrDefault("meowtify-core (unavailable)")
        else "meowtify-core (unavailable)"

    fun canonicalUri(uri: String): String =
        if (isLoaded) runCatching { nativeCanonicalUri(uri) }.getOrDefault(uri) else uri

    fun exportFileBase(artists: String, title: String): String =
        if (isLoaded) runCatching { nativeExportFileBase(artists, title) }.getOrDefault("$artists - $title")
        else "$artists - $title"

    fun deviceId(): String =
        if (isLoaded) runCatching { nativeDeviceId() }.getOrDefault("") else ""

    fun hasStoredSession(): Boolean =
        if (isLoaded) runCatching { nativeHasStoredSession() }.getOrDefault(false) else false

    fun restoreSession(): String =
        if (isLoaded) runCatching { nativeRestoreSession() }.getOrDefault("{\"logged_in\":false}")
        else "{\"logged_in\":false}"

    fun startDeviceLogin(): String =
        if (isLoaded) runCatching { nativeStartDeviceLogin() }.getOrDefault("{\"error\":\"native not loaded\"}")
        else "{\"error\":\"native not loaded\"}"

    fun pollDeviceLogin(deviceCode: String): String =
        if (isLoaded) runCatching { nativePollDeviceLogin(deviceCode) }.getOrDefault("{\"status\":\"error\"}")
        else "{\"status\":\"error\"}"

    fun attachDeviceSession(
        accessToken: String,
        refreshToken: String,
        expiresInSecs: Long,
        scope: String
    ): String =
        if (isLoaded) runCatching {
            nativeAttachDeviceSession(accessToken, refreshToken, expiresInSecs, scope)
        }.getOrDefault("{\"status\":\"error\",\"error\":\"native call failed\"}")
        else "{\"status\":\"error\",\"error\":\"native not loaded\"}"

    fun logout(): String =
        if (isLoaded) runCatching { nativeLogout() }.getOrDefault("{\"ok\":true}")
        else "{\"ok\":true}"

    fun loadProfile(): String =
        if (isLoaded) runCatching { nativeLoadProfile() }.getOrDefault("{\"error\":\"offline\"}")
        else "{\"error\":\"offline\"}"

    fun loadFriends(): String =
        if (isLoaded) runCatching { nativeLoadFriends() }.getOrDefault("{\"friends\":[]}")
        else "{\"friends\":[]}"

    fun loadCanvas(trackUri: String): String =
        if (isLoaded) runCatching { nativeLoadCanvas(trackUri) }.getOrDefault("{\"url\":\"\"}")
        else "{\"url\":\"\"}"

    fun setTrackLiked(trackUri: String, liked: Boolean): Boolean =
        if (isLoaded) runCatching { nativeSetTrackLiked(trackUri, liked) }.getOrDefault(false) else false

    fun createPlaylist(name: String, trackUrisJson: String): String =
        if (isLoaded) runCatching { nativeCreatePlaylist(name, trackUrisJson) }.getOrDefault("{\"error\":\"offline\"}")
        else "{\"error\":\"offline\"}"

    fun loadLibrary(): String =
        if (isLoaded) runCatching { nativeLoadLibrary() }.getOrDefault("{\"offline\":true,\"collections\":[]}")
        else "{\"offline\":true,\"collections\":[]}"

    fun loadCollection(uri: String): String =
        if (isLoaded) runCatching { nativeLoadCollection(uri) }.getOrDefault("{\"error\":\"offline\"}")
        else "{\"error\":\"offline\"}"

    fun search(query: String): String =
        if (isLoaded) runCatching { nativeSearch(query) }.getOrDefault("{\"tracks\":[]}")
        else "{\"tracks\":[]}"

    fun loadLyrics(trackUri: String): String =
        if (isLoaded) runCatching { nativeLoadLyrics(trackUri) }.getOrDefault("{\"lines\":[]}")
        else "{\"lines\":[]}"

    fun setAudioQuality(index: Int) {
        if (isLoaded) runCatching { nativeSetAudioQuality(index) }
    }

    fun downloadTrack(trackUri: String): String =
        if (isLoaded) runCatching { nativeDownloadTrack(trackUri) }.getOrDefault("{\"error\":\"native not loaded\"}")
        else "{\"error\":\"native not loaded\"}"

    fun saveOfflinePlaylist(collectionJson: String): Boolean =
        if (isLoaded) runCatching { nativeSaveOfflinePlaylist(collectionJson) }.getOrDefault(false) else false

    fun removeTrackDownload(trackUri: String) {
        if (isLoaded) runCatching { nativeRemoveTrackDownload(trackUri) }
    }

    fun isTrackPinned(trackUri: String): Boolean =
        if (isLoaded) runCatching { nativeIsTrackPinned(trackUri) }.getOrDefault(false) else false

    fun pinnedSizeBytes(): Long =
        if (isLoaded) runCatching { nativePinnedSizeBytes() }.getOrDefault(0L) else 0L

    fun removeAllPins() {
        if (isLoaded) runCatching { nativeRemoveAllPins() }
    }

    fun countDownloaded(tracksJson: String): Int =
        if (isLoaded) runCatching { nativeCountDownloaded(tracksJson) }.getOrDefault(0) else 0

    fun loadOfflineManifest(): String =
        if (isLoaded) runCatching { nativeLoadOfflineManifest() }.getOrDefault("{}") else "{}"

    fun buildOfflineReport(manifestJson: String): String =
        if (isLoaded) runCatching { nativeBuildOfflineReport(manifestJson) }.getOrDefault("{}") else "{}"

    fun playTrackJson(trackJson: String): Boolean =
        if (isLoaded) runCatching { nativePlayTrackJson(trackJson) }.getOrDefault(false) else false

    fun playContextJson(label: String, uri: String, tracksJson: String, start: Int): Boolean =
        if (isLoaded) runCatching { nativePlayContextJson(label, uri, tracksJson, start) }.getOrDefault(false) else false

    fun togglePause() {
        if (isLoaded) runCatching { nativeTogglePause() }
    }

    fun next() {
        if (isLoaded) runCatching { nativeNext() }
    }

    fun previous() {
        if (isLoaded) runCatching { nativePrevious() }
    }

    fun seekMs(positionMs: Long) {
        if (isLoaded) runCatching { nativeSeekMs(positionMs) }
    }

    fun toggleShuffle() {
        if (isLoaded) runCatching { nativeToggleShuffle() }
    }

    fun cycleRepeat() {
        if (isLoaded) runCatching { nativeCycleRepeat() }
    }

    fun setVolume(volume: Float) {
        if (isLoaded) runCatching { nativeSetVolume(volume) }
    }

    fun setEqualizer(enabled: Boolean, gainsJson: String) {
        if (isLoaded) runCatching { nativeSetEqualizer(enabled, gainsJson) }
    }

    fun configureDsp(enabled: Boolean, gainsJson: String, pitchSemitones: Float, effectIndex: Int) {
        if (isLoaded) runCatching { nativeConfigureDsp(enabled, gainsJson, pitchSemitones, effectIndex) }
    }

    fun configureDspV2(
        enabled: Boolean,
        gainsJson: String,
        pitchSemitones: Float,
        speed: Float,
        linkPitchSpeed: Boolean,
        effectMask: Int,
        reverbMix: Float,
        rotation8dSecs: Float
    ) {
        if (isLoaded) runCatching {
            nativeConfigureDspV2(enabled, gainsJson, pitchSemitones, speed, linkPitchSpeed, effectMask, reverbMix, rotation8dSecs)
        }
    }

    fun listDevices(): String =
        if (isLoaded) runCatching { nativeListDevices() }.getOrDefault("{\"devices\":[]}")
        else "{\"devices\":[]}"

    fun transferPlayback(deviceId: String): String =
        if (isLoaded) runCatching { nativeTransferPlayback(deviceId) }.getOrDefault("{\"error\":\"offline\"}")
        else "{\"error\":\"offline\"}"

    fun reportPresence(trackUri: String, contextUri: String, positionMs: Long, isPlaying: Boolean): Boolean =
        if (isLoaded) runCatching { nativeReportPresence(trackUri, contextUri, positionMs, isPlaying) }.getOrDefault(false)
        else false

    fun reportPresenceV2(
        trackUri: String,
        contextUri: String,
        title: String,
        artist: String,
        album: String,
        artUrl: String,
        durationMs: Long,
        positionMs: Long,
        isPlaying: Boolean
    ): Boolean =
        if (isLoaded) runCatching {
            nativeReportPresenceV2(trackUri, contextUri, title, artist, album, artUrl, durationMs, positionMs, isPlaying)
        }.getOrDefault(false)
        else false

    fun playerSnapshot(): String =
        if (isLoaded) runCatching { nativePlayerSnapshot() }.getOrDefault("{\"active\":false}")
        else "{\"active\":false}"
}
