package com.mystify.mobile.data

import androidx.compose.ui.graphics.Color

enum class AudioQuality(val label: String, val bitrate: String, val avgTrackMb: Float) {
    NORMAL("Normal", "96 kbps", 2.6f),
    HIGH("High", "160 kbps", 4.3f),
    VERY_HIGH("Very High", "320 kbps", 8.6f),
    LOSSLESS("Lossless", "FLAC 16/44.1", 26.0f)
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    LIKED("Liked Songs"),
    DOWNLOADED("Downloaded")
}

enum class LibrarySort(val label: String) {
    RECENTS("Recents"),
    ALPHABETICAL("Alphabetical"),
    DOWNLOADED("Most downloaded")
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class AppTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Your Library"),
    DOWNLOADS("Offline")
}

enum class AccentPreset(val label: String, val color: Color) {
    SPOTIFY_GREEN("Spotify", Color(0xFF1DB954)),
    MYSTIFY_VIOLET("Mystify", Color(0xFFB69AFF)),
    AURORA_TEAL("Aurora", Color(0xFF48C6A9)),
    DUSK_CORAL("Dusk", Color(0xFFFF6B6B))
}

enum class UiStyle(val label: String, val subtitle: String) {
    SPOTIFY("Spotify", "Classic dark green theme, rounded artwork & 4-line lyrics"),
    APPLE_MUSIC("Apple Music", "iOS 26 liquid glass, red accent & floating controls"),
    TIDAL("TIDAL", "Pure pitch-black Hi-Fi UI, white Play CTAs & cyan/gold badges")
}

data class ConnectDevice(
    val id: String,
    val name: String,
    val type: String,
    val isActive: Boolean = false,
    val isThisPhone: Boolean = false,
    val volumePercent: Int = 100
)

data class LyricSyllable(
    val startByte: Int,
    val startMs: Long,
    val endMs: Long? = null
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val endMs: Long? = null,
    val syllables: List<LyricSyllable> = emptyList(),
    val translation: String? = null,
    val backgroundWords: String? = null
)

data class Track(
    val uri: String,
    val title: String,
    val artistNames: String,
    val albumName: String,
    val durationMs: Long,
    val artColorStart: Long,
    val artColorEnd: Long,
    val artUrl: String? = null,
    val canvasUrl: String? = null,
    val explicit: Boolean = false,
    val isLocal: Boolean = false,
    val downloaded: Boolean = false,
    val liked: Boolean = false,
    val sizeMb: Float = 0f,
    val lyrics: List<LyricLine> = emptyList(),
    val rawJson: String? = null
) {
    fun durationFormatted(): String {
        val totalSec = durationMs / 1000
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%d:%02d".format(min, sec)
    }
}

enum class CollectionKind {
    LIKED_SONGS,
    PLAYLIST,
    ALBUM
}

data class PlaylistCollection(
    val uri: String,
    val title: String,
    val subtitle: String,
    val owner: String,
    val kind: CollectionKind,
    val artColorStart: Long,
    val artColorEnd: Long,
    val artUrl: String? = null,
    val trackUris: List<String>,
    val downloadEnabled: Boolean = false,
    val knownTotalCount: Int = 0,
    val knownDownloadedCount: Int = 0
)

data class FriendActivityItem(
    val userName: String,
    val userAvatar: String?,
    val trackTitle: String,
    val artistNames: String,
    val trackUri: String,
    val artUrl: String?,
    val contextName: String,
    val playing: Boolean,
    val timestamp: Long
)

data class ChatThread(
    val id: String,
    val name: String,
    val avatarUrl: String?,
    val lastMessage: String,
    val dateLabel: String,
    val unreadCount: Int = 0,
    val sharedTrack: String? = null,
    val messages: List<ChatMessage> = emptyList()
)

data class ChatMessage(
    val text: String,
    val fromMe: Boolean,
    val timeLabel: String
)

data class ListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val topTracks: List<Pair<String, Int>> = emptyList(),
    val topArtists: List<Pair<String, Int>> = emptyList()
)

data class DownloadTask(
    val collectionUri: String,
    val collectionTitle: String,
    val done: Int,
    val total: Int,
    val currentTrackTitle: String,
    val isPaused: Boolean = false
)

data class DownloadConfig(
    val quality: AudioQuality = AudioQuality.VERY_HIGH,
    val wifiOnly: Boolean = true,
    val autoDownloadLiked: Boolean = false,
    val autoSyncOnReconnect: Boolean = true,
    val forceOfflineMode: Boolean = false,
    /** 0 means Unlimited */
    val storageLimitMb: Int = 10240
)

data class DeviceAuthState(
    val isLoading: Boolean = false,
    val userCode: String = "",
    val verificationUrl: String = "",
    val deviceCode: String = "",
    val error: String? = null
)

data class AuthInfo(
    val loggedIn: Boolean = false,
    val username: String? = null,
    val displayName: String? = null,
    val avatarUrl: String? = null,
    val deviceAuth: DeviceAuthState? = null,
    val sessionChecked: Boolean = false
)

data class EqConfig(
    val enabled: Boolean = true,
    val preset: String = "Balanced",
    /** 6 bands: 60, 150, 400, 1000, 2400, 15000 Hz, range -6..+6 dB */
    val gains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f),
    /** Real-time WSOLA pitch shift in semitones (-12..+12). */
    val pitchSemitones: Float = 0f,
    /** Display/playback speed factor (0.5x..2.0x). */
    val speed: Float = 1.0f,
    /** Rust EqEffect index: 0=None, 1=Underwater, 2=Wave, 3=LoFi, 4=Telephone, 5=Echo, 6=Chorus, 7=Reverb */
    val effectIndex: Int = 0
) {
    companion object {
        val BAND_LABELS = listOf("60", "150", "400", "1K", "2.4K", "15K")
        val EFFECT_LABELS = listOf("Off", "Underwater", "Wave", "Lo-Fi", "Phone", "Echo", "Chorus", "Reverb")
        val PRESETS: Map<String, List<Float>> = mapOf(
            "Balanced" to listOf(0f, 0f, 0f, 0f, 0f, 0f),
            "Bass Boost" to listOf(5.5f, 4.0f, 1.5f, 0f, 0.5f, 1.0f),
            "Vocal" to listOf(-1.5f, 0f, 2.5f, 4.0f, 2.5f, 0f),
            "Late Night" to listOf(3.0f, 1.5f, -0.5f, -1.0f, -1.5f, -2.5f),
            "V-Shape" to listOf(4.5f, 2.0f, -1.5f, -1.0f, 2.5f, 4.5f),
            "Treble" to listOf(-1.0f, -0.5f, 0f, 1.5f, 3.5f, 5.5f)
        )
    }
}

data class PlayerSnapshot(
    val currentTrackUri: String? = null,
    val contextLabel: String = "Liked Songs",
    val contextUri: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 1.0f,
    val formatLabel: String = "24-BIT 44.1KHZ FLAC",
    val queueUris: List<String> = emptyList(),
    val lastRemovedQueue: Pair<Int, String>? = null,
    val eq: EqConfig = EqConfig(),
    val sleepTimerMinutes: Int = 0,
    val sleepTimerEndMs: Long = 0L,
    val sleepEndOfTrack: Boolean = false
)
