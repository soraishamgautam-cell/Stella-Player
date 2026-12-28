package com.stella.player
import com.atilika.kuromoji.ipadic.Tokenizer
object Romanizer {
    private val tokenizer: Tokenizer? by lazy {
        try {
            Tokenizer()
        } catch (_: Throwable) {
            null
        }
    }
    fun hasNonLatin(text: String): Boolean {
        for (ch in text) {
            val code = ch.code
            if (code > 0x024F && !ch.isWhitespace() && !isPunctuationOrSymbol(code)) {
                return true
            }
        }
        return false
    }
    private fun isPunctuationOrSymbol(code: Int): Boolean {
        return (code in 0x2000..0x206F) ||
            (code in 0x2600..0x26FF) ||
            (code in 0x3000..0x303F) ||
            (code in 0xFF00..0xFF0F)
    }
    fun romanize(text: String): String {
        if (text.isBlank() || !hasNonLatin(text)) return text
        return when {
            containsKana(text) -> romanizeJapanese(text)
            containsHangul(text) -> romanizeHangul(text)
            containsGurmukhi(text) -> romanizeGurmukhi(text)
            containsDevanagari(text) -> romanizeDevanagari(text)
            containsCyrillic(text) -> romanizeCyrillic(text)
            else -> text
        }
    }
    private fun containsKana(s: String): Boolean = s.any { it.code in 0x3040..0x30FF }
    private fun containsJapanese(s: String): Boolean = s.any { ch ->
        val c = ch.code
        (c in 0x3040..0x30FF) || (c in 0x4E00..0x9FFF) || (c in 0x3400..0x4DBF)
    }
    private fun containsHangul(s: String): Boolean = s.any { it.code in 0xAC00..0xD7A3 }
    private fun containsGurmukhi(s: String): Boolean = s.any { it.code in 0x0A00..0x0A7F }
    private fun containsDevanagari(s: String): Boolean = s.any { it.code in 0x0900..0x097F }
    private fun containsCyrillic(s: String): Boolean = s.any { it.code in 0x0400..0x04FF }
    // --- JAPANESE (Kuromoji IPADIC for Kanji + Hepburn Kana->Romaji) ---
    private fun romanizeJapanese(text: String): String {
        val tok = tokenizer
        if (tok != null) {
            try {
                val tokens = tok.tokenize(text)
                val sb = StringBuilder()
                for (token in tokens) {
                    val surface = token.surface
                    val reading = token.reading
                    val piece = when {
                        surface.isBlank() -> surface
                        !containsJapanese(surface) -> surface
                        !reading.isNullOrBlank() && reading != "*" -> kanaToRomaji(reading)
                        else -> kanaToRomaji(surface)
                    }
                    if (sb.isNotEmpty() && piece.isNotEmpty() &&
                        sb.last().isLetterOrDigit() && piece.first().isLetterOrDigit()
                    ) {
                        sb.append(' ')
                    }
                    sb.append(piece)
                }
                val out = sb.toString().replace(Regex("""\s+"""), " ").trim()
                if (out.isNotEmpty()) return out
            } catch (_: Throwable) {
            }
        }
        return kanaToRomaji(text)
    }
    private fun toKatakana(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = ch.code
            if (c in 0x3041..0x3096) sb.append((c + 0x60).toChar())
            else sb.append(ch)
        }
        return sb.toString()
    }
    private fun kanaToRomaji(input: String): String {
        val s = toKatakana(input)
        val out = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            // Small tsu (gemination)
            if (ch == 'ッ') {
                if (i + 1 < s.length) {
                    val next2 = if (i + 2 < s.length) DIGRAPH_KANA[s.substring(i + 1, i + 3)] else null
                    val next1 = SINGLE_KANA[s[i + 1]]
                    val nextRom = next2 ?: next1
                    if (!nextRom.isNullOrEmpty() && nextRom[0].isLetter()) {
                        out.append(if (nextRom.startsWith("ch")) 't' else nextRom[0])
                    }
                }
                i++
                continue
            }
            // Long vowel mark
            if (ch == 'ー') {
                if (out.isNotEmpty()) {
                    val last = out.last()
                    if (last in "aeiou") out.append(last)
                }
                i++
                continue
            }
            // Digraph check
            if (i + 1 < s.length) {
                val pair = s.substring(i, i + 2)
                val dig = DIGRAPH_KANA[pair]
                if (dig != null) {
                    out.append(dig)
                    i += 2
                    continue
                }
            }
            val single = SINGLE_KANA[ch]
            if (single != null) {
                out.append(single)
            } else {
                out.append(ch)
            }
            i++
        }
        return out.toString()
    }
    private val DIGRAPH_KANA = mapOf(
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo",
        "ティ" to "ti", "ディ" to "di", "ファ" to "fa",
        "フィ" to "fi", "フェ" to "fe", "フォ" to "fo",
        "ウィ" to "wi", "ウェ" to "we", "ウォ" to "wo",
        "ヴァ" to "va", "ヴィ" to "vi", "ヴェ" to "ve", "ヴォ" to "vo"
    )
    private val SINGLE_KANA = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o",
        'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so",
        'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no",
        'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo",
        'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro",
        'ワ' to "wa", 'ヲ' to "o", 'ン' to "n",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go",
        'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'ダ' to "da", 'ヂ' to "ji", 'ヅ' to "zu", 'デ' to "de", 'ド' to "do",
        'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po",
        'ヴ' to "vu", 'ァ' to "a", 'ィ' to "i", 'ゥ' to "u", 'ェ' to "e", 'ォ' to "o",
        'ャ' to "ya", 'ュ' to "yu", 'ョ' to "yo"
    )
    // --- KOREAN HANGUL (Revised Romanization) ---
    private val KR_INITIAL = arrayOf(
        "g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h"
    )
    private val KR_MEDIAL = arrayOf(
        "a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo",
        "u", "wo", "we", "wi", "yu", "eu", "ui", "i"
    )
    private val KR_FINAL = arrayOf(
        "", "k", "k", "k", "n", "n", "n", "t", "l", "l", "l", "l", "l", "l", "l", "l",
        "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t"
    )
    private fun romanizeHangul(text: String): String {
        val sb = StringBuilder(text.length * 2)
        for (ch in text) {
            val code = ch.code
            if (code in 0xAC00..0xD7A3) {
                val base = code - 0xAC00
                val init = base / (21 * 28)
                val med = (base % (21 * 28)) / 28
                val fin = base % 28
                sb.append(KR_INITIAL[init]).append(KR_MEDIAL[med]).append(KR_FINAL[fin])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
    // --- HINDI / DEVANAGARI ---
    private val DEV_VOWELS = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
        'ऋ' to "ri", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au"
    )
    private val DEV_MATRAS = mapOf(
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au"
    )
    private val DEV_CONSONANTS = mapOf(
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "ng",
        'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "ny",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n",
        'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "ph", 'ब' to "b", 'भ' to "bh", 'म' to "m",
        'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h", 'ळ' to "l"
    )
    private fun romanizeDevanagari(text: String): String {
        val sb = StringBuilder(text.length * 2)
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            val cons = DEV_CONSONANTS[ch]
            if (cons != null) {
                sb.append(cons)
                val next = text.getOrNull(i + 1)
                when {
                    next == '्' -> i++ // halant suppresses inherent 'a'
                    next != null && DEV_MATRAS.containsKey(next) -> {
                        sb.append(DEV_MATRAS[next])
                        i++
                    }
                    next != null && (DEV_CONSONANTS.containsKey(next) || next == 'ं' || next == 'ँ') -> {
                        sb.append('a')
                    }
                }
            } else {
                sb.append(
                    when (ch) {
                        'ं', 'ँ' -> "n"
                        'ः' -> "h"
                        '।' -> "."
                        else -> DEV_VOWELS[ch] ?: ch.toString()
                    }
                )
            }
            i++
        }
        return sb.toString()
    }
    // --- PUNJABI / GURMUKHI (strictly single-codepoint Char keys + nukta combinator) ---
    private val GUR_VOWELS = mapOf(
        'ਅ' to "a", 'ਆ' to "aa", 'ਇ' to "i", 'ਈ' to "ee",
        'ਉ' to "u", 'ਊ' to "oo", 'ਏ' to "e", 'ਐ' to "ai",
        'ਓ' to "o", 'ਔ' to "au"
    )
    private val GUR_MATRAS = mapOf(
        'ਾ' to "aa", 'ਿ' to "i", 'ੀ' to "ee", 'ੁ' to "u",
        'ੂ' to "oo", 'ੇ' to "e", 'ੈ' to "ai", 'ੋ' to "o",
        'ੌ' to "au"
    )
    private val GUR_CONSONANTS = mapOf(
        'ਕ' to "k", 'ਖ' to "kh", 'ਗ' to "g", 'ਘ' to "gh", 'ਙ' to "ng",
        'ਚ' to "ch", 'ਛ' to "chh", 'ਜ' to "j", 'ਝ' to "jh", 'ਞ' to "ny",
        'ਟ' to "t", 'ਠ' to "th", 'ਡ' to "d", 'ਢ' to "dh", 'ਣ' to "n",
        'ਤ' to "t", 'ਥ' to "th", 'ਦ' to "d", 'ਧ' to "dh", 'ਨ' to "n",
        'ਪ' to "p", 'ਫ' to "ph", 'ਬ' to "b", 'ਭ' to "bh", 'ਮ' to "m",
        'ਯ' to "y", 'ਰ' to "r", 'ਲ' to "l", 'ਵ' to "v", 'ੜ' to "r",
        'ਸ' to "s", 'ਹ' to "h",
        'ਸ਼' to "sh", 'ਖ਼' to "kh", 'ਗ਼' to "gh", 'ਜ਼' to "z", 'ਫ਼' to "f", 'ਲ਼' to "l"
    )
    private fun romanizeGurmukhi(text: String): String {
        val sb = StringBuilder(text.length * 2)
        var i = 0
        var geminateNext = false
        while (i < text.length) {
            val ch = text[i]
            if (ch == 'ੱ') { // Addak doubles next consonant
                geminateNext = true
                i++
                continue
            }
            val nextCh = text.getOrNull(i + 1)
            val nuktaCons = if (nextCh == '਼') {
                when (ch) {
                    'ਸ' -> "sh"
                    'ਖ' -> "kh"
                    'ਗ' -> "gh"
                    'ਜ' -> "z"
                    'ਫ' -> "f"
                    'ਲ' -> "l"
                    else -> null
                }
            } else null
            val cons = nuktaCons ?: GUR_CONSONANTS[ch]
            if (cons != null) {
                if (nuktaCons != null) i++
                if (geminateNext && cons.isNotEmpty()) {
                    sb.append(cons[0])
                    geminateNext = false
                }
                sb.append(cons)
                val after = text.getOrNull(i + 1)
                when {
                    after == '੍' -> i++
                    after != null && GUR_MATRAS.containsKey(after) -> {
                        sb.append(GUR_MATRAS[after])
                        i++
                    }
                    after != null && (GUR_CONSONANTS.containsKey(after) || after == 'ੰ' || after == 'ਂ' || after == 'ੱ') -> {
                        sb.append('a')
                    }
                }
            } else {
                geminateNext = false
                sb.append(
                    when (ch) {
                        'ੰ', 'ਂ' -> "n"
                        '।' -> "."
                        'ੲ', 'ੳ' -> ""
                        else -> GUR_VOWELS[ch] ?: GUR_MATRAS[ch] ?: ch.toString()
                    }
                )
            }
            i++
        }
        return sb.toString()
    }
    // --- CYRILLIC ---
    private val CYR_MAP = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "yo",
        'ж' to "zh", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k", 'л' to "l", 'м' to "m",
        'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u",
        'ф' to "f", 'х' to "kh", 'ц' to "ts", 'ч' to "ch", 'ш' to "sh", 'щ' to "shch",
        'ъ' to "", 'ы' to "y", 'ь' to "", 'э' to "e", 'ю' to "yu", 'я' to "ya"
    )
    private fun romanizeCyrillic(text: String): String {
        val sb = StringBuilder(text.length * 2)
        for (ch in text) {
            val lower = ch.lowercaseChar()
            val mapped = CYR_MAP[lower]
            if (mapped != null) {
                sb.append(if (ch.isUpperCase() && mapped.isNotEmpty()) mapped.replaceFirstChar { it.uppercase() 
} else mapped)
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
