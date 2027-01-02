package com.meowtify.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.meowtify.mobile.data.CoverImageCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground media service powering the Spotify-style lock-screen & notification-shade
 * Now Playing widget via MediaSessionCompat + NotificationCompat.MediaStyle.
 */
class MeowtifyMediaService : Service() {

    private var mediaSession: MediaSessionCompat? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastArtUrl: String? = null
    private var lastArtBitmap: Bitmap? = null
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val session = MediaSessionCompat(this, "MeowtifyMediaSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = dispatchAction(ACTION_PLAY_PAUSE)
                override fun onPause() = dispatchAction(ACTION_PLAY_PAUSE)
                override fun onSkipToNext() = dispatchAction(ACTION_NEXT)
                override fun onSkipToPrevious() = dispatchAction(ACTION_PREV)
                override fun onSeekTo(pos: Long) {
                    callbacks?.onSeekTo(pos)
                }
                override fun onStop() {
                    dispatchAction(ACTION_STOP)
                }
            })
            isActive = true
        }
        mediaSession = session
        activeInstance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> callbacks?.onTogglePlayPause()
            ACTION_NEXT -> callbacks?.onNext()
            ACTION_PREV -> callbacks?.onPrev()
            ACTION_LIKE -> callbacks?.onToggleLike()
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                val artist = intent.getStringExtra(EXTRA_ARTIST).orEmpty()
                val album = intent.getStringExtra(EXTRA_ALBUM).orEmpty()
                val artUrl = intent.getStringExtra(EXTRA_ART_URL)
                val isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, false)
                val isLiked = intent.getBooleanExtra(EXTRA_IS_LIKED, false)
                val positionMs = intent.getLongExtra(EXTRA_POSITION_MS, 0L)
                val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                val speed = intent.getFloatExtra(EXTRA_SPEED, 1f)
                val accentColor = intent.getIntExtra(EXTRA_COLOR, 0xFF121212.toInt())

                if (title.isBlank()) {
                    stopForegroundCompat()
                    stopSelf()
                    return START_NOT_STICKY
                }
                updateMedia(title, artist, album, artUrl, isPlaying, isLiked, positionMs, durationMs, speed, accentColor)
            }
        }
        return START_NOT_STICKY
    }

    private fun dispatchAction(action: String) {
        when (action) {
            ACTION_PLAY_PAUSE -> callbacks?.onTogglePlayPause()
            ACTION_NEXT -> callbacks?.onNext()
            ACTION_PREV -> callbacks?.onPrev()
            ACTION_LIKE -> callbacks?.onToggleLike()
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
            }
        }
    }

    private fun updateMedia(
        title: String,
        artist: String,
        album: String,
        artUrl: String?,
        isPlaying: Boolean,
        isLiked: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float,
        accentColor: Int
    ) {
        val session = mediaSession ?: return
        val cached = if (!artUrl.isNullOrBlank()) {
            if (artUrl == lastArtUrl && lastArtBitmap != null) lastArtBitmap
            else CoverImageCache.getMemoryCached(artUrl)
        } else null
        if (cached != null) {
            lastArtUrl = artUrl
            lastArtBitmap = cached
        }

        val stateCode = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP

        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(stateCode, positionMs, if (isPlaying) speed else 0f)
                .build()
        )

        val metaBuilder = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
        if (cached != null) {
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, cached)
            metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, cached)
        }
        session.setMetadata(metaBuilder.build())

        val notification = buildNotification(title, artist, isPlaying, isLiked, cached, accentColor, session)
        postNotification(notification, isPlaying)

        if (!artUrl.isNullOrBlank() && cached == null) {
            serviceScope.launch {
                val loaded = CoverImageCache.load(artUrl)
                if (loaded != null) {
                    lastArtUrl = artUrl
                    lastArtBitmap = loaded
                    val updatedMeta = MediaMetadataCompat.Builder()
                        .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                        .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                        .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, album)
                        .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs)
                        .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, loaded)
                        .putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, loaded)
                        .build()
                    session.setMetadata(updatedMeta)
                    val refreshed = buildNotification(title, artist, isPlaying, isLiked, loaded, accentColor, session)
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIFICATION_ID, refreshed)
                }
            }
        }
    }

    private fun buildNotification(
        title: String,
        artist: String,
        isPlaying: Boolean,
        isLiked: Boolean,
        artBitmap: Bitmap?,
        accentColor: Int,
        session: MediaSessionCompat
    ): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPi = servicePendingIntent(ACTION_PREV, 1)
        val playPausePi = servicePendingIntent(ACTION_PLAY_PAUSE, 2)
        val nextPi = servicePendingIntent(ACTION_NEXT, 3)
        val likePi = servicePendingIntent(ACTION_LIKE, 4)
        val stopPi = servicePendingIntent(ACTION_STOP, 5)

        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (isPlaying) "Pause" else "Play"
        val likeIcon = if (isLiked) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setLargeIcon(artBitmap)
            .setContentIntent(contentPi)
            .setDeleteIntent(stopPi)
            .setColor(accentColor)
            .setColorized(true)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevPi)
            .addAction(playPauseIcon, playPauseLabel, playPausePi)
            .addAction(android.R.drawable.ic_media_next, "Next", nextPi)
            .addAction(likeIcon, if (isLiked) "Unlike" else "Like", likePi)
            .setStyle(
                MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun postNotification(notification: Notification, isPlaying: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (isPlaying || !isForeground) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                isForeground = true
            }.onFailure {
                nm.notify(NOTIFICATION_ID, notification)
            }
        } else {
            nm.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        if (isForeground) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
            }
            isForeground = false
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MeowtifyMediaService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "Now Playing",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Playback controls for Meowtify"
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        activeInstance = null
        super.onDestroy()
    }

    interface Callbacks {
        fun onTogglePlayPause()
        fun onNext()
        fun onPrev()
        fun onToggleLike()
        fun onSeekTo(positionMs: Long)
    }

    companion object {
        const val CHANNEL_ID = "meowtify_playback"
        const val NOTIFICATION_ID = 1001

        const val ACTION_UPDATE = "com.meowtify.mobile.ACTION_UPDATE"
        const val ACTION_PLAY_PAUSE = "com.meowtify.mobile.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.meowtify.mobile.ACTION_NEXT"
        const val ACTION_PREV = "com.meowtify.mobile.ACTION_PREV"
        const val ACTION_LIKE = "com.meowtify.mobile.ACTION_LIKE"
        const val ACTION_STOP = "com.meowtify.mobile.ACTION_STOP"

        private const val EXTRA_TITLE = "title"
        private const val EXTRA_ARTIST = "artist"
        private const val EXTRA_ALBUM = "album"
        private const val EXTRA_ART_URL = "art_url"
        private const val EXTRA_IS_PLAYING = "is_playing"
        private const val EXTRA_IS_LIKED = "is_liked"
        private const val EXTRA_POSITION_MS = "position_ms"
        private const val EXTRA_DURATION_MS = "duration_ms"
        private const val EXTRA_SPEED = "speed"
        private const val EXTRA_COLOR = "color"

        @Volatile
        var callbacks: Callbacks? = null

        @Volatile
        private var activeInstance: MeowtifyMediaService? = null

        fun update(
            context: Context,
            title: String,
            artist: String,
            album: String,
            artUrl: String?,
            isPlaying: Boolean,
            isLiked: Boolean,
            positionMs: Long,
            durationMs: Long,
            speed: Float = 1f,
            accentColor: Int = 0xFF121212.toInt()
        ) {
            if (title.isBlank()) {
                stop(context)
                return
            }
            val intent = Intent(context, MeowtifyMediaService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ARTIST, artist)
                putExtra(EXTRA_ALBUM, album)
                putExtra(EXTRA_ART_URL, artUrl)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
                putExtra(EXTRA_IS_LIKED, isLiked)
                putExtra(EXTRA_POSITION_MS, positionMs)
                putExtra(EXTRA_DURATION_MS, durationMs)
                putExtra(EXTRA_SPEED, speed)
                putExtra(EXTRA_COLOR, accentColor)
            }
            runCatching {
                if (activeInstance != null) {
                    context.startService(intent)
                } else {
                    ContextCompat.startForegroundService(context, intent)
                }
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MeowtifyMediaService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
