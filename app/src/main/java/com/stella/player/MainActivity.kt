package com.stella.player

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val viewModel: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            StellaPlayerRoot(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StellaPlayerRoot(viewModel: PlayerViewModel) {
    val state by viewModel.uiState.collectAsState()
    val appAccent = state.effectiveAppAccent
    val playerAccent = state.effectivePlayerAccent
    val context = LocalContext.current
    val view = LocalView.current
    val config = LocalConfiguration.current
    val isLandscapeSplit =
        config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (state.settings.themeMode) {
        ThemeMode.AUTO -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val overlayActive = state.overlayPage != OverlayPage.NONE
    val hideStatusBar = overlayActive && isLandscapeSplit

    LaunchedEffect(isDarkTheme) {
        viewModel.updateDarkThemeActive(isDarkTheme)
    }

    DisposableEffect(hideStatusBar, overlayActive, isDarkTheme) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (hideStatusBar) {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            } else {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
            if (overlayActive) {
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            } else {
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
        onDispose {}
    }

    val homeBlurState = rememberBackdropBlurState(blurRadius = 24.dp)
    val rootScope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = state.bottomTab.coerceIn(0, 2),
        pageCount = { 3 }
    )
    var isDraggingNav by remember { mutableStateOf(false) }
    var navOverscroll by remember { mutableFloatStateOf(0f) }
    val navDragTargetRef = remember { floatArrayOf(state.bottomTab.toFloat()) }
    val pageWidthRef = remember { floatArrayOf(1080f) }
    var pagerAnimJob by remember { mutableStateOf<Job?>(null) }
    val density = LocalDensity.current

    // Cached quantized GPU blur effects (ZERO per-frame native allocations during page slides!)
    val slideBlurEffects = remember(density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Array(9) { step ->
                if (step == 0) null
                else {
                    val px = with(density) { (step * 0.55f).dp.toPx() }.coerceAtLeast(0.5f)
                    AndroidRenderEffect.createBlurEffect(px, px, AndroidShader.TileMode.CLAMP)
                        .asComposeRenderEffect()
                }
            }
        } else {
            arrayOfNulls(9)
        }
    }

    // Smooth frame-synced nav pill scrubbing inside a real UserInput ScrollScope!
    LaunchedEffect(isDraggingNav) {
        if (!isDraggingNav) return@LaunchedEffect
        pagerState.scroll(MutatePriority.UserInput) {
            while (isActive) {
                withFrameNanos {
                    val target = navDragTargetRef[0].coerceIn(0f, 2f)
                    val cur = pagerState.currentPage + pagerState.currentPageOffsetFraction
                    val pageSize = pagerState.layoutInfo.pageSize
                        .takeIf { it > 0 }?.toFloat() ?: pageWidthRef[0].coerceAtLeast(1f)
                    var remaining = (target - cur) * pageSize
                    val maxStep = pageSize * 0.85f
                    var guard = 0
                    while (abs(remaining) > 0.35f && guard < 4) {
                        val step = remaining.coerceIn(-maxStep, maxStep)
                        val consumed = scrollBy(step)
                        if (abs(consumed) < 0.1f) break
                        remaining -= consumed
                        guard++
                    }
                }
            }
        }
    }

    var showIntroSplash by remember { mutableStateOf(true) }
    var libraryHeaderCollapsed by remember { mutableStateOf(false) }
    var lastRenderedOverlayPage by remember { mutableStateOf(OverlayPage.PLAYER) }
    if (state.overlayPage != OverlayPage.NONE) {
        lastRenderedOverlayPage = state.overlayPage
    }

    LaunchedEffect(pagerState.settledPage) {
        if (!isDraggingNav && pagerState.settledPage != state.bottomTab) {
            viewModel.switchBottomTab(pagerState.settledPage)
        }
    }

    LaunchedEffect(state.bottomTab) {
        val target = state.bottomTab.coerceIn(0, 2)
        if (!isDraggingNav && pagerState.currentPage != target) {
            pagerAnimJob?.cancel()
            pagerAnimJob = launch {
                pagerState.animateScrollToPage(
                    page = target,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f)
                )
            }
        }
    }

    val overlayMorphState = animateFloatAsState(
        targetValue = if (overlayActive) 1f else 0f,
        animationSpec = tween(durationMillis = if (overlayActive) 220 else 190),
        label = "playerOverlayMorph"
    )

    val showOverlayContainer by remember { derivedStateOf { overlayMorphState.value > 0.01f } }
    val showHomeBackground by remember { derivedStateOf { overlayMorphState.value < 0.96f } }
    val showLibHeader by remember {
        derivedStateOf {
            val off = pagerState.currentPage + pagerState.currentPageOffsetFraction
            abs(1f - off) < 0.94f && overlayMorphState.value < 0.92f
        }
    }
    val libHeaderLeaving by remember {
        derivedStateOf { overlayMorphState.value > 0.12f }
    }

    val sheetEnterSpring = remember { spring<IntOffset>(dampingRatio = 0.88f, stiffness = 380f) }
    val sheetExitSpring = remember { spring<IntOffset>(dampingRatio = 0.94f, stiffness = 440f) }
    val scaleEnterSpring = remember { spring<Float>(dampingRatio = 0.88f, stiffness = 380f) }

    LaunchedEffect(isLandscapeSplit) {
        if (!isLandscapeSplit && state.landscapeLyricsOpen) {
            viewModel.setLandscapeLyricsOpen(false)
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}
    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.onAudioPermissionGranted()
    }

    LaunchedEffect(showIntroSplash, state.isLoadingLibrary, state.settings.hasCompletedOnboarding) {
        if (!showIntroSplash && !state.isLoadingLibrary && state.settings.hasCompletedOnboarding &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val needsAudioViz =
        ((state.settings.progressBarStyle == ProgressBarStyle.WAVY ||
            state.settings.progressBarStyle == ProgressBarStyle.WAVEFORM) &&
            state.settings.seekbarLiveVisualizer) ||
            (state.settings.instrumentalStyle == InstrumentalStyle.RIBBON &&
                state.settings.instrumentalLiveVisualizer)

    LaunchedEffect(needsAudioViz) {
        if (needsAudioViz) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.onAudioPermissionGranted()
            else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val multiFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importUris(uris)
    }

    val singleLrcPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetId = state.pendingMenuActionTrackId
        if (uri != null && targetId != null) viewModel.attachLrcToTrack(targetId, uri)
    }

    val singleArtPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val targetId = state.pendingMenuActionTrackId
        if (uri != null && targetId != null) viewModel.changeCoverForTrack(targetId, uri)
    }

    val colorScheme = if (isDarkTheme) {
        darkColorScheme(
            primary = appAccent,
            onPrimary = Color.Black,
            background = Color(0xFF08080A),
            surface = Color(0xFF14141A),
            onBackground = Color.White,
            onSurface = Color.White
        )
    } else {
        lightColorScheme(
            primary = appAccent,
            onPrimary = Color.White,
            background = Color(0xFFF3F4F8),
            surface = Color(0xFFFFFFFF),
            onBackground = Color(0xFF12131A),
            onSurface = Color(0xFF12131A)
        )
    }

    BackHandler(
        enabled = state.showFilterPopover ||
            state.menuTrackId != null ||
            state.editingTrack != null ||
            state.creditsTrack != null ||
            state.showPlayerTitleMenu ||
            state.showLyricsMenu ||
            state.overlayPage != OverlayPage.NONE ||
            state.landscapeLyricsOpen ||
            state.drillGroup != null ||
            (state.bottomTab == 2 && state.settingsCategory != SettingsCategory.ROOT) ||
            state.bottomTab != 0
    ) {
        when {
            state.creditsTrack != null -> viewModel.closeCreditsModal()
            state.editingTrack != null -> viewModel.closeEditTrack()
            state.showPlayerTitleMenu -> viewModel.setShowPlayerTitleMenu(false)
            state.showLyricsMenu -> viewModel.setShowLyricsMenu(false)
            state.menuTrackId != null -> viewModel.closeTrackMenu()
            state.showFilterPopover -> viewModel.closeFilterMenu()
            state.overlayPage == OverlayPage.LYRICS -> viewModel.setOverlayPage(OverlayPage.PLAYER)
            state.overlayPage == OverlayPage.QUEUE -> viewModel.setOverlayPage(OverlayPage.PLAYER)
            state.landscapeLyricsOpen -> viewModel.setLandscapeLyricsOpen(false)
            state.overlayPage == OverlayPage.PLAYER -> viewModel.setOverlayPage(OverlayPage.NONE)
            state.drillGroup != null -> viewModel.clearDrillGroup()
            state.bottomTab == 2 && state.settingsCategory != SettingsCategory.ROOT ->
                viewModel.setSettingsCategory(SettingsCategory.ROOT)
            state.bottomTab != 0 -> viewModel.switchBottomTab(0)
        }
    }

    val appColors = remember(isDarkTheme) { buildAppColors(isDarkTheme) }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(colorScheme = colorScheme) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appColors.rootBg)
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown || state.editingTrack != null) {
                            false
                        } else {
                            when (event.key) {
                                Key.Spacebar -> {
                                    viewModel.togglePlayPause()
                                    true
                                }
                                Key.DirectionRight -> {
                                    if (event.isShiftPressed) viewModel.nextTrack()
                                    else viewModel.seekByDelta(5_000L)
                                    true
                                }
                                Key.DirectionLeft -> {
                                    if (event.isShiftPressed) viewModel.prevTrack()
                                    else viewModel.seekByDelta(-5_000L)
                                    true
                                }
                                Key.M -> {
                                    viewModel.toggleMute()
                                    true
                                }
                                Key.L -> {
                                    if (state.overlayPage == OverlayPage.PLAYER) {
                                        if (isLandscapeSplit) {
                                            viewModel.setLandscapeLyricsOpen(!state.landscapeLyricsOpen)
                                        } else {
                                            viewModel.openLyricsFromKeyboard()
                                        }
                                        true
                                    } else false
                                }
                                Key.Escape -> {
                                    if (state.overlayPage != OverlayPage.NONE) {
                                        viewModel.navigateBackFromOverlay()
                                        true
                                    } else false
                                }
                                else -> false
                            }
                        }
                    }
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val pageWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val screenHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    pageWidthRef[0] = pageWidthPx

                    if (!showIntroSplash) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .backdropBlurSource(state = homeBlurState, enabled = !state.settings.liteMode)
                    ) {
                        HomeBackgroundLayer(state = state, isVisible = showHomeBackground)

                        CompositionLocalProvider(LocalAppBlurState provides null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .graphicsLayer {
                                        val m = overlayMorphState.value
                                        if (m > 0.005f) {
                                            val bgScale = 1f - 0.035f * m
                                            scaleX = bgScale
                                            scaleY = bgScale
                                        }
                                    }
                            ) {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 2,
                                    userScrollEnabled = !overlayActive &&
                                        !state.showFilterPopover &&
                                        state.drillGroup == null,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val off = pagerState.currentPage +
                                                    pagerState.currentPageOffsetFraction
                                                val dist = abs(page - off).coerceIn(0f, 1f)
                                                val s = 1f - 0.025f * dist
                                                scaleX = s
                                                scaleY = s
                                                alpha = (1f - 0.28f * dist).coerceIn(0f, 1f)
                                                renderEffect = if (!state.settings.liteMode &&
                                                    dist > 0.04f && dist < 0.96f
                                                ) {
                                                    val idx = (dist * 8f).roundToInt().coerceIn(1, 8)
                                                    slideBlurEffects[idx]
                                                } else {
                                                    null
                                                }
                                            }
                                    ) {
                                        when (page) {
                                            0 -> HomeDashboardView(
                                                state = state,
                                                onOpenPlayer = {
                                                    viewModel.setOverlayPage(OverlayPage.PLAYER)
                                                },
                                                onTogglePlay = viewModel::togglePlayPause,
                                                onTrackClick = { track, scopedIds ->
                                                    viewModel.playTrackFromLibrary(track.id, scopedIds)
                                                    viewModel.setOverlayPage(OverlayPage.PLAYER)
                                                },
                                                onShuffleAll = {
                                                    val all = state.playlist
                                                    if (all.isNotEmpty()) {
                                                        val shuffled = all.map { it.id }.shuffled()
                                                        viewModel.playTrackFromLibrary(
                                                            shuffled.first(),
                                                            shuffled
                                                        )
                                                        viewModel.setOverlayPage(OverlayPage.PLAYER)
                                                    }
                                                },
                                                onOpenLibrary = { tab ->
                                                    viewModel.switchSubTab(tab)
                                                    viewModel.switchBottomTab(1)
                                                },
                                                onTriggerUpload = {
                                                    multiFilePicker.launch(arrayOf("*/*"))
                                                }
                                            )

                                            1 -> LibraryView(
                                                state = state,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onSelectSubTab = viewModel::switchSubTab,
                                                onToggleFilterMenu = viewModel::toggleFilterMenu,
                                                onDrillIntoGroup = viewModel::setDrillGroup,
                                                onClearDrillGroup = viewModel::clearDrillGroup,
                                                onTrackClick = { track, scopedIds ->
                                                    viewModel.playTrackFromLibrary(track.id, scopedIds)
                                                    viewModel.setOverlayPage(OverlayPage.PLAYER)
                                                },
                                                onTrackMoreClick = viewModel::openTrackMenu,
                                                onHeaderCollapseChange = { collapsed ->
                                                    libraryHeaderCollapsed = collapsed
                                                }
                                            )

                                            2 -> SettingsView(
                                                state = state,
                                                onSelectCategory = viewModel::setSettingsCategory,
                                                onTriggerUpload = {
                                                    multiFilePicker.launch(arrayOf("*/*"))
                                                },
                                                onToggleLiteMode = viewModel::setLiteMode,
                                                onSetThemeMode = viewModel::setThemeMode,
                                                onSetHomeBg = viewModel::setHomeBg,
                                                onSetPlayerBg = viewModel::setPlayerBg,
                                                onSetPlayerAppearance = viewModel::setPlayerAppearance,
                                                onSetProgressBarStyle = viewModel::setProgressBarStyle,
                                                onToggleSeekbarLiveVisualizer = viewModel::setSeekbarLiveVisualizer,
                                                onToggleInstrumentalLiveVisualizer = viewModel::setInstrumentalLiveVisualizer,
                                                onSetFluidBlur = viewModel::setFluidBlur,
                                                onSetAppAccent = viewModel::setAppAccentMode,
                                                onSetPlayerAccent = viewModel::setPlayerAccentMode,
                                                onToggleInlinePlayerLyrics = viewModel::setInlinePlayerLyrics,
                                                onToggleAnimatedCovers = viewModel::setAnimatedCovers,
                                                onSetPreferredLyricsProvider = viewModel::setPreferredLyricsProvider,
                                                onSetLyricScale = viewModel::setLyricScale,
                                                onToggleSpringLyrics = viewModel::setSpringLyrics,
                                                onToggleGlowingLyrics = viewModel::setGlowingLyrics,
                                                onToggleBlurUnplayedLyrics = viewModel::setBlurUnplayedLyrics,
                                                onToggleEnlargeActiveLyric = viewModel::setEnlargeActiveLyric,
                                                onToggleWordByWordLyrics = viewModel::setWordByWordLyrics,
                                                onToggleSeparateBgVocals = viewModel::setSeparateBgVocals,
                                                onToggleRomanizeLyrics = viewModel::setRomanizeLyrics,
                                                onToggleTranslateLyrics = viewModel::setTranslateLyrics,
                                                onToggleAutoFetchLyrics = viewModel::setAutoFetchLyrics,
                                                onToggleVolumeSlider = viewModel::setShowVolume,
                                                onSetSpeed = viewModel::setPlaybackSpeed,
                                                onTogglePreservePitch = viewModel::setPreservePitch,
                                                onSetCrossfade = viewModel::setCrossfadeSec,
                                                onToggleResumeLast = viewModel::setResumeLast,
                                                onSetEqPreset = viewModel::setEqPreset,
                                                onSetCustomEqBand = viewModel::setCustomEqBand,
                                                onResetCustomEq = viewModel::resetCustomEq,
                                                onToggleAutoMix = viewModel::setAutoMixEnabled,
                                                onSetSleepTimer = viewModel::setSleepTimer,
                                                onSetCustomSleepTimer = viewModel::setSleepTimerCustom,
                                                onToggleLyricsProvider = viewModel::toggleLyricsProvider,
                                                onSetInstrumentalStyle = viewModel::setInstrumentalStyle,
                                                onSetMiniPlayerBlur = viewModel::setMiniPlayerBlur,
                                                onSetMiniPlayerHeightDp = viewModel::setMiniPlayerHeightDp,
                                                onSetMiniPlayerCornerDp = viewModel::setMiniPlayerCornerDp,
                                                onSetMiniPlayerWidthScale = viewModel::setMiniPlayerWidthScale,
                                                onSetMiniPlayerMerged = viewModel::setMiniPlayerMerged,
                                                onSetNavBarBlur = viewModel::setNavBarBlur,
                                                onSetNavBarHeightDp = viewModel::setNavBarHeightDp,
                                                onSetNavBarCornerDp = viewModel::setNavBarCornerDp,
                                                onSetNavBarWidthScale = viewModel::setNavBarWidthScale,
                                                onSetNavBarMerged = viewModel::setNavBarMerged,
                                                onRequestClearData = viewModel::requestClearAllData
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    CompositionLocalProvider(
                        LocalAppBlurState provides homeBlurState,
                        LocalIsPlayerOverlay provides false
                    ) {
                        if (showLibHeader && state.drillGroup == null) {
                            CompositionLocalProvider(LocalGlassLeaving provides libHeaderLeaving) {
                                LibraryFloatingHeader(
                                    state = state,
                                    collapsed = libraryHeaderCollapsed || state.showFilterPopover,
                                    onSearchChange = viewModel::setSearchQuery,
                                    onSelectSubTab = viewModel::switchSubTab,
                                    onToggleFilterMenu = viewModel::toggleFilterMenu,
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .offset {
                                            val off = pagerState.currentPage +
                                                pagerState.currentPageOffsetFraction
                                            IntOffset(((1f - off) * pageWidthPx).roundToInt(), 0)
                                        }
                                        .graphicsLayer {
                                            val off = pagerState.currentPage +
                                                pagerState.currentPageOffsetFraction
                                            val dist = abs(1f - off)
                                            val morph = overlayMorphState.value
                                            alpha = ((1f - (dist / 0.92f).coerceIn(0f, 1f)) * (1f - morph)).coerceIn(0f, 1f)
                                        }
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                        ) {
                            AnimatedVisibility(
                                visible = state.currentTrack != null && !overlayActive,
                                enter = scaleIn(scaleEnterSpring, initialScale = 0.90f) + fadeIn(tween(200)),
                                exit = scaleOut(tween(150), targetScale = 0.92f) + fadeOut(tween(120)),
                                modifier = Modifier.padding(
                                    bottom = if (state.settings.miniPlayerMerged && !isLandscapeSplit) 0.dp
                                    else if (isLandscapeSplit) 6.dp else 8.dp
                                )
                            ) {
                                state.currentTrack?.let { track ->
                                    MiniPlayerBar(
                                        track = track,
                                        artwork = state.currentArtwork,
                                        isPlaying = state.isPlaying,
                                        progressFlow = viewModel.playbackProgress,
                                        accent = appAccent,
                                        albumTintColor = state.palette.accentColor,
                                        liteMode = state.settings.liteMode,
                                        settings = state.settings,
                                        onOpenPlayer = { viewModel.setOverlayPage(OverlayPage.PLAYER) },
                                        onPrev = viewModel::prevTrack,
                                        onTogglePlay = viewModel::togglePlayPause,
                                        onNext = viewModel::nextTrack,
                                        onSetDockSide = viewModel::setMiniPlayerOnRight
                                    )
                                }
                            }

                            BottomNavBar(
                                selectedIndex = state.bottomTab,
                                accent = appAccent,
                                liteMode = state.settings.liteMode,
                                settings = state.settings,
                                tabOffsetProvider = {
                                    (pagerState.currentPage + pagerState.currentPageOffsetFraction) +
                                        navOverscroll
                                },
                                isDraggingTab = isDraggingNav,
                                onSelectTab = { target ->
                                    val clampedTarget = target.coerceIn(0, 2)
                                    isDraggingNav = false
                                    navOverscroll = 0f
                                    viewModel.switchBottomTab(clampedTarget)
                                    pagerAnimJob?.cancel()
                                    pagerAnimJob = rootScope.launch {
                                        pagerState.animateScrollToPage(
                                            page = clampedTarget,
                                            animationSpec = spring(
                                                dampingRatio = 0.84f,
                                                stiffness = 360f
                                            )
                                        )
                                    }
                                },
                                onDragTabStart = {
                                    pagerAnimJob?.cancel()
                                    navDragTargetRef[0] =
                                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    navOverscroll = 0f
                                    isDraggingNav = true
                                },
                                onDragTabTo = { rawFrac ->
                                    navDragTargetRef[0] = rawFrac
                                    val over = rawFrac - rawFrac.coerceIn(0f, 2f)
                                    if (over != 0f || navOverscroll != 0f) {
                                        navOverscroll = over
                                    }
                                },
                                onDragTabEnd = {
                                    val snapped = navDragTargetRef[0].roundToInt().coerceIn(0, 2)
                                    isDraggingNav = false
                                    navOverscroll = 0f
                                    viewModel.switchBottomTab(snapped)
                                    pagerAnimJob?.cancel()
                                    pagerAnimJob = rootScope.launch {
                                        pagerState.animateScrollToPage(
                                            page = snapped,
                                            animationSpec = spring(
                                                dampingRatio = 0.84f,
                                                stiffness = 380f
                                            )
                                        )
                                    }
                                }
                            )
                        }

                        if (state.showFilterPopover && state.bottomTab == 1 && !overlayActive) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = viewModel::closeFilterMenu
                                    )
                            )
                        }

                        FilterSortPopover(
                            visible = state.showFilterPopover && state.bottomTab == 1 && !overlayActive,
                            state = state,
                            onDismiss = viewModel::closeFilterMenu,
                            onSetSortMode = viewModel::setSortMode,
                            onSetLrcFilter = viewModel::setLrcFilter,
                            onToggleFavFilter = viewModel::toggleFavFilter,
                            onSelectFormatFilter = viewModel::toggleFormatFilter,
                            onResetFilters = viewModel::resetFilters
                        )
                    }

                    if (showOverlayContainer) {
                        val overlayColors = remember { buildAppColors(isDark = true) }
                        val morphPivotX = if (isLandscapeSplit) {
                            if (state.settings.miniPlayerOnRight) 0.85f else 0.15f
                        } else 0.5f

                        CompositionLocalProvider(
                            LocalAppColors provides overlayColors,
                            LocalIsPlayerOverlay provides true,
                            LocalAppBlurState provides null
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val m = overlayMorphState.value
                                        val s = 0.985f + 0.015f * m
                                        scaleX = s
                                        scaleY = s
                                        alpha = m.coerceIn(0f, 1f)
                                    }
                                    .background(Color(0xFF050508))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = {}
                                    )
                            ) {
                                OverlayBackgroundLayer(state = state)

                                val shownOverlayPage =
                                    if (state.overlayPage == OverlayPage.NONE) lastRenderedOverlayPage
                                    else state.overlayPage

                                AnimatedContent(
                                    targetState = shownOverlayPage,
                                    transitionSpec = {
                                        val openingSub =
                                            targetState == OverlayPage.LYRICS ||
                                                targetState == OverlayPage.QUEUE
                                        if (openingSub) {
                                            (slideInVertically(sheetEnterSpring) { it / 4 } + fadeIn(tween(200))) togetherWith
                                                (scaleOut(tween(150), targetScale = 0.96f) + fadeOut(tween(120)))
                                        } else {
                                            (scaleIn(scaleEnterSpring, initialScale = 0.96f) + fadeIn(tween(200))) togetherWith
                                                (slideOutVertically(sheetExitSpring) { it / 4 } + fadeOut(tween(120)))
                                        }
                                    },
                                    label = "overlayPageSwitch"
                                ) { page ->
                                    CompositionLocalProvider(
                                        LocalGlassLeaving provides (!overlayActive || page != shownOverlayPage)
                                    ) {
                                        when (page) {
                                            OverlayPage.PLAYER -> PlayerOverlay(
                                                state = state,
                                                progressFlow = viewModel.playbackProgress,
                                                visualizerBandsFlow = viewModel.visualizerBands,
                                                onDismiss = { viewModel.setOverlayPage(OverlayPage.NONE) },
                                                onTitlePillClick = { viewModel.setShowPlayerTitleMenu(true) },
                                                onToggleFavorite = viewModel::toggleFavorite,
                                                onCyclePlayMode = viewModel::cyclePlayMode,
                                                onSeekTo = viewModel::seekTo,
                                                onPrev = viewModel::prevTrack,
                                                onTogglePlay = viewModel::togglePlayPause,
                                                onNext = viewModel::nextTrack,
                                                onToggleMute = viewModel::toggleMute,
                                                onSetVolume = viewModel::setVolume,
                                                onOpenLyrics = { isLandscape ->
                                                    if (isLandscape) viewModel.setLandscapeLyricsOpen(true)
                                                    else viewModel.setOverlayPage(OverlayPage.LYRICS)
                                                },
                                                onCloseLandscapeLyrics = {
                                                    viewModel.setLandscapeLyricsOpen(false)
                                                },
                                                onOpenLyricsMenu = { viewModel.setShowLyricsMenu(true) },
                                                onFetchOnlineLyrics = { viewModel.fetchOnlineLyrics() },
                                                onToggleRomanizeLyrics = viewModel::setRomanizeLyrics,
                                                onToggleTranslateLyrics = viewModel::setTranslateLyrics,
                                                onOpenMix = {
                                                    viewModel.startFreshMix()
                                                    if (!isLandscapeSplit) {
                                                        viewModel.setOverlayPage(OverlayPage.QUEUE)
                                                    }
                                                },
                                                onAnimatedCoverFailed = viewModel::onAnimatedCoverFailed,
                                                onOpenQueue = { viewModel.setOverlayPage(OverlayPage.QUEUE) },
                                                queuePane = { closeQueue ->
                                                    QueueOverlay(
                                                        state = state,
                                                        onClose = closeQueue,
                                                        onResetQueue = viewModel::resetQueue,
                                                        onPlayQueueIndex = viewModel::playFromQueue,
                                                        onRemoveQueueIndex = viewModel::removeFromQueue,
                                                        onMoveQueueItem = viewModel::moveQueueItem,
                                                        onExitMix = viewModel::exitMixMode,
                                                        onStartMix = { viewModel.startFreshMix() },
                                                        onSelectMixMood = viewModel::selectMixMood,
                                                        onPlayBottomQueueIndex = viewModel::playFromBottomQueue,
                                                        onRemoveBottomQueueIndex = viewModel::removeFromBottomQueue,
                                                        onMoveBottomQueueItem = viewModel::moveBottomQueueItem,
                                                        embedded = true
                                                    )
                                                }
                                            )

                                            OverlayPage.LYRICS -> LyricsOverlay(
                                                state = state,
                                                progressFlow = viewModel.playbackProgress,
                                                visualizerBandsFlow = viewModel.visualizerBands,
                                                onClose = { viewModel.setOverlayPage(OverlayPage.PLAYER) },
                                                onTogglePlay = viewModel::togglePlayPause,
                                                onSeekTo = viewModel::seekTo,
                                                onOpenLyricsMenu = { viewModel.setShowLyricsMenu(true) },
                                                onFetchOnlineLyrics = { viewModel.fetchOnlineLyrics() }
                                            )

                                            OverlayPage.QUEUE -> QueueOverlay(
                                                state = state,
                                                onClose = { viewModel.setOverlayPage(OverlayPage.PLAYER) },
                                                onResetQueue = viewModel::resetQueue,
                                                onPlayQueueIndex = viewModel::playFromQueue,
                                                onRemoveQueueIndex = viewModel::removeFromQueue,
                                                onMoveQueueItem = viewModel::moveQueueItem,
                                                onStartMix = { viewModel.startFreshMix() },
                                                onExitMix = viewModel::exitMixMode,
                                                onSelectMixMood = viewModel::selectMixMood,
                                                onPlayBottomQueueIndex = viewModel::playFromBottomQueue,
                                                onRemoveBottomQueueIndex = viewModel::removeFromBottomQueue,
                                                onMoveBottomQueueItem = viewModel::moveBottomQueueItem
                                            )

                                            OverlayPage.NONE -> Box(Modifier.fillMaxSize())
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = state.overlayPage == OverlayPage.LYRICS &&
                                        state.syncedLyrics.isNotEmpty() && overlayActive,
                                    enter = slideInVertically(sheetEnterSpring) { it } + fadeIn(tween(220)),
                                    exit = slideOutVertically(sheetExitSpring) { it } + fadeOut(tween(140)),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(bottom = 24.dp)
                                ) {
                                    LyricsFloatingControlsBar(
                                        translateActive = state.settings.translateLyrics,
                                        isTranslating = state.isTranslatingLyrics,
                                        romanizeActive = state.settings.romanizeLyrics,
                                        liteMode = state.settings.liteMode,
                                        onToggleTranslate = {
                                            viewModel.setTranslateLyrics(!state.settings.translateLyrics)
                                        },
                                        onToggleRomanize = {
                                            viewModel.setRomanizeLyrics(!state.settings.romanizeLyrics)
                                        },
                                        onOpenQueue = { viewModel.setOverlayPage(OverlayPage.QUEUE) }
                                    )
                                }
                            }
                        }
                    }

                    state.menuTrack?.let { menuTrack ->
                        TrackActionSheet(
                            track = menuTrack,
                            liteMode = state.settings.liteMode,
                            onDismiss = viewModel::closeTrackMenu,
                            onPlayNext = { viewModel.playNext(menuTrack.id) },
                            onAddToQueue = { viewModel.addToQueue(menuTrack.id) },
                            onFetchOnlineLyrics = { viewModel.fetchOnlineLyrics(menuTrack.id) },
                            onAttachLrc = {
                                viewModel.prepareLrcAttach(menuTrack.id)
                                singleLrcPicker.launch(arrayOf("*/*"))
                            },
                            onChangeCover = {
                                viewModel.prepareArtChange(menuTrack.id)
                                singleArtPicker.launch(arrayOf("image/*"))
                            },
                            onOpenEdit = { viewModel.openEditTrack(menuTrack) },
                            onDeleteTrack = { viewModel.requestDeleteTrack(menuTrack) }
                        )
                    }

                    if (state.showPlayerTitleMenu) {
                        state.currentTrack?.let { cur ->
                            PlayerTitleMenuSheet(
                                track = cur,
                                liteMode = state.settings.liteMode,
                                onDismiss = { viewModel.setShowPlayerTitleMenu(false) },
                                onViewCredits = { viewModel.openCreditsModal(cur) },
                                onGoToAlbum = { viewModel.goToAlbumFromPlayer(cur.album) },
                                onGoToArtist = { artistName ->
                                    viewModel.goToArtistFromPlayer(artistName)
                                },
                                onEditTrack = {
                                    viewModel.setShowPlayerTitleMenu(false)
                                    viewModel.openEditTrack(cur)
                                }
                            )
                        }
                    }

                    state.creditsTrack?.let { cur ->
                        CreditsDialog(
                            track = cur,
                            accent = playerAccent,
                            onDismiss = viewModel::closeCreditsModal
                        )
                    }

                    if (state.showLyricsMenu) {
                        LyricsOptionsSheet(
                            settings = state.settings,
                            activeProviderLabel = state.activeLyricsProviderLabel,
                            accent = playerAccent,
                            onDismiss = { viewModel.setShowLyricsMenu(false) },
                            onToggleWordByWord = viewModel::setWordByWordLyrics,
                            onToggleGlow = viewModel::setGlowingLyrics,
                            onToggleBlurInactive = viewModel::setBlurUnplayedLyrics,
                            onToggleEnlargeActive = viewModel::setEnlargeActiveLyric,
                            onRefreshAuto = {
                                viewModel.fetchOnlineLyrics(specificProvider = LyricsProviderId.AUTO)
                            },
                            onFetchFromProvider = { pid ->
                                viewModel.fetchOnlineLyrics(specificProvider = pid)
                            }
                        )
                    }

                    state.editingTrack?.let { editTrack ->
                        EditTrackModal(
                            track = editTrack,
                            accent = appAccent,
                            onDismiss = viewModel::closeEditTrack,
                            onSave = { title, artist, album ->
                                viewModel.saveTrackEdit(editTrack.id, title, artist, album)
                            }
                        )
                    }

                    state.confirmDeleteTrack?.let { target ->
                        ConfirmActionDialog(
                            title = "Delete Track",
                            message = "Delete \"${target.title}\" from library?",
                            confirmLabel = "Delete",
                            onDismiss = viewModel::dismissDeleteConfirm,
                            onConfirm = { viewModel.confirmDeleteTrack(target.id) }
                        )
                    }

                    if (state.confirmClearAll) {
                        ConfirmActionDialog(
                            title = "Clear All Data",
                            message = "Delete all stored tracks and metadata? This cannot be undone.",
                            confirmLabel = "Clear All",
                            onDismiss = viewModel::dismissClearAllData,
                            onConfirm = viewModel::confirmClearAllData
                        )
                    }

                    CompositionLocalProvider(
                        LocalAppBlurState provides if (overlayActive) null else homeBlurState,
                        LocalIsPlayerOverlay provides overlayActive
                    ) {
                        ToastPill(
                            message = state.toastMessage,
                            liteMode = state.settings.liteMode,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(top = if (overlayActive) 66.dp else 12.dp)
                        )
                        BulkLoaderOverlay(
                            loaderState = state.bulkLoader,
                            accent = if (overlayActive) playerAccent else appAccent,
                            liteMode = state.settings.liteMode
                        )
                    }
                    }

                    AnimatedVisibility(
                        visible = !showIntroSplash && !state.isLoadingLibrary && !state.settings.hasCompletedOnboarding,
                        enter = fadeIn(tween(260)),
                        exit = fadeOut(tween(220))
                    ) {
                        FirstRunSetupOverlay(
                            state = state,
                            accent = appAccent,
                            onImportMusic = { multiFilePicker.launch(arrayOf("*/*")) },
                            onSelectAppearance = viewModel::setPlayerAppearance,
                            onAudioPermGranted = viewModel::onAudioPermissionGranted,
                            onFinish = viewModel::completeOnboarding
                        )
                    }

                    AnimatedVisibility(
                        visible = showIntroSplash,
                        enter = fadeIn(tween(80)),
                        exit = fadeOut(tween(260))
                    ) {
                        StellaIntroSplashOverlay(
                            onFinished = { showIntroSplash = false }
                        )
                    }
                }
            }
        }
    }
}
