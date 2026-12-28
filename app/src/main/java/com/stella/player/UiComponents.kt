package com.stella.player
import android.content.res.Configuration
import android.graphics.Matrix
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.os.Build
import android.os.SystemClock
import android.view.TextureView
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
private val SmoothEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
// =========================================================
// 1. PLAYER OVERLAY (REAL FROSTED HAZE BLUR PILLS + SPLIT PLAYER ACCENT)
// =========================================================
@Composable
fun PlayerOverlay(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    onDismiss: () -> Unit,
    onTitlePillClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCyclePlayMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleMute: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onOpenLyrics: (isLandscape: Boolean) -> Unit,
    onCloseLandscapeLyrics: () -> Unit,
    onOpenLyricsMenu: () -> Unit,
    onFetchOnlineLyrics: () -> Unit,
    onToggleRomanizeLyrics: (Boolean) -> Unit = {},
    onToggleTranslateLyrics: (Boolean) -> Unit = {},
    onOpenMix: () -> Unit = {},
    onAnimatedCoverFailed: (String) -> Unit = {},
    onOpenQueue: () -> Unit,
    queuePane: @Composable (onClose: () -> Unit) -> Unit
) {
    if (state.settings.playerAppearance == PlayerAppearance.CO17_LOCKSCREEN) {
        Co17LockscreenPlayerOverlay(
            state = state,
            progressFlow = progressFlow,
            visualizerBandsFlow = visualizerBandsFlow,
            onDismiss = onDismiss,
            onTitlePillClick = onTitlePillClick,
            onToggleFavorite = onToggleFavorite,
            onCyclePlayMode = onCyclePlayMode,
            onSeekTo = onSeekTo,
            onPrev = onPrev,
            onTogglePlay = onTogglePlay,
            onNext = onNext,
            onOpenLyricsMenu = onOpenLyricsMenu,
            onFetchOnlineLyrics = onFetchOnlineLyrics,
            onToggleRomanizeLyrics = onToggleRomanizeLyrics,
            onToggleTranslateLyrics = onToggleTranslateLyrics,
            onOpenMix = onOpenMix,
            onAnimatedCoverFailed = onAnimatedCoverFailed,
            onOpenQueue = onOpenQueue,
            queuePane = queuePane
        )
        return
    }
    val config = LocalConfiguration.current
    val isLandscapeSplit = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val lite = state.settings.liteMode
    val accent = state.effectivePlayerAccent
    val track = state.currentTrack
    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 340f),
        label = "artScale"
    )
    val playerScope = rememberCoroutineScope()
    val verticalDragY = remember { Animatable(0f) }
    val latestLandscapeLyrics by rememberUpdatedState(state.landscapeLyricsOpen)
    // ColorOS 17 Track-Skip Wave Ripple across player overlay on song change
    val skipRipple = remember { Animatable(1f) }
    var skipRippleDir by remember { mutableFloatStateOf(1f) }
    var lastWaveTrackId by remember { mutableStateOf(state.currentTrackId) }
    LaunchedEffect(state.currentTrackId, lite) {
        if (!lite && state.currentTrackId != null && state.currentTrackId != lastWaveTrackId) {
            lastWaveTrackId = state.currentTrackId
            skipRipple.snapTo(0f)
            skipRipple.animateTo(1f, tween(durationMillis = 620, easing = SmoothEaseOut))
        } else {
            lastWaveTrackId = state.currentTrackId
        }
    }
    var sideQueueOpen by remember { mutableStateOf(false) }
    // Landscape toggles the left pane; portrait keeps the full queue page.
    val openQueue by rememberUpdatedState<() -> Unit> {
        if (isLandscapeSplit) sideQueueOpen = !sideQueueOpen else onOpenQueue()
    }
    val openMix by rememberUpdatedState<() -> Unit> {
        onOpenMix()
        if (isLandscapeSplit) sideQueueOpen = true
    }
    androidx.activity.compose.BackHandler(enabled = isLandscapeSplit && sideQueueOpen) { sideQueueOpen = false }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .let { if (!isLandscapeSplit) it.windowInsetsPadding(WindowInsets.statusBars) else it }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .graphicsLayer {
                val y = verticalDragY.value
                translationY = if (y >= 0f) y * 0.24f else y * 0.16f
                alpha = if (y > 0f) (1f - (y / 440f)).coerceIn(0.18f, 1f) else 1f
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { playerScope.launch { verticalDragY.stop() } },
                    onDragEnd = {
                        val y = verticalDragY.value
                        if (y > 135f) {
                            onDismiss()
                        } else if (y < -120f && !latestLandscapeLyrics) {
                            playerScope.launch {
                                verticalDragY.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
                            }
                            openQueue()
                        } else {
                            playerScope.launch {
                                verticalDragY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                            }
                        }
                    },
                    onDragCancel = {
                        playerScope.launch {
                            verticalDragY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 400f))
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!latestLandscapeLyrics || dragAmount > 0f) {
                            playerScope.launch {
                                val next = (verticalDragY.value + dragAmount).coerceIn(-240f, 420f)
                                verticalDragY.snapTo(next)
                            }
                        }
                    }
                )
            }
            .padding(
                horizontal = if (isLandscapeSplit) 24.dp else 18.dp,
                vertical = if (isLandscapeSplit) 10.dp else 12.dp
            )
    ) {
        val sr = skipRipple.value
        if (!lite && !LocalGlassLeaving.current && sr < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val bandW = w * 0.56f
                val cx = if (skipRippleDir >= 0f) {
                    -bandW * 0.4f + (w + bandW * 0.8f) * sr
                } else {
                    w + bandW * 0.4f - (w + bandW * 0.8f) * sr
                }
                val waveAlpha = (sin(sr * PI.toFloat()).coerceAtLeast(0f)) * 0.24f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            accent.copy(alpha = waveAlpha),
                            Color.White.copy(alpha = waveAlpha * 0.72f),
                            Color.Transparent
                        ),
                        startX = cx - bandW * 0.5f,
                        endX = cx + bandW * 0.5f
                    ),
                    size = Size(w, h)
                )
            }
        }
        if (isLandscapeSplit) {
            val queueSlide by animateFloatAsState(
                targetValue = if (sideQueueOpen) 1f else 0f,
                animationSpec = tween(durationMillis = 360, easing = SmoothEaseOut),
                label = "landscapeQueueChoreo"
            )
            val density = LocalDensity.current
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
            ) {
                val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val gapPx = with(density) { 22.dp.toPx() }
                val artPaneW = (totalW - gapPx) * 0.44f
                val rightDefaultW = (totalW - gapPx) * 0.56f
                val leftShiftedW = (totalW - gapPx) * 0.48f
                val queuePaneW = (totalW - gapPx) * 0.52f
                // 1. ALBUM ART (Left): Fades out cleanly when Queue opens, fades back in when ↓ is pressed
                if (queueSlide < 0.99f) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(with(density) { artPaneW.toDp() })
                            .fillMaxHeight()
                            .graphicsLayer {
                                alpha = (1f - queueSlide * 1.25f).coerceIn(0f, 1f)
                                val s = 1f - 0.06f * queueSlide
                                scaleX = s
                                scaleY = s
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val artSide = min(maxWidth * 0.94f, maxHeight * 0.92f)
                        SwipeableAlbumArt(
                            trackKey = state.currentTrackId,
                            artwork = state.currentArtwork,
                            animatedCoverUrl = if (state.settings.animatedCovers && !lite) track?.animatedCoverUrl else null,
                            isPlaying = state.isPlaying,
                            scale = artScale,
                            liteMode = lite,
                            albumTintColor = accent,
                            onNext = {
                                skipRippleDir = 1f
                                onNext()
                            },
                            onPrev = {
                                skipRippleDir = -1f
                                onPrev()
                            },
                            onAnimatedCoverError = { track?.id?.let(onAnimatedCoverFailed) },
                            modifier = Modifier.size(artSide)
                        )
                    }
                }
                // 2. LYRICS / CONTROLS PANE: Slides from Right -> Left when Queue opens, slides back Right on ↓
                val curPanelW = rightDefaultW + (leftShiftedW - rightDefaultW) * queueSlide
                val panelStartX = artPaneW + gapPx
                val curPanelX = panelStartX * (1f - queueSlide)
                Box(
                    modifier = Modifier
                        .offset { IntOffset(curPanelX.roundToInt(), 0) }
                        .width(with(density) { curPanelW.toDp() })
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = state.landscapeLyricsOpen,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "landscapeSidePanel"
                    ) { showFullLyrics ->
                        if (!showFullLyrics) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 4.dp)
                            ) {
                                PlayerMetaCapsules(
                                    title = track?.title ?: "Select a Track",
                                    artist = track?.artist ?: "Artist",
                                    liteMode = lite,
                                    blurEnabled = true,
                                    compact = true,
                                    onTitleClick = onTitlePillClick
                                )
                                if (state.settings.inlinePlayerLyrics && state.syncedLyrics.isNotEmpty()) {
                                    InlinePlayerLyricsStrip(
                                        lyrics = state.syncedLyrics,
                                        progressFlow = progressFlow,
                                        visualizerBandsFlow = visualizerBandsFlow,
                                        settings = state.settings,
                                        isPlaying = state.isPlaying,
                                        compact = true,
                                        onClick = { onOpenLyrics(true) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                                PlayerControlsSection(
                                    state = state,
                                    progressFlow = progressFlow,
                                    visualizerBandsFlow = visualizerBandsFlow,
                                    accent = accent,
                                    compact = true,
                                    blurEnabled = true,
                                    onToggleFavorite = onToggleFavorite,
                                    onCyclePlayMode = onCyclePlayMode,
                                    onSeekTo = onSeekTo,
                                    onPrev = {
                                        skipRippleDir = -1f
                                        onPrev()
                                    },
                                    onTogglePlay = onTogglePlay,
                                    onNext = {
                                        skipRippleDir = 1f
                                        onNext()
                                    },
                                    onToggleMute = onToggleMute,
                                    onSetVolume = onSetVolume,
                                    onOpenLyrics = { onOpenLyrics(true) },
                                    onOpenMix = { openMix() },
                                    onOpenQueue = { openQueue() }
                                )
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                MorphingLyricsHeader(
                                    title = track?.title ?: "Lyrics",
                                    isPlaying = state.isPlaying,
                                    isFetchingLyrics = state.isFetchingLyrics,
                                    progressFlow = progressFlow,
                                    liteMode = lite,
                                    onTogglePlay = onTogglePlay,
                                    onSeekTo = onSeekTo,
                                    onSwipeDownClose = onCloseLandscapeLyrics,
                                    onOpenMenu = onOpenLyricsMenu
                                )
                                Spacer(Modifier.height(6.dp))
                                SyncedLyricsList(
                                    lyrics = state.syncedLyrics,
                                    progressFlow = progressFlow,
                                    visualizerBandsFlow = visualizerBandsFlow,
                                    settings = state.settings,
                                    accent = accent,
                                    isPlaying = state.isPlaying,
                                    isFetchingLyrics = state.isFetchingLyrics,
                                    onSeekTo = onSeekTo,
                                    onFetchOnlineLyrics = onFetchOnlineLyrics,
                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LiquidPillButton(
                                        text = "Controls",
                                        active = true,
                                        accent = accent,
                                        large = false,
                                        liteMode = lite,
                                        blurEnabled = true,
                                        onClick = onCloseLandscapeLyrics
                                    )
                                    LyricsQuickTogglePill(
                                        active = state.settings.translateLyrics,
                                        loading = state.isTranslatingLyrics,
                                        liteMode = lite,
                                        onClick = { onToggleTranslateLyrics(!state.settings.translateLyrics) }
                                    ) { tint ->
                                        Icon(Icons.Rounded.Translate, contentDescription = "Translate", tint = tint, modifier = Modifier.size(17.dp))
                                    }
                                    LyricsQuickTogglePill(
                                        active = state.settings.romanizeLyrics,
                                        loading = false,
                                        liteMode = lite,
                                        onClick = { onToggleRomanizeLyrics(!state.settings.romanizeLyrics) }
                                    ) { tint ->
                                        Text("あA", color = tint, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    LyricsQuickTogglePill(
                                        active = sideQueueOpen,
                                        loading = false,
                                        liteMode = lite,
                                        onClick = { openQueue() }
                                    ) { tint ->
                                        Icon(Icons.Rounded.QueueMusic, contentDescription = "Queue", tint = tint, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                // 3. QUEUE PANE (Right): Slides UP when Queue opens, slides DOWN when ↓ is pressed
                AnimatedVisibility(
                    visible = sideQueueOpen,
                    enter = slideInVertically(tween(340, easing = SmoothEaseOut)) { it } + fadeIn(tween(220)),
                    exit = slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(with(density) { queuePaneW.toDp() })
                        .fillMaxHeight()
                ) {
                    CompositionLocalProvider(LocalGlassLeaving provides !sideQueueOpen) {
                        queuePane { sideQueueOpen = false }
                    }
                }
            }
        } else {
            val showInline = state.settings.inlinePlayerLyrics && state.syncedLyrics.isNotEmpty()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(modifier = Modifier.padding(top = 2.dp, start = 10.dp, end = 10.dp)) {
                    PlayerMetaCapsules(
                        title = track?.title ?: "Select a Track",
                        artist = track?.artist ?: "Artist",
                        liteMode = lite,
                        blurEnabled = true,
                        compact = false,
                        onTitleClick = onTitlePillClick
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val reserveForInline = if (showInline) 52.dp else 0.dp
                        val maxArtSide = min(maxWidth * 0.87f, (maxHeight - reserveForInline).coerceAtLeast(160.dp))
                        SwipeableAlbumArt(
                            trackKey = state.currentTrackId,
                            artwork = state.currentArtwork,
                            animatedCoverUrl = if (state.settings.animatedCovers && !lite) track?.animatedCoverUrl else null,
                            isPlaying = state.isPlaying,
                            scale = artScale,
                            liteMode = lite,
                            albumTintColor = accent,
                            onNext = {
                                skipRippleDir = 1f
                                onNext()
                            },
                            onPrev = {
                                skipRippleDir = -1f
                                onPrev()
                            },
                            onAnimatedCoverError = { track?.id?.let(onAnimatedCoverFailed) },
                            modifier = Modifier.size(maxArtSide)
                        )
                    }
                    if (showInline) {
                        Spacer(Modifier.height(6.dp))
                        InlinePlayerLyricsStrip(
                            lyrics = state.syncedLyrics,
                            progressFlow = progressFlow,
                            visualizerBandsFlow = visualizerBandsFlow,
                            settings = state.settings,
                            isPlaying = state.isPlaying,
                            compact = false,
                            onClick = { onOpenLyrics(false) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                        )
                    }
                }
                PlayerControlsSection(
                    state = state,
                    progressFlow = progressFlow,
                    visualizerBandsFlow = visualizerBandsFlow,
                    accent = accent,
                    compact = false,
                    blurEnabled = true,
                    onToggleFavorite = onToggleFavorite,
                    onCyclePlayMode = onCyclePlayMode,
                    onSeekTo = onSeekTo,
                    onPrev = {
                        skipRippleDir = -1f
                        onPrev()
                    },
                    onTogglePlay = onTogglePlay,
                    onNext = {
                        skipRippleDir = 1f
                        onNext()
                    },
                    onToggleMute = onToggleMute,
                    onSetVolume = onSetVolume,
                    onOpenLyrics = { onOpenLyrics(false) },
                    onOpenMix = { openMix() },
                    onOpenQueue = { openQueue() }
                )
            }
        }
    }
}
@Composable
private fun PlayerMetaCapsules(
    title: String,
    artist: String,
    liteMode: Boolean,
    blurEnabled: Boolean = true,
    compact: Boolean = false,
    onTitleClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CapsuleTitle(
            text = title,
            liteMode = liteMode,
            blurEnabled = blurEnabled,
            compact = compact,
            onClick = onTitleClick
        )
        Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
        FadingMarqueeCapsule(
            text = artist,
            textColor = Color.White.copy(alpha = 0.78f),
            fontSize = if (compact) 12.dp else 13.5.dp,
            fontWeight = FontWeight.Medium,
            horizontalPad = if (compact) 16.dp else 20.dp,
            verticalPad = if (compact) 4.dp else 5.dp,
            liteMode = liteMode,
            blurEnabled = blurEnabled,
            onClick = onTitleClick
        )
    }
}
// =========================================================
// 2. APPLE MUSIC ANIMATED COVER + FLAT HORIZONTAL ALBUM SWIPE
// =========================================================
@Composable
private fun AnimatedCoverArtwork(
    staticArtwork: ImageBitmap?,
    animatedCoverUrl: String?,
    isPlaying: Boolean,
    shape: RoundedCornerShape,
    onError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var videoReady by remember(animatedCoverUrl) { mutableStateOf(false) }
    val videoAlpha by animateFloatAsState(
        targetValue = if (videoReady) 1f else 0f,
        animationSpec = tween(420),
        label = "animArtFade"
    )
    val latestOnError by rememberUpdatedState(onError)
    Box(modifier = modifier.clip(shape)) {
        ArtworkBox(
            bitmap = staticArtwork,
            shape = shape,
            iconSize = 68.dp,
            modifier = Modifier.fillMaxSize()
        )
        if (!animatedCoverUrl.isNullOrBlank()) {
            val context = LocalContext.current
            val exoPlayer = remember(animatedCoverUrl) {
                ExoPlayer.Builder(context).build().apply {
                    volume = 0f
                    repeatMode = Player.REPEAT_MODE_ONE
                    val itemBuilder = MediaItem.Builder().setUri(animatedCoverUrl)
                    if (animatedCoverUrl.contains(".m3u8", ignoreCase = true)) {
                        itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
                    }
                    setMediaItem(itemBuilder.build())
                    playWhenReady = isPlaying
                    prepare()
                }
            }
            val tvRef = remember(animatedCoverUrl) { arrayOfNulls<TextureView>(1) }
            val videoDimRef = remember(animatedCoverUrl) { intArrayOf(0, 0) }
            fun applyCenterCrop(tv: TextureView?, vw: Int, vh: Int) {
                if (tv == null || vw <= 0 || vh <= 0 || tv.width <= 0 || tv.height <= 0) return
                val viewW = tv.width.toFloat()
                val viewH = tv.height.toFloat()
                val sx = vw.toFloat() / viewW
                val sy = vh.toFloat() / viewH
                val sc = maxOf(1f / sx, 1f / sy)
                val m = Matrix()
                m.setScale(sx * sc, sy * sc, viewW * 0.5f, viewH * 0.5f)
                tv.setTransform(m)
            }
            LaunchedEffect(exoPlayer, isPlaying) {
                exoPlayer.playWhenReady = isPlaying
            }
            DisposableEffect(exoPlayer) {
                val listener = object : Player.Listener {
                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        videoDimRef[0] = videoSize.width
                        videoDimRef[1] = videoSize.height
                        applyCenterCrop(tvRef[0], videoSize.width, videoSize.height)
                    }
                    override fun onRenderedFirstFrame() {
                        videoReady = true
                        applyCenterCrop(tvRef[0], videoDimRef[0], videoDimRef[1])
                    }
                    override fun onPlayerError(error: PlaybackException) {
                        videoReady = false
                        latestOnError()
                    }
                }
                exoPlayer.addListener(listener)
                onDispose {
                    videoReady = false
                    exoPlayer.removeListener(listener)
                    runCatching { exoPlayer.clearVideoTextureView(tvRef[0]) }
                    runCatching { exoPlayer.release() }
                    tvRef[0] = null
                }
            }
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = false
                        tvRef[0] = this
                        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                            applyCenterCrop(this, videoDimRef[0], videoDimRef[1])
                        }
                        exoPlayer.setVideoTextureView(this)
                    }
                },
                update = { tv ->
                    tvRef[0] = tv
                    applyCenterCrop(tv, videoDimRef[0], videoDimRef[1])
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha }
            )
        }
    }
}
@Composable
private fun SwipeableAlbumArt(
    trackKey: String?,
    artwork: ImageBitmap?,
    animatedCoverUrl: String?,
    isPlaying: Boolean,
    scale: Float,
    liteMode: Boolean = false,
    albumTintColor: Color = Color.White,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onAnimatedCoverError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val dragOffsetX = remember { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(720f) }
    var pendingEnterDir by remember { mutableIntStateOf(0) }
    LaunchedEffect(trackKey) {
        if (pendingEnterDir != 0) {
            val startX = pendingEnterDir * (cardWidthPx * 0.92f)
            pendingEnterDir = 0
            dragOffsetX.snapTo(startX)
            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
        } else if (abs(dragOffsetX.value) > 1f) {
            dragOffsetX.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 360f))
        }
    }
    val liveX = dragOffsetX.value
    val dragFade = (1f - (abs(liveX) / (cardWidthPx * 1.35f))).coerceIn(0.35f, 1f)
    Box(
        modifier = modifier
            .onSizeChanged { if (it.width > 0) cardWidthPx = it.width.toFloat() }
            .graphicsLayer {
                translationX = liveX
                scaleX = scale
                scaleY = scale
                alpha = dragFade
            }

            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { scope.launch { dragOffsetX.stop() } },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            val clamped = (dragOffsetX.value + dragAmount).coerceIn(-cardWidthPx, cardWidthPx)
                            dragOffsetX.snapTo(clamped)
                        }
                    },
                    onDragEnd = {
                        val x = dragOffsetX.value
                        val threshold = (cardWidthPx * 0.22f).coerceIn(85f, 165f)
                        if (x < -threshold) {
                            scope.launch {
                                dragOffsetX.animateTo(-cardWidthPx * 0.95f, tween(145, easing = FastOutSlowInEasing))
                                pendingEnterDir = 1
                                onNext()
                                delay(95L)
                                if (pendingEnterDir != 0) {
                                    pendingEnterDir = 0
                                    dragOffsetX.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 380f))
                                }
                            }
                        } else if (x > threshold) {
                            scope.launch {
                                dragOffsetX.animateTo(cardWidthPx * 0.95f, tween(145, easing = FastOutSlowInEasing))
                                pendingEnterDir = -1
                                onPrev()
                                delay(95L)
                                if (pendingEnterDir != 0) {
                                    pendingEnterDir = 0
                                    dragOffsetX.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 380f))
                                }
                            }
                        } else {
                            scope.launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 380f)) }
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 380f)) }
                    }
                )
            }
    ) {
        AnimatedCoverArtwork(
            staticArtwork = artwork,
            animatedCoverUrl = animatedCoverUrl,
            isPlaying = isPlaying,
            shape = RoundedCornerShape(26.dp),
            onError = onAnimatedCoverError,
            modifier = Modifier.fillMaxSize()
        )
    }
}
// =========================================================
// 3. INLINE LIVE LYRICS STRIP FOR MAIN PLAYER
// =========================================================
@Composable
private fun InlinePlayerLyricsStrip(
    lyrics: List<LyricLine>,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>? = null,
    settings: AppSettings,
    isPlaying: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress by progressFlow.collectAsState()
    val vizBands = if (settings.instrumentalStyle == InstrumentalStyle.RIBBON && settings.instrumentalLiveVisualizer && isPlaying) visualizerBandsFlow?.collectAsState()?.value else null
    val latestProgress by rememberUpdatedState(progress)
    val activeIdx = progress.activeLyricIndex
    val livePosState = remember { mutableLongStateOf(progress.positionMs) }
    LaunchedEffect(isPlaying, settings.playbackSpeed) {
        if (isPlaying) {
            while (isActive) {
                withFrameNanos {
                    val p = latestProgress
                    val elapsed = if (p.updatedAtElapsedMs > 0L) {
                        (SystemClock.elapsedRealtime() - p.updatedAtElapsedMs).coerceIn(0L, 450L)
                    } else 0L
                    livePosState.longValue = p.positionMs + (elapsed * settings.playbackSpeed).toLong()
                }
            }
        } else {
            livePosState.longValue = latestProgress.positionMs
        }
    }
    LaunchedEffect(progress.positionMs) {
        if (!isPlaying) livePosState.longValue = progress.positionMs
    }
    val activeLine = lyrics.getOrNull(activeIdx) ?: lyrics.firstOrNull() ?: return
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(if (compact) 34.dp else 46.dp)
            .bouncyPressScale(interaction, pressedScale = 0.97f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = activeLine.index,
            transitionSpec = {
                val forward = targetState >= initialState
                val enter = slideInVertically(
                    animationSpec = tween(durationMillis = 320, easing = SmoothEaseOut),
                    initialOffsetY = { fullH -> if (forward) (fullH * 0.90f).roundToInt() else -(fullH * 0.90f).roundToInt() }
                ) + fadeIn(tween(durationMillis = 260, easing = SmoothEaseOut))
                val exit = slideOutVertically(
                    animationSpec = tween(durationMillis = 260, easing = SmoothEaseOut),
                    targetOffsetY = { fullH -> if (forward) -(fullH * 0.90f).roundToInt() else (fullH * 0.90f).roundToInt() }
                ) + fadeOut(tween(durationMillis = 170))
                (enter togetherWith exit).using(SizeTransform(clip = true))
            },
            label = "inlineLyricLine"
        ) { targetIdx ->
            val line = lyrics.getOrNull(targetIdx) ?: return@AnimatedContent
            if (line.isInstrumentalGap) {
                val gapStart = line.timeMs ?: 0L
                val gapEnd = (line.endTimeMs ?: (gapStart + 5_000L)).coerceAtLeast(gapStart + 500L)
                val gapFrac = ((livePosState.longValue - gapStart).toFloat() / (gapEnd - gapStart).toFloat()).coerceIn(0f, 1f)
                InstrumentalGapIndicator(progress = gapFrac, isActive = true, style = settings.instrumentalStyle, visualizerBands = vizBands, liveVisualizer = settings.instrumentalLiveVisualizer && isPlaying)
            } else {
                val hasWords = line.words.isNotEmpty()
                val fontSize = if (compact) 13.5.sp else 16.sp
                val style = TextStyle(
                    color = Color.White,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = if (compact) 16.5.sp else 20.5.sp,
                    shadow = if (settings.glowingLyrics) {
                        Shadow(color = Color.White.copy(alpha = 0.38f), offset = Offset.Zero, blurRadius = 9f)
                    } else null
                )
                if (settings.wordByWordLyrics && hasWords) {
                    SweepLyricText(
                        text = line.text,
                        sweepProvider = { computeLyricSweepFraction(line, livePosState.longValue) },
                        style = style,
                        dimAlpha = 0.36f,
                        litAlpha = 1.0f,
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = line.text,
                        style = style,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
// =========================================================
// 4. PLAYER CONTROLS (BIGGER TRANSPORT + REAL FROSTED BLUR PILLS)
// =========================================================
@Composable
private fun PlayerControlsSection(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    accent: Color,
    compact: Boolean = false,
    blurEnabled: Boolean = true,
    onToggleFavorite: () -> Unit,
    onCyclePlayMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleMute: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenMix: () -> Unit = {},
    onOpenQueue: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val playPop = remember { Animatable(1f) }
    val starPop = remember { Animatable(1f) }
    val modePop = remember { Animatable(1f) }
    val prevPop = remember { Animatable(1f) }
    val nextPop = remember { Animatable(1f) }
    val lite = state.settings.liteMode
    val dim = Color.White.copy(alpha = 0.72f)
    fun triggerPop(anim: Animatable<Float, *>, peak: Float = 1.18f) {
        scope.launch {
            anim.snapTo(1f)
            anim.animateTo(peak, tween(90))
            anim.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium))
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isFav = state.currentTrack?.isFavorite == true
            val starInt = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .scale(starPop.value)
                    .bouncyPressScale(starInt, pressedScale = 0.88f)
                    .appGlassBlur(
                        shape = CircleShape,
                        liteMode = lite,
                        tint = Color.Transparent,
                        blurRadius = 24.dp,
                        liteBackground = if (isFav) accent.copy(alpha = 0.24f) else Color(0xE01A1C24),
                        blurEnabled = blurEnabled
                    )

                    .touchContourGlow(
                        shape = CircleShape,
                        glowColor = accent,
                        active = isFav,
                        liteMode = lite,
                        strokeWidth = 1.15.dp
                    )
                    .clickable(interactionSource = starInt, indication = null) {
                        triggerPop(starPop)
                        onToggleFavorite()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFav) Color.White else dim,
                    modifier = Modifier.size(if (compact) 20.dp else 22.dp)
                )
            }
            val isModeActive = state.playMode != PlayMode.OFF
            val modeInt = remember { MutableInteractionSource() }
            val modeIcon = when (state.playMode) {
                PlayMode.LOOP_ONE -> Icons.Rounded.RepeatOne
                PlayMode.SHUFFLE -> Icons.Rounded.Shuffle
                else -> Icons.Rounded.Repeat
            }
            val modeLabel = when (state.playMode) {
                PlayMode.LOOP_ALL -> "ALL"
                PlayMode.LOOP_ONE -> "1"
                else -> ""
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .height(if (compact) 34.dp else 42.dp)
                    .scale(modePop.value)
                    .bouncyPressScale(modeInt, pressedScale = 0.90f)
                    .appGlassBlur(
                        shape = CircleShape,
                        liteMode = lite,
                        tint = Color.Transparent,
                        blurRadius = 24.dp,
                        liteBackground = if (isModeActive) accent.copy(alpha = 0.24f) else Color(0xE01A1C24),
                        blurEnabled = blurEnabled
                    )

                    .touchContourGlow(
                        shape = CircleShape,
                        glowColor = accent,
                        active = isModeActive,
                        liteMode = lite,
                        strokeWidth = 1.15.dp
                    )
                    .clickable(interactionSource = modeInt, indication = null) {
                        triggerPop(modePop)
                        onCyclePlayMode()
                    }
                    .padding(horizontal = if (modeLabel.isNotEmpty()) 13.dp else if (compact) 9.dp else 10.dp)
            ) {
                Icon(
                    modeIcon,
                    contentDescription = "Play Mode",
                    tint = if (isModeActive) Color.White else dim,
                    modifier = Modifier.size(if (compact) 19.dp else 21.dp)
                )
                if (modeLabel.isNotEmpty()) {
                    Text(modeLabel, color = Color.White, fontSize = if (compact) 11.sp else 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        ProgressScrubSection(
            progressFlow = progressFlow,
            visualizerBandsFlow = visualizerBandsFlow,
            accent = accent,
            trackKey = state.currentTrackId,
            liteMode = lite,
            style = state.settings.progressBarStyle,
            liveVisualizer = state.settings.seekbarLiveVisualizer,
            isPlaying = state.isPlaying,
            compact = compact,
            onSeekTo = onSeekTo
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (compact) 0.dp else 2.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 54.dp)
                    .scale(prevPop.value)
                    .clip(CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        triggerPop(prevPop, 0.86f)
                        onPrev()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(if (compact) 34.dp else 42.dp)
                )
            }
            Spacer(Modifier.width(if (compact) 22.dp else 28.dp))
            Box(
                modifier = Modifier
                    .size(if (compact) 50.dp else 70.dp)
                    .scale(playPop.value)
                    .clip(CircleShape)
                    .background(Color.White)
                    .touchContourGlow(shape = CircleShape, glowColor = accent, active = false, liteMode = lite)
                    .clickable {
                        triggerPop(playPop, 1.14f)
                        onTogglePlay()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.Black,
                    modifier = Modifier.size(if (compact) 28.dp else 38.dp)
                )
            }
            Spacer(Modifier.width(if (compact) 22.dp else 28.dp))
            Box(
                modifier = Modifier
                    .size(if (compact) 46.dp else 54.dp)
                    .scale(nextPop.value)
                    .clip(CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        triggerPop(nextPop, 0.86f)
                        onNext()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(if (compact) 34.dp else 42.dp)
                )
            }
        }
        if (state.settings.showVolume) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (state.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "Mute",
                    tint = dim,
                    modifier = Modifier
                        .size(if (compact) 18.dp else 21.dp)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggleMute)
                )
                CustomScrubBar(
                    fraction = if (state.isMuted) 0f else state.volume,
                    accent = accent,
                    trackKey = state.currentTrackId,
                    liteMode = lite,
                    isSeekbar = false,
                    compact = compact,
                    onScrubStart = onSetVolume,
                    onScrubMove = onSetVolume,
                    onScrubEnd = onSetVolume,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (compact) 0.dp else 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidPillButton(
                text = "Lyrics",
                accent = accent,
                large = false,
                liteMode = lite,
                blurEnabled = blurEnabled,
                onClick = onOpenLyrics
            )
            LiquidPillButton(
                text = "Mix",
                active = state.mixState.active,
                accent = accent,
                large = false,
                liteMode = lite,
                blurEnabled = blurEnabled,
                onClick = onOpenMix
            )
            LiquidPillButton(
                text = "Queue",
                accent = accent,
                large = false,
                liteMode = lite,
                blurEnabled = blurEnabled,
                onClick = onOpenQueue
            )
        }
    }
}
@Composable
private fun ProgressScrubSection(
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    accent: Color,
    trackKey: String? = null,
    liteMode: Boolean = false,
    style: ProgressBarStyle = ProgressBarStyle.CLASSIC,
    liveVisualizer: Boolean = true,
    isPlaying: Boolean = false,
    compact: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val progress by progressFlow.collectAsState()
    val visualizerBands by visualizerBandsFlow.collectAsState()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val shownFraction = if (isScrubbing) scrubFraction else progress.fraction
    val shownTimeMs = if (isScrubbing) (scrubFraction * progress.durationMs).toLong() else progress.positionMs
    val dim = Color.White.copy(alpha = 0.68f)
    Column(modifier = Modifier.fillMaxWidth()) {
        CustomScrubBar(
            fraction = shownFraction,
            accent = accent,
            trackKey = trackKey,
            liteMode = liteMode,
            isSeekbar = true,
            style = style,
            liveVisualizer = liveVisualizer,
            isPlaying = isPlaying,
            visualizerBands = visualizerBands,
            compact = compact,
            onScrubStart = { frac ->
                isScrubbing = true
                scrubFraction = frac
            },
            onScrubMove = { frac -> scrubFraction = frac },
            onScrubEnd = { frac ->
                isScrubbing = false
                if (progress.durationMs > 0L) onSeekTo((frac * progress.durationMs).toLong())
            }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(formatTimeMs(shownTimeMs), color = dim, fontSize = if (compact) 11.sp else 12.sp, fontWeight = FontWeight.SemiBold)
            Text(formatTimeMs(progress.durationMs), color = dim, fontSize = if (compact) 11.sp else 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
@Composable
private fun CustomScrubBar(
    fraction: Float,
    accent: Color,
    trackKey: String? = null,
    liteMode: Boolean = false,
    isSeekbar: Boolean = false,
    style: ProgressBarStyle = ProgressBarStyle.CLASSIC,
    liveVisualizer: Boolean = true,
    isPlaying: Boolean = false,
    visualizerBands: FloatArray? = null,
    compact: Boolean = false,
    monochromeWhite: Boolean = false,
    onScrubStart: (Float) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableIntStateOf(1) }
    var dragging by remember { mutableStateOf(false) }
    var latestFrac by remember { mutableFloatStateOf(fraction) }
    // New-Track Accent Wipe: sweeps the new accent color smoothly from LEFT to RIGHT!
    var prevAccent by remember { mutableStateOf(accent) }
    var targetAccent by remember { mutableStateOf(accent) }
    val wipeProgress = remember { Animatable(1f) }
    LaunchedEffect(accent, trackKey, liteMode) {
        if (!liteMode && accent != targetAccent) {
            prevAccent = targetAccent
            targetAccent = accent
            wipeProgress.snapTo(0f)
            wipeProgress.animateTo(1f, tween(durationMillis = 520, easing = SmoothEaseOut))
        } else {
            prevAccent = accent
            targetAccent = accent
        }
    }
    val smoothAccent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 420, easing = SmoothEaseOut),
        label = "scrubSmoothAccent"
    )
    val scrubGlow by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = tween(durationMillis = if (dragging) 110 else 280, easing = SmoothEaseOut),
        label = "scrubGlow"
    )
    val trackHeight by animateDpAsState(if (dragging) 8.dp else if (compact) 5.dp else 5.5.dp, label = "barH")
    val barBoxHeight = when (style) {
        ProgressBarStyle.WAVEFORM -> if (compact) 34.dp else 44.dp
        ProgressBarStyle.WAVY -> if (compact) 30.dp else 38.dp
        ProgressBarStyle.CLASSIC -> if (compact) 18.dp else 24.dp
    }
    // Smoothly flattens back into a normal straight bar when paused (or scrubbing)!
    val liveAmp by animateFloatAsState(
        targetValue = if (isPlaying && !dragging) 1f else 0f,
        animationSpec = tween(420, easing = SmoothEaseOut),
        label = "vizPauseFlatten"
    )
    var animPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(style, isPlaying) {
        if ((style == ProgressBarStyle.WAVY || style == ProgressBarStyle.WAVEFORM) && isPlaying) {
            var lastNs = 0L
            while (isActive) {
                withFrameNanos { ns ->
                    if (lastNs != 0L) {
                        val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        animPhase = (animPhase + dt * 5.8f) % (200f * PI).toFloat()
                    }
                    lastNs = ns
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barBoxHeight)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val f = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                    onScrubStart(f)
                    onScrubEnd(f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        latestFrac = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                        onScrubStart(latestFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        latestFrac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                        onScrubMove(latestFrac)
                    },
                    onDragEnd = {
                        dragging = false
                        onScrubEnd(latestFrac)
                    },
                    onDragCancel = {
                        dragging = false
                        onScrubEnd(latestFrac)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val clampedFrac = fraction.coerceIn(0f, 1f)
        when (style) {
            ProgressBarStyle.CLASSIC -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val cy = size.height * 0.5f
                    val barH = trackHeight.toPx()
                    val halfBar = barH * 0.5f
                    val playX = (clampedFrac * w).coerceIn(0f, w)
                    val wipe = wipeProgress.value
                    val leadCol = if (monochromeWhite) Color.White else targetAccent

                    drawLine(
                        color = Color.White.copy(alpha = if (monochromeWhite) 0.24f else 0.18f),
                        start = Offset(halfBar, cy),
                        end = Offset((w - halfBar).coerceAtLeast(halfBar), cy),
                        strokeWidth = barH,
                        cap = StrokeCap.Round
                    )

                    if (playX > 1f) {
                        val barEnd = playX.coerceAtLeast(halfBar)

                        if (isSeekbar && !liteMode) {
                            val tailLen = ((w * 0.34f) + scrubGlow * 34.dp.toPx())
                                .coerceAtMost((barEnd - halfBar).coerceAtLeast(1f))
                            val tailStart = (barEnd - tailLen).coerceAtLeast(halfBar)
                            val flare = 0.78f + 0.22f * scrubGlow

                            val fillBrush = if (wipe < 0.99f && !monochromeWhite) {
                                val wx = (wipe * barEnd).coerceIn(1f, barEnd)
                                val feather = (w * 0.14f).coerceAtLeast(18f)
                                Brush.horizontalGradient(
                                    0.0f to leadCol.copy(alpha = 0.55f),
                                    ((wx - feather * 0.5f) / barEnd).coerceIn(0f, 1f) to leadCol,
                                    ((wx + feather * 0.5f) / barEnd).coerceIn(0f, 1f) to prevAccent,
                                    1.0f to prevAccent,
                                    startX = 0f,
                                    endX = barEnd
                                )
                            } else {
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        leadCol.copy(alpha = if (monochromeWhite) 0.42f else 0.45f),
                                        leadCol.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.95f)
                                    ),
                                    startX = halfBar,
                                    endX = barEnd
                                )
                            }
                            drawLine(
                                brush = fillBrush,
                                start = Offset(halfBar, cy),
                                end = Offset(barEnd, cy),
                                strokeWidth = barH,
                                cap = StrokeCap.Round
                            )

                            if (tailLen > 4f) {
                                val headHalfH = barH * (0.72f + 0.24f * scrubGlow)
                                val tailHalfH = barH * 0.16f
                                val cometPath = Path().apply {
                                    moveTo(tailStart, cy - tailHalfH)
                                    quadraticBezierTo(
                                        tailStart + tailLen * 0.62f, cy - headHalfH * 0.55f,
                                        barEnd, cy - headHalfH
                                    )
                                    quadraticBezierTo(
                                        barEnd + headHalfH * 0.65f, cy,
                                        barEnd, cy + headHalfH
                                    )
                                    quadraticBezierTo(
                                        tailStart + tailLen * 0.62f, cy + headHalfH * 0.55f,
                                        tailStart, cy + tailHalfH
                                    )
                                    close()
                                }
                                drawPath(
                                    path = cometPath,
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            leadCol.copy(alpha = 0.40f * flare),
                                            Color.White.copy(alpha = 0.88f * flare)
                                        ),
                                        startX = tailStart,
                                        endX = barEnd + headHalfH
                                    )
                                )

                                val glowR = barH * (2.2f + 1.1f * scrubGlow)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.58f * flare),
                                            leadCol.copy(alpha = 0.26f * flare),
                                            Color.Transparent
                                        ),
                                        center = Offset(barEnd, cy),
                                        radius = glowR
                                    ),
                                    radius = glowR,
                                    center = Offset(barEnd, cy)
                                )
                            }
                        } else {
                            drawLine(
                                color = leadCol,
                                start = Offset(halfBar, cy),
                                end = Offset(barEnd, cy),
                                strokeWidth = barH,
                                cap = StrokeCap.Round
                            )
                            if (!isSeekbar) {
                                val r = (if (dragging) 6.5.dp else 5.2.dp).toPx()
                                val tipX = playX.coerceIn(r, (w - r).coerceAtLeast(r))
                                drawCircle(
                                    color = Color.White,
                                    radius = r,
                                    center = Offset(tipX, cy)
                                )
                            }
                        }
                    }
                }
            }
            // LASTWAVE-STYLE WAVY: Layered vocal-reactive flowing ribbons above the played track
            ProgressBarStyle.WAVY -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val baseY = h * 0.72f
                    val playX = (clampedFrac * w).coerceIn(0f, w)
                    val baseStroke = (if (dragging) 5.dp else 4.dp).toPx()
                    val unplayedStroke = 4.dp.toPx()
                    if (playX < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.20f),
                            start = Offset(playX, baseY),
                            end = Offset(w, baseY),
                            strokeWidth = unplayedStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    val bands = if (liveVisualizer) visualizerBands else null
                    val vocalAvg = if (bands != null && bands.isNotEmpty()) {
                        var sum = 0f
                        for (v in bands) sum += v
                        (sum / bands.size).coerceIn(0f, 1f)
                    } else if (!liveVisualizer) {
                        0.62f
                    } else 0f
                    if (playX > 8f && liveAmp > 0.01f) {
                        val maxLift = (h * 0.62f) * liveAmp * (0.28f + 0.92f * vocalAvg.coerceIn(0f, 1f))
                        val layers = listOf(
                            Triple(Color.White.copy(alpha = 0.30f * liveAmp), 1.6.dp.toPx(), 1.00f),
                            Triple(smoothAccent.copy(alpha = 0.60f * liveAmp), 2.0.dp.toPx(), 0.78f),
                            Triple(smoothAccent.copy(alpha = 0.95f * liveAmp), 2.5.dp.toPx(), 0.54f)
                        )
                        layers.forEachIndexed { layerIdx, (col, strokeW, scaleH) ->
                            val path = Path()
                            val steps = 36
                            val phaseShift = layerIdx * 1.15f
                            for (s in 0..steps) {
                                val u = s.toFloat() / steps.toFloat()
                                val x = u * playX
                                val env = sin(u * PI.toFloat()).coerceAtLeast(0f)
                                val bEnergy = if (bands != null && bands.isNotEmpty()) {
                                    val bIdx = ((u * (bands.size - 1)).roundToInt()).coerceIn(0, bands.lastIndex)
                                    bands[bIdx].coerceIn(0f, 1f)
                                } else if (!liveVisualizer) {
                                    0.58f + 0.32f * sin(u * 3.5f * PI.toFloat() - animPhase * 0.85f + phaseShift)
                                } else 0.15f
                                val ripple = 0.62f + 0.38f * sin(u * (2.6f + layerIdx * 0.65f) * PI.toFloat() - animPhase * (1.0f + layerIdx * 0.18f) + phaseShift)
                                val lift = maxLift * scaleH * env * (0.45f + 0.75f * bEnergy) * ripple.coerceAtLeast(0.15f)
                                val y = (baseY - lift).coerceIn(2f, baseY)
                                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(path = path, color = col, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                        }
                    }
                    if (playX > 0.5f) {
                        drawLine(
                            color = smoothAccent,
                            start = Offset(0f, baseY),
                            end = Offset(playX, baseY),
                            strokeWidth = baseStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    val thumbR = (if (dragging) 9.dp else 7.5.dp).toPx()
                    val tx = playX.coerceIn(thumbR, (w - thumbR).coerceAtLeast(thumbR))
                    drawCircle(color = smoothAccent.copy(alpha = 0.28f), radius = thumbR * 1.42f, center = Offset(tx, baseY))
                    drawCircle(color = smoothAccent, radius = thumbR, center = Offset(tx, baseY))
                    drawCircle(color = Color.White.copy(alpha = 0.88f), radius = thumbR, center = Offset(tx, baseY), style = Stroke(width = 1.6.dp.toPx()))
                }
            }
            // LASTWAVE-STYLE WAVEFORM: Layered vocal-reactive filled mountain curves above the played track
            ProgressBarStyle.WAVEFORM -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val baseY = h * 0.72f
                    val playX = (clampedFrac * w).coerceIn(0f, w)
                    val trackStroke = (if (dragging) 5.5.dp else 4.5.dp).toPx()
                    if (playX < w) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.20f),
                            start = Offset(playX, baseY),
                            end = Offset(w, baseY),
                            strokeWidth = 4.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    val bands = if (liveVisualizer) visualizerBands else null
                    if (playX > 10f && liveAmp > 0.01f) {
                        val maxPeakH = (h * 0.66f) * liveAmp
                        val sampleCount = 22
                        fun buildMountainPath(shiftIdx: Int, heightMult: Float, phaseMul: Float): Path {
                            val pts = Array(sampleCount + 1) { i ->
                                val u = i.toFloat() / sampleCount.toFloat()
                                val x = u * playX
                                val env = sin(u * PI.toFloat()).coerceAtLeast(0f)
                                val energy = if (bands != null && bands.isNotEmpty()) {
                                    val idx = (((u * (bands.size - 1)).toInt() + shiftIdx) % bands.size).coerceIn(0, bands.lastIndex)
                                    val prev = bands[(idx - 1).coerceAtLeast(0)]
                                    val cur = bands[idx]
                                    val next = bands[(idx + 1).coerceAtMost(bands.lastIndex)]
                                    (prev * 0.25f + cur * 0.50f + next * 0.25f).coerceIn(0f, 1f)
                                } else if (!liveVisualizer) {
                                    (0.46f +
                                        0.28f * sin(u * 4.2f * PI.toFloat() - animPhase * phaseMul + shiftIdx * 0.6f) +
                                        0.18f * sin(u * 7.5f * PI.toFloat() + animPhase * 0.7f * phaseMul)).coerceIn(0.12f, 0.92f)
                                } else 0f
                                val motion = 0.80f + 0.20f * sin(u * 6f * PI.toFloat() - animPhase * phaseMul + shiftIdx)
                                val lift = maxPeakH * heightMult * env * (0.14f + 1.05f * energy) * motion
                                Offset(x, (baseY - lift).coerceIn(2f, baseY))
                            }
                            return Path().apply {
                                moveTo(0f, baseY)
                                lineTo(pts[0].x, pts[0].y)
                                for (i in 0 until sampleCount) {
                                    val curr = pts[i]
                                    val next = pts[i + 1]
                                    val midX = (curr.x + next.x) * 0.5f
                                    val midY = (curr.y + next.y) * 0.5f
                                    quadraticBezierTo(curr.x, curr.y, midX, midY)
                                }
                                lineTo(playX, baseY)
                                close()
                            }
                        }
                        val rearPath = buildMountainPath(shiftIdx = 0, heightMult = 1.0f, phaseMul = 1.0f)
                        drawPath(
                            path = rearPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    smoothAccent.copy(alpha = 0.90f * liveAmp),
                                    smoothAccent.copy(alpha = 0.38f * liveAmp)
                                ),
                                startY = baseY - maxPeakH,
                                endY = baseY
                            )
                        )
                        val frontPath = buildMountainPath(shiftIdx = 7, heightMult = 0.78f, phaseMul = 1.25f)
                        drawPath(
                            path = frontPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.78f * liveAmp),
                                    smoothAccent.copy(alpha = 0.28f * liveAmp)
                                ),
                                startY = baseY - maxPeakH * 0.8f,
                                endY = baseY
                            )
                        )
                    }
                    if (playX > 0.5f) {
                        drawLine(
                            color = smoothAccent,
                            start = Offset(0f, baseY),
                            end = Offset(playX, baseY),
                            strokeWidth = trackStroke,
                            cap = StrokeCap.Round
                        )
                    }
                    val thumbR = (if (dragging) 9.5.dp else 8.dp).toPx()
                    val tx = playX.coerceIn(thumbR, (w - thumbR).coerceAtLeast(thumbR))
                    drawCircle(color = Color.White, radius = thumbR, center = Offset(tx, baseY))
                    drawCircle(color = smoothAccent, radius = thumbR * 0.52f, center = Offset(tx, baseY))
                }
            }
        }
    }
}
// =========================================================
// 5. 3 DROPS OF WATER LYRICS HEADER (NO BRIDGE! REAL FROSTED BLUR,
//    ELASTIC WATER-DROP BOUNCE, MINI WHITE PROGRESS LINE, UNIFIED SCRUB + TIMESTAMPS)
// =========================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MorphingLyricsHeader(
    title: String,
    isPlaying: Boolean,
    isFetchingLyrics: Boolean,
    progressFlow: StateFlow<PlaybackProgress>,
    liteMode: Boolean,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSwipeDownClose: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val progress by progressFlow.collectAsState()
    val latestDur by rememberUpdatedState(progress.durationMs)
    val latestToggle by rememberUpdatedState(onTogglePlay)
    val latestSeek by rememberUpdatedState(onSeekTo)
    val latestClose by rememberUpdatedState(onSwipeDownClose)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var isHoldingOrDragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(progress.fraction) }
    var pillWidthPx by remember { mutableIntStateOf(1) }
    // 0f = Paused (separate Play bubble + separate Title pill)
    // 1f = Playing (one seamless unified frosted pill with || inside left end)
    val fuse by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
        label = "metaballFuse"
    )
    val backdropSampler = LocalBackdropSampler.current
    val headerBoundsRef = remember { arrayOf(androidx.compose.ui.geometry.Rect.Zero) }
    val gapPx = with(density) { 10.dp.toPx() }
    fun buildMetaballPath(w: Float, h: Float, f: Float): Path {
        val r = h * 0.5f
        val d = h
        val pillLeft = d + gapPx
        if (w <= pillLeft + r || f >= 0.98f) {
            return Path().apply { addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(r, r))) }
        }
        val drop = Path().apply { addOval(Rect(0f, 0f, d, h)) }
        val pill = Path().apply { addRoundRect(RoundRect(pillLeft, 0f, w, h, CornerRadius(r, r))) }
        if (f <= 0.02f) {
            return Path.combine(PathOperation.Union, drop, pill)
        }
        val cy = r
        val anchorAngle = Math.toRadians((24.0 + 62.0 * f).coerceIn(24.0, 86.0))
        val dx = r * kotlin.math.cos(anchorAngle).toFloat()
        val dy = r * kotlin.math.sin(anchorAngle).toFloat()
        val x0 = r + dx
        val x1 = pillLeft + r - dx
        val midX = (x0 + x1) * 0.5f
        val waistHalfH = (r * (f * f * (3f - 2f * f))).coerceIn(1f, r)
        val ctrlOffset = (2f * waistHalfH - dy).coerceIn(-r, r)
        val neck = Path().apply {
            moveTo(x0, cy - dy)
            quadraticBezierTo(midX, cy - ctrlOffset, x1, cy - dy)
            lineTo(x1, cy + dy)
            quadraticBezierTo(midX, cy + ctrlOffset, x0, cy + dy)
            close()
        }
        return Path.combine(PathOperation.Union, Path.combine(PathOperation.Union, drop, neck), pill)
    }
    val displayedFrac = if (isHoldingOrDragging) dragFrac else progress.fraction
    val liveMs = if (isHoldingOrDragging) (dragFrac * progress.durationMs).toLong() else progress.positionMs
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // LEFT + CENTER FUSING METABALL CONTAINER
            // Play/Pause stays permanently at [0..42dp]; Title stays permanently at [52dp..end]
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            headerBoundsRef[0] = coords.boundsInRoot()
                        }
                ) {
                    val outline = buildMetaballPath(size.width, size.height, fuse.coerceIn(0f, 1f))
                    drawPath(
                        path = outline,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (liteMode) 0.12f else 0.17f),
                                Color.White.copy(alpha = if (liteMode) 0.08f else 0.07f)
                            )
                        )
                    )
                    val rimBrush = if (isHoldingOrDragging) {
                        SolidColor(Color.White.copy(alpha = 0.72f))
                    } else if (!liteMode && headerBoundsRef[0] != androidx.compose.ui.geometry.Rect.Zero) {
                        val s = backdropSampler.sampleHorizontalRim(headerBoundsRef[0], Color.White.copy(alpha = 0.36f))
                        Brush.horizontalGradient(listOf(s[0].copy(alpha = 0.50f), s[1].copy(alpha = 0.32f), s[2].copy(alpha = 0.50f)))
                    } else {
                        SolidColor(Color.White.copy(alpha = 0.22f))
                    }
                    drawPath(outline, rimBrush, style = Stroke(width = 0.85.dp.toPx()))
                }
                // FIXED LEFT PLAY/PAUSE SLOT (42dp) — NEVER disappears!
                val playInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(42.dp)
                        .bouncyPressScale(playInteraction, pressedScale = 0.88f)
                        .clip(CircleShape)
                        .clickable(interactionSource = playInteraction, indication = null, onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isPlaying,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.62f, stiffness = 420f), initialScale = 0.62f) + fadeIn(tween(150))) togetherWith
                                (scaleOut(tween(120), targetScale = 0.62f) + fadeOut(tween(120)))
                        },
                        label = "lyricsPlayPauseIcon"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                // FIXED CENTER TITLE + MINI WHITE PROGRESS LINE ([52dp..end] -> dead-center!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 52.dp)
                        .onSizeChanged { pillWidthPx = it.width.coerceAtLeast(1) }
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                var scrubbing = false
                                var closedBySwipe = false
                                var longPressed = false
                                val lpJob: Job = scope.launch {
                                    delay(210L)
                                    longPressed = true
                                    isHoldingOrDragging = true
                                    dragFrac = (downPos.x / pillWidthPx.toFloat()).coerceIn(0f, 1f)
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        lpJob.cancel()
                                        if (scrubbing) {
                                            val targetMs = (dragFrac * latestDur).toLong()
                                            isHoldingOrDragging = false
                                            if (latestDur > 0L) latestSeek(targetMs)
                                        } else if (longPressed) {
                                            isHoldingOrDragging = false
                                        } else if (!closedBySwipe) {
                                            latestToggle()
                                        }
                                        break
                                    }
                                    val pos = change.position
                                    val dx = pos.x - downPos.x
                                    val dy = pos.y - downPos.y
                                    if (!scrubbing && !closedBySwipe) {
                                        if (abs(dx) > touchSlop && abs(dx) >= abs(dy)) {
                                            lpJob.cancel()
                                            scrubbing = true
                                            isHoldingOrDragging = true
                                        } else if (dy > touchSlop * 2.4f && dy > abs(dx) * 1.4f && !longPressed) {
                                            lpJob.cancel()
                                            closedBySwipe = true
                                            latestClose()
                                            break
                                        }
                                    }
                                    if (scrubbing || longPressed) {
                                        change.consume()
                                        dragFrac = (pos.x / pillWidthPx.toFloat()).coerceIn(0f, 1f)
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.10f to Color.Black,
                                        0.90f to Color.Black,
                                        1.0f to Color.Transparent
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1600)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 3.dp)
                            .height(if (isHoldingOrDragging) 3.2.dp else 2.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(displayedFrac.coerceIn(0f, 1f))
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }
            // RIGHT 3-DOT OPTIONS BUBBLE (42dp exact match)
            if (isFetchingLyrics) {
                Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                }
            } else {
                val menuInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .bouncyPressScale(menuInt, pressedScale = 0.88f)
                        .appGlassBlur(
                            shape = CircleShape,
                            liteMode = liteMode,
                            tint = Color(0x42262938),
                            blurRadius = 26.dp,
                            liteBackground = Color(0xE6161822),
                            blurEnabled = true
                        )
                        .fluidRimBorder(shape = CircleShape, liteMode = liteMode, isDark = true)
                        .touchContourGlow(shape = CircleShape, glowColor = Color.White, liteMode = liteMode)
                        .clickable(interactionSource = menuInt, indication = null, onClick = onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Lyrics Options", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
        AnimatedVisibility(
            visible = isHoldingOrDragging,
            enter = expandVertically(tween(180, easing = SmoothEaseOut)) + fadeIn(tween(130)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(formatTimeMs(liveMs), color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(formatTimeMs(progress.durationMs), color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
// =========================================================
// 6. LYRICS OVERLAY + FLOATING PILLS + SILKY-SMOOTH MORPHE LYRICS ENGINE
//    (ZERO fontSize SNAP, ZERO COMPETING DOUBLE-BOUNCE, CRISP POP-IN/OUT BG VOCALS!)
// =========================================================
@Composable
fun LyricsOverlay(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>? = null,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenLyricsMenu: () -> Unit,
    onFetchOnlineLyrics: () -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscapeSplit = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val lite = state.settings.liteMode
    Column(
        modifier = Modifier
            .fillMaxSize()
            .let { if (!isLandscapeSplit) it.windowInsetsPadding(WindowInsets.statusBars) else it }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        MorphingLyricsHeader(
            title = state.currentTrack?.title ?: "Lyrics",
            isPlaying = state.isPlaying,
            isFetchingLyrics = state.isFetchingLyrics,
            progressFlow = progressFlow,
            liteMode = lite,
            onTogglePlay = onTogglePlay,
            onSeekTo = onSeekTo,
            onSwipeDownClose = onClose,
            onOpenMenu = onOpenLyricsMenu
        )
        Spacer(Modifier.height(10.dp))
        SyncedLyricsList(
            lyrics = state.syncedLyrics,
            progressFlow = progressFlow,
            visualizerBandsFlow = visualizerBandsFlow,
            settings = state.settings,
            accent = state.effectivePlayerAccent,
            isPlaying = state.isPlaying,
            isFetchingLyrics = state.isFetchingLyrics,
            onSeekTo = onSeekTo,
            onFetchOnlineLyrics = onFetchOnlineLyrics,
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
    }
}
@Composable
fun LyricsFloatingControlsBar(
    translateActive: Boolean,
    isTranslating: Boolean,
    romanizeActive: Boolean,
    liteMode: Boolean,
    onToggleTranslate: () -> Unit,
    onToggleRomanize: () -> Unit,
    onOpenQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        LyricsQuickTogglePill(
            active = translateActive,
            loading = isTranslating,
            liteMode = liteMode,
            label = if (translateActive) "Translated" else null,
            onClick = onToggleTranslate
        ) { tint ->
            Icon(Icons.Rounded.Translate, contentDescription = "Translate Lyrics", tint = tint, modifier = Modifier.size(20.dp))
        }
        LyricsQuickTogglePill(
            active = romanizeActive,
            loading = false,
            liteMode = liteMode,
            onClick = onToggleRomanize
        ) { tint ->
            Text("あA", color = tint, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
        LyricsQuickTogglePill(
            active = false,
            loading = false,
            liteMode = liteMode,
            onClick = onOpenQueue
        ) { tint ->
            Icon(Icons.Rounded.QueueMusic, contentDescription = "Open Queue", tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}
@Composable
private fun LyricsQuickTogglePill(
    active: Boolean,
    loading: Boolean,
    liteMode: Boolean,
    label: String? = null,
    onClick: () -> Unit,
    iconContent: @Composable (tint: Color) -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val contentTint = if (active) Color(0xFF101118) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .height(42.dp)
            .bouncyPressScale(interaction, pressedScale = 0.91f)
            .let { mod ->
                if (active) {
                    mod.clip(CircleShape).background(Color.White)
                } else {
                    mod.appGlassBlur(
                        shape = CircleShape,
                        liteMode = liteMode,
                        tint = Color(0x42262938),
                        blurRadius = 26.dp,
                        liteBackground = Color(0xDE181922),
                        blurEnabled = true
                    )
                }
            }
            .let { mod ->
                if (!active) mod.fluidRimBorder(shape = CircleShape, liteMode = liteMode, isDark = true) else mod
            }
            .touchContourGlow(shape = CircleShape, glowColor = Color.White, active = active, liteMode = liteMode)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = if (label != null) 16.dp else 18.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(color = contentTint, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        } else {
            iconContent(contentTint)
        }
        if (!label.isNullOrBlank()) {
            Text(label, color = contentTint, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
@Composable
fun SyncedLyricsList(
    lyrics: List<LyricLine>,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>? = null,
    settings: AppSettings,
    accent: Color,
    isPlaying: Boolean = true,
    isFetchingLyrics: Boolean = false,
    onSeekTo: (Long) -> Unit,
    onFetchOnlineLyrics: () -> Unit = {},
    forceCentered: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (lyrics.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = if (isFetchingLyrics) {
                        "Searching bLyrics / LyricsPlus / AMLL / QQ / NetEase..."
                    } else {
                        "No lyrics found.\nFetch online or tap ⋮ to pick a specific provider."
                    },
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 23.sp
                )
                if (isFetchingLyrics) {
                    CircularProgressIndicator(color = accent, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                } else {
                    LiquidPillButton(
                        text = "Fetch Online Lyrics",
                        active = true,
                        accent = accent,
                        large = false,
                        liteMode = settings.liteMode,
                        blurEnabled = true,
                        onClick = onFetchOnlineLyrics
                    )
                }
            }
        }
        return
    }
    val progress by progressFlow.collectAsState()
    val latestProgress by rememberUpdatedState(progress)
    val activeIndex = progress.activeLyricIndex
    val livePosState = remember { mutableLongStateOf(progress.positionMs) }
    LaunchedEffect(isPlaying, settings.playbackSpeed) {
        if (isPlaying) {
            while (isActive) {
                withFrameNanos {
                    val p = latestProgress
                    val elapsed = if (p.updatedAtElapsedMs > 0L) {
                        (SystemClock.elapsedRealtime() - p.updatedAtElapsedMs).coerceIn(0L, 450L)
                    } else 0L
                    livePosState.longValue = p.positionMs + (elapsed * settings.playbackSpeed).toLong()
                }
            }
        } else {
            livePosState.longValue = latestProgress.positionMs
        }
    }
    LaunchedEffect(progress.positionMs) {
        if (!isPlaying) livePosState.longValue = progress.positionMs
    }
    val listState = rememberLazyListState()
    var viewportHeightPx by remember { mutableIntStateOf(600) }
    val lyricScale = settings.lyricScale
    // SINGLE smooth scroll animation (zero competing cascade double-bounce!)
    LaunchedEffect(activeIndex, settings.springLyrics) {
        if (activeIndex !in lyrics.indices) return@LaunchedEffect
        val targetTop = (viewportHeightPx * 0.22f).roundToInt()
        val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == activeIndex }
        val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 2
        if (visibleItem != null) {
            val delta = (visibleItem.offset - targetTop).toFloat()
            if (atTop && delta <= 6f) return@LaunchedEffect
            if (abs(delta) > 6f) {
                if (settings.springLyrics) {
                    listState.animateScrollBy(
                        value = delta,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 175f)
                    )
                } else {
                    listState.animateScrollBy(
                        value = delta,
                        animationSpec = tween(durationMillis = 380, easing = SmoothEaseOut)
                    )
                }
            }
        } else {
            listState.animateScrollToItem(index = activeIndex, scrollOffset = -targetTop)
        }
    }
    LazyColumn(
        state = listState,
        horizontalAlignment = Alignment.Start,
        contentPadding = PaddingValues(top = 24.dp, bottom = 280.dp, start = 12.dp, end = 12.dp),
        modifier = modifier
            .onSizeChanged { viewportHeightPx = it.height }
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.12f to Color.Black,
                        0.82f to Color.Black,
                        1.0f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    ) {
        items(lyrics, key = { it.index }) { line ->
            val prevLine = lyrics.getOrNull(line.index - 1)
            if (line.isInstrumentalGap) {
                LyricGapRow(
                    line = line,
                    nextVocal = lyrics.getOrNull(line.index + 1),
                    isActive = line.index == activeIndex,
                    livePosState = livePosState,
                    style = settings.instrumentalStyle,
                    visualizerBandsFlow = visualizerBandsFlow,
                    liveVisualizer = settings.instrumentalLiveVisualizer && isPlaying,
                    forceCentered = forceCentered,
                    onSeekTo = onSeekTo
                )
            } else {
                LyricVocalRow(
                    line = line,
                    prevLine = prevLine,
                    activeIndex = activeIndex,
                    livePosState = livePosState,
                    settings = settings,
                    lyricScale = lyricScale,
                    forceCentered = forceCentered,
                    onSeekTo = onSeekTo
                )
            }
        }
    }
}
@Composable
private fun LyricGapRow(
    line: LyricLine,
    nextVocal: LyricLine?,
    isActive: Boolean,
    livePosState: State<Long>,
    style: InstrumentalStyle,
    visualizerBandsFlow: StateFlow<FloatArray>? = null,
    liveVisualizer: Boolean = true,
    forceCentered: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val vizBands = if (style == InstrumentalStyle.RIBBON && liveVisualizer) visualizerBandsFlow?.collectAsState()?.value else null
    val gapStart = line.timeMs ?: 0L
    val gapEnd = (line.endTimeMs ?: (gapStart + 5_000L)).coerceAtLeast(gapStart + 500L)
    val isGapOpen by remember(line.index, isActive, gapStart, gapEnd) {
        derivedStateOf {
            isActive || (livePosState.value in (gapStart - 160L)..(gapEnd + 160L))
        }
    }
    val openFrac by animateFloatAsState(
        targetValue = if (isGapOpen) 1f else 0f,
        animationSpec = tween(durationMillis = if (isGapOpen) 300 else 320, easing = SmoothEaseOut),
        label = "gapOpenFrac"
    )
    val gapFrac = if (isGapOpen) {
        ((livePosState.value - gapStart).toFloat() / (gapEnd - gapStart).toFloat()).coerceIn(0f, 1f)
    } else 0f
    if (openFrac <= 0.005f) {
        Spacer(Modifier.fillMaxWidth().height(0.dp))
        return
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val h = (placeable.height * openFrac).roundToInt()
                layout(placeable.width, h) {
                    if (h > 0) {
                        val slideOffsetY = ((h - placeable.height) * 0.28f).roundToInt()
                        placeable.placeRelative(0, slideOffsetY)
                    }
                }
            }
            .graphicsLayer {
                val s = 0.90f + 0.10f * openFrac
                scaleX = s
                scaleY = s
                alpha = openFrac
                clip = openFrac < 0.99f
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = line.timeMs != null
            ) { line.timeMs?.let(onSeekTo) }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = when {
            forceCentered || nextVocal?.isCentered == true -> Alignment.Center
            nextVocal?.isDuet == true -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        }
    ) {
        InstrumentalGapIndicator(progress = gapFrac, isActive = isGapOpen, style = style, visualizerBands = vizBands, liveVisualizer = liveVisualizer)
    }
}
@Composable
private fun LyricVocalRow(
    line: LyricLine,
    prevLine: LyricLine?,
    activeIndex: Int,
    livePosState: State<Long>,
    settings: AppSettings,
    lyricScale: Float,
    forceCentered: Boolean = false,
    onSeekTo: (Long) -> Unit
) {
    val rawStart = line.timeMs
    val rawEnd = line.endTimeMs ?: rawStart?.let { it + 2_800L }
    val isPlainInlineBg = line.isBackground && line.words.isEmpty() &&
        rawStart != null && prevLine != null && !prevLine.isBackground && prevLine.timeMs == rawStart
    val bgStartMs = if (isPlainInlineBg && rawStart != null && rawEnd != null) {
        rawStart + ((rawEnd - rawStart).coerceIn(600L, 6000L) * 0.36f).toLong()
    } else rawStart
    val bgEndMs = rawEnd
    val isBgAutoPop = line.isBackground && settings.separateBgVocals && bgStartMs != null && bgEndMs != null
    val isBgOpen by remember(line.index, isBgAutoPop, bgStartMs, bgEndMs) {
        derivedStateOf {
            if (!isBgAutoPop) true
            else {
                val p = livePosState.value
                p in (bgStartMs!! - 140L)..(bgEndMs!! + 160L)
            }
        }
    }
    val isBgSinging by remember(line.index, line.isBackground, bgStartMs, bgEndMs) {
        derivedStateOf {
            if (!line.isBackground || bgStartMs == null || bgEndMs == null) false
            else livePosState.value in (bgStartMs - 140L)..(bgEndMs + 160L)
        }
    }
    val secondaryFraction by animateFloatAsState(
        targetValue = if (isBgOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isBgOpen) 300 else 320,
            easing = SmoothEaseOut
        ),
        label = "bgSecFrac"
    )
    // Simultaneous overlapping vocal lines: if Line A is still within [startMs, endMs) when Line B starts,
    // keep Line A's highlight, scale, glow, and word-sweep running alongside Line B!
    val isMainOverlapSinging by remember(line.index, line.isBackground, rawStart, rawEnd) {
        derivedStateOf {
            if (line.isBackground || rawStart == null || rawEnd == null || rawEnd <= rawStart) false
            else {
                val p = livePosState.value
                p >= rawStart && p < rawEnd
            }
        }
    }
    val isActive = line.index == activeIndex || isBgSinging || isMainOverlapSinging
    val isUnplayed = activeIndex != -1 && line.index > activeIndex && !isActive && !line.isBackground
    val isCentered = forceCentered || line.isCentered
    val isDuetRight = !isCentered && line.isDuet
    val colAlignment = when {
        isCentered -> Alignment.CenterHorizontally
        isDuetRight -> Alignment.End
        else -> Alignment.Start
    }
    val textAlign = when {
        isCentered -> TextAlign.Center
        isDuetRight -> TextAlign.End
        else -> TextAlign.Start
    }
    val targetScale = when {
        line.isBackground -> 1.0f
        isActive && settings.enlargeActiveLyric -> 1.06f
        settings.enlargeActiveLyric -> 0.92f
        else -> 1.0f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 360, easing = SmoothEaseOut),
        label = "lScale"
    )
    val baseAlpha by animateFloatAsState(
        targetValue = when {
            line.isBackground -> if (isBgOpen) 0.86f else 0f
            isActive || activeIndex == -1 -> 1f
            else -> 0.36f
        },
        animationSpec = tween(durationMillis = 320, easing = SmoothEaseOut),
        label = "lAlpha"
    )
    val bgScale = if (line.isBackground) 0.76f else 1.0f
    val constantBaseSize = 22.5f * bgScale
    val whiteGlow = if (isActive && settings.glowingLyrics) {
        Shadow(
            color = Color.White.copy(alpha = if (line.isBackground) 0.26f else 0.42f),
            offset = Offset.Zero,
            blurRadius = 11f
        )
    } else null
    val blurMod = if (settings.blurUnplayedLyrics && isUnplayed && !settings.liteMode) {
        Modifier.blur(2.0.dp)
    } else Modifier
    val hasRealWordTiming = line.words.isNotEmpty()
    val hasWordRomaji = line.words.isNotEmpty() && line.words.any { !it.romanizedText.isNullOrBlank() }
    val romDisplayText = if (settings.romanizeLyrics) {
        if (hasWordRomaji) joinRomanizedWords(line.words)
        else line.romanizedText?.takeIf { it.isNotBlank() && !it.equals(line.text, ignoreCase = true) }
    } else null
    val transDisplayText = if (settings.translateLyrics) {
        line.translatedText?.takeIf { it.isNotBlank() && !it.equals(line.text, ignoreCase = true) }
    } else null
    val secFrac = if (isBgAutoPop) secondaryFraction else 1f
    if (isBgAutoPop && secFrac <= 0.005f) {
        Spacer(Modifier.fillMaxWidth().height(0.dp))
        return
    }
    Column(
        horizontalAlignment = colAlignment,
        modifier = Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val h = (placeable.height * secFrac).roundToInt()
                layout(placeable.width, h) {
                    if (h > 0) {
                        val slideOffsetY = ((h - placeable.height) * 0.28f).roundToInt()
                        placeable.placeRelative(0, slideOffsetY)
                    }
                }
            }
            .graphicsLayer {
                val secScale = 0.92f + 0.08f * secFrac
                scaleX = scale * secScale
                scaleY = scale * secScale
                transformOrigin = TransformOrigin(
                    pivotFractionX = when {
                        isCentered -> 0.5f
                        isDuetRight -> 1f
                        else -> 0f
                    },
                    pivotFractionY = 0.5f
                )
                alpha = baseAlpha * secFrac
                clip = isBgAutoPop && secFrac < 0.99f
            }
            .then(blurMod)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = line.timeMs != null
            ) { line.timeMs?.let(onSeekTo) }
            .padding(
                start = when {
                    isCentered -> 14.dp
                    isDuetRight -> 28.dp
                    else -> 4.dp
                },
                end = when {
                    isCentered -> 14.dp
                    isDuetRight -> 4.dp
                    else -> 28.dp
                },
                top = if (line.isBackground) 2.dp else 9.dp,
                bottom = if (line.isBackground) 6.dp else 9.dp
            )
    ) {
        val mainLitAlpha = if (line.isBackground) 0.86f else 1.0f
        val mainTextStyle = TextStyle(
            color = if (isActive) Color.White.copy(alpha = mainLitAlpha) else Color.White.copy(alpha = 0.72f),
            fontSize = (constantBaseSize * lyricScale).sp,
            fontWeight = if (line.isBackground) FontWeight.SemiBold else FontWeight.Bold,
            textAlign = textAlign,
            lineHeight = ((constantBaseSize + 7.5f) * lyricScale).sp,
            shadow = whiteGlow
        )
        if (isActive && settings.wordByWordLyrics && hasRealWordTiming) {
            SweepLyricText(
                text = line.text,
                sweepProvider = { computeLyricSweepFraction(line = line, posMs = livePosState.value) },
                style = mainTextStyle,
                dimAlpha = if (line.isBackground) 0.30f else 0.36f,
                litAlpha = mainLitAlpha,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(text = line.text, style = mainTextStyle, modifier = Modifier.fillMaxWidth())
        }
        if (!romDisplayText.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            val romSize = (constantBaseSize * 0.68f).coerceAtLeast(13.5f)
            val romStyle = TextStyle(
                color = if (isActive) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.56f),
                fontSize = (romSize * lyricScale).sp,
                fontWeight = FontWeight.Medium,
                textAlign = textAlign,
                lineHeight = ((romSize + 6f) * lyricScale).sp,
                shadow = if (isActive && settings.glowingLyrics) {
                    Shadow(color = Color.White.copy(alpha = 0.24f), offset = Offset.Zero, blurRadius = 8f)
                } else null
            )
            if (isActive && settings.wordByWordLyrics && hasWordRomaji) {
                SweepLyricText(
                    text = romDisplayText,
                    sweepProvider = {
                        computeRomanizedWordsSweepFraction(
                            words = line.words,
                            fallbackEndMs = (line.endTimeMs ?: ((line.timeMs ?: 0L) + 3_500L)),
                            posMs = livePosState.value
                        )
                    },
                    style = romStyle,
                    dimAlpha = 0.32f,
                    litAlpha = 0.90f,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(text = romDisplayText, style = romStyle, modifier = Modifier.fillMaxWidth())
            }
        }
        if (!transDisplayText.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            val transSize = (constantBaseSize * 0.66f).coerceAtLeast(13.5f)
            Text(
                text = transDisplayText,
                style = TextStyle(
                    color = if (isActive) Color.White.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.48f),
                    fontSize = (transSize * lyricScale).sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = textAlign,
                    lineHeight = ((transSize + 6.5f) * lyricScale).sp
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
@Composable
private fun InstrumentalGapIndicator(
    progress: Float,
    isActive: Boolean,
    style: InstrumentalStyle = InstrumentalStyle.DOTS,
    visualizerBands: FloatArray? = null,
    liveVisualizer: Boolean = true
) {
    val clamped = progress.coerceIn(0f, 1f)
    // Live audio FFT visualizer applies STRICTLY to Ribbon Bar; Dots & Loading Bar stay clean and smooth!
    val liveEnergy = remember(visualizerBands, liveVisualizer, isActive, style) {
        if (style == InstrumentalStyle.RIBBON && liveVisualizer && isActive && visualizerBands != null && visualizerBands.isNotEmpty()) {
            var sum = 0f
            for (v in visualizerBands) sum += v
            (sum / visualizerBands.size).coerceIn(0f, 1f)
        } else 0f
    }
    when (style) {
        InstrumentalStyle.DOTS -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 3) {
                    val segStart = i / 3f
                    val segEnd = (i + 1) / 3f
                    val dotProgress = if (isActive) {
                        ((clamped - segStart) / (segEnd - segStart)).coerceIn(0f, 1f)
                    } else 0f
                    val dotAlpha = if (isActive) {
                        (0.28f + 0.72f * dotProgress).coerceIn(0f, 1f)
                    } else 0.35f
                    val dotScale = if (isActive && dotProgress > 0f && dotProgress < 1f) {
                        1.0f + 0.24f * sin(dotProgress * PI.toFloat())
                    } else if (isActive && dotProgress >= 1f) {
                        1.06f
                    } else 0.88f
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .scale(dotScale)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = dotAlpha))
                    )
                }
            }
        }
        InstrumentalStyle.BAR -> {
            Box(
                modifier = Modifier
                    .width(134.dp)
                    .height(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(clamped)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        Color.White
                                    )
                                )
                            )
                    )
                }
            }
        }
        InstrumentalStyle.RIBBON -> {
            var ribbonPhase by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(isActive) {
                if (isActive) {
                    var lastNs = 0L
                    while (isActive) {
                        withFrameNanos { ns ->
                            if (lastNs != 0L) {
                                val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                                ribbonPhase = (ribbonPhase + dt * 6.2f) % (200f * PI).toFloat()
                            }
                            lastNs = ns
                        }
                    }
                }
            }
            Canvas(
                modifier = Modifier
                    .width(146.dp)
                    .height(22.dp)
            ) {
                val w = size.width
                val cy = size.height * 0.5f
                val playX = clamped * w
                val baseAmp = if (liveVisualizer) (2.0f + 5.2f * liveEnergy).dp.toPx() else 3.2.dp.toPx()
                val wavelength = 24.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, cy),
                    end = Offset(w, cy),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                if (playX > 2f) {
                    val backPath = Path()
                    val frontPath = Path()
                    val steps = 32
                    for (i in 0..steps) {
                        val u = i.toFloat() / steps.toFloat()
                        val x = u * playX
                        val env = sin(u * PI.toFloat()).coerceAtLeast(0f)
                        val localEnergy = if (liveVisualizer && visualizerBands != null && visualizerBands.isNotEmpty()) {
                            val bIdx = (u * (visualizerBands.size - 1)).roundToInt().coerceIn(0, visualizerBands.lastIndex)
                            0.55f + 0.85f * visualizerBands[bIdx].coerceIn(0f, 1f)
                        } else 1.0f
                        val amp = (baseAmp * localEnergy).coerceAtMost(size.height * 0.44f)
                        val yBack = cy + sin((x / wavelength) * (2f * PI.toFloat()) - ribbonPhase + 1.4f) * (amp * 0.85f) * env
                        val yFront = cy + sin((x / wavelength) * (2f * PI.toFloat()) - ribbonPhase) * amp * env
                        if (i == 0) {
                            backPath.moveTo(x, yBack)
                            frontPath.moveTo(x, yFront)
                        } else {
                            backPath.lineTo(x, yBack)
                            frontPath.lineTo(x, yFront)
                        }
                    }
                    drawPath(
                        path = backPath,
                        color = Color.White.copy(alpha = 0.34f),
                        style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = frontPath,
                        color = Color.White.copy(alpha = 0.95f),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = (3.2f + if (liveVisualizer) liveEnergy * 1.4f else 0f).dp.toPx(),
                        center = Offset(playX.coerceIn(3f, w - 3f), cy)
                    )
                }
            }
        }
    }
}
private fun joinRomanizedWords(words: List<LyricWord>): String {
    val sb = StringBuilder()
    words.forEach { w ->
        val piece = (w.romanizedText ?: w.text).trim()
        if (piece.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(piece)
        }
    }
    return sb.toString().trim()
}
private fun computeWordsSweepFraction(
    words: List<LyricWord>,
    fallbackEndMs: Long,
    posMs: Long
): Float {
    if (words.isEmpty()) return 1f
    val totalChars = words.sumOf { it.text.length + if (it.trailingSpace) 1 else 0 }.coerceAtLeast(1)
    var accChars = 0
    for (i in words.indices) {
        val w = words[i]
        val wStart = w.timeMs
        val rawEnd = if (w.endTimeMs > wStart) w.endTimeMs else (words.getOrNull(i + 1)?.timeMs ?: fallbackEndMs)
        val wEnd = rawEnd.coerceAtLeast(wStart + 80L)
        val wLen = w.text.length + if (w.trailingSpace) 1 else 0
        if (posMs < wStart) return (accChars.toFloat() / totalChars.toFloat()).coerceIn(0f, 1f)
        if (posMs <= wEnd) {
            val within = ((posMs - wStart).toFloat() / (wEnd - wStart).toFloat()).coerceIn(0f, 1f)
            return ((accChars + within * wLen) / totalChars.toFloat()).coerceIn(0f, 1f)
        }
        accChars += wLen
    }
    return 1f
}
private fun computeRomanizedWordsSweepFraction(
    words: List<LyricWord>,
    fallbackEndMs: Long,
    posMs: Long
): Float {
    if (words.isEmpty()) return 1f
    val pieces = words.map { (it.romanizedText ?: it.text).trim() }
    val totalChars = pieces.sumOf { it.length + 1 }.coerceAtLeast(1)
    var accChars = 0
    for (i in words.indices) {
        val w = words[i]
        val wStart = w.timeMs
        val rawEnd = if (w.endTimeMs > wStart) w.endTimeMs else (words.getOrNull(i + 1)?.timeMs ?: fallbackEndMs)
        val wEnd = rawEnd.coerceAtLeast(wStart + 80L)
        val wLen = pieces[i].length + 1
        if (posMs < wStart) return (accChars.toFloat() / totalChars.toFloat()).coerceIn(0f, 1f)
        if (posMs <= wEnd) {
            val within = ((posMs - wStart).toFloat() / (wEnd - wStart).toFloat()).coerceIn(0f, 1f)
            return ((accChars + within * wLen) / totalChars.toFloat()).coerceIn(0f, 1f)
        }
        accChars += wLen
    }
    return 1f
}
private fun computeLyricSweepFraction(line: LyricLine, posMs: Long): Float {
    val startMs = line.timeMs ?: return 1f
    val endMs = (line.endTimeMs ?: (startMs + 3_500L)).coerceAtLeast(startMs + 350L)
    if (line.words.isNotEmpty()) return computeWordsSweepFraction(line.words, endMs, posMs)
    return 1f
}
@Composable
private fun SweepLyricText(
    text: String,
    sweepProvider: () -> Float,
    style: TextStyle,
    dimAlpha: Float = 0.34f,
    litAlpha: Float = 1.0f,
    maxLines: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier
) {
    var layoutResult by remember(text, style.fontSize) { mutableStateOf<TextLayoutResult?>(null) }
    Box(modifier = modifier) {
        Text(
            text = text,
            style = style.copy(color = Color.White.copy(alpha = dimAlpha), shadow = null),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layoutResult = it },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = text,
            style = style.copy(color = Color.White.copy(alpha = litAlpha)),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val layout = layoutResult ?: return@drawWithContent
                    val lineCount = layout.lineCount
                    if (lineCount <= 0) return@drawWithContent
                    val totalChars = text.length.coerceAtLeast(1).toFloat()
                    val targetCharPos = sweepProvider().coerceIn(0f, 1f) * totalChars
                    for (i in 0 until lineCount) {
                        val lineStart = layout.getLineStart(i).toFloat()
                        val lineEnd = layout.getLineEnd(i, visibleEnd = true).toFloat().coerceAtLeast(lineStart + 1f)
                        val top = if (i == 0) 0f else layout.getLineTop(i)
                        val bottom = if (i == lineCount - 1) size.height else layout.getLineBottom(i)
                        val bandHeight = (bottom - top).coerceAtLeast(1f)
                        if (targetCharPos <= lineStart) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(0f, top),
                                size = Size(size.width, bandHeight),
                                blendMode = BlendMode.DstOut
                            )
                        } else if (targetCharPos < lineEnd) {
                            val lineLeft = layout.getLineLeft(i)
                            val lineRight = layout.getLineRight(i).coerceAtLeast(lineLeft + 1f)
                            val lineFrac = ((targetCharPos - lineStart) / (lineEnd - lineStart)).coerceIn(0f, 1f)
                            val sweepX = lineLeft + (lineRight - lineLeft) * lineFrac
                            val feather = ((lineRight - lineLeft) * 0.14f).coerceIn(22f, 70f)
                            val gradStart = (sweepX - feather * 0.5f).coerceAtLeast(0f)
                            val gradEnd = (sweepX + feather).coerceAtLeast(gradStart + 1f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(Color.Transparent, Color.Black),
                                    startX = gradStart,
                                    endX = gradEnd
                                ),
                                topLeft = Offset(0f, top),
                                size = Size(size.width, bandHeight),
                                blendMode = BlendMode.DstOut
                            )
                        }
                    }
                }
        )
    }
}
// =========================================================
// 7. YT MUSIC DUAL-QUEUE & MIX OVERLAY (Queue A Top + Mood Chips + Queue B Bottom)
// =========================================================
@Composable
fun QueueOverlay(
    state: PlayerUiState,
    onClose: () -> Unit,
    onResetQueue: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onStartMix: () -> Unit = {},
    onExitMix: () -> Unit = {},
    onSelectMixMood: (MixMood) -> Unit = {},
    onPlayBottomQueueIndex: (Int) -> Unit = {},
    onRemoveBottomQueueIndex: (Int) -> Unit = {},
    onMoveBottomQueueItem: (Int, Int) -> Unit = { _, _ -> },
    embedded: Boolean = false
) {
    val config = LocalConfiguration.current
    val isLandscapeSplit = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val accent = state.effectivePlayerAccent
    val lite = state.settings.liteMode
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowStepPx = with(density) { 74.dp.toPx() }
    val swipeThresholdPx = with(density) { 95.dp.toPx() }
    val trackMap = remember(state.playlist) { state.playlist.associateBy { it.id } }
    val latestQueue by rememberUpdatedState(state.queue)
    val latestBottomQueue by rememberUpdatedState(state.mixState.bottomQueue)
    val isMix = state.mixState.active
    var draggingUid by remember { mutableStateOf<Long?>(null) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    var draggingBottomUid by remember { mutableStateOf<Long?>(null) }
    var dragBottomAccumY by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()
    var scrollTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(scrollTrigger, isMix) {
        val targetIdx = when {
            state.queuePos in state.queue.indices -> state.queuePos
            state.currentTrackId != null -> state.queue.indexOfFirst { it.trackId == state.currentTrackId }
            else -> -1
        }
        if (targetIdx in state.queue.indices) {
            listState.scrollToItem(index = (targetIdx - 1).coerceAtLeast(0))
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .let {
                if (embedded) it else it
                    .background(Color(0x8C050508))
                    .let { m -> if (!isLandscapeSplit) m.windowInsetsPadding(WindowInsets.statusBars) else m }
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CircleGlassButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = "Back",
                onClick = onClose,
                liteMode = lite
            )
            CapsuleTitle(
                text = if (isMix) "Mix Queue" else "Up Next",
                liteMode = lite,
                blurEnabled = true
            )
            CircleGlassButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = if (isMix) "Refresh Mix" else "Reset Queue",
                onClick = {
                    onResetQueue()
                    scrollTrigger++
                },
                iconSize = 18.dp,
                liteMode = lite
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when {
                    isMix && state.playMode == PlayMode.LOOP_ALL -> "Top Queue • Looping Mix Queue"
                    isMix -> "Top Queue • Swipe to remove • Hold to reorder"
                    else -> "Swipe left/right to remove • Hold & drag to reorder"
                },
                color = if (isMix && state.playMode == PlayMode.LOOP_ALL) accent else Color.White.copy(alpha = 0.58f),
                fontSize = 11.5.sp,
                fontWeight = if (isMix && state.playMode == PlayMode.LOOP_ALL) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val mixBtnInt = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .bouncyPressScale(mixBtnInt, pressedScale = 0.92f)
                    .clip(CircleShape)
                    .background(if (isMix) Color.White.copy(alpha = 0.16f) else accent.copy(alpha = 0.22f))
                    .fluidRimBorder(
                        shape = CircleShape,
                        accentOverride = if (!isMix) accent else null,
                        liteMode = lite,
                        isDark = true
                    )
                    .touchContourGlow(shape = CircleShape, glowColor = accent, active = !isMix, liteMode = lite)
                    .clickable(interactionSource = mixBtnInt, indication = null) { if (isMix) onExitMix() else onStartMix() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isMix) "Exit Mix" else "Start Mix",
                    color = if (isMix) Color.White else accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (state.queue.isEmpty() && (!isMix || state.mixState.bottomQueue.isEmpty())) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Queue is empty.", color = Color.White.copy(alpha = 0.65f), fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 56.dp),
                userScrollEnabled = draggingUid == null && draggingBottomUid == null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.06f to Color.Black,
                                0.90f to Color.Black,
                                1.0f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                // ---- TOP QUEUE (Queue A — active / current mix queue) ----
                itemsIndexed(state.queue, key = { _, entry -> "top_${entry.uid}" }) { qIdx, entry ->
                    val track = trackMap[entry.trackId] ?: return@itemsIndexed
                    val isCurrent = qIdx == state.queuePos && entry.trackId == state.currentTrackId
                    val isDragging = draggingUid == entry.uid
                    var swipeX by remember(entry.uid) { mutableFloatStateOf(0f) }
                    val isDanger = abs(swipeX) > swipeThresholdPx * 0.9f
                    val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                    QueueTrackRow(
                        track = track,
                        thumb = thumb,
                        isCurrent = isCurrent,
                        isPlaying = state.isPlaying,
                        isDragging = isDragging,
                        isDanger = isDanger,
                        swipeX = swipeX,
                        dragAccumY = dragAccumY,
                        swipeThresholdPx = swipeThresholdPx,
                        accent = accent,
                        modifier = Modifier
                            .pointerInput(entry.uid) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (abs(swipeX) > swipeThresholdPx) {
                                            val currentIdx = latestQueue.indexOfFirst { it.uid == entry.uid }
                                            if (currentIdx != -1) onRemoveQueueIndex(currentIdx)
                                        }
                                        swipeX = 0f
                                    },
                                    onDragCancel = { swipeX = 0f },
                                    onHorizontalDrag = { change, dragAmount ->
                                        if (draggingUid == null && draggingBottomUid == null) {
                                            change.consume()
                                            swipeX += dragAmount
                                        }
                                    }
                                )
                            }
                            .pointerInput(entry.uid) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingUid = entry.uid
                                        dragAccumY = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = {
                                        draggingUid = null
                                        dragAccumY = 0f
                                    },
                                    onDragCancel = {
                                        draggingUid = null
                                        dragAccumY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragAccumY += dragAmount.y
                                        val q = latestQueue
                                        val curIdx = q.indexOfFirst { it.uid == entry.uid }
                                        if (curIdx != -1) {
                                            if (dragAccumY < -rowStepPx && curIdx > 0) {
                                                onMoveQueueItem(curIdx, curIdx - 1)
                                                dragAccumY += rowStepPx
                                            } else if (dragAccumY > rowStepPx && curIdx < q.lastIndex) {
                                                onMoveQueueItem(curIdx, curIdx + 1)
                                                dragAccumY -= rowStepPx
                                            }
                                        }
                                    }
                                )
                            }
                            .clickable {
                                if (draggingUid == null && draggingBottomUid == null) {
                                    val idx = latestQueue.indexOfFirst { it.uid == entry.uid }
                                    if (idx != -1) onPlayQueueIndex(idx)
                                }
                            }
                    )
                }
                // ---- YT MUSIC MOOD CHIPS + BOTTOM QUEUE (Queue B) ----
                if (isMix) {
                    item(key = "mix_mood_chips") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalEdgeFade(leftFade = 0.04f, rightFade = 0.06f)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp)
                            ) {
                                MixMood.entries.forEach { mood ->
                                    val selected = state.mixState.selectedMood == mood
                                    val chipLabel = if (mood == MixMood.LANGUAGE) {
                                        state.mixState.dynamicLanguageLabel
                                    } else mood.defaultLabel
                                    val chipInt = remember { MutableInteractionSource() }
                                    Box(
                                        modifier = Modifier
                                            .bouncyPressScale(chipInt, pressedScale = 0.93f)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.12f))
                                            .touchContourGlow(shape = CircleShape, glowColor = Color.White, active = selected, liteMode = lite)
                                            .clickable(interactionSource = chipInt, indication = null) { onSelectMixMood(mood) }
                                            .padding(horizontal = 15.dp, vertical = 7.5.dp)
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            color = if (selected) Color(0xFF101116) else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            val moodNote = when (val m = state.mixState.selectedMood) {
                                null -> "Up Next • AutoMix & Vibe Match"
                                MixMood.LANGUAGE -> "Up Next • ${state.mixState.dynamicLanguageLabel} Only"
                                else -> "Up Next • ${m.defaultLabel} (tap chip again for Default)"
                            }
                            Text(
                                text = moodNote,
                                color = Color.White.copy(alpha = 0.60f),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                    if (state.mixState.bottomQueue.isEmpty()) {
                        item(key = "mix_bottom_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching tracks in your library for this mood.",
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        itemsIndexed(state.mixState.bottomQueue, key = { _, entry -> "bot_${entry.uid}" }) { _, entry ->
                            val track = trackMap[entry.trackId] ?: return@itemsIndexed
                            val isDragging = draggingBottomUid == entry.uid
                            var swipeX by remember(entry.uid) { mutableFloatStateOf(0f) }
                            val isDanger = abs(swipeX) > swipeThresholdPx * 0.9f
                            val thumb = rememberTrackThumb(track.artworkPath, state.artworkRevision)
                            QueueTrackRow(
                                track = track,
                                thumb = thumb,
                                isCurrent = false,
                                isPlaying = false,
                                isDragging = isDragging,
                                isDanger = isDanger,
                                swipeX = swipeX,
                                dragAccumY = dragBottomAccumY,
                                swipeThresholdPx = swipeThresholdPx,
                                accent = accent,
                                modifier = Modifier
                                    .pointerInput(entry.uid) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                if (abs(swipeX) > swipeThresholdPx) {
                                                    val idx = latestBottomQueue.indexOfFirst { it.uid == entry.uid }
                                                    if (idx != -1) onRemoveBottomQueueIndex(idx)
                                                }
                                                swipeX = 0f
                                            },
                                            onDragCancel = { swipeX = 0f },
                                            onHorizontalDrag = { change, dragAmount ->
                                                if (draggingUid == null && draggingBottomUid == null) {
                                                    change.consume()
                                                    swipeX += dragAmount
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(entry.uid) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingBottomUid = entry.uid
                                                dragBottomAccumY = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragEnd = {
                                                draggingBottomUid = null
                                                dragBottomAccumY = 0f
                                            },
                                            onDragCancel = {
                                                draggingBottomUid = null
                                                dragBottomAccumY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragBottomAccumY += dragAmount.y
                                                val bq = latestBottomQueue
                                                val curIdx = bq.indexOfFirst { it.uid == entry.uid }
                                                if (curIdx != -1) {
                                                    if (dragBottomAccumY < -rowStepPx && curIdx > 0) {
                                                        onMoveBottomQueueItem(curIdx, curIdx - 1)
                                                        dragBottomAccumY += rowStepPx
                                                    } else if (dragBottomAccumY > rowStepPx && curIdx < bq.lastIndex) {
                                                        onMoveBottomQueueItem(curIdx, curIdx + 1)
                                                        dragBottomAccumY -= rowStepPx
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    .clickable {
                                        if (draggingUid == null && draggingBottomUid == null) {
                                            val idx = latestBottomQueue.indexOfFirst { it.uid == entry.uid }
                                            if (idx != -1) onPlayBottomQueueIndex(idx)
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun QueueTrackRow(
    track: Track,
    thumb: ImageBitmap?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDragging: Boolean,
    isDanger: Boolean,
    swipeX: Float,
    dragAccumY: Float,
    swipeThresholdPx: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                translationX = if (isDragging) 0f else swipeX
                translationY = if (isDragging) dragAccumY else 0f
                scaleX = if (isDragging) 1.03f else 1f
                scaleY = if (isDragging) 1.03f else 1f
                alpha = if (!isDragging) (1f - abs(swipeX) / (swipeThresholdPx * 2.5f)).coerceIn(0.25f, 1f) else 1f
            }
            .clip(RoundedCornerShape(22.dp))
            .background(
                when {
                    isDragging -> Color(0xF520222C)
                    isDanger -> Color(0x44FF4646)
                    isCurrent -> accent.copy(alpha = 0.20f)
                    else -> Color.White.copy(alpha = 0.07f)
                }
            )
            .touchContourGlow(
                shape = RoundedCornerShape(22.dp),
                glowColor = if (isDanger) Color(0xFFFF5555) else accent,
                active = isCurrent || isDragging || isDanger
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        ArtworkBox(bitmap = thumb, modifier = Modifier.size(46.dp), shape = RoundedCornerShape(12.dp), iconSize = 20.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isCurrent) accent else Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(track.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isCurrent) {
            AnimatedVisualizer(isPlaying = isPlaying, accent = accent)
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            Icons.Rounded.DragHandle,
            contentDescription = "Reorder",
            tint = Color.White.copy(alpha = 0.30f),
            modifier = Modifier.size(20.dp)
        )
    }
}

// =========================================================
// 8. COLOROS 17 LOCKSCREEN PLAYER APPEARANCE (DIY GPU BLUR)
// =========================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Co17LockscreenPlayerOverlay(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    onDismiss: () -> Unit,
    onTitlePillClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCyclePlayMode: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenLyricsMenu: () -> Unit,
    onFetchOnlineLyrics: () -> Unit,
    onToggleRomanizeLyrics: (Boolean) -> Unit,
    onToggleTranslateLyrics: (Boolean) -> Unit,
    onOpenMix: () -> Unit,
    onAnimatedCoverFailed: (String) -> Unit,
    onOpenQueue: () -> Unit,
    queuePane: @Composable (onClose: () -> Unit) -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val lite = state.settings.liteMode
    val accent = state.effectivePlayerAccent
    val track = state.currentTrack
    val lockscreenBlurState = rememberBackdropBlurState(
        blurRadius = 16.dp,
        saturationBoost = 1.48f,
        brightnessGain = 1.08f
    )
    val playerScope = rememberCoroutineScope()
    val verticalDragY = remember { Animatable(0f) }

    var lyricsExpanded by remember { mutableStateOf(false) }
    var sideQueueOpen by remember { mutableStateOf(false) }

    val lyricsAnim by animateFloatAsState(
        targetValue = if (lyricsExpanded) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
        label = "lockscreenLyricsExpand"
    )

    val openQueue by rememberUpdatedState<() -> Unit> {
        if (isLandscape) sideQueueOpen = !sideQueueOpen else onOpenQueue()
    }
    val openMix by rememberUpdatedState<() -> Unit> {
        onOpenMix()
        if (isLandscape) sideQueueOpen = true
    }

    androidx.activity.compose.BackHandler(enabled = lyricsExpanded || (isLandscape && sideQueueOpen)) {
        when {
            isLandscape && sideQueueOpen -> sideQueueOpen = false
            lyricsExpanded -> lyricsExpanded = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val y = verticalDragY.value
                translationY = if (y >= 0f) y * 0.24f else y * 0.16f
                alpha = if (y > 0f && !lyricsExpanded) (1f - (y / 440f)).coerceIn(0.18f, 1f) else 1f
            }
            .pointerInput(lyricsExpanded) {
                detectVerticalDragGestures(
                    onDragStart = { playerScope.launch { verticalDragY.stop() } },
                    onDragEnd = {
                        val y = verticalDragY.value
                        if (y > 135f) {
                            if (lyricsExpanded) {
                                lyricsExpanded = false
                                playerScope.launch {
                                    verticalDragY.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
                                }
                            } else {
                                onDismiss()
                            }
                        } else if (y < -125f && !lyricsExpanded) {
                            playerScope.launch {
                                verticalDragY.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 420f))
                            }
                            openQueue()
                        } else {
                            playerScope.launch {
                                verticalDragY.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f))
                            }
                        }
                    },
                    onDragCancel = {
                        playerScope.launch {
                            verticalDragY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 400f))
                        }
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!lyricsExpanded || dragAmount > 0f) {
                            playerScope.launch {
                                val next = (verticalDragY.value + dragAmount).coerceIn(-220f, 420f)
                                verticalDragY.snapTo(next)
                            }
                        }
                    }
                )
            }
    ) {
        // 1. DIY GPU BLUR SOURCE LAYER: Sharp mirrored canvas + ONE extending blur layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .backdropBlurSource(state = lockscreenBlurState, enabled = !lite)
        ) {
            MirroredLockscreenBackdrop(
                artwork = state.currentArtwork,
                blurredArtwork = state.currentBlurredArtwork,
                animatedCoverUrl = if (state.settings.animatedCovers && !lite) track?.animatedCoverUrl else null,
                isPlaying = state.isPlaying,
                artBgColor = state.palette.artBgColor,
                accentColor = accent,
                isLandscape = isLandscape,
                lyricsFadeFrac = lyricsAnim,
                liteMode = lite,
                onNext = onNext,
                onPrev = onPrev,
                onAnimatedCoverError = { track?.id?.let(onAnimatedCoverFailed) }
            )
        }

        // 2. FOREGROUND GLASS LAYER (Real Blurred Glass Text + Dark Clear Live-Blurred Card & Pills!)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .let { if (!isLandscape) it.windowInsetsPadding(WindowInsets.statusBars) else it }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = if (isLandscape) 24.dp else 18.dp)
                .padding(top = if (isLandscape) 10.dp else 14.dp, bottom = if (isLandscape) 12.dp else 18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTitlePillClick
                    )
                    .padding(horizontal = 4.dp, vertical = if (isLandscape) 2.dp else 4.dp)
            ) {
                LockscreenFrostedGlassText(
                    text = track?.artist ?: "Artist",
                    blurState = lockscreenBlurState,
                    liteMode = lite,
                    fontSize = if (isLandscape) 12.sp else 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    frostTopAlpha = 0.56f,
                    frostBotAlpha = 0.34f,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(2.dp))
                val dynamicTitleSp = if (isLandscape) {
                    (28f - 7f * lyricsAnim).sp
                } else {
                    (36f - 11f * lyricsAnim).sp
                }
                LockscreenFrostedGlassText(
                    text = track?.title ?: "Select a Track",
                    blurState = lockscreenBlurState,
                    liteMode = lite,
                    fontSize = dynamicTitleSp,
                    fontWeight = FontWeight.ExtraBold,
                    frostTopAlpha = 0.68f,
                    frostBotAlpha = 0.40f,
                    letterSpacing = (-0.8f + 0.5f * lyricsAnim).sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (lyricsAnim > 0.02f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = lyricsAnim
                                val s = 0.94f + 0.06f * lyricsAnim
                                scaleX = s
                                scaleY = s
                            }
                    ) {
                        SyncedLyricsList(
                            lyrics = state.syncedLyrics,
                            progressFlow = progressFlow,
                            visualizerBandsFlow = visualizerBandsFlow,
                            settings = state.settings,
                            accent = accent,
                            isPlaying = state.isPlaying,
                            isFetchingLyrics = state.isFetchingLyrics,
                            onSeekTo = onSeekTo,
                            onFetchOnlineLyrics = onFetchOnlineLyrics,
                            forceCentered = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            LockscreenFloatingControlCard(
                state = state,
                progressFlow = progressFlow,
                visualizerBandsFlow = visualizerBandsFlow,
                blurState = lockscreenBlurState,
                accent = accent,
                liteMode = lite,
                compact = isLandscape,
                onSeekTo = onSeekTo,
                onPrev = onPrev,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onOpenMix = { openMix() },
                onOpenQueue = { openQueue() }
            )

            Spacer(Modifier.height(if (isLandscape) 8.dp else 11.dp))

            LockscreenBottomActionRow(
                state = state,
                progressFlow = progressFlow,
                visualizerBandsFlow = visualizerBandsFlow,
                blurState = lockscreenBlurState,
                accent = accent,
                liteMode = lite,
                lyricsExpanded = lyricsExpanded,
                onToggleFavorite = onToggleFavorite,
                onCyclePlayMode = onCyclePlayMode,
                onExpandLyrics = { lyricsExpanded = true },
                onCollapseLyrics = { lyricsExpanded = false },
                onToggleTranslate = { onToggleTranslateLyrics(!state.settings.translateLyrics) },
                onToggleRomanize = { onToggleRomanizeLyrics(!state.settings.romanizeLyrics) },
                onRefreshLyrics = onFetchOnlineLyrics
            )
        }

        if (isLandscape) {
            AnimatedVisibility(
                visible = sideQueueOpen,
                enter = slideInVertically(tween(320, easing = SmoothEaseOut)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.50f)
                    .fillMaxHeight()
                    .background(Color(0xD60C0D12))
                    .padding(16.dp)
            ) {
                queuePane { sideQueueOpen = false }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LockscreenFrostedGlassText(
    text: String,
    blurState: BackdropBlurState?,
    liteMode: Boolean,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    frostTopAlpha: Float = 0.60f,
    frostBotAlpha: Float = 0.34f,
    letterSpacing: TextUnit = (-0.3).sp,
    modifier: Modifier = Modifier
) {
    val textLayer = rememberGraphicsLayer()
    val targetCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val lastRelRef = remember { arrayOf(Offset.Zero) }
    val canRealBlur = !liteMode &&
        blurState != null &&
        blurState.isReady &&
        !blurState.isRecording &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier
            .onGloballyPositioned { coords -> targetCoordsRef[0] = coords }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.00f to Color.Transparent,
                        0.10f to Color.Black,
                        0.90f to Color.Black,
                        1.00f to Color.Transparent
                    ),
                    blendMode = BlendMode.DstIn
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    if (size.width < 1f || size.height < 1f) return@drawWithContent
                    if (!canRealBlur) {
                        drawContent()
                        return@drawWithContent
                    }
                    textLayer.blendMode = BlendMode.SrcOver
                    textLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    val sCoords = blurState!!.sourceCoordinates
                    val tCoords = targetCoordsRef[0]
                    val rel = if (sCoords != null && sCoords.isAttached && tCoords != null && tCoords.isAttached) {
                        val p = runCatching { sCoords.localPositionOf(tCoords, Offset.Zero) }
                            .getOrElse { lastRelRef[0] }
                        lastRelRef[0] = p
                        p
                    } else {
                        lastRelRef[0]
                    }
                    translate(left = -rel.x, top = -rel.y - 8f) {
                        drawLayer(blurState.blurredLayer)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = frostTopAlpha),
                                Color.White.copy(alpha = frostBotAlpha),
                                Color.White.copy(alpha = frostTopAlpha * 0.78f)
                            )
                        )
                    )
                    textLayer.blendMode = BlendMode.DstIn
                    drawLayer(textLayer)
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = fontSize,
                fontWeight = fontWeight,
                letterSpacing = letterSpacing,
                maxLines = 1,
                textAlign = TextAlign.Center,
                color = if (canRealBlur) Color.White else Color.White.copy(alpha = 0.88f),
                style = if (canRealBlur) {
                    TextStyle.Default
                } else {
                    TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.30f),
                            offset = Offset(0f, 2f),
                            blurRadius = 10f
                        )
                    )
                },
                modifier = Modifier
                    .padding(horizontal = 18.dp)
                    .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 1600)
            )
        }
    }
}

