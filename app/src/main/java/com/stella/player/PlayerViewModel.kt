package com.stella.player
import android.app.Application
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.min
class PlayerViewModel(application: Application) : AndroidViewModel(application), MediaPlaybackCallbacks {
    private val appContext = application.applicationContext
    private val repo = LibraryRepository(appContext)
    private val queueUidGen = AtomicLong(1L)
    // Main UI state (low-frequency updates only — never ticked every 150ms!)
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()
    // High-frequency playback progress state (only collected by scrub bar, mini progress, and lyrics)
    private val _playbackProgress = MutableStateFlow(PlaybackProgress())
    val playbackProgress: StateFlow<PlaybackProgress> = _playbackProgress.asStateFlow()
    // Real-time audio FFT spectrum bands (42 log-spaced bars, 0f..1f) from Android Visualizer API
    private val _visualizerBands = MutableStateFlow(FloatArray(AudioEngine.VISUALIZER_BAR_COUNT))
    val visualizerBands: StateFlow<FloatArray> = _visualizerBands.asStateFlow()
    private val smoothedBands = FloatArray(AudioEngine.VISUALIZER_BAR_COUNT)
    private var toastJob: Job? = null
    private var romanizeJob: Job? = null
    private var translateJob: Job? = null
    private var lyricsFetchJob: Job? = null
    private var enrichJob: Job? = null
    private var animatedArtJob: Job? = null
    private var lastSavedSec: Long = -1L
    private var lastAppliedEffectiveVol: Float = -1f
    private var autoMixJob: Job? = null
    private var autoMixForTrackId: String? = null
    private var autoMixTargetTrackId: String? = null
    private var autoMixTargetQueuePos: Int = -1
    private var autoMixTargetPath: String? = null
    private var autoMixExitMs: Long = Long.MAX_VALUE
    private var autoMixBlendMs: Long = 5_500L
    private var autoMixEntryMs: Long = 0L
    private var autoMixStartSpeed: Float = 1.0f
    private var autoMixActive: Boolean = false
    private var autoMixFromBottom: Boolean = false
    private var mixFeatureJob: Job? = null
    private var mixBuildJob: Job? = null
    private val audioEngine = AudioEngine(
        context = appContext,
        onPrepared = { durMs ->
            val currentId = _uiState.value.currentTrackId
            _playbackProgress.update { it.copy(durationMs = durMs) }
            if (currentId != null && durMs > 0L) {
                val needsSave = _uiState.value.playlist.any { it.id == currentId && it.durationMs <= 0L }
                if (needsSave) {
                    _uiState.update { state ->
                        state.copy(
                            playlist = state.playlist.map { t ->
                                if (t.id == currentId && t.durationMs <= 0L) t.copy(durationMs = durMs) else t
                            }
                        )
                    }
                    persistTracksAsync()
                }
            }
            pushNotificationSync()
        },
        onCompletion = {
            handleTrackCompleted()
        },
        onVisualizerBands = { raw ->
            val next = FloatArray(smoothedBands.size)
            for (i in smoothedBands.indices) {
                val target = raw.getOrElse(i) { 0f }
                val prev = smoothedBands[i]
                val alpha = if (target > prev) 0.62f else 0.28f
                val v = prev + (target - prev) * alpha
                smoothedBands[i] = v
                next[i] = v
            }
            _visualizerBands.value = next
        }
    )
    init {
        MediaServiceBridge.callbacks = this
        val (dynDark, dynLight) = loadMaterialYouColors()
        _uiState.update { it.copy(materialYouDark = dynDark, materialYouLight = dynLight) }
        viewModelScope.launch {
            val loadedSettings = withContext(Dispatchers.IO) { repo.loadSettings() }
            val loadedTracks = withContext(Dispatchers.IO) { repo.loadTracks() }
            val initialQueue = loadedTracks.map { QueueEntry(queueUidGen.getAndIncrement(), it.id) }
            _uiState.update {
                it.copy(
                    isLoadingLibrary = false,
                    settings = loadedSettings,
                    playlist = loadedTracks,
                    queue = initialQueue,
                    queuePos = if (initialQueue.isNotEmpty()) 0 else -1
                )
            }
            if (loadedSettings.resumeLast && loadedTracks.isNotEmpty()) {
                val (lastId, lastPosMs) = withContext(Dispatchers.IO) { repo.loadLastTrack() }
                if (lastId != null && loadedTracks.any { it.id == lastId }) {
                    val qIdx = initialQueue.indexOfFirst { it.trackId == lastId }
                    if (qIdx != -1) {
                        _uiState.update { it.copy(queuePos = qIdx) }
                    }
                    loadTrackInternal(lastId, autoPlay = false, seekToMs = lastPosMs)
                }
            }
            if (loadedTracks.isNotEmpty()) {
                backfillMetadataAsync()
            }
        }
        startTicker()
    }
    // --- MediaPlaybackCallbacks (from Lock Screen / Notification / Headset) ---
    override fun onMediaPlay() {
        if (!_uiState.value.isPlaying) togglePlayPause()
    }
    override fun onMediaPause() {
        if (_uiState.value.isPlaying) togglePlayPause()
    }
    override fun onMediaToggle() {
        togglePlayPause()
    }
    override fun onMediaNext() {
        nextTrack()
    }
    override fun onMediaPrev() {
        prevTrack()
    }
    override fun onMediaSeekTo(ms: Long) {
        seekTo(ms)
    }
    override fun onMediaStop() {
        if (_uiState.value.isPlaying) {
            audioEngine.pause()
            _uiState.update { it.copy(isPlaying = false) }
        }
    }
    override fun onMediaDuck(ducked: Boolean) {
        audioEngine.setDuckFactor(if (ducked) 0.25f else 1.0f)
    }
    private fun pushNotificationSync() {
        val state = _uiState.value
        val track = state.currentTrack ?: return
        val prog = _playbackProgress.value
        MediaServiceBridge.syncNotification(
            appContext,
            MediaNotificationSnapshot(
                trackId = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkPath = track.artworkPath,
                isPlaying = state.isPlaying,
                positionMs = prog.positionMs,
                durationMs = max(prog.durationMs, track.durationMs),
                speed = state.settings.playbackSpeed,
                syncedLyrics = state.syncedLyrics,
                includeTranslation = state.settings.translateLyrics,
                includeRomanization = state.settings.romanizeLyrics
            )
        )
    }
    private fun restoreBaseVolume(state: PlayerUiState = _uiState.value) {
        val v = if (state.isMuted) 0f else state.volume
        lastAppliedEffectiveVol = v
        audioEngine.applyVolume(v)
    }

    private fun applyVolumeIfChanged(targetVol: Float) {
        if (abs(targetVol - lastAppliedEffectiveVol) > 0.002f) {
            lastAppliedEffectiveVol = targetVol
            audioEngine.applyVolume(targetVol)
        }
    }

    private fun startTicker() {
        viewModelScope.launch {
            while (isActive) {
                val state = _uiState.value
                val hasActiveTimer = state.sleepTimer.endAtMs != null
                delay(if (state.isPlaying || hasActiveTimer) 50L else 350L)

                val liveState = _uiState.value

                val endAt = liveState.sleepTimer.endAtMs
                if (endAt != null) {
                    val remaining = endAt - System.currentTimeMillis()
                    if (remaining <= 0L) {
                        _uiState.update { it.copy(sleepTimer = SleepTimerState()) }
                        if (_uiState.value.isPlaying) {
                            togglePlayPause()
                        }
                        showToast("Sleep timer finished")
                    } else {
                        val totalSec = remaining / 1000L
                        val hrs = totalSec / 3600L
                        val mins = (totalSec % 3600L) / 60L
                        val secs = totalSec % 60L
                        val badge = if (hrs > 0L) "⏱ %d:%02d:%02d".format(hrs, mins, secs) else "⏱ %d:%02d".format(mins, secs)
                        if (badge != liveState.sleepTimer.badgeText) {
                            _uiState.update { it.copy(sleepTimer = it.sleepTimer.copy(badgeText = badge)) }
                        }
                    }
                }

                if (audioEngine.hasLoadedSource() && liveState.isPlaying) {
                    val pos = audioEngine.currentPositionMs()
                    val prevProg = _playbackProgress.value
                    val dur = max(audioEngine.durationMs(), prevProg.durationMs)

                    val currentSec = pos / 2000L
                    val curTrackId = liveState.currentTrackId
                    if (currentSec != lastSavedSec && curTrackId != null) {
                        lastSavedSec = currentSec
                        viewModelScope.launch(Dispatchers.IO) {
                            repo.saveLastTrack(curTrackId, pos)
                        }
                    }

                    val autoMixReady = liveState.settings.autoMixEnabled &&
                        liveState.playMode != PlayMode.LOOP_ONE &&
                        !liveState.sleepTimer.endOfTrack &&
                        autoMixForTrackId == curTrackId &&
                        autoMixTargetPath != null &&
                        audioEngine.isAutoMixReady(autoMixTargetPath!!)

                    if (autoMixReady && dur > 12_000L && pos >= autoMixExitMs) {
                        val targetSpeed = liveState.settings.playbackSpeed
                        if (!autoMixActive) {
                            autoMixActive = true
                            lastAppliedEffectiveVol = -1f
                            audioEngine.startAutoMixDeck(autoMixStartSpeed, preservePitch = true)
                        }
                        val elapsedMix = (pos - autoMixExitMs).coerceAtLeast(0L)
                        val frac = (elapsedMix.toFloat() / autoMixBlendMs.coerceAtLeast(1_500L).toFloat()).coerceIn(0f, 1f)
                        audioEngine.updateAutoMixBlend(
                            fraction = frac,
                            startSpeed = autoMixStartSpeed,
                            targetSpeed = targetSpeed,
                            preservePitch = true
                        )
                        if (frac >= 0.99f || (dur - pos) <= 240L) {
                            commitAutoMixTransition()
                            continue
                        }
                    } else if (!autoMixActive) {
                        val cf = liveState.settings.crossfadeSec
                        if (!liveState.isMuted) {
                            if (cf > 0 && dur > cf * 2000L) {
                                val remSec = (dur - pos) / 1000f
                                val posSec = pos / 1000f
                                val targetVol = when {
                                    remSec <= cf -> max(0.05f, (remSec / cf.toFloat()) * liveState.volume)
                                    posSec < min(2f, cf.toFloat()) -> min(liveState.volume, (posSec / min(2f, cf.toFloat())) * liveState.volume)
                                    else -> liveState.volume
                                }
                                applyVolumeIfChanged(targetVol)
                            } else {
                                applyVolumeIfChanged(liveState.volume)
                            }
                        }
                    }

                    val synced = liveState.syncedLyrics
                    val activeIdx = resolveActiveLyricIndex(synced, pos, prevProg.activeLyricIndex)

                    if (pos != prevProg.positionMs || activeIdx != prevProg.activeLyricIndex || dur != prevProg.durationMs) {
                        _playbackProgress.value = PlaybackProgress(
                            positionMs = pos,
                            durationMs = dur,
                            activeLyricIndex = activeIdx,
                            updatedAtElapsedMs = SystemClock.elapsedRealtime()
                        )
                    }
                }
            }
        }
    }

