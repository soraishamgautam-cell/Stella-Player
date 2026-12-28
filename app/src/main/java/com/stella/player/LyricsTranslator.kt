package com.stella.player
import android.content.Context
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
data class TranslationResult(
    val lines: List<LyricLine>,
    val translatedCount: Int,
    val hadNetworkFailure: Boolean
)
object LyricsTranslator {
    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

    private val HINGLISH_MARKERS = setOf(
        "tu", "tum", "tera", "teri", "tere", "tujhe", "tujhko", "tujhse", "tujhmein",
        "main", "mein", "mera", "meri", "mere", "mujhe", "mujhko", "mujhse",
        "hum", "humne", "humara", "hamara", "humko", "apna", "apni", "apne",
        "kyu", "kyun", "kya", "kaise", "kaisa", "kaisi", "kahan", "kab", "kaun", "koi",
        "nahi", "nahin", "mat", "bhi", "phir", "fir", "abhi", "yahan", "wahan", "yeh", "woh",
        "hai", "hain", "tha", "thi", "the", "hoga", "hogi", "honge", "hona", "hoke", "hua", "hui",
        "dil", "ishq", "pyar", "pyaar", "mohabbat", "jaan", "zindagi", "duniya", "khwab", "khwahish",
        "raat", "din", "baarish", "barish", "aankhein", "aankhon", "nazrein", "nazre", "saath", "paas",
        "door", "yaad", "dard", "gam", "gham", "khushi", "chale", "chala", "jaana", "jaane", "aana",
        "lekar", "dekar", "khabar", "safar", "raah", "raahe", "manzil", "sanam", "sajna", "sajana",
        "yaara", "yaar", "dost", "waqt", "pal", "lamha", "lamhe", "chaha", "chahat", "junoon",
        "deewana", "deewani", "bechain", "tadap", "sitam", "wafa", "bewafa", "khuda", "rab",
        "naal", "tenu", "mainu", "menu", "sada", "saddi", "kudi", "munda", "ve", "ni", "soniye", "heer"
    )

    private val WORD_REGEX = Regex("""[a-zA-Z]+""")

    fun clearCache(context: Context, trackId: String, targetLang: String = "en") {
        try {
            val cacheDir = File(context.filesDir, "translations")
            File(cacheDir, "${trackId}_$targetLang.json").delete()
            File(cacheDir, "${trackId}_${targetLang}_v2.json").delete()
        } catch (_: Exception) {
        }
    }

    private fun detectSourceLang(texts: List<String>): String {
        val sample = texts.take(24).joinToString(" ")
        if (sample.isBlank()) return "auto"
        var nonLatinCount = 0
        var latinCount = 0
        for (ch in sample) {
            val c = ch.code
            when {
                c in 0x0041..0x005A || c in 0x0061..0x007A -> latinCount++
                c > 0x024F && !ch.isWhitespace() -> nonLatinCount++
            }
        }
        if (latinCount < 16 || nonLatinCount > latinCount / 4) return "auto"
        val words = WORD_REGEX.findAll(sample.lowercase()).map { it.value }.toList()
        if (words.size < 4) return "auto"
        var hits = 0
        for (w in words) {
            if (w in HINGLISH_MARKERS) hits++
        }
        val ratio = hits.toFloat() / words.size.toFloat()
        return if (hits >= 3 && ratio >= 0.14f) "hi" else "auto"
    }

