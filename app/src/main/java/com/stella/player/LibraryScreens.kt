package com.stella.player
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
private val GlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
// =========================================================
// 1. HOME DASHBOARD (PORTRAIT + FULL-SCREEN SPLIT LEFT/RIGHT)
// =========================================================
@Composable
fun HomeDashboardView(
    state: PlayerUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onTrackClick: (Track, List<String>?) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenLibrary: (SubTab) -> Unit,
    onTriggerUpload: () -> Unit
) {
    val accent = state.effectiveAppAccent
    val lite = state.settings.liteMode
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    if (state.isLoadingLibrary && state.playlist.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 140.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
        }
        return
    }
    val topSongs = remember(state.playlist) { state.topPlayedTracks }
    val recentPlayed = remember(state.playlist) { state.recentlyPlayedTracks }
    val recentAdded = remember(state.playlist) { state.recentlyAddedTracks }
    val albumCount = remember(state.playlist) { state.playlist.map { it.album }.distinct().size }
    val artistCount = remember(state.playlist) {
        state.playlist.flatMap { splitArtists(it.artist) }.distinctBy { it.lowercase() }.size
    }
    if (state.playlist.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .padding(bottom = 100.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassBox(
                liteMode = lite,
                blurEnabled = false,
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("No music imported yet", color = colors.textMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Import MP3, FLAC, WAV, or .LRC files into Stella's permanent storage.",
                        color = colors.textDim,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent)
                            .clickable(onClick = onTriggerUpload)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                        Text("Load Audio Files", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
        return
    }
    if (isLandscape) {
        // FULL-SCREEN SPLIT HOME:
        // Left: Stella Header + Pick Up Card + 2x2 Stat Cards
        // Right: Independent scrollable Recently Played, Top Songs, Recently Added
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp)
                .padding(top = 10.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.045f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 114.dp)
            ) {
                HomeHeaderRow(
                    state = state,
                    albumCount = albumCount,
                    artistCount = artistCount,
                    accent = accent,
                    onShuffleAll = onShuffleAll
                )
                state.currentTrack?.let { current ->
                    HomeResumeCard(
                        current = current,
                        artwork = state.currentArtwork,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        albumTint = state.palette.accentColor,
                        lite = lite,
                        onOpenPlayer = onOpenPlayer,
                        onTogglePlay = onTogglePlay
                    )
                }
                HomeStatsGrid(
                    state = state,
                    accent = accent,
                    lite = lite,
                    onOpenLibrary = onOpenLibrary
                )
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.045f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 114.dp)
            ) {
                HomeFeedsSections(
                    state = state,
                    topSongs = topSongs,
                    recentPlayed = recentPlayed,
                    recentAdded = recentAdded,
                    accent = accent,
                    horizontalPadding = 0.dp,
                    onTrackClick = onTrackClick,
                    onOpenLibrary = onOpenLibrary
                )
            }
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalEdgeFade(topFade = 0.055f, bottomFade = 0.14f)
                .verticalScroll(rememberScrollState())
                .padding(top = 14.dp, bottom = 195.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                HomeHeaderRow(
                    state = state,
                    albumCount = albumCount,
                    artistCount = artistCount,
                    accent = accent,
                    onShuffleAll = onShuffleAll
                )
            }
            state.currentTrack?.let { current ->
                Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                    HomeResumeCard(
                        current = current,
                        artwork = state.currentArtwork,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        albumTint = state.palette.accentColor,
                        lite = lite,
                        onOpenPlayer = onOpenPlayer,
                        onTogglePlay = onTogglePlay
                    )
                }
            }
            Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                HomeStatsGrid(
                    state = state,
                    accent = accent,
                    lite = lite,
                    onOpenLibrary = onOpenLibrary
                )
            }
            HomeFeedsSections(
                state = state,
                topSongs = topSongs,
                recentPlayed = recentPlayed,
                recentAdded = recentAdded,
                accent = accent,
                horizontalPadding = 18.dp,
                onTrackClick = onTrackClick,
                onOpenLibrary = onOpenLibrary
            )
        }
    }
}
@Composable
private fun HomeHeaderRow(
    state: PlayerUiState,
    albumCount: Int,
    artistCount: Int,
    accent: Color,
    onShuffleAll: () -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = "Stella",
                color = colors.textMain,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = "${state.playlist.size} tracks • $albumCount albums • $artistCount artists",
                color = colors.textDim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            state.sleepTimer.badgeText?.let { badge ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(badge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            val shuffleInt = remember { MutableInteractionSource() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .bouncyPressScale(shuffleInt, pressedScale = 0.93f)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(interactionSource = shuffleInt, indication = null, onClick = onShuffleAll)
                    .padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = Color.Black, modifier = Modifier.size(15.dp))
                Text("Shuffle", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
@Composable
private fun HomeResumeCard(
    current: Track,
    artwork: ImageBitmap?,
    isPlaying: Boolean,
    accent: Color,
    albumTint: Color = accent,
    lite: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val colors = LocalAppColors.current
    val heroInt = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(26.dp)
    GlassBox(
        shape = cardShape,
        liteMode = lite,
        blurEnabled = false,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPressScale(heroInt, pressedScale = 0.97f)
            .luminpearlBottomTint(shape = cardShape, tintColor = albumTint, liteMode = lite, intensity = 0.16f)
            .touchContourGlow(shape = cardShape, glowColor = albumTint, active = false, liteMode = lite)
            .clickable(interactionSource = heroInt, indication = null, onClick = onOpenPlayer)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(13.dp)
        ) {
            ArtworkBox(
                bitmap = artwork,
                modifier = Modifier.size(58.dp),
                shape = RoundedCornerShape(14.dp),
                iconSize = 26.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPlaying) "NOW PLAYING" else "RESUME PLAYBACK",
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = current.title,
                    color = colors.textMain,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = current.artist,
                    color = colors.textDim,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
@Composable
private fun HomeStatsGrid(
    state: PlayerUiState,
    accent: Color,
    lite: Boolean,
    onOpenLibrary: (SubTab) -> Unit
) {
    val genreCount = remember(state.playlist) {
        state.playlist.map { it.genre.ifBlank { "Unknown" } }.distinctBy { it.lowercase() }.size
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            HomeStatCard(
                label = "Total Plays",
                value = "${state.totalPlayCount}",
                icon = Icons.Rounded.Whatshot,
                accent = accent,
                liteMode = lite,
                onClick = { onOpenLibrary(SubTab.TRACKS) },
                modifier = Modifier.weight(1f)
            )
            HomeStatCard(
                label = "Favorites",
                value = "${state.favoriteCount}",
                icon = Icons.Rounded.Star,
                accent = accent,
                liteMode = lite,
                onClick = { onOpenLibrary(SubTab.FAVORITES) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            HomeStatCard(
                label = "Synced Lyrics",
                value = "${state.lyricsCoverageCount}/${state.playlist.size}",
                icon = Icons.Rounded.Subtitles,
                accent = accent,
                liteMode = lite,
                onClick = { onOpenLibrary(SubTab.TRACKS) },
                modifier = Modifier.weight(1f)
            )
            HomeStatCard(
                label = "Genres",
                value = "$genreCount",
                icon = Icons.Rounded.AutoAwesome,
                accent = accent,
                liteMode = lite,
                onClick = { onOpenLibrary(SubTab.GENRES) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
@Composable
private fun HomeFeedsSections(
    state: PlayerUiState,
    topSongs: List<Track>,
    recentPlayed: List<Track>,
    recentAdded: List<Track>,
    accent: Color,
    horizontalPadding: Dp,
    onTrackClick: (Track, List<String>?) -> Unit,
    onOpenLibrary: (SubTab) -> Unit
) {
    val colors = LocalAppColors.current
    if (recentPlayed.isNotEmpty()) {
        val recentIds = remember(recentPlayed) { recentPlayed.map { it.id } }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                HomeSectionHeader(title = "Recently Played", icon = Icons.Rounded.History, accent = accent)
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (horizontalPadding > 0.dp) horizontalPadding else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalEdgeFade(leftFade = 0.055f, rightFade = 0.065f)
            ) {
                items(recentPlayed, key = { "rp_${it.id}" }) { track ->
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    HomeSquareTrackCard(
                        track = track,
                        thumb = thumb,
                        isCurrent = track.id == state.currentTrackId,
                        accent = accent,
                        onClick = { onTrackClick(track, recentIds) }
                    )
                }
            }
        }
    }
    if (topSongs.isNotEmpty()) {
        val topIds = remember(topSongs) { topSongs.map { it.id } }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding)) {
            HomeSectionHeader(
                title = "Top Songs",
                icon = Icons.Rounded.Whatshot,
                accent = accent,
                actionLabel = "All Tracks",
                onAction = { onOpenLibrary(SubTab.TRACKS) }
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                topSongs.take(5).forEachIndexed { idx, track ->
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    val isCurrent = track.id == state.currentTrackId
                    val topRowShape = RoundedCornerShape(22.dp)
                    val topRowInt = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncyPressScale(topRowInt, pressedScale = 0.97f)
                            .clip(topRowShape)
                            .background(if (isCurrent) accent.copy(alpha = 0.14f) else colors.cardBg)
                                .clickable(interactionSource = topRowInt, indication = null) { onTrackClick(track, topIds) }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = if (idx == 0) accent else colors.textDim,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        ArtworkBox(bitmap = thumb, modifier = Modifier.size(44.dp), shape = RoundedCornerShape(10.dp), iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = if (isCurrent) accent else colors.textMain,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                color = colors.textDim,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text("${track.playCount}x", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    if (recentAdded.isNotEmpty()) {
        val addedIds = remember(recentAdded) { recentAdded.map { it.id } }
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                HomeSectionHeader(
                    title = "Recently Added",
                    icon = Icons.Rounded.MusicNote,
                    accent = accent,
                    actionLabel = "Library",
                    onAction = { onOpenLibrary(SubTab.TRACKS) }
                )
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (horizontalPadding > 0.dp) horizontalPadding else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalEdgeFade(leftFade = 0.055f, rightFade = 0.065f)
            ) {
                items(recentAdded, key = { "ra_${it.id}" }) { track ->
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    HomeSquareTrackCard(
                        track = track,
                        thumb = thumb,
                        isCurrent = track.id == state.currentTrackId,
                        accent = accent,
                        onClick = { onTrackClick(track, addedIds) }
                    )
                }
            }
        }
    }
}
@Composable
private fun HomeStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    liteMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val statShape = RoundedCornerShape(22.dp)
    GlassBox(
        shape = statShape,
        liteMode = liteMode,
        blurEnabled = false,
        modifier = modifier
            .bouncyPressScale(interaction, pressedScale = 0.95f)
            .touchContourGlow(shape = statShape, glowColor = accent, liteMode = liteMode)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp)
        ) {
            Column {
                Text(value, color = colors.textMain, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Text(label, color = colors.textDim, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
            }
        }
    }
}
@Composable
private fun HomeSectionHeader(
    title: String,
    icon: ImageVector,
    accent: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            Text(title, color = colors.textMain, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}
@Composable
private fun HomeSquareTrackCard(
    track: Track,
    thumb: ImageBitmap?,
    isCurrent: Boolean,
    accent: Color,
    badge: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val sqShape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(134.dp)
            .bouncyPressScale(interaction, pressedScale = 0.95f)
            .clip(sqShape)
            .background(if (isCurrent) accent.copy(alpha = 0.16f) else colors.cardBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(9.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            ArtworkBox(
                bitmap = thumb,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(11.dp),
                iconSize = 32.dp
            )
            if (!badge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(badge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = track.title,
            color = if (isCurrent) accent else colors.textMain,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            color = colors.textDim,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
// =========================================================
// 2. LIBRARY VIEW (PORTRAIT + FULL-SCREEN TOP ROW + UNIFIED CARD GRIDS + SPLIT DRILL-DOWNS)
// =========================================================
@Composable
private fun rememberFullImage(path: String?, revision: Int): ImageBitmap? {
    var bmp by remember(path, revision) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path, revision) {
        bmp = if (path != null) {
            withContext(Dispatchers.IO) { ArtworkCache.getFullImage(path) ?: ArtworkCache.loadThumbBlocking(path) }
        } else null
    }
    return bmp
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryView(
    state: PlayerUiState,
    onSearchChange: (String) -> Unit,
    onSelectSubTab: (SubTab) -> Unit,
    onToggleFilterMenu: () -> Unit,
    onDrillIntoGroup: (DrillGroup) -> Unit,
    onClearDrillGroup: () -> Unit,
    onTrackClick: (Track, List<String>?) -> Unit,
    onTrackMoreClick: (String) -> Unit,
    onHeaderCollapseChange: (Boolean) -> Unit = {}
) {
    val accent = state.effectiveAppAccent
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val latestCollapseCb by rememberUpdatedState(onHeaderCollapseChange)
    // Reset header to expanded whenever switching sub-tabs or leaving a drill-down
    LaunchedEffect(state.subTab, state.drillGroup) {
        latestCollapseCb(false)
    }
    // Track scroll direction smoothly: scroll down -> collapse sub-tabs up & fade; scroll up slightly -> restore!
    val headerScrollConnection = remember {
        object : NestedScrollConnection {
            private var downAccum = 0f
            private var upAccum = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -1.5f) {
                    downAccum += -dy
                    upAccum = 0f
                    if (downAccum > 24f) {
                        latestCollapseCb(true)
                        downAccum = 0f
                    }
                } else if (dy > 1.5f) {
                    upAccum += dy
                    downAccum = 0f
                    if (upAccum > 14f) {
                        latestCollapseCb(false)
                        upAccum = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }
    AnimatedContent(
        targetState = state.drillGroup,
        transitionSpec = {
            val enteringDrill = targetState != null && initialState == null
            val exitingDrill = targetState == null && initialState != null
            when {
                enteringDrill -> (scaleIn(tween(260, easing = GlideEasing), initialScale = 0.94f) + fadeIn(tween(220))) togetherWith
                    (scaleOut(tween(180), targetScale = 1.03f) + fadeOut(tween(150)))
                exitingDrill -> (scaleIn(tween(240, easing = GlideEasing), initialScale = 1.03f) + fadeIn(tween(200))) togetherWith
                    (scaleOut(tween(180), targetScale = 0.94f) + fadeOut(tween(140)))
                else -> fadeIn(tween(180)) togetherWith fadeOut(tween(140))
            }
        },
        label = "libraryDrillFlow",
        modifier = Modifier.fillMaxSize()
    ) { group ->
        if (group != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = if (isLandscape) 8.dp else 10.dp)
            ) {
                val groupTracks = remember(
                    state.playlist,
                    group,
                    state.filters,
                    state.searchQuery,
                    state.sortMode
                ) {
                    state.filteredTracks()
                }
                when (group.type) {
                    DrillType.ARTIST -> ArtistDetailPage(
                        artistName = group.name,
                        tracks = groupTracks,
                        state = state,
                        isLandscape = isLandscape,
                        onBack = onClearDrillGroup,
                        onToggleFilterMenu = onToggleFilterMenu,
                        onTrackClick = onTrackClick,
                        onTrackMoreClick = onTrackMoreClick,
                        onAlbumClick = { albumName -> onDrillIntoGroup(DrillGroup.album(albumName)) }
                    )
                    DrillType.ALBUM -> AlbumDetailPage(
                        albumName = group.name,
                        tracks = groupTracks,
                        state = state,
                        isLandscape = isLandscape,
                        onBack = onClearDrillGroup,
                        onToggleFilterMenu = onToggleFilterMenu,
                        onTrackClick = onTrackClick,
                        onTrackMoreClick = onTrackMoreClick
                    )
                    DrillType.GENRE -> GenreDetailPage(
                        genreName = group.name,
                        tracks = groupTracks,
                        state = state,
                        isLandscape = isLandscape,
                        onBack = onClearDrillGroup,
                        onToggleFilterMenu = onToggleFilterMenu,
                        onTrackClick = onTrackClick,
                        onTrackMoreClick = onTrackMoreClick
                    )
                }
            }
            return@AnimatedContent
        }
        // Full-bleed scrollable Library content: scrolls UP BEHIND the floating frosted Search pill & melts into status bar!
        val topHeaderReserve = if (isLandscape) 60.dp else 106.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(headerScrollConnection)
                .verticalEdgeFade(topFade = 0.085f, bottomFade = 0.14f)
                .padding(horizontal = 18.dp)
        ) {
            if (state.isLoadingLibrary && state.playlist.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = 120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                }
            } else {
                val filteredBase = remember(
                    state.playlist,
                    state.subTab,
                    state.filters,
                    state.searchQuery,
                    state.sortMode
                ) {
                    state.filteredTracks()
                }
                AnimatedContent(
                    targetState = state.subTab,
                    transitionSpec = {
                        (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.86f, stiffness = 400f), initialScale = 0.97f)) togetherWith
                            fadeOut(tween(130))
                    },
                    label = "subTabFlow"
                ) { activeSubTab ->
                    when (activeSubTab) {
                        SubTab.ALBUMS -> {
                            AlbumsGrid(
                                tracks = filteredBase,
                                searchQuery = state.searchQuery,
                                sortMode = state.sortMode,
                                artworkRevision = state.artworkRevision,
                                isLandscape = isLandscape,
                                topContentPadding = topHeaderReserve,
                                onAlbumClick = { albumName -> onDrillIntoGroup(DrillGroup.album(albumName)) }
                            )
                        }
                        SubTab.ARTISTS -> {
                            ArtistsList(
                                tracks = filteredBase,
                                artistProfiles = state.artistProfiles,
                                searchQuery = state.searchQuery,
                                sortMode = state.sortMode,
                                artworkRevision = state.artworkRevision,
                                isLandscape = isLandscape,
                                topContentPadding = topHeaderReserve,
                                onArtistClick = { artistName -> onDrillIntoGroup(DrillGroup.artist(artistName)) 
}
                            )
                        }
                        SubTab.GENRES -> {
                            GenresGrid(
                                tracks = filteredBase,
                                searchQuery = state.searchQuery,
                                sortMode = state.sortMode,
                                isEnriching = state.isEnrichingMetadata,
                                artworkRevision = state.artworkRevision,
                                accent = accent,
                                isLandscape = isLandscape,
                                topContentPadding = topHeaderReserve,
                                onGenreClick = { genreName -> onDrillIntoGroup(DrillGroup.genre(genreName)) }
                            )
                        }
                        else -> {
                            if (filteredBase.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(top = topHeaderReserve, bottom = 120.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (state.playlist.isEmpty()) {
                                            "No tracks in library yet.\nOpen Settings → Library & Storage to import music."
                                        } else {
                                            "No tracks match your search or filters."
                                        },
                                        color = colors.textDim,
                                        fontSize = 14.5.sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 22.sp
                                    )
                                }
                            } else if (isLandscape) {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 148.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(top = topHeaderReserve, bottom = 115.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredBase, key = { it.id }) { track ->
                                        val isCurrent = track.id == state.currentTrackId
                                        val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                                        TrackGridCardItem(
                                            track = track,
                                            thumb = thumb,
                                            isCurrent = isCurrent,
                                            isPlaying = state.isPlaying,
                                            accent = accent,
                                            onClick = { onTrackClick(track, null) },
                                            onMoreClick = { onTrackMoreClick(track.id) },
                                            modifier = Modifier.animateItemPlacement(
                                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
                                            )
                                        )
                                    }
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(top = topHeaderReserve, bottom = 195.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredBase, key = { it.id }) { track ->
                                        val isCurrent = track.id == state.currentTrackId
                                        val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                                        TrackRowItem(
                                            track = track,
                                            thumb = thumb,
                                            isCurrent = isCurrent,
                                            isPlaying = state.isPlaying,
                                            accent = accent,
                                            onClick = { onTrackClick(track, null) },
                                            onMoreClick = { onTrackMoreClick(track.id) },
                                            modifier = Modifier.animateItemPlacement(
                                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
/**
 * ColorOS 17 Floating Frosted Library Header (rendered as a sibling ON TOP of homeBlurState!):
 * - Real 60fps frosted blur of the tracks scrolling directly underneath the Search pill!
 * - Scroll down: top sub-tabs slide UP and fade out, leaving ONLY the floating Search pill (+ Filter).
 * - Scroll up slightly: sub-tabs smoothly slide & fade right back in (portrait + landscape!).
 */
@Composable
fun LibraryFloatingHeader(
    state: PlayerUiState,
    collapsed: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectSubTab: (SubTab) -> Unit,
    onToggleFilterMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = state.effectiveAppAccent
    val lite = state.settings.liteMode
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val collapseFrac by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 250, easing = GlideEasing),
        label = "libHeaderCollapse"
    )
    val tabsVis = (1f - collapseFrac).coerceIn(0f, 1f)
    val searchPlaceholder = when (state.subTab) {
        SubTab.ALBUMS -> "Search albums..."
        SubTab.ARTISTS -> "Search artists..."
        SubTab.GENRES -> "Search genres..."
        SubTab.FAVORITES -> "Search favorites..."
        SubTab.TRACKS -> "Search tracks..."
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = if (isLandscape) 8.dp else 10.dp)
            .padding(horizontal = 18.dp)
    ) {
        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Sub-tabs slide up & fade out cleanly on scroll, leaving floating frosted Search pill pinned!
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            alpha = tabsVis
                            translationY = -collapseFrac * 26f
                        }
                        .horizontalEdgeFade(leftFade = 0.02f, rightFade = 0.06f)
                        .horizontalScroll(rememberScrollState(), enabled = tabsVis > 0.25f)
                ) {
                    SubTab.entries.forEach { tab ->
                        val active = state.subTab == tab
                        val tabInt = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .bouncyPressScale(tabInt, pressedScale = 0.93f)
                                .appGlassBlur(
                                    shape = CircleShape,
                                    liteMode = lite,
                                    tint = if (active) accent.copy(alpha = 0.24f) else colors.glassTint,
                                    blurRadius = 24.dp,
                                    liteBackground = if (active) accent.copy(alpha = 0.24f) else colors.liteSurface
                                )
                                .fluidRimBorder(
                                    shape = CircleShape,
                                    accentOverride = null,
                                    sampleLiveFluid = false,
                                    liteMode = lite,
                                    isDark = colors.isDark
                                )
                                .touchContourGlow(shape = CircleShape, glowColor = accent, active = active, liteMode = lite)
                                .clickable(interactionSource = tabInt, indication = null, enabled = tabsVis > 0.25f) {
                                    onSelectSubTab(tab)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tab.label,
                                color = if (active) colors.textMain else colors.textDim,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                FilterSortTriggerButton(
                    hasFilters = state.filters.hasActiveFilters || state.sortMode != SortMode.DATE_ADDED,
                    accent = accent,
                    liteMode = lite,
                    onClick = onToggleFilterMenu
                )
                LibrarySearchPill(
                    query = state.searchQuery,
                    placeholder = searchPlaceholder,
                    accent = accent,
                    lite = lite,
                    onQueryChange = onSearchChange,
                    modifier = Modifier.width(220.dp)
                )
            }
        } else {
            // Row 1: Floating Frosted Search Pill + Filter Trigger (always stays pinned & blurs tracks underneath!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LibrarySearchPill(
                    query = state.searchQuery,
                    placeholder = searchPlaceholder,
                    accent = accent,
                    lite = lite,
                    onQueryChange = onSearchChange,
                    modifier = Modifier.weight(1f)
                )
                FilterSortTriggerButton(
                    hasFilters = state.filters.hasActiveFilters || state.sortMode != SortMode.DATE_ADDED,
                    accent = accent,
                    liteMode = lite,
                    onClick = onToggleFilterMenu
                )
            }
            // Row 2: Sub-Tabs — pure GPU slide & fade (keeps live GPU blur on pills with ZERO per-frame relayout!)
            if (tabsVis > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = tabsVis
                            translationY = -collapseFrac * 26.dp.toPx()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .horizontalEdgeFade(leftFade = 0.02f, rightFade = 0.06f)
                                .horizontalScroll(rememberScrollState(), enabled = tabsVis > 0.25f)
                        ) {
                            SubTab.entries.forEach { tab ->
                                val active = state.subTab == tab
                                val tabInt = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .bouncyPressScale(tabInt, pressedScale = 0.93f)
                                        .appGlassBlur(
                                            shape = CircleShape,
                                            liteMode = lite,
                                            tint = if (active) accent.copy(alpha = 0.24f) else colors.glassTint,
                                            blurRadius = 24.dp,
                                            liteBackground = if (active) accent.copy(alpha = 0.24f) else colors.liteSurface
                                        )
                                        .fluidRimBorder(
                                            shape = CircleShape,
                                            accentOverride = null,
                                            sampleLiveFluid = false,
                                            liteMode = lite,
                                            isDark = colors.isDark
                                        )
                                        .touchContourGlow(shape = CircleShape, glowColor = accent, active = active, liteMode = lite)
                                        .clickable(interactionSource = tabInt, indication = null, enabled = tabsVis > 0.25f) {
                                            onSelectSubTab(tab)
                                        }
                                        .padding(horizontal = 15.dp, vertical = 7.5.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (active) colors.textMain else colors.textDim,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        state.sleepTimer.badgeText?.let { badge ->
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.22f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(badge, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun LibrarySearchPill(
    query: String,
    placeholder: String,
    accent: Color,
    lite: Boolean,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Box(
        modifier = modifier
            .height(44.dp)
            .appGlassBlur(
                shape = CircleShape,
                liteMode = lite,
                tint = if (colors.isDark) Color(0x50181A24) else Color(0xD8FFFFFF),
                blurRadius = 28.dp,
                liteBackground = colors.liteSurface,
                blurEnabled = true
            )
            .fluidRimBorder(
                shape = CircleShape,
                sampleLiveFluid = false,
                liteMode = lite,
                isDark = colors.isDark
            )
            .touchContourGlow(shape = CircleShape, glowColor = accent, liteMode = lite)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 15.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textDim, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(placeholder, color = colors.textDim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = colors.textMain, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = scaleIn(spring(dampingRatio = 0.65f, stiffness = 500f), initialScale = 0.5f) + fadeIn(tween(140)),
                exit = scaleOut(tween(120), targetScale = 0.5f) + fadeOut(tween(120))
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.chipBg)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = colors.textMain, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}
@Composable
private fun TrackGridCardItem(
    track: Track,
    thumb: ImageBitmap?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .bouncyPressScale(interaction, pressedScale = 0.95f)
            .clip(cardShape)
            .background(if (isCurrent) accent.copy(alpha = 0.16f) else colors.cardBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(9.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            ArtworkBox(
                bitmap = thumb,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                iconSize = 34.dp
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    AnimatedVisualizer(isPlaying = isPlaying, accent = accent)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = track.title,
            color = if (isCurrent) accent else colors.textMain,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            color = colors.textDim,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
// --- YT MUSIC-STYLE ARTIST PAGE (SMOOTH BANNER FADE + REAL TOP vs NEWLY RELEASED SORT + FULL-SCREEN SPLIT) ---
private enum class ArtistReleaseTab(val label: String, val topLabel: String) {
    SINGLES("Singles", "Top Singles"),
    EPS("EPs", "Top EPs"),
    ALBUMS("Albums", "Top Albums"),
    ALL_SONGS("All Songs", "Top Songs")
}
private enum class ArtistTabFilter {
    TOP,
    NEWLY_RELEASED
}
@Composable
private fun ArtistDetailPage(
    artistName: String,
    tracks: List<Track>,
    state: PlayerUiState,
    isLandscape: Boolean,
    onBack: () -> Unit,
    onToggleFilterMenu: () -> Unit,
    onTrackClick: (Track, List<String>?) -> Unit,
    onTrackMoreClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit
) {
    val accent = state.effectiveAppAccent
    val colors = LocalAppColors.current
    val profile = state.artistProfiles[artistName]
    val profileImg = rememberFullImage(profile?.imagePath, state.artworkRevision)
    val fallbackImg = rememberTrackThumb(tracks.firstOrNull()?.artworkPath, state.artworkRevision)
    val bannerBitmap = profileImg ?: fallbackImg
    val scopedIds = remember(tracks) { tracks.map { it.id } }
    val topSongs = remember(tracks) {
        tracks.sortedWith(
            compareByDescending<Track> { it.playCount }
                .thenByDescending { it.lastPlayed }
                .thenByDescending { it.durationMs }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
        ).take(10)
    }
    val topSongIds = remember(topSongs) { topSongs.map { it.id } }
    val allReleases = remember(tracks) {
        tracks.groupBy { it.album }.map { (alb, list) ->
            GroupSummaryItem(
                name = alb,
                sampleTrack = list.first(),
                count = list.size,
                totalPlays = list.sumOf { it.playCount },
                latestPlayed = list.maxOf { it.lastPlayed },
                latestAdded = list.maxOf { it.addedAt },
                newestReleaseYear = list.maxOf { it.releaseYear },
                totalDuration = list.sumOf { it.durationMs }
            )
        }
    }
    val singlesList = remember(allReleases) { allReleases.filter { it.count <= 1 } }
    val epsList = remember(allReleases) { allReleases.filter { it.count in 2..6 } }
    val albumsList = remember(allReleases) { allReleases.filter { it.count >= 7 } }
    val availableTabs = remember(singlesList, epsList, albumsList) {
        buildList {
            if (singlesList.isNotEmpty()) add(ArtistReleaseTab.SINGLES)
            if (epsList.isNotEmpty()) add(ArtistReleaseTab.EPS)
            if (albumsList.isNotEmpty()) add(ArtistReleaseTab.ALBUMS)
            add(ArtistReleaseTab.ALL_SONGS)
        }
    }
    var selectedTab by remember(artistName) { mutableStateOf(availableTabs.first()) }
    val activeTab = if (selectedTab in availableTabs) selectedTab else availableTabs.first()
    var tabFilter by remember(artistName, activeTab) { mutableStateOf(ArtistTabFilter.TOP) }
    var bioExpanded by remember(artistName) { mutableStateOf(false) }
    val bioText = profile?.bio?.takeIf { it.isNotBlank() }
    // DISTINCT SORTING:
    // TOP -> Play Count DESC, Last Played DESC, Track Count DESC, Total Duration DESC, Name A-Z
    // NEWLY_RELEASED -> Release Year DESC, Date Added DESC, Name A-Z
    val sortedReleases = remember(activeTab, tabFilter, singlesList, epsList, albumsList) {
        val rawGroup = when (activeTab) {
            ArtistReleaseTab.SINGLES -> singlesList
            ArtistReleaseTab.EPS -> epsList
            ArtistReleaseTab.ALBUMS -> albumsList
            ArtistReleaseTab.ALL_SONGS -> emptyList()
        }
        when (tabFilter) {
            ArtistTabFilter.TOP -> rawGroup.sortedWith(
                compareByDescending<GroupSummaryItem> { it.totalPlays }
                    .thenByDescending { it.latestPlayed }
                    .thenByDescending { it.count }
                    .thenByDescending { it.totalDuration }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
            ArtistTabFilter.NEWLY_RELEASED -> rawGroup.sortedWith(
                compareByDescending<GroupSummaryItem> { it.newestReleaseYear }
                    .thenByDescending { it.latestAdded }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
        }
    }
    val sortedAllSongs = remember(tracks, tabFilter) {
        when (tabFilter) {
            ArtistTabFilter.TOP -> tracks.sortedWith(
                compareByDescending<Track> { it.playCount }
                    .thenByDescending { it.lastPlayed }
                    .thenByDescending { it.durationMs }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
            ArtistTabFilter.NEWLY_RELEASED -> tracks.sortedWith(
                compareByDescending<Track> { it.releaseYear }
                    .thenByDescending { it.addedAt }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
            )
        }
    }
    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.0f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 112.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    if (bannerBitmap != null) {
                        Image(
                            bitmap = bannerBitmap,
                            contentDescription = artistName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.50f), Color.Transparent)))
                        )
                    }
                    BannerFadeOverlay(baseColor = colors.rootBg)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DrillBackPill(onClick = onBack)
                        if (tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { onTrackClick(topSongs.firstOrNull() ?: tracks.first(), scopedIds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Artist", tint = Color.Black, modifier = Modifier.size(25.dp))
                            }
                        }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text("ARTIST", color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(artistName, color = colors.textMain, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${tracks.size} track${if (tracks.size == 1) "" else "s"} • ${allReleases.size} release${if (allReleases.size == 1) "" else "s"}",
                            color = colors.textDim,
                            fontSize = 12.sp
                        )
                    }
                }
                if (bioText != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = bioText,
                        color = colors.textDim,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        maxLines = if (bioExpanded) 12 else 5,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clickable { bioExpanded = !bioExpanded }
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 115.dp),
                modifier = Modifier.weight(0.64f).fillMaxHeight().verticalEdgeFade(topFade = 0.02f, bottomFade = 0.14f)
            ) {
                if (topSongs.isNotEmpty()) {
                    item(key = "ls_artist_top") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HomeSectionHeader(title = "Top Songs", icon = Icons.Rounded.Whatshot, accent = accent)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalEdgeFade(leftFade = 0.045f, rightFade = 0.065f)
                            ) {
                                itemsIndexed(topSongs, key = { _, t -> "at_${t.id}" }) { idx, track ->
                                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                                    val badge = if (track.playCount > 0) "#${idx + 1} • ${track.playCount}x" else "#${idx + 1}"
                                    HomeSquareTrackCard(
                                        track = track,
                                        thumb = thumb,
                                        isCurrent = track.id == state.currentTrackId,
                                        accent = accent,
                                        badge = badge,
                                        onClick = { onTrackClick(track, topSongIds) }
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "ls_artist_tabs") {
                    ArtistReleaseTabsHeader(
                        availableTabs = availableTabs,
                        selectedTab = activeTab,
                        tabFilter = tabFilter,
                        singlesCount = singlesList.size,
                        epsCount = epsList.size,
                        albumsCount = albumsList.size,
                        accent = accent,
                        onSelectTab = { selectedTab = it },
                        onSelectFilter = { tabFilter = it },
                        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)
                    )
                }
                item(key = "ls_artist_content") {
                    AnimatedContent(
                        targetState = Pair(activeTab, tabFilter),
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(tween(200, easing = GlideEasing), initialScale = 0.98f)) togetherWith
                                fadeOut(tween(120))
                        },
                        label = "artistContentSwapLs"
                    ) { (tabState, filterState) ->
                        if (tabState == ArtistReleaseTab.ALL_SONGS) {
                            val songIds = sortedAllSongs.map { it.id }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sortedAllSongs.forEach { track ->
                                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                                    TrackRowItem(
                                        track = track,
                                        thumb = thumb,
                                        isCurrent = track.id == state.currentTrackId,
                                        isPlaying = state.isPlaying,
                                        accent = accent,
                                        onClick = { onTrackClick(track, songIds) },
                                        onMoreClick = { onTrackMoreClick(track.id) }
                                    )
                                }
                            }
                        } else {
                            val rows = sortedReleases.chunked(3)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                rows.forEachIndexed { rIdx, rowItems ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowItems.forEachIndexed { cIdx, item ->
                                            ArtistReleaseCard(
                                                item = item,
                                                rankIndex = rIdx * 3 + cIdx + 1,
                                                tabFilter = filterState,
                                                artworkRevision = state.artworkRevision,
                                                accent = accent,
                                                onClick = { onAlbumClick(item.name) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }
    // PORTRAIT ARTIST PAGE
    LazyColumn(
        contentPadding = PaddingValues(bottom = 195.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalEdgeFade(topFade = 0.02f, bottomFade = 0.12f)
    ) {
        item(key = "artist_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (bioText != null) (if (bioExpanded) 320.dp else 276.dp) else 225.dp)
            ) {
                if (bannerBitmap != null) {
                    Image(
                        bitmap = bannerBitmap,
                        contentDescription = artistName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.50f), Color.Transparent)))
                    )
                }
                BannerFadeOverlay(baseColor = colors.rootBg)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrillBackPill(onClick = onBack)
                    FilterSortTriggerButton(
                        hasFilters = state.filters.hasActiveFilters || state.sortMode != SortMode.DATE_ADDED,
                        accent = accent,
                        onClick = onToggleFilterMenu,
                        forceDarkStyle = true
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("ARTIST", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(
                                text = artistName,
                                color = colors.textMain,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${tracks.size} track${if (tracks.size == 1) "" else "s"} • ${allReleases.size} release${if (allReleases.size == 1) "" else "s"}",
                                color = colors.textDim,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { onTrackClick(topSongs.firstOrNull() ?: tracks.first(), scopedIds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Artist", tint = Color.Black, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    if (bioText != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = bioText,
                            color = colors.textDim,
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            maxLines = if (bioExpanded) 6 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { bioExpanded = !bioExpanded }
                        )
                    }
                }
            }
        }
        if (topSongs.isNotEmpty()) {
            item(key = "artist_top_songs") {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Box(modifier = Modifier.padding(horizontal = 18.dp)) {
                        HomeSectionHeader(title = "Top Songs", icon = Icons.Rounded.Whatshot, accent = accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalEdgeFade(leftFade = 0.05f, rightFade = 0.06f)
                    ) {
                        itemsIndexed(topSongs, key = { _, t -> "at_${t.id}" }) { idx, track ->
                            val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                            val badge = if (track.playCount > 0) "#${idx + 1} • ${track.playCount}x" else "#${idx + 1}"
                            HomeSquareTrackCard(
                                track = track,
                                thumb = thumb,
                                isCurrent = track.id == state.currentTrackId,
                                accent = accent,
                                badge = badge,
                                onClick = { onTrackClick(track, topSongIds) }
                            )
                        }
                    }
                }
            }
        }
        item(key = "artist_release_tabs") {
            ArtistReleaseTabsHeader(
                availableTabs = availableTabs,
                selectedTab = activeTab,
                tabFilter = tabFilter,
                singlesCount = singlesList.size,
                epsCount = epsList.size,
                albumsCount = albumsList.size,
                accent = accent,
                onSelectTab = { selectedTab = it },
                onSelectFilter = { tabFilter = it },
                modifier = Modifier.padding(top = 18.dp, start = 18.dp, end = 18.dp, bottom = 10.dp)
            )
        }
        item(key = "artist_tab_content") {
            AnimatedContent(
                targetState = Pair(activeTab, tabFilter),
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(200, easing = GlideEasing), initialScale = 0.98f)) togetherWith
                        fadeOut(tween(120))
                },
                label = "artistContentSwapPt"
            ) { (tabState, filterState) ->
                if (tabState == ArtistReleaseTab.ALL_SONGS) {
                    val songIds = sortedAllSongs.map { it.id }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        sortedAllSongs.forEach { track ->
                            val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                            TrackRowItem(
                                track = track,
                                thumb = thumb,
                                isCurrent = track.id == state.currentTrackId,
                                isPlaying = state.isPlaying,
                                accent = accent,
                                onClick = { onTrackClick(track, songIds) },
                                onMoreClick = { onTrackMoreClick(track.id) }
                            )
                        }
                    }
                } else {
                    val rows = sortedReleases.chunked(2)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 18.dp)
                    ) {
                        rows.forEachIndexed { rIdx, rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                rowItems.forEachIndexed { cIdx, item ->
                                    ArtistReleaseCard(
                                        item = item,
                                        rankIndex = rIdx * 2 + cIdx + 1,
                                        tabFilter = filterState,
                                        artworkRevision = state.artworkRevision,
                                        accent = accent,
                                        onClick = { onAlbumClick(item.name) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun ArtistReleaseTabsHeader(
    availableTabs: List<ArtistReleaseTab>,
    selectedTab: ArtistReleaseTab,
    tabFilter: ArtistTabFilter,
    singlesCount: Int,
    epsCount: Int,
    albumsCount: Int,
    accent: Color,
    onSelectTab: (ArtistReleaseTab) -> Unit,
    onSelectFilter: (ArtistTabFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            availableTabs.forEach { tab ->
                val active = selectedTab == tab
                val countLabel = when (tab) {
                    ArtistReleaseTab.SINGLES -> "Singles ($singlesCount)"
                    ArtistReleaseTab.EPS -> "EPs ($epsCount)"
                    ArtistReleaseTab.ALBUMS -> "Albums ($albumsCount)"
                    ArtistReleaseTab.ALL_SONGS -> "All Songs"
                }
                val relChipInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .bouncyPressScale(relChipInt, pressedScale = 0.93f)
                        .clip(CircleShape)
                        .background(if (active) accent.copy(alpha = 0.22f) else colors.chipBg)
                                    .clickable(interactionSource = relChipInt, indication = null) { onSelectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = countLabel,
                        color = if (active) colors.textMain else colors.textDim,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChipItem(
                label = selectedTab.topLabel,
                active = tabFilter == ArtistTabFilter.TOP,
                accent = accent
            ) { onSelectFilter(ArtistTabFilter.TOP) }
            FilterChipItem(
                label = "Newly Released",
                active = tabFilter == ArtistTabFilter.NEWLY_RELEASED,
                accent = accent
            ) { onSelectFilter(ArtistTabFilter.NEWLY_RELEASED) }
        }
    }
}
@Composable
private fun ArtistReleaseCard(
    item: GroupSummaryItem,
    rankIndex: Int,
    tabFilter: ArtistTabFilter,
    artworkRevision: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val thumb = rememberTrackThumb(item.sampleTrack.artworkPath, artworkRevision)
    val relInt = remember { MutableInteractionSource() }
    val yr = if (item.newestReleaseYear > 0) "${item.newestReleaseYear}" else releaseTypeLabel(item.count)
    val badge = when (tabFilter) {
        ArtistTabFilter.TOP -> if (item.totalPlays > 0) "#$rankIndex • ${item.totalPlays}x" else "#$rankIndex"
        ArtistTabFilter.NEWLY_RELEASED -> yr
    }
    Column(
        modifier = modifier
            .bouncyPressScale(relInt, pressedScale = 0.95f)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.cardBg)
            
            .clickable(interactionSource = relInt, indication = null, onClick = onClick)
            .padding(10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            ArtworkBox(
                bitmap = thumb,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                iconSize = 36.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = if (rankIndex == 1 && tabFilter == ArtistTabFilter.TOP) accent else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.name,
            color = colors.textMain,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "$yr • ${item.count} track${if (item.count == 1) "" else "s"}",
            color = colors.textDim,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
// --- REAL ALBUM PAGE (SMOOTH BANNER FADE + FULL-SCREEN SPLIT LEFT COVER/ABOUT, RIGHT TRACKLIST) ---
@Composable
private fun AlbumDetailPage(
    albumName: String,
    tracks: List<Track>,
    state: PlayerUiState,
    isLandscape: Boolean,
    onBack: () -> Unit,
    onToggleFilterMenu: () -> Unit,
    onTrackClick: (Track, List<String>?) -> Unit,
    onTrackMoreClick: (String) -> Unit
) {
    val accent = state.effectiveAppAccent
    val colors = LocalAppColors.current
    val scopedIds = remember(tracks) { tracks.map { it.id } }
    val sampleTrack = tracks.firstOrNull()
    val bannerArt = rememberFullImage(sampleTrack?.artworkPath, state.artworkRevision)
        ?: rememberTrackThumb(sampleTrack?.artworkPath, state.artworkRevision)
    val wiki = state.albumWikis[albumName]
    val year = wiki?.releaseYear ?: tracks.maxOfOrNull { it.releaseYear }?.takeIf { it > 0 }
    val relType = releaseTypeLabel(tracks.size).uppercase()
    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.0f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 112.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    if (bannerArt != null) {
                        Image(
                            bitmap = bannerArt,
                            contentDescription = albumName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)))
                        )
                    }
                    BannerFadeOverlay(baseColor = colors.rootBg)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DrillBackPill(onClick = onBack)
                        if (tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { onTrackClick(tracks.first(), scopedIds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Album", tint = Color.Black, modifier = Modifier.size(25.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(if (year != null) "$relType • $year" else relType, color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(albumName, color = colors.textMain, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${sampleTrack?.artist.orEmpty()} • ${tracks.size} tracks", color = colors.textDim,
 fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!wiki?.summary.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = wiki?.summary.orEmpty(),
                        color = colors.textDim,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 115.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(0.64f).fillMaxHeight().verticalEdgeFade(topFade = 0.02f, bottomFade = 0.14f)
            ) {
                itemsIndexed(tracks, key = { _, t -> "lsalb_${t.id}" }) { idx, track ->
                    val isCurrent = track.id == state.currentTrackId
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    val displayNum = if (track.trackNumber > 0) track.trackNumber else (idx + 1)
                    TrackRowItem(
                        track = track,
                        thumb = thumb,
                        isCurrent = isCurrent,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        trackNumberBadge = displayNum,
                        onClick = { onTrackClick(track, scopedIds) },
                        onMoreClick = { onTrackMoreClick(track.id) }
                    )
                }
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 195.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalEdgeFade(topFade = 0.02f, bottomFade = 0.12f)
    ) {
        item(key = "album_banner") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (!wiki?.summary.isNullOrBlank()) 275.dp else 218.dp)
            ) {
                if (bannerArt != null) {
                    Image(
                        bitmap = bannerArt,
                        contentDescription = albumName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)))
                    )
                }
                BannerFadeOverlay(baseColor = colors.rootBg)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrillBackPill(onClick = onBack)
                    FilterSortTriggerButton(
                        hasFilters = state.filters.hasActiveFilters || state.sortMode != SortMode.DATE_ADDED,
                        accent = accent,
                        onClick = onToggleFilterMenu,
                        forceDarkStyle = true
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(if (year != null) "$relType • $year" else relType, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(albumName, color = colors.textMain, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${sampleTrack?.artist.orEmpty()} • ${tracks.size} track${if (tracks.size == 1) "" else "s"}",
                                color = colors.textDim,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { onTrackClick(tracks.first(), scopedIds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Album", tint = Color.Black, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    if (!wiki?.summary.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = wiki?.summary.orEmpty(),
                            color = colors.textDim,
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        itemsIndexed(tracks, key = { _, t -> "alb_${t.id}" }) { idx, track ->
            val isCurrent = track.id == state.currentTrackId
            val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
            val displayNum = if (track.trackNumber > 0) track.trackNumber else (idx + 1)
            Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                TrackRowItem(
                    track = track,
                    thumb = thumb,
                    isCurrent = isCurrent,
                    isPlaying = state.isPlaying,
                    accent = accent,
                    trackNumberBadge = displayNum,
                    onClick = { onTrackClick(track, scopedIds) },
                    onMoreClick = { onTrackMoreClick(track.id) }
                )
            }
        }
    }
}
// --- GENRE DRILL-DOWN PAGE (SMOOTH BANNER FADE + FULL-SCREEN SPLIT) ---
@Composable
private fun GenreDetailPage(
    genreName: String,
    tracks: List<Track>,
    state: PlayerUiState,
    isLandscape: Boolean,
    onBack: () -> Unit,
    onToggleFilterMenu: () -> Unit,
    onTrackClick: (Track, List<String>?) -> Unit,
    onTrackMoreClick: (String) -> Unit
) {
    val accent = state.effectiveAppAccent
    val colors = LocalAppColors.current
    val scopedIds = remember(tracks) { tracks.map { it.id } }
    val bannerArt = rememberTrackThumb(tracks.firstOrNull()?.artworkPath, state.artworkRevision)
    if (isLandscape) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.0f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 112.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    if (bannerArt != null) {
                        Image(
                            bitmap = bannerArt,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.36f, leftFade = 0.09f, rightFade = 0.09f)
                                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)))
                        )
                    }
                    BannerFadeOverlay(baseColor = colors.rootBg)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DrillBackPill(onClick = onBack)
                        if (tracks.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable { onTrackClick(tracks.first(), scopedIds) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Genre", tint = Color.Black, modifier = Modifier.size(25.dp))
                            }
                        }
                    }
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Text("GENRE", color = accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(genreName, color = colors.textMain, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${tracks.size} track${if (tracks.size == 1) "" else "s"}", color = colors.textDim,
 fontSize = 12.sp)
                    }
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 115.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(0.64f).fillMaxHeight().verticalEdgeFade(topFade = 0.02f, bottomFade = 0.14f)
            ) {
                items(tracks, key = { "lsgn_${it.id}" }) { track ->
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    TrackRowItem(
                        track = track,
                        thumb = thumb,
                        isCurrent = track.id == state.currentTrackId,
                        isPlaying = state.isPlaying,
                        accent = accent,
                        onClick = { onTrackClick(track, scopedIds) },
                        onMoreClick = { onTrackMoreClick(track.id) }
                    )
                }
            }
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 195.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalEdgeFade(topFade = 0.02f, bottomFade = 0.12f)
    ) {
        item(key = "genre_banner") {
            Box(modifier = Modifier.fillMaxWidth().height(198.dp)) {
                if (bannerArt != null) {
                    Image(
                        bitmap = bannerArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                    )
                } else {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .bannerEdgeFade(topFade = 0.14f, bottomFade = 0.38f, leftFade = 0.04f, rightFade = 0.04f)
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)))
                    )
                }
                BannerFadeOverlay(baseColor = colors.rootBg)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrillBackPill(onClick = onBack)
                    FilterSortTriggerButton(
                        hasFilters = state.filters.hasActiveFilters || state.sortMode != SortMode.DATE_ADDED,
                        accent = accent,
                        onClick = onToggleFilterMenu,
                        forceDarkStyle = true
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("GENRE", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(genreName, color = colors.textMain, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${tracks.size} track${if (tracks.size == 1) "" else "s"}", color = colors.textDim,
 fontSize = 12.5.sp)
                    }
                    if (tracks.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                
                                .clip(CircleShape)
                                .background(accent)
                                .clickable { onTrackClick(tracks.first(), scopedIds) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Genre", tint = Color.Black,
 modifier = Modifier.size(28.dp))
                        }
                    }
                }
            }
        }
        items(tracks, key = { "gn_${it.id}" }) { track ->
            val isCurrent = track.id == state.currentTrackId
            val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
            Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                TrackRowItem(
                    track = track,
                    thumb = thumb,
                    isCurrent = isCurrent,
                    isPlaying = state.isPlaying,
                    accent = accent,
                    onClick = { onTrackClick(track, scopedIds) },
                    onMoreClick = { onTrackMoreClick(track.id) }
                )
            }
        }
    }
}
@Composable
private fun DrillBackPill(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .bouncyPressScale(interaction, pressedScale = 0.92f)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .fluidRimBorder(shape = CircleShape, sampleLiveFluid = false, isDark = true)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text("Back", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
@Composable
private fun FilterSortTriggerButton(
    hasFilters: Boolean,
    accent: Color,
    onClick: () -> Unit,
    forceDarkStyle: Boolean = false,
    liteMode: Boolean = false
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val contentTint = when {
        hasFilters -> accent
        forceDarkStyle -> Color.White
        else -> colors.textMain
    }
    val pillTint = when {
        hasFilters -> accent.copy(alpha = 0.22f)
        forceDarkStyle -> Color(0x66161822)
        colors.isDark -> Color(0x50181A24)
        else -> Color(0xD8FFFFFF)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .height(44.dp)
            .bouncyPressScale(interaction, pressedScale = 0.90f)
            .appGlassBlur(
                shape = CircleShape,
                liteMode = liteMode,
                tint = pillTint,
                blurRadius = 28.dp,
                liteBackground = if (forceDarkStyle) Color(0xCC14151D) else colors.liteSurface,
                blurEnabled = !forceDarkStyle
            )
            .fluidRimBorder(
                shape = CircleShape,
                accentOverride = null,
                sampleLiveFluid = false,
                liteMode = liteMode,
                isDark = forceDarkStyle || colors.isDark
            )
            .touchContourGlow(shape = CircleShape, glowColor = accent, active = hasFilters, liteMode = liteMode)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Icon(Icons.Rounded.Tune, contentDescription = "Filter & Sort", tint = contentTint, modifier = Modifier.size(18.dp))
        if (hasFilters) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        }
    }
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoxScope.FilterSortPopover(
    visible: Boolean,
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onSetSortMode: (SortMode) -> Unit,
    onSetLrcFilter: (LrcFilter) -> Unit,
    onToggleFavFilter: () -> Unit,
    onSelectFormatFilter: (String) -> Unit,
    onResetFilters: () -> Unit
) {
    val accent = state.effectiveAppAccent
    val lite = state.settings.liteMode
    val colors = LocalAppColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.80f, stiffness = 420f), initialScale = 0.92f),
        exit = fadeOut(tween(150)) + scaleOut(tween(140), targetScale = 0.94f),
        modifier = Modifier
            .align(Alignment.TopEnd)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 62.dp, end = 18.dp, bottom = 14.dp)
            .zIndex(40f)
    ) {
        val popShape = RoundedCornerShape(28.dp)
        Column(
            modifier = Modifier
                .widthIn(min = 272.dp, max = 324.dp)
                .appGlassBlur(
                    shape = popShape,
                    liteMode = lite,
                    tint = colors.popoverTint,
                    blurRadius = 28.dp,
                    liteBackground = colors.popoverLiteBg
                )
                .fluidRimBorder(shape = popShape, sampleLiveFluid = false, liteMode = lite, isDark = colors.isDark)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("SORT BY", color = colors.textDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
            Spacer(Modifier.height(7.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SortMode.entries.forEach { mode ->
                    FilterChipItem(mode.label, state.sortMode == mode, accent) { onSetSortMode(mode) }
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = colors.glassBorder)
            Spacer(Modifier.height(10.dp))
            Text("FILTER", color = colors.textDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
            Spacer(Modifier.height(7.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChipItem("All", state.filters.lrc == LrcFilter.ALL, accent) { onSetLrcFilter(LrcFilter.ALL) }
                FilterChipItem("With LRC", state.filters.lrc == LrcFilter.HAS, accent) { onSetLrcFilter(LrcFilter.HAS) }
                FilterChipItem("No LRC", state.filters.lrc == LrcFilter.NO, accent) { onSetLrcFilter(LrcFilter.NO) }
                FilterChipItem("★ Starred", state.filters.favOnly, accent, onToggleFavFilter)
            }
            val formats = state.availableFormats
            if (formats.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("FORMAT", color = colors.textDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    formats.forEach { fmt ->
                        FilterChipItem(fmt, state.filters.format == fmt, accent) { onSelectFormatFilter(fmt) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reset Filters", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onResetFilters))
                Text("Done", color = colors.textMain, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onDismiss))
            }
        }
    }
}
@Composable
private fun FilterChipItem(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .bouncyPressScale(interaction, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(if (active) accent else colors.chipBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else colors.textDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
@Composable
internal fun TrackRowItem(
    track: Track,
    thumb: ImageBitmap?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    trackNumberBadge: Int? = null,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val rowShape = RoundedCornerShape(22.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .bouncyPressScale(interaction, pressedScale = 0.97f)
            .clip(rowShape)
            .background(if (isCurrent) accent.copy(alpha = 0.14f) else colors.cardBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
    ) {
        if (trackNumberBadge != null) {
            Text(
                text = "$trackNumberBadge",
                color = if (isCurrent) accent else colors.textDim,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Spacer(Modifier.width(4.dp))
        }
        ArtworkBox(bitmap = thumb, modifier = Modifier.size(48.dp), shape = RoundedCornerShape(12.dp), iconSize = 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) accent else colors.textMain,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = track.artist,
                    color = if (isCurrent) colors.textMain.copy(alpha = 0.85f) else colors.textDim,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(colors.chipBg)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(track.format, color = colors.textDim, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
                if (track.lyrics.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text("LRC", color = accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (track.isFavorite) {
                    Text("★", color = accent, fontSize = 11.sp)
                }
            }
        }
        if (isCurrent) {
            Spacer(Modifier.width(6.dp))
            AnimatedVisualizer(isPlaying = isPlaying, accent = accent)
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable(onClick = onMoreClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Options", tint = colors.textDim, modifier = Modifier.size(18.dp))
        }
    }
}
private data class GroupSummaryItem(
    val name: String,
    val sampleTrack: Track,
    val count: Int,
    val totalPlays: Int,
    val latestPlayed: Long,
    val latestAdded: Long,
    val newestReleaseYear: Int,
    val totalDuration: Long
)
private fun sortGroupItems(items: List<GroupSummaryItem>, sortMode: SortMode): List<GroupSummaryItem> {
    return when (sortMode) {
        SortMode.DATE_ADDED -> items.sortedByDescending { it.latestAdded }
        SortMode.NEWLY_RELEASED -> items.sortedWith(
            compareByDescending<GroupSummaryItem> { it.newestReleaseYear }.thenByDescending { it.latestAdded }
        )
        SortMode.MOST_LISTENED -> items.sortedWith(
            compareByDescending<GroupSummaryItem> { it.totalPlays }.thenByDescending { it.latestPlayed }
        )
        SortMode.RECENTLY_PLAYED -> items.sortedByDescending { it.latestPlayed }
        SortMode.A_Z, SortMode.ALBUM -> items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        SortMode.Z_A -> items.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it.name })
        SortMode.ARTIST -> items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.sampleTrack.artist })
        SortMode.DURATION -> items.sortedByDescending { it.totalDuration }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumsGrid(
    tracks: List<Track>,
    searchQuery: String,
    sortMode: SortMode,
    artworkRevision: Int,
    isLandscape: Boolean,
    topContentPadding: Dp = 0.dp,
    onAlbumClick: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val albums = remember(tracks, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val grouped = tracks.groupBy { it.album }.map { (album, list) ->
            GroupSummaryItem(
                name = album,
                sampleTrack = list.first(),
                count = list.size,
                totalPlays = list.sumOf { it.playCount },
                latestPlayed = list.maxOf { it.lastPlayed },
                latestAdded = list.maxOf { it.addedAt },
                newestReleaseYear = list.maxOf { it.releaseYear },
                totalDuration = list.sumOf { it.durationMs }
            )
        }.let { items ->
            if (q.isEmpty()) items
            else items.filter { it.name.lowercase().contains(q) || it.sampleTrack.artist.lowercase().contains(q) }
        }
        sortGroupItems(grouped, sortMode)
    }
    if (albums.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
            Text(
                if (searchQuery.isNotBlank()) "No albums match \"$searchQuery\"." else "No albums yet.",
                color = colors.textDim,
                fontSize = 14.5.sp
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = if (isLandscape) GridCells.Adaptive(minSize = 148.dp) else GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = topContentPadding, bottom = if (isLandscape) 115.dp else 195.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(albums, key = { it.name }) { item ->
            val thumb = rememberTrackThumb(item.sampleTrack.artworkPath, artworkRevision)
            val albumInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .animateItemPlacement(animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f))
                    .bouncyPressScale(albumInteraction, pressedScale = 0.95f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.cardBg)
                    
                    .clickable(interactionSource = albumInteraction, indication = null) { onAlbumClick(item.name) }
                    .padding(10.dp)
            ) {
                ArtworkBox(
                    bitmap = thumb,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    shape = RoundedCornerShape(12.dp),
                    iconSize = 36.dp
                )
                Spacer(Modifier.height(8.dp))
                Text(item.name, color = colors.textMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val yrPart = if (item.newestReleaseYear > 0) " • ${item.newestReleaseYear}" else ""
                Text(
                    "${item.sampleTrack.artist} • ${item.count} track${if (item.count == 1) "" else "s"}$yrPart",
                    color = colors.textDim,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtistsList(
    tracks: List<Track>,
    artistProfiles: Map<String, ArtistProfileData>,
    searchQuery: String,
    sortMode: SortMode,
    artworkRevision: Int,
    isLandscape: Boolean,
    topContentPadding: Dp = 0.dp,
    onArtistClick: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val artists = remember(tracks, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val displayNames = mutableMapOf<String, String>()
        val bucketMap = mutableMapOf<String, MutableList<Track>>()
        for (track in tracks) {
            for (artist in splitArtists(track.artist)) {
                val key = artist.lowercase()
                displayNames.putIfAbsent(key, artist)
                bucketMap.getOrPut(key) { mutableListOf() }.add(track)
            }
        }
        val grouped = bucketMap.map { (key, list) ->
            GroupSummaryItem(
                name = displayNames[key] ?: key,
                sampleTrack = list.first(),
                count = list.size,
                totalPlays = list.sumOf { it.playCount },
                latestPlayed = list.maxOf { it.lastPlayed },
                latestAdded = list.maxOf { it.addedAt },
                newestReleaseYear = list.maxOf { it.releaseYear },
                totalDuration = list.sumOf { it.durationMs }
            )
        }.let { items ->
            if (q.isEmpty()) items else items.filter { it.name.lowercase().contains(q) }
        }
        sortGroupItems(grouped, sortMode)
    }
    if (artists.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
            Text(
                if (searchQuery.isNotBlank()) "No artists match \"$searchQuery\"." else "No artists yet.",
                color = colors.textDim,
                fontSize = 14.5.sp
            )
        }
        return
    }
    if (isLandscape) {
        // Full-Screen Artists displayed in the exact Album card grid style!
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = topContentPadding, bottom = 115.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(artists, key = { it.name.lowercase() }) { item ->
                val profilePath = artistProfiles[item.name]?.imagePath
                val thumb = rememberTrackThumb(profilePath ?: item.sampleTrack.artworkPath, artworkRevision)
                val artistInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .animateItemPlacement(animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f))
                        .bouncyPressScale(artistInteraction, pressedScale = 0.95f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.cardBg)
                        
                        .clickable(interactionSource = artistInteraction, indication = null) { onArtistClick(item.name) }
                        .padding(10.dp)
                ) {
                    ArtworkBox(
                        bitmap = thumb,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = RoundedCornerShape(12.dp),
                        iconSize = 36.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(item.name, color = colors.textMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val playPart = if (item.totalPlays > 0) " • ${item.totalPlays} plays" else ""
                    Text("${item.count} track${if (item.count == 1) "" else "s"}$playPart", color = colors.textDim, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = topContentPadding, bottom = 195.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(artists, key = { it.name.lowercase() }) { item ->
                val profilePath = artistProfiles[item.name]?.imagePath
                val thumb = rememberTrackThumb(profilePath ?: item.sampleTrack.artworkPath, artworkRevision)
                val artistInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .animateItemPlacement(animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f))
                        .bouncyPressScale(artistInteraction, pressedScale = 0.96f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.cardBg)
                        .clickable(interactionSource = artistInteraction, indication = null) { onArtistClick(item.name) }
                        .padding(10.dp)
                ) {
                    ArtworkBox(bitmap = thumb, modifier = Modifier.size(50.dp), shape = CircleShape, iconSize = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = colors.textMain, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val playPart = if (item.totalPlays > 0) " • ${item.totalPlays} plays" else ""
                        Text("${item.count} track${if (item.count == 1) "" else "s"}$playPart", color = colors.textDim, fontSize = 12.5.sp)
                    }
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.textDim.copy(alpha = 0.45f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GenresGrid(
    tracks: List<Track>,
    searchQuery: String,
    sortMode: SortMode,
    isEnriching: Boolean,
    artworkRevision: Int,
    accent: Color,
    isLandscape: Boolean,
    topContentPadding: Dp = 0.dp,
    onGenreClick: (String) -> Unit
) {
    val colors = LocalAppColors.current
    val genrePalette = remember {
        listOf(
            Color(0xFFE11D48), Color(0xFF7C3AED), Color(0xFF0284C7),
            Color(0xFF059669), Color(0xFFD97706), Color(0xFFDB2777),
            Color(0xFF4F46E5), Color(0xFF0D9488)
        )
    }
    val genres = remember(tracks, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val displayNames = mutableMapOf<String, String>()
        val buckets = mutableMapOf<String, MutableList<Track>>()
        for (t in tracks) {
            val g = t.genre.trim().ifBlank { "Unknown" }
            val key = g.lowercase()
            displayNames.putIfAbsent(key, g)
            buckets.getOrPut(key) { mutableListOf() }.add(t)
        }
        val grouped = buckets.map { (key, list) ->
            GroupSummaryItem(
                name = displayNames[key] ?: "Unknown",
                sampleTrack = list.first(),
                count = list.size,
                totalPlays = list.sumOf { it.playCount },
                latestPlayed = list.maxOf { it.lastPlayed },
                latestAdded = list.maxOf { it.addedAt },
                newestReleaseYear = list.maxOf { it.releaseYear },
                totalDuration = list.sumOf { it.durationMs }
            )
        }.let { items ->
            if (q.isEmpty()) items else items.filter { it.name.lowercase().contains(q) }
        }
        sortGroupItems(grouped, sortMode)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        if (isEnriching) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(13.dp))
                Text("Auto-detecting unknown genres...", color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (genres.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(bottom = 120.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (searchQuery.isNotBlank()) "No genres match \"$searchQuery\"." else "No genres yet.",
                    color = colors.textDim,
                    fontSize = 14.5.sp
                )
            }
            return
        }
        // Album & Genre tabs share the exact same square card grid UI style!
        LazyVerticalGrid(
            columns = if (isLandscape) GridCells.Adaptive(minSize = 148.dp) else GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = topContentPadding, bottom = if (isLandscape) 115.dp else 195.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(genres, key = { it.name.lowercase() }) { item ->
                val thumb = rememberTrackThumb(item.sampleTrack.artworkPath, artworkRevision)
                val tint = genrePalette[abs(item.name.lowercase().hashCode()) % genrePalette.size]
                val interaction = remember { MutableInteractionSource() }
                Column(
                    modifier = Modifier
                        .animateItemPlacement(animationSpec = spring(dampingRatio = 0.80f, stiffness = 360f))
                        .bouncyPressScale(interaction, pressedScale = 0.95f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(tint.copy(alpha = 0.24f), colors.cardBg)
                            )
                        )
                        
                        .clickable(interactionSource = interaction, indication = null) { onGenreClick(item.name) }
                        .padding(10.dp)
                ) {
                    ArtworkBox(
                        bitmap = thumb,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        shape = RoundedCornerShape(12.dp),
                        iconSize = 36.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.name,
                        color = colors.textMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.count} track${if (item.count == 1) "" else "s"}",
                        color = colors.textDim,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
// =========================================================
// 3. COLOROS 17 LUMINPEARL PILL MINI PLAYER + DRAGGABLE FLOATING NAV BAR
// =========================================================
@Composable
fun MiniPlayerBar(
    track: Track,
    artwork: ImageBitmap?,
    isPlaying: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    accent: Color,
    albumTintColor: Color = accent,
    liteMode: Boolean,
    settings: AppSettings = AppSettings(),
    onOpenPlayer: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onSetDockSide: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val progress by progressFlow.collectAsState()
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val density = LocalDensity.current
    val swipeDockThresholdPx = with(density) { 40.dp.toPx() }
    val scope = rememberCoroutineScope()
    val dragX = remember { Animatable(0f) }
    val pressInteraction = remember { MutableInteractionSource() }
    val merged = settings.miniPlayerMerged && !isLandscape
    val radius = if (isLandscape) settings.miniPlayerCornerDp.coerceAtMost(28).dp else settings.miniPlayerCornerDp.dp
    val shape = if (merged) {
        RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = 0.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(radius)
    }
    val blurDp = (settings.miniPlayerBlur * 30f).dp
    val widthFrac = when {
        isLandscape -> 0.48f
        merged -> 1f
        else -> settings.miniPlayerWidthScale
    }
    val effectiveHeightInt = if (isLandscape) settings.miniPlayerHeightDp.coerceAtMost(52) else settings.miniPlayerHeightDp
    val barHeight = effectiveHeightInt.dp
    val artSize = (effectiveHeightInt - 16).coerceIn(32, 52).dp
    val artCorner = if (radius >= 24.dp) CircleShape else RoundedCornerShape(12.dp)
    val bias by animateFloatAsState(
        targetValue = if (settings.miniPlayerOnRight) 1f else -1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "miniDockBias"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (isLandscape) 18.dp else 0.dp),
        contentAlignment = if (isLandscape) BiasAlignment(bias, 0f) else Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(widthFrac)
                .height(barHeight)
                .bouncyPressScale(pressInteraction, pressedScale = 0.97f)
                .graphicsLayer { translationX = if (isLandscape) dragX.value * 0.45f else 0f }
                .appGlassBlur(
                    shape = shape,
                    liteMode = liteMode,
                    tint = if (colors.isDark) Color(0x52181A24) else Color(0xDCFFFFFF),
                    blurRadius = blurDp.coerceAtLeast(1.dp),
                    liteBackground = colors.liteSurface,
                    blurEnabled = settings.miniPlayerBlur > 0.02f
                )
                .luminpearlBottomTint(
                    shape = shape,
                    tintColor = albumTintColor,
                    liteMode = liteMode,
                    intensity = if (colors.isDark) 0.30f else 0.10f
                )
                .fluidRimBorder(
                    shape = shape,
                    sampleLiveFluid = false,
                    liteMode = liteMode,
                    isDark = colors.isDark
                )
                .touchContourGlow(
                    shape = shape,
                    glowColor = albumTintColor,
                    liteMode = liteMode
                )
                .let { mod ->
                    if (isLandscape) {
                        mod.pointerInput(settings.miniPlayerOnRight) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    val x = dragX.value
                                    if (x > swipeDockThresholdPx) onSetDockSide(true)
                                    else if (x < -swipeDockThresholdPx) onSetDockSide(false)
                                    scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f)) }
                                },
                                onDragCancel = {
                                    scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f)) }
                                },
                                onHorizontalDrag = { change, amount ->
                                    change.consume()
                                    scope.launch { dragX.snapTo((dragX.value + amount).coerceIn(-180f, 180f)) }
                                }
                            )
                        }
                    } else mod
                }
                .clickable(interactionSource = pressInteraction, indication = null, onClick = onOpenPlayer)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (radius >= 24.dp) 10.dp else 12.dp)
            ) {
                ArtworkBox(bitmap = artwork, modifier = Modifier.size(artSize), shape = artCorner, iconSize = 18.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = colors.textMain,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isLandscape) 13.sp else 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = colors.textDim,
                        fontSize = if (isLandscape) 11.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onPrev), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = colors.textMain, modifier = Modifier.size(21.dp))
                    }
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onTogglePlay), contentAlignment = Alignment.Center) {
                        Icon(
                            if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = colors.textMain,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                    Box(Modifier.size(34.dp).clip(CircleShape).clickable(onClick = onNext), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = colors.textMain, modifier = Modifier.size(21.dp))
                    }
                }
            }
            // Inset progress hairline so it sits cleanly inside full-pill corners
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = if (merged) 0.dp else (radius * 0.72f).coerceAtMost(24.dp))
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(colors.chipBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress.fraction.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accent, Color.White.copy(alpha = 0.85f))
                            )
                        )
                )
            }
        }
    }
}
@Composable
fun BottomNavBar(
    selectedIndex: Int,
    accent: Color,
    liteMode: Boolean,
    settings: AppSettings = AppSettings(),
    tabOffsetProvider: () -> Float = { selectedIndex.toFloat() },
    isDraggingTab: Boolean = false,
    onSelectTab: (Int) -> Unit,
    onDragTabStart: () -> Unit = {},
    onDragTabTo: (Float) -> Unit = {},
    onDragTabEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val haptic = LocalHapticFeedback.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    var navWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val indicatorWidth = if (isLandscape) 114.dp else 90.dp
    val indicatorWidthPx = with(density) { indicatorWidth.toPx() }
    val latestOnDragStart by rememberUpdatedState(onDragTabStart)
    val latestOnDragTo by rememberUpdatedState(onDragTabTo)
    val latestOnDragEnd by rememberUpdatedState(onDragTabEnd)
    val latestTabOffsetProvider by rememberUpdatedState(tabOffsetProvider)
    // Deferred elastic stretch while dragging (read ONLY inside graphicsLayer{} -> ZERO drag recompositions!)
    val dragStretchXState = animateFloatAsState(
        targetValue = if (isDraggingTab) 1.09f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "navPillStretchX"
    )
    val dragSquashYState = animateFloatAsState(
        targetValue = if (isDraggingTab) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "navPillSquashY"
    )
    val merged = settings.navBarMerged
    val effectiveHeightInt = if (isLandscape) settings.navBarHeightDp.coerceAtMost(50) else settings.navBarHeightDp
    val navHeight = effectiveHeightInt.dp
    val navBlur = (settings.navBarBlur * 30f).dp
    val navCorner = if (isLandscape) settings.navBarCornerDp.coerceAtMost(26).dp else settings.navBarCornerDp.dp
    val shape = if (merged) {
        RoundedCornerShape(topStart = navCorner, topEnd = navCorner, bottomStart = 0.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(navCorner)
    }
    val activeVisualIndex by remember {
        derivedStateOf { latestTabOffsetProvider().roundToInt().coerceIn(0, 2) }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .let { if (!merged) it.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = if (isLandscape) 4.dp else 8.dp) else it },
        contentAlignment = Alignment.BottomCenter
    ) {
        // ZERO drop shadow under the floating nav bar -> zero ghost trails!
        Box(
            modifier = Modifier
                .fillMaxWidth(if (merged) 1f else if (isLandscape) settings.navBarWidthScale.coerceAtMost(0.86f) else settings.navBarWidthScale)
                .appGlassBlur(
                    shape = shape,
                    liteMode = liteMode,
                    tint = colors.navTint,
                    blurRadius = navBlur.coerceAtLeast(1.dp),
                    liteBackground = colors.navLiteBg,
                    blurEnabled = settings.navBarBlur > 0.02f
                )
                .let { if (!merged) it.fluidRimBorder(shape = shape, sampleLiveFluid = false, liteMode = liteMode, isDark = colors.isDark) else it }
                .let { if (merged) it.windowInsetsPadding(WindowInsets.navigationBars) else it }
                .height(navHeight)
                .onSizeChanged { navWidthPx = it.width }
                .pointerInput(Unit) {
                    var lastHapticIdx = -1
                    var dragStartOffset = 0f
                    var accumDx = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { startOffset ->
                            val slot = (size.width / 3f).coerceAtLeast(1f)
                            val touchedTab = (startOffset.x / slot).coerceIn(0f, 2f)
                            val curOff = latestTabOffsetProvider()
                            dragStartOffset = if (abs(touchedTab - curOff) < 0.75f) curOff else touchedTab
                            accumDx = 0f
                            lastHapticIdx = dragStartOffset.roundToInt().coerceIn(0, 2)
                            latestOnDragStart()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val slot = (size.width / 3f).coerceAtLeast(1f)
                            accumDx += dragAmount
                            val raw = dragStartOffset + (accumDx / slot)
                            // ColorOS 17 rubber-band resistance past ends [0f, 2f]
                            val rubber = when {
                                raw < 0f -> (raw * 0.24f).coerceAtLeast(-0.18f)
                                raw > 2f -> (2f + (raw - 2f) * 0.24f).coerceAtMost(2.18f)
                                else -> raw
                            }
                            val snapped = rubber.roundToInt().coerceIn(0, 2)
                            if (snapped != lastHapticIdx) {
                                lastHapticIdx = snapped
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnDragTo(rubber)
                        },
                        onDragEnd = { latestOnDragEnd() },
                        onDragCancel = { latestOnDragEnd() }
                    )
                }
        ) {
            if (merged) {
                HorizontalDivider(color = colors.glassBorder, thickness = 0.75.dp, modifier = Modifier.align(Alignment.TopCenter))
            }
            // Draggable Luminous Active Pill (no grey ring, clean contour glow + elastic stretch!)
            if (navWidthPx > 0) {
                val pillH = (effectiveHeightInt - 14).coerceIn(34, 56).dp
                val pillTop = ((effectiveHeightInt - pillH.value) / 2f).dp
                Box(
                    modifier = Modifier
                        .offset {
                            val slot = navWidthPx / 3f
                            val base = latestTabOffsetProvider() * slot + (slot - indicatorWidthPx) / 2f
                            val clampedX = base.coerceIn(4f, (navWidthPx - indicatorWidthPx - 4f).coerceAtLeast(4f))
                            IntOffset(clampedX.roundToInt(), with(density) { pillTop.roundToPx() })
                        }
                        .width(indicatorWidth)
                        .height(pillH)
                        .graphicsLayer {
                            scaleX = dragStretchXState.value
                            scaleY = dragSquashYState.value
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    accent.copy(alpha = if (isDraggingTab) 0.26f else 0.19f),
                                    accent.copy(alpha = if (isDraggingTab) 0.14f else 0.10f)
                                )
                            )
                        )
                        .border(
                            width = 0.65.dp,
                            color = Color.White.copy(alpha = if (isDraggingTab) 0.24f else 0.10f),
                            shape = CircleShape
                        )
                )
            }
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                NavTabItem(
                    icon = Icons.Rounded.Home,
                    label = "Home",
                    active = activeVisualIndex == 0,
                    accent = accent,
                    horizontal = isLandscape,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f)
                )
                NavTabItem(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "Library",
                    active = activeVisualIndex == 1,
                    accent = accent,
                    horizontal = isLandscape,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f)
                )
                NavTabItem(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    active = activeVisualIndex == 2,
                    accent = accent,
                    horizontal = isLandscape,
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
@Composable
private fun NavTabItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    horizontal: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val activeScale by animateFloatAsState(
        targetValue = if (active) 1.09f else 1.0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 460f),
        label = "navIconPop"
    )
    if (horizontal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxHeight()
                .bouncyPressScale(interaction, pressedScale = 0.92f)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) accent else colors.textDim, modifier = Modifier.size(19.dp).scale(activeScale))
            Text(label, color = if (active) accent else colors.textDim, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = modifier
                .fillMaxHeight()
                .bouncyPressScale(interaction, pressedScale = 0.90f)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        ) {
            Icon(icon, contentDescription = label, tint = if (active) accent else colors.textDim, modifier = Modifier.size(22.dp).scale(activeScale))
            Spacer(Modifier.height(2.dp))
            Text(label, color = if (active) accent else colors.textDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
