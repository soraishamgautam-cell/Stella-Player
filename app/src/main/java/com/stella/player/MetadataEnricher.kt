package com.stella.player
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
data class EnrichedTrackMeta(
    val genre: String? = null,
    val releaseYear: Int = 0
)
private data class AppleAlbumMatch(
    val albumUrl: String,
    val collectionName: String,
    val artistName: String
)
object MetadataEnricher {
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private const val NEGATIVE_TTL_MS = 10L * 60L * 1000L // 10 min miss TTL
    private fun md5(input: String): String {
        val d = MessageDigest.getInstance("MD5").digest(input.toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }
    private fun cacheDir(context: Context, sub: String): File =
        File(context.filesDir, sub).apply { mkdirs() }
    // ---------------------------------------------------------
    // 1. APPLE MUSIC ANIMATED ALBUM COVER (HLS .m3u8 for Media3 ExoPlayer)
    //    Fixes Various Artists soundtracks (e.g. Dhurandhar) via iTunes -> exact Apple URL -> m8tec /url!
    // ---------------------------------------------------------
    fun fetchAnimatedCoverUrl(
        context: Context,
        artist: String,
        album: String,
        title: String,
        forceRefresh: Boolean = false
    ): String? {
        val cleanArtist = splitArtists(artist).firstOrNull().orEmpty()
            .takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty().trim()
        val cleanAlbum = album.trim()
            .takeUnless { it.equals("Unknown Album", ignoreCase = true) }.orEmpty()
        val cleanTitle = title
            .replace(Regex("""\((Official.*|Lyrics.*|feat\..*|From\s+".*")\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\[(.*?)\]"""), "")
            .trim()
            .ifBlank { title.trim() }
        if (cleanArtist.isBlank() && cleanAlbum.isBlank() && cleanTitle.isBlank()) return null
        val key = md5("anim_v3_${cleanArtist.lowercase()}_${cleanAlbum.lowercase()}_${cleanTitle.lowercase()}")
        val cFile = File(cacheDir(context, "meta_cache"), "$key.txt")
        if (!forceRefresh && cFile.exists()) {
            val cached = runCatching { cFile.readText().trim() }.getOrNull().orEmpty()
            if (cached.startsWith("http")) return cached
            if (cached.startsWith("MISS:")) {
                val ts = cached.removePrefix("MISS:").toLongOrNull() ?: 0L
                if (System.currentTimeMillis() - ts < NEGATIVE_TTL_MS) return null
            }
        }
        // Step 1: Resolve exact Apple Music album URL(s) via iTunes Search API (song first, then album; US + IN storefronts)
        val appleMatches = resolveAppleMusicAlbums(cleanTitle, cleanArtist, cleanAlbum)
        // Step 2: Query m8tec /api/v1/artwork/url with exact Apple Music album URL(s)
        for (match in appleMatches) {
            val urlApi = "https://artwork.m8tec.top/api/v1/artwork/url?url=${enc(match.albumUrl)}"
            httpGet(urlApi, timeoutMs = 8000)?.let { body ->
                extractM3u8Url(body)?.let { stream ->
                    runCatching { cFile.writeText(stream) }
                    return stream
                }
            }
        }
        // Step 3: Query m8tec /api/v1/artwork/search with iTunes-resolved collectionName + artist, then local tags
        val searchPairs = buildList {
            for (m in appleMatches) {
                if (m.collectionName.isNotBlank()) {
                    add(m.artistName to m.collectionName)
                    if (!m.artistName.equals("Various Artists", ignoreCase = true)) {
                        add("Various Artists" to m.collectionName)
                    }
                }
            }
            if (cleanAlbum.isNotBlank()) add(cleanArtist to cleanAlbum)
            if (cleanTitle.isNotBlank() && !cleanTitle.equals(cleanAlbum, ignoreCase = true)) {
                add(cleanArtist to cleanTitle)
            }
        }.distinctBy { "${it.first.lowercase()}|${it.second.lowercase()}" }.take(5)
        for ((sArtist, sAlbum) in searchPairs) {
            val m8Url = "https://artwork.m8tec.top/api/v1/artwork/search?artist=${enc(sArtist)}&album=${enc(sAlbum)}"
            httpGet(m8Url, timeoutMs = 7000)?.let { body ->
                extractM3u8Url(body)?.let { stream ->
                    runCatching { cFile.writeText(stream) }
                    return stream
                }
            }
        }
        // Step 4: Direct scrape of Apple Music album page HTML for editorialVideo mvod .m3u8
        for (match in appleMatches.take(2)) {
            scrapeAppleMusicPageForM3u8(match.albumUrl)?.let { stream ->
                runCatching { cFile.writeText(stream) }
                return stream
            }
        }
        // Step 5: Better Lyrics /artwork fallback
        val blUrls = listOf(
            "https://api.betterlyrics.org/artwork?s=${enc(cleanTitle)}&a=${enc(cleanArtist)}",
            "https://lyrics-api.boidu.dev/artwork?s=${enc(cleanTitle)}&a=${enc(cleanArtist)}"
        )
        for (u in blUrls) {
            httpGet(u, timeoutMs = 5500)?.let { body ->
                extractM3u8Url(body)?.let { stream ->
                    runCatching { cFile.writeText(stream) }
                    return stream
                }
            }
        }
        runCatching { cFile.writeText("MISS:${System.currentTimeMillis()}") }
        return null
    }
    private fun resolveAppleMusicAlbums(title: String, artist: String, album: String): List<AppleAlbumMatch> {
        val found = mutableListOf<AppleAlbumMatch>()
        val seenUrls = mutableSetOf<String>()
        fun addFromItunes(urlStr: String, preferAlbum: String, preferTitle: String, preferArtist: String) {
            val body = httpGet(urlStr, timeoutMs = 6000) ?: return
            try {
                val results = JSONObject(body).optJSONArray("results") ?: return
                if (results.length() == 0) return
                val scored = mutableListOf<Pair<Int, AppleAlbumMatch>>()
                val pAlb = preferAlbum.lowercase()
                val pTit = preferTitle.lowercase()
                val pArt = preferArtist.lowercase()
                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val rawColUrl = item.optString("collectionViewUrl", "").trim()
                    if (!rawColUrl.startsWith("http")) continue
                    val cleanUrl = rawColUrl.substringBefore("?").replace("http://", "https://")
                    val colName = item.optString("collectionName", "").trim()
                    val artName = item.optString("artistName", "").trim()
                    val trkName = item.optString("trackName", "").trim()
                    var score = 0
                    if (pAlb.isNotBlank()) {
                        val cLow = colName.lowercase()
                        if (cLow == pAlb) score += 60
                        else if (cLow.contains(pAlb) || pAlb.contains(cLow)) score += 35
                    }
                    if (pTit.isNotBlank() && trkName.isNotBlank()) {
                        val tLow = trkName.lowercase()
                        if (tLow == pTit) score += 50
                        else if (tLow.contains(pTit) || pTit.contains(tLow)) score += 25
                    }
                    if (pArt.isNotBlank() && artName.lowercase().contains(pArt)) score += 25
                    if (colName.contains("soundtrack", ignoreCase = true) || colName.contains("motion picture", ignoreCase = true)) {
                        score += 8
                    }
                    scored.add(score to AppleAlbumMatch(cleanUrl, colName, artName))
                }
                scored.sortedByDescending { it.first }.forEach { (_, match) ->
                    if (seenUrls.add(match.albumUrl)) found.add(match)
                }
            } catch (_: Exception) {
            }
        }
        val songQuery = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
        if (songQuery.isNotBlank()) {
            addFromItunes(
                "https://itunes.apple.com/search?term=${enc(songQuery)}&media=music&entity=song&country=us&limit=6",
                album, title, artist
            )
            addFromItunes(
                "https://itunes.apple.com/search?term=${enc(songQuery)}&media=music&entity=song&country=in&limit=6",
                album, title, artist
            )
        }
        if (album.isNotBlank()) {
            val albQuery = listOf(album, artist).filter { it.isNotBlank() }.joinToString(" ")
            addFromItunes(
                "https://itunes.apple.com/search?term=${enc(albQuery)}&media=music&entity=album&country=us&limit=5",
                album, title, artist
            )
            addFromItunes(
                "https://itunes.apple.com/search?term=${enc(album)}&media=music&entity=album&country=in&limit=5",
                album, title, artist
            )
        }
        return found.take(4)
    }
    private fun scrapeAppleMusicPageForM3u8(pageUrl: String): String? {
        val html = httpGet(pageUrl, timeoutMs = 8000, accept = "text/html,application/xhtml+xml") ?: return null
        val unescaped = html
            .replace("\\u002F", "/")
            .replace("\\u0026", "&")
            .replace("\\/", "/")
        val matches = Regex("""https://mvod\.itunes\.apple\.com/[^\s"'<>\\]+\.m3u8(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE)
            .findAll(unescaped)
            .map { it.value }
            .distinct()
            .toList()
        if (matches.isEmpty()) return null
        return matches.firstOrNull { it.contains("Square", ignoreCase = true) || it.contains("1x1", ignoreCase = true) || it.contains("SQR", ignoreCase = true) }
            ?: matches.firstOrNull { !it.contains("Tall", ignoreCase = true) && !it.contains("3x4", ignoreCase = true) }
            ?: matches.first()
    }
    private fun extractM3u8Url(rawBody: String): String? {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http") && (trimmed.contains(".m3u8") || trimmed.contains(".mp4"))) {
            return trimmed
        }
        return try {
            val found = mutableListOf<Pair<String, String>>()
            fun walk(obj: Any?, keyHint: String) {
                when (obj) {
                    is JSONObject -> {
                        val keys = obj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            walk(obj.opt(k), k.lowercase())
                        }
                    }
                    is JSONArray -> {
                        for (i in 0 until obj.length()) {
                            walk(obj.opt(i), keyHint)
                        }
                    }
                    is String -> {
                        if (obj.startsWith("http") && (obj.contains(".m3u8", ignoreCase = true) || obj.contains(".mp4", ignoreCase = true))) {
                            found.add(keyHint to obj)
                        }
                    }
                }
            }
            if (trimmed.startsWith("{")) walk(JSONObject(trimmed), "")
            else if (trimmed.startsWith("[")) walk(JSONArray(trimmed), "")
            found.firstOrNull { it.first.contains("square") }?.second
                ?: found.firstOrNull { it.first.contains("1x1") || it.first.contains("video") }?.second
                ?: found.firstOrNull { it.first.contains("tall") }?.second
                ?: found.firstOrNull()?.second
        } catch (_: Exception) {
            val unescaped = trimmed.replace("\\/", "/")
            Regex("""https?://[^\s"'<>]+\.(?:m3u8|mp4)(?:\?[^\s"'<>]*)?""", RegexOption.IGNORE_CASE)
                .find(unescaped)?.value
        }
    }
    // ---------------------------------------------------------
    // 2. GENRE & RELEASE YEAR LOOKUP (iTunes Search API, keyless)
    // ---------------------------------------------------------
    fun fetchGenreAndYear(context: Context, track: Track): EnrichedTrackMeta {
        val primaryArtist = splitArtists(track.artist).firstOrNull().orEmpty()
            .takeUnless { it.equals("Unknown Artist", ignoreCase = true) }.orEmpty()
        val key = md5("itunes_${track.title.lowercase()}_${primaryArtist.lowercase()}")
        val cFile = File(cacheDir(context, "meta_cache"), "$key.json")
        if (cFile.exists()) {
            try {
                val o = JSONObject(cFile.readText())
                val g = o.optString("genre", "").takeIf { it.isNotBlank() }
                val y = o.optInt("year", 0)
                return EnrichedTrackMeta(genre = g, releaseYear = y)
            } catch (_: Exception) {
            }
        }
        val query = listOf(track.title, primaryArtist).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return EnrichedTrackMeta()
        val url = "https://itunes.apple.com/search?term=${enc(query)}&media=music&entity=song&limit=5"
        val body = httpGet(url, timeoutMs = 6000) ?: return EnrichedTrackMeta()
        return try {
            val results = JSONObject(body).optJSONArray("results") ?: return EnrichedTrackMeta()
            if (results.length() == 0) {
                runCatching { cFile.writeText("{}") }
                return EnrichedTrackMeta()
            }
            val normTitle = track.title.lowercase()
            var best = results.optJSONObject(0)
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                val tName = item.optString("trackName", "").lowercase()
                val aName = item.optString("artistName", "").lowercase()
                if (tName == normTitle && (primaryArtist.isBlank() || aName.contains(primaryArtist.lowercase()))) {
                    best = item
                    break
                }
            }
            val genre = best?.optString("primaryGenreName", "")?.trim()?.takeIf { it.isNotBlank() }
            val relDate = best?.optString("releaseDate", "").orEmpty()
            val year = Regex("""\b(19|20)\d{2}\b""").find(relDate)?.value?.toIntOrNull() ?: 0
            val out = JSONObject().apply {
                put("genre", genre.orEmpty())
                put("year", year)
            }
            runCatching { cFile.writeText(out.toString()) }
            EnrichedTrackMeta(genre = genre, releaseYear = year)
        } catch (_: Exception) {
            EnrichedTrackMeta()
        }
    }
    // ---------------------------------------------------------
    // 3. ARTIST PROFILE PHOTO (Deezer keyless) + WIKI BIO (Wikipedia REST v1)
    // ---------------------------------------------------------
    fun fetchArtistProfile(context: Context, artistName: String): ArtistProfileData {
        val cleanName = artistName.trim()
        if (cleanName.isBlank() || cleanName.equals("Unknown Artist", ignoreCase = true)) {
            return ArtistProfileData(cleanName)
        }
        val key = md5("artist_${cleanName.lowercase()}")
        val cFile = File(cacheDir(context, "meta_cache"), "$key.json")
        val artFile = File(cacheDir(context, "artist_art"), "$key.jpg")
        if (cFile.exists()) {
            try {
                val o = JSONObject(cFile.readText())
                val bio = o.optString("bio", "").takeIf { it.isNotBlank() }
                val imgPath = artFile.absolutePath.takeIf { artFile.exists() && artFile.length() > 500L }
                if (bio != null || imgPath != null) {
                    return ArtistProfileData(cleanName, imgPath, bio)
                }
            } catch (_: Exception) {
            }
        }
        var localImagePath: String? = artFile.absolutePath.takeIf { artFile.exists() && artFile.length() > 500L 
}
        if (localImagePath == null) {
            val dzUrl = "https://api.deezer.com/search/artist?q=${enc(cleanName)}"
            httpGet(dzUrl, timeoutMs = 6000)?.let { body ->
                try {
                    val data = JSONObject(body).optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        var matchObj = data.optJSONObject(0)
                        for (i in 0 until data.length().coerceAtMost(5)) {
                            val cand = data.optJSONObject(i) ?: continue
                            if (cand.optString("name", "").equals(cleanName, ignoreCase = true)) {
                                matchObj = cand
                                break
                            }
                        }
                        val picUrl = matchObj?.optString("picture_xl", "")?.takeIf { it.startsWith("http") }
                            ?: matchObj?.optString("picture_big", "")?.takeIf { it.startsWith("http") }
                        if (picUrl != null && downloadToFile(picUrl, artFile)) {
                            localImagePath = artFile.absolutePath
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
        val bioCandidates = listOf(
            cleanName,
            "$cleanName (singer)",
            "$cleanName (musician)",
            "$cleanName (band)"
        )
        var bioText: String? = null
        for (candidate in bioCandidates) {
            val extract = fetchWikiSummary(candidate, musicBias = true)
            if (!extract.isNullOrBlank()) {
                bioText = extract
                break
            }
        }
        runCatching {
            val o = JSONObject().apply {
                put("bio", bioText.orEmpty())
            }
            cFile.writeText(o.toString())
        }
        return ArtistProfileData(cleanName, localImagePath, bioText)
    }
    // ---------------------------------------------------------
    // 4. ALBUM WIKI SUMMARY (Wikipedia REST v1)
    // ---------------------------------------------------------
    fun fetchAlbumWiki(context: Context, albumName: String, artistName: String? = null): AlbumWikiData {
        val cleanAlbum = albumName.trim()
        if (cleanAlbum.isBlank() || cleanAlbum.equals("Unknown Album", ignoreCase = true)) {
            return AlbumWikiData(cleanAlbum)
        }
        val key = md5("album_${cleanAlbum.lowercase()}_${artistName.orEmpty().lowercase()}")
        val cFile = File(cacheDir(context, "meta_cache"), "$key.json")
        if (cFile.exists()) {
            try {
                val o = JSONObject(cFile.readText())
                val sum = o.optString("summary", "").takeIf { it.isNotBlank() }
                val yr = o.optInt("year", 0).takeIf { it > 0 }
                return AlbumWikiData(cleanAlbum, sum, yr)
            } catch (_: Exception) {
            }
        }
        val candidates = buildList {
            add("$cleanAlbum (album)")
            if (!artistName.isNullOrBlank()) add("$cleanAlbum (${splitArtists(artistName).first()} album)")
            add(cleanAlbum)
            add("$cleanAlbum (EP)")
        }
        var summary: String? = null
        for (c in candidates) {
            val ext = fetchWikiSummary(c, musicBias = true)
            if (!ext.isNullOrBlank()) {
                summary = ext
                break
            }
        }
        val year = summary?.let { Regex("""\b(19|20)\d{2}\b""").find(it)?.value?.toIntOrNull() }
        runCatching {
            val o = JSONObject().apply {
                put("summary", summary.orEmpty())
                put("year", year ?: 0)
            }
            cFile.writeText(o.toString())
        }
        return AlbumWikiData(cleanAlbum, summary, year)
    }
    private fun fetchWikiSummary(pageTitle: String, musicBias: Boolean): String? {
        val slug = enc(pageTitle.replace(" ", "_"))
        val url = "https://en.wikipedia.org/api/rest_v1/page/summary/$slug"
        val body = httpGet(url, timeoutMs = 5500) ?: return null
        return try {
            val o = JSONObject(body)
            val type = o.optString("type", "")
            if (type == "disambiguation") return null
            val extract = o.optString("extract", "").trim()
            if (extract.length < 30) return null
            if (musicBias) {
                val lower = extract.lowercase()
                val looksMusical = listOf("singer", "musician", "band", "rapper", "artist", "vocalist", "album",
 "song", "record", "music", "composer", "producer", "ep", "single", "utaite", "duo", "group", "dj").any { lower.contains(it) }
                if (!looksMusical) return null
            }
            val sentences = extract.split(Regex("""(?<=[.!?])\s+"""))
            val short = sentences.take(2).joinToString(" ")
            if (short.length > 260) short.take(257).trimEnd() + "..." else short
        } catch (_: Exception) {
            null
        }
    }
    private fun httpGet(urlStr: String, timeoutMs: Int = 6000, accept: String = "application/json"): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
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
    private fun downloadToFile(urlStr: String, dest: File): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 8000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                if (bytes.size > 500) {
                    dest.writeBytes(bytes)
                    true
                } else false
            } else false
        } catch (_: Exception) {
            false
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