    private fun resolveActiveLyricIndex(synced: List<LyricLine>, pos: Long, prevIdx: Int): Int {
        if (synced.isEmpty()) return -1
        if (prevIdx in synced.indices) {
            val cur = synced[prevIdx]
            val curTime = cur.timeMs
            if (!cur.isBackground && curTime != null && pos >= curTime) {
                var nextMainTime: Long? = null
                for (i in (prevIdx + 1) until synced.size) {
                    val l = synced[i]
                    if (!l.isBackground && l.timeMs != null) {
                        nextMainTime = l.timeMs
                        break
                    }
                }
                if (nextMainTime == null || pos < nextMainTime) {
                    return prevIdx
                }
            }
        }
        var activeIdx = -1
        for (line in synced) {
            val t = line.timeMs ?: continue
            if (line.isBackground) {
                val end = line.endTimeMs ?: (t + 2500L)
                if (activeIdx == -1 && pos in t..end) activeIdx = line.index
                continue
            }
            if (pos >= t) activeIdx = line.index else break
        }
        return activeIdx
    }

    private fun handleTrackCompleted() {
        val state = _uiState.value
        if (state.sleepTimer.endOfTrack) {
            _uiState.update {
                it.copy(
                    sleepTimer = SleepTimerState(),
                    isPlaying = false
                )
            }
            restoreBaseVolume()
            pushNotificationSync()
            showToast("Stopped at end of track")
            return
        }
        if (state.playMode != PlayMode.LOOP_ONE) {
            nextTrack()
        }
    }
    fun onAudioPermissionGranted() {
        audioEngine.retryVisualizer()
    }
    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2300L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
    // --- File Importing (Audio + LRC + Parallel 6-Worker Fast UFS 3.1 Importer) ---
    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val isBulk = uris.size > 5
            if (isBulk) {
                _uiState.update {
                    it.copy(
                        bulkLoader = BulkLoaderState(
                            active = true,
                            current = 0,
                            total = uris.size,
                            trackTitle = "Scanning ${uris.size} files..."
                        )
                    )
                }
            }
            // Step 1: Resolve display names & sizes in parallel (8 workers)
            val fileMeta = withContext(Dispatchers.IO) {
                coroutineScope {
                    val sem = Semaphore(8)
                    uris.map { uri ->
                        async {
                            sem.withPermit {
                                val (name, size) = repo.queryDisplayNameAndSize(uri)
                                Triple(uri, name, size)
                            }
                        }
                    }.awaitAll()
                }
            }
            val lrcEntries = fileMeta.filter { it.second.endsWith(".lrc", ignoreCase = true) }
            val audioEntries = fileMeta.filter { entry ->
                val name = entry.second.lowercase()
                !name.endsWith(".lrc") && (
                    name.endsWith(".mp3") || name.endsWith(".flac") || name.endsWith(".wav") ||
                        name.endsWith(".m4a") || name.endsWith(".ogg") || name.endsWith(".aac") ||
                        name.endsWith(".opus") || name.endsWith(".wma") || name.endsWith(".alac") ||
                        name.endsWith(".mp4") || !name.contains('.')
                    )
            }
            val showLoader = audioEntries.size > 5
            if (showLoader) {
                _uiState.update {
                    it.copy(
                        bulkLoader = BulkLoaderState(
                            active = true,
                            current = 0,
                            total = audioEntries.size,
                            trackTitle = "Importing ${audioEntries.size} tracks..."
                        )
                    )
                }
            } else if (isBulk) {
                _uiState.update { it.copy(bulkLoader = BulkLoaderState(active = false)) }
            }
            val lrcMap = withContext(Dispatchers.IO) {
                val map = mutableMapOf<String, String>()
                for ((uri, name, _) in lrcEntries) {
                    val base = name.substringBeforeLast('.').lowercase()
                    map[base] = repo.readTextFromUri(uri)
                }
                map
            }
            if (audioEntries.isEmpty() && lrcEntries.isNotEmpty()) {
                var matchedCount = 0
                val updated = _uiState.value.playlist.map { track ->
                    val fileBase = track.fileName.substringBeforeLast('.').lowercase()
                    val titleBase = track.title.lowercase()
                    val matchedLrc = lrcMap[fileBase] ?: lrcMap[titleBase]
                    if (matchedLrc != null) {
                        matchedCount++
                        track.copy(lyrics = matchedLrc)
                    } else track
                }
                if (matchedCount > 0) {
                    _uiState.update { state ->
                        val activeLyrics = updated.firstOrNull { it.id == state.currentTrackId }?.lyrics
                        state.copy(
                            playlist = updated,
                            syncedLyrics = if (activeLyrics != null) parseLrc(activeLyrics) else state.syncedLyrics
                        )
                    }
                    pushNotificationSync()
                    persistTracksAsync()
                    showToast("Matched $matchedCount .lrc file${if (matchedCount == 1) "" else "s"}")
                } else {
                    showToast("No matching tracks for .lrc")
                }
                return@launch
            }
            val existingIds = _uiState.value.playlist.map { it.id }.toSet()
            val doneCount = AtomicInteger(0)
            val lastUiTick = AtomicLong(0L)
            val totalAudio = audioEntries.size
            // Step 2: Parallel 6-worker copy + header-only tag extraction with throttled UI progress!
            val importedOrdered = withContext(Dispatchers.IO) {
                coroutineScope {
                    val sem = Semaphore(6)
                    audioEntries.map { (uri, name, size) ->
                        async {
                            sem.withPermit {
                                val base = name.substringBeforeLast('.').lowercase()
                                val extLyrics = lrcMap[base]
                                val parsed = repo.importAudioUri(uri, name, size, extLyrics)
                                val completed = doneCount.incrementAndGet()
                                if (showLoader) {
                                    val now = SystemClock.elapsedRealtime()
                                    val prev = lastUiTick.get()
                                    if (completed == totalAudio || (now - prev >= 65L && lastUiTick.compareAndSet(prev, now))) {
                                        _uiState.update {
                                            it.copy(
                                                bulkLoader = BulkLoaderState(
                                                    active = true,
                                                    current = completed,
                                                    total = totalAudio,
                                                    trackTitle = parsed?.title ?: name
                                                )
                                            )
                                        }
                                    }
                                }
                                parsed
                            }
                        }
                    }.awaitAll()
                }
            }
            val seenNow = existingIds.toMutableSet()
            val addedTracks = importedOrdered.filterNotNull().filter { seenNow.add(it.id) }
            if (addedTracks.isNotEmpty()) {
                if (showLoader) {
                    _uiState.update {
                        it.copy(bulkLoader = it.bulkLoader.copy(trackTitle = "Saving ${addedTracks.size} tracks..."))
                    }
                }
                val mergedPlaylist = _uiState.value.playlist + addedTracks
                val newQueueEntries = addedTracks.map { QueueEntry(queueUidGen.getAndIncrement(), it.id) }
                withContext(Dispatchers.IO) {
                    repo.saveTracks(mergedPlaylist)
                }
                _uiState.update { state ->
                    val newQueue = if (state.mixState.active) state.queue else state.queue + newQueueEntries
                    state.copy(
                        playlist = mergedPlaylist,
                        queue = newQueue,
                        queuePos = if (state.queuePos == -1 && newQueue.isNotEmpty()) 0 else state.queuePos,
                        bulkLoader = BulkLoaderState(active = false)
                    )
                }
            } else if (showLoader) {
                _uiState.update { it.copy(bulkLoader = BulkLoaderState(active = false)) }
            }
            val count = addedTracks.size
            showToast("$count track${if (count == 1) "" else "s"} added")
            if (addedTracks.isNotEmpty()) backfillMetadataAsync()
        }
    }
    // --- Playback Controls ---
    fun playTrackFromLibrary(trackId: String, scopedTrackIds: List<String>? = null) {
        if (_uiState.value.mixState.active) {
            _uiState.update { it.copy(mixState = MixState()) }
        }
        val state = _uiState.value
        if (!scopedTrackIds.isNullOrEmpty()) {
            // Album / Artist / filtered context: queue ONLY the tracks in this scope
            val orderedIds = if (state.playMode == PlayMode.SHUFFLE) {
                val rest = scopedTrackIds.filter { it != trackId }.shuffled()
                if (scopedTrackIds.contains(trackId)) listOf(trackId) + rest else rest
            } else {
                scopedTrackIds
            }
            val entries = orderedIds.map { QueueEntry(queueUidGen.getAndIncrement(), it) }
            val newPos = entries.indexOfFirst { it.trackId == trackId }.coerceAtLeast(0)
            _uiState.update { it.copy(queue = entries, queuePos = newPos) }
        } else {
            val existingIdx = state.queue.indexOfFirst { it.trackId == trackId }
            if (existingIdx != -1) {
                _uiState.update { it.copy(queuePos = existingIdx) }
            } else {
                rebuildQueue(pinTrackId = trackId)
            }
        }
        loadTrackInternal(trackId, autoPlay = true, seekToMs = 0L)
    }
    fun playFromQueue(queueIndex: Int) {
        val queue = _uiState.value.queue
        if (queueIndex !in queue.indices) return
        _uiState.update { it.copy(queuePos = queueIndex) }
        loadTrackInternal(queue[queueIndex].trackId, autoPlay = true, seekToMs = 0L)
    }
    private fun loadTrackInternal(trackId: String, autoPlay: Boolean, seekToMs: Long) {
        val state = _uiState.value
        val track = state.playlist.firstOrNull { it.id == trackId } ?: return
        val updatedPlaylist = if (autoPlay) {
            state.playlist.map {
                if (it.id == trackId) {
                    it.copy(playCount = it.playCount + 1, lastPlayed = System.currentTimeMillis())
                } else it
            }
        } else state.playlist
        val parsedLyrics = parseLrc(track.lyrics)
        _playbackProgress.value = PlaybackProgress(
            positionMs = seekToMs,
            durationMs = track.durationMs,
            activeLyricIndex = -1,
            updatedAtElapsedMs = SystemClock.elapsedRealtime()
        )
        _uiState.update {
            it.copy(
                playlist = updatedPlaylist,
                currentTrackId = track.id,
                isPlaying = autoPlay,
                syncedLyrics = parsedLyrics,
                activeLyricsProviderLabel = track.lyricsProvider
            )
        }
        if (autoPlay) persistTracksAsync()
        repo.saveLastTrack(track.id, seekToMs)
        resetAutoMixState()
        audioEngine.load(
            path = track.audioPath,
            autoPlay = autoPlay,
            seekToMs = seekToMs,
            speed = state.settings.playbackSpeed,
            preservePitch = state.settings.preservePitch,
            volume = if (state.isMuted) 0f else state.volume,
            looping = state.playMode == PlayMode.LOOP_ONE,
            eqPreset = state.settings.eqPreset,
            customEqBands = state.settings.customEqBands
        )
        if (autoPlay && state.settings.autoMixEnabled) {
            scheduleAutoMixPrep(track.id)
        }
        if (parsedLyrics.isNotEmpty()) {
            if (state.settings.romanizeLyrics) romanizeCurrentLyricsAsync(track.id, parsedLyrics)
            if (state.settings.translateLyrics) translateCurrentLyricsAsync(track.id, parsedLyrics)
        } else if (state.settings.autoFetchLyrics && track.lyrics.isBlank()) {
            fetchOnlineLyrics(track.id, silent = true)
        }
        loadArtworkAndPalette(track.artworkPath)
        if (state.settings.animatedCovers && track.animatedCoverUrl.isNullOrBlank()) {
            fetchAnimatedCoverAsync(track)
        }
        pushNotificationSync()
    }
    private fun romanizeCurrentLyricsAsync(trackId: String, lines: List<LyricLine>) {
        romanizeJob?.cancel()
        romanizeJob = viewModelScope.launch(Dispatchers.Default) {
            val converted = lines.map { line ->
                if (line.isInstrumentalGap) {
                    line
                } else {
                    val romLine = if (!line.romanizedText.isNullOrBlank()) {
                        line.romanizedText
                    } else if (Romanizer.hasNonLatin(line.text)) {
                        Romanizer.romanize(line.text)
                    } else null
                    val romWords = if (line.words.isNotEmpty()) {
                        line.words.map { w ->
                            val rw = if (!w.romanizedText.isNullOrBlank()) {
                                w.romanizedText
                            } else if (Romanizer.hasNonLatin(w.text)) {
                                Romanizer.romanize(w.text)
                            } else w.text
                            w.copy(romanizedText = rw)
                        }
                    } else line.words
                    line.copy(romanizedText = romLine, words = romWords)
                }
            }
            _uiState.update { state ->
                if (state.currentTrackId == trackId) {
                    // Merge romanization without clobbering concurrent translations
                    val merged = state.syncedLyrics.mapIndexed { idx, cur ->
                        val c = converted.getOrNull(idx)
                        if (c != null) cur.copy(romanizedText = c.romanizedText, words = c.words) else cur
                    }
                    state.copy(syncedLyrics = merged)
                } else state
            }
            if (_uiState.value.currentTrackId == trackId) pushNotificationSync()
        }
    }
    private fun translateCurrentLyricsAsync(
        trackId: String,
        lines: List<LyricLine>,
        notifyFailure: Boolean = false,
        forceRefresh: Boolean = false
    ) {
        translateJob?.cancel()
        _uiState.update { it.copy(isTranslatingLyrics = true) }
        translateJob = viewModelScope.launch(Dispatchers.IO) {
            val res = LyricsTranslator.translateLines(appContext, trackId, lines, forceRefresh = forceRefresh)
            _uiState.update { state ->
                if (state.currentTrackId == trackId) {
                    val merged = state.syncedLyrics.mapIndexed { idx, cur ->
                        val t = res.lines.getOrNull(idx)?.translatedText
                        if (!t.isNullOrBlank()) cur.copy(translatedText = t) else cur
                    }
                    state.copy(syncedLyrics = merged, isTranslatingLyrics = false)
                } else {
                    state.copy(isTranslatingLyrics = false)
                }
            }
            if (_uiState.value.currentTrackId == trackId) pushNotificationSync()
            if (notifyFailure && res.hadNetworkFailure) {
                showToast("Translation failed — check internet")
            }
        }
    }
    fun fetchOnlineLyrics(
        targetTrackId: String? = null,
        silent: Boolean = false,
        specificProvider: LyricsProviderId? = null
    ) {
        val state = _uiState.value
        val trackId = targetTrackId ?: state.currentTrackId ?: return
        val track = state.playlist.firstOrNull { it.id == trackId } ?: return
        val provider = specificProvider ?: LyricsProviderId.fromKey(state.settings.preferredLyricsProvider)
        lyricsFetchJob?.cancel()
        _uiState.update { it.copy(isFetchingLyrics = true, menuTrackId = null, showLyricsMenu = false) }
        if (!silent) {
            val label = if (provider == LyricsProviderId.AUTO) "online lyrics" else provider.label
            showToast("Searching $label...")
        }
        lyricsFetchJob = viewModelScope.launch {
            val fetched = withContext(Dispatchers.IO) { OnlineLyricsFetcher.fetch(track, provider, state.settings.disabledLyricsProviders) }
            if (fetched != null && fetched.content.isNotBlank()) {
                val parsed = parseLrc(fetched.content)
                _uiState.update { s ->
                    val updated = s.playlist.map {
                        if (it.id == trackId) {
                            it.copy(
                                lyrics = fetched.content,
                                lyricsProvider = fetched.provider,
                                credits = fetched.credits.ifBlank { it.credits }
                            )
                        } else it
                    }
                    s.copy(
                        isFetchingLyrics = false,
                        playlist = updated,
                        syncedLyrics = if (s.currentTrackId == trackId) parsed else s.syncedLyrics,
                        activeLyricsProviderLabel = if (s.currentTrackId == trackId) fetched.provider else s.activeLyricsProviderLabel
                    )
                }
                val after = _uiState.value
                if (after.currentTrackId == trackId) {
                    _playbackProgress.update { it.copy(activeLyricIndex = -1) }
                    LyricsTranslator.clearCache(appContext, trackId)
                    pushNotificationSync()
                    if (parsed.isNotEmpty()) {
                        if (after.settings.romanizeLyrics) romanizeCurrentLyricsAsync(trackId, parsed)
                        if (after.settings.translateLyrics) translateCurrentLyricsAsync(trackId, parsed, forceRefresh = true)
                    }
                }
                persistTracksAsync()
                if (!silent) {
                    val tag = if (fetched.isWordSynced) "Word-synced" else "Lyrics"
                    showToast("$tag saved (${fetched.provider})")
                }
            } else {
                _uiState.update { it.copy(isFetchingLyrics = false) }
                if (!silent) showToast("No online lyrics found")
            }
        }
    }
    private fun loadArtworkAndPalette(artworkPath: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            val fullBmp = ArtworkCache.getFullBitmap(artworkPath)
            val imgBmp = ArtworkCache.getFullImage(artworkPath)
            val blurredBmp = ArtworkCache.getBlurredImage(artworkPath)
            val palette = ColorExtractor.extract(fullBmp)
            fullBmp?.recycle()
            _uiState.update {
                it.copy(
                    currentArtwork = imgBmp,
                    currentBlurredArtwork = blurredBmp,
                    palette = palette
                )
            }
            pushNotificationSync()
        }
    }
    fun togglePlayPause() {
        val state = _uiState.value
        if (!audioEngine.hasLoadedSource()) {
            val first = state.playlist.firstOrNull() ?: return
            rebuildQueue(pinTrackId = first.id)
            loadTrackInternal(first.id, autoPlay = true, seekToMs = 0L)
            return
        }
        if (state.isPlaying) {
            resetAutoMixState()
            audioEngine.pause()
            restoreBaseVolume(state)
            _uiState.update { it.copy(isPlaying = false) }
        } else {
            restoreBaseVolume(state)
            audioEngine.play()
            _uiState.update { it.copy(isPlaying = true) }
            val curId = state.currentTrackId
            if (state.settings.autoMixEnabled && curId != null) scheduleAutoMixPrep(curId)
        }
        pushNotificationSync()
    }
    fun nextTrack() {
        val state = _uiState.value
        if (state.queue.isEmpty()) return
        if (state.queuePos < state.queue.lastIndex) {
            val nextIdx = state.queuePos + 1
            _uiState.update { it.copy(queuePos = nextIdx) }
            loadTrackInternal(state.queue[nextIdx].trackId, autoPlay = true, seekToMs = 0L)
            return
        }
        // In Queue Loop (LOOP_ALL), loop ONLY Queue A (the current top/mix queue)
        if (state.playMode == PlayMode.LOOP_ALL) {
            _uiState.update { it.copy(queuePos = 0) }
            loadTrackInternal(state.queue[0].trackId, autoPlay = true, seekToMs = 0L)
            return
        }
        // In Mix mode (not LOOP_ALL), promote the next song from Bottom Queue (Queue B) into Top Queue (Queue A)
        if (state.mixState.active && state.mixState.bottomQueue.isNotEmpty()) {
            val promoted = state.mixState.bottomQueue.first()
            val newBottom = state.mixState.bottomQueue.drop(1)
            val newTop = state.queue + QueueEntry(queueUidGen.getAndIncrement(), promoted.trackId)
            val newPos = newTop.lastIndex
            _uiState.update {
                it.copy(
                    queue = newTop,
                    queuePos = newPos,
                    mixState = it.mixState.copy(bottomQueue = newBottom)
                )
            }
            loadTrackInternal(promoted.trackId, autoPlay = true, seekToMs = 0L)
            return
        }
        if (state.playMode == PlayMode.SHUFFLE) {
            _uiState.update { it.copy(queuePos = 0) }
            loadTrackInternal(state.queue[0].trackId, autoPlay = true, seekToMs = 0L)
        }
    }
    fun prevTrack() {
        val state = _uiState.value
        if (_playbackProgress.value.positionMs > 3_000L) {
            seekTo(0L)
            return
        }
        if (state.queue.isEmpty()) return
        val prevIdx = when {
            state.queuePos > 0 -> state.queuePos - 1
            state.playMode == PlayMode.LOOP_ALL || state.playMode == PlayMode.SHUFFLE -> state.queue.lastIndex
            else -> return
        }
        _uiState.update { it.copy(queuePos = prevIdx) }
        loadTrackInternal(state.queue[prevIdx].trackId, autoPlay = true, seekToMs = 0L)
    }
    fun seekTo(ms: Long) {
        val dur = _playbackProgress.value.durationMs
        val clamped = ms.coerceIn(0L, dur.coerceAtLeast(0L))
        resetAutoMixState()
        audioEngine.seekTo(clamped)
        restoreBaseVolume()
        val curId = _uiState.value.currentTrackId
        if (_uiState.value.isPlaying && _uiState.value.settings.autoMixEnabled && curId != null) {
            scheduleAutoMixPrep(curId)
        }
        _playbackProgress.update { it.copy(positionMs = clamped, updatedAtElapsedMs = SystemClock.elapsedRealtime()) }
        pushNotificationSync()
    }
    fun seekByDelta(deltaMs: Long) {
        seekTo(_playbackProgress.value.positionMs + deltaMs)
    }
    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        val muted = clamped == 0f
        lastAppliedEffectiveVol = clamped
        audioEngine.applyVolume(clamped)
        _uiState.update {
            it.copy(
                volume = if (clamped > 0f) clamped else it.volume,
                isMuted = muted
            )
        }
    }
    fun toggleMute() {
        val state = _uiState.value
        val nextMuted = !state.isMuted
        val target = if (nextMuted) 0f else state.volume
        lastAppliedEffectiveVol = target
        audioEngine.applyVolume(target)
        _uiState.update { it.copy(isMuted = nextMuted) }
    }
    fun cyclePlayMode() {
        val state = _uiState.value
        val prevMode = state.playMode
        val nextMode = when (prevMode) {
            PlayMode.OFF -> PlayMode.LOOP_ALL
            PlayMode.LOOP_ALL -> PlayMode.LOOP_ONE
            PlayMode.LOOP_ONE -> PlayMode.SHUFFLE
            PlayMode.SHUFFLE -> PlayMode.OFF
        }
        audioEngine.setLooping(nextMode == PlayMode.LOOP_ONE)
        _uiState.update { it.copy(playMode = nextMode) }
        if (!state.mixState.active && (nextMode == PlayMode.SHUFFLE || (prevMode == PlayMode.SHUFFLE && nextMode == PlayMode.OFF))) {
            rebuildQueue(pinTrackId = state.currentTrackId)
        }
        val toast = when (nextMode) {
            PlayMode.OFF -> "Repeat / Shuffle off"
            PlayMode.LOOP_ALL -> if (state.mixState.active) "Looping top mix queue" else "Loop queue"
            PlayMode.LOOP_ONE -> "Loop current track"
            PlayMode.SHUFFLE -> "Shuffle on"
        }
        showToast(toast)
    }
    fun toggleFavorite() {
        val currentId = _uiState.value.currentTrackId ?: return
        var nowFav = false
        _uiState.update { state ->
            val updated = state.playlist.map { t ->
                if (t.id == currentId) {
                    nowFav = !t.isFavorite
                    t.copy(isFavorite = nowFav)
                } else t
            }
            state.copy(playlist = updated)
        }
        persistTracksAsync()
        showToast(if (nowFav) "Added to Favorites" else "Removed from Favorites")
    }
    // --- Queue Engine ---
    private fun rebuildQueue(pinTrackId: String?) {
        val state = _uiState.value
        val baseIds = state.playlist.map { it.id }
        val orderedIds = if (state.playMode == PlayMode.SHUFFLE) {
            val rest = baseIds.filter { it != pinTrackId }.shuffled()
            if (pinTrackId != null && baseIds.contains(pinTrackId)) listOf(pinTrackId) + rest else rest
        } else {
            baseIds
        }
        val entries = orderedIds.map { QueueEntry(queueUidGen.getAndIncrement(), it) }
        val newPos = if (pinTrackId != null) {
            entries.indexOfFirst { it.trackId == pinTrackId }
        } else if (entries.isNotEmpty()) 0 else -1
        _uiState.update { it.copy(queue = entries, queuePos = newPos) }
    }
    fun playNext(trackId: String) {
        _uiState.update { state ->
            val list = state.queue.toMutableList()
            var qPos = state.queuePos
            val existingIdx = list.indexOfFirst { it.trackId == trackId }
            if (existingIdx != -1 && existingIdx != qPos) {
                list.removeAt(existingIdx)
                if (existingIdx < qPos) qPos--
            }
            val insertAt = (qPos + 1).coerceIn(0, list.size)
            if (qPos !in list.indices || list[qPos].trackId != trackId) {
                list.add(insertAt, QueueEntry(queueUidGen.getAndIncrement(), trackId))
            }
            state.copy(queue = list, queuePos = qPos, menuTrackId = null)
        }
        showToast("Playing next")
    }
    fun addToQueue(trackId: String) {
        _uiState.update { state ->
            val updated = state.queue + QueueEntry(queueUidGen.getAndIncrement(), trackId)
            state.copy(queue = updated, menuTrackId = null)
        }
        showToast("Added to queue")
    }
    fun removeFromQueue(index: Int) {
        _uiState.update { state ->
            if (index !in state.queue.indices) return@update state
            val list = state.queue.toMutableList()
            list.removeAt(index)
            val newPos = when {
                index < state.queuePos -> state.queuePos - 1
                index == state.queuePos -> min(state.queuePos, list.lastIndex)
                else -> state.queuePos
            }
            state.copy(queue = list, queuePos = newPos)
        }
        showToast("Removed from queue")
    }
    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            if (fromIndex !in state.queue.indices || toIndex !in state.queue.indices || fromIndex == toIndex) {
                return@update state
            }
            val list = state.queue.toMutableList()
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            val newPos = when (state.queuePos) {
                fromIndex -> toIndex
                in (toIndex until fromIndex) -> state.queuePos + 1
                in ((fromIndex + 1)..toIndex) -> state.queuePos - 1
                else -> state.queuePos
            }
            state.copy(queue = list, queuePos = newPos)
        }
    }
    fun resetQueue() {
        val state = _uiState.value
        if (state.mixState.active) {
            startFreshMix(forceRestart = true)
            showToast("Mix refreshed")
        } else {
            rebuildQueue(pinTrackId = state.currentTrackId)
            showToast("Queue reset")
        }
    }
    // =========================================================
    // YT MUSIC-STYLE DUAL-QUEUE MIX ENGINE (100% Off-Main-Thread + Lazy Per-Mood Cache)
    // Queue A (Top) = active mix queue (LOOP_ALL loops ONLY Queue A)
    // Queue B (Bottom) = mood-ranked recommendations (autoMix compat + mood/genre)
    // Switching away & back to any mood tab restores its UNTOUCHED candidate list!
    // =========================================================
    fun startFreshMix(forceRestart: Boolean = false) {
        val state = _uiState.value
        val seed = state.currentTrack ?: state.playlist.firstOrNull() ?: run {
            showToast("Add tracks first to start a Mix")
            return
        }
        // If already in an active Mix containing this song and not forcing restart, keep queues intact
        if (!forceRestart && state.mixState.active && state.queue.any { it.trackId == seed.id }) {
            return
        }
        val allTracksSnapshot = state.playlist
        val topQueue = listOf(QueueEntry(queueUidGen.getAndIncrement(), seed.id))
        val langInfo = detectTrackLanguageInfo(seed)
        // Immediately enter Mix UI with Queue A ready so Main Thread NEVER blocks (0ms freeze even on 1,000+ songs!)
        _uiState.update {
            it.copy(
                queue = topQueue,
                queuePos = 0,
                mixState = MixState(
                    active = true,
                    seedTrackId = seed.id,
                    selectedMood = null,
                    dynamicLanguageKey = langInfo.key,
                    dynamicLanguageLabel = langInfo.label,
                    bottomQueue = emptyList(),
                    untouchedMoodLists = emptyMap()
                )
            )
        }
        if (state.currentTrackId != seed.id) {
            loadTrackInternal(seed.id, autoPlay = true, seekToMs = 0L)
        }
        showToast("Mix started • ${seed.title}")
        // Compute ONLY the Default bottom queue on Dispatchers.Default (other moods computed lazily on tap!)
        mixBuildJob?.cancel()
        mixBuildJob = viewModelScope.launch {
            val defaultIds = withContext(Dispatchers.Default) {
                buildMixIdsForMood(
                    seed = seed,
                    allTracks = allTracksSnapshot,
                    mood = null,
                    langKey = langInfo.key
                )
            }
            val bottomEntries = defaultIds.map { QueueEntry(queueUidGen.getAndIncrement(), it) }
            _uiState.update { cur ->
                if (!cur.mixState.active || cur.mixState.seedTrackId != seed.id) cur
                else cur.copy(
                    mixState = cur.mixState.copy(
                        bottomQueue = bottomEntries,
                        untouchedMoodLists = cur.mixState.untouchedMoodLists + ("default" to defaultIds)
                    )
                )
            }
            val live = _uiState.value
            if (live.isPlaying && live.settings.autoMixEnabled && live.currentTrackId == seed.id) {
                scheduleAutoMixPrep(seed.id)
            }
            analyzeMixCandidatesAsync(seed.id)
        }
    }
    fun exitMixMode() {
        mixBuildJob?.cancel()
        mixFeatureJob?.cancel()
        if (!_uiState.value.mixState.active) return
        _uiState.update { it.copy(mixState = MixState()) }
        rebuildQueue(pinTrackId = _uiState.value.currentTrackId)
        showToast("Switched to normal queue")
    }
    fun selectMixMood(mood: MixMood) {
        val state = _uiState.value
        if (!state.mixState.active) {
            startFreshMix(forceRestart = true)
            return
        }
        val mix = state.mixState
        val seed = state.playlist.firstOrNull { it.id == mix.seedTrackId } ?: state.currentTrack ?: return
        // Tapping the currently selected mood unselects it back to Default (null)!
        val nextMood: MixMood? = if (mix.selectedMood == mood) null else mood
        val key = nextMood?.key ?: "default"
        // Fast path: already cached -> instant untouched list restore!
        val cachedIds = mix.untouchedMoodLists[key]
        if (cachedIds != null) {
            val bottomEntries = cachedIds.map { QueueEntry(queueUidGen.getAndIncrement(), it) }
            _uiState.update {
                it.copy(
                    mixState = it.mixState.copy(
                        selectedMood = nextMood,
                        bottomQueue = bottomEntries
                    )
                )
            }
            if (state.isPlaying && state.settings.autoMixEnabled && state.currentTrackId != null) {
                scheduleAutoMixPrep(state.currentTrackId)
            }
            return
        }
        // Lazy off-main-thread compute for first tap on this mood tab
        _uiState.update { it.copy(mixState = it.mixState.copy(selectedMood = nextMood)) }
        val allTracksSnapshot = state.playlist
        val langKey = mix.dynamicLanguageKey
        mixBuildJob?.cancel()
        mixBuildJob = viewModelScope.launch {
            val computedIds = withContext(Dispatchers.Default) {
                buildMixIdsForMood(
                    seed = seed,
                    allTracks = allTracksSnapshot,
                    mood = nextMood,
                    langKey = langKey
                )
            }
            val bottomEntries = computedIds.map { QueueEntry(queueUidGen.getAndIncrement(), it) }
            _uiState.update { cur ->
                if (!cur.mixState.active || cur.mixState.seedTrackId != seed.id) cur
                else cur.copy(
                    mixState = cur.mixState.copy(
                        selectedMood = nextMood,
                        bottomQueue = bottomEntries,
                        untouchedMoodLists = cur.mixState.untouchedMoodLists + (key to computedIds)
                    )
                )
            }
            val live = _uiState.value
            if (live.isPlaying && live.settings.autoMixEnabled && live.currentTrackId != null) {
                scheduleAutoMixPrep(live.currentTrackId)
            }
        }
    }
    fun playFromBottomQueue(bottomIndex: Int) {
        val state = _uiState.value
        val bottom = state.mixState.bottomQueue
        if (bottomIndex !in bottom.indices) return
        val picked = bottom[bottomIndex]
        // Shift from Bottom Queue (Queue B) into Top Queue (Queue A) right after current song!
        // Note: untouchedMoodLists is intentionally NOT modified so switching tabs & returning keeps it untouched!
        val newBottom = bottom.toMutableList().apply { removeAt(bottomIndex) }
        val newTop = state.queue.toMutableList()
        val insertPos = (state.queuePos + 1).coerceIn(0, newTop.size)
        newTop.add(insertPos, QueueEntry(queueUidGen.getAndIncrement(), picked.trackId))
        _uiState.update {
            it.copy(
                queue = newTop,
                queuePos = insertPos,
                mixState = it.mixState.copy(bottomQueue = newBottom)
            )
        }
        loadTrackInternal(picked.trackId, autoPlay = true, seekToMs = 0L)
    }
    fun removeFromBottomQueue(bottomIndex: Int) {
        _uiState.update { state ->
            val bottom = state.mixState.bottomQueue
            if (bottomIndex !in bottom.indices) return@update state
            val nextBottom = bottom.toMutableList().apply { removeAt(bottomIndex) }
            state.copy(mixState = state.mixState.copy(bottomQueue = nextBottom))
        }
        showToast("Removed from Up Next")
    }
    fun moveBottomQueueItem(fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val bottom = state.mixState.bottomQueue
            if (fromIndex !in bottom.indices || toIndex !in bottom.indices || fromIndex == toIndex) {
                return@update state
            }
            val list = bottom.toMutableList()
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            state.copy(mixState = state.mixState.copy(bottomQueue = list))
        }
    }
    private fun buildMixIdsForMood(
        seed: Track,
        allTracks: List<Track>,
        mood: MixMood?,
        langKey: String
    ): List<String> {
        val candidates = allTracks.filter { it.id != seed.id }
        if (candidates.isEmpty()) return emptyList()
        val seedLang = detectTrackLanguageInfo(seed).key
        val seedGenre = seed.genre.trim().lowercase().takeUnless { it.isBlank() || it == "unknown" }.orEmpty()
        val seedArtists = splitArtists(seed.artist).map { it.lowercase() }.toSet()
        // Compute language once per candidate instead of twice
        val withLang = candidates.map { it to detectTrackLanguageInfo(it).key }
        val pool = if (mood == MixMood.LANGUAGE) {
            withLang.filter { it.second == langKey }
        } else {
            withLang
        }
        if (pool.isEmpty()) return emptyList()
        return pool.sortedByDescending { (cand, candLang) ->
            scoreTrackForMix(
                seed = seed,
                cand = cand,
                candLang = candLang,
                mood = mood,
                seedLang = seedLang,
                seedGenre = seedGenre,
                seedArtists = seedArtists
            )
        }.take(40).map { it.first.id }
    }
    private fun scoreTrackForMix(
        seed: Track,
        cand: Track,
        candLang: String,
        mood: MixMood?,
        seedLang: String,
        seedGenre: String,
        seedArtists: Set<String>
    ): Float {
        // 1. AutoMix Compatibility Score (evaluated for EVERY tab even when AutoMix is off!)
        var autoMixCompat = 0f
        if (seed.bpm > 0f && cand.bpm > 0f) {
            val ratio = BeatAnalyzer.computeBeatMatchRatio(seed.bpm, cand.bpm)
            val diff = abs(ratio - 1.0f)
            autoMixCompat += when {
                diff <= 0.02f -> 58f
                diff <= 0.05f -> 46f
                diff <= 0.09f -> 34f
                diff <= 0.12f -> 22f
                else -> (14f - diff * 35f).coerceAtLeast(0f)
            }
        } else {
            val durDiff = abs(seed.durationMs - cand.durationMs)
            autoMixCompat += (12f - (durDiff / 35_000f)).coerceIn(0f, 12f)
        }
        if (seed.energy > 0f && cand.energy > 0f) {
            autoMixCompat += (1f - abs(seed.energy - cand.energy)).coerceIn(0f, 1f) * 20f
        }
        // 2. Genre / Language / Artist affinity
        val candGenre = cand.genre.trim().lowercase().takeUnless { it.isBlank() || it == "unknown" }.orEmpty()
        val candArtists = splitArtists(cand.artist).map { it.lowercase() }.toSet()
        val sharedArtist = candArtists.any { it in seedArtists }
        val sameGenre = seedGenre.isNotEmpty() && candGenre.isNotEmpty() &&
            (candGenre == seedGenre || candGenre.contains(seedGenre) || seedGenre.contains(candGenre))
        val sameLang = candLang == seedLang
        var affinity = 0f
        if (sameGenre) affinity += 24f
        if (sameLang) affinity += 18f
        if (sharedArtist) affinity += 14f
        if (seed.releaseYear > 0 && cand.releaseYear > 0 && abs(seed.releaseYear - cand.releaseYear) <= 4) {
            affinity += 6f
        }
        val textBlob = "${cand.title} ${cand.artist} ${cand.album} ${cand.genre}".lowercase()
        val estEnergy = if (cand.energy > 0f) cand.energy else estimateHeuristicEnergy(textBlob, cand.bpm)
        // 3. Mood-specific weighting (combined with AutoMix compatibility + genre/mood!)
        val moodBonus = when (mood) {
            null -> autoMixCompat * 0.45f + affinity * 0.55f + if (cand.isFavorite) 4f else 0f
            MixMood.FAMILIAR -> {
                val plays = cand.playCount.coerceAtMost(25) * 3.4f
                val fav = if (cand.isFavorite) 24f else 0f
                val recency = if (cand.lastPlayed > 0L) 10f else 0f
                plays + fav + recency
            }
            MixMood.DISCOVER -> {
                val novelty = when {
                    cand.playCount == 0 -> 48f
                    cand.playCount == 1 -> 30f
                    cand.playCount <= 3 -> 16f
                    else -> -(cand.playCount.coerceAtMost(20) * 1.5f)
                }
                val diffArtist = if (!sharedArtist) 12f else -6f
                novelty + diffArtist
            }
            MixMood.PARTY -> {
                val kw = countKeywordHits(textBlob, listOf("party", "dance", "club", "dj", "remix", "disco", "edm", "nachna", "swagat", "bang", "night", "bass", "pop", "bhangra", "hip-hop", "hip hop", "funk"))
                val bpmFit = if (cand.bpm in 108f..140f) 26f else if (cand.bpm > 0f) 6f else 10f
                kw * 14f + bpmFit + estEnergy * 24f
            }
            MixMood.ROMANCE -> {
                val kw = countKeywordHits(textBlob, listOf("love", "romance", "romantic", "heart", "ishq", "dil", "pyaar", "pyar", "mohabbat", "sajana", "sajna", "ballad", "slow", "acoustic", "r&b", "soul", "sweet", "kiss", "forever", "gehra", "dream", "tears"))
                val bpmFit = if (cand.bpm in 62f..106f) 26f else if (cand.bpm > 0f) 4f else 10f
                kw * 16f + bpmFit + (1f - estEnergy) * 18f
            }
            MixMood.PUMP_UP -> {
                val kw = countKeywordHits(textBlob, listOf("rock", "metal", "rap", "trap", "phonk", "hardstyle",
 "anthem", "revenge", "fire", "hype", "battle", "warrior", "king", "beast", "power", "j-rock", "punk", "rage", "vande"))
                val bpmFit = if (cand.bpm in 118f..162f) 26f else if (cand.bpm > 0f) 8f else 10f
                kw * 15f + bpmFit + estEnergy * 30f
            }
            MixMood.WORKOUT -> {
                val kw = countKeywordHits(textBlob, listOf("workout", "gym", "run", "hardstyle", "phonk", "edm",
 "electronic", "techno", "house", "trap", "drill", "rock", "metal", "anthem", "beast", "grind", "hustle", "fighter", "bang", "power"))
                val bpmFit = if (cand.bpm in 124f..172f) 30f else if (cand.bpm > 0f) 6f else 10f
                kw * 14f + bpmFit + estEnergy * 34f
            }
            MixMood.LANGUAGE -> autoMixCompat * 0.55f + affinity * 0.45f
        }
        val tieBreak = ((seed.id.hashCode() xor cand.id.hashCode()) and 0xFF) / 1000f
        return autoMixCompat + affinity + moodBonus + tieBreak
    }
    private fun countKeywordHits(text: String, keywords: List<String>): Int {
        var hits = 0
        for (k in keywords) {
            if (text.contains(k)) hits++
        }
        return hits.coerceAtMost(4)
    }
    private fun estimateHeuristicEnergy(textBlob: String, bpm: Float): Float {
        val highKw = listOf("hardstyle", "phonk", "rock", "metal", "edm", "party", "anthem", "revenge", "dance",
 "trap", "rap", "club", "remix")
        val lowKw = listOf("acoustic", "lofi", "lo-fi", "piano", "ballad", "slow", "ambient", "sleep", "chill", "sufi", "romance", "lullaby")
        var e = 0.5f
        if (bpm > 0f) e = ((bpm - 70f) / 90f).coerceIn(0.15f, 0.95f)
        if (highKw.any { textBlob.contains(it) }) e = (e + 0.25f).coerceAtMost(1f)
        if (lowKw.any { textBlob.contains(it) }) e = (e - 0.25f).coerceAtLeast(0.05f)
        return e
    }
    // Gentle, throttled background BPM + Energy warmer (max 5 tracks with 300ms spacing so phone stays cool & silky!)
    private fun analyzeMixCandidatesAsync(seedId: String) {
        mixFeatureJob?.cancel()
        mixFeatureJob = viewModelScope.launch(Dispatchers.Default) {
            delay(800L)
            val snap = _uiState.value
            val seed = snap.playlist.firstOrNull { it.id == seedId } ?: return@launch
            val toScan = buildList {
                if (seed.bpm <= 0f) add(seed)
                val candIds = snap.mixState.bottomQueue.map { it.trackId }.take(6)
                for (cid in candIds) {
                    val t = snap.playlist.firstOrNull { it.id == cid }
                    if (t != null && t.bpm <= 0f) add(t)
                }
            }.distinctBy { it.id }.take(5)
            if (toScan.isEmpty()) return@launch
            var updatedAny = false
            for (t in toScan) {
                if (!isActive) break
                val feat = BeatAnalyzer.estimateTrackFeatures(t.audioPath, t.durationMs)
                if (feat != null && (feat.first > 0f || feat.second > 0f)) {
                    updatedAny = true
                    _uiState.update { s ->
                        s.copy(
                            playlist = s.playlist.map { cur ->
                                if (cur.id == t.id) cur.copy(
                                    bpm = if (feat.first > 0f) feat.first else cur.bpm,
                                    energy = if (feat.second > 0f) feat.second else cur.energy
                                ) else cur
                            }
                        )
                    }
                }
                delay(300L)
            }
            if (updatedAny) {
                persistTracksAsync()
            }
        }
    }
    // --- Track Menu, Edit, Attach LRC, Cover, Delete ---
    fun openTrackMenu(trackId: String) {
        _uiState.update { it.copy(menuTrackId = trackId) }
    }
    fun closeTrackMenu() {
        _uiState.update { it.copy(menuTrackId = null) }
    }
    fun prepareLrcAttach(trackId: String) {
        _uiState.update { it.copy(menuTrackId = null, pendingMenuActionTrackId = trackId) }
    }
    fun prepareArtChange(trackId: String) {
        _uiState.update { it.copy(menuTrackId = null, pendingMenuActionTrackId = trackId) }
    }
    fun attachLrcToTrack(trackId: String, uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { repo.readTextFromUri(uri) }
            _uiState.update { state ->
                val updated = state.playlist.map { if (it.id == trackId) it.copy(lyrics = text) else it }
                state.copy(
                    playlist = updated,
                    pendingMenuActionTrackId = null,
                    syncedLyrics = if (state.currentTrackId == trackId) parseLrc(text) else state.syncedLyrics
                )
            }
            val currentState = _uiState.value
            if (currentState.currentTrackId == trackId) {
                _playbackProgress.update { it.copy(activeLyricIndex = -1) }
                pushNotificationSync()
                if (currentState.syncedLyrics.isNotEmpty()) {
                    if (currentState.settings.romanizeLyrics) romanizeCurrentLyricsAsync(trackId, currentState.syncedLyrics)
                    if (currentState.settings.translateLyrics) translateCurrentLyricsAsync(trackId, currentState.syncedLyrics)
                }
            }
            persistTracksAsync()
            showToast("Lyrics attached")
        }
    }
    fun changeCoverForTrack(trackId: String, uri: Uri) {
        viewModelScope.launch {
            val newPath = withContext(Dispatchers.IO) { repo.saveCustomCover(trackId, uri) }
            if (newPath == null) {
                showToast("Could not update cover")
                return@launch
            }
            _uiState.update { state ->
                val updated = state.playlist.map { if (it.id == trackId) it.copy(artworkPath = newPath) else it 
}
                state.copy(
                    playlist = updated,
                    pendingMenuActionTrackId = null,
                    artworkRevision = state.artworkRevision + 1
                )
            }
            persistTracksAsync()
            if (_uiState.value.currentTrackId == trackId) {
                loadArtworkAndPalette(newPath)
            }
            showToast("Cover art updated")
        }
    }
    fun openEditTrack(track: Track) {
        _uiState.update { it.copy(menuTrackId = null, editingTrack = track) }
    }
    fun closeEditTrack() {
        _uiState.update { it.copy(editingTrack = null) }
    }
    fun saveTrackEdit(trackId: String, title: String, artist: String, album: String) {
        _uiState.update { state ->
            val updated = state.playlist.map { t ->
                if (t.id == trackId) {
                    t.copy(
                        title = title.trim().ifEmpty { t.title },
                        artist = artist.trim().ifEmpty { "Unknown Artist" },
                        album = album.trim().ifEmpty { "Unknown Album" }
                    )
                } else t
            }
            state.copy(playlist = updated, editingTrack = null)
        }
        persistTracksAsync()
        if (_uiState.value.currentTrackId == trackId) {
            pushNotificationSync()
        }
        showToast("Track info updated")
    }
    fun requestDeleteTrack(track: Track) {
        _uiState.update { it.copy(menuTrackId = null, confirmDeleteTrack = track) }
    }
    fun dismissDeleteConfirm() {
        _uiState.update { it.copy(confirmDeleteTrack = null) }
    }
    fun confirmDeleteTrack(trackId: String) {
        val target = _uiState.value.playlist.firstOrNull { it.id == trackId } ?: return
        val wasPlayingCurrent = _uiState.value.currentTrackId == trackId
        if (wasPlayingCurrent) {
            audioEngine.releasePlayer()
            MediaServiceBridge.stopService(appContext)
            _playbackProgress.value = PlaybackProgress()
        }
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteTrackFiles(target)
        }
        _uiState.update { state ->
            val newPlaylist = state.playlist.filterNot { it.id == trackId }
            val newQueue = state.queue.filterNot { it.trackId == trackId }
            val newBottom = state.mixState.bottomQueue.filterNot { it.trackId == trackId }
            val newPos = if (wasPlayingCurrent) -1 else state.queuePos.coerceAtMost(newQueue.lastIndex)
            state.copy(
                playlist = newPlaylist,
                queue = newQueue,
                queuePos = newPos,
                mixState = state.mixState.copy(bottomQueue = newBottom),
                currentTrackId = if (wasPlayingCurrent) null else state.currentTrackId,
                currentArtwork = if (wasPlayingCurrent) null else state.currentArtwork,
                currentBlurredArtwork = if (wasPlayingCurrent) null else state.currentBlurredArtwork,
                isPlaying = if (wasPlayingCurrent) false else state.isPlaying,
                overlayPage = if (wasPlayingCurrent) OverlayPage.NONE else state.overlayPage,
                confirmDeleteTrack = null
            )
        }
        persistTracksAsync()
        showToast("Track deleted")
    }
    // --- Navigation, Tabs, Filters, Sort ---
    fun switchBottomTab(index: Int) {
        _uiState.update { it.copy(bottomTab = index, showFilterPopover = false) }
    }
    fun setOverlayPage(page: OverlayPage) {
        _uiState.update {
            it.copy(
                overlayPage = page,
                showFilterPopover = false,
                landscapeLyricsOpen = if (page == OverlayPage.NONE) false else it.landscapeLyricsOpen
            )
        }
    }
    fun setLandscapeLyricsOpen(open: Boolean) {
        _uiState.update { it.copy(landscapeLyricsOpen = open) }
    }
    fun openLyricsFromKeyboard() {
        _uiState.update {
            if (it.overlayPage == OverlayPage.PLAYER) it.copy(overlayPage = OverlayPage.LYRICS) else it
        }
    }
    fun navigateBackFromOverlay() {
        _uiState.update { state ->
            when (state.overlayPage) {
                OverlayPage.LYRICS, OverlayPage.QUEUE -> state.copy(overlayPage = OverlayPage.PLAYER)
                OverlayPage.PLAYER -> state.copy(overlayPage = OverlayPage.NONE, landscapeLyricsOpen = false)
                OverlayPage.NONE -> state
            }
        }
    }
    fun switchSubTab(tab: SubTab) {
        _uiState.update { it.copy(subTab = tab, drillGroup = null, showFilterPopover = false) }
    }
    fun setDrillGroup(group: DrillGroup) {
        _uiState.update { it.copy(drillGroup = group, showFilterPopover = false) }
        when (group.type) {
            DrillType.ARTIST -> loadArtistProfileAsync(group.name)
            DrillType.ALBUM -> {
                val sampleArtist = _uiState.value.playlist.firstOrNull {
                    it.album.equals(group.name, ignoreCase = true)
                }?.artist
                loadAlbumWikiAsync(group.name, sampleArtist)
            }
            DrillType.GENRE -> Unit
        }
    }
    fun clearDrillGroup() {
        _uiState.update { it.copy(drillGroup = null) }
    }
    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
    fun toggleFilterMenu() {
        _uiState.update { it.copy(showFilterPopover = !it.showFilterPopover) }
    }
    fun closeFilterMenu() {
        _uiState.update { it.copy(showFilterPopover = false) }
    }
    fun setLrcFilter(filter: LrcFilter) {
        _uiState.update { it.copy(filters = it.filters.copy(lrc = filter)) }
    }
    fun toggleFavFilter() {
        _uiState.update { it.copy(filters = it.filters.copy(favOnly = !it.filters.favOnly)) }
    }
    fun toggleFormatFilter(format: String) {
        _uiState.update { state ->
            val next = if (state.filters.format == format) "all" else format
            state.copy(filters = state.filters.copy(format = next))
        }
    }
    fun resetFilters() {
        _uiState.update { it.copy(filters = FilterState()) }
    }
    fun setSortMode(mode: SortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }
    fun cycleSort() {
        _uiState.update { state ->
            val modes = SortMode.entries
            val next = modes[(modes.indexOf(state.sortMode) + 1) % modes.size]
            state.copy(sortMode = next)
        }
    }
    // --- Settings & Sleep Timer ---
    // --- v6.0 Metadata Enrichment (Genres, Years, Track Numbers, Animated Covers, Artist & Album Wiki) ---
    private fun backfillMetadataAsync() {
        enrichJob?.cancel()
        enrichJob = viewModelScope.launch(Dispatchers.IO) {
            delay(2_500L)
            _uiState.update { it.copy(isEnrichingMetadata = true) }
            val currentList = _uiState.value.playlist
            val localScanned = currentList.map { t ->
                if (t.trackNumber <= 0 || t.genre == "Unknown" || t.releaseYear <= 0) {
                    repo.scanLocalFileMeta(t)
                } else t
            }
            if (localScanned != currentList) {
                _uiState.update { it.copy(playlist = localScanned) }
                repo.saveTracks(localScanned)
            }
            val missing = _uiState.value.playlist.filter {
                it.genre.isBlank() || it.genre.equals("Unknown", ignoreCase = true) || it.releaseYear <= 0
            }.take(30)
            val enrichedBatch = mutableMapOf<String, EnrichedTrackMeta>()
            for (t in missing) {
                if (!isActive) break
                val meta = MetadataEnricher.fetchGenreAndYear(appContext, t)
                if (!meta.genre.isNullOrBlank() || meta.releaseYear > 0) {
                    enrichedBatch[t.id] = meta
                }
                delay(180L)
            }
            if (enrichedBatch.isNotEmpty()) {
                _uiState.update { s ->
                    s.copy(
                        playlist = s.playlist.map { cur ->
                            val meta = enrichedBatch[cur.id] ?: return@map cur
                            cur.copy(
                                genre = if (cur.genre == "Unknown" || cur.genre.isBlank()) (meta.genre ?: cur.genre) else cur.genre,
                                releaseYear = if (cur.releaseYear <= 0 && meta.releaseYear > 0) meta.releaseYear else cur.releaseYear
                            )
                        },
                        isEnrichingMetadata = false
                    )
                }
                repo.saveTracks(_uiState.value.playlist)
            } else {
                _uiState.update { it.copy(isEnrichingMetadata = false) }
            }
        }
    }

    private fun fetchAnimatedCoverAsync(track: Track) {
        animatedArtJob?.cancel()
        animatedArtJob = viewModelScope.launch(Dispatchers.IO) {
            val url = MetadataEnricher.fetchAnimatedCoverUrl(appContext, track.artist, track.album, track.title)
            if (!url.isNullOrBlank()) {
                _uiState.update { s ->
                    s.copy(playlist = s.playlist.map { if (it.id == track.id) it.copy(animatedCoverUrl = url) else it })
                }
                repo.saveTracks(_uiState.value.playlist)
            }
        }
    }
    fun loadArtistProfileAsync(artistName: String) {
        if (_uiState.value.artistProfiles.containsKey(artistName)) return
        viewModelScope.launch(Dispatchers.IO) {
            val profile = MetadataEnricher.fetchArtistProfile(appContext, artistName)
            _uiState.update { s ->
                s.copy(artistProfiles = s.artistProfiles + (artistName to profile))
            }
        }
    }
    fun loadAlbumWikiAsync(albumName: String, artistName: String?) {
        if (_uiState.value.albumWikis.containsKey(albumName)) return
        viewModelScope.launch(Dispatchers.IO) {
            val wiki = MetadataEnricher.fetchAlbumWiki(appContext, albumName, artistName)
            _uiState.update { s ->
                s.copy(albumWikis = s.albumWikis + (albumName to wiki))
            }
        }
    }
    fun setSettingsCategory(category: SettingsCategory) {
        _uiState.update { it.copy(settingsCategory = category) }
    }
    fun setShowPlayerTitleMenu(show: Boolean) {
        _uiState.update { it.copy(showPlayerTitleMenu = show) }
    }
    fun setShowLyricsMenu(show: Boolean) {
        _uiState.update { it.copy(showLyricsMenu = show) }
    }
    fun openCreditsModal(track: Track) {
        _uiState.update { it.copy(showPlayerTitleMenu = false, creditsTrack = track) }
    }
    fun closeCreditsModal() {
        _uiState.update { it.copy(creditsTrack = null) }
    }
    fun goToAlbumFromPlayer(albumName: String) {
        _uiState.update {
            it.copy(
                showPlayerTitleMenu = false,
                bottomTab = 1,
                subTab = SubTab.ALBUMS
            )
        }
        setDrillGroup(DrillGroup.album(albumName))
        viewModelScope.launch {
            delay(65L)
            _uiState.update {
                it.copy(
                    overlayPage = OverlayPage.NONE,
                    landscapeLyricsOpen = false
                )
            }
        }
    }
    fun goToArtistFromPlayer(artistName: String) {
        val primary = splitArtists(artistName).firstOrNull() ?: artistName
        _uiState.update {
            it.copy(
                showPlayerTitleMenu = false,
                bottomTab = 1,
                subTab = SubTab.ARTISTS
            )
        }
        setDrillGroup(DrillGroup.artist(primary))
        viewModelScope.launch {
            delay(65L)
            _uiState.update {
                it.copy(
                    overlayPage = OverlayPage.NONE,
                    landscapeLyricsOpen = false
                )
            }
        }
    }
    fun setInlinePlayerLyrics(enabled: Boolean) {
        updateSettings { it.copy(inlinePlayerLyrics = enabled) }
    }
    fun setAnimatedCovers(enabled: Boolean) {
        updateSettings { it.copy(animatedCovers = enabled) }
        val cur = _uiState.value.currentTrack
        if (enabled && cur != null && cur.animatedCoverUrl.isNullOrBlank()) {
            fetchAnimatedCoverAsync(cur)
        }
    }
    fun setPreferredLyricsProvider(provider: LyricsProviderId) {
        updateSettings { it.copy(preferredLyricsProvider = provider.key) }
        showToast("Lyrics source: ${provider.label}")
    }
    fun setMiniPlayerBlur(v: Float) {
        updateSettings { it.copy(miniPlayerBlur = v.coerceIn(0f, 1f)) }
    }
    fun setMiniPlayerHeightDp(dp: Int) {
        updateSettings { it.copy(miniPlayerHeightDp = dp.coerceIn(52, 84)) }
    }
    fun setMiniPlayerCornerDp(dp: Int) {
        updateSettings { it.copy(miniPlayerCornerDp = dp.coerceIn(0, 32)) }
    }
    fun setMiniPlayerWidthScale(v: Float) {
        updateSettings { it.copy(miniPlayerWidthScale = v.coerceIn(0.82f, 1f)) }
    }
    fun setMiniPlayerMerged(merged: Boolean) {
        updateSettings { it.copy(miniPlayerMerged = merged) }
    }
    fun setNavBarBlur(v: Float) {
        updateSettings { it.copy(navBarBlur = v.coerceIn(0f, 1f)) }
    }
    fun setNavBarHeightDp(dp: Int) {
        updateSettings { it.copy(navBarHeightDp = dp.coerceIn(54, 88)) }
    }
    fun setNavBarCornerDp(dp: Int) {
        updateSettings { it.copy(navBarCornerDp = dp.coerceIn(0, 32)) }
    }
    fun setNavBarWidthScale(v: Float) {
        updateSettings { it.copy(navBarWidthScale = v.coerceIn(0.82f, 1f)) }
    }
    fun setNavBarMerged(merged: Boolean) {
        updateSettings { it.copy(navBarMerged = merged) }
    }
    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        repo.saveSettings(next)
    }
    fun setLiteMode(enabled: Boolean) {
        updateSettings { it.copy(liteMode = enabled) }
    }
    fun setHomeBg(mode: HomeBgMode) {
        updateSettings { it.copy(homeBg = mode) }
        showToast("Home BG: ${mode.label}")
    }
    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
        showToast("Theme: ${mode.label}")
    }
    fun setPlayerBg(mode: HomeBgMode) {
        updateSettings { it.copy(playerBg = mode) }
        showToast("Player BG: ${mode.label}")
    }
    fun setPlayerAppearance(appearance: PlayerAppearance) {
        updateSettings { it.copy(playerAppearance = appearance) }
        showToast("Player Style: ${appearance.label}")
    }
    fun completeOnboarding() {
        updateSettings { it.copy(hasCompletedOnboarding = true) }
    }
    fun setProgressBarStyle(style: ProgressBarStyle) {
        updateSettings { it.copy(progressBarStyle = style) }
        showToast("Progress Bar: ${style.label}")
    }
    fun setSeekbarLiveVisualizer(enabled: Boolean) {
        updateSettings { it.copy(seekbarLiveVisualizer = enabled) }
        showToast(if (enabled) "Seekbar live visualizer on" else "Seekbar smooth animation mode")
    }
    fun setInstrumentalLiveVisualizer(enabled: Boolean) {
        updateSettings { it.copy(instrumentalLiveVisualizer = enabled) }
        showToast(if (enabled) "Instrumental live visualizer on" else "Instrumental smooth progress mode")
    }
    fun onAnimatedCoverFailed(trackId: String) {
        val track = _uiState.value.playlist.firstOrNull { it.id == trackId } ?: return
        if (track.animatedCoverUrl.isNullOrBlank()) return
        // Clear stale broken stream URL and retry once via iTunes -> Apple Music URL resolver
        _uiState.update { s ->
            s.copy(playlist = s.playlist.map { if (it.id == trackId) it.copy(animatedCoverUrl = null) else it })
        }
        animatedArtJob?.cancel()
        animatedArtJob = viewModelScope.launch(Dispatchers.IO) {
            val freshUrl = MetadataEnricher.fetchAnimatedCoverUrl(
                context = appContext,
                artist = track.artist,
                album = track.album,
                title = track.title,
                forceRefresh = true
            )
            if (!freshUrl.isNullOrBlank() && freshUrl != track.animatedCoverUrl) {
                _uiState.update { s ->
                    s.copy(playlist = s.playlist.map { if (it.id == trackId) it.copy(animatedCoverUrl = freshUrl) else it })
                }
                repo.saveTracks(_uiState.value.playlist)
            }
        }
    }
    fun setFluidBlur(amount: Float) {
        updateSettings { it.copy(fluidBlur = amount.coerceIn(0f, 1f)) }
    }
    fun setSpringLyrics(enabled: Boolean) {
        updateSettings { it.copy(springLyrics = enabled) }
    }
    fun setGlowingLyrics(enabled: Boolean) {
        updateSettings { it.copy(glowingLyrics = enabled) }
    }
    fun setBlurUnplayedLyrics(enabled: Boolean) {
        updateSettings { it.copy(blurUnplayedLyrics = enabled) }
    }
    fun setEnlargeActiveLyric(enabled: Boolean) {
        updateSettings { it.copy(enlargeActiveLyric = enabled) }
    }
    fun setWordByWordLyrics(enabled: Boolean) {
        updateSettings { it.copy(wordByWordLyrics = enabled) }
    }
    fun setSeparateBgVocals(enabled: Boolean) {
        updateSettings { it.copy(separateBgVocals = enabled) }
    }
    fun setAutoFetchLyrics(enabled: Boolean) {
        updateSettings { it.copy(autoFetchLyrics = enabled) }
    }
    fun setRomanizeLyrics(enabled: Boolean) {
        updateSettings { it.copy(romanizeLyrics = enabled) }
        val state = _uiState.value
        val trackId = state.currentTrackId
        if (enabled && trackId != null && state.syncedLyrics.isNotEmpty()) {
            romanizeCurrentLyricsAsync(trackId, state.syncedLyrics)
        } else {
            pushNotificationSync()
        }
    }
    fun setTranslateLyrics(enabled: Boolean) {
        updateSettings { it.copy(translateLyrics = enabled) }
        val state = _uiState.value
        val trackId = state.currentTrackId
        if (enabled && trackId != null && state.syncedLyrics.isNotEmpty()) {
            translateCurrentLyricsAsync(trackId, state.syncedLyrics, notifyFailure = true)
        } else {
            pushNotificationSync()
        }
    }
    private fun loadMaterialYouColors(): Pair<Color?, Color?> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val darkInt = ContextCompat.getColor(appContext, android.R.color.system_accent1_200)
                val lightInt = ContextCompat.getColor(appContext, android.R.color.system_accent1_600)
                Pair(Color(darkInt), Color(lightInt))
            } catch (_: Exception) {
                Pair(null, null)
            }
        } else {
            Pair(null, null)
        }
    }
    fun updateDarkThemeActive(isDark: Boolean) {
        if (_uiState.value.isDarkThemeActive != isDark) {
            val (dynDark, dynLight) = loadMaterialYouColors()
            _uiState.update {
                it.copy(
                    isDarkThemeActive = isDark,
                    materialYouDark = dynDark ?: it.materialYouDark,
                    materialYouLight = dynLight ?: it.materialYouLight
                )
            }
        }
    }
    fun setAccentMode(mode: String) {
        setAppAccentMode(mode)
    }
    fun setAppAccentMode(mode: String) {
        updateSettings { it.copy(appAccentMode = mode) }
        val label = when (mode) {
            "material_you" -> "Material You"
            else -> mode.uppercase()
        }
        showToast("App accent: $label")
    }
    fun setPlayerAccentMode(mode: String) {
        updateSettings { it.copy(playerAccentMode = mode) }
        val label = when (mode) {
            "album" -> "Album Cover"
            "app" -> "Match App"
            "material_you" -> "Material You"
            else -> mode.uppercase()
        }
        showToast("Player accent: $label")
    }
    fun setMiniPlayerOnRight(onRight: Boolean) {
        if (_uiState.value.settings.miniPlayerOnRight != onRight) {
            updateSettings { it.copy(miniPlayerOnRight = onRight) }
        }
    }
    fun setLyricScale(scale: Float) {
        val rounded = (scale * 10f).toInt() / 10f
        updateSettings { it.copy(lyricScale = rounded.coerceIn(0.8f, 1.5f)) }
    }
    fun setShowVolume(show: Boolean) {
        updateSettings { it.copy(showVolume = show) }
    }
    fun setPlaybackSpeed(speed: Float) {
        val rounded = (speed * 10f).toInt() / 10f
        val clamped = rounded.coerceIn(0.5f, 2.0f)
        updateSettings { it.copy(playbackSpeed = clamped) }
        audioEngine.applyPlaybackParams(clamped, _uiState.value.settings.preservePitch)
        pushNotificationSync()
    }
    fun setPreservePitch(preserve: Boolean) {
        updateSettings { it.copy(preservePitch = preserve) }
        audioEngine.applyPlaybackParams(_uiState.value.settings.playbackSpeed, preserve)
    }
    fun setCrossfadeSec(sec: Int) {
        val clamped = sec.coerceIn(0, 8)
        updateSettings { it.copy(crossfadeSec = clamped) }
        if (clamped == 0) {
            restoreBaseVolume()
        }
    }
    fun setResumeLast(resume: Boolean) {
        updateSettings { it.copy(resumeLast = resume) }
    }
    fun setEqPreset(preset: EqPreset) {
        updateSettings { it.copy(eqPreset = preset) }
        audioEngine.applyEqPreset(preset, _uiState.value.settings.customEqBands)
        showToast("EQ: ${preset.label}")
    }
    fun setCustomEqBand(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0..4) return
        val snapped = (gainDb * 2f).toInt() / 2f
        val clamped = snapped.coerceIn(-12f, 12f)
        val curBands = _uiState.value.settings.customEqBands.toMutableList()
        while (curBands.size < 5) curBands.add(0f)
        curBands[bandIndex] = clamped
        val finalBands = curBands.take(5)
        updateSettings { it.copy(eqPreset = EqPreset.CUSTOM, customEqBands = finalBands) }
        audioEngine.applyCustomEqBands(finalBands)
    }
    fun resetCustomEq() {
        updateSettings { it.copy(eqPreset = EqPreset.CUSTOM, customEqBands = DEFAULT_CUSTOM_EQ_BANDS) }
        audioEngine.applyCustomEqBands(DEFAULT_CUSTOM_EQ_BANDS)
        showToast("Custom EQ reset to 0 dB")
    }
    fun setAutoMixEnabled(enabled: Boolean) {
        updateSettings { it.copy(autoMixEnabled = enabled) }
        if (enabled) {
            showToast("Beat-Matched AutoMix on")
            val curId = _uiState.value.currentTrackId
            if (_uiState.value.isPlaying && curId != null) scheduleAutoMixPrep(curId)
        } else {
            resetAutoMixState()
            restoreBaseVolume()
            showToast("AutoMix off")
        }
    }
    fun toggleLyricsProvider(provider: LyricsProviderId, enabled: Boolean) {
        if (provider.requiresAuth) {
            showToast("${provider.label.removeSuffix(" *")} requires account login")
            return
        }
        updateSettings { s ->
            val next = s.disabledLyricsProviders.toMutableSet()
            if (enabled) next.remove(provider.key) else next.add(provider.key)
            s.copy(disabledLyricsProviders = next)
        }
    }
    fun setInstrumentalStyle(style: InstrumentalStyle) {
        updateSettings { it.copy(instrumentalStyle = style) }
        showToast("Instrumental style: ${style.label}")
    }
    fun setSleepTimerCustom(hours: Int, minutes: Int) {
        val totalMins = (hours.coerceIn(0, 12) * 60) + minutes.coerceIn(0, 59)
        if (totalMins <= 0) {
            setSleepTimer("0")
            return
        }
        val endAt = System.currentTimeMillis() + totalMins * 60_000L
        val h = totalMins / 60
        val m = totalMins % 60
        val badge = if (h > 0) "⏱ %d:%02d:00".format(h, m) else "⏱ %d:00".format(m)
        _uiState.update {
            it.copy(
                sleepTimer = SleepTimerState(
                    selectedOption = "custom",
                    badgeText = badge,
                    endAtMs = endAt,
                    endOfTrack = false
                )
            )
        }
        val label = if (h > 0) "${h}h ${m}m" else "${m}m"
        showToast("Sleep timer set for $label")
    }
    private fun resetAutoMixState() {
        autoMixJob?.cancel()
        autoMixJob = null
        autoMixForTrackId = null
        autoMixTargetTrackId = null
        autoMixTargetQueuePos = -1
        autoMixTargetPath = null
        autoMixExitMs = Long.MAX_VALUE
        autoMixBlendMs = 5_500L
        autoMixEntryMs = 0L
        autoMixStartSpeed = _uiState.value.settings.playbackSpeed
        autoMixActive = false
        autoMixFromBottom = false
        audioEngine.cancelAutoMix()
    }
    private fun resolveNextAutoMixTarget(state: PlayerUiState): Triple<String, Int, Boolean>? {
        if (state.queue.isEmpty()) return null
        if (state.queuePos < state.queue.lastIndex) {
            val idx = state.queuePos + 1
            return Triple(state.queue[idx].trackId, idx, false)
        }
        // LOOP_ALL loops ONLY Queue A
        if (state.playMode == PlayMode.LOOP_ALL) {
            return if (state.queue.size > 1) Triple(state.queue[0].trackId, 0, false) else null
        }
        // Mix mode pulls from Bottom Queue (Queue B)
        if (state.mixState.active && state.mixState.bottomQueue.isNotEmpty()) {
            return Triple(state.mixState.bottomQueue.first().trackId, state.queue.size, true)
        }
        if (state.playMode == PlayMode.SHUFFLE && state.queue.size > 1) {
            return Triple(state.queue[0].trackId, 0, false)
        }
        return null
    }
    private fun scheduleAutoMixPrep(currentTrackId: String) {
        autoMixJob?.cancel()
        val state = _uiState.value
        if (!state.settings.autoMixEnabled || state.playMode == PlayMode.LOOP_ONE || state.sleepTimer.endOfTrack) return
        val target = resolveNextAutoMixTarget(state) ?: return
        val (nextTrackId, nextPos, fromBottom) = target
        val currentTrack = state.playlist.firstOrNull { it.id == currentTrackId } ?: return
        val nextTrack = state.playlist.firstOrNull { it.id == nextTrackId } ?: return
        if (currentTrack.id == nextTrack.id) return
        autoMixJob = viewModelScope.launch {
            delay(1_200L)
            val liveState = _uiState.value
            if (!liveState.settings.autoMixEnabled || liveState.currentTrackId != currentTrackId) return@launch
            val curDur = max(audioEngine.durationMs(), currentTrack.durationMs)
            val nextDur = nextTrack.durationMs.takeIf { it > 0L } ?: 180_000L
            if (curDur < 16_000L) return@launch
            val (outro, intro) = withContext(Dispatchers.Default) {
                val o = BeatAnalyzer.analyzeOutro(currentTrack.audioPath, curDur)
                val i = BeatAnalyzer.analyzeIntro(nextTrack.audioPath, nextDur)
                Pair(o, i)
            }
            if (_uiState.value.currentTrackId != currentTrackId || !_uiState.value.settings.autoMixEnabled) return@launch
            // Cache discovered BPMs onto tracks for instant future Mix compatibility scoring
            if ((outro != null && outro.bpm > 0f && currentTrack.bpm <= 0f) ||
                (intro != null && intro.bpm > 0f && nextTrack.bpm <= 0f)
            ) {
                _uiState.update { s ->
                    s.copy(
                        playlist = s.playlist.map { t ->
                            when {
                                t.id == currentTrack.id && t.bpm <= 0f && outro != null && outro.bpm > 0f -> t.copy(bpm = outro.bpm)
                                t.id == nextTrack.id && t.bpm <= 0f && intro != null && intro.bpm > 0f -> t.copy(bpm = intro.bpm)
                                else -> t
                            }
                        }
                    )
                }
                persistTracksAsync()
            }
            val baseSpeed = _uiState.value.settings.playbackSpeed
            val ratio = if (outro != null && intro != null && outro.confidence > 1.25f && intro.confidence > 1.25f) {
                BeatAnalyzer.computeBeatMatchRatio(outro.bpm, intro.bpm)
            } else 1.0f
            val entryMs = intro?.entryMs ?: 0L
            val exitMs = (outro?.exitMs ?: (curDur - 5_500L)).coerceIn(curDur / 2L, curDur - 3_000L)
            val blendMs = (curDur - exitMs).coerceIn(3_000L, 8_500L)
            val startSpeed = (baseSpeed * ratio).coerceIn(0.85f, 1.15f)
            autoMixForTrackId = currentTrackId
            autoMixTargetTrackId = nextTrack.id
            autoMixTargetQueuePos = nextPos
            autoMixTargetPath = nextTrack.audioPath
            autoMixExitMs = exitMs
            autoMixBlendMs = blendMs
            autoMixEntryMs = entryMs
            autoMixStartSpeed = startSpeed
            autoMixActive = false
            autoMixFromBottom = fromBottom
            audioEngine.prepareAutoMixDeck(
                path = nextTrack.audioPath,
                seekToMs = entryMs,
                startSpeed = startSpeed,
                preservePitch = true
            )
        }
    }
    private fun commitAutoMixTransition() {
        val targetId = autoMixTargetTrackId ?: return
        val targetPos = autoMixTargetQueuePos
        val fromBottom = autoMixFromBottom
        val entryMs = autoMixEntryMs
        val state = _uiState.value
        val track = state.playlist.firstOrNull { it.id == targetId } ?: run {
            resetAutoMixState()
            return
        }
        val promotedDur = audioEngine.commitAutoMixDeck(
            targetSpeed = state.settings.playbackSpeed,
            preservePitch = state.settings.preservePitch,
            looping = state.playMode == PlayMode.LOOP_ONE,
            eqPreset = state.settings.eqPreset,
            customEqBands = state.settings.customEqBands
        )
        autoMixJob?.cancel()
        autoMixJob = null
        autoMixForTrackId = null
        autoMixTargetTrackId = null
        autoMixTargetQueuePos = -1
        autoMixTargetPath = null
        autoMixExitMs = Long.MAX_VALUE
        autoMixActive = false
        autoMixFromBottom = false
        val updatedPlaylist = state.playlist.map {
            if (it.id == targetId) {
                it.copy(
                    playCount = it.playCount + 1,
                    lastPlayed = System.currentTimeMillis(),
                    durationMs = if (it.durationMs <= 0L && promotedDur > 0L) promotedDur else it.durationMs
                )
            } else it
        }
        val parsedLyrics = parseLrc(track.lyrics)
        val livePos = audioEngine.currentPositionMs().coerceAtLeast(entryMs)
        _playbackProgress.value = PlaybackProgress(
            positionMs = livePos,
            durationMs = max(promotedDur, track.durationMs),
            activeLyricIndex = -1,
            updatedAtElapsedMs = SystemClock.elapsedRealtime()
        )
        _uiState.update { s ->
            val newTopQueue = if (fromBottom) s.queue + QueueEntry(queueUidGen.getAndIncrement(), track.id) else s.queue
            val newBottomQueue = if (fromBottom && s.mixState.bottomQueue.isNotEmpty() && s.mixState.bottomQueue.first().trackId == track.id) {
                s.mixState.bottomQueue.drop(1)
            } else s.mixState.bottomQueue
            val resolvedPos = if (fromBottom) newTopQueue.lastIndex else if (targetPos in newTopQueue.indices) targetPos else s.queuePos
            s.copy(
                playlist = updatedPlaylist,
                queue = newTopQueue,
                queuePos = resolvedPos,
                mixState = s.mixState.copy(bottomQueue = newBottomQueue),
                currentTrackId = track.id,
                isPlaying = true,
                syncedLyrics = parsedLyrics,
                activeLyricsProviderLabel = track.lyricsProvider
            )
        }
        persistTracksAsync()
        repo.saveLastTrack(track.id, livePos)
        if (parsedLyrics.isNotEmpty()) {
            if (state.settings.romanizeLyrics) romanizeCurrentLyricsAsync(track.id, parsedLyrics)
            if (state.settings.translateLyrics) translateCurrentLyricsAsync(track.id, parsedLyrics)
        } else if (state.settings.autoFetchLyrics && track.lyrics.isBlank()) {
            fetchOnlineLyrics(track.id, silent = true)
        }
        loadArtworkAndPalette(track.artworkPath)
        if (state.settings.animatedCovers && track.animatedCoverUrl.isNullOrBlank()) {
            fetchAnimatedCoverAsync(track)
        }
        pushNotificationSync()
        if (state.settings.autoMixEnabled) {
            scheduleAutoMixPrep(track.id)
        }
    }
    fun setSleepTimer(option: String) {
        when (option) {
            "0" -> {
                _uiState.update { it.copy(sleepTimer = SleepTimerState(selectedOption = "0")) }
                showToast("Sleep timer off")
            }
            "track" -> {
                _uiState.update {
                    it.copy(
                        sleepTimer = SleepTimerState(
                            selectedOption = "track",
                            badgeText = "⏱ End of track",
                            endOfTrack = true
                        )
                    )
                }
                showToast("Stopping after current track")
            }
            else -> {
                val mins = option.toIntOrNull() ?: return
                val endAt = System.currentTimeMillis() + mins * 60_000L
                _uiState.update {
                    it.copy(
                        sleepTimer = SleepTimerState(
                            selectedOption = option,
                            badgeText = "⏱ $mins:00",
                            endAtMs = endAt,
                            endOfTrack = false
                        )
                    )
                }
                showToast("Sleep timer set for ${mins}m")
            }
        }
    }
    fun requestClearAllData() {
        _uiState.update { it.copy(confirmClearAll = true) }
    }
    fun dismissClearAllData() {
        _uiState.update { it.copy(confirmClearAll = false) }
    }
    fun confirmClearAllData() {
        audioEngine.releasePlayer()
        MediaServiceBridge.stopService(appContext)
        _playbackProgress.value = PlaybackProgress()
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.clearAll() }
            _uiState.value = PlayerUiState(isLoadingLibrary = false)
            showToast("All data cleared")
        }
    }
    private fun persistTracksAsync() {
        val snapshot = _uiState.value.playlist
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveTracks(snapshot)
        }
    }
    override fun onCleared() {
        super.onCleared()
        if (MediaServiceBridge.callbacks === this) {
            MediaServiceBridge.callbacks = null
        }
        MediaServiceBridge.stopService(appContext)
        audioEngine.releasePlayer()
    }
}
