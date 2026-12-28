package com.stella.player
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
object ArtworkCache {
    private val thumbCache = LruCache<String, ImageBitmap>(160)
    private val fullCache = LruCache<String, ImageBitmap>(12)
    private val blurCache = LruCache<String, ImageBitmap>(8)
    fun getCachedThumb(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        return thumbCache.get(path)
    }
    fun loadThumbBlocking(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        thumbCache.get(path)?.let { return it }
        val bmp = decodeSampledBitmap(path, 144) ?: return null
        val img = bmp.asImageBitmap()
        thumbCache.put(path, img)
        return img
    }
    fun getFullBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return decodeSampledBitmap(path, 720)
    }
    fun getNotificationBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return decodeSampledBitmap(path, 384)
    }
    fun getFullImage(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        fullCache.get(path)?.let { return it }
        val bmp = decodeSampledBitmap(path, 720) ?: return null
        val img = bmp.asImageBitmap()
        fullCache.put(path, img)
        return img
    }
    fun getBlurredImage(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        blurCache.get(path)?.let { return it }
        val raw = decodeSampledBitmap(path, 220) ?: return null
        val blurred = fastBlur(raw, 14)
        if (blurred != raw) raw.recycle()
        val img = blurred.asImageBitmap()
        blurCache.put(path, img)
        return img
    }
    fun evict(path: String?) {
        if (path == null) return
        thumbCache.remove(path)
        fullCache.remove(path)
        blurCache.remove(path)
    }
    fun clear() {
        thumbCache.evictAll()
        fullCache.evictAll()
        blurCache.evictAll()
    }
    private fun decodeSampledBitmap(path: String, reqSize: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            var inSample = 1
            val maxDim = max(opts.outWidth, opts.outHeight)
            while (maxDim / inSample > reqSize * 2) {
                inSample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            BitmapFactory.decodeFile(path, decodeOpts)
        } catch (_: Exception) {
            null
        }
    }
    // Smoother cross-version software box blur (128x128 3-pass -> Gaussian approximation)
    private fun fastBlur(source: Bitmap, radius: Int): Bitmap {
        val w = 128
        val h = 128
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        val pix = IntArray(w * h)
        scaled.getPixels(pix, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        repeat(3) {
            // Horizontal sliding-window pass
            for (y in 0 until h) {
                val row = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (kx in 0..min(radius, w - 1)) {
                    val c = pix[row + kx]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (x in 0 until w) {
                    tmp[row + x] = (0xFF shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum /
 count)
                    val outIdx = x - radius
                    if (outIdx >= 0) {
                        val c = pix[row + outIdx]
                        rSum -= (c shr 16) and 0xFF
                        gSum -= (c shr 8) and 0xFF
                        bSum -= c and 0xFF
                        count--
                    }
                    val inIdx = x + radius + 1
                    if (inIdx < w) {
                        val c = pix[row + inIdx]
                        rSum += (c shr 16) and 0xFF
                        gSum += (c shr 8) and 0xFF
                        bSum += c and 0xFF
                        count++
                    }
                }
            }
            // Vertical sliding-window pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (ky in 0..min(radius, h - 1)) {
                    val c = tmp[ky * w + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (y in 0 until h) {
                    pix[y * w + x] = (0xFF shl 24) or ((rSum / count) shl 16) or ((gSum / count) shl 8) or (bSum / count)
                    val outIdx = y - radius
                    if (outIdx >= 0) {
                        val c = tmp[outIdx * w + x]
                        rSum -= (c shr 16) and 0xFF
                        gSum -= (c shr 8) and 0xFF
                        bSum -= c and 0xFF
                        count--
                    }
                    val inIdx = y + radius + 1
                    if (inIdx < h) {
                        val c = tmp[inIdx * w + x]
                        rSum += (c shr 16) and 0xFF
                        gSum += (c shr 8) and 0xFF
                        bSum += c and 0xFF
                        count++
                    }
                }
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, w, 0, 0, w, h)
        scaled.recycle()
        return out
    }
}
object ColorExtractor {
    fun extract(bitmap: Bitmap?): ExtractedPalette {
        if (bitmap == null) return ExtractedPalette()
        return try {
            val small = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            var bestR = 110
            var bestG = 110
            var bestB = 130
            var bestScore = -1.0
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0
            val quadrantColors = Array(4) { IntArray(4) }
            for (y in 0 until 16) {
                for (x in 0 until 16) {
                    val px = small.getPixel(x, y)
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    sumR += r
                    sumG += g
                    sumB += b
                    count++
                    val qIdx = (if (y >= 8) 2 else 0) + (if (x >= 8) 1 else 0)
                    quadrantColors[qIdx][0] += r
                    quadrantColors[qIdx][1] += g
                    quadrantColors[qIdx][2] += b
                    quadrantColors[qIdx][3] += 1
                    val maxC = max(r, max(g, b))
                    val minC = min(r, min(g, b))
                    val sat = if (maxC == 0) 0.0 else (maxC - minC).toDouble() / maxC.toDouble()
                    val lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
                    val score = sat * 2.2 + if (lum in 0.18..0.85) 1.0 else 0.2
                    if (score > bestScore && maxC > 60) {
                        bestScore = score
                        bestR = r
                        bestG = g
                        bestB = b
                    }
                }
            }
            if (small != bitmap) small.recycle()
            val avgR = (((bestR * 0.65) + ((sumR.toDouble() / max(1, count)) * 0.35)) * 0.68).roundToInt().coerceIn(0, 255)
            val avgG = (((bestG * 0.65) + ((sumG.toDouble() / max(1, count)) * 0.35)) * 0.68).roundToInt().coerceIn(0, 255)
            val avgB = (((bestB * 0.65) + ((sumB.toDouble() / max(1, count)) * 0.35)) * 0.68).roundToInt().coerceIn(0, 255)
            val lift = 1.18
            val accR = (bestR * lift).roundToInt().coerceIn(0, 255)
            val accG = (bestG * lift).roundToInt().coerceIn(0, 255)
            val accB = (bestB * lift).roundToInt().coerceIn(0, 255)
            val fluidList = quadrantColors.map { q ->
                val c = max(1, q[3])
                val qr = ((q[0] / c) * 1.18).roundToInt().coerceIn(22, 235)
                val qg = ((q[1] / c) * 1.18).roundToInt().coerceIn(22, 235)
                val qb = ((q[2] / c) * 1.18).roundToInt().coerceIn(22, 235)
                Color(qr, qg, qb)
            }
            ExtractedPalette(
                accentColor = Color(accR, accG, accB),
                artBgColor = Color(avgR, avgG, avgB),
                fluidColors = fluidList
            )
        } catch (_: Exception) {
            ExtractedPalette()
        }
    }
}
data class ParsedEmbeddedTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val genre: String = "",
    val trackNumber: Int = 0,
    val releaseYear: Int = 0,
    val lyrics: String = "",
    val artworkBytes: ByteArray? = null
)
object EmbeddedTagParser {
    fun parse(file: File): ParsedEmbeddedTags {
        val fileLen = file.length()
        if (fileLen < 12L) return ParsedEmbeddedTags()
        val ext = file.extension.lowercase()
        val bytes = try {
            file.inputStream().use { input ->
                val head = ByteArray(12)
                var hr = 0
                while (hr < 12) {
                    val n = input.read(head, hr, 12 - hr)
                    if (n <= 0) break
                    hr += n
                }
                if (hr < 12) return ParsedEmbeddedTags()
                val needed = when {
                    head[0] == 73.toByte() && head[1] == 68.toByte() && head[2] == 51.toByte() -> {
                        val tagSize = ((head[6].toInt() and 0x7F) shl 21) or
                            ((head[7].toInt() and 0x7F) shl 14) or
                            ((head[8].toInt() and 0x7F) shl 7) or
                            (head[9].toInt() and 0x7F)
                        min(fileLen, (tagSize.toLong() + 16L).coerceAtMost(2L * 1024L * 1024L)).toInt()
                    }
                    head[0] == 102.toByte() && head[1] == 76.toByte() && head[2] == 97.toByte() && head[3] == 67.toByte() -> {
                        min(fileLen, 1536L * 1024L).toInt()
                    }
                    head[4] == 102.toByte() && head[5] == 116.toByte() && head[6] == 121.toByte() && head[7] == 112.toByte() -> {
                        min(fileLen, if (ext == "m4a" || ext == "mp4") 2L * 1024L * 1024L else 1024L * 1024L).toInt()
                    }
                    else -> return ParsedEmbeddedTags()
                }
                if (needed <= 12) head else {
                    val buf = ByteArray(needed)
                    System.arraycopy(head, 0, buf, 0, 12)
                    var offset = 12
                    while (offset < needed) {
                        val r = input.read(buf, offset, needed - offset)
                        if (r <= 0) break
                        offset += r
                    }
                    buf
                }
            }
        } catch (_: Exception) {
            return ParsedEmbeddedTags()
        }
        return try {
            when {
                bytes[0] == 73.toByte() && bytes[1] == 68.toByte() && bytes[2] == 51.toByte() -> parseId3(bytes)
                bytes[0] == 102.toByte() && bytes[1] == 76.toByte() && bytes[2] == 97.toByte() && bytes[3] == 67.toByte() -> parseFlac(bytes)
                bytes[4] == 102.toByte() && bytes[5] == 116.toByte() && bytes[6] == 121.toByte() && bytes[7] == 112.toByte() -> parseMp4(bytes)
                else -> ParsedEmbeddedTags()
            }
        } catch (_: Exception) {
            ParsedEmbeddedTags()
        }
    }
    private fun parseId3(bytes: ByteArray): ParsedEmbeddedTags {
        val version = bytes[3].toInt() and 0xFF
        val tagSize = ((bytes[6].toInt() and 0x7F) shl 21) or
            ((bytes[7].toInt() and 0x7F) shl 14) or
            ((bytes[8].toInt() and 0x7F) shl 7) or
            (bytes[9].toInt() and 0x7F)
        var offset = 10
        var title = ""
        var artist = ""
        var album = ""
        var genre = ""
        var trackNumber = 0
        var releaseYear = 0
        var lyrics = ""
        var art: ByteArray? = null
        val limit = min(bytes.size - 10, tagSize + 10)
        while (offset < limit) {
            val frameId: String
            val frameSize: Int
            val headerSize: Int
            if (version == 2) {
                frameId = String(bytes, offset, 3, Charsets.ISO_8859_1)
                frameSize = ((bytes[offset + 3].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 4].toInt() and 0xFF) shl 8) or
                    (bytes[offset + 5].toInt() and 0xFF)
                headerSize = 6
            } else {
                frameId = String(bytes, offset, 4, Charsets.ISO_8859_1)
                frameSize = if (version == 4) {
                    ((bytes[offset + 4].toInt() and 0x7F) shl 21) or
                        ((bytes[offset + 5].toInt() and 0x7F) shl 14) or
                        ((bytes[offset + 6].toInt() and 0x7F) shl 7) or
                        (bytes[offset + 7].toInt() and 0x7F)
                } else {
                    ByteBuffer.wrap(bytes, offset + 4, 4).order(ByteOrder.BIG_ENDIAN).int
                }
                headerSize = 10
            }
            if (frameSize <= 0 || offset + headerSize + frameSize > bytes.size) break
            offset += headerSize
            when {
                frameId.startsWith("APIC") || frameId.startsWith("PIC") -> {
                    val imgStart = findImageSignature(bytes, offset, offset + frameSize)
                    if (imgStart != -1) {
                        art = bytes.copyOfRange(imgStart, offset + frameSize)
                    }
                }
                frameId == "USLT" || frameId == "SYLT" || frameId == "ULT" -> {
                    val enc = bytes[offset].toInt() and 0xFF
                    var p = offset + if (version == 2) 1 else 4
                    while (p < offset + frameSize - 1) {
                        if (enc == 1 || enc == 2) {
                            if (bytes[p].toInt() == 0 && bytes[p + 1].toInt() == 0) break
                            p += 2
                        } else {
                            if (bytes[p].toInt() == 0) break
                            p++
                        }
                    }
                    val lyricStart = p + if (enc == 1 || enc == 2) 2 else 1
                    if (lyricStart < offset + frameSize) {
                        lyrics = decodeId3Text(bytes, lyricStart, offset + frameSize - lyricStart, enc)
                    }
                }
                frameId == "TIT2" || frameId == "TT2" -> {
                    title = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                }
                frameId == "TPE1" || frameId == "TP1" -> {
                    artist = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                }
                frameId == "TALB" || frameId == "TAL" -> {
                    album = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                }
                frameId == "TCON" || frameId == "TCO" -> {
                    val rawG = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                    genre = rawG.replace(Regex("""^\(\d+\)"""), "").trim()
                }
                frameId == "TRCK" || frameId == "TRK" -> {
                    val rawT = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                    trackNumber = rawT.substringBefore('/').trim().toIntOrNull() ?: 0
                }
                frameId == "TYER" || frameId == "TDRC" || frameId == "TYE" -> {
                    val rawY = decodeId3Text(bytes, offset + 1, frameSize - 1, bytes[offset].toInt() and 0xFF)
                    releaseYear = Regex("""\b(19|20)\d{2}\b""").find(rawY)?.value?.toIntOrNull() ?: 0
                }
            }
            offset += frameSize
        }
        return ParsedEmbeddedTags(title, artist, album, genre, trackNumber, releaseYear, lyrics, art)
    }
    private fun parseFlac(bytes: ByteArray): ParsedEmbeddedTags {
        var offset = 4
        var title = ""
        var artist = ""
        var album = ""
        var genre = ""
        var trackNumber = 0
        var releaseYear = 0
        var lyrics = ""
        var art: ByteArray? = null
        while (offset < bytes.size - 4) {
            val header = bytes[offset].toInt() and 0xFF
            val isLast = (header and 0x80) != 0
            val blockType = header and 0x7F
            val size = ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                (bytes[offset + 3].toInt() and 0xFF)
            offset += 4
            if (size < 0 || offset + size > bytes.size) break
            if (blockType == 4) {
                var p = offset
                val vendorLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.LITTLE_ENDIAN).int
                p += 4 + vendorLen
                if (p + 4 <= offset + size) {
                    val listLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.LITTLE_ENDIAN).int
                    p += 4
                    for (i in 0 until listLen) {
                        if (p + 4 > offset + size) break
                        val strLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.LITTLE_ENDIAN).int
                        p += 4
                        if (strLen < 0 || p + strLen > offset + size) break
                        val comment = String(bytes, p, strLen, Charsets.UTF_8)
                        p += strLen
                        val up = comment.uppercase()
                        when {
                            up.startsWith("TITLE=") -> title = comment.substring(6)
                            up.startsWith("ARTIST=") -> artist = comment.substring(7)
                            up.startsWith("ALBUM=") -> album = comment.substring(6)
                            up.startsWith("GENRE=") -> genre = comment.substring(6).trim()
                            up.startsWith("TRACKNUMBER=") -> trackNumber = comment.substring(12).substringBefore('/').trim().toIntOrNull() ?: 0
                            up.startsWith("DATE=") || up.startsWith("YEAR=") -> {
                                val yr = Regex("""\b(19|20)\d{2}\b""").find(comment)?.value?.toIntOrNull() ?: 0
                                if (yr > 0) releaseYear = yr
                            }
                            up.startsWith("LYRICS=") -> lyrics = comment.substring(7)
                        }
                    }
                }
            } else if (blockType == 6) {
                var p = offset + 4
                if (p + 4 <= offset + size) {
                    val mimeLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.BIG_ENDIAN).int
                    p += 4 + mimeLen
                    if (p + 4 <= offset + size) {
                        val descLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.BIG_ENDIAN).int
                        p += 4 + descLen + 16
                        if (p + 4 <= offset + size) {
                            val picLen = ByteBuffer.wrap(bytes, p, 4).order(ByteOrder.BIG_ENDIAN).int
                            p += 4
                            if (picLen > 0 && p + picLen <= bytes.size) {
                                art = bytes.copyOfRange(p, p + picLen)
                            }
                        }
                    }
                }
            }
            offset += size
            if (isLast) break
        }
        return ParsedEmbeddedTags(title, artist, album, genre, trackNumber, releaseYear, lyrics, art)
    }
    private fun parseMp4(bytes: ByteArray): ParsedEmbeddedTags {
        fun findAtom(start: Int, end: Int, target: String): Pair<Int, Int>? {
            var pos = start
            while (pos < end - 8) {
                val size = ByteBuffer.wrap(bytes, pos, 4).order(ByteOrder.BIG_ENDIAN).int
                if (size < 8 || pos + size > end) break
                val type = String(bytes, pos + 4, 4, Charsets.ISO_8859_1)
                if (type == target) return Pair(pos + 8, size - 8)
                if (type == "moov" || type == "udta" || type == "meta" || type == "ilst") {
                    val shift = if (type == "meta") 12 else 8
                    val found = findAtom(pos + shift, pos + size, target)
                    if (found != null) return found
                }
                pos += size
            }
            return null
        }
        fun decodeAtomText(atom: Pair<Int, Int>?): String {
            if (atom == null || atom.second <= 8) return ""
            val textOffset = atom.first + 8
            val textLen = atom.second - 8
            if (textOffset + textLen > bytes.size) return ""
            return String(bytes, textOffset, textLen, Charsets.UTF_8).replace("\u0000", "").trim()
        }
        val title = decodeAtomText(findAtom(0, bytes.size, "\u00A9nam"))
        val artist = decodeAtomText(findAtom(0, bytes.size, "\u00A9ART"))
        val album = decodeAtomText(findAtom(0, bytes.size, "\u00A9alb"))
        val genre = decodeAtomText(findAtom(0, bytes.size, "\u00A9gen"))
        val releaseYear = Regex("""\b(19|20)\d{2}\b""").find(decodeAtomText(findAtom(0, bytes.size, "\u00A9day")))?.value?.toIntOrNull() ?: 0
        val trackNumber = findAtom(0, bytes.size, "trkn")?.let { (off, sz) ->
            val p = off + 11
            if (sz >= 12 && p < bytes.size) bytes[p].toInt() and 0xFF else 0
        } ?: 0
        val lyrics = decodeAtomText(findAtom(0, bytes.size, "\u00A9lyr"))
        var art: ByteArray? = null
        findAtom(0, bytes.size, "covr")?.let { (offset, size) ->
            val imgStart = findImageSignature(bytes, offset, offset + size)
            if (imgStart != -1) {
                art = bytes.copyOfRange(imgStart, offset + size)
            }
        }
        return ParsedEmbeddedTags(title, artist, album, genre, trackNumber, releaseYear, lyrics, art)
    }
    private fun findImageSignature(bytes: ByteArray, start: Int, end: Int): Int {
        var p = start
        val limit = min(end, bytes.size) - 4
        while (p < limit) {
            val b0 = bytes[p].toInt() and 0xFF
            val b1 = bytes[p + 1].toInt() and 0xFF
            val b2 = bytes[p + 2].toInt() and 0xFF
            val b3 = bytes[p + 3].toInt() and 0xFF
            if ((b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) || (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47)) {
                return p
            }
            p++
        }
        return -1
    }
    private fun decodeId3Text(bytes: ByteArray, offset: Int, length: Int, enc: Int): String {
        if (length <= 0 || offset + length > bytes.size) return ""
        val charset: Charset = when (enc) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            else -> Charsets.UTF_8
        }
        return try {
            String(bytes, offset, length, charset).replace("\u0000", "").trim()
        } catch (_: Exception) {
            String(bytes, offset, length, Charsets.UTF_8).replace("\u0000", "").trim()
        }
    }
}
class LibraryRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("stella_player_prefs", Context.MODE_PRIVATE)
    private val tracksDir = File(context.filesDir, "tracks").apply { mkdirs() }
    private val artDir = File(context.filesDir, "art").apply { mkdirs() }
    private val libraryFile = File(context.filesDir, "library.json")
    fun loadSettings(): AppSettings {
        // One-time v7.0 ColorOS 17 defaults migration (applies new defaults cleanly on upgrade)
        if (!prefs.getBoolean("v7_0_defaults_migrated", false)) {
            val ed = prefs.edit()
            ed.putFloat("fluidBlur", 1.0f)
            ed.putFloat("lyricScale", 1.2f)
            ed.putInt("miniPlayerCornerDp", 32)
            ed.putInt("navBarCornerDp", 32)
            ed.putBoolean("navBarMerged", false)
            if (prefs.getString("homeBg", "ambient") == "ambient") {
                ed.putString("homeBg", "oled")
            }
            ed.putBoolean("v7_0_defaults_migrated", true)
            ed.apply()
        }
        return AppSettings(
            liteMode = prefs.getBoolean("liteMode", false),
            themeMode = ThemeMode.fromKey(prefs.getString("themeMode", "dark")),
            homeBg = HomeBgMode.fromKey(prefs.getString("homeBg", "oled"), HomeBgMode.OLED),
            playerBg = HomeBgMode.fromKey(prefs.getString("playerBg", "fluid"), HomeBgMode.FLUID),
            playerAppearance = PlayerAppearance.fromKey(prefs.getString("playerAppearance", "classic")),
            fluidBlur = prefs.getFloat("fluidBlur", 1.0f).coerceIn(0f, 1f),
            progressBarStyle = ProgressBarStyle.fromKey(prefs.getString("progressBarStyle", "classic")),
            seekbarLiveVisualizer = prefs.getBoolean("seekbarLiveVisualizer", true),
            instrumentalLiveVisualizer = prefs.getBoolean("instrumentalLiveVisualizer", true),
            accentMode = prefs.getString("accentMode", "auto") ?: "auto",
            appAccentMode = prefs.getString("appAccentMode", "material_you") ?: "material_you",
            playerAccentMode = prefs.getString("playerAccentMode", "album") ?: "album",
            lyricScale = prefs.getFloat("lyricScale", 1.2f),
            springLyrics = prefs.getBoolean("springLyrics", true),
            glowingLyrics = prefs.getBoolean("glowingLyrics", true),
            blurUnplayedLyrics = prefs.getBoolean("blurUnplayedLyrics", true),
            enlargeActiveLyric = prefs.getBoolean("enlargeActiveLyric", true),
            wordByWordLyrics = prefs.getBoolean("wordByWordLyrics", true),
            separateBgVocals = prefs.getBoolean("separateBgVocals", true),
            romanizeLyrics = prefs.getBoolean("romanizeLyrics", false),
            translateLyrics = prefs.getBoolean("translateLyrics", false),
            autoFetchLyrics = prefs.getBoolean("autoFetchLyrics", false),
            showVolume = prefs.getBoolean("showVolume", true),
            playbackSpeed = prefs.getFloat("speedMode", 1.0f),
            preservePitch = prefs.getBoolean("pitchLock", true),
            crossfadeSec = prefs.getInt("crossfade", 0),
            resumeLast = prefs.getBoolean("resumeLast", true),
            eqPreset = EqPreset.fromKey(prefs.getString("eqPreset", "flat")),
            customEqBands = parseEqBands(prefs.getString("customEqBands", null)),
            autoMixEnabled = prefs.getBoolean("autoMixEnabled", false),
            inlinePlayerLyrics = prefs.getBoolean("inlinePlayerLyrics", true),
            animatedCovers = prefs.getBoolean("animatedCovers", true),
            preferredLyricsProvider = prefs.getString("preferredLyricsProvider", "auto") ?: "auto",
            disabledLyricsProviders = parseDisabledProviders(prefs.getString("disabledLyricsProviders", null)),
            instrumentalStyle = InstrumentalStyle.fromKey(prefs.getString("instrumentalStyle", "dots")),
            miniPlayerBlur = prefs.getFloat("miniPlayerBlur", 0.72f).coerceIn(0f, 1f),
            miniPlayerHeightDp = prefs.getInt("miniPlayerHeightDp", 64).coerceIn(52, 84),
            miniPlayerCornerDp = prefs.getInt("miniPlayerCornerDp", 32).coerceIn(0, 32),
            miniPlayerWidthScale = prefs.getFloat("miniPlayerWidthScale", 0.94f).coerceIn(0.82f, 1f),
            miniPlayerMerged = prefs.getBoolean("miniPlayerMerged", false),
            navBarBlur = prefs.getFloat("navBarBlur", 0.78f).coerceIn(0f, 1f),
            navBarHeightDp = prefs.getInt("navBarHeightDp", 72).coerceIn(54, 88),
            navBarCornerDp = prefs.getInt("navBarCornerDp", 32).coerceIn(0, 32),
            navBarWidthScale = prefs.getFloat("navBarWidthScale", 0.94f).coerceIn(0.82f, 1f),
            navBarMerged = prefs.getBoolean("navBarMerged", false),
            miniPlayerOnRight = prefs.getBoolean("miniPlayerOnRight", false),
            hasCompletedOnboarding = prefs.getBoolean("hasCompletedOnboarding", false)
        )
    }
    fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putBoolean("liteMode", s.liteMode)
            .putString("themeMode", s.themeMode.key)
            .putString("homeBg", s.homeBg.key)
            .putString("playerBg", s.playerBg.key)
            .putString("playerAppearance", s.playerAppearance.key)
            .putFloat("fluidBlur", s.fluidBlur)
            .putString("progressBarStyle", s.progressBarStyle.key)
            .putBoolean("seekbarLiveVisualizer", s.seekbarLiveVisualizer)
            .putBoolean("instrumentalLiveVisualizer", s.instrumentalLiveVisualizer)
            .putString("accentMode", s.accentMode)
            .putString("appAccentMode", s.appAccentMode)
            .putString("playerAccentMode", s.playerAccentMode)
            .putFloat("lyricScale", s.lyricScale)
            .putBoolean("springLyrics", s.springLyrics)
            .putBoolean("glowingLyrics", s.glowingLyrics)
            .putBoolean("blurUnplayedLyrics", s.blurUnplayedLyrics)
            .putBoolean("enlargeActiveLyric", s.enlargeActiveLyric)
            .putBoolean("wordByWordLyrics", s.wordByWordLyrics)
            .putBoolean("separateBgVocals", s.separateBgVocals)
            .putBoolean("romanizeLyrics", s.romanizeLyrics)
            .putBoolean("translateLyrics", s.translateLyrics)
            .putBoolean("autoFetchLyrics", s.autoFetchLyrics)
            .putBoolean("showVolume", s.showVolume)
            .putFloat("speedMode", s.playbackSpeed)
            .putBoolean("pitchLock", s.preservePitch)
            .putInt("crossfade", s.crossfadeSec)
            .putBoolean("resumeLast", s.resumeLast)
            .putString("eqPreset", s.eqPreset.key)
            .putString("customEqBands", s.customEqBands.joinToString(",") { "%.1f".format(it) })
            .putBoolean("autoMixEnabled", s.autoMixEnabled)
            .putBoolean("inlinePlayerLyrics", s.inlinePlayerLyrics)
            .putBoolean("animatedCovers", s.animatedCovers)
            .putString("preferredLyricsProvider", s.preferredLyricsProvider)
            .putString("disabledLyricsProviders", s.disabledLyricsProviders.joinToString(","))
            .putString("instrumentalStyle", s.instrumentalStyle.key)
            .putFloat("miniPlayerBlur", s.miniPlayerBlur)
            .putInt("miniPlayerHeightDp", s.miniPlayerHeightDp)
            .putInt("miniPlayerCornerDp", s.miniPlayerCornerDp)
            .putFloat("miniPlayerWidthScale", s.miniPlayerWidthScale)
            .putBoolean("miniPlayerMerged", s.miniPlayerMerged)
            .putFloat("navBarBlur", s.navBarBlur)
            .putInt("navBarHeightDp", s.navBarHeightDp)
            .putInt("navBarCornerDp", s.navBarCornerDp)
            .putFloat("navBarWidthScale", s.navBarWidthScale)
            .putBoolean("navBarMerged", s.navBarMerged)
            .putBoolean("miniPlayerOnRight", s.miniPlayerOnRight)
            .putBoolean("hasCompletedOnboarding", s.hasCompletedOnboarding)
            .apply()
    }
    fun saveLastTrack(trackId: String?, positionMs: Long) {
        prefs.edit()
            .putString("lastTrackId", trackId)
            .putLong("lastTrackTimeMs", positionMs)
            .apply()
    }
    fun loadLastTrack(): Pair<String?, Long> {
        return Pair(prefs.getString("lastTrackId", null), prefs.getLong("lastTrackTimeMs", 0L))
    }
    fun loadTracks(): List<Track> {
        if (!libraryFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(libraryFile.readText())
            val list = mutableListOf<Track>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val audioPath = o.optString("audioPath", "")
                if (audioPath.isBlank()) continue
                val artPath = o.optString("artworkPath", "").takeIf { it.isNotBlank() }
                list.add(
                    Track(
                        id = o.getString("id"),
                        fileName = o.optString("fileName", "track"),
                        audioPath = audioPath,
                        artworkPath = artPath,
                        title = o.optString("title", "Unknown Title"),
                        artist = o.optString("artist", "Unknown Artist"),
                        album = o.optString("album", "Unknown Album"),
                        genre = o.optString("genre", "Unknown").ifBlank { "Unknown" },
                        trackNumber = o.optInt("trackNumber", 0),
                        releaseYear = o.optInt("releaseYear", 0),
                        lyrics = o.optString("lyrics", ""),
                        lyricsProvider = o.optString("lyricsProvider", ""),
                        credits = o.optString("credits", ""),
                        animatedCoverUrl = o.optString("animatedCoverUrl", "").takeIf { it.isNotBlank() },
                        format = o.optString("format", "AUDIO"),
                        size = o.optLong("size", 0L),
                        durationMs = o.optLong("durationMs", 0L),
                        isFavorite = o.optBoolean("isFavorite", false),
                        playCount = o.optInt("playCount", 0),
                        lastPlayed = o.optLong("lastPlayed", 0L),
                        addedAt = o.optLong("addedAt", i.toLong()),
                        bpm = o.optDouble("bpm", 0.0).toFloat(),
                        energy = o.optDouble("energy", 0.0).toFloat()
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
    fun saveTracks(tracks: List<Track>) {
        val arr = JSONArray()
        for (t in tracks) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("fileName", t.fileName)
            o.put("audioPath", t.audioPath)
            o.put("artworkPath", t.artworkPath ?: "")
            o.put("title", t.title)
            o.put("artist", t.artist)
            o.put("album", t.album)
            o.put("genre", t.genre)
            o.put("trackNumber", t.trackNumber)
            o.put("releaseYear", t.releaseYear)
            o.put("lyrics", t.lyrics)
            o.put("lyricsProvider", t.lyricsProvider)
            o.put("credits", t.credits)
            o.put("animatedCoverUrl", t.animatedCoverUrl ?: "")
            o.put("format", t.format)
            o.put("size", t.size)
            o.put("durationMs", t.durationMs)
            o.put("isFavorite", t.isFavorite)
            o.put("playCount", t.playCount)
            o.put("lastPlayed", t.lastPlayed)
            o.put("addedAt", t.addedAt)
            o.put("bpm", t.bpm.toDouble())
            o.put("energy", t.energy.toDouble())
            arr.put(o)
        }
        libraryFile.writeText(arr.toString())
    }
    fun scanLocalFileMeta(track: Track): Track {
        val file = File(track.audioPath)
        if (!file.exists()) return track
        val tags = EmbeddedTagParser.parse(file)
        var genre = track.genre
        var trackNum = track.trackNumber
        var year = track.releaseYear
        if ((genre.isBlank() || genre == "Unknown") && tags.genre.isNotBlank()) genre = tags.genre
        if (trackNum <= 0 && tags.trackNumber > 0) trackNum = tags.trackNumber
        if (year <= 0 && tags.releaseYear > 0) year = tags.releaseYear
        if (genre == "Unknown" || trackNum <= 0 || year <= 0) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                if (genre == "Unknown") {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let {
                        genre = it.replace(Regex("""^\(\d+\)"""), "").trim()
                    }
                }
                if (trackNum <= 0) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.takeIf { it.isNotBlank() }?.let {
                        trackNum = it.substringBefore('/').trim().toIntOrNull() ?: 0
                    }
                }
                if (year <= 0) {
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.takeIf { it.isNotBlank() }?.let {
                        year = Regex("""\b(19|20)\d{2}\b""").find(it)?.value?.toIntOrNull() ?: 0
                    }
                }
            } catch (_: Exception) {
            } finally {
                runCatching { retriever.release() }
            }
        }
        return track.copy(genre = genre.ifBlank { "Unknown" }, trackNumber = trackNum, releaseYear = year)
    }
    fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "audio_${System.currentTimeMillis()}"
        var size = 0L
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) name = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }
        return Pair(name, size)
    }
    fun readTextFromUri(uri: Uri): String {
        return try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
        } catch (_: Exception) {
            ""
        }
    }
    fun importAudioUri(uri: Uri, displayName: String, reportedSize: Long, externalLyrics: String?): Track? {
        val ext = displayName.substringAfterLast('.', "audio").lowercase()
        val id = md5("${displayName}_${reportedSize}")
        val destFile = File(tracksDir, "${id}.$ext")
        try {
            if (!destFile.exists()) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        val buf = ByteArray(65_536)
                        var n = input.read(buf)
                        while (n != -1) {
                            output.write(buf, 0, n)
                            n = input.read(buf)
                        }
                    }
                } ?: return null
            }
        } catch (_: Exception) {
            return null
        }
        val actualSize = destFile.length()
        val cleanBase = displayName.substringBeforeLast('.')
        var fallbackArtist = "Unknown Artist"
        var fallbackTitle = cleanBase
        if (cleanBase.contains(" - ")) {
            val parts = cleanBase.split(" - ")
            fallbackArtist = parts.first().trim()
            fallbackTitle = parts.drop(1).joinToString(" - ").trim()
        }
        val parsedTags = EmbeddedTagParser.parse(destFile)
        var title = parsedTags.title
        var artist = parsedTags.artist
        var album = parsedTags.album
        var genre = parsedTags.genre
        var trackNumber = parsedTags.trackNumber
        var releaseYear = parsedTags.releaseYear
        var durationMs = 0L
        var artBytes: ByteArray? = parsedTags.artworkBytes
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(destFile.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                if (title.isBlank()) title = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                if (artist.isBlank()) artist = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let {
                if (album.isBlank()) album = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let {
                if (genre.isBlank()) genre = it.replace(Regex("""^\(\d+\)"""), "").trim()
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.takeIf { it.isNotBlank() }?.let {
                if (trackNumber <= 0) trackNumber = it.substringBefore('/').trim().toIntOrNull() ?: 0
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)?.takeIf { it.isNotBlank() }?.let {
                if (releaseYear <= 0) releaseYear = Regex("""\b(19|20)\d{2}\b""").find(it)?.value?.toIntOrNull() ?: 0
            }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (artBytes == null) {
                artBytes = retriever.embeddedPicture
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        val artPath = artBytes?.let { saveArtworkBytes(id, it) }
        val finalLyrics = parsedTags.lyrics.ifBlank { externalLyrics.orEmpty() }
        return Track(
            id = id,
            fileName = displayName,
            audioPath = destFile.absolutePath,
            artworkPath = artPath,
            title = title.ifBlank { fallbackTitle },
            artist = artist.ifBlank { fallbackArtist },
            album = album.ifBlank { "Unknown Album" },
            genre = genre.ifBlank { "Unknown" },
            trackNumber = trackNumber,
            releaseYear = releaseYear,
            lyrics = finalLyrics,
            format = ext.uppercase(),
            size = actualSize,
            durationMs = durationMs,
            addedAt = System.currentTimeMillis()
        )
    }
    fun saveCustomCover(trackId: String, uri: Uri): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val stream = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            bmp.recycle()
            val outPath = saveArtworkBytes("${trackId}_${System.currentTimeMillis()}", stream.toByteArray())
            ArtworkCache.evict(outPath)
            outPath
        } catch (_: Exception) {
            null
        }
    }
    private fun saveArtworkBytes(key: String, bytes: ByteArray): String? {
        return try {
            val outFile = File(artDir, "${key}.jpg")
            outFile.writeBytes(bytes)
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
    fun deleteTrackFiles(track: Track) {
        try {
            File(track.audioPath).delete()
            track.artworkPath?.let {
                ArtworkCache.evict(it)
                File(it).delete()
            }
        } catch (_: Exception) {
        }
    }
    fun clearAll() {
        ArtworkCache.clear()
        tracksDir.listFiles()?.forEach { it.delete() }
        artDir.listFiles()?.forEach { it.delete() }
        if (libraryFile.exists()) libraryFile.delete()
        prefs.edit().clear().apply()
    }
    private fun parseEqBands(raw: String?): List<Float> {
        if (raw.isNullOrBlank()) return DEFAULT_CUSTOM_EQ_BANDS
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull()?.coerceIn(-12f, 12f) }
        return if (parsed.size == 5) parsed else DEFAULT_CUSTOM_EQ_BANDS
    }
    private fun parseDisabledProviders(raw: String?): Set<String> {
        if (raw == null) return DEFAULT_DISABLED_LYRICS_PROVIDERS
        if (raw.isBlank()) return emptySet()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    private fun md5(input: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
