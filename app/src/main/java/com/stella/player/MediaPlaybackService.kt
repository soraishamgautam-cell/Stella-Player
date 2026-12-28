package com.stella.player
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat as MediaNotificationCompat
import org.json.JSONObject
data class MediaNotificationSnapshot(
    val trackId: String = "",
    val title: String,
    val artist: String,
    val album: String,
    val artworkPath: String?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val speed: Float,
    val syncedLyrics: List<LyricLine> = emptyList(),
    val includeTranslation: Boolean = false,
    val includeRomanization: Boolean = false
)
interface MediaPlaybackCallbacks {
    fun onMediaPlay()
    fun onMediaPause()
    fun onMediaToggle()
    fun onMediaNext()
    fun onMediaPrev()
    fun onMediaSeekTo(ms: Long)
    fun onMediaStop()
    fun onMediaDuck(ducked: Boolean)
}
object MediaServiceBridge {
    @Volatile
    var callbacks: MediaPlaybackCallbacks? = null
    @Volatile
    var latestSnapshot: MediaNotificationSnapshot? = null
    fun syncNotification(context: Context, snapshot: MediaNotificationSnapshot) {
        latestSnapshot = snapshot
        val intent = Intent(context, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_SYNC
        }
        try {
            if (snapshot.isPlaying) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        } catch (_: Exception) {
        }
    }
    fun stopService(context: Context) {
        latestSnapshot = null
        try {
            context.stopService(Intent(context, MediaPlaybackService::class.java))
        } catch (_: Exception) {
        }
    }
}
class MediaPlaybackService : Service() {
    companion object {
        const val CHANNEL_ID = "stella_player_playback"
        const val NOTIFICATION_ID = 1001
        const val ACTION_SYNC = "com.stella.player.action.SYNC"
        const val ACTION_PLAY_PAUSE = "com.stella.player.action.PLAY_PAUSE"
        const val ACTION_NEXT = "com.stella.player.action.NEXT"
        const val ACTION_PREV = "com.stella.player.action.PREV"
        const val ACTION_STOP = "com.stella.player.action.STOP"
        const val METADATA_KEY_COLOROS_LYRIC_INFO = "lyricInfo"
    }
    private lateinit var mediaSession: MediaSessionCompat
    private lateinit var notificationManager: NotificationManager
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var cachedArtPath: String? = null
    private var cachedArtBitmap: Bitmap? = null
    private var lastTrackKeyForGen: String? = null
    private var sessionGeneration: Int = 0
    private var cachedLyricCacheKey: String? = null
    private var cachedLyricInfoJson: String? = null
    private var isForeground = false
    private var pausedByTransientFocusLoss = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pausedByTransientFocusLoss = false
                MediaServiceBridge.callbacks?.onMediaPause()
            }
        }
    }
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocusLoss = false
                MediaServiceBridge.callbacks?.onMediaDuck(false)
                MediaServiceBridge.callbacks?.onMediaPause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val wasPlaying = MediaServiceBridge.latestSnapshot?.isPlaying == true
                pausedByTransientFocusLoss = wasPlaying
                MediaServiceBridge.callbacks?.onMediaDuck(false)
                if (wasPlaying) {
                    MediaServiceBridge.callbacks?.onMediaPause()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                MediaServiceBridge.callbacks?.onMediaDuck(true)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                MediaServiceBridge.callbacks?.onMediaDuck(false)
                if (pausedByTransientFocusLoss) {
                    pausedByTransientFocusLoss = false
                    MediaServiceBridge.callbacks?.onMediaPlay()
                }
            }
        }
    }
    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        audioManager = getSystemService(AudioManager::class.java)
        createNotificationChannel()
        mediaSession = MediaSessionCompat(this, "StellaPlayerSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() {
                    requestFocus()
                    MediaServiceBridge.callbacks?.onMediaPlay()
                }
                override fun onPause() {
                    pausedByTransientFocusLoss = false
                    MediaServiceBridge.callbacks?.onMediaPause()
                }
                override fun onSkipToNext() {
                    MediaServiceBridge.callbacks?.onMediaNext()
                }
                override fun onSkipToPrevious() {
                    MediaServiceBridge.callbacks?.onMediaPrev()
                }
                override fun onSeekTo(pos: Long) {
                    MediaServiceBridge.callbacks?.onMediaSeekTo(pos)
                }
                override fun onStop() {
                    pausedByTransientFocusLoss = false
                    abandonFocus()
                    MediaServiceBridge.callbacks?.onMediaStop()
                    stopSelf()
                }
            })
            isActive = true
        }
        val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(noisyReceiver, noisyFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(noisyReceiver, noisyFilter)
        }
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> MediaServiceBridge.callbacks?.onMediaToggle()
            ACTION_NEXT -> MediaServiceBridge.callbacks?.onMediaNext()
            ACTION_PREV -> MediaServiceBridge.callbacks?.onMediaPrev()
            ACTION_STOP -> {
                pausedByTransientFocusLoss = false
                abandonFocus()
                MediaServiceBridge.callbacks?.onMediaPause()
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SYNC, null -> {
                val snap = MediaServiceBridge.latestSnapshot
                if (snap != null) {
                    if (snap.isPlaying) requestFocus()
                    updateSessionAndNotification(snap)
                } else {
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }
    private fun updateSessionAndNotification(snap: MediaNotificationSnapshot) {
        if (snap.artworkPath != cachedArtPath) {
            cachedArtPath = snap.artworkPath
            cachedArtBitmap = ArtworkCache.getNotificationBitmap(snap.artworkPath)
        }
        val trackIdentity = "${snap.trackId}|${snap.title}|${snap.artist}|${snap.durationMs}"
        if (trackIdentity != lastTrackKeyForGen) {
            lastTrackKeyForGen = trackIdentity
            sessionGeneration += 1
        }
        val lyricInfoJson = getOrBuildColorOsLyricInfoJson(snap, sessionGeneration)
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_MEDIA_ID, snap.trackId)
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, snap.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, snap.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, snap.album)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, snap.durationMs)
            .putString(METADATA_KEY_COLOROS_LYRIC_INFO, lyricInfoJson)
            .apply {
                cachedArtBitmap?.let { putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, it) }
            }
            .build()
        mediaSession.setMetadata(metadata)
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
            PlaybackStateCompat.ACTION_SEEK_TO or
            PlaybackStateCompat.ACTION_STOP
        val playbackState = PlaybackStateCompat.Builder()
            .setActions(actions)
            .setState(
                if (snap.isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                snap.positionMs,
                if (snap.isPlaying) snap.speed else 0f
            )
            .build()
        mediaSession.setPlaybackState(playbackState)
        val notification = buildNotification(snap)
        if (snap.isPlaying) {
            startForegroundCompat(notification)
        } else {
            if (isForeground) {
                stopForegroundCompat(removeNotification = false)
            }
            try {
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
    }
    private fun formatLrcTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val minutes = clamped / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        return String.format(java.util.Locale.US, "%02d:%02d.%03d", minutes, seconds, millis)
    }

    private fun getOrBuildColorOsLyricInfoJson(
        snap: MediaNotificationSnapshot,
        generation: Int
    ): String {
        val lyricsSig = buildString {
            append(snap.trackId).append('|')
            append(generation).append('|')
            append(snap.includeTranslation).append('|')
            append(snap.includeRomanization).append('|')
            append(snap.syncedLyrics.size).append('|')
            var transCount = 0
            var romCount = 0
            var wordCount = 0
            for (line in snap.syncedLyrics) {
                if (!line.translatedText.isNullOrBlank()) transCount++
                if (!line.romanizedText.isNullOrBlank()) romCount++
                wordCount += line.words.size
            }
            append(transCount).append('|').append(romCount).append('|').append(wordCount)
            snap.syncedLyrics.firstOrNull()?.let { append('|').append(it.text.hashCode()) }
            snap.syncedLyrics.lastOrNull()?.let { append('|').append(it.text.hashCode()) }
        }
        val cached = cachedLyricInfoJson
        if (cached != null && cachedLyricCacheKey == lyricsSig) {
            return cached
        }

        val timedLines = snap.syncedLyrics
            .filter { line ->
                line.timeMs != null &&
                    !line.isInstrumentalGap &&
                    line.text.isNotBlank() &&
                    line.text != "♪" &&
                    line.text != "•••"
            }
            .sortedBy { it.timeMs ?: 0L }

        val lrcSb = StringBuilder()
        val rawSb = StringBuilder()
        val transSb = StringBuilder()
        var hasWordTiming = false
        var hasTranslationLane = false

        for (idx in timedLines.indices) {
            val line = timedLines[idx]
            val startMs = (line.timeMs ?: 0L).coerceAtLeast(0L)
            val tag = "[${formatLrcTimestamp(startMs)}]"
            val cleanText = line.text.replace("\n", " ").trim()
            if (cleanText.isEmpty()) continue

            lrcSb.append(tag).append(cleanText).append('\n')

            if (line.words.isNotEmpty()) {
                hasWordTiming = true
                rawSb.append(tag)
                val nextLineStart = timedLines.getOrNull(idx + 1)?.timeMs
                val fallbackLineEnd = line.endTimeMs
                    ?: nextLineStart
                    ?: (startMs + 4_000L)
                for (wIdx in line.words.indices) {
                    val w = line.words[wIdx]
                    val wStart = w.timeMs.coerceAtLeast(startMs)
                    rawSb.append('<').append(formatLrcTimestamp(wStart)).append('>').append(w.text)
                    if (w.trailingSpace && wIdx < line.words.lastIndex) {
                        rawSb.append(' ')
                    }
                }
                val lastWord = line.words.last()
                val rawEnd = when {
                    lastWord.endTimeMs > lastWord.timeMs -> lastWord.endTimeMs
                    fallbackLineEnd > lastWord.timeMs -> fallbackLineEnd
                    else -> lastWord.timeMs + 450L
                }
                rawSb.append('<').append(formatLrcTimestamp(rawEnd)).append('>').append('\n')
            } else {
                rawSb.append(tag).append(cleanText).append('\n')
            }

            val secondary = when {
                snap.includeTranslation && !line.translatedText.isNullOrBlank() -> line.translatedText
                snap.includeRomanization && !line.romanizedText.isNullOrBlank() -> line.romanizedText
                else -> null
            }?.replace("\n", " ")?.trim()
            if (!secondary.isNullOrEmpty() && !secondary.equals(cleanText, ignoreCase = true)) {
                hasTranslationLane = true
                transSb.append(tag).append(secondary).append('\n')
            }
        }

        val hasUsableLyrics = lrcSb.isNotEmpty()
        val json = JSONObject().apply {
            put("songName", snap.title)
            put("artist", snap.artist)
            if (snap.album.isNotBlank()) put("album", snap.album)
            put("songId", snap.trackId.ifBlank { "${snap.title}_${snap.artist}" })
            put("trackKey", "${snap.trackId}:${snap.durationMs}")
            put("sessionGeneration", generation)
            put("provider", packageName)
            put("source", "stella")
            put("lyricType", 0)
            put("noLyric", !hasUsableLyrics)
            put("lyric", if (hasUsableLyrics) lrcSb.toString() else "")
            if (hasUsableLyrics && hasWordTiming) {
                put("rawLyric", rawSb.toString())
            }
            if (hasUsableLyrics && hasTranslationLane) {
                put("translationLyric", transSb.toString())
            }
        }.toString()

        cachedLyricCacheKey = lyricsSig
        cachedLyricInfoJson = json
        return json
    }

    private fun buildNotification(snap: MediaNotificationSnapshot): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val prevPi = servicePendingIntent(ACTION_PREV, 1)
        val playPausePi = servicePendingIntent(ACTION_PLAY_PAUSE, 2)
        val nextPi = servicePendingIntent(ACTION_NEXT, 3)
        val stopPi = servicePendingIntent(ACTION_STOP, 4)
        val playPauseIcon = if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (snap.isPlaying) "Pause" else "Play"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stella_notif)
            .setContentTitle(snap.title)
            .setContentText(snap.artist)
            .setSubText(snap.album)
            .setLargeIcon(cachedArtBitmap)
            .setContentIntent(contentPi)
            .setDeleteIntent(stopPi)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setOngoing(snap.isPlaying)
            .addAction(android.R.drawable.ic_media_previous, "Previous", prevPi)
            .addAction(playPauseIcon, playPauseLabel, playPausePi)
            .addAction(android.R.drawable.ic_media_next, "Next", nextPi)
            .setStyle(
                MediaNotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }
    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MediaPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
    private fun startForegroundCompat(notification: Notification) {
        try {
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
        } catch (_: Exception) {
        }
    }
    private fun stopForegroundCompat(removeNotification: Boolean) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(removeNotification)
            }
        } catch (_: Exception) {
        }
        isForeground = false
    }
    private fun requestFocus() {
        try {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setWillPauseWhenDucked(false)
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
                .also { focusRequest = it }
            audioManager.requestAudioFocus(req)
        } catch (_: Exception) {
        }
    }
    private fun abandonFocus() {
        try {
            focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        } catch (_: Exception) {
        }
    }
    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Music Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Playback controls and now playing notification"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(channel)
    }
    override fun onDestroy() {
        super.onDestroy()
        abandonFocus()
        try {
            unregisterReceiver(noisyReceiver)
        } catch (_: Exception) {
        }
        mediaSession.isActive = false
        mediaSession.release()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
