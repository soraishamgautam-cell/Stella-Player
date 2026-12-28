package com.stella.player
import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
private val SettingsGlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
// =========================================================
// 1. CATEGORIZED SETTINGS (PORTRAIT SLIDE + FULL-SCREEN LANDSCAPE SLIDE-OVER + GLIDE FLOW)
// =========================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsView(
    state: PlayerUiState,
    onSelectCategory: (SettingsCategory) -> Unit,
    onTriggerUpload: () -> Unit,
    onToggleLiteMode: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHomeBg: (HomeBgMode) -> Unit,
    onSetPlayerBg: (HomeBgMode) -> Unit,
    onSetPlayerAppearance: (PlayerAppearance) -> Unit = {},
    onSetProgressBarStyle: (ProgressBarStyle) -> Unit,
    onToggleSeekbarLiveVisualizer: (Boolean) -> Unit,
    onToggleInstrumentalLiveVisualizer: (Boolean) -> Unit,
    onSetFluidBlur: (Float) -> Unit,
    onSetAppAccent: (String) -> Unit,
    onSetPlayerAccent: (String) -> Unit,
    onToggleInlinePlayerLyrics: (Boolean) -> Unit,
    onToggleAnimatedCovers: (Boolean) -> Unit,
    onSetPreferredLyricsProvider: (LyricsProviderId) -> Unit,
    onSetLyricScale: (Float) -> Unit,
    onToggleSpringLyrics: (Boolean) -> Unit,
    onToggleGlowingLyrics: (Boolean) -> Unit,
    onToggleBlurUnplayedLyrics: (Boolean) -> Unit,
    onToggleEnlargeActiveLyric: (Boolean) -> Unit,
    onToggleWordByWordLyrics: (Boolean) -> Unit,
    onToggleSeparateBgVocals: (Boolean) -> Unit,
    onToggleRomanizeLyrics: (Boolean) -> Unit,
    onToggleTranslateLyrics: (Boolean) -> Unit,
    onToggleAutoFetchLyrics: (Boolean) -> Unit,
    onToggleVolumeSlider: (Boolean) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onToggleResumeLast: (Boolean) -> Unit,
    onSetEqPreset: (EqPreset) -> Unit,
    onSetCustomEqBand: (Int, Float) -> Unit,
    onResetCustomEq: () -> Unit,
    onToggleAutoMix: (Boolean) -> Unit,
    onSetSleepTimer: (String) -> Unit,
    onSetCustomSleepTimer: (Int, Int) -> Unit,
    onToggleLyricsProvider: (LyricsProviderId, Boolean) -> Unit,
    onSetInstrumentalStyle: (InstrumentalStyle) -> Unit,
    onSetMiniPlayerBlur: (Float) -> Unit,
    onSetMiniPlayerHeightDp: (Int) -> Unit,
    onSetMiniPlayerCornerDp: (Int) -> Unit,
    onSetMiniPlayerWidthScale: (Float) -> Unit,
    onSetMiniPlayerMerged: (Boolean) -> Unit,
    onSetNavBarBlur: (Float) -> Unit,
    onSetNavBarHeightDp: (Int) -> Unit,
    onSetNavBarCornerDp: (Int) -> Unit,
    onSetNavBarWidthScale: (Float) -> Unit,
    onSetNavBarMerged: (Boolean) -> Unit,
    onRequestClearData: () -> Unit
) {
    val accent = state.effectiveAppAccent
    val colors = LocalAppColors.current
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE && config.screenWidthDp >= 600
    var customColorTarget by remember { mutableStateOf<String?>(null) }
    var showCustomSleepDialog by remember { mutableStateOf(false) }
    if (showCustomSleepDialog) {
        CustomSleepTimerDialog(
            accent = accent,
            onDismiss = { showCustomSleepDialog = false },
            onApply = { h, m ->
                onSetCustomSleepTimer(h, m)
                showCustomSleepDialog = false
            }
        )
    }
    customColorTarget?.let { target ->
        val initial = if (target == "app") state.effectiveAppAccent else state.effectivePlayerAccent
        CustomColorPickerDialog(
            title = if (target == "app") "Custom App Accent" else "Custom Player Accent",
            initialColor = initial,
            onDismiss = { customColorTarget = null },
            onApply = { hex ->
                if (target == "app") onSetAppAccent(hex) else onSetPlayerAccent(hex)
                customColorTarget = null
            }
        )
    }
    if (isLandscape) {
        // FULL-SCREEN LANDSCAPE SETTINGS:
        // Root: Left = Settings Title | Right = Category Cards
        // Category selected: Left title fades out, Category Cards slide over to the Left,
        // and the selected Category Options glide in on the Right (and glide between pages)!
        val hasSelection = state.settingsCategory != SettingsCategory.ROOT
        val slideProgress by animateFloatAsState(
            targetValue = if (hasSelection) 1f else 0f,
            animationSpec = tween(durationMillis = 360, easing = SettingsGlideEasing),
            label = "settingsLandscapeSlide"
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val totalW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val gapPx = with(density) { 18.dp.toPx() }
            val leftW = totalW * 0.40f
            val rightW = (totalW - leftW - gapPx).coerceAtLeast(1f)
            val catStartX = leftW + gapPx + ((rightW - leftW) * 0.5f)
            val catCurrentX = catStartX * (1f - slideProgress)
            val rightPaneWidthDp = with(density) { rightW.toDp() }
            val leftPaneWidthDp = with(density) { leftW.toDp() }
            // 1. LEFT ROOT TITLE (fades out & scales down gently when a category is tapped)
            if (slideProgress < 0.98f) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(leftPaneWidthDp)
                        .fillMaxHeight()
                        .padding(bottom = 84.dp, start = 8.dp)
                        .graphicsLayer {
                            alpha = (1f - slideProgress * 1.45f).coerceIn(0f, 1f)
                            scaleX = 1f - 0.06f * slideProgress
                            scaleY = 1f - 0.06f * slideProgress
                        }
                ) {
                    Text(
                        text = "Settings",
                        color = colors.textMain,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Stella v1.0.0 • ColorOS Living Flow",
                        color = colors.textDim,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Pick a section on the right to customize Stella.",
                        color = colors.textDim.copy(alpha = 0.72f),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
            // 2. RIGHT DETAIL OPTIONS PANE (glides in & smoothly glides when switching categories)
            if (slideProgress > 0.04f && state.settingsCategory != SettingsCategory.ROOT) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .width(rightPaneWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            alpha = ((slideProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                            translationX = (1f - slideProgress) * 48f
                        }
                ) {
                    AnimatedContent(
                        targetState = state.settingsCategory,
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = tween(260, easing = SettingsGlideEasing),
                                initialOffsetY = { it / 16 }
                            ) + scaleIn(tween(260, easing = SettingsGlideEasing), initialScale = 0.97f) + fadeIn(tween(220))) togetherWith
                                (slideOutVertically(
                                    animationSpec = tween(160),
                                    targetOffsetY = { -it / 22 }
                                ) + scaleOut(tween(150), targetScale = 0.98f) + fadeOut(tween(140)))
                        },
                        label = "landscapeSettingsDetailGlide"
                    ) { activeCat ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalEdgeFade(topFade = 0.015f, bottomFade = 0.14f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 115.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeCat.label,
                                    color = colors.textMain,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                val backInt = remember { MutableInteractionSource() }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .bouncyPressScale(backInt, pressedScale = 0.92f)
                                        .clip(CircleShape)
                                        .background(colors.chipBg)
                                        
                                        .clickable(interactionSource = backInt, indication = null) {
                                            onSelectCategory(SettingsCategory.ROOT)
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = colors.textMain, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Overview", color = colors.textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            SettingsCategoryDetailContent(
                                category = activeCat,
                                state = state,
                                accent = accent,
                                onTriggerUpload = onTriggerUpload,
                                onToggleLiteMode = onToggleLiteMode,
                                onSetThemeMode = onSetThemeMode,
                                onSetHomeBg = onSetHomeBg,
                                onSetPlayerBg = onSetPlayerBg,
                                onSetPlayerAppearance = onSetPlayerAppearance,
                                onSetProgressBarStyle = onSetProgressBarStyle,
                                onToggleSeekbarLiveVisualizer = onToggleSeekbarLiveVisualizer,
                                onToggleInstrumentalLiveVisualizer = onToggleInstrumentalLiveVisualizer,
                                onSetFluidBlur = onSetFluidBlur,
                                onSetAppAccent = onSetAppAccent,
                                onSetPlayerAccent = onSetPlayerAccent,
                                onOpenCustomColor = { customColorTarget = it },
                                onToggleInlinePlayerLyrics = onToggleInlinePlayerLyrics,
                                onToggleAnimatedCovers = onToggleAnimatedCovers,
                                onSetPreferredLyricsProvider = onSetPreferredLyricsProvider,
                                onSetLyricScale = onSetLyricScale,
                                onToggleSpringLyrics = onToggleSpringLyrics,
                                onToggleGlowingLyrics = onToggleGlowingLyrics,
                                onToggleBlurUnplayedLyrics = onToggleBlurUnplayedLyrics,
                                onToggleEnlargeActiveLyric = onToggleEnlargeActiveLyric,
                                onToggleWordByWordLyrics = onToggleWordByWordLyrics,
                                onToggleSeparateBgVocals = onToggleSeparateBgVocals,
                                onToggleRomanizeLyrics = onToggleRomanizeLyrics,
                                onToggleTranslateLyrics = onToggleTranslateLyrics,
                                onToggleAutoFetchLyrics = onToggleAutoFetchLyrics,
                                onToggleVolumeSlider = onToggleVolumeSlider,
                                onSetSpeed = onSetSpeed,
                                onTogglePreservePitch = onTogglePreservePitch,
                                onSetCrossfade = onSetCrossfade,
                                onToggleResumeLast = onToggleResumeLast,
                                onSetEqPreset = onSetEqPreset,
                                onSetCustomEqBand = onSetCustomEqBand,
                                onResetCustomEq = onResetCustomEq,
                                onToggleAutoMix = onToggleAutoMix,
                                onSetSleepTimer = onSetSleepTimer,
                                onOpenCustomSleep = { showCustomSleepDialog = true },
                                onToggleLyricsProvider = onToggleLyricsProvider,
                                onSetInstrumentalStyle = onSetInstrumentalStyle,
                                onSetMiniPlayerBlur = onSetMiniPlayerBlur,
                                onSetMiniPlayerHeightDp = onSetMiniPlayerHeightDp,
                                onSetMiniPlayerCornerDp = onSetMiniPlayerCornerDp,
                                onSetMiniPlayerWidthScale = onSetMiniPlayerWidthScale,
                                onSetMiniPlayerMerged = onSetMiniPlayerMerged,
                                onSetNavBarBlur = onSetNavBarBlur,
                                onSetNavBarHeightDp = onSetNavBarHeightDp,
                                onSetNavBarCornerDp = onSetNavBarCornerDp,
                                onSetNavBarWidthScale = onSetNavBarWidthScale,
                                onSetNavBarMerged = onSetNavBarMerged,
                                onRequestClearData = onRequestClearData
                            )
                        }
                    }
                }
            }
            // 3. CATEGORY CARDS COLUMN (pure GPU translationX, zero per-frame width relayout!)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .width(leftPaneWidthDp)
                    .graphicsLayer { translationX = catCurrentX }
                    .fillMaxHeight()
                    .verticalEdgeFade(topFade = 0.015f, bottomFade = 0.14f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 115.dp)
            ) {
                SettingsCategoryListCards(
                    state = state,
                    accent = accent,
                    selectedCategory = state.settingsCategory,
                    onSelectCategory = onSelectCategory
                )
            }
        }
        return
    }
    // PORTRAIT SETTINGS (Root -> Sub-pages with smooth glide flow)
    AnimatedContent(
        targetState = state.settingsCategory,
        transitionSpec = {
            val forward = targetState != SettingsCategory.ROOT
            (slideInHorizontally(
                animationSpec = tween(280, easing = SettingsGlideEasing),
                initialOffsetX = { if (forward) it / 4 else -it / 4 }
            ) + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(
                    animationSpec = tween(220, easing = SettingsGlideEasing),
                    targetOffsetX = { if (forward) -it / 6 else it / 6 }
                ) + fadeOut(tween(150)))
        },
        label = "settingsNavFlow",
        modifier = Modifier.fillMaxSize()
    ) { category ->
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalEdgeFade(topFade = 0.02f, bottomFade = 0.12f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 14.dp, bottom = 195.dp)
        ) {
            if (category == SettingsCategory.ROOT) {
                Text(
                    text = "Settings",
                    color = colors.textMain,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Stella v1.0.0 • ColorOS Living Flow",
                    color = colors.textDim,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                SettingsCategoryListCards(
                    state = state,
                    accent = accent,
                    selectedCategory = SettingsCategory.ROOT,
                    onSelectCategory = onSelectCategory
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val backInt = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .bouncyPressScale(backInt, pressedScale = 0.92f)
                            .clip(CircleShape)
                            .background(colors.chipBg)
                            
                            .clickable(interactionSource = backInt, indication = null) {
                                onSelectCategory(SettingsCategory.ROOT)
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "Back", tint = colors.textMain,
 modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Settings", color = colors.textMain, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = category.label,
                        color = colors.textMain,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SettingsCategoryDetailContent(
                    category = category,
                    state = state,
                    accent = accent,
                    onTriggerUpload = onTriggerUpload,
                    onToggleLiteMode = onToggleLiteMode,
                    onSetThemeMode = onSetThemeMode,
                    onSetHomeBg = onSetHomeBg,
                    onSetPlayerBg = onSetPlayerBg,
                                onSetPlayerAppearance = onSetPlayerAppearance,
                    onSetProgressBarStyle = onSetProgressBarStyle,
                    onToggleSeekbarLiveVisualizer = onToggleSeekbarLiveVisualizer,
                    onToggleInstrumentalLiveVisualizer = onToggleInstrumentalLiveVisualizer,
                    onSetFluidBlur = onSetFluidBlur,
                    onSetAppAccent = onSetAppAccent,
                    onSetPlayerAccent = onSetPlayerAccent,
                    onOpenCustomColor = { customColorTarget = it },
                    onToggleInlinePlayerLyrics = onToggleInlinePlayerLyrics,
                    onToggleAnimatedCovers = onToggleAnimatedCovers,
                    onSetPreferredLyricsProvider = onSetPreferredLyricsProvider,
                    onSetLyricScale = onSetLyricScale,
                    onToggleSpringLyrics = onToggleSpringLyrics,
                    onToggleGlowingLyrics = onToggleGlowingLyrics,
                    onToggleBlurUnplayedLyrics = onToggleBlurUnplayedLyrics,
                    onToggleEnlargeActiveLyric = onToggleEnlargeActiveLyric,
                    onToggleWordByWordLyrics = onToggleWordByWordLyrics,
                    onToggleSeparateBgVocals = onToggleSeparateBgVocals,
                    onToggleRomanizeLyrics = onToggleRomanizeLyrics,
                    onToggleTranslateLyrics = onToggleTranslateLyrics,
                    onToggleAutoFetchLyrics = onToggleAutoFetchLyrics,
                    onToggleVolumeSlider = onToggleVolumeSlider,
                    onSetSpeed = onSetSpeed,
                    onTogglePreservePitch = onTogglePreservePitch,
                    onSetCrossfade = onSetCrossfade,
                    onToggleResumeLast = onToggleResumeLast,
                    onSetEqPreset = onSetEqPreset,
                    onSetCustomEqBand = onSetCustomEqBand,
                    onResetCustomEq = onResetCustomEq,
                    onToggleAutoMix = onToggleAutoMix,
                    onSetSleepTimer = onSetSleepTimer,
                    onOpenCustomSleep = { showCustomSleepDialog = true },
                    onToggleLyricsProvider = onToggleLyricsProvider,
                    onSetInstrumentalStyle = onSetInstrumentalStyle,
                    onSetMiniPlayerBlur = onSetMiniPlayerBlur,
                    onSetMiniPlayerHeightDp = onSetMiniPlayerHeightDp,
                    onSetMiniPlayerCornerDp = onSetMiniPlayerCornerDp,
                    onSetMiniPlayerWidthScale = onSetMiniPlayerWidthScale,
                    onSetMiniPlayerMerged = onSetMiniPlayerMerged,
                    onSetNavBarBlur = onSetNavBarBlur,
                    onSetNavBarHeightDp = onSetNavBarHeightDp,
                    onSetNavBarCornerDp = onSetNavBarCornerDp,
                    onSetNavBarWidthScale = onSetNavBarWidthScale,
                    onSetNavBarMerged = onSetNavBarMerged,
                    onRequestClearData = onRequestClearData
                )
            }
        }
    }
}
@Composable
private fun SettingsCategoryListCards(
    state: PlayerUiState,
    accent: Color,
    selectedCategory: SettingsCategory,
    onSelectCategory: (SettingsCategory) -> Unit
) {
    val s = state.settings
    SettingsCategoryCard(
        title = "Library & Storage",
        subtitle = state.storageStatsLabel,
        icon = Icons.Rounded.Storage,
        accent = accent,
        selected = selectedCategory == SettingsCategory.LIBRARY,
        liteMode = s.liteMode,
        onClick = { onSelectCategory(SettingsCategory.LIBRARY) }
    )
    SettingsCategoryCard(
        title = "Appearance & Player",
        subtitle = "${s.themeMode.label} • ${s.playerBg.label} • ${s.progressBarStyle.label}",
        icon = Icons.Rounded.Layers,
        accent = accent,
        selected = selectedCategory == SettingsCategory.APPEARANCE,
        liteMode = s.liteMode,
        onClick = { onSelectCategory(SettingsCategory.APPEARANCE) }
    )
    SettingsCategoryCard(
        title = "Mini Player & Nav Bar",
        subtitle = "${if (s.miniPlayerMerged) "Merged" else "Pill"} mini • ${if (s.navBarMerged) "Docked" else "Floating"} nav",
        icon = Icons.Rounded.Dock,
        accent = accent,
        selected = selectedCategory == SettingsCategory.NAVIGATION,
        liteMode = s.liteMode,
        onClick = { onSelectCategory(SettingsCategory.NAVIGATION) }
    )
    SettingsCategoryCard(
        title = "Lyrics",
        subtitle = "${LyricsProviderId.fromKey(s.preferredLyricsProvider).label} • ${if (s.wordByWordLyrics) "Word-by-Word" else "Line Sync"}",
        icon = Icons.Rounded.Subtitles,
        accent = accent,
        selected = selectedCategory == SettingsCategory.LYRICS,
        liteMode = s.liteMode,
        onClick = { onSelectCategory(SettingsCategory.LYRICS) }
    )
    SettingsCategoryCard(
        title = "Audio Engine",
        subtitle = "${String.format("%.1f", s.playbackSpeed)}x • ${s.eqPreset.label} EQ • ${if (s.autoMixEnabled) "AutoMix On" else "Crossfade ${s.crossfadeSec}s"}",
        icon = Icons.Rounded.GraphicEq,
        accent = accent,
        selected = selectedCategory == SettingsCategory.AUDIO,
        liteMode = s.liteMode,
        onClick = { onSelectCategory(SettingsCategory.AUDIO) }
    )
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsCategoryDetailContent(
    category: SettingsCategory,
    state: PlayerUiState,
    accent: Color,
    onTriggerUpload: () -> Unit,
    onToggleLiteMode: (Boolean) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHomeBg: (HomeBgMode) -> Unit,
    onSetPlayerBg: (HomeBgMode) -> Unit,
    onSetPlayerAppearance: (PlayerAppearance) -> Unit = {},
    onSetProgressBarStyle: (ProgressBarStyle) -> Unit,
    onToggleSeekbarLiveVisualizer: (Boolean) -> Unit,
    onToggleInstrumentalLiveVisualizer: (Boolean) -> Unit,
    onSetFluidBlur: (Float) -> Unit,
    onSetAppAccent: (String) -> Unit,
    onSetPlayerAccent: (String) -> Unit,
    onOpenCustomColor: (String) -> Unit,
    onToggleInlinePlayerLyrics: (Boolean) -> Unit,
    onToggleAnimatedCovers: (Boolean) -> Unit,
    onSetPreferredLyricsProvider: (LyricsProviderId) -> Unit,
    onSetLyricScale: (Float) -> Unit,
    onToggleSpringLyrics: (Boolean) -> Unit,
    onToggleGlowingLyrics: (Boolean) -> Unit,
    onToggleBlurUnplayedLyrics: (Boolean) -> Unit,
    onToggleEnlargeActiveLyric: (Boolean) -> Unit,
    onToggleWordByWordLyrics: (Boolean) -> Unit,
    onToggleSeparateBgVocals: (Boolean) -> Unit,
    onToggleRomanizeLyrics: (Boolean) -> Unit,
    onToggleTranslateLyrics: (Boolean) -> Unit,
    onToggleAutoFetchLyrics: (Boolean) -> Unit,
    onToggleVolumeSlider: (Boolean) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onTogglePreservePitch: (Boolean) -> Unit,
    onSetCrossfade: (Int) -> Unit,
    onToggleResumeLast: (Boolean) -> Unit,
    onSetEqPreset: (EqPreset) -> Unit,
    onSetCustomEqBand: (Int, Float) -> Unit,
    onResetCustomEq: () -> Unit,
    onToggleAutoMix: (Boolean) -> Unit,
    onSetSleepTimer: (String) -> Unit,
    onOpenCustomSleep: () -> Unit,
    onToggleLyricsProvider: (LyricsProviderId, Boolean) -> Unit,
    onSetInstrumentalStyle: (InstrumentalStyle) -> Unit,
    onSetMiniPlayerBlur: (Float) -> Unit,
    onSetMiniPlayerHeightDp: (Int) -> Unit,
    onSetMiniPlayerCornerDp: (Int) -> Unit,
    onSetMiniPlayerWidthScale: (Float) -> Unit,
    onSetMiniPlayerMerged: (Boolean) -> Unit,
    onSetNavBarBlur: (Float) -> Unit,
    onSetNavBarHeightDp: (Int) -> Unit,
    onSetNavBarCornerDp: (Int) -> Unit,
    onSetNavBarWidthScale: (Float) -> Unit,
    onSetNavBarMerged: (Boolean) -> Unit,
    onRequestClearData: () -> Unit
) {
    val s = state.settings
    val colors = LocalAppColors.current
    when (category) {
        SettingsCategory.LIBRARY -> {
            SettingsSectionCard(title = "Import & Storage", icon = Icons.Rounded.Storage, liteMode = s.liteMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f))
                        
                        .clickable(onClick = onTriggerUpload)
                        .padding(vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.Upload, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Load Audio / .LRC Files", color = colors.textMain, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.cardBg)
                        
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Stored Songs", color = colors.textDim, fontSize = 13.5.sp)
                    Text(state.storageStatsLabel, color = colors.textMain, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color(0x29FF3C3C))
                        
                        .clickable(onClick = onRequestClearData)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clear All Data", color = Color(0xFFFF6B6B), fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                }
            }
        }
        SettingsCategory.APPEARANCE -> {
            SettingsSectionCard(title = "Accents (Split App & Player)", icon = Icons.Rounded.ColorLens, liteMode = s.liteMode) {
                Text("App Accent (Home, Library, Settings)", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text("Stays fixed regardless of the playing song or player accent.", color = colors.textDim, fontSize = 11.5.sp)
                Spacer(Modifier.height(8.dp))
                val isAppCustom = s.appAccentMode != "material_you" &&
                    !s.appAccentMode.equals("#ffffff", ignoreCase = true) &&
                    ACCENT_SWATCHES.none { it.equals(s.appAccentMode, ignoreCase = true) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("Material You", s.appAccentMode == "material_you", accent) { onSetAppAccent("material_you") }
                    SegChip("White", s.appAccentMode.equals("#ffffff", ignoreCase = true), accent) { onSetAppAccent("#ffffff") }
                    ACCENT_SWATCHES.forEach { hex ->
                        val active = s.appAccentMode.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .scale(if (active) 1.16f else 1f)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(2.dp, if (active) colors.textMain else colors.glassBorder, CircleShape)
                                .clickable { onSetAppAccent(hex) }
                        )
                    }
                    SegChip(
                        label = if (isAppCustom) "Custom (${s.appAccentMode.uppercase()})" else "Custom...",
                        active = isAppCustom,
                        accent = accent
                    ) { onOpenCustomColor("app") }
                }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = colors.glassBorder)
                Spacer(Modifier.height(14.dp))
                Text("Player Accent (Now Playing Only)", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text("Only affects the full-screen Player controls & progress bar.", color = colors.textDim, fontSize = 11.5.sp)
                Spacer(Modifier.height(8.dp))
                val isPlayerCustom = s.playerAccentMode !in listOf("album", "auto", "app", "material_you") &&
                    ACCENT_SWATCHES.none { it.equals(s.playerAccentMode, ignoreCase = true) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SegChip("Album Cover", s.playerAccentMode == "album" || s.playerAccentMode == "auto", accent) { onSetPlayerAccent("album") }
                    SegChip("Match App", s.playerAccentMode == "app", accent) { onSetPlayerAccent("app") }
                    SegChip("Material You", s.playerAccentMode == "material_you", accent) { onSetPlayerAccent("material_you") }
                    ACCENT_SWATCHES.forEach { hex ->
                        val active = s.playerAccentMode.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .scale(if (active) 1.16f else 1f)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(2.dp, if (active) colors.textMain else colors.glassBorder, CircleShape)
                                .clickable { onSetPlayerAccent(hex) }
                        )
                    }
                    SegChip(
                        label = if (isPlayerCustom) "Custom (${s.playerAccentMode.uppercase()})" else "Custom...",
                        active = isPlayerCustom,
                        accent = accent
                    ) { onOpenCustomColor("player") }
                }
            }
            SettingsSectionCard(title = "Theme & Backgrounds", icon = Icons.Rounded.Layers, liteMode = s.liteMode) {
                Text("App Theme", color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        SegChip(mode.label, s.themeMode == mode, accent) { onSetThemeMode(mode) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                SettingToggleRow(
                    title = "Lite Mode",
                    subtitle = "Disables live fluid & heavy blurs; uses album art color on the player.",
                    checked = s.liteMode,
                    accent = accent,
                    onCheckedChange = onToggleLiteMode
                )
                Spacer(Modifier.height(14.dp))
                Text("Home Background", color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomeBgMode.entries.forEach { mode ->
                        SegChip(mode.label, s.homeBg == mode, accent) { onSetHomeBg(mode) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Player Background", color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HomeBgMode.entries.forEach { mode ->
                        SegChip(mode.label, s.playerBg == mode, accent) { onSetPlayerBg(mode) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                SettingSliderRow(
                    label = "Live Fluid Blur (${(s.fluidBlur * 100).roundToInt()}%)",
                    value = s.fluidBlur,
                    range = 0f..1f,
                    steps = 9,
                    accent = accent,
                    onValueChange = onSetFluidBlur
                )
            }
            SettingsSectionCard(title = "Main Player UI", icon = Icons.Rounded.Album, liteMode = s.liteMode) {
                Text("Player Appearance", color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("Choose Classic or ColorOS 17 Lockscreen (edge-to-edge mirrored cover + live blur card).", color = colors.textDim, fontSize = 11.5.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlayerAppearance.entries.forEach { ap ->
                        SegChip(ap.label, s.playerAppearance == ap, accent) { onSetPlayerAppearance(ap) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Progress Bar Style", color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProgressBarStyle.entries.forEach { barStyle ->
                        SegChip(barStyle.label, s.progressBarStyle == barStyle, accent) { onSetProgressBarStyle(barStyle) }
                    }
                }
                if (s.progressBarStyle != ProgressBarStyle.CLASSIC) {
                    Spacer(Modifier.height(12.dp))
                    SettingToggleRow(
                        title = "Live Vocal Visualizer (Seekbar)",
                        subtitle = "Reacts to live vocal frequencies when on; plays smooth rhythmic wave animation when off.",
                        checked = s.seekbarLiveVisualizer,
                        accent = accent,
                        onCheckedChange = onToggleSeekbarLiveVisualizer
                    )
                }
                Spacer(Modifier.height(14.dp))
                SettingToggleRow(
                    title = "Show Lyrics on Main Player",
                    subtitle = "Shows live word-by-word lyrics & instrumental dots directly on the player screen.",
                    checked = s.inlinePlayerLyrics,
                    accent = accent,
                    onCheckedChange = onToggleInlinePlayerLyrics
                )
                Spacer(Modifier.height(12.dp))
                SettingToggleRow(
                    title = "Animated Album Covers (Apple Music)",
                    subtitle = "Streams official Apple Music looping motion covers when available.",
                    checked = s.animatedCovers,
                    accent = accent,
                    onCheckedChange = onToggleAnimatedCovers
                )
                Spacer(Modifier.height(12.dp))
                SettingToggleRow(
                    title = "Volume Slider on Player",
                    subtitle = "Shows the volume bar on the Now Playing screen.",
                    checked = s.showVolume,
                    accent = accent,
                    onCheckedChange = onToggleVolumeSlider
                )
            }
        }
        SettingsCategory.NAVIGATION -> {
            SettingsSectionCard(title = "Mini Player Bar", icon = Icons.Rounded.Dock, liteMode = s.liteMode) {
                SettingToggleRow(
                    title = "Merge with Navigation Bar",
                    subtitle = "In landscape, the mini player shrinks to half-width — swipe left/right to move sides.",
                    checked = s.miniPlayerMerged,
                    accent = accent,
                    onCheckedChange = onSetMiniPlayerMerged
                )
                Spacer(Modifier.height(10.dp))
                SettingSliderRow(
                    label = "Blur (${(s.miniPlayerBlur * 100).roundToInt()}%)",
                    value = s.miniPlayerBlur,
                    range = 0f..1f,
                    steps = 9,
                    accent = accent,
                    onValueChange = onSetMiniPlayerBlur
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Height (${s.miniPlayerHeightDp}dp)",
                    value = s.miniPlayerHeightDp.toFloat(),
                    range = 52f..84f,
                    steps = 15,
                    accent = accent,
                    onValueChange = { onSetMiniPlayerHeightDp(it.roundToInt()) }
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Width Size (${(s.miniPlayerWidthScale * 100).roundToInt()}%)",
                    value = s.miniPlayerWidthScale,
                    range = 0.82f..1.0f,
                    steps = 8,
                    accent = accent,
                    onValueChange = onSetMiniPlayerWidthScale
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Corner Radius (${s.miniPlayerCornerDp}dp)",
                    value = s.miniPlayerCornerDp.toFloat(),
                    range = 0f..32f,
                    steps = 15,
                    accent = accent,
                    onValueChange = { onSetMiniPlayerCornerDp(it.roundToInt()) }
                )
            }
            SettingsSectionCard(title = "Navigation Bar", icon = Icons.Rounded.Layers, liteMode = s.liteMode) {
                SettingToggleRow(
                    title = "Docked Bar (Edge-to-Edge)",
                    subtitle = "Turn off to float the navigation bar as a rounded pill.",
                    checked = s.navBarMerged,
                    accent = accent,
                    onCheckedChange = onSetNavBarMerged
                )
                Spacer(Modifier.height(10.dp))
                SettingSliderRow(
                    label = "Blur (${(s.navBarBlur * 100).roundToInt()}%)",
                    value = s.navBarBlur,
                    range = 0f..1f,
                    steps = 9,
                    accent = accent,
                    onValueChange = onSetNavBarBlur
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Height (${s.navBarHeightDp}dp)",
                    value = s.navBarHeightDp.toFloat(),
                    range = 54f..88f,
                    steps = 16,
                    accent = accent,
                    onValueChange = { onSetNavBarHeightDp(it.roundToInt()) }
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Width Size (${(s.navBarWidthScale * 100).roundToInt()}%)",
                    value = s.navBarWidthScale,
                    range = 0.82f..1.0f,
                    steps = 8,
                    accent = accent,
                    onValueChange = onSetNavBarWidthScale
                )
                Spacer(Modifier.height(8.dp))
                SettingSliderRow(
                    label = "Corner Radius (${s.navBarCornerDp}dp)",
                    value = s.navBarCornerDp.toFloat(),
                    range = 0f..32f,
                    steps = 15,
                    accent = accent,
                    onValueChange = { onSetNavBarCornerDp(it.roundToInt()) }
                )
            }
        }
        SettingsCategory.LYRICS -> {
            SettingsSectionCard(title = "Lyrics Sources", icon = Icons.Rounded.CloudDownload, liteMode = s.liteMode) {
                Text("Preferred Mode", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LyricsProviderId.entries.filter { !it.requiresAuth }.forEach { pid ->
                        SegChip(pid.label, s.preferredLyricsProvider == pid.key, accent) {
                            onSetPreferredLyricsProvider(pid)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingToggleRow(
                    title = "Auto-Fetch Online Lyrics",
                    subtitle = "Runs the enabled lyrics waterfall automatically when a track has no lyrics.",
                    checked = s.autoFetchLyrics,
                    accent = accent,
                    onCheckedChange = onToggleAutoFetchLyrics
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.glassBorder)
                Spacer(Modifier.height(12.dp))
                Text("Enabled Providers (* requires login or auto-generated)", color = colors.textDim, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LyricsProviderId.entries.filter { it != LyricsProviderId.AUTO }.forEach { pid ->
                        val enabled = !pid.requiresAuth && pid.key !in s.disabledLyricsProviders
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = pid.label,
                                    color = if (pid.requiresAuth) colors.textDim.copy(alpha = 0.55f) else colors.textMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pid.tierNote,
                                    color = colors.textDim.copy(alpha = if (pid.requiresAuth) 0.45f else 0.72f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = enabled,
                                enabled = !pid.requiresAuth,
                                onCheckedChange = { onToggleLyricsProvider(pid, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF0A0A0A),
                                    checkedTrackColor = accent,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = colors.chipBg,
                                    uncheckedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
            SettingsSectionCard(title = "Lyrics Display & Physics", icon = Icons.Rounded.Subtitles, liteMode = s.liteMode) {
                Text("Instrumental Break Style", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("Pops in smoothly during instrumental breaks and collapses when vocals return.", color = colors.textDim, fontSize = 11.5.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InstrumentalStyle.entries.forEach { st ->
                        SegChip(st.label, s.instrumentalStyle == st, accent) { onSetInstrumentalStyle(st) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingToggleRow(
                    title = "Live Audio Visualizer (Instrumental)",
                    subtitle = "Pulses Ribbon Bar to live audio; Dots and Loading Bar always stay smooth.",
                    checked = s.instrumentalLiveVisualizer,
                    accent = accent,
                    onCheckedChange = onToggleInstrumentalLiveVisualizer
                )
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = colors.glassBorder)
                Spacer(Modifier.height(12.dp))
                SettingSliderRow(
                    label = "Lyrics Size (${String.format("%.1f", s.lyricScale)}x)",
                    value = s.lyricScale,
                    range = 0.8f..1.5f,
                    steps = 6,
                    accent = accent,
                    onValueChange = onSetLyricScale
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Spring Lyrics",
                    subtitle = "Scrolls lyrics with smooth spring deceleration.",
                    checked = s.springLyrics,
                    accent = accent,
                    onCheckedChange = onToggleSpringLyrics
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Word-by-Word Lyrics",
                    subtitle = "Highlights each syllable as it is sung when real TTML / QRC / YRC / KRC timing exists.",
                    checked = s.wordByWordLyrics,
                    accent = accent,
                    onCheckedChange = onToggleWordByWordLyrics
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Auto Pop-Up Background Vocals",
                    subtitle = "Smoothly pops in harmonies right when sung and collapses them cleanly after.",
                    checked = s.separateBgVocals,
                    accent = accent,
                    onCheckedChange = onToggleSeparateBgVocals
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Glowing Lyrics",
                    subtitle = "Adds a soft white bloom around the active lyric line.",
                    checked = s.glowingLyrics,
                    accent = accent,
                    onCheckedChange = onToggleGlowingLyrics
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Blur Inactive Lines",
                    subtitle = "Softly blurs upcoming lyric lines until they play.",
                    checked = s.blurUnplayedLyrics,
                    accent = accent,
                    onCheckedChange = onToggleBlurUnplayedLyrics
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Enlarge Active Line",
                    subtitle = "Smoothly scales up the currently playing lyric line.",
                    checked = s.enlargeActiveLyric,
                    accent = accent,
                    onCheckedChange = onToggleEnlargeActiveLyric
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Romanize Lyrics",
                    subtitle = "Shows synced Romaji directly below original lyrics.",
                    checked = s.romanizeLyrics,
                    accent = accent,
                    onCheckedChange = onToggleRomanizeLyrics
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Translate Lyrics",
                    subtitle = "Displays English translations below lyrics and caches them offline.",
                    checked = s.translateLyrics,
                    accent = accent,
                    onCheckedChange = onToggleTranslateLyrics
                )
            }
        }
        SettingsCategory.AUDIO -> {
            SettingsSectionCard(title = "Transitions & AutoMix", icon = Icons.Rounded.GraphicEq, liteMode = s.liteMode) {
                SettingToggleRow(
                    title = "Beat-Matched AutoMix",
                    subtitle = "Dual-deck BPM & beat-phase matching with smooth equal-power blending into the next song.",
                    checked = s.autoMixEnabled,
                    accent = accent,
                    onCheckedChange = onToggleAutoMix
                )
                Spacer(Modifier.height(10.dp))
                SettingSliderRow(
                    label = "Fallback Crossfade (${s.crossfadeSec}s)",
                    value = s.crossfadeSec.toFloat(),
                    range = 0f..8f,
                    steps = 7,
                    accent = accent,
                    onValueChange = { onSetCrossfade(it.roundToInt()) }
                )
                Spacer(Modifier.height(10.dp))
                SettingSliderRow(
                    label = "Playback Speed (${String.format("%.1f", s.playbackSpeed)}x)",
                    value = s.playbackSpeed,
                    range = 0.5f..2.0f,
                    steps = 14,
                    accent = accent,
                    onValueChange = onSetSpeed
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Preserve Pitch",
                    subtitle = null,
                    checked = s.preservePitch,
                    accent = accent,
                    onCheckedChange = onTogglePreservePitch
                )
                Spacer(Modifier.height(10.dp))
                SettingToggleRow(
                    title = "Resume Last Track",
                    subtitle = "Restores your last played song on startup.",
                    checked = s.resumeLast,
                    accent = accent,
                    onCheckedChange = onToggleResumeLast
                )
            }
            SettingsSectionCard(title = "Equalizer (Presets & 5-Band Custom)", icon = Icons.Rounded.GraphicEq, liteMode = s.liteMode) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EqPreset.entries.forEach { preset ->
                        SegChip(preset.label, s.eqPreset == preset, accent) { onSetEqPreset(preset) }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (s.eqPreset == EqPreset.CUSTOM) "Custom Bands (Active)" else "Drag any band for Custom EQ",
                        color = if (s.eqPreset == EqPreset.CUSTOM) accent else colors.textDim,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Reset Flat",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onResetCustomEq)
                    )
                }
                Spacer(Modifier.height(6.dp))
                EQ_BAND_LABELS.forEachIndexed { idx, freqLabel ->
                    val bandDb = s.customEqBands.getOrElse(idx) { 0f }
                    val sign = if (bandDb > 0f) "+" else ""
                    SettingSliderRow(
                        label = "$freqLabel ($sign${String.format("%.1f", bandDb)} dB)",
                        value = bandDb,
                        range = -12f..12f,
                        steps = 47,
                        accent = accent,
                        onValueChange = { onSetCustomEqBand(idx, it) }
                    )
                }
            }
            SettingsSectionCard(title = "Sleep Timer", icon = Icons.Rounded.GraphicEq, liteMode = s.liteMode) {
                val sleepOptions = listOf("0" to "Off", "15" to "15m", "30" to "30m", "45" to "45m", "60" to "60m", "track" to "End of Track")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sleepOptions.forEach { (key, label) ->
                        SegChip(label, state.sleepTimer.selectedOption == key, accent) { onSetSleepTimer(key) }
                    }
                    val customActive = state.sleepTimer.selectedOption == "custom"
                    SegChip(
                        label = if (customActive && !state.sleepTimer.badgeText.isNullOrBlank()) "Custom (${state.sleepTimer.badgeText.removePrefix("⏱ ")})" else "Custom...",
                        active = customActive,
                        accent = accent,
                        onClick = onOpenCustomSleep
                    )
                }
            }
        }
        SettingsCategory.ROOT -> Unit
    }
}
@Composable
private fun CustomColorPickerDialog(
    title: String,
    initialColor: Color,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val colors = LocalAppColors.current
    var r by remember { mutableFloatStateOf(initialColor.red * 255f) }
    var g by remember { mutableFloatStateOf(initialColor.green * 255f) }
    var b by remember { mutableFloatStateOf(initialColor.blue * 255f) }
    var hexInput by remember { mutableStateOf(colorToHex(initialColor)) }
    val preview = Color(r.roundToInt().coerceIn(0, 255), g.roundToInt().coerceIn(0, 255), b.roundToInt().coerceIn(0, 255))
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogBg,
        titleContentColor = colors.textMain,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(preview)
                            .border(1.5.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            val clean = raw.trim().removePrefix("#")
                            if (clean.length == 6 && clean.all { it in "0123456789abcdefABCDEF" }) {
                                val parsed = parseHexColor("#$clean")
                                r = parsed.red * 255f
                                g = parsed.green * 255f
                                b = parsed.blue * 255f
                            }
                        },
                        label = { Text("Hex (#RRGGBB)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textMain,
                            unfocusedTextColor = colors.textMain,
                            focusedBorderColor = preview,
                            unfocusedBorderColor = colors.glassBorder,
                            focusedLabelColor = preview,
                            unfocusedLabelColor = colors.textDim
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                ColorChannelSlider("R", r, Color(0xFFFF5252)) {
                    r = it
                    hexInput = colorToHex(Color(r.roundToInt(), g.roundToInt(), b.roundToInt()))
                }
                ColorChannelSlider("G", g, Color(0xFF4ADE80)) {
                    g = it
                    hexInput = colorToHex(Color(r.roundToInt(), g.roundToInt(), b.roundToInt()))
                }
                ColorChannelSlider("B", b, Color(0xFF38BDF8)) {
                    b = it
                    hexInput = colorToHex(Color(r.roundToInt(), g.roundToInt(), b.roundToInt()))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(colorToHex(preview)) }) {
                Text("Apply", color = preview, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textDim)
            }
        }
    )
}
@Composable
private fun CustomSleepTimerDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onApply: (hours: Int, minutes: Int) -> Unit
) {
    val colors = LocalAppColors.current
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(25) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogBg,
        titleContentColor = colors.textMain,
        title = { Text("Custom Sleep Timer", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (hours > 0) "${hours}h ${minutes}m" else "${minutes} min",
                    color = accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                SettingSliderRow(
                    label = "Hours ($hours)",
                    value = hours.toFloat(),
                    range = 0f..12f,
                    steps = 11,
                    accent = accent,
                    onValueChange = { hours = it.roundToInt() }
                )
                SettingSliderRow(
                    label = "Minutes ($minutes)",
                    value = minutes.toFloat(),
                    range = 0f..59f,
                    steps = 58,
                    accent = accent,
                    onValueChange = { minutes = it.roundToInt() }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(hours, minutes) }) {
                Text("Start Timer", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textDim)
            }
        }
    )
}
@Composable
private fun ColorChannelSlider(label: String, value: Float, tint: Color, onChange: (Float) -> Unit) {
    val colors = LocalAppColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = tint, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.width(16.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint, inactiveTrackColor = colors.chipBg),
            modifier = Modifier.weight(1f)
        )
        Text("${value.roundToInt()}", color = colors.textDim, fontSize = 12.sp, modifier = Modifier.width(30.dp))
    }
}
@Composable
private fun SettingsCategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean = false,
    liteMode: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val cardShape = RoundedCornerShape(26.dp)
    GlassBox(
        liteMode = liteMode,
        blurEnabled = false,
        tint = if (selected) accent.copy(alpha = 0.16f) else colors.cardBg,
        shape = cardShape,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPressScale(interaction, pressedScale = 0.96f)
            .touchContourGlow(shape = cardShape, glowColor = accent, active = selected, liteMode = liteMode)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.28f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = if (selected) accent else colors.textMain, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = colors.textDim, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = if (selected) accent else colors.textDim, modifier = Modifier.size(20.dp))
        }
    }
}
@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    liteMode: Boolean,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    GlassBox(
        shape = RoundedCornerShape(26.dp),
        liteMode = liteMode,
        blurEnabled = false,
        tint = colors.cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Icon(icon, contentDescription = null, tint = colors.textMain, modifier = Modifier.size(20.dp))
                Text(title, color = colors.textMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.glassBorder.copy(alpha = 0.65f), thickness = 0.75.dp)
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
@Composable
internal fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalAppColors.current
    val rowShape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = colors.textMain, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(subtitle, color = colors.textDim, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0A0A0A),
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.chipBg,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
@Composable
private fun SettingSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = colors.textMain, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = if (colors.isDark) Color.White else accent,
                activeTrackColor = accent,
                inactiveTrackColor = colors.chipBg
            ),
            modifier = Modifier.width(142.dp)
        )
    }
}
@Composable
internal fun SegChip(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .bouncyPressScale(interaction, pressedScale = 0.93f)
            .clip(CircleShape)
            .background(if (active) accent else colors.chipBg)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else colors.textDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
// =========================================================
// 2. MODALS (TRACK SHEET, PLAYER TITLE MENU, CREDITS, LYRICS 3-DOT SHEET, EDIT, CONFIRM)
// =========================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionSheet(
    track: Track,
    liteMode: Boolean,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onFetchOnlineLyrics: () -> Unit,
    onAttachLrc: () -> Unit,
    onChangeCover: () -> Unit,
    onOpenEdit: () -> Unit,
    onDeleteTrack: () -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = if (liteMode) colors.liteSurface else colors.dialogBg,
        contentColor = colors.textMain
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = "${track.title} — ${track.artist}",
                color = colors.textMain,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Spacer(Modifier.height(10.dp))
            SheetOptionRow(Icons.Rounded.PlaylistPlay, "Play Next", colors.textMain, onPlayNext)
            SheetOptionRow(Icons.Rounded.QueueMusic, "Add to Queue", colors.textMain, onAddToQueue)
            SheetOptionRow(Icons.Rounded.CloudDownload, "Fetch Online Lyrics", colors.textMain, onFetchOnlineLyrics)
            SheetOptionRow(Icons.Rounded.Description, "Attach .LRC Lyrics", colors.textMain, onAttachLrc)
            SheetOptionRow(Icons.Rounded.Image, "Custom Album Cover", colors.textMain, onChangeCover)
            SheetOptionRow(Icons.Rounded.Edit, "Edit Track Info", colors.textMain, onOpenEdit)
            SheetOptionRow(Icons.Rounded.Delete, "Delete Track", Color(0xFFFF6B6B), onDeleteTrack)
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerTitleMenuSheet(
    track: Track,
    liteMode: Boolean,
    onDismiss: () -> Unit,
    onViewCredits: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: (String) -> Unit,
    onEditTrack: () -> Unit
) {
    val colors = LocalAppColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val artists = remember(track.artist) { splitArtists(track.artist) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = if (liteMode) colors.liteSurface else Color(0xF715161B),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Text(
                text = track.title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Text(
                text = "${track.artist} • ${track.album}",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Spacer(Modifier.height(10.dp))
            SheetOptionRow(Icons.Rounded.Info, "View Credits", Color.White, onViewCredits)
            SheetOptionRow(Icons.Rounded.Album, "Go to Album (${track.album})", Color.White, onGoToAlbum)
            artists.forEach { artistName ->
                val label = if (artists.size > 1) "Go to Artist ($artistName)" else "Go to Artist"
                SheetOptionRow(Icons.Rounded.Person, label, Color.White) { onGoToArtist(artistName) }
            }
            SheetOptionRow(Icons.Rounded.Edit, "Edit Track Info", Color.White, onEditTrack)
        }
    }
}
@Composable
fun CreditsDialog(
    track: Track,
    accent: Color,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xF714151D),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.85f),
        title = { Text("Track Credits", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                CreditRow("Title", track.title)
                CreditRow("Artists", splitArtists(track.artist).joinToString(" • "))
                CreditRow("Album", track.album)
                CreditRow("Genre", track.genre.ifBlank { "Unknown" })
                if (track.releaseYear > 0) CreditRow("Released", "${track.releaseYear}")
                if (track.trackNumber > 0) CreditRow("Track #", "${track.trackNumber}")
                CreditRow("Format", "${track.format} • ${formatTimeMs(track.durationMs)}")
                if (track.lyricsProvider.isNotBlank()) CreditRow("Lyrics Source", track.lyricsProvider)
                if (track.credits.isNotBlank()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                    Text(
                        text = track.credits,
                        color = accent,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}
@Composable
private fun CreditRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 12.5.sp, modifier = Modifier.width(96.dp))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LyricsOptionsSheet(
    settings: AppSettings,
    activeProviderLabel: String,
    accent: Color,
    onDismiss: () -> Unit,
    onToggleWordByWord: (Boolean) -> Unit,
    onToggleGlow: (Boolean) -> Unit,
    onToggleBlurInactive: (Boolean) -> Unit,
    onToggleEnlargeActive: (Boolean) -> Unit,
    onRefreshAuto: () -> Unit,
    onFetchFromProvider: (LyricsProviderId) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = Color(0xF715161B),
        contentColor = Color.White
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Lyrics Options", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (activeProviderLabel.isNotBlank()) {
                        Text("Current source: $activeProviderLabel", color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accent)
                        .touchContourGlow(shape = CircleShape, glowColor = accent, active = true)
                        .clickable { onRefreshAuto() }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = Color.Black, modifier = Modifier.size(16.dp))
                    Text("Refresh", color = Color.Black, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            SettingToggleRow("Word-by-Word Sync", null, settings.wordByWordLyrics, accent, onToggleWordByWord)
            SettingToggleRow("Glowing Active Line", null, settings.glowingLyrics, accent, onToggleGlow)
            SettingToggleRow("Blur Inactive Lines", null, settings.blurUnplayedLyrics, accent, onToggleBlurInactive)
            SettingToggleRow("Enlarge Active Line", null, settings.enlargeActiveLyric, accent, onToggleEnlargeActive)
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Text(
                text = "FETCH FROM SPECIFIC PROVIDER",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                LyricsProviderId.entries.filter { it != LyricsProviderId.AUTO && !it.requiresAuth }.forEach { pid ->
                    val isCurrent = activeProviderLabel.equals(pid.label, ignoreCase = true) ||
                        (pid == LyricsProviderId.BLYRICS && activeProviderLabel.equals("bLyrics", ignoreCase = true))
                    SegChip(pid.label, isCurrent, accent) { onFetchFromProvider(pid) }
                }
            }
        }
    }
}
@Composable
private fun SheetOptionRow(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    val rowInt = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPressScale(rowInt, pressedScale = 0.97f)
            .clip(shape)
            .touchContourGlow(shape = shape, glowColor = tint)
            .clickable(interactionSource = rowInt, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
@Composable
fun EditTrackModal(
    track: Track,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (title: String, artist: String, album: String) -> Unit
) {
    val colors = LocalAppColors.current
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogBg,
        titleContentColor = colors.textMain,
        title = { Text("Edit Track Info", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.textMain,
                    unfocusedTextColor = colors.textMain,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = colors.glassBorder,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = colors.textDim,
                    cursorColor = accent
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, artist, album) }) {
                Text("Save", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textDim)
            }
        }
    )
}
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val colors = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.dialogBg,
        titleContentColor = colors.textMain,
        textContentColor = colors.textDim,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textDim)
            }
        }
    )
}