@Composable
private fun MirroredLockscreenBackdrop(
    artwork: ImageBitmap?,
    blurredArtwork: ImageBitmap?,
    animatedCoverUrl: String?,
    isPlaying: Boolean,
    artBgColor: Color,
    accentColor: Color,
    isLandscape: Boolean,
    lyricsFadeFrac: Float,
    liteMode: Boolean,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onAnimatedCoverError: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragX = remember { Animatable(0f) }

    val sharpLayer = rememberGraphicsLayer()
    val singleBlurLayer = rememberGraphicsLayer()
    val maskedBlurLayer = rememberGraphicsLayer()
    val singleBlurEffect = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val px = with(density) { 20.dp.toPx() }.coerceAtLeast(1f)
            AndroidRenderEffect.createBlurEffect(px, px, AndroidShader.TileMode.CLAMP)
                .asComposeRenderEffect()
        } else null
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0E))
    ) {
        val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val totalH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        if (artwork == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                artBgColor.copy(alpha = 0.92f),
                                accentColor.copy(alpha = 0.35f),
                                Color(0xFF06060A)
                            )
                        )
                    )
            )
            return@BoxWithConstraints
        }

        val coverSidePx = if (!isLandscape) {
            totalW.coerceAtMost(totalH * 0.545f)
        } else {
            totalH.coerceAtMost(totalW * 0.56f)
        }
        val coverTopPx = if (!isLandscape) (totalH * 0.175f).coerceAtLeast(0f) else ((totalH - coverSidePx) * 0.5f).coerceAtLeast(0f)
        val coverBottomPx = (coverTopPx + coverSidePx).coerceAtMost(totalH)
        val coverLeftPx = ((totalW - coverSidePx) * 0.5f).coerceAtLeast(0f)
        val coverRightPx = (coverLeftPx + coverSidePx).coerceAtMost(totalW)

        val coverSideDp = with(density) { coverSidePx.toDp() }
        val useSingleGpuBlur = !liteMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && singleBlurEffect != null

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(lyricsFadeFrac < 0.2f) {
                    if (lyricsFadeFrac >= 0.2f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { scope.launch { dragX.stop() } },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { dragX.snapTo((dragX.value + amount).coerceIn(-totalW, totalW)) }
                        },
                        onDragEnd = {
                            val x = dragX.value
                            val threshold = (totalW * 0.22f).coerceIn(90f, 180f)
                            if (x < -threshold) onNext()
                            else if (x > threshold) onPrev()
                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 380f)) }
                        },
                        onDragCancel = {
                            scope.launch { dragX.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 380f)) }
                        }
                    )
                }
                .drawWithContent {
                    if (!useSingleGpuBlur || size.width < 1f || size.height < 1f) {
                        drawContent()
                        return@drawWithContent
                    }
                    sharpLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(sharpLayer)

                    singleBlurLayer.renderEffect = singleBlurEffect
                    singleBlurLayer.record {
                        drawLayer(sharpLayer)
                    }

                    val midAlpha = lyricsFadeFrac.coerceIn(0f, 1f)
                    maskedBlurLayer.compositingStrategy =
                        androidx.compose.ui.graphics.layer.CompositingStrategy.Offscreen
                    maskedBlurLayer.record {
                        drawLayer(singleBlurLayer)
                        if (!isLandscape) {
                            val topFrac = (coverTopPx / totalH).coerceIn(0.06f, 0.42f)
                            val botFrac = (coverBottomPx / totalH).coerceIn(0.58f, 0.92f)
                            val topFeather = 0.075f
                            val botFeather = 0.040f
                            val innerTop = (topFrac + topFeather).coerceAtMost(0.49f)
                            val innerBot = (botFrac - botFeather).coerceAtLeast(0.52f)
                            val botOuter = (botFrac + 0.035f).coerceAtMost(0.96f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.Black,
                                    (topFrac - 0.01f).coerceAtLeast(0.01f) to Color.Black,
                                    innerTop to Color.Black.copy(alpha = midAlpha),
                                    innerBot to Color.Black.copy(alpha = midAlpha),
                                    botOuter to Color.Black,
                                    1.00f to Color.Black
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        } else {
                            val leftFrac = (coverLeftPx / totalW).coerceIn(0.04f, 0.42f)
                            val rightFrac = (coverRightPx / totalW).coerceIn(0.55f, 0.92f)
                            val feather = 0.08f
                            val innerL = (leftFrac + feather).coerceAtMost(0.49f)
                            val innerR = (rightFrac - feather).coerceAtLeast(0.51f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.00f to Color.Black,
                                    (leftFrac - 0.01f).coerceAtLeast(0.01f) to Color.Black,
                                    innerL to Color.Black.copy(alpha = midAlpha),
                                    innerR to Color.Black.copy(alpha = midAlpha),
                                    (rightFrac + 0.01f).coerceAtMost(0.99f) to Color.Black,
                                    1.00f to Color.Black
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
                    drawLayer(maskedBlurLayer)
                }
        ) {
            if (!isLandscape) {
                val topMirrorSizePx = maxOf(coverSidePx, coverTopPx)
                val botMirrorSizePx = maxOf(coverSidePx, totalH - coverBottomPx)
                val topMirrorDp = with(density) { topMirrorSizePx.toDp() }
                val botMirrorDp = with(density) { botMirrorSizePx.toDp() }

                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, (coverTopPx - topMirrorSizePx).roundToInt()) }
                        .width(coverSideDp)
                        .height(topMirrorDp)
                        .graphicsLayer { scaleY = -1f }
                )

                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, coverBottomPx.roundToInt()) }
                        .width(coverSideDp)
                        .height(botMirrorDp)
                        .graphicsLayer { scaleY = -1f }
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset { IntOffset(0, coverTopPx.roundToInt()) }
                        .size(coverSideDp)
                ) {
                    Image(
                        bitmap = blurredArtwork ?: artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = dragX.value * 0.22f
                                alpha = (1f - (abs(dragX.value) / (totalW * 1.4f))).coerceIn(0.45f, 1f)
                            }
                    ) {
                        AnimatedCoverArtwork(
                            staticArtwork = artwork,
                            animatedCoverUrl = animatedCoverUrl,
                            isPlaying = isPlaying,
                            shape = RoundedCornerShape(0.dp),
                            onError = onAnimatedCoverError,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                val sideMirrorPx = maxOf(coverSidePx, coverLeftPx)
                val sideMirrorDp = with(density) { sideMirrorPx.toDp() }

                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset((coverLeftPx - sideMirrorPx).roundToInt(), 0) }
                        .width(sideMirrorDp)
                        .height(coverSideDp)
                        .graphicsLayer { scaleX = -1f }
                )
                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset(coverRightPx.roundToInt(), 0) }
                        .width(sideMirrorDp)
                        .height(coverSideDp)
                        .graphicsLayer { scaleX = -1f }
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(coverSideDp)
                ) {
                    Image(
                        bitmap = blurredArtwork ?: artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = dragX.value * 0.22f
                                alpha = (1f - (abs(dragX.value) / (totalW * 1.4f))).coerceIn(0.45f, 1f)
                            }
                    ) {
                        AnimatedCoverArtwork(
                            staticArtwork = artwork,
                            animatedCoverUrl = animatedCoverUrl,
                            isPlaying = isPlaying,
                            shape = RoundedCornerShape(0.dp),
                            onError = onAnimatedCoverError,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (!useSingleGpuBlur && blurredArtwork != null) {
                Image(
                    bitmap = blurredArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                            alpha = if (liteMode) 0.55f + 0.45f * lyricsFadeFrac else 1f
                        }
                        .drawWithContent {
                            drawContent()
                            val midAlpha = lyricsFadeFrac.coerceIn(0f, 1f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.00f to Color.Black,
                                    0.15f to Color.Black,
                                    0.25f to Color.Black.copy(alpha = midAlpha),
                                    0.58f to Color.Black.copy(alpha = midAlpha),
                                    0.68f to Color.Black,
                                    1.00f to Color.Black
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Black.copy(alpha = 0.24f + 0.10f * lyricsFadeFrac),
                        0.18f to Color.Black.copy(alpha = 0.06f + 0.14f * lyricsFadeFrac),
                        0.62f to Color.Black.copy(alpha = 0.02f + 0.16f * lyricsFadeFrac),
                        1.00f to Color.Black.copy(alpha = 0.22f + 0.10f * lyricsFadeFrac)
                    )
                )
        )
    }
}

