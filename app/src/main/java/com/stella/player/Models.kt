package com.stella.player
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
data class Track(
    val id: String,
    val fileName: String,
    val audioPath: String,
    val artworkPath: String? = null,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String = "Unknown",
    val trackNumber: Int = 0,
    val releaseYear: Int = 0,
    val lyrics: String = "",
    val lyricsProvider: String = "",
    val credits: String = "",
    val animatedCoverUrl: String? = null,
    val format: String = "AUDIO",
    val size: Long = 0L,
    val durationMs: Long = 0L,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayed: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val bpm: Float = 0f,
    val energy: Float = 0f
)
data class QueueEntry(
    val uid: Long,
    val trackId: String
)
data class LyricWord(
    val timeMs: Long,
    val text: String,
    val endTimeMs: Long = 0L,
    val trailingSpace: Boolean = true,
    val romanizedText: String? = null
)
data class LyricLine(
    val timeMs: Long?,
    val endTimeMs: Long? = null,
    val text: String,
    val index: Int,
    val words: List<LyricWord> = emptyList(),
    val agentId: String? = null,
    val isDuet: Boolean = false,
    val isCentered: Boolean = false,
    val isBackground: Boolean = false,
    val isInstrumentalGap: Boolean = false,
    val romanizedText: String? = null,
    val translatedText: String? = null
)
data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val activeLyricIndex: Int = -1,
    val updatedAtElapsedMs: Long = 0L
) {
    val fraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
enum class ThemeMode(val key: String, val label: String) {
    AUTO("auto", "Auto"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");
    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}
enum class HomeBgMode(val key: String, val label: String) {
    AMBIENT("ambient", "Ambient Glow"),
    OLED("oled", "OLED Black"),
    GRADIENT("gradient", "Dark Gradient"),
    BLUR("blur", "Blurred Art"),
    FLUID("fluid", "Live Fluid");
    companion object {
        fun fromKey(key: String?, fallback: HomeBgMode = AMBIENT): HomeBgMode =
            entries.firstOrNull { it.key == key } ?: fallback
    }
}
enum class PlayerAppearance(val key: String, val label: String) {
    CLASSIC("classic", "Classic"),
    CO17_LOCKSCREEN("co17_lockscreen", "CO17 Lockscreen");
    companion object {
        fun fromKey(key: String?): PlayerAppearance =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}
enum class ProgressBarStyle(val key: String, val label: String) {
    CLASSIC("classic", "Comet Trail"),
    WAVY("wavy", "Wavy"),
    WAVEFORM("waveform", "Waveform");
    companion object {
        fun fromKey(key: String?): ProgressBarStyle = when (key) {
            "wavy" -> WAVY
            "waveform", "visualizer" -> WAVEFORM
            else -> CLASSIC
        }
    }
}
enum class InstrumentalStyle(val key: String, val label: String) {
    DOTS("dots", "Dots"),
    BAR("bar", "Loading Bar"),
    RIBBON("ribbon", "Ribbon Bar");
    companion object {
        fun fromKey(key: String?): InstrumentalStyle = entries.firstOrNull { it.key == key } ?: DOTS
    }
}
enum class MixMood(val key: String, val defaultLabel: String) {
    FAMILIAR("familiar", "Familiar"),
    DISCOVER("discover", "Discover"),
    PARTY("party", "Party"),
    ROMANCE("romance", "Romance"),
    PUMP_UP("pump_up", "Pump Up"),
    WORKOUT("workout", "Workout"),
    LANGUAGE("language", "Language")
}
data class MixState(
    val active: Boolean = false,
    val seedTrackId: String? = null,
    val selectedMood: MixMood? = null,
    val dynamicLanguageKey: String = "similar",
    val dynamicLanguageLabel: String = "Similar",
    val bottomQueue: List<QueueEntry> = emptyList(),
    val untouchedMoodLists: Map<String, List<String>> = emptyMap()
)
val EQ_BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
val DEFAULT_CUSTOM_EQ_BANDS = listOf(0f, 0f, 0f, 0f, 0f)
enum class EqPreset(val key: String, val label: String, val lowDb: Float, val midDb: Float, val highDb: Float) {
    FLAT("flat", "Flat", 0f, 0f, 0f),
    BASS("bass", "Bass Boost", 6f, 0f, -1f),
    VOCAL("vocal", "Vocal", -2f, 4.5f, 2f),
    BRIGHT("bright", "Bright", -1f, 1.5f, 5.5f),
    WARM("warm", "Warm", 3.5f, 1.5f, -2.5f),
    CUSTOM("custom", "Custom", 0f, 0f, 0f);
    companion object {
        fun fromKey(key: String?): EqPreset = entries.firstOrNull { it.key == key } ?: FLAT
    }
}
enum class LyricsProviderId(
    val key: String,
    val label: String,
    val tierNote: String,
    val defaultEnabled: Boolean = true,
    val requiresAuth: Boolean = false
) {
    AUTO("auto", "Auto (Best Match)", "Ranked waterfall"),
    APPLE_MUSIC("apple_music", "Apple Music", "Apple TTML"),
    BLYRICS("blyrics", "Better Lyrics (bLyrics)", "Syllable TTML"),
    LYRICSPLUS("lyricsplus", "LyricsPlus", "Multi-source TTML"),
    YOUTUBE_MUSIC("ytmusic", "YouTube Music", "YTM Lyrics"),
    AMLL("amll", "AMLL", "Community TTML"),
    QQ("qq", "QQ Music", "Word QRC"),
    NETEASE("netease", "NetEase", "Word YRC"),
    KUGOU("kugou", "KuGou", "Word KRC"),
    PETITLYRICS("petitlyrics", "PetitLyrics", "Japanese Sync"),
    LRCLIB("lrclib", "LRCLIB", "Line-synced"),
    MUSIXMATCH("musixmatch", "Musixmatch", "Synced Lyrics"),
    SODA("soda", "Soda (Luna)", "Synced Lyrics"),
    YOUTUBE_CAPTIONS("yt_captions", "YouTube Captions (Auto) *", "Auto-captions", defaultEnabled = false),
    KUWO("kuwo", "Kuwo", "Synced Lyrics"),
    SPICY_LYRICS("spicy", "Spicy Lyrics", "Syllable / Word"),
    LRCRED("lrcred", "lrc.red (LrcRed)", "TTML / LRC"),
    UNISON("unison", "Unison", "Syllable / Word / Line"),
    SIMPMUSIC("simpmusic", "SimpMusic", "RichSync / LRC"),
    LUNABEAT("lunabeat", "LunaBeat", "Synced Lyrics"),
    LYRICIFY("lyricify", "Lyricify", "Syllable / Line"),
    SPOTIFY("spotify", "Spotify *", "Requires account cookie", defaultEnabled = false, requiresAuth = true),
    DEEZER("deezer", "Deezer *", "Requires account cookie", defaultEnabled = false, requiresAuth = true),
    GENIUS("genius", "Genius", "Plain lyrics backup"),
    QUICKLRC("quicklrc", "QuickLRC *", "Requires API key", defaultEnabled = false, requiresAuth = true);
    companion object {
        fun fromKey(key: String?): LyricsProviderId = entries.firstOrNull { it.key == key } ?: AUTO
    }
}
val DEFAULT_DISABLED_LYRICS_PROVIDERS: Set<String> =
    LyricsProviderId.entries.filter { it != LyricsProviderId.AUTO && !it.defaultEnabled }.map { it.key }.toSet()
enum class SettingsCategory(val label: String) {
    ROOT("Settings"),
    LIBRARY("Library & Storage"),
    APPEARANCE("Appearance & Player"),
    NAVIGATION("Mini Player & Nav Bar"),
    LYRICS("Lyrics"),
    AUDIO("Audio Engine")
}
enum class PlayMode {
    OFF,
    LOOP_ALL,
    LOOP_ONE,
    SHUFFLE
}
enum class SubTab(val label: String) {
    TRACKS("Tracks"),
    FAVORITES("Favorites"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres")
}
enum class LrcFilter {
    ALL,
    HAS,
    NO
}
enum class SortMode(val label: String) {
    DATE_ADDED("Date Added"),
    NEWLY_RELEASED("Newly Released"),
    MOST_LISTENED("Most Listened"),
    RECENTLY_PLAYED("Recently Played"),
    A_Z("A-Z"),
    Z_A("Z-A"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DURATION("Duration")
}
enum class OverlayPage {
    NONE,
    PLAYER,
    LYRICS,
    QUEUE
}
enum class DrillType {
    ALBUM,
    ARTIST,
    GENRE
}
data class DrillGroup(
    val type: DrillType,
    val name: String
) {
    val isAlbum: Boolean get() = type == DrillType.ALBUM
    val isArtist: Boolean get() = type == DrillType.ARTIST
    val isGenre: Boolean get() = type == DrillType.GENRE
    companion object {
        fun album(name: String) = DrillGroup(DrillType.ALBUM, name)
        fun artist(name: String) = DrillGroup(DrillType.ARTIST, name)
        fun genre(name: String) = DrillGroup(DrillType.GENRE, name)
    }
}
data class ArtistProfileData(
    val name: String,
    val imagePath: String? = null,
    val bio: String? = null
)
data class AlbumWikiData(
    val album: String,
    val summary: String? = null,
    val releaseYear: Int? = null
)
data class FilterState(
    val lrc: LrcFilter = LrcFilter.ALL,
    val favOnly: Boolean = false,
    val format: String = "all"
) {
    val hasActiveFilters: Boolean
        get() = lrc != LrcFilter.ALL || favOnly || format != "all"
}
data class AppSettings(
    val liteMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val homeBg: HomeBgMode = HomeBgMode.OLED,
    val playerBg: HomeBgMode = HomeBgMode.FLUID,
    val playerAppearance: PlayerAppearance = PlayerAppearance.CLASSIC,
    val fluidBlur: Float = 1.0f,
    val progressBarStyle: ProgressBarStyle = ProgressBarStyle.CLASSIC,
    val seekbarLiveVisualizer: Boolean = true,
    val instrumentalLiveVisualizer: Boolean = true,
    val accentMode: String = "auto",
    val appAccentMode: String = "material_you",
    val playerAccentMode: String = "album",
    val inlinePlayerLyrics: Boolean = true,
    val animatedCovers: Boolean = true,
    val preferredLyricsProvider: String = "auto",
    val disabledLyricsProviders: Set<String> = DEFAULT_DISABLED_LYRICS_PROVIDERS,
    val instrumentalStyle: InstrumentalStyle = InstrumentalStyle.DOTS,
    val lyricScale: Float = 1.2f,
    val springLyrics: Boolean = true,
    val glowingLyrics: Boolean = true,
    val blurUnplayedLyrics: Boolean = true,
    val enlargeActiveLyric: Boolean = true,
    val wordByWordLyrics: Boolean = true,
    val separateBgVocals: Boolean = true,
    val romanizeLyrics: Boolean = false,
    val translateLyrics: Boolean = false,
    val autoFetchLyrics: Boolean = false,
    val showVolume: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val preservePitch: Boolean = true,
    val crossfadeSec: Int = 0,
    val resumeLast: Boolean = true,
    val eqPreset: EqPreset = EqPreset.FLAT,
    val customEqBands: List<Float> = DEFAULT_CUSTOM_EQ_BANDS,
    val autoMixEnabled: Boolean = false,
    // Mini Player & Navigation Bar Customization (v6.0)
    val miniPlayerBlur: Float = 0.72f,
    val miniPlayerHeightDp: Int = 64,
    val miniPlayerCornerDp: Int = 32,
    val miniPlayerWidthScale: Float = 0.94f,
    val miniPlayerMerged: Boolean = false,
    val navBarBlur: Float = 0.78f,
    val navBarHeightDp: Int = 72,
    val navBarCornerDp: Int = 32,
    val navBarWidthScale: Float = 0.94f,
    val navBarMerged: Boolean = false,
    val miniPlayerOnRight: Boolean = false,
    val hasCompletedOnboarding: Boolean = false
)
data class ExtractedPalette(
    val accentColor: Color = Color.White,
    val artBgColor: Color = Color(30, 32, 44),
    val fluidColors: List<Color> = DEFAULT_FLUID_COLORS
)
data class BulkLoaderState(
    val active: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val trackTitle: String = ""
)
data class SleepTimerState(
    val selectedOption: String = "0",
    val badgeText: String? = null,
    val endAtMs: Long? = null,
    val endOfTrack: Boolean = false
)
data class PlayerUiState(
    val isLoadingLibrary: Boolean = true,
    val isFetchingLyrics: Boolean = false,
    val isTranslatingLyrics: Boolean = false,
    val isEnrichingMetadata: Boolean = false,
    val playlist: List<Track> = emptyList(),
    val queue: List<QueueEntry> = emptyList(),
    val queuePos: Int = -1,
    val mixState: MixState = MixState(),
    val currentTrackId: String? = null,
    val currentArtwork: ImageBitmap? = null,
    val currentBlurredArtwork: ImageBitmap? = null,
    val artworkRevision: Int = 0,
    val isPlaying: Boolean = false,
    val playMode: PlayMode = PlayMode.OFF,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val syncedLyrics: List<LyricLine> = emptyList(),
    val activeLyricsProviderLabel: String = "",
    val bottomTab: Int = 0, // 0 = Home, 1 = Library, 2 = Settings
    val settingsCategory: SettingsCategory = SettingsCategory.ROOT,
    val overlayPage: OverlayPage = OverlayPage.NONE,
    val landscapeLyricsOpen: Boolean = false,
    val subTab: SubTab = SubTab.TRACKS,
    val drillGroup: DrillGroup? = null,
    val searchQuery: String = "",
    val filters: FilterState = FilterState(),
    val showFilterPopover: Boolean = false,
    val sortMode: SortMode = SortMode.DATE_ADDED,
    val settings: AppSettings = AppSettings(),
    val palette: ExtractedPalette = ExtractedPalette(),
    val sleepTimer: SleepTimerState = SleepTimerState(),
    val bulkLoader: BulkLoaderState = BulkLoaderState(),
    val toastMessage: String? = null,
    val menuTrackId: String? = null,
    val pendingMenuActionTrackId: String? = null,
    val editingTrack: Track? = null,
    val creditsTrack: Track? = null,
    val showPlayerTitleMenu: Boolean = false,
    val showLyricsMenu: Boolean = false,
    val confirmDeleteTrack: Track? = null,
    val confirmClearAll: Boolean = false,
    val artistProfiles: Map<String, ArtistProfileData> = emptyMap(),
    val albumWikis: Map<String, AlbumWikiData> = emptyMap(),
    val materialYouDark: Color? = null,
    val materialYouLight: Color? = null,
    val isDarkThemeActive: Boolean = true
) {
    val currentTrack: Track?
        get() = playlist.firstOrNull { it.id == currentTrackId }
    val menuTrack: Track?
        get() = playlist.firstOrNull { it.id == menuTrackId }
    // App-wide accent: NEVER changes when the playing song or player accent changes!
    val effectiveAppAccent: Color
        get() = when (settings.appAccentMode) {
            "material_you" -> (if (isDarkThemeActive) materialYouDark else materialYouLight) ?: Color(0xFF38BDF8)
            "#ffffff", "#FFFFFF" -> if (isDarkThemeActive) Color.White else Color(0xFF1A1D28)
            else -> parseHexColor(settings.appAccentMode)
        }
    // Player-only accent: either follows album cover, matches app accent, Material You, or custom hex!
    val effectivePlayerAccent: Color
        get() = when (settings.playerAccentMode) {
            "album", "auto" -> palette.accentColor
            "app" -> effectiveAppAccent
            "material_you" -> materialYouDark ?: Color(0xFF38BDF8)
            else -> parseHexColor(settings.playerAccentMode)
        }
    // Default alias used across Home / Library / Settings -> always locked to App Accent!
    val effectiveAccent: Color
        get() = effectiveAppAccent
    val availableFormats: List<String>
        get() = playlist.map { it.format }.distinct().sorted()
    val totalPlayCount: Int
        get() = playlist.sumOf { it.playCount }
    val favoriteCount: Int
        get() = playlist.count { it.isFavorite }
    val lyricsCoverageCount: Int
        get() = playlist.count { it.lyrics.isNotBlank() }
    val topPlayedTracks: List<Track>
        get() = playlist.filter { it.playCount > 0 }.sortedByDescending { it.playCount }.take(10)
    val recentlyPlayedTracks: List<Track>
        get() = playlist.filter { it.lastPlayed > 0L }.sortedByDescending { it.lastPlayed }.take(10)
    val recentlyAddedTracks: List<Track>
        get() = playlist.sortedByDescending { it.addedAt }.take(10)
    val storageStatsLabel: String
        get() {
            val totalBytes = playlist.sumOf { it.size }
            val mb = totalBytes.toDouble() / (1024.0 * 1024.0)
            val sizeText = if (mb >= 1024.0) {
                String.format("%.2f GB", mb / 1024.0)
            } else {
                String.format("%.1f MB", mb)
            }
            val trackWord = if (playlist.size == 1) "track" else "tracks"
            return "$sizeText (${playlist.size} $trackWord)"
        }
    fun filteredTracks(): List<Track> {
        var list = playlist
        if (subTab == SubTab.FAVORITES || filters.favOnly) {
            list = list.filter { it.isFavorite }
        }
        drillGroup?.let { group ->
            list = when (group.type) {
                DrillType.ALBUM -> list.filter { it.album.equals(group.name, ignoreCase = true) }
                DrillType.ARTIST -> list.filter { track ->
                    splitArtists(track.artist).any { it.equals(group.name, ignoreCase = true) }
                }
                DrillType.GENRE -> list.filter {
                    val g = it.genre.ifBlank { "Unknown" }
                    g.equals(group.name, ignoreCase = true)
                }
            }
        }
        when (filters.lrc) {
            LrcFilter.HAS -> list = list.filter { it.lyrics.isNotBlank() }
            LrcFilter.NO -> list = list.filter { it.lyrics.isBlank() }
            LrcFilter.ALL -> Unit
        }
        if (filters.format != "all") {
            list = list.filter { it.format == filters.format }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isNotEmpty()) {
            list = list.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.genre.lowercase().contains(q)
            }
        }
        // Real album tracklist order inside Album drill-down when default sort is active
        if (drillGroup?.type == DrillType.ALBUM && sortMode == SortMode.DATE_ADDED) {
            return list.sortedWith(
                compareBy<Track> { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
        }
        return when (sortMode) {
            SortMode.DATE_ADDED -> list.sortedByDescending { it.addedAt }
            SortMode.NEWLY_RELEASED -> list.sortedWith(
                compareByDescending<Track> { it.releaseYear }
                    .thenByDescending { it.addedAt }
            )
            SortMode.MOST_LISTENED -> list.sortedWith(
                compareByDescending<Track> { it.playCount }
                    .thenByDescending { it.lastPlayed }
            )
            SortMode.RECENTLY_PLAYED -> list.sortedByDescending { it.lastPlayed }
            SortMode.A_Z -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            SortMode.Z_A -> list.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.title })
            SortMode.ARTIST -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.artist })
            SortMode.ALBUM -> list.sortedWith(
                compareBy<Track, String>(String.CASE_INSENSITIVE_ORDER) { it.album }
                    .thenBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
            )
            SortMode.DURATION -> list.sortedByDescending { it.durationMs }
        }
    }
}
val DEFAULT_FLUID_COLORS = listOf(
    Color(0xFFFF2A6D),
    Color(0xFF7B2CBF),
    Color(0xFF05D9E8),
    Color(0xFFFFBE0B)
)
val ACCENT_SWATCHES = listOf(
    "#ff4d7d",
    "#38bdf8",
    "#a855f7",
    "#22c55e",
    "#f59e0b"
)
fun formatTimeMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return "%d:%02d".format(minutes, seconds)
}
fun parseHexColor(hex: String): Color {
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val parsed = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or parsed)
            8 -> Color(parsed)
            else -> Color(0xFF38BDF8)
        }
    } catch (_: Exception) {
        Color(0xFF38BDF8)
    }
}
fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}
// =========================================================
// SMART ARTIST SPLITTER ("&", ",", ";", "feat.", "ft.", "featuring")
// =========================================================
private val ARTIST_SPLIT_REGEX = Regex(
    """(?:\s*,\s*|\s*;\s*|\s+&\s+|\s*/\s*|\s+(?:feat\.?|ft\.?|featuring|with)\s+)""",
    RegexOption.IGNORE_CASE
)
private val ARTIST_PAREN_FEAT_REGEX = Regex("""\((?:feat\.?|ft\.?|featuring)\s+([^)]+)\)""", RegexOption.IGNORE_CASE)
fun splitArtists(raw: String): List<String> {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return listOf("Unknown Artist")
    val extracted = mutableListOf<String>()
    val parenMatches = ARTIST_PAREN_FEAT_REGEX.findAll(trimmed).toList()
    var base = trimmed
    for (pm in parenMatches) {
        extracted.add(pm.groupValues[1])
        base = base.replace(pm.value, " ")
    }
    val parts = (listOf(base) + extracted)
        .flatMap { it.split(ARTIST_SPLIT_REGEX) }
        .map { it.trim().trim('&', ',', ';') }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
    return if (parts.isEmpty()) listOf(trimmed) else parts
}
fun releaseTypeLabel(trackCount: Int): String {
    return when {
        trackCount <= 1 -> "Single"
        trackCount <= 6 -> "EP"
        else -> "Album"
    }
}
data class TrackLanguageInfo(
    val key: String,
    val label: String
)
fun detectTrackLanguageInfo(track: Track): TrackLanguageInfo {
    val genre = track.genre.trim().lowercase()
    val meta = "${track.title} ${track.artist} ${track.album} ${track.genre}".lowercase()
    val sampleText = "${track.title} ${track.artist} ${track.lyrics.take(360)}"
    val hasKana = sampleText.any { it.code in 0x3040..0x30FF }
    val hasCjk = sampleText.any { it.code in 0x4E00..0x9FFF }
    val hasHangul = sampleText.any { it.code in 0xAC00..0xD7A3 }
    val hasDevanagari = sampleText.any { it.code in 0x0900..0x097F }
    val hasCyrillic = sampleText.any { it.code in 0x0400..0x04FF }
    val hasArabic = sampleText.any { it.code in 0x0600..0x06FF }
    val jpopArtistsOrHints = listOf(
        "j-pop", "jpop", "j-rock", "jrock", "anime", "vocaloid", "utaite",
        "ado", "yoasobi", "kanaria", "kenshi yonezu", "eve", "vaundy", "fujii kaze",
        "king gnu", "mrs. green apple", "natori", "imase", "zutto", "yorushika", "lisa", "aimer", "tuki"
    )
    val hindiHints = listOf(
        "hindi", "bollywood", "indian", "desi", "tollywood", "filmi", "sufi",
        "arijit", "shashwat", "pritam", "vishal", "shekhar", "sachin-jigar", "a.r. rahman",
        "shreya ghoshal", "sunidhi", "atif aslam", "sonu nigam", "dhurandhar", "ishq",
        "dil", "pyaar", "pyar", "mohabbat", "naal", "sajana", "teri", "mera", "mere", "hum", "tum",
        "vande", "gehra", "karo", "swagat", "lagda", "nachna", "jaana", "zindagi", "kabhi"
    )
    val punjabiHints = listOf(
        "punjabi", "bhangra", "diljit", "ap dhillon", "sidhu", "karan aujla", "shubh", "guru randhawa", "badshah", "honey singh"
    )
    val kpopHints = listOf(
        "k-pop", "kpop", "korean", "bts", "blackpink", "twice", "newjeans", "stray kids", "seventeen", "aespa", "ive", "le sserafim"
    )
    val spanishHints = listOf("latin", "reggaeton", "spanish", "urbano", "bad bunny", "karol g", "shakira", "j balvin")
    return when {
        hasKana || jpopArtistsOrHints.any { meta.contains(it) } || (hasCjk && genre.contains("japan")) ->
            TrackLanguageInfo("jpop", "J-Pop")
        hasHangul || kpopHints.any { meta.contains(it) } ->
            TrackLanguageInfo("kpop", "K-Pop")
        punjabiHints.any { meta.contains(it) } ->
            TrackLanguageInfo("punjabi", "Punjabi")
        hasDevanagari || hindiHints.any { meta.contains(it) } ->
            TrackLanguageInfo("hindi", "Hindi")
        hasCjk ->
            TrackLanguageInfo("cpop", "C-Pop")
        spanishHints.any { meta.contains(it) } ->
            TrackLanguageInfo("latin", "Latin")
        hasCyrillic ->
            TrackLanguageInfo("russian", "Russian")
        hasArabic ->
            TrackLanguageInfo("arabic", "Arabic")
        genre.isNotBlank() && genre != "unknown" -> {
            val nice = track.genre.trim().split(" ").joinToString(" ") { w ->
                w.replaceFirstChar { it.uppercase() }
            }
            TrackLanguageInfo("genre_${genre.replace(Regex("[^a-z0-9]"), "")}", nice)
        }
        else -> TrackLanguageInfo("english", "English")
    }
}
// =========================================================
// UNIFIED LYRICS PARSER (MORPHE-STYLE TTML + ENHANCED LRC + TRUE BG ROWS + DUET/CENTER + GAP DOTS)
// =========================================================
private val LRC_LINE_REGEX = Regex("""^\[(\d{1,2}):(\d{2}(?:\.\d{1,3})?)\](.*)""")
private val LRC_META_REGEX = Regex("""^\[([a-zA-Z]+):(.*)\]$""")
private val ENHANCED_WORD_REGEX = Regex("""<(\d{1,2}):(\d{2}(?:\.\d{1,3})?)>([^<]*)""")
private val DUET_PREFIX_REGEX = Regex("""^(v\d+|F|M|D|G|ALL|BOTH)\s*:\s*(.*)$""", RegexOption.IGNORE_CASE)
private val BG_VOCAL_REGEX = Regex("""\(([^()]{1,80})\)""")
private val NON_SUNG_BRACKET_REGEX = Regex(
    """(?i)^\s*(?:x\s*\d+|\d+\s*x|repeat|chorus|verse|pre\s*chorus|post\
s*chorus|intro|outro|bridge|instrumental)\s*$"""
)
private const val INSTRUMENTAL_GAP_MIN_MS = 4_500L
private fun parseTtmlTimeMs(raw: String?): Long? {
    if (raw.isNullOrBlank()) return null
    val s = raw.trim()
    if (s.endsWith("ms")) return s.removeSuffix("ms").toDoubleOrNull()?.toLong()
    if (s.endsWith("s")) return s.removeSuffix("s").toDoubleOrNull()?.let { (it * 1000.0).toLong() }
    val parts = s.split(":")
    return try {
        when (parts.size) {
            1 -> (parts[0].toDouble() * 1000.0).toLong()
            2 -> (parts[0].toLong() * 60_000L) + (parts[1].toDouble() * 1000.0).toLong()
            3 -> (parts[0].toLong() * 3_600_000L) + (parts[1].toLong() * 60_000L) + (parts[2].toDouble() * 1000.0).toLong()
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}
private fun isCenteredAgentId(agentId: String?, groupAgents: Set<String> = emptySet()): Boolean {
    if (agentId.isNullOrBlank()) return false
    val norm = agentId.trim().lowercase()
    if (norm == "v1000" || norm == "v2000" || norm == "g" || norm == "all" || norm == "both" || norm == "group") {
        return true
    }
    return groupAgents.any { it.equals(norm, ignoreCase = true) }
}
private fun isAgentDuet(agentId: String?, primaryAgent: String?, groupAgents: Set<String> = emptySet()): Boolean {
    if (agentId.isNullOrBlank()) return false
    if (isCenteredAgentId(agentId, groupAgents)) return false
    val norm = agentId.trim().lowercase()
    if (norm == "f" || norm == "female") return true
    if (Regex("""^v\d{1,6}$""").matches(norm)) {
        val num = norm.substring(1).toIntOrNull() ?: 1
        return num > 0 && num % 2 == 0
    }
    return primaryAgent != null && !norm.equals(primaryAgent, ignoreCase = true)
}
private fun joinWords(words: List<LyricWord>): String {
    if (words.isEmpty()) return ""
    val sb = StringBuilder()
    words.forEachIndexed { idx, w ->
        sb.append(w.text)
        if (w.trailingSpace && idx < words.lastIndex) sb.append(' ')
    }
    return sb.toString().replace(Regex("""\s+"""), " ").trim()
}
private fun parseTtml(ttml: String): List<LyricLine> {
    val result = mutableListOf<LyricLine>()
    try {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(ttml))
        var inP = false
        var pBegin: Long? = null
        var pEnd: Long? = null
        var pAgent: String? = null
        var primaryAgent: String? = null
        val groupAgents = mutableSetOf<String>()
        val mainWords = mutableListOf<LyricWord>()
        val bgWords = mutableListOf<LyricWord>()
        val plainBuf = StringBuilder()
        val bgPlainBuf = StringBuilder()
        val transBuf = StringBuilder()
        val romanBuf = StringBuilder()
        var bgBegin: Long? = null
        var bgEnd: Long? = null
        var bgDepth = 0
        var transDepth = 0
        var romanDepth = 0
        var spanDepth = 0
        var curSpanBegin: Long? = null
        var curSpanEnd: Long? = null
        var curSpanInBg = false
        val curSpanBuf = StringBuilder()
        fun getAttr(name: String): String? {
            for (i in 0 until parser.attributeCount) {
                val aName = parser.getAttributeName(i)
                if (aName == name || aName.endsWith(":$name")) {
                    return parser.getAttributeValue(i)
                }
            }
            return null
        }
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    if (tag == "agent" || tag.endsWith(":agent")) {
                        val aId = getAttr("id")?.trim()?.takeIf { it.isNotEmpty() }
                        val aType = getAttr("type")?.trim()?.lowercase().orEmpty()
                        if (aId != null && (aType == "group" || aType == "other")) {
                            groupAgents.add(aId)
                        }
                    } else if (tag == "p" || tag.endsWith(":p")) {
                        inP = true
                        pBegin = parseTtmlTimeMs(getAttr("begin"))
                        pEnd = parseTtmlTimeMs(getAttr("end"))
                        pAgent = getAttr("agent")?.trim()?.takeIf { it.isNotEmpty() }
                        if (primaryAgent == null && pAgent != null && !isCenteredAgentId(pAgent, groupAgents)) {
                            primaryAgent = pAgent
                        }
                        mainWords.clear()
                        bgWords.clear()
                        plainBuf.setLength(0)
                        bgPlainBuf.setLength(0)
                        transBuf.setLength(0)
                        romanBuf.setLength(0)
                        bgBegin = null
                        bgEnd = null
                        bgDepth = 0
                        transDepth = 0
                        romanDepth = 0
                        spanDepth = 0
                    } else if (inP && (tag == "span" || tag.endsWith(":span"))) {
                        val role = getAttr("role")?.lowercase().orEmpty()
                        val b = parseTtmlTimeMs(getAttr("begin"))
                        val e = parseTtmlTimeMs(getAttr("end"))
                        when (role) {
                            "x-bg" -> {
                                bgDepth++
                                if (bgBegin == null) bgBegin = b
                                if (e != null) bgEnd = e
                            }
                            "x-translation" -> transDepth++
                            "x-roman" -> romanDepth++
                            else -> {
                                spanDepth++
                                if (b != null && transDepth == 0 && romanDepth == 0) {
                                    curSpanBegin = b
                                    curSpanEnd = e
                                    curSpanInBg = bgDepth > 0
                                    curSpanBuf.setLength(0)
                                }
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inP) {
                        val t = parser.text.orEmpty()
                        when {
                            transDepth > 0 -> transBuf.append(t)
                            romanDepth > 0 -> romanBuf.append(t)
                            curSpanBegin != null -> curSpanBuf.append(t)
                            bgDepth > 0 -> {
                                bgPlainBuf.append(t)
                                if (t.isBlank() && bgWords.isNotEmpty()) {
                                    val last = bgWords.last()
                                    if (!last.trailingSpace) bgWords[bgWords.lastIndex] = last.copy(trailingSpace = true)
                                }
                            }
                            else -> {
                                plainBuf.append(t)
                                if (t.isBlank() && mainWords.isNotEmpty()) {
                                    val last = mainWords.last()
                                    if (!last.trailingSpace) mainWords[mainWords.lastIndex] = last.copy(trailingSpace = true)
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name?.lowercase().orEmpty()
                    if (inP && (tag == "span" || tag.endsWith(":span"))) {
                        if (curSpanBegin != null) {
                            val rawWord = curSpanBuf.toString()
                            val hasTrailingSpace = rawWord.endsWith(" ") || rawWord.endsWith("\t")
                            val cleaned = if (curSpanInBg) {
                                rawWord.replace("(", "").replace(")", "").replace("（", "").replace("）", "").trim()
                            } else {
                                rawWord.trim()
                            }
                            if (cleaned.isNotEmpty()) {
                                val word = LyricWord(
                                    timeMs = curSpanBegin!!,
                                    text = cleaned,
                                    endTimeMs = curSpanEnd ?: 0L,
                                    trailingSpace = hasTrailingSpace
                                )
                                if (curSpanInBg) bgWords.add(word) else mainWords.add(word)
                            }
                            curSpanBegin = null
                            curSpanEnd = null
                            curSpanBuf.setLength(0)
                        }
                        when {
                            spanDepth > 0 -> spanDepth--
                            transDepth > 0 -> transDepth--
                            romanDepth > 0 -> romanDepth--
                            bgDepth > 0 -> bgDepth--
                        }
                    } else if (inP && (tag == "p" || tag.endsWith(":p"))) {
                        inP = false
                        val centered = isCenteredAgentId(pAgent, groupAgents)
                        val duet = !centered && isAgentDuet(pAgent, primaryAgent, groupAgents)
                        val mainText = if (mainWords.isNotEmpty()) {
                            joinWords(mainWords)
                        } else {
                            plainBuf.toString().replace(Regex("""\s+"""), " ").trim()
                        }
                        val bgTextRaw = if (bgWords.isNotEmpty()) {
                            joinWords(bgWords)
                        } else {
                            bgPlainBuf.toString().replace("(", "").replace(")", "").replace("（", "").replace("）", "").replace(Regex("""\s+"""), " ").trim()
                        }
                        val transText = transBuf.toString().replace(Regex("""\s+"""), " ").trim().takeIf { it.isNotEmpty() }
                        val romanText = romanBuf.toString().replace(Regex("""\s+"""), " ").trim().takeIf { it.isNotEmpty() }
                        val resolvedBgStart = bgWords.firstOrNull()?.timeMs ?: bgBegin
                        val resolvedBgEnd = bgWords.lastOrNull()?.endTimeMs?.takeIf { it > 0L } ?: bgEnd
                        if (mainText.isNotEmpty()) {
                            val lineStart = pBegin ?: mainWords.firstOrNull()?.timeMs
                            val lineEnd = pEnd ?: mainWords.lastOrNull()?.endTimeMs?.takeIf { it > 0L }
                            result.add(
                                LyricLine(
                                    timeMs = lineStart,
                                    endTimeMs = lineEnd,
                                    text = mainText,
                                    index = 0,
                                    words = mainWords.toList(),
                                    agentId = pAgent,
                                    isDuet = duet,
                                    isCentered = centered,
                                    isBackground = false,
                                    romanizedText = romanText,
                                    translatedText = transText
                                )
                            )
                        }
                        if (bgTextRaw.isNotEmpty()) {
                            val lineStart = resolvedBgStart ?: pBegin
                            val lineEnd = resolvedBgEnd ?: pEnd
                            result.add(
                                LyricLine(
                                    timeMs = lineStart,
                                    endTimeMs = lineEnd,
                                    text = "($bgTextRaw)",
                                    index = 0,
                                    words = bgWords.toList(),
                                    agentId = pAgent,
                                    isDuet = duet,
                                    isCentered = centered,
                                    isBackground = true
                                )
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
    } catch (_: Exception) {
        return emptyList()
    }
    return finalizeParsedLines(result)
}
private fun splitBgVocals(raw: String): Pair<String, String?> {
    val matches = BG_VOCAL_REGEX.findAll(raw).filter { !NON_SUNG_BRACKET_REGEX.matches(it.groupValues[1]) }.toList()
    if (matches.isEmpty()) return Pair(raw, null)
    var stripped = raw
    for (m in matches) {
        stripped = stripped.replace(m.value, "")
    }
    stripped = stripped.replace(Regex("""\s+"""), " ").trim()
    if (stripped.isEmpty()) return Pair(raw, null)
    val bg = matches.joinToString(" ") { "(${it.groupValues[1].trim()})" }
    return Pair(stripped, bg)
}
private fun finalizeParsedLines(rawList: List<LyricLine>): List<LyricLine> {
    if (rawList.isEmpty()) return emptyList()
    val withEnds = rawList.mapIndexed { i, line ->
        val nextMainTime = rawList.drop(i + 1).firstOrNull { !it.isBackground && it.timeMs != null }?.timeMs
        val fallbackEnd = line.timeMs?.let { it + 4_000L }
        val finalEnd = line.endTimeMs?.takeIf { line.timeMs == null || it > line.timeMs } ?: nextMainTime ?: fallbackEnd
        val fixedWords = line.words.mapIndexed { wi, w ->
            if (w.endTimeMs > w.timeMs) w
            else {
                val nextW = line.words.getOrNull(wi + 1)?.timeMs ?: finalEnd ?: (w.timeMs + 400L)
                w.copy(endTimeMs = nextW.coerceAtLeast(w.timeMs + 80L))
            }
        }
        line.copy(endTimeMs = finalEnd, words = fixedWords)
    }
    val withGaps = mutableListOf<LyricLine>()
    val firstTimed = withEnds.firstOrNull { it.timeMs != null }
    if (firstTimed?.timeMs != null && firstTimed.timeMs >= INSTRUMENTAL_GAP_MIN_MS) {
        withGaps.add(
            LyricLine(
                timeMs = 0L,
                endTimeMs = firstTimed.timeMs,
                text = "•••",
                index = 0,
                isInstrumentalGap = true
            )
        )
    }
    var lastMainEndMs: Long? = null
    for (line in withEnds) {
        val start = line.timeMs
        if (!line.isBackground && start != null && lastMainEndMs != null) {
            val gap = start - lastMainEndMs
            if (gap >= INSTRUMENTAL_GAP_MIN_MS) {
                withGaps.add(
                    LyricLine(
                        timeMs = lastMainEndMs,
                        endTimeMs = start,
                        text = "•••",
                        index = 0,
                        isInstrumentalGap = true
                    )
                )
            }
        }
        withGaps.add(line)
        if (!line.isBackground && start != null) {
            val wordEnd = line.words.lastOrNull()?.endTimeMs?.takeIf { it > start }
            val explicitEnd = line.endTimeMs?.takeIf { it > start && (it - start) <= 12_000L }
            lastMainEndMs = wordEnd ?: explicitEnd ?: (start + 3_500L)
        }
    }
    return withGaps.mapIndexed { idx, line -> line.copy(index = idx) }
}
fun parseLrc(text: String): List<LyricLine> {
    if (text.isBlank()) return emptyList()
    val trimmedHead = text.trimStart()
    if (trimmedHead.startsWith("<") && (trimmedHead.contains("<tt", ignoreCase = true) || trimmedHead.contains("<p ", ignoreCase = true))) {
        val parsedTtml = parseTtml(trimmedHead)
        if (parsedTtml.isNotEmpty()) return parsedTtml
    }
    val rawList = mutableListOf<LyricLine>()
    val lines = text.split(Regex("""\r?\n"""))
    var primaryAgent: String? = null
    for (raw in lines) {
        val trimmed = raw.trim()
        val match = LRC_LINE_REGEX.find(trimmed)
        if (match != null) {
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toDoubleOrNull() ?: 0.0
            val timeMs = (min * 60_000L) + (sec * 1000.0).toLong()
            var body = match.groupValues[3].trim()
            var agentId: String? = null
            val duetMatch = DUET_PREFIX_REGEX.find(body)
            if (duetMatch != null) {
                agentId = duetMatch.groupValues[1]
                if (primaryAgent == null && !isCenteredAgentId(agentId)) primaryAgent = agentId
                body = duetMatch.groupValues[2].trim()
            }
            val centered = isCenteredAgentId(agentId)
            val duet = !centered && isAgentDuet(agentId, primaryAgent)
            val wordMatches = ENHANCED_WORD_REGEX.findAll(body).toList()
            val mainWords = mutableListOf<LyricWord>()
            val bgWords = mutableListOf<LyricWord>()
            if (wordMatches.isNotEmpty()) {
                var insideBg = false
                for (wm in wordMatches) {
                    val wMin = wm.groupValues[1].toLongOrNull() ?: 0L
                    val wSec = wm.groupValues[2].toDoubleOrNull() ?: 0.0
                    val wTime = (wMin * 60_000L) + (wSec * 1000.0).toLong()
                    val rawTok = wm.groupValues[3]
                    val opensBg = rawTok.contains("(")
                    val closesBg = rawTok.contains(")")
                    if (opensBg) insideBg = true
                    val cleaned = rawTok.replace("(", "").replace(")", "").trim()
                    if (cleaned.isNotEmpty()) {
                        val lw = LyricWord(timeMs = wTime, text = cleaned, trailingSpace = true)
                        if (insideBg) bgWords.add(lw) else mainWords.add(lw)
                    }
                    if (closesBg) insideBg = false
                }
            }
            if (mainWords.isNotEmpty() || bgWords.isNotEmpty()) {
                if (mainWords.isNotEmpty()) {
                    rawList.add(
                        LyricLine(
                            timeMs = timeMs,
                            text = joinWords(mainWords),
                            index = 0,
                            words = mainWords,
                            agentId = agentId,
                            isDuet = duet,
                            isCentered = centered,
                            isBackground = false
                        )
                    )
                }
                if (bgWords.isNotEmpty()) {
                    rawList.add(
                        LyricLine(
                            timeMs = bgWords.first().timeMs,
                            text = "(${joinWords(bgWords)})",
                            index = 0,
                            words = bgWords,
                            agentId = agentId,
                            isDuet = duet,
                            isCentered = centered,
                            isBackground = true
                        )
                    )
                }
            } else {
                val cleanBody = body.ifEmpty { "♪" }
                val isEntireLineBg = (cleanBody.startsWith("(") && cleanBody.endsWith(")") && cleanBody.length > 2) ||
                    (cleanBody.startsWith("（") && cleanBody.endsWith("）") && cleanBody.length > 2)
                if (isEntireLineBg && !NON_SUNG_BRACKET_REGEX.matches(cleanBody.substring(1, cleanBody.length - 1))) {
                    rawList.add(
                        LyricLine(
                            timeMs = timeMs,
                            text = cleanBody,
                            index = 0,
                            agentId = agentId,
                            isDuet = duet,
                            isCentered = centered,
                            isBackground = true
                        )
                    )
                } else {
                    val (mainText, bg) = splitBgVocals(cleanBody)
                    rawList.add(
                        LyricLine(
                            timeMs = timeMs,
                            text = mainText,
                            index = 0,
                            agentId = agentId,
                            isDuet = duet,
                            isCentered = centered,
                            isBackground = false
                        )
                    )
                    if (!bg.isNullOrBlank()) {
                        rawList.add(
                            LyricLine(
                                timeMs = timeMs,
                                text = bg,
                                index = 0,
                                agentId = agentId,
                                isDuet = duet,
                                isCentered = centered,
                                isBackground = true
                            )
                        )
                    }
                }
            }
        } else if (trimmed.isNotEmpty() && !LRC_META_REGEX.matches(trimmed)) {
            val (mainText, bg) = splitBgVocals(trimmed)
            rawList.add(LyricLine(timeMs = null, text = mainText, index = 0))
            if (!bg.isNullOrBlank()) {
                rawList.add(LyricLine(timeMs = null, text = bg, index = 0, isBackground = true))
            }
        }
    }
    return finalizeParsedLines(rawList)
}
