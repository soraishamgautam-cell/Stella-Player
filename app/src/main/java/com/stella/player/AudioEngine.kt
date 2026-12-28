package com.stella.player
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.Equalizer
import android.media.audiofx.Visualizer
import android.os.PowerManager
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
data class BeatAnalysis(
    val bpm: Float,
    val confidence: Float,
    val beatPhaseMs: Long,
    val entryMs: Long,
    val exitMs: Long
)
object BeatAnalyzer {
    private const val FRAME_MS = 20L
    private const val MIN_BPM = 65f
    private const val MAX_BPM = 175f
    fun analyzeOutro(path: String, durationMs: Long): BeatAnalysis? {
        if (durationMs < 14_000L) return null
        val windowMs = min(18_000L, durationMs / 2L)
        val startMs = (durationMs - windowMs).coerceAtLeast(0L)
        val env = extractEnergyEnvelope(path, startMs, windowMs) ?: return null
        if (env.size < 80) return null
        val (bpm, conf, phaseFrame) = estimateBpmAndPhase(env)
        val peak = env.maxOrNull()?.coerceAtLeast(0.001f) ?: return null
        val silenceThresh = peak * 0.14f
        // Find last audible frame so we don't crossfade over dead trailing silence
        var lastAudible = env.lastIndex
        while (lastAudible > env.size / 3 && env[lastAudible] < silenceThresh) {
            lastAudible--
        }
        val activeEndMs = startMs + lastAudible * FRAME_MS
        val idealMixLeadMs = if (bpm > 0f && conf > 1.25f) {
            // Snap blend window to ~8 or 16 beats (clamped 4.5s..8.5s)
            val beatMs = 60_000f / bpm
            val beats = if (beatMs * 16f <= 8_500f) 16f else 8f
            (beatMs * beats).toLong().coerceIn(4_500L, 8_500L)
        } else {
            6_000L
        }
        val exitMs = (activeEndMs - idealMixLeadMs).coerceIn(startMs, (durationMs - 3_000L).coerceAtLeast(startMs))
        val beatPhaseMs = startMs + phaseFrame * FRAME_MS
        return BeatAnalysis(
            bpm = bpm,
            confidence = conf,
            beatPhaseMs = beatPhaseMs,
            entryMs = 0L,
            exitMs = exitMs
        )
    }
    fun analyzeIntro(path: String, durationMs: Long): BeatAnalysis? {
        if (durationMs < 10_000L) return null
        val windowMs = min(18_000L, durationMs / 2L)
        val env = extractEnergyEnvelope(path, 0L, windowMs) ?: return null
        if (env.size < 80) return null
        val (bpm, conf, phaseFrame) = estimateBpmAndPhase(env)
        val peak = env.maxOrNull()?.coerceAtLeast(0.001f) ?: return null
        val entryThresh = peak * 0.18f
        // Skip leading silence / quiet pad so the incoming track enters with presence
        var firstActive = 0
        while (firstActive < env.size / 2 && env[firstActive] < entryThresh) {
            firstActive++
        }
        val rawEntryMs = (firstActive * FRAME_MS).coerceIn(0L, min(10_000L, durationMs / 4L))
        val beatPhaseMs = phaseFrame * FRAME_MS
        // Snap entry to nearest beat phase if confident
        val snappedEntryMs = if (bpm > 0f && conf > 1.25f) {
            val beatMs = (60_000f / bpm).toLong().coerceAtLeast(250L)
            val offset = ((rawEntryMs - beatPhaseMs) % beatMs + beatMs) % beatMs
            val candidate = rawEntryMs - offset
            if (candidate >= 0L) candidate else rawEntryMs
        } else {
            rawEntryMs
        }
        return BeatAnalysis(
            bpm = bpm,
            confidence = conf,
            beatPhaseMs = beatPhaseMs,
            entryMs = snappedEntryMs.coerceIn(0L, 12_000L),
            exitMs = durationMs
        )
    }
    fun estimateTrackFeatures(path: String, durationMs: Long): Pair<Float, Float>? {
        val safeDur = if (durationMs > 0L) durationMs else 90_000L
        val windowMs = min(10_000L, (safeDur / 2L).coerceAtLeast(4_000L))
        val startMs = if (safeDur > 30_000L) (safeDur / 3L) else 0L
        val env = extractEnergyEnvelope(path, startMs, windowMs) ?: return null
        if (env.size < 45) return null
        val (bpm, conf, _) = estimateBpmAndPhase(env)
        var sum = 0.0
        for (v in env) sum += v
        val avgEnergy = (sum / env.size).toFloat().coerceIn(0f, 1f)
        val validBpm = if (bpm in MIN_BPM..MAX_BPM && conf >= 1.05f) bpm else 0f
        return Pair(validBpm, avgEnergy)
    }
    fun computeBeatMatchRatio(fromBpm: Float, toBpm: Float): Float {
        if (fromBpm !in MIN_BPM..MAX_BPM || toBpm !in MIN_BPM..MAX_BPM) return 1.0f
        val candidates = listOf(
            fromBpm / toBpm,
            (fromBpm * 2f) / toBpm,
            (fromBpm * 0.5f) / toBpm
        )
        val best = candidates.minByOrNull { abs(it - 1.0f) } ?: 1.0f
        return if (best in 0.88f..1.12f) best else 1.0f
    }
    private fun estimateBpmAndPhase(env: FloatArray): Triple<Float, Float, Int> {
        val n = env.size
        val flux = FloatArray(n)
        for (i in 1 until n) {
            val diff = env[i] - env[i - 1]
            flux[i] = if (diff > 0f) diff else 0f
        }
        val minLag = (60_000f / (MAX_BPM * FRAME_MS)).roundToInt().coerceAtLeast(10)
        val maxLag = (60_000f / (MIN_BPM * FRAME_MS)).roundToInt().coerceAtMost(n / 2)
        if (maxLag <= minLag) return Triple(0f, 0f, 0)
        var bestLag = minLag
        var bestScore = 0f
        var sumScore = 0f
        var lagCount = 0
        for (lag in minLag..maxLag) {
            var corr = 0f
            val limit = n - lag
            for (i in 0 until limit) {
                corr += flux[i] * flux[i + lag]
            }
            val normCorr = corr / limit.coerceAtLeast(1)
            sumScore += normCorr
            lagCount++
            if (normCorr > bestScore) {
                bestScore = normCorr
                bestLag = lag
            }
        }
        val avgScore = (sumScore / lagCount.coerceAtLeast(1)).coerceAtLeast(1e-7f)
        val confidence = bestScore / avgScore
        val bpm = 60_000f / (bestLag * FRAME_MS)
        // Find strongest beat phase offset within [0, bestLag)
        var bestPhase = 0
        var bestPhaseScore = -1f
        for (p in 0 until bestLag) {
            var acc = 0f
            var idx = p
            while (idx < n) {
                acc += flux[idx]
                idx += bestLag
            }
            if (acc > bestPhaseScore) {
                bestPhaseScore = acc
                bestPhase = p
            }
        }
        return Triple(bpm, confidence, bestPhase)
    }
    private fun extractEnergyEnvelope(path: String, startMs: Long, windowMs: Long): FloatArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(path)
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = f
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) format.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
            val channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1) else 2
            extractor.selectTrack(audioTrack)
            if (startMs > 0L) {
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()
            val targetFrames = (windowMs / FRAME_MS).toInt().coerceIn(40, 1200)
            val samplesPerFrame = ((sampleRate * FRAME_MS) / 1000L).toInt().coerceAtLeast(64)
            val envelope = FloatArray(targetFrames)
            var frameIdx = 0
            var accSq = 0.0
            var accCnt = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var loops = 0
            val maxLoops = 2600
            while (!outputDone && frameIdx < targetFrames && loops < maxLoops) {
                loops++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val sampleSize = extractor.readSampleData(buf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, pts, 0)
                                extractor.advance()
                                if (pts > (startMs + windowMs + 2_000L) * 1000L) {
                                    inputDone = true
                                }
                            }
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size >= 2) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val totalShorts = shortBuf.remaining()
                        var s = 0
                        while (s + channels <= totalShorts && frameIdx < targetFrames) {
                            var mono = 0.0
                            for (c in 0 until channels) {
                                mono += shortBuf.get(s + c).toDouble() / 32768.0
                            }
                            mono /= channels
                            accSq += mono * mono
                            accCnt++
                            if (accCnt >= samplesPerFrame) {
                                envelope[frameIdx++] = sqrt(accSq / accCnt).toFloat()
                                accSq = 0.0
                                accCnt = 0
                            }
                            s += channels
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            if (frameIdx < 40) null else envelope.copyOf(frameIdx)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
class AudioEngine(
    private val context: Context,
    private val onPrepared: (durationMs: Long) -> Unit,
    private val onCompletion: () -> Unit,
    private val onVisualizerBands: (FloatArray) -> Unit = {}
) {
    private var mediaPlayer: MediaPlayer? = null
    private var nextPlayer: MediaPlayer? = null
    private var nextPrepared = false
    private var nextPath: String? = null
    private var nextDurationMs: Long = 0L
    private var lastDeckBSpeed: Float = 1.0f
    private var equalizer: Equalizer? = null
    private var visualizer: Visualizer? = null
    private var currentSessionId: Int = 0
    private var isPrepared = false
    private var currentEq: EqPreset = EqPreset.FLAT
    private var currentCustomBands: List<Float> = DEFAULT_CUSTOM_EQ_BANDS
    private var baseVolume: Float = 1.0f
    private var duckFactor: Float = 1.0f
    private var agcRunningPeak: Float = 14f
    companion object {
        const val VISUALIZER_BAR_COUNT = 42
    }
    fun load(
        path: String,
        autoPlay: Boolean,
        seekToMs: Long,
        speed: Float,
        preservePitch: Boolean,
        volume: Float,
        looping: Boolean,
        eqPreset: EqPreset,
        customEqBands: List<Float> = currentCustomBands
    ) {
        cancelAutoMix()
        releasePlayer()
        currentEq = eqPreset
        currentCustomBands = customEqBands
        baseVolume = volume.coerceIn(0f, 1f)
        val mp = MediaPlayer()
        try {
            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(path)
            mp.isLooping = looping
            mp.setOnPreparedListener { player ->
                isPrepared = true
                currentSessionId = player.audioSessionId
                applyEffectiveVolume()
                applyPlaybackParams(speed, preservePitch, shouldBePlaying = autoPlay)
                attachEqualizer(currentSessionId, currentEq, currentCustomBands)
                attachVisualizer(currentSessionId)
                if (seekToMs > 0L) {
                    val safePos = seekToMs.coerceAtMost(player.duration.toLong().coerceAtLeast(0L)).toInt()
                    player.seekTo(safePos)
                }
                onPrepared(player.duration.toLong().coerceAtLeast(0L))
                if (autoPlay) {
                    player.start()
                    setVisualizerEnabled(true)
                }
            }
            mp.setOnCompletionListener {
                if (!it.isLooping) {
                    onCompletion()
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                isPrepared = false
                true
            }
            mediaPlayer = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            releasePlayer()
        }
    }
    // --- DUAL-DECK BEAT-MATCHED AUTOMIX ---
    fun prepareAutoMixDeck(
        path: String,
        seekToMs: Long,
        startSpeed: Float,
        preservePitch: Boolean,
        onReady: () -> Unit = {}
    ) {
        cancelAutoMix()
        val mp = MediaPlayer()
        try {
            mp.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(path)
            mp.isLooping = false
            mp.setOnPreparedListener { player ->
                nextPrepared = true
                nextDurationMs = player.duration.toLong().coerceAtLeast(0L)
                player.setVolume(0f, 0f)
                val clamped = startSpeed.coerceIn(0.5f, 2.0f)
                lastDeckBSpeed = clamped
                try {
                    val params = PlaybackParams().apply {
                        this.speed = clamped
                        this.pitch = if (preservePitch) 1.0f else clamped
                    }
                    player.playbackParams = params
                    if (player.isPlaying) player.pause()
                } catch (_: Exception) {
                }
                if (seekToMs > 0L) {
                    player.seekTo(seekToMs.coerceAtMost(nextDurationMs).toInt())
                }
                onReady()
            }
            mp.setOnErrorListener { _, _, _ ->
                cancelAutoMix()
                true
            }
            nextPlayer = mp
            nextPath = path
            nextPrepared = false
            mp.prepareAsync()
        } catch (_: Exception) {
            cancelAutoMix()
        }
    }
    fun isAutoMixReady(path: String): Boolean = nextPlayer != null && nextPrepared && nextPath == path
    fun startAutoMixDeck(startSpeed: Float, preservePitch: Boolean) {
        val np = nextPlayer ?: return
        if (!nextPrepared) return
        try {
            val clamped = startSpeed.coerceIn(0.5f, 2.0f)
            lastDeckBSpeed = clamped
            np.setVolume(0.01f, 0.01f)
            try {
                np.playbackParams = PlaybackParams().apply {
                    this.speed = clamped
                    this.pitch = if (preservePitch) 1.0f else clamped
                }
            } catch (_: Exception) {
            }
            if (!np.isPlaying) np.start()
        } catch (_: Exception) {
            cancelAutoMix()
        }
    }
    fun updateAutoMixBlend(
        fraction: Float,
        startSpeed: Float,
        targetSpeed: Float,
        preservePitch: Boolean
    ) {
        val t = fraction.coerceIn(0f, 1f)
        val effVol = (baseVolume * duckFactor).coerceIn(0f, 1f)
        // Equal-power crossfade curve so perceived loudness stays rock-steady during the mix
        val gainA = cos(t * PI * 0.5).toFloat().coerceIn(0f, 1f)
        val gainB = sin(t * PI * 0.5).toFloat().coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(effVol * gainA, effVol * gainA)
        } catch (_: Exception) {
        }
        val np = nextPlayer ?: return
        if (!nextPrepared) return
        try {
            np.setVolume(effVol * gainB, effVol * gainB)
            val curSpeed = (startSpeed + (targetSpeed - startSpeed) * t).coerceIn(0.5f, 2.0f)
            if (abs(curSpeed - lastDeckBSpeed) >= 0.012f) {
                lastDeckBSpeed = curSpeed
                np.playbackParams = PlaybackParams().apply {
                    this.speed = curSpeed
                    this.pitch = if (preservePitch) 1.0f else curSpeed
                }
            }
        } catch (_: Exception) {
        }
    }
    fun commitAutoMixDeck(
        targetSpeed: Float,
        preservePitch: Boolean,
        looping: Boolean,
        eqPreset: EqPreset,
        customEqBands: List<Float>
    ): Long {
        val promoted = nextPlayer ?: return 0L
        if (!nextPrepared) {
            cancelAutoMix()
            return 0L
        }
        val oldDeck = mediaPlayer
        val promotedDur = nextDurationMs
        nextPlayer = null
        nextPrepared = false
        nextPath = null
        nextDurationMs = 0L
        // Detach old deck cleanly without firing completion
        releaseVisualizer()
        releaseEqualizer()
        try {
            oldDeck?.setOnCompletionListener(null)
            oldDeck?.stop()
            oldDeck?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = promoted
        isPrepared = true
        currentEq = eqPreset
        currentCustomBands = customEqBands
        currentSessionId = try { promoted.audioSessionId } catch (_: Exception) { 0 }
        try {
            promoted.isLooping = looping
            promoted.setOnCompletionListener {
                if (!it.isLooping) onCompletion()
            }
            promoted.setOnErrorListener { _, _, _ ->
                isPrepared = false
                true
            }
            applyEffectiveVolume()
            applyPlaybackParams(targetSpeed, preservePitch, shouldBePlaying = true)
            if (!promoted.isPlaying) promoted.start()
            attachEqualizer(currentSessionId, currentEq, currentCustomBands)
            attachVisualizer(currentSessionId)
            setVisualizerEnabled(true)
        } catch (_: Exception) {
        }
        return promotedDur
    }
    fun cancelAutoMix() {
        nextPrepared = false
        nextPath = null
        nextDurationMs = 0L
        try {
            nextPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            nextPlayer?.release()
        } catch (_: Exception) {
        }
        nextPlayer = null
        applyEffectiveVolume()
    }
    fun play() {
        val mp = mediaPlayer ?: return
        if (isPrepared && !mp.isPlaying) {
            try {
                mp.start()
                if (visualizer == null && currentSessionId != 0) {
                    attachVisualizer(currentSessionId)
                }
                setVisualizerEnabled(true)
            } catch (_: Exception) {
            }
        }
    }
    fun pause() {
        cancelAutoMix()
        val mp = mediaPlayer ?: return
        if (isPrepared && mp.isPlaying) {
            try {
                mp.pause()
                setVisualizerEnabled(false)
                onVisualizerBands(FloatArray(VISUALIZER_BAR_COUNT))
            } catch (_: Exception) {
            }
        }
    }
    fun retryVisualizer() {
        if (isPrepared && currentSessionId != 0 && visualizer == null) {
            attachVisualizer(currentSessionId)
            val playing = try { mediaPlayer?.isPlaying == true } catch (_: Exception) { false }
            setVisualizerEnabled(playing)
        }
    }
    fun seekTo(ms: Long) {
        cancelAutoMix()
        val mp = mediaPlayer ?: return
        if (isPrepared) {
            try {
                val maxDur = mp.duration.toLong().coerceAtLeast(0L)
                mp.seekTo(ms.coerceIn(0L, maxDur).toInt())
            } catch (_: Exception) {
            }
        }
    }
    fun applyVolume(volume: Float) {
        baseVolume = volume.coerceIn(0f, 1f)
        applyEffectiveVolume()
    }
    fun setDuckFactor(factor: Float) {
        duckFactor = factor.coerceIn(0.05f, 1.0f)
        applyEffectiveVolume()
    }
    private fun applyEffectiveVolume() {
        val mp = mediaPlayer ?: return
        val v = (baseVolume * duckFactor).coerceIn(0f, 1f)
        try {
            mp.setVolume(v, v)
        } catch (_: Exception) {
        }
    }
    fun setLooping(looping: Boolean) {
        try {
            mediaPlayer?.isLooping = looping
        } catch (_: Exception) {
        }
    }
    fun applyPlaybackParams(speed: Float, preservePitch: Boolean, shouldBePlaying: Boolean? = null) {
        val mp = mediaPlayer ?: return
        if (!isPrepared) return
        try {
            val wasPlaying = shouldBePlaying ?: mp.isPlaying
            val clampedSpeed = speed.coerceIn(0.5f, 2.0f)
            val params = PlaybackParams().apply {
                this.speed = clampedSpeed
                this.pitch = if (preservePitch) 1.0f else clampedSpeed
            }
            mp.playbackParams = params
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        } catch (_: Exception) {
        }
    }
    fun applyEqPreset(preset: EqPreset, customBands: List<Float> = currentCustomBands) {
        currentEq = preset
        currentCustomBands = customBands
        val eq = equalizer ?: return
        try {
            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val bands = eq.numberOfBands.toInt()
            for (b in 0 until bands) {
                val targetDb = if (preset == EqPreset.CUSTOM && customBands.isNotEmpty()) {
                    val pos = if (bands <= 1) 0f else (b.toFloat() / (bands - 1).toFloat()) * (customBands.size - 1)
                    val lo = pos.toInt().coerceIn(0, customBands.lastIndex)
                    val hi = (lo + 1).coerceIn(0, customBands.lastIndex)
                    val frac = pos - lo
                    customBands[lo] * (1f - frac) + customBands[hi] * frac
                } else {
                    val centerHz = eq.getCenterFreq(b.toShort()) / 1000
                    when {
                        centerHz < 300 -> preset.lowDb
                        centerHz <= 2500 -> preset.midDb
                        else -> preset.highDb
                    }
                }
                val targetMb = (targetDb * 100f).roundToInt().coerceIn(minMb, maxMb).toShort()
                eq.setBandLevel(b.toShort(), targetMb)
            }
        } catch (_: Exception) {
        }
    }
    fun applyCustomEqBands(bandsDb: List<Float>) {
        applyEqPreset(EqPreset.CUSTOM, bandsDb)
    }
    fun currentPositionMs(): Long {
        val mp = mediaPlayer ?: return 0L
        return if (isPrepared) {
            try {
                mp.currentPosition.toLong().coerceAtLeast(0L)
            } catch (_: Exception) {
                0L
            }
        } else 0L
    }
    fun durationMs(): Long {
        val mp = mediaPlayer ?: return 0L
        return if (isPrepared) {
            try {
                mp.duration.toLong().coerceAtLeast(0L)
            } catch (_: Exception) {
                0L
            }
        } else 0L
    }
    fun hasLoadedSource(): Boolean = mediaPlayer != null && isPrepared
    private fun attachVisualizer(audioSessionId: Int) {
        releaseVisualizer()
        if (audioSessionId == 0) return
        try {
            val viz = Visualizer(audioSessionId)
            val range = Visualizer.getCaptureSizeRange()
            val targetSize = 1024.coerceIn(range[0], range[1])
            viz.captureSize = targetSize
            val rate = Visualizer.getMaxCaptureRate().coerceAtMost(20_000)
            viz.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) = Unit
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {
                        if (fft == null || fft.size < 8) return
                        onVisualizerBands(computeVocalFftBands(fft, samplingRate, VISUALIZER_BAR_COUNT))
                    }
                },
                rate,
                false,
                true
            )
            visualizer = viz
        } catch (_: Throwable) {
            visualizer = null
        }
    }
    private fun setVisualizerEnabled(enabled: Boolean) {
        try {
            visualizer?.enabled = enabled
        } catch (_: Exception) {
        }
    }
    // VOCAL-ONLY FFT BANDS (250 Hz – 3400 Hz) WITH DYNAMIC PEAK NORMALIZATION (AGC)
    // Moves expressively with the singer's voice even at low phone volume!
    private fun computeVocalFftBands(fft: ByteArray, samplingRateMilliHz: Int, barCount: Int): FloatArray {
        val out = FloatArray(barCount)
        val numBins = (fft.size / 2).coerceAtLeast(4)
        val maxBin = (numBins - 1).coerceAtLeast(2)
        val sampleRateHz = (samplingRateMilliHz / 1000.0).coerceIn(8_000.0, 96_000.0)
        val binHz = (sampleRateHz / fft.size.toDouble()).coerceAtLeast(1.0)
        val minVocalHz = 250.0
        val maxVocalHz = 3400.0
        val ratio = maxVocalHz / minVocalHz
        val rawMags = FloatArray(barCount)
        var framePeak = 0f
        for (i in 0 until barCount) {
            val t0 = i.toDouble() / barCount.toDouble()
            val t1 = (i + 1).toDouble() / barCount.toDouble()
            val f0 = minVocalHz * ratio.pow(t0)
            val f1 = minVocalHz * ratio.pow(t1)
            val startBin = (f0 / binHz).toInt().coerceIn(1, maxBin - 1)
            val endBin = (f1 / binHz).toInt().coerceIn(startBin, maxBin - 1)
            var peak = 0f
            for (bin in startBin..endBin) {
                val re = fft[bin * 2].toFloat()
                val im = fft[bin * 2 + 1].toFloat()
                val mag = hypot(re, im)
                if (mag > peak) peak = mag
            }
            // Vocal formant presence curve (gentle lift in 550Hz..2600Hz core singing range)
            val midWeight = 0.80f + 0.45f * sin(t0.toFloat() * PI.toFloat())
            val weighted = peak * midWeight
            rawMags[i] = weighted
            if (weighted > framePeak) framePeak = weighted
        }
        // Dynamic Automatic Gain Control (fast attack, smooth decay) so low volume still animates boldly
        agcRunningPeak = max(framePeak, agcRunningPeak * 0.962f).coerceAtLeast(6.0f)
        if (framePeak < 1.4f) return out
        for (i in 0 until barCount) {
            val norm = (rawMags[i] / agcRunningPeak).coerceIn(0f, 1f)
            // Log/power lift so vocal nuances are clearly visible
            out[i] = norm.pow(0.72f).coerceIn(0f, 1f)
        }
        return out
    }
    private fun releaseVisualizer() {
        try {
            visualizer?.enabled = false
            visualizer?.release()
        } catch (_: Exception) {
        }
        visualizer = null
    }
    private fun attachEqualizer(audioSessionId: Int, preset: EqPreset, customBands: List<Float>) {
        releaseEqualizer()
        try {
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = true
            equalizer = eq
            applyEqPreset(preset, customBands)
        } catch (_: Exception) {
            equalizer = null
        }
    }
    private fun releaseEqualizer() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
    }
    fun releasePlayer() {
        cancelAutoMix()
        isPrepared = false
        currentSessionId = 0
        releaseVisualizer()
        onVisualizerBands(FloatArray(VISUALIZER_BAR_COUNT))
        releaseEqualizer()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