@Composable
private fun LockscreenFloatingControlCard(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    blurState: BackdropBlurState,
    accent: Color,
    liteMode: Boolean,
    compact: Boolean,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenMix: () -> Unit,
    onOpenQueue: () -> Unit
) {
    val progress by progressFlow.collectAsState()
    val visualizerBands by visualizerBandsFlow.collectAsState()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFrac by remember { mutableFloatStateOf(0f) }
    val shownFrac = if (isScrubbing) scrubFrac else progress.fraction
    val shownMs = if (isScrubbing) (scrubFrac * progress.durationMs).toLong() else progress.positionMs
    val cardShape = RoundedCornerShape(28.dp)
    val rimBrush = remember(accent) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.50f),
                0.24f to accent.copy(alpha = 0.22f),
                0.50f to Color.White.copy(alpha = 0.03f),
                0.76f to accent.copy(alpha = 0.16f),
                1.00f to Color.White.copy(alpha = 0.36f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }
    val playRimBrush = remember(accent) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.44f),
                0.48f to Color.White.copy(alpha = 0.04f),
                1.00f to Color.White.copy(alpha = 0.26f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth(if (compact) 0.72f else 1f)
            .backdropBlurTarget(
                state = blurState,
                shape = cardShape,
                tint = if (liteMode) Color(0xC8101218) else Color(0x1E080A0E),
                enabled = !liteMode
            )
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.02f),
                        Color.White.copy(alpha = 0.05f)
                    ),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                cardShape
            )
            .border(0.85.dp, rimBrush, cardShape)
            .padding(horizontal = 18.dp, vertical = if (compact) 9.dp else 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val mixInt = remember { MutableInteractionSource() }
                Text(
                    text = "Mix",
                    color = if (state.mixState.active) Color.White else Color.White.copy(alpha = 0.78f),
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = if (state.mixState.active) FontWeight.Bold else FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyPressScale(mixInt, pressedScale = 0.92f)
                        .clickable(interactionSource = mixInt, indication = null, onClick = onOpenMix)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.34f))
                )
                val queueInt = remember { MutableInteractionSource() }
                Text(
                    text = "Queue",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = if (compact) 14.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .bouncyPressScale(queueInt, pressedScale = 0.92f)
                        .clickable(interactionSource = queueInt, indication = null, onClick = onOpenQueue)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatTimeMs(shownMs),
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
                CustomScrubBar(
                    fraction = shownFrac,
                    accent = accent,
                    trackKey = state.currentTrackId,
                    liteMode = liteMode,
                    isSeekbar = true,
                    style = state.settings.progressBarStyle,
                    liveVisualizer = state.settings.seekbarLiveVisualizer,
                    isPlaying = state.isPlaying,
                    visualizerBands = visualizerBands,
                    compact = true,
                    monochromeWhite = true,
                    onScrubStart = { f -> isScrubbing = true; scrubFrac = f },
                    onScrubMove = { f -> scrubFrac = f },
                    onScrubEnd = { f ->
                        isScrubbing = false
                        if (progress.durationMs > 0L) onSeekTo((f * progress.durationMs).toLong())
                    },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatTimeMs(progress.durationMs),
                    color = Color.White.copy(alpha = 0.76f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val prevInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .bouncyPressScale(prevInt, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(interactionSource = prevInt, indication = null, onClick = onPrev),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(32.dp))
                }

                val playInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(if (compact) 44.dp else 50.dp)
                        .bouncyPressScale(playInt, pressedScale = 0.90f)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.26f)
                                ),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        )
                        .border(0.75.dp, playRimBrush, CircleShape)
                        .clickable(interactionSource = playInt, indication = null, onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(if (compact) 28.dp else 32.dp)
                    )
                }

                val nextInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .bouncyPressScale(nextInt, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(interactionSource = nextInt, indication = null, onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}

@Composable
private fun LockscreenBottomActionRow(
    state: PlayerUiState,
    progressFlow: StateFlow<PlaybackProgress>,
    visualizerBandsFlow: StateFlow<FloatArray>,
    blurState: BackdropBlurState,
    accent: Color,
    liteMode: Boolean,
    lyricsExpanded: Boolean,
    onToggleFavorite: () -> Unit,
    onCyclePlayMode: () -> Unit,
    onExpandLyrics: () -> Unit,
    onCollapseLyrics: () -> Unit,
    onToggleTranslate: () -> Unit,
    onToggleRomanize: () -> Unit,
    onRefreshLyrics: () -> Unit
) {
    val isFav = state.currentTrack?.isFavorite == true
    val isModeActive = state.playMode != PlayMode.OFF
    val modeIcon = when (state.playMode) {
        PlayMode.LOOP_ONE -> Icons.Rounded.RepeatOne
        PlayMode.SHUFFLE -> Icons.Rounded.Shuffle
        else -> Icons.Rounded.Repeat
    }
    val pillRimBrush = remember(accent) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.50f),
                0.24f to accent.copy(alpha = 0.22f),
                0.50f to Color.White.copy(alpha = 0.04f),
                0.76f to accent.copy(alpha = 0.16f),
                1.00f to Color.White.copy(alpha = 0.36f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val likeInt = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .bouncyPressScale(likeInt, pressedScale = 0.88f)
                .backdropBlurTarget(
                    state = blurState,
                    shape = CircleShape,
                    tint = if (liteMode) Color(0xC8101218) else Color(0x20080A0E),
                    enabled = !liteMode
                )
                .background(if (isFav) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f), CircleShape)
                .border(0.85.dp, pillRimBrush, CircleShape)
                .clickable(interactionSource = likeInt, indication = null, onClick = onToggleFavorite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Like",
                tint = if (isFav) Color(0xFFFF5A8A) else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .backdropBlurTarget(
                    state = blurState,
                    shape = CircleShape,
                    tint = if (liteMode) Color(0xC8101218) else Color(0x20080A0E),
                    enabled = !liteMode
                )
                .background(Color.White.copy(alpha = 0.06f), CircleShape)
                .border(0.85.dp, pillRimBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = lyricsExpanded,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.84f, stiffness = 420f), initialScale = 0.94f)) togetherWith
                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.94f))
                },
                label = "lockscreenMiddlePillMorph"
            ) { expanded ->
                if (!expanded) {
                    if (state.syncedLyrics.isNotEmpty()) {
                        InlinePlayerLyricsStrip(
                            lyrics = state.syncedLyrics,
                            progressFlow = progressFlow,
                            visualizerBandsFlow = visualizerBandsFlow,
                            settings = state.settings,
                            isPlaying = state.isPlaying,
                            compact = true,
                            onClick = onExpandLyrics,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onExpandLyrics
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Lyrics",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    LockscreenSlidableLyricsPill(
                        translateActive = state.settings.translateLyrics,
                        isTranslating = state.isTranslatingLyrics,
                        romanizeActive = state.settings.romanizeLyrics,
                        isFetchingLyrics = state.isFetchingLyrics,
                        accent = accent,
                        onTranslate = onToggleTranslate,
                        onRomanize = onToggleRomanize,
                        onRefresh = onRefreshLyrics,
                        onBack = onCollapseLyrics
                    )
                }
            }
        }

        val modeInt = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(48.dp)
                .bouncyPressScale(modeInt, pressedScale = 0.88f)
                .backdropBlurTarget(
                    state = blurState,
                    shape = CircleShape,
                    tint = if (liteMode) Color(0xC8101218) else Color(0x20080A0E),
                    enabled = !liteMode
                )
                .background(if (isModeActive) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f), CircleShape)
                .border(0.85.dp, pillRimBrush, CircleShape)
                .clickable(interactionSource = modeInt, indication = null, onClick = onCyclePlayMode),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = modeIcon,
                contentDescription = "Shuffle / Play Mode",
                tint = if (isModeActive) accent else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun LockscreenSlidableLyricsPill(
    translateActive: Boolean,
    isTranslating: Boolean,
    romanizeActive: Boolean,
    isFetchingLyrics: Boolean,
    accent: Color,
    onTranslate: () -> Unit,
    onRomanize: () -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var pillWidthPx by remember { mutableIntStateOf(0) }
    var isSliding by remember { mutableStateOf(false) }
    var slidePos by remember { mutableFloatStateOf(3f) }
    val latestOnTranslate by rememberUpdatedState(onTranslate)
    val latestOnRomanize by rememberUpdatedState(onRomanize)
    val latestOnRefresh by rememberUpdatedState(onRefresh)
    val latestOnBack by rememberUpdatedState(onBack)

    val hoveredSlot by remember {
        derivedStateOf { slidePos.roundToInt().coerceIn(0, 3) }
    }
    val indicatorAlphaState = animateFloatAsState(
        targetValue = if (isSliding) 1f else 0f,
        animationSpec = tween(durationMillis = if (isSliding) 90 else 220, easing = SmoothEaseOut),
        label = "lyricsPillSlideAlpha"
    )

    fun fireSlot(slot: Int) {
        when (slot) {
            0 -> latestOnTranslate()
            1 -> latestOnRomanize()
            2 -> latestOnRefresh()
            3 -> latestOnBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .onSizeChanged { pillWidthPx = it.width }
            .pointerInput(Unit) {
                var lastIdx = -1
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val slotW = (size.width / 4f).coerceAtLeast(1f)
                        val idx = (offset.x / slotW).coerceIn(0f, 3f)
                        slidePos = idx
                        lastIdx = idx.roundToInt().coerceIn(0, 3)
                        isSliding = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val slotW = (size.width / 4f).coerceAtLeast(1f)
                        val idx = ((change.position.x / slotW) - 0.5f).coerceIn(0f, 3f)
                        slidePos = idx
                        val snapped = idx.roundToInt().coerceIn(0, 3)
                        if (snapped != lastIdx) {
                            lastIdx = snapped
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val chosen = slidePos.roundToInt().coerceIn(0, 3)
                        isSliding = false
                        fireSlot(chosen)
                    },
                    onDragCancel = {
                        isSliding = false
                    }
                )
            }
    ) {
        if (pillWidthPx > 0) {
            val slotWidthDp = with(density) { (pillWidthPx / 4f).toDp() }
            Box(
                modifier = Modifier
                    .offset {
                        val slotW = pillWidthPx / 4f
                        val x = (slidePos * slotW).coerceIn(0f, (pillWidthPx - slotW).coerceAtLeast(0f))
                        IntOffset(x.roundToInt(), 0)
                    }
                    .width(slotWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = indicatorAlphaState.value }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(0.65.dp, Color.White.copy(alpha = 0.26f), CircleShape)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (!isSliding && translateActive) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onTranslate),
                contentAlignment = Alignment.Center
            ) {
                if (isTranslating) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 1.8.dp, modifier = Modifier.size(15.dp))
                } else {
                    Icon(
                        Icons.Rounded.Translate,
                        contentDescription = "Translate",
                        tint = if (translateActive || (isSliding && hoveredSlot == 0)) Color.White else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (!isSliding && romanizeActive) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onRomanize),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "あA",
                    color = if (romanizeActive || (isSliding && hoveredSlot == 1)) Color.White else Color.White.copy(alpha = 0.72f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                if (isFetchingLyrics) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 1.8.dp, modifier = Modifier.size(15.dp))
                } else {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Refresh Lyrics",
                        tint = if (isSliding && hoveredSlot == 2) accent else Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "Back to Player",
                    tint = Color.White,
                    modifier = Modifier.size(15.5.dp)
                )
            }
        }
    }
}
