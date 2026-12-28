package com.stella.player
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.InflaterInputStream
import kotlin.math.abs
data class FetchedLyrics(
    val content: String,
    val provider: String,
    val isWordSynced: Boolean,
    val credits: String = ""
)
object OnlineLyricsFetcher {
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private val BLYRICS_URLS = listOf(
        "https://api.betterlyrics.org/getLyrics",
        "https://lyrics-api.boidu.dev/getLyrics"
    )
    private val LYRICS_PLUS_HOSTS = listOf(
        "https://lyricsplus.atomix.one",
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.prjktla.my.id",
        "https://lyricsplus.prjktla.workers.dev"
    )
    private const val AMLL_BASE = "https://api.amll.dev/v1/lyrics"
    private val UNISON_URLS = listOf(
        "https://unison.betterlyrics.org/getLyrics",
        "https://unison.boidu.dev/getLyrics"
    )
    private val QQ_GATEWAY_URLS = listOf(
        "https://api.betterlyrics.org/qq/getLyrics",
        "https://lyrics-api.boidu.dev/qq/getLyrics"
    )
    private val KUGOU_GATEWAY_URLS = listOf(
        "https://api.betterlyrics.org/kugou/getLyrics",
        "https://lyrics-api.boidu.dev/kugou/getLyrics"
    )
    private const val SIMPMUSIC_BASE = "https://api-lyrics.simpmusic.org/v1/"
    private const val KUGOU_SONG_SEARCH =
        "https://mobiles.kugou.com/api/v3/search/song?version=10000&plat=0&correct=1&pagesize=8"
    private const val KUGOU_LYRIC_SEARCH = "https://lyrics.kugou.com/search?ver=1&man=yes&client=mobi&hash="
    private const val KUGOU_LYRIC_DOWNLOAD = "https://lyrics.kugou.com/download?ver=1&client=pc&fmt=krc&charset=utf8"
    @Volatile
    private var cachedMxmToken: String? = null
    @Volatile
    private var cachedMxmTokenTs: Long = 0L
    private val KRC_KEY = byteArrayOf(
        64, 71, 97, 119, 94, 50, 116, 71, 81, 54, 49, 45, 206.toByte(), 210.toByte(), 110, 105
    )
    private val KRC_LINE_REGEX = Regex("""^\[(\d+),(\d+)\](.*)""")
    private val KRC_WORD_REGEX = Regex("""<(\d+),(\d+),(\d+)>([^<]*)""")
    private val YRC_LINE_REGEX = Regex("""^\[(\d+),(\d+)\](.*)""")
    private val YRC_WORD_REGEX = Regex("""\((\d+),(\d+),\d+\)([^(]*)""")
    fun fetch(
        track: Track,
        specificProvider: LyricsProviderId = LyricsProviderId.AUTO,
        disabledProviders: Set<String> = DEFAULT_DISABLED_LYRICS_PROVIDERS
    ): FetchedLyrics? {
        val rawTitle = track.title.trim()
        val artistFull = track.artist.trim().takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val primaryArtist = splitArtists(artistFull).firstOrNull().orEmpty()
            .takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val album = track.album.trim().takeUnless { it.equals("Unknown Album", ignoreCase = true) }.orEmpty()
        val durationSec = (track.durationMs / 1000L).takeIf { it > 0L }
        if (rawTitle.isBlank()) return null
        val cleanTitle = cleanTrackTitle(rawTitle).ifBlank { rawTitle }
        val queryArtist = primaryArtist.ifBlank { artistFull }
        if (specificProvider != LyricsProviderId.AUTO) {
            if (specificProvider.requiresAuth) return null
            return runProvider(specificProvider, rawTitle, cleanTitle, queryArtist, album, durationSec)
        }
        val richProviders = listOf(
            LyricsProviderId.APPLE_MUSIC,
            LyricsProviderId.BLYRICS,
            LyricsProviderId.LYRICSPLUS,
            LyricsProviderId.AMLL,
            LyricsProviderId.SPICY_LYRICS,
            LyricsProviderId.LRCRED,
            LyricsProviderId.UNISON,
            LyricsProviderId.QQ,
            LyricsProviderId.NETEASE,
            LyricsProviderId.KUGOU,
            LyricsProviderId.LYRICIFY,
            LyricsProviderId.SIMPMUSIC
        ).filter { !it.requiresAuth && it.key !in disabledProviders }
        val standardProviders = listOf(
            LyricsProviderId.PETITLYRICS,
            LyricsProviderId.MUSIXMATCH,
            LyricsProviderId.SODA,
            LyricsProviderId.KUWO,
            LyricsProviderId.LUNABEAT,
            LyricsProviderId.YOUTUBE_MUSIC,
            LyricsProviderId.LRCLIB,
            LyricsProviderId.YOUTUBE_CAPTIONS,
            LyricsProviderId.GENIUS
        ).filter { !it.requiresAuth && it.key !in disabledProviders }
        // Phase 1: Query ALL enabled Rich providers truly in parallel (no 5-thread bottleneck!)
        // and score every returned lyrics payload by scanning its actual parsed structure:
        // Word-by-Word (+1000) + Background Vocals (+400) + Split Artist/Duet Alignment (+400)
        var bestCandidate: FetchedLyrics? = null
        var bestScore = -1
        fun evaluateBatch(providers: List<LyricsProviderId>, timeoutMs: Long) {
            if (providers.isEmpty()) return
            val pool = Executors.newFixedThreadPool(providers.size.coerceIn(1, 14))
            try {
                val tasks = providers.mapIndexed { rankIdx, pid ->
                    Callable {
                        val fetched = runCatching {
                            runProvider(pid, rawTitle, cleanTitle, queryArtist, album, durationSec)
                        }.getOrNull()
                        if (fetched != null) {
                            val score = scoreLyricsRichness(fetched, rankIdx)
                            Triple(score, rankIdx, fetched)
                        } else null
                    }
                }
                val futures = pool.invokeAll(tasks, timeoutMs, TimeUnit.MILLISECONDS)
                for (f in futures) {
                    if (f.isDone && !f.isCancelled) {
                        val res = runCatching { f.get() }.getOrNull() ?: continue
                        if (res.first > bestScore) {
                            bestScore = res.first
                            bestCandidate = res.third
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                pool.shutdownNow()
            }
        }
        evaluateBatch(richProviders, timeoutMs = 8_500L)
        // Only skip standard fallback if we already have word-synced lyrics (score >= 1000)
        if (bestCandidate != null && bestScore >= 1000) {
            return bestCandidate
        }
        evaluateBatch(standardProviders, timeoutMs = 6_000L)
        return bestCandidate
    }
    private fun scoreLyricsRichness(fetched: FetchedLyrics, rankIndex: Int): Int {
        val raw = fetched.content.trim()
        if (raw.length < 15) return -1
        val parsed = parseLrc(raw)
        if (parsed.isEmpty()) return -1
        val vocalLines = parsed.filter { !it.isInstrumentalGap }
        if (vocalLines.isEmpty()) return -1
        val wordSyncedLines = vocalLines.count { it.words.size >= 2 }
        val hasWordSync = wordSyncedLines >= 2 || (fetched.isWordSynced && vocalLines.any { it.words.isNotEmpty() })
        val hasLineSync = vocalLines.any { it.timeMs != null }
        // True background vocals separation (TTML x-bg or parsed timed background rows)
        val bgLines = vocalLines.count { it.isBackground }
        val hasBgVocals = raw.contains("x-bg", ignoreCase = true) || bgLines > 0
        // True split artist/duet alignment (multiple agents or duet-aligned lines)
        val distinctAgents = vocalLines.mapNotNull { it.agentId?.trim()?.lowercase()?.takeIf { a -> a.isNotEmpty() } }.distinct().size
        val duetLines = vocalLines.count { it.isDuet }
        val hasSplitAlignment = duetLines > 0 || distinctAgents >= 2
        val hasBuiltInSub = raw.contains("x-translation", ignoreCase = true) || raw.contains("x-roman", ignoreCase = true)
        var score = 10
        if (hasLineSync) score += 100
        if (hasWordSync) score += 1000
        if (hasBgVocals) score += 400 + (bgLines.coerceAtMost(10) * 4)
        if (hasSplitAlignment) score += 400 + (duetLines.coerceAtMost(10) * 4)
        if (hasBuiltInSub) score += 25
        if (fetched.credits.isNotBlank()) score += 10
        if (vocalLines.size >= 6) score += 10
        // Tiny tie-breaker ONLY when two sources have identical feature richness
        score += (20 - rankIndex).coerceAtLeast(0) / 10
        return score
    }
    private fun runProvider(
        id: LyricsProviderId,
        rawTitle: String,
        cleanTitle: String,
        artist: String,
        album: String,
        durationSec: Long?
    ): FetchedLyrics? {
        return when (id) {
            LyricsProviderId.APPLE_MUSIC -> fetchFromLyricsPlus(cleanTitle, artist, album, durationSec, sourceFilter = "apple", labelOverride = "Apple Music")
            LyricsProviderId.BLYRICS -> fetchFromGateway(BLYRICS_URLS, "bLyrics", cleanTitle, artist, album, durationSec)
            LyricsProviderId.LYRICSPLUS -> fetchFromLyricsPlus(rawTitle, artist, album, durationSec)
                ?: if (cleanTitle != rawTitle) fetchFromLyricsPlus(cleanTitle, artist, album, durationSec) else null
            LyricsProviderId.YOUTUBE_MUSIC -> fetchFromYouTubeMusic(cleanTitle, artist)
            LyricsProviderId.AMLL -> fetchFromAmll(cleanTitle, artist, album)
            LyricsProviderId.QQ -> fetchFromGateway(QQ_GATEWAY_URLS, "QQ Music", cleanTitle, artist, album, durationSec)
            LyricsProviderId.NETEASE -> fetchFromNetEase(cleanTitle, artist, durationSec)
            LyricsProviderId.KUGOU -> fetchFromGateway(KUGOU_GATEWAY_URLS, "KuGou", cleanTitle, artist, album, durationSec)
                ?: fetchFromKuGouDirect(cleanTitle, artist, durationSec)
            LyricsProviderId.PETITLYRICS -> fetchFromPetitLyrics(cleanTitle, artist)
            LyricsProviderId.LRCLIB -> fetchFromLrcLib(rawTitle, artist, album, durationSec)
                ?: if (cleanTitle != rawTitle) fetchFromLrcLib(cleanTitle, artist, album, durationSec) else null
            LyricsProviderId.MUSIXMATCH -> fetchFromMusixmatch(cleanTitle, artist, durationSec)
                ?: fetchFromLyricsPlus(cleanTitle, artist, album, durationSec, sourceFilter = "musixmatch", labelOverride = "Musixmatch")
            LyricsProviderId.SODA -> fetchFromLyricsPlus(cleanTitle, artist, album, durationSec, sourceFilter = "soda", labelOverride = "Soda (Luna)")
            LyricsProviderId.YOUTUBE_CAPTIONS -> fetchFromYouTubeCaptions(cleanTitle, artist)
            LyricsProviderId.KUWO -> fetchFromKuwo(cleanTitle, artist, durationSec)
            LyricsProviderId.SPICY_LYRICS -> fetchFromSpicyLyrics(cleanTitle, artist, album, durationSec)
            LyricsProviderId.LRCRED -> fetchFromLrcRed(cleanTitle, artist, durationSec)
            LyricsProviderId.UNISON -> fetchFromGateway(UNISON_URLS, "Unison", cleanTitle, artist, album, durationSec)
            LyricsProviderId.SIMPMUSIC -> fetchFromSimpMusic(cleanTitle, artist)
            LyricsProviderId.LUNABEAT -> fetchFromLunaBeat(cleanTitle, artist, album, durationSec)
            LyricsProviderId.LYRICIFY -> fetchFromLyricsPlus(cleanTitle, artist, album, durationSec, sourceFilter = "lyricify", labelOverride = "Lyricify")
            LyricsProviderId.GENIUS -> fetchFromGenius(cleanTitle, artist)
            LyricsProviderId.SPOTIFY,
            LyricsProviderId.DEEZER,
            LyricsProviderId.QUICKLRC,
            LyricsProviderId.AUTO -> null
        }
    }
    private fun cleanTrackTitle(title: String): String {
        return title
            .replace(Regex("""\((Official\s*(Music\s*)?Video|Official\s*Audio|Lyrics?|Lyric\s*Video|HD|HQ)\)""",
 RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[(Official\s*(Music\s*)?Video|Official\s*Audio|Lyrics?|HD|HQ)\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
    private fun looksLikeHtmlBlock(body: String): Boolean {
        val h = body.trimStart().take(64).lowercase()
        return h.startsWith("<!doctype") || h.startsWith("<html") || h.contains("cf-turnstile") || h.contains("just a moment")
    }
    // ---------------------------------------------------------
    // 1. BETTER LYRICS / UNISON / QQ / KUGOU GATEWAYS
    // ---------------------------------------------------------
    private fun fetchFromGateway(
        baseUrls: List<String>,
        providerLabel: String,
        title: String,
        artist: String,
        album: String,
        durationSec: Long?
    ): FetchedLyrics? {
        if (artist.isBlank()) return null
        val params = buildString {
            append("?s=").append(enc(title))
            append("&a=").append(enc(artist))
            if (durationSec != null) append("&d=").append(durationSec)
            if (album.isNotBlank()) append("&al=").append(enc(album))
        }
        for (baseUrl in baseUrls) {
            val body = httpGet(baseUrl + params, timeoutMs = 4500) ?: continue
            if (looksLikeHtmlBlock(body)) continue
            try {
                val obj = JSONObject(body)
                val ttml = obj.optString("ttml", "").trim()
                if (ttml.isNotBlank() && ttml != "null" && ttml.contains("<p")) {
                    val hasSyl = ttml.contains("<span") && ttml.contains("begin=")
                    return FetchedLyrics(content = ttml, provider = providerLabel, isWordSynced = hasSyl)
                }
                val elrc = obj.optString("elrc", "").trim().ifBlank { obj.optString("richSyncLyrics", "").trim() }
                if (elrc.isNotBlank() && elrc != "null") {
                    return FetchedLyrics(content = elrc, provider = providerLabel, isWordSynced = elrc.contains("<"))
                }
                val lrc = obj.optString("lrc", "").trim().ifBlank { obj.optString("lyrics", "").trim() }
                if (lrc.isNotBlank() && lrc != "null") {
                    return FetchedLyrics(content = lrc, provider = providerLabel, isWordSynced = lrc.contains("<"))
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
    // ---------------------------------------------------------
    // 2. LYRICSPLUS (+ APPLE MUSIC / SODA / LYRICIFY / MXM SOURCE FILTERS)
    // ---------------------------------------------------------
    private fun fetchFromLyricsPlus(
        title: String,
        artist: String,
        album: String,
        durationSec: Long?,
        sourceFilter: String? = null,
        labelOverride: String? = null
    ): FetchedLyrics? {
        if (artist.isBlank()) return null
        val params = buildString {
            append("title=").append(enc(title))
            append("&artist=").append(enc(artist))
            if (album.isNotBlank()) append("&album=").append(enc(album))
            if (durationSec != null) append("&duration=").append(durationSec)
            if (!sourceFilter.isNullOrBlank()) append("&source=").append(enc(sourceFilter))
        }
        val label = labelOverride ?: "LyricsPlus"
        for (host in LYRICS_PLUS_HOSTS) {
            val body = httpGet("$host/v1/ttml/get?$params", timeoutMs = 3200) ?: continue
            if (looksLikeHtmlBlock(body)) continue
            try {
                val root = JSONObject(body)
                val credits = extractCreditsFromLyricsPlus(root)
                val ttml = root.optString("ttml", "").trim()
                if (ttml.isNotBlank() && ttml != "null" && ttml.contains("<p")) {
                    val hasSyllables = ttml.contains("<span") && ttml.contains("begin=")
                    return FetchedLyrics(content = ttml, provider = label, isWordSynced = hasSyllables, credits = credits)
                }
                val converted = convertLyricsPlusJsonToTtml(root)
                if (converted != null) {
                    return FetchedLyrics(content = converted, provider = label, isWordSynced = converted.contains("<span"), credits = credits)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
    private fun extractCreditsFromLyricsPlus(root: JSONObject): String {
        val meta = root.optJSONObject("metadata") ?: return ""
        val writers = meta.optJSONArray("songWriters") ?: return ""
        val names = mutableListOf<String>()
        for (i in 0 until writers.length()) {
            val w = writers.optString(i, "").trim()
            if (w.isNotEmpty()) names.add(w)
        }
        return if (names.isNotEmpty()) "Written by: ${names.joinToString(", ")}" else ""
    }
    // ---------------------------------------------------------
    // 3. AMLL (Apple Music-like Lyrics DB)
    // ---------------------------------------------------------
    private fun fetchFromAmll(title: String, artist: String, album: String): FetchedLyrics? {
        if (artist.isBlank()) return null
        val searchUrl = buildString {
            append("$AMLL_BASE/search?musicName=").append(enc(title))
            append("&artistName=").append(enc(artist))
            if (album.isNotBlank()) append("&albumName=").append(enc(album))
        }
        val searchBody = httpGet(searchUrl, timeoutMs = 4500) ?: return null
        if (looksLikeHtmlBlock(searchBody)) return null
        return try {
            val items = JSONObject(searchBody).optJSONObject("data")?.optJSONArray("items") ?: return null
            if (items.length() == 0) return null
            val id = items.optJSONObject(0)?.optLong("id", -1L) ?: -1L
            if (id < 0L) return null
            val getBody = httpGet("$AMLL_BASE/get?id=$id&format=ttml", timeoutMs = 5000) ?: return null
            val ttml = JSONObject(getBody).optJSONObject("data")?.optString("lyrics", "")?.trim().orEmpty()
            if (ttml.isNotBlank() && ttml.contains("<p")) {
                FetchedLyrics(content = ttml, provider = "AMLL", isWordSynced = ttml.contains("<span") && ttml.contains("begin="))
            } else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 4. LRC.RED (ISRC -> /s/{isrc}.ttml)
    // ---------------------------------------------------------
    private fun fetchFromLrcRed(title: String, artist: String, durationSec: Long?): FetchedLyrics? {
        if (artist.isBlank()) return null
        val isrc = lookupIsrcViaDeezer(title, artist, durationSec) ?: return null
        val body = httpGet("https://lrc.red/s/${enc(isrc)}.ttml", timeoutMs = 4500, accept = "*/*") ?: return null
        if (looksLikeHtmlBlock(body)) return null
        val trimmed = body.trim()
        return if (trimmed.contains("<p", ignoreCase = true)) {
            FetchedLyrics(content = trimmed, provider = "lrc.red", isWordSynced = trimmed.contains("<span") && trimmed.contains("begin="))
        } else null
    }
    private fun lookupIsrcViaDeezer(title: String, artist: String, durationSec: Long?): String? {
        val q = "$artist $title"
        val searchBody = httpGet("https://api.deezer.com/search?q=${enc(q)}&limit=5", timeoutMs = 4500) ?: return null
        return try {
            val data = JSONObject(searchBody).optJSONArray("data") ?: return null
            if (data.length() == 0) return null
            var bestId = -1L
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val dur = item.optLong("duration", 0L)
                if (durationSec != null && dur > 0L && abs(dur - durationSec) <= 4L) {
                    bestId = item.optLong("id", -1L)
                    break
                }
                if (bestId < 0L) bestId = item.optLong("id", -1L)
            }
            if (bestId < 0L) return null
            val trackBody = httpGet("https://api.deezer.com/track/$bestId", timeoutMs = 4500) ?: return null
            JSONObject(trackBody).optString("isrc", "").trim().takeIf { it.length >= 10 }
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 5. SPICY LYRICS & LUNABEAT
    // ---------------------------------------------------------
    private fun fetchFromSpicyLyrics(title: String, artist: String, album: String, durationSec: Long?): FetchedLyrics? {
        val params = buildString {
            append("?title=").append(enc(title))
            append("&artist=").append(enc(artist))
            if (album.isNotBlank()) append("&album=").append(enc(album))
            if (durationSec != null) append("&duration=").append(durationSec)
        }
        val body = httpGet("https://api.spicylyrics.org/query$params", timeoutMs = 4500)
        if (!body.isNullOrBlank() && !looksLikeHtmlBlock(body)) {
            try {
                val root = JSONObject(body)
                val ttml = root.optString("ttml", "").trim()
                if (ttml.isNotBlank() && ttml.contains("<p")) {
                    return FetchedLyrics(content = ttml, provider = "Spicy Lyrics", isWordSynced = ttml.contains("<span"))
                }
                val lrc = root.optString("lrc", "").trim().ifBlank { root.optString("lyrics", "").trim() }
                if (lrc.isNotBlank() && lrc != "null") {
                    return FetchedLyrics(content = lrc, provider = "Spicy Lyrics", isWordSynced = lrc.contains("<"))
                }
            } catch (_: Exception) {
            }
        }
        return fetchFromLyricsPlus(title, artist, album, durationSec, sourceFilter = "spicy", labelOverride = "Spicy Lyrics")
    }
    private fun fetchFromLunaBeat(title: String, artist: String, album: String, durationSec: Long?): FetchedLyrics? {
        val params = buildString {
            append("?title=").append(enc(title))
            append("&artist=").append(enc(artist))
            if (album.isNotBlank()) append("&album=").append(enc(album))
            if (durationSec != null) append("&duration=").append(durationSec)
        }
        val body = httpGet("https://api.lunabeat.app/v1/lyrics$params", timeoutMs = 4500) ?: return null
        if (looksLikeHtmlBlock(body)) return null
        return try {
            val root = JSONObject(body)
            val ttml = root.optString("ttml", "").trim()
            if (ttml.isNotBlank() && ttml.contains("<p")) {
                return FetchedLyrics(content = ttml, provider = "LunaBeat", isWordSynced = ttml.contains("<span"))
            }
            val synced = root.optString("syncedLyrics", "").trim().ifBlank { root.optString("lrc", "").trim() }
            if (synced.isNotBlank() && synced != "null") {
                FetchedLyrics(content = synced, provider = "LunaBeat", isWordSynced = synced.contains("<"))
            } else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 6. KUWO (m.kuwo.cn keyless synced LRC)
    // ---------------------------------------------------------
    private fun fetchFromKuwo(title: String, artist: String, durationSec: Long?): FetchedLyrics? {
        return try {
            val q = if (artist.isNotBlank()) "$title $artist" else title
            val searchUrl = "https://search.kuwo.cn/r.s?all=${enc(q)}&ft=music&itemset=web_2013&client=kt&pn=0&rn=6&rformat=json&encoding=utf8"
            val raw = httpGet(searchUrl, timeoutMs = 5000) ?: return null
            if (looksLikeHtmlBlock(raw)) return null
            val fixed = raw.replace("'", "\"")
            val absList = JSONObject(fixed).optJSONArray("abslist") ?: return null
            if (absList.length() == 0) return null
            var bestId: String? = null
            for (i in 0 until absList.length()) {
                val item = absList.optJSONObject(i) ?: continue
                val rid = item.optString("MUSICRID", "").removePrefix("MUSIC_").trim()
                if (rid.isBlank()) continue
                val dur = item.optLong("DURATION", 0L)
                if (durationSec != null && dur > 0L && abs(dur - durationSec) <= 5L) {
                    bestId = rid
                    break
                }
                if (bestId == null) bestId = rid
            }
            if (bestId.isNullOrBlank()) return null
            val lrcBody = httpGet("https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=${enc(bestId)}", timeoutMs = 5000) ?: return null
            val lrclist = JSONObject(lrcBody).optJSONObject("data")?.optJSONArray("lrclist") ?: return null
            if (lrclist.length() == 0) return null
            val sb = StringBuilder()
            for (i in 0 until lrclist.length()) {
                val row = lrclist.optJSONObject(i) ?: continue
                val sec = row.optString("time", "0").toDoubleOrNull() ?: continue
                val txt = row.optString("lineLyric", "").trim()
                if (txt.isEmpty()) continue
                val totalMs = (sec * 1000.0).toLong().coerceAtLeast(0L)
                val mm = totalMs / 60_000L
                val ss = (totalMs % 60_000L) / 1000L
                val cs = (totalMs % 1000L) / 10L
                sb.append("[%02d:%02d.%02d]%s\n".format(mm, ss, cs, txt))
            }
            val lrc = sb.toString().trim()
            if (lrc.isNotBlank()) FetchedLyrics(content = lrc, provider = "Kuwo", isWordSynced = false) else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 7. PETITLYRICS (Japanese lyrics public endpoint)
    // ---------------------------------------------------------
    private fun fetchFromPetitLyrics(title: String, artist: String): FetchedLyrics? {
        return try {
            val form = buildString {
                append("key_title=").append(enc(title))
                if (artist.isNotBlank()) append("&key_artist=").append(enc(artist))
                append("&lyricsType=3&terminalType=10&clientAppId=on354007")
            }
            val xml = httpPostForm(
                urlStr = "https://p1.petitlyrics.com/api/GetPetitLyricsData.php",
                body = form,
                timeoutMs = 5000
            ) ?: return null
            if (looksLikeHtmlBlock(xml)) return null
            val b64 = Regex("""<lyricsData>([^<]+)</lyricsData>""").find(xml)?.groupValues?.get(1)?.trim().orEmpty()
            if (b64.isBlank()) return null
            val decoded = String(Base64.decode(b64, Base64.DEFAULT), StandardCharsets.UTF_8).trim()
            if (decoded.length > 15) {
                FetchedLyrics(content = decoded, provider = "PetitLyrics", isWordSynced = false)
            } else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 8. MUSIXMATCH (Anonymous token -> synced subtitle)
    // ---------------------------------------------------------
    private fun fetchFromMusixmatch(title: String, artist: String, durationSec: Long?): FetchedLyrics? {
        if (artist.isBlank()) return null
        val token = getMusixmatchToken() ?: return null
        val params = buildString {
            append("q_track=").append(enc(title))
            append("&q_artist=").append(enc(artist))
            if (durationSec != null) append("&f_subtitle_length=").append(durationSec).append("&f_subtitle_length_max_deviation=5")
            append("&subtitle_format=lrc&usertoken=").append(enc(token))
            append("&app_id=web-desktop-app-v1.0&format=json")
        }
        val body = httpGet("https://apic-desktop.musixmatch.com/ws/1.1/macro.subtitles.get?$params", timeoutMs = 5500) ?: return null
        if (looksLikeHtmlBlock(body)) return null
        return try {
            val calls = JSONObject(body).optJSONObject("message")?.optJSONObject("body")?.optJSONObject("macro_calls") ?: return null
            val subBody = calls.optJSONObject("track.subtitles.get")?.optJSONObject("message")?.optJSONObject("body")
            val subArr = subBody?.optJSONArray("subtitle_list")
            val synced = subArr?.optJSONObject(0)?.optJSONObject("subtitle")?.optString("subtitle_body", "")?.trim().orEmpty()
            if (synced.isNotBlank() && synced.contains("[")) {
                return FetchedLyrics(content = synced, provider = "Musixmatch", isWordSynced = false)
            }
            val lyrBody = calls.optJSONObject("track.lyrics.get")?.optJSONObject("message")?.optJSONObject("body")
            val plain = lyrBody?.optJSONObject("lyrics")?.optString("lyrics_body", "")?.trim().orEmpty()
                .substringBefore("******* This Lyrics is NOT for Commercial use *******").trim()
            if (plain.length > 20) {
                FetchedLyrics(content = plain, provider = "Musixmatch", isWordSynced = false)
            } else null
        } catch (_: Exception) {
            null
        }
    }
    private fun getMusixmatchToken(): String? {
        val now = System.currentTimeMillis()
        val existing = cachedMxmToken
        if (!existing.isNullOrBlank() && now - cachedMxmTokenTs < 25 * 60 * 1000L) return existing
        val body = httpGet(
            "https://apic-desktop.musixmatch.com/ws/1.1/token.get?app_id=web-desktop-app-v1.0&format=json",
            timeoutMs = 4500
        ) ?: return null
        return try {
            val tok = JSONObject(body).optJSONObject("message")?.optJSONObject("body")?.optString("user_token", "")?.trim()
            if (!tok.isNullOrBlank() && tok != "UpgradeOnlyUpgradeOnlyUpgradeOnlyUpgradeOnly") {
                cachedMxmToken = tok
                cachedMxmTokenTs = now
                tok
            } else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 9. YOUTUBE MUSIC & YOUTUBE CAPTIONS (Keyless Innertube)
    // ---------------------------------------------------------
    private fun findYouTubeVideoId(title: String, artist: String): String? {
        val q = if (artist.isNotBlank()) "$title $artist" else title
        val payload = JSONObject().apply {
            put("context", JSONObject().apply {
                put("client", JSONObject().apply {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20240710.01.00")
                    put("hl", "en")
                    put("gl", "US")
                })
            })
            put("query", q)
            put("params", "EgWKAQIIAWoMEAMQBBAJEAoQBRAV")
        }.toString()
        val resp = httpPostJson("https://music.youtube.com/youtubei/v1/search?prettyPrint=false", payload, timeoutMs = 5500) ?: return null
        return Regex("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"").find(resp)?.groupValues?.get(1)
    }
    private fun fetchFromYouTubeMusic(title: String, artist: String): FetchedLyrics? {
        return try {
            val videoId = findYouTubeVideoId(title, artist) ?: return null
            val nextPayload = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20240710.01.00")
                        put("hl", "en")
                    })
                })
                put("videoId", videoId)
            }.toString()
            val nextResp = httpPostJson("https://music.youtube.com/youtubei/v1/next?prettyPrint=false", nextPayload, timeoutMs = 5500) ?: return null
            val browseId = Regex("\"browseId\"\\s*:\\s*\"(MPLYt[^\"]+)\"").find(nextResp)?.groupValues?.get(1) ?: return null
            val browsePayload = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", "1.20240710.01.00")
                        put("hl", "en")
                    })
                })
                put("browseId", browseId)
            }.toString()
            val browseResp = httpPostJson("https://music.youtube.com/youtubei/v1/browse?prettyPrint=false", browsePayload, timeoutMs = 5500) ?: return null
            if (browseResp.contains("\"timedLyricsData\"")) {
                val root = JSONObject(browseResp)
                val synced = extractYtmTimedLyrics(root)
                if (!synced.isNullOrBlank()) {
                    return FetchedLyrics(content = synced, provider = "YouTube Music", isWordSynced = false)
                }
            }
            val runs = Regex("\"description\"\\s*:\\s*\\{\\s*\"runs\"\\s*:\\s*\\[\\s*\\{\\s*\"text\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)+)\"").find(browseResp)
            val plain = runs?.groupValues?.get(1)
                ?.replace("\\n", "\n")
                ?.replace("\\\"", "\"")
                ?.trim()
                .orEmpty()
            if (plain.length > 20) FetchedLyrics(content = plain, provider = "YouTube Music", isWordSynced = false) else null
        } catch (_: Exception) {
            null
        }
    }
    private fun extractYtmTimedLyrics(obj: Any?): String? {
        val sb = StringBuilder()
        fun walk(node: Any?) {
            when (node) {
                is JSONObject -> {
                    val arr = node.optJSONArray("timedLyricsData")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optJSONObject(i) ?: continue
                            val text = item.optString("lyricLine", "").trim()
                            val startMs = item.optJSONObject("cueRange")?.optString("startTimeMilliseconds", "")?.toLongOrNull() ?: continue
                            if (text.isNotEmpty()) {
                                val mm = startMs / 60_000L
                                val ss = (startMs % 60_000L) / 1000L
                                val cs = (startMs % 1000L) / 10L
                                sb.append("[%02d:%02d.%02d]%s\n".format(mm, ss, cs, text))
                            }
                        }
                        return
                    }
                    val keys = node.keys()
                    while (keys.hasNext()) walk(node.opt(keys.next()))
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) walk(node.opt(i))
                }
            }
        }
        walk(obj)
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }
    private fun fetchFromYouTubeCaptions(title: String, artist: String): FetchedLyrics? {
        return try {
            val videoId = findYouTubeVideoId(title, artist) ?: return null
            val payload = JSONObject().apply {
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "ANDROID")
                        put("clientVersion", "19.29.37")
                        put("hl", "en")
                    })
                })
                put("videoId", videoId)
            }.toString()
            val playerResp = httpPostJson("https://www.youtube.com/youtubei/v1/player?prettyPrint=false", payload, timeoutMs = 5500) ?: return null
            val capTracks = JSONObject(playerResp)
                .optJSONObject("captions")
                ?.optJSONObject("playerCaptionsTracklistRenderer")
                ?.optJSONArray("captionTracks") ?: return null
            if (capTracks.length() == 0) return null
            val baseUrl = capTracks.optJSONObject(0)?.optString("baseUrl", "").orEmpty()
            if (baseUrl.isBlank()) return null
            val xml = httpGet("$baseUrl&fmt=srv3", timeoutMs = 5000, accept = "*/*") ?: return null
            val matches = Regex("""<p\s+t="(\d+)"[^>]*>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(xml).toList()
            if (matches.isEmpty()) return null
            val sb = StringBuilder()
            for (m in matches) {
                val ms = m.groupValues[1].toLongOrNull() ?: continue
                val txt = m.groupValues[2]
                    .replace(Regex("""<[^>]+>"""), "")
                    .replace("&amp;", "&")
                    .replace("&#39;", "'")
                    .replace("&quot;", "\"")
                    .replace("\n", " ")
                    .trim()
                if (txt.isNotEmpty()) {
                    val mm = ms / 60_000L
                    val ss = (ms % 60_000L) / 1000L
                    val cs = (ms % 1000L) / 10L
                    sb.append("[%02d:%02d.%02d]%s\n".format(mm, ss, cs, txt))
                }
            }
            val lrc = sb.toString().trim()
            if (lrc.length > 20) FetchedLyrics(content = lrc, provider = "YouTube Captions", isWordSynced = false) else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // 10. NETEASE (YRC word-synced + LRC)
    // ---------------------------------------------------------
    private fun fetchFromNetEase(title: String, artist: String, durationSec: Long?): FetchedLyrics? {
        return try {
            val q = if (artist.isNotBlank()) "$title $artist" else title
            val searchBody = httpGet("https://music.163.com/api/search/get?s=${enc(q)}&type=1&limit=6", timeoutMs = 5000) ?: return null
            val songs = JSONObject(searchBody).optJSONObject("result")?.optJSONArray("songs") ?: return null
            if (songs.length() == 0) return null
            var bestId = -1L
            var bestScore = Int.MIN_VALUE
            val normTitle = title.lowercase()
            val normArtist = artist.lowercase()
            for (i in 0 until songs.length()) {
                val s = songs.optJSONObject(i) ?: continue
                val id = s.optLong("id", -1L)
                if (id < 0L) continue
                val sName = s.optString("name", "").lowercase()
                val durSec = s.optLong("duration", 0L) / 1000L
                val artistsArr = s.optJSONArray("artists")
                val aJoined = buildString {
                    if (artistsArr != null) {
                        for (a in 0 until artistsArr.length()) {
                            append(artistsArr.optJSONObject(a)?.optString("name", "").orEmpty()).append(' ')
                        }
                    }
                }.lowercase()
                var score = 0
                if (sName == normTitle) score += 50 else if (sName.contains(normTitle) || normTitle.contains(sName)) score += 25
                if (normArtist.isNotBlank() && aJoined.contains(normArtist)) score += 30
                if (durationSec != null && durSec > 0L) {
                    val diff = abs(durSec - durationSec)
                    if (diff <= 3L) score += 20 else if (diff <= 8L) score += 10 else if (diff > 25L) score -= 20
                }
                if (score > bestScore) {
                    bestScore = score
                    bestId = id
                }
            }
            if (bestId < 0L || bestScore < 20) return null
            val lyricBody = httpGet(
                "https://music.163.com/api/song/lyric?id=$bestId&lv=-1&yv=-1&tv=-1&rv=-1",
                timeoutMs = 5500
            ) ?: return null
            val root = JSONObject(lyricBody)
            val yrc = root.optJSONObject("yrc")?.optString("lyric", "")?.trim().orEmpty()
            val tlyric = root.optJSONObject("tlyric")?.optString("lyric", "")?.trim().orEmpty()
            if (yrc.isNotBlank() && yrc.contains("(")) {
                val ttml = convertYrcToTtml(yrc, tlyric)
                if (ttml != null) {
                    return FetchedLyrics(content = ttml, provider = "NetEase", isWordSynced = true)
                }
            }
            val lrc = root.optJSONObject("lrc")?.optString("lyric", "")?.trim().orEmpty()
            if (lrc.isNotBlank()) {
                FetchedLyrics(content = lrc, provider = "NetEase", isWordSynced = false)
            } else null
        } catch (_: Exception) {
            null
        }
    }
    private fun convertYrcToTtml(yrc: String, tlyric: String): String? {
        val transMap = mutableMapOf<Long, String>()
        if (tlyric.isNotBlank()) {
            val lrcRe = Regex("""^\[(\d{1,2}):(\d{2}(?:\.\d{1,3})?)\](.*)""")
            for (l in tlyric.split(Regex("""\r?\n"""))) {
                val m = lrcRe.find(l.trim()) ?: continue
                val tMs = (m.groupValues[1].toLong() * 60_000L) + (m.groupValues[2].toDouble() * 1000.0).toLong()
                val txt = m.groupValues[3].trim()
                if (txt.isNotEmpty()) transMap[tMs] = txt
            }
        }
        val sb = StringBuilder()
        sb.append("<tt xmlns=\"http://www.w3.org/ns/ttml\" xmlns:ttm=\"http://www.w3.org/ns/ttml#metadata\"><body><div>\n")
        var count = 0
        for (rawLine in yrc.split(Regex("""\r?\n"""))) {
            val line = rawLine.trim()
            if (line.startsWith("{")) continue
            val m = YRC_LINE_REGEX.find(line) ?: continue
            val lineStart = m.groupValues[1].toLongOrNull() ?: continue
            val lineDur = m.groupValues[2].toLongOrNull() ?: 0L
            val lineEnd = (lineStart + lineDur).coerceAtLeast(lineStart + 200L)
            val content = m.groupValues[3]
            val words = YRC_WORD_REGEX.findAll(content).toList()
            if (words.isEmpty()) continue
            sb.append("  <p begin=\"").append(fmtMs(lineStart)).append("\" end=\"").append(fmtMs(lineEnd)).append("\">")
            for (w in words) {
                val ws = w.groupValues[1].toLongOrNull() ?: lineStart
                val wd = w.groupValues[2].toLongOrNull() ?: 120L
                val wt = xmlEsc(w.groupValues[3])
                if (wt.isNotEmpty()) {
                    sb.append("<span begin=\"").append(fmtMs(ws)).append("\" end=\"").append(fmtMs(ws + wd)).append("\">")
                        .append(wt).append("</span>")
                }
            }
            val trans = transMap.entries.firstOrNull { abs(it.key - lineStart) <= 350L }?.value
            if (!trans.isNullOrBlank()) {
                sb.append("<span ttm:role=\"x-translation\">").append(xmlEsc(trans)).append("</span>")
            }
            sb.append("</p>\n")
            count++
        }
        if (count == 0) return null
        sb.append("</div></body></tt>")
        return sb.toString()
    }
    // ---------------------------------------------------------
    // 11. KUGOU DIRECT (KRC decrypt)
    // ---------------------------------------------------------
    private fun fetchFromKuGouDirect(title: String, artist: String, durationSec: Long?): FetchedLyrics? {
        return try {
            val keyword = "$artist $title"
            val songBody = httpGet("$KUGOU_SONG_SEARCH&keyword=${enc(keyword)}", timeoutMs = 5000) ?: return null
            val info = JSONObject(songBody).optJSONObject("data")?.optJSONArray("info") ?: return null
            if (info.length() == 0) return null
            var bestHash: String? = null
            var bestScore = Int.MIN_VALUE
            val normTitle = title.lowercase()
            val normArtist = artist.lowercase()
            for (i in 0 until info.length()) {
                val item = info.optJSONObject(i) ?: continue
                val hash = item.optString("hash", "")
                if (hash.isBlank()) continue
                val sName = item.optString("songname", "").lowercase()
                val sArtist = item.optString("singername", "").lowercase()
                val sDur = item.optLong("duration", 0L)
                var score = 0
                if (sName == normTitle) score += 50 else if (sName.contains(normTitle) || normTitle.contains(sName)) score += 25
                if (sArtist.contains(normArtist) || normArtist.contains(sArtist)) score += 30
                if (durationSec != null && sDur > 0L) {
                    val diff = abs(sDur - durationSec)
                    if (diff <= 3L) score += 20 else if (diff <= 8L) score += 10 else if (diff > 25L) score -= 25
                }
                if (score > bestScore) {
                    bestScore = score
                    bestHash = hash
                }
            }
            if (bestHash.isNullOrBlank() || bestScore < 20) return null
            val searchBody = httpGet("$KUGOU_LYRIC_SEARCH${enc(bestHash)}", timeoutMs = 5000) ?: return null
            val candidates = JSONObject(searchBody).optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val cand = candidates.optJSONObject(0) ?: return null
            val id = cand.optString("id", "")
            val accessKey = cand.optString("accesskey", "")
            if (id.isBlank() || accessKey.isBlank()) return null
            val dlBody = httpGet("$KUGOU_LYRIC_DOWNLOAD&id=${enc(id)}&accesskey=${enc(accessKey)}", timeoutMs = 5500) ?: return null
            val b64 = JSONObject(dlBody).optString("content", "")
            if (b64.isBlank()) return null
            val raw = Base64.decode(b64, Base64.DEFAULT)
            if (raw.size > 4 && raw[0] == 'k'.code.toByte() && raw[1] == 'r'.code.toByte() && raw[2] == 'c'.code.toByte() && raw[3] == '1'.code.toByte()) {
                val krc = decryptKrc(raw)
                val ttml = convertKrcToTtml(krc) ?: return null
                FetchedLyrics(content = ttml, provider = "KuGou", isWordSynced = true)
            } else {
                val lrc = String(raw, StandardCharsets.UTF_8).trim()
                if (lrc.isNotBlank()) FetchedLyrics(content = lrc, provider = "KuGou", isWordSynced = lrc.contains("<")) else null
            }
        } catch (_: Exception) {
            null
        }
    }
    private fun decryptKrc(raw: ByteArray): String {
        val body = raw.copyOfRange(4, raw.size)
        val decoded = ByteArray(body.size)
        for (i in body.indices) {
            decoded[i] = (body[i].toInt() xor KRC_KEY[i % KRC_KEY.size].toInt()).toByte()
        }
        val out = ByteArrayOutputStream()
        InflaterInputStream(ByteArrayInputStream(decoded)).use { input ->
            val buf = ByteArray(4096)
            var r = input.read(buf)
            while (r != -1) {
                out.write(buf, 0, r)
                r = input.read(buf)
            }
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }
    private fun convertKrcToTtml(krc: String): String? {
        val sb = StringBuilder()
        sb.append("<tt xmlns=\"http://www.w3.org/ns/ttml\"><body><div>\n")
        var count = 0
        for (rawLine in krc.split(Regex("""\r?\n"""))) {
            val line = rawLine.trim()
            val m = KRC_LINE_REGEX.find(line) ?: continue
            val lineStart = m.groupValues[1].toLongOrNull() ?: continue
            val lineDur = m.groupValues[2].toLongOrNull() ?: 0L
            val lineEnd = (lineStart + lineDur).coerceAtLeast(lineStart + 200L)
            val content = m.groupValues[3]
            val words = KRC_WORD_REGEX.findAll(content).toList()
            if (words.isEmpty()) continue
            sb.append("  <p begin=\"").append(fmtMs(lineStart)).append("\" end=\"").append(fmtMs(lineEnd)).append("\">")
            for (w in words) {
                val wOff = w.groupValues[1].toLongOrNull() ?: 0L
                val wDur = w.groupValues[2].toLongOrNull() ?: 120L
                val wText = xmlEsc(w.groupValues[4])
                if (wText.isNotEmpty()) {
                    val ws = lineStart + wOff
                    val we = (ws + wDur).coerceAtLeast(ws + 40L)
                    sb.append("<span begin=\"").append(fmtMs(ws)).append("\" end=\"").append(fmtMs(we)).append("\">")
                        .append(wText).append("</span>")
                }
            }
            sb.append("</p>\n")
            count++
        }
        if (count == 0) return null
        sb.append("</div></body></tt>")
        return sb.toString()
    }
    // ---------------------------------------------------------
    // 12. SIMPMUSIC, LRCLIB, GENIUS
    // ---------------------------------------------------------
    private fun fetchFromSimpMusic(title: String, artist: String): FetchedLyrics? {
        if (artist.isBlank()) return null
        return try {
            val q = "$title $artist"
            val searchBody = httpGet("${SIMPMUSIC_BASE}search?q=${enc(q)}&limit=5", timeoutMs = 5000, userAgent = "SimpMusicLyrics/1.0") ?: return null
            val searchRoot = JSONObject(searchBody)
            if (!searchRoot.optBoolean("success", false)) return null
            val hits = searchRoot.optJSONArray("data") ?: return null
            if (hits.length() == 0) return null
            var fallbackLrc: FetchedLyrics? = null
            for (i in 0 until hits.length().coerceAtMost(3)) {
                val videoId = hits.optJSONObject(i)?.optString("videoId", "")?.trim().orEmpty()
                if (videoId.isBlank()) continue
                val entryBody = httpGet("$SIMPMUSIC_BASE${enc(videoId)}", timeoutMs = 5000, userAgent = "SimpMusicLyrics/1.0") ?: continue
                val entryRoot = JSONObject(entryBody)
                if (!entryRoot.optBoolean("success", false)) continue
                val arr = entryRoot.optJSONArray("data") ?: continue
                for (j in 0 until arr.length()) {
                    val item = arr.optJSONObject(j) ?: continue
                    val rich = item.optString("richSyncLyrics", "").trim()
                    if (rich.isNotBlank() && rich != "null" && rich.contains("<")) {
                        return FetchedLyrics(content = rich, provider = "SimpMusic", isWordSynced = true)
                    }
                    if (fallbackLrc == null) {
                        val synced = item.optString("syncedLyrics", "").trim()
                        if (synced.isNotBlank() && synced != "null") {
                            fallbackLrc = FetchedLyrics(content = synced, provider = "SimpMusic", isWordSynced = synced.contains("<"))
                        }
                    }
                }
            }
            fallbackLrc
        } catch (_: Exception) {
            null
        }
    }
    private fun convertLyricsPlusJsonToTtml(root: JSONObject): String? {
        val arr = root.optJSONArray("lyrics") ?: return null
        if (arr.length() == 0) return null
        val sb = StringBuilder()
        sb.append("<tt xmlns=\"http://www.w3.org/ns/ttml\" xmlns:ttm=\"http://www.w3.org/ns/ttml#metadata\"><body><div>\n")
        var lineCount = 0
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val lineTime = item.optLong("time", -1L)
            val lineDur = item.optLong("duration", 0L)
            val lineEnd = if (lineTime >= 0L && lineDur > 0L) lineTime + lineDur else -1L
            val syllabus = item.optJSONArray("syllabus")
            if (syllabus != null && syllabus.length() > 0) {
                val mainSyls = mutableListOf<JSONObject>()
                val bgSyls = mutableListOf<JSONObject>()
                for (s in 0 until syllabus.length()) {
                    val syl = syllabus.optJSONObject(s) ?: continue
                    if (syl.optBoolean("isBackground", false)) bgSyls.add(syl) else mainSyls.add(syl)
                }
                if (mainSyls.isEmpty() && bgSyls.isEmpty()) continue
                val singerAttr = item.optJSONObject("element")?.optString("singer", "")?.trim().orEmpty()
                val agentXml = if (singerAttr.isNotEmpty()) " ttm:agent=\"${xmlEsc(singerAttr)}\"" else ""
                val transAttr = item.optString("translation", "").trim().takeUnless { it == "null" }.orEmpty()
                val pStart = mainSyls.firstOrNull()?.optLong("time", lineTime) ?: bgSyls.first().optLong("time",
 lineTime)
                val pEnd = if (lineEnd > pStart) lineEnd else (mainSyls.lastOrNull()?.let { it.optLong("time") + it.optLong("duration") } ?: (pStart + 3000L))
                sb.append("  <p begin=\"").append(fmtMs(pStart)).append("\" end=\"").append(fmtMs(pEnd)).append("\"").append(agentXml).append(">")
                for (syl in mainSyls) {
                    val t = syl.optLong("time", pStart)
                    val d = syl.optLong("duration", 200L)
                    val txt = xmlEsc(syl.optString("text", ""))
                    if (txt.isNotEmpty()) {
                        sb.append("<span begin=\"").append(fmtMs(t)).append("\" end=\"").append(fmtMs(t + d)).append("\">")
                            .append(txt).append("</span>")
                    }
                }
                if (bgSyls.isNotEmpty()) {
                    val bStart = bgSyls.first().optLong("time", pStart)
                    val bLast = bgSyls.last()
                    val bEnd = (bLast.optLong("time", bStart) + bLast.optLong("duration", 400L)).coerceAtLeast(bStart + 200L)
                    sb.append("<span ttm:role=\"x-bg\" begin=\"").append(fmtMs(bStart)).append("\" end=\"").append(fmtMs(bEnd)).append("\">")
                    for (syl in bgSyls) {
                        val t = syl.optLong("time", bStart)
                        val d = syl.optLong("duration", 200L)
                        val txt = xmlEsc(syl.optString("text", ""))
                        if (txt.isNotEmpty()) {
                            sb.append("<span begin=\"").append(fmtMs(t)).append("\" end=\"").append(fmtMs(t + d)).append("\">")
                                .append(txt).append("</span>")
                        }
                    }
                    sb.append("</span>")
                }
                if (transAttr.isNotEmpty()) {
                    sb.append("<span ttm:role=\"x-translation\">").append(xmlEsc(transAttr)).append("</span>")
                }
                sb.append("</p>\n")
                lineCount++
            } else {
                val rawText = item.optString("text", "").trim()
                if (rawText.isNotEmpty() && lineTime >= 0L) {
                    val endVal = if (lineEnd > lineTime) lineEnd else lineTime + 3500L
                    sb.append("  <p begin=\"").append(fmtMs(lineTime)).append("\" end=\"").append(fmtMs(endVal)).append("\">")
                        .append(xmlEsc(rawText)).append("</p>\n")
                    lineCount++
                }
            }
        }
        if (lineCount == 0) return null
        sb.append("</div></body></tt>")
        return sb.toString()
    }
    private fun fetchFromLrcLib(title: String, artist: String, album: String, durationSec: Long?): FetchedLyrics? {
        if (artist.isNotBlank()) {
            val params = buildString {
                append("track_name=").append(enc(title))
                append("&artist_name=").append(enc(artist))
                if (album.isNotBlank()) append("&album_name=").append(enc(album))
                if (durationSec != null) append("&duration=").append(durationSec)
            }
            httpGet("https://lrclib.net/api/get?$params", timeoutMs = 5500)?.let { exact ->
                extractFromLrcLibObject(exact)?.let { return it }
            }
        }
        val query = if (artist.isNotBlank()) "$artist $title" else title
        httpGet("https://lrclib.net/api/search?q=${enc(query)}", timeoutMs = 5500)?.let { searchBody ->
            try {
                val arr = JSONArray(searchBody)
                var plainFallback: String? = null
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val synced = obj.optString("syncedLyrics", "").trim()
                    if (synced.isNotBlank() && synced != "null") {
                        return FetchedLyrics(content = synced, provider = "LRCLIB", isWordSynced = synced.contains("<"))
                    }
                    if (plainFallback == null) {
                        val plain = obj.optString("plainLyrics", "").trim()
                        if (plain.isNotBlank() && plain != "null") plainFallback = plain
                    }
                }
                if (plainFallback != null) {
                    return FetchedLyrics(content = plainFallback, provider = "LRCLIB", isWordSynced = false)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }
    private fun extractFromLrcLibObject(json: String): FetchedLyrics? {
        return try {
            val obj = JSONObject(json)
            val synced = obj.optString("syncedLyrics", "").trim()
            if (synced.isNotBlank() && synced != "null") {
                return FetchedLyrics(content = synced, provider = "LRCLIB", isWordSynced = synced.contains("<"))
            }
            val plain = obj.optString("plainLyrics", "").trim()
            if (plain.isNotBlank() && plain != "null") {
                return FetchedLyrics(content = plain, provider = "LRCLIB", isWordSynced = false)
            }
            null
        } catch (_: Exception) {
            null
        }
    }
    private fun fetchFromGenius(title: String, artist: String): FetchedLyrics? {
        return try {
            val q = if (artist.isNotBlank()) "$title $artist" else title
            val searchBody = httpGet("https://genius.com/api/search/multi?q=${enc(q)}", timeoutMs = 5500) ?: return null
            val sections = JSONObject(searchBody).optJSONObject("response")?.optJSONArray("sections") ?: return null
            var songUrl: String? = null
            for (i in 0 until sections.length()) {
                val sec = sections.optJSONObject(i) ?: continue
                if (sec.optString("type") == "song") {
                    val hits = sec.optJSONArray("hits")
                    if (hits != null && hits.length() > 0) {
                        songUrl = hits.optJSONObject(0)?.optJSONObject("result")?.optString("url", "")
                        break
                    }
                }
            }
            if (songUrl.isNullOrBlank()) return null
            val html = httpGet(songUrl, timeoutMs = 6500, accept = "text/html") ?: return null
            val blocks = Regex("""<div[^>]*data-lyrics-container="true"[^>]*>(.*?)</div>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .findAll(html).map { it.groupValues[1] }.toList()
            if (blocks.isEmpty()) return null
            val text = blocks.joinToString("\n")
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""<[^>]+>"""), "")
                .replace("&amp;", "&")
                .replace("&#x27;", "'")
                .replace("&quot;", "\"")
                .replace("&nbsp;", " ")
                .split(Regex("""\r?\n"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() && !(it.startsWith("[") && it.endsWith("]")) }
                .joinToString("\n")
            if (text.length > 20) FetchedLyrics(content = text, provider = "Genius", isWordSynced = false) else null
        } catch (_: Exception) {
            null
        }
    }
    // ---------------------------------------------------------
    // HTTP HELPERS
    // ---------------------------------------------------------
    private fun httpGet(
        urlStr: String,
        timeoutMs: Int = 5500,
        userAgent: String = USER_AGENT,
        accept: String = "application/json"
    ): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", accept)
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
    private fun httpPostJson(urlStr: String, jsonBody: String, timeoutMs: Int = 5500): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Origin", "https://music.youtube.com")
            }
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
    private fun httpPostForm(urlStr: String, body: String, timeoutMs: Int = 5000): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
    private fun fmtMs(ms: Long): String = "${ms.coerceAtLeast(0L)}ms"
    private fun xmlEsc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
