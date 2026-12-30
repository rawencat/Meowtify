package com.meowtify.mobile.data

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
    MEOWTIFY_VIOLET("Meowtify", Color(0xFFB69AFF)),
    AURORA_TEAL("Aurora", Color(0xFF48C6A9)),
    DUSK_CORAL("Dusk", Color(0xFFFF6B6B))
}

enum class UiStyle(val label: String, val subtitle: String) {
    SPOTIFY("Spotify", "Classic dark green theme, rounded artwork & 4-line lyrics"),
    APPLE_MUSIC("Apple Music", "iOS 26 liquid glass, red accent & floating controls"),
    TIDAL("TIDAL", "Pure pitch-black Hi-Fi UI, white Play CTAs & cyan/gold badges")
}

enum class AppIconChoice(val label: String, val subtitle: String) {
    SPOTIFY("Spotify", "Classic dark green icon"),
    APPLE_MUSIC("Apple Music", "Coral-red beamed notes icon"),
    TIDAL("TIDAL", "Pure black diamond mark"),
    GLASS("Liquid Glass", "Frosted violet prism icon")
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

data class DspPreset(
    val id: String,
    val label: String,
    val speed: Float,
    val pitchSemitones: Float,
    val linkPitchSpeed: Boolean,
    val addMask: Int,
    val reverbMix: Float = 0.35f,
    val rotation8dSecs: Float = 8.0f
)

data class EqConfig(
    val enabled: Boolean = true,
    val preset: String = "Balanced",
    /** 6 bands: 60, 150, 400, 1000, 2400, 15000 Hz, range -6..+6 dB */
    val gains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f, 0f),
    /** Independent WSOLA pitch shift in semitones (-12..+12) when [linkPitchSpeed] is false. */
    val pitchSemitones: Float = 0f,
    /** True varispeed playback factor (0.5x..2.0x) running in the background resampler. */
    val speed: Float = 1.0f,
    /** When true, speed naturally shifts pitch (vinyl/tape resample — zero stutter!). */
    val linkPitchSpeed: Boolean = true,
    /** Combinable bitmask of FX_* flags (Reverb + 8D + Lo-Fi + Bass Boost etc. at once). */
    val effectMask: Int = 0,
    /** Wet mix for lush stereo Freeverb (0.0..0.75). Standard Slowed+Reverb = 0.35. */
    val reverbMix: Float = 0.35f,
    /** Full 360-degree pan rotation period for 8D Audio in seconds (4..16s). Standard = 8s. */
    val rotation8dSecs: Float = 8.0f,
    /** Legacy index kept for persisted json compatibility */
    val effectIndex: Int = 0
) {
    fun hasEffect(flag: Int): Boolean = (effectMask and flag) != 0

    companion object {
        const val FX_UNDERWATER = 1 shl 0
        const val FX_WAVE = 1 shl 1
        const val FX_LOFI = 1 shl 2
        const val FX_PHONE = 1 shl 3
        const val FX_ECHO = 1 shl 4
        const val FX_CHORUS = 1 shl 5
        const val FX_REVERB = 1 shl 6
        const val FX_8D = 1 shl 7
        const val FX_BASS_BOOST = 1 shl 8

        val BAND_LABELS = listOf("60", "150", "400", "1K", "2.4K", "15K")
        val EFFECT_FLAGS = listOf(
            FX_REVERB to "Reverb",
            FX_8D to "8D Audio",
            FX_BASS_BOOST to "Bass+",
            FX_LOFI to "Lo-Fi",
            FX_CHORUS to "Chorus",
            FX_ECHO to "Echo",
            FX_UNDERWATER to "Underwater",
            FX_PHONE to "Phone"
        )
        val EFFECT_LABELS = listOf("Off", "Underwater", "Wave", "Lo-Fi", "Phone", "Echo", "Chorus", "Reverb")

        /** Industry-standard researched presets (speed, pitch, link mode, FX mask, reverb mix). */
        val DSP_PRESETS: List<DspPreset> = listOf(
            DspPreset("normal", "Normal", 1.00f, 0f, true, 0, 0f),
            DspPreset("slowed_reverb", "Slowed+Rev", 0.85f, -2.8f, true, FX_REVERB or FX_BASS_BOOST, 0.35f),
            DspPreset("nightcore", "Nightcore", 1.25f, 3.9f, true, FX_REVERB, 0.12f),
            DspPreset("sped_up", "Sped Up", 1.20f, 0f, false, 0, 0f),
            DspPreset("daycore", "Daycore", 0.80f, -3.9f, true, FX_REVERB, 0.28f),
            DspPreset("vaporwave", "Vaporwave", 0.75f, -5.0f, true, FX_REVERB or FX_LOFI or FX_CHORUS, 0.48f),
            DspPreset("8d_hall", "8D Spatial", 1.00f, 0f, true, FX_8D or FX_REVERB, 0.28f, 8.0f),
            DspPreset("underwater", "Underwater", 0.92f, -1.4f, true, FX_UNDERWATER or FX_REVERB, 0.40f)
        )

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