    fun translateLines(
        context: Context,
        trackId: String,
        lines: List<LyricLine>,
        targetLang: String = "en",
        forceRefresh: Boolean = false
    ): TranslationResult {
        val cacheDir = File(context.filesDir, "translations").apply { mkdirs() }
        val cacheFile = File(cacheDir, "${trackId}_${targetLang}_v2.json")
        if (forceRefresh) {
            clearCache(context, trackId, targetLang)
        }
        if (!forceRefresh && cacheFile.exists()) {
            try {
                val arr = JSONArray(cacheFile.readText())
                if (arr.length() == lines.size) {
                    var nonEmpty = 0
                    val restored = lines.mapIndexed { idx, line ->
                        val cached = arr.optString(idx, "").takeIf { it.isNotBlank() }
                        if (cached != null) nonEmpty++
                        if (line.translatedText.isNullOrBlank() && cached != null) {
                            line.copy(translatedText = cached)
                        } else line
                    }
                    if (nonEmpty > 0) {
                        return TranslationResult(restored, nonEmpty, hadNetworkFailure = false)
                    }
                }
            } catch (_: Exception) {
            }
        }
        val toTranslateIndices = mutableListOf<Int>()
        lines.forEachIndexed { idx, line ->
            if (!line.isInstrumentalGap &&
                line.translatedText.isNullOrBlank() &&
                line.text.isNotBlank() &&
                line.text != "♪" &&
                line.text != "•••"
            ) {
                toTranslateIndices.add(idx)
            }
        }
        if (toTranslateIndices.isEmpty()) {
            val alreadyCount = lines.count { !it.translatedText.isNullOrBlank() }
            return TranslationResult(lines, alreadyCount, hadNetworkFailure = false)
        }
        val allCandidateTexts = toTranslateIndices.map { lines[it].text.replace("\n", " ").trim() }
        val sourceLang = detectSourceLang(allCandidateTexts)

        val translatedMap = mutableMapOf<Int, String>()
        var anyFailure = false
        val chunkSize = 10
        var offset = 0
        while (offset < toTranslateIndices.size) {
            val batchIndices = toTranslateIndices.subList(
                offset,
                (offset + chunkSize).coerceAtMost(toTranslateIndices.size)
            )
            val batchTexts = batchIndices.map { lines[it].text.replace("\n", " ").trim() }
            val batchResult = translateBatchPost(batchTexts, sourceLang, targetLang)
            if (batchResult != null && batchResult.size == batchIndices.size) {
                batchIndices.forEachIndexed { i, lineIdx ->
                    val tr = batchResult[i].trim()
                    if (tr.isNotEmpty() && !tr.equals(lines[lineIdx].text.trim(), ignoreCase = true)) {
                        translatedMap[lineIdx] = tr
                    }
                }
            } else {
                for (i in batchIndices.indices) {
                    val lineIdx = batchIndices[i]
                    val single = translateSingleLine(batchTexts[i], sourceLang, targetLang)
                    if (single != null) {
                        val tr = single.trim()
                        if (tr.isNotEmpty() && !tr.equals(lines[lineIdx].text.trim(), ignoreCase = true)) {
                            translatedMap[lineIdx] = tr
                        }
                    } else {
                        anyFailure = true
                    }
                }
            }
            offset += chunkSize
        }
        val updated = lines.mapIndexed { idx, line ->
            val tr = translatedMap[idx]
            if (tr != null) line.copy(translatedText = tr) else line
        }
        if (translatedMap.isNotEmpty()) {
            try {
                val arr = JSONArray()
                updated.forEach { arr.put(it.translatedText.orEmpty()) }
                cacheFile.writeText(arr.toString())
            } catch (_: Exception) {
            }
        }
        return TranslationResult(
            lines = updated,
            translatedCount = translatedMap.size,
            hadNetworkFailure = anyFailure && translatedMap.isEmpty()
        )
    }
    private fun translateBatchPost(texts: List<String>, sourceLang: String, targetLang: String): List<String>? {
        val joined = texts.joinToString("\n")
        val bodyStr = "q=" + URLEncoder.encode(joined, "UTF-8")
        val urlStr = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$targetLang&dt=t"
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 7000
                readTimeout = 9000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            conn.outputStream.use { it.write(bodyStr.toByteArray(Charsets.UTF_8)) }
            if (conn.responseCode !in 200..299) return null
            val resp = conn.inputStream.bufferedReader().use { it.readText() }
            val fullText = parseGtxResponse(resp) ?: return null
            val split = fullText.split("\n").map { it.trim() }
            if (split.size == texts.size) split else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
    private fun translateSingleLine(text: String, sourceLang: String, targetLang: String): String? {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val primaryUrl = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=$sourceLang&tl=$targetLang&dt=t&q=$encoded"
        httpGetText(primaryUrl)?.let { resp ->
            parseGtxResponse(resp)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        val fallbackUrl = "https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=$sourceLang&tl=$targetLang&q=$encoded"
        httpGetText(fallbackUrl)?.let { resp ->
            parseClients5Response(resp)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return null
    }
    private fun parseGtxResponse(body: String): String? {
        return try {
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return null
            val full = StringBuilder()
            for (i in 0 until sentences.length()) {
                val seg = sentences.optJSONArray(i)?.optString(0, "") ?: ""
                full.append(seg)
            }
            full.toString().trim()
        } catch (_: Exception) {
            null
        }
    }
    private fun parseClients5Response(body: String): String? {
        return try {
            val root = JSONArray(body)
            val first = root.opt(0)
            when (first) {
                is String -> first.trim()
                is JSONArray -> first.optString(0, "").trim()
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
    private fun httpGetText(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 7000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Exception) {
            }
        }
    }
}
