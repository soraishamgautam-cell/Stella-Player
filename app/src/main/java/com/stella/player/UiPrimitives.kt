package com.stella.player
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.hypot
import kotlin.math.sin
// =========================================================
// THEME PALETTE (DARK / LIGHT / AUTO)
// =========================================================
private val ColorOsEaseOut = CubicBezierEasing(0.20f, 1.0f, 0.34f, 1.0f)
data class AppColors(
    val isDark: Boolean,
    val rootBg: Color,
    val textMain: Color,
    val textDim: Color,
    val cardBg: Color,
    val glassTint: Color,
    val glassHighlightTop: Color,
    val glassHighlightBot: Color,
    val glassBorder: Color,
    val liteSurface: Color,
    val navTint: Color,
    val navLiteBg: Color,
    val popoverTint: Color,
    val popoverLiteBg: Color,
    val chipBg: Color,
    val chipBorder: Color,
    val dialogBg: Color
)
fun buildAppColors(isDark: Boolean): AppColors {
    return if (isDark) {
        // ColorOS 17 Dark: Pure #000000 canvas + borderless #17171B grouped cards + lighter frosted pills
        AppColors(
            isDark = true,
            rootBg = Color(0xFF000000),
            textMain = Color.White,
            textDim = Color.White.copy(alpha = 0.62f),
            cardBg = Color(0xFF17171B),
            glassTint = Color(0x461B1D28),
            glassHighlightTop = Color.White.copy(alpha = 0.13f),
            glassHighlightBot = Color.White.copy(alpha = 0.03f),
            glassBorder = Color.White.copy(alpha = 0.08f),
            liteSurface = Color(0xFF17171B),
            navTint = Color(0x62181A24),
            navLiteBg = Color(0xF517171B),
            popoverTint = Color(0xF5181A22),
            popoverLiteBg = Color(0xFA17171B),
            chipBg = Color.White.copy(alpha = 0.085f),
            chipBorder = Color.Transparent,
            dialogBg = Color(0xF716171E)
        )
    } else {
        // ColorOS 17 Light: Crisp #F4F5F8 canvas + pure white grouped cards + bright lifting pills
        AppColors(
            isDark = false,
            rootBg = Color(0xFFF4F5F8),
            textMain = Color(0xFF111218),
            textDim = Color(0xFF111218).copy(alpha = 0.56f),
            cardBg = Color(0xFFFFFFFF),
            glassTint = Color(0xC8FFFFFF),
            glassHighlightTop = Color.White.copy(alpha = 0.85f),
            glassHighlightBot = Color.White.copy(alpha = 0.42f),
            glassBorder = Color.Black.copy(alpha = 0.055f),
            liteSurface = Color(0xFFFFFFFF),
            navTint = Color(0xD6FFFFFF),
            navLiteBg = Color(0xFAFFFFFF),
            popoverTint = Color(0xF8FFFFFF),
            popoverLiteBg = Color(0xFAFFFFFF),
            chipBg = Color.Black.copy(alpha = 0.055f),
            chipBorder = Color.Transparent,
            dialogBg = Color(0xFAFFFFFF)
        )
    }
}
val LocalAppColors = compositionLocalOf { buildAppColors(isDark = true) }
class BackdropBlurState(
    val contentLayer: GraphicsLayer,
    val blurredLayer: GraphicsLayer,
    val blurRenderEffect: RenderEffect?
) {
    var sourceCoordinates: LayoutCoordinates? = null
    var isRecording: Boolean = false
    var isReady by mutableStateOf(false)
}

@Composable
fun rememberBackdropBlurState(
    blurRadius: Dp = 24.dp,
    saturationBoost: Float = 1.0f,
    brightnessGain: Float = 1.0f
): BackdropBlurState {
    val contentLayer = rememberGraphicsLayer()
    val blurredLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val effect = remember(blurRadius, saturationBoost, brightnessGain, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) {
            val px = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
            val blur = AndroidRenderEffect.createBlurEffect(px, px, AndroidShader.TileMode.CLAMP)
            val chained = if (saturationBoost != 1.0f || brightnessGain != 1.0f) {
                val cm = ColorMatrix().apply { setSaturation(saturationBoost) }
                if (brightnessGain != 1.0f) {
                    val g = brightnessGain
                    val lift = ((g - 1f) * 32f).coerceIn(0f, 16f)
                    val tone = ColorMatrix(
                        floatArrayOf(
                            g, 0f, 0f, 0f, lift,
                            0f, g, 0f, 0f, lift,
                            0f, 0f, g, 0f, lift,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    cm.postConcat(tone)
                }
                AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm), blur)
            } else blur
            chained.asComposeRenderEffect()
        } else null
    }
    return remember(contentLayer, blurredLayer, effect) {
        BackdropBlurState(contentLayer, blurredLayer, effect)
    }
}

fun Modifier.backdropBlurSource(
    state: BackdropBlurState,
    enabled: Boolean = true
): Modifier = this
    .onGloballyPositioned { coords ->
        state.sourceCoordinates = coords
    }
    .drawWithContent {
        if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S || size.width < 1f || size.height < 1f) {
            drawContent()
            return@drawWithContent
        }
        state.isRecording = true
        try {
            state.contentLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(state.contentLayer)
            state.blurredLayer.renderEffect = state.blurRenderEffect
            state.blurredLayer.record {
                drawLayer(state.contentLayer)
            }
            if (!state.isReady) state.isReady = true
        } finally {
            state.isRecording = false
        }
    }

@Composable
fun Modifier.backdropBlurTarget(
    state: BackdropBlurState?,
    shape: Shape,
    tint: Color = Color.Transparent,
    enabled: Boolean = true
): Modifier {
    val targetCoordsRef = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val lastRelRef = remember { arrayOf(Offset.Zero) }
    return this
        .clip(shape)
        .onGloballyPositioned { coords ->
            targetCoordsRef[0] = coords
        }
        .drawWithContent {
            val canBlur = enabled &&
                state != null &&
                state.isReady &&
                !state.isRecording &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            if (canBlur) {
                val sCoords = state!!.sourceCoordinates
                val tCoords = targetCoordsRef[0]
                val rel = if (sCoords != null && sCoords.isAttached && tCoords != null && tCoords.isAttached) {
                    val p = runCatching { sCoords.localPositionOf(tCoords, Offset.Zero) }
                        .getOrElse { lastRelRef[0] }
                    lastRelRef[0] = p
                    p
                } else {
                    lastRelRef[0]
                }
                translate(left = -rel.x, top = -rel.y) {
                    drawLayer(state.blurredLayer)
                }
            }
            if (tint.alpha > 0.001f) {
                drawRect(color = tint)
            }
            drawContent()
        }
}

val LocalAppBlurState = compositionLocalOf<BackdropBlurState?> { null }
val LocalIsPlayerOverlay = compositionLocalOf { false }
/**
 * Lightweight thread-safe sampler of the live fluid background pixels.
 * Lets every pill's contour rim dynamically tint from the EXACT color blob passing underneath it!
 */
open class LiveBackdropSampler {
    @Volatile private var gridPixels: IntArray? = null
    @Volatile private var gridW: Int = 1
    @Volatile private var gridH: Int = 1
    @Volatile var screenW: Float = 1080f
    @Volatile var screenH: Float = 2400f
    @Volatile private var lastTickMs: Long = 0L
    var revision by mutableIntStateOf(0)
        private set
    fun updateFromPixels(pixels: IntArray, w: Int, h: Int) {
        if (pixels.isEmpty() || w <= 0 || h <= 0) return
        val copy = pixels.copyOf()
        gridPixels = copy
        gridW = w
        gridH = h
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickMs >= 95L) {
            lastTickMs = now
            revision++
        }
    }
    fun updateFromPalette(colors: List<Color>, phase: Float) {
        val c = if (colors.size >= 4) colors else DEFAULT_FLUID_COLORS
        val w = 6
        val h = 8
        val px = IntArray(w * h)
        for (y in 0 until h) {
            val ny = y.toFloat() / (h - 1).toFloat()
            for (x in 0 until w) {
                val nx = x.toFloat() / (w - 1).toFloat()
                val sx = (nx + 0.16f * cos(phase * 0.7f + ny * 2f)).coerceIn(0f, 1f)
                val sy = (ny + 0.16f * sin(phase * 0.8f + nx * 2f)).coerceIn(0f, 1f)
                val top = lerpColorRgb(c[0], c[1], sx)
                val bot = lerpColorRgb(c[2], c[3], sx)
                val col = lerpColorRgb(top, bot, sy)
                val r = (col.red * 255f).roundToInt().coerceIn(0, 255)
                val g = (col.green * 255f).roundToInt().coerceIn(0, 255)
                val b = (col.blue * 255f).roundToInt().coerceIn(0, 255)
                px[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        updateFromPixels(px, w, h)
    }
    fun clear() {
        gridPixels = null
    }
    fun sampleNormalized(nx: Float, ny: Float, fallback: Color): Color {
        val px = gridPixels ?: return fallback
        val w = gridW
        val h = gridH
        if (px.size < w * h) return fallback
        val ix = (nx.coerceIn(0f, 1f) * (w - 1)).roundToInt().coerceIn(0, w - 1)
        val iy = (ny.coerceIn(0f, 1f) * (h - 1)).roundToInt().coerceIn(0, h - 1)
        val argb = px[iy * w + ix]
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        // Gently lift luminosity so the rim light stays crisp and vibrant without neon clipping
        val lift = 1.28f
        val lr = (r * lift + 0.16f).coerceIn(0f, 1f)
        val lg = (g * lift + 0.16f).coerceIn(0f, 1f)
        val lb = (b * lift + 0.16f).coerceIn(0f, 1f)
        return Color(lr, lg, lb, 1f)
    }
    fun sampleHorizontalRim(bounds: Rect, fallback: Color): List<Color> {
        val sw = screenW.coerceAtLeast(1f)
        val sh = screenH.coerceAtLeast(1f)
        if (bounds.width <= 1f || bounds.height <= 1f) {
            return listOf(fallback, fallback, fallback)
        }
        val ny = (bounds.center.y / sh).coerceIn(0f, 1f)
        val nxL = ((bounds.left + bounds.width * 0.12f) / sw).coerceIn(0f, 1f)
        val nxC = (bounds.center.x / sw).coerceIn(0f, 1f)
        val nxR = ((bounds.right - bounds.width * 0.12f) / sw).coerceIn(0f, 1f)
        return listOf(
            sampleNormalized(nxL, ny, fallback),
            sampleNormalized(nxC, ny, fallback),
            sampleNormalized(nxR, ny, fallback)
        )
    }
}
private fun lerpColorRgb(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = 1f
    )
}
object OverlayBackdropSampler : LiveBackdropSampler()
val LocalBackdropSampler = compositionLocalOf<LiveBackdropSampler> { OverlayBackdropSampler }
// =========================================================
// 0. ASYNC THUMBNAIL LOADER (ZERO MAIN-THREAD DECODING)
// =========================================================
@Composable
fun rememberTrackThumb(path: String?, revision: Int): ImageBitmap? {
    var bitmap by remember(path, revision) { mutableStateOf(ArtworkCache.getCachedThumb(path)) }
    LaunchedEffect(path, revision) {
        if (path != null && bitmap == null) {
            bitmap = withContext(Dispatchers.IO) { ArtworkCache.loadThumbBlocking(path) }
        }
    }
    return bitmap
}
// =========================================================
// 1. BACKGROUNDS (REAL MOVING MORPHING LIQUID SHAPES FOR LIVE FLUID)
// =========================================================
@Composable
fun HomeBackgroundLayer(state: PlayerUiState, isVisible: Boolean) {
    UnifiedBackgroundLayer(
        mode = state.settings.homeBg,
        state = state,
        isVisible = isVisible,
        isPlayerOverlay = false
    )
}
@Composable
fun OverlayBackgroundLayer(state: PlayerUiState) {
    UnifiedBackgroundLayer(
        mode = state.settings.playerBg,
        state = state,
        isVisible = true,
        isPlayerOverlay = true
    )
}
@Composable
private fun UnifiedBackgroundLayer(
    mode: HomeBgMode,
    state: PlayerUiState,
    isVisible: Boolean,
    isPlayerOverlay: Boolean
) {
    val lite = state.settings.liteMode
    val accent = if (isPlayerOverlay) state.effectivePlayerAccent else state.effectiveAppAccent
    val colors = LocalAppColors.current
    val fluidBlur = state.settings.fluidBlur.coerceIn(0f, 1f)
    val sampler = if (isPlayerOverlay) LocalBackdropSampler.current else null
    val smoothArtBg by animateColorAsState(
        targetValue = state.palette.artBgColor,
        animationSpec = tween(durationMillis = 620, easing = ColorOsEaseOut),
        label = "bgArtColor"
    )
    val smoothAccent by animateColorAsState(
        targetValue = accent,
        animationSpec = tween(durationMillis = 540, easing = ColorOsEaseOut),
        label = "bgAccentColor"
    )
    // New-track Color Splash on Player Overlay: smooth radial bloom of the new track's palette!
    val splashProgress = remember { Animatable(1f) }
    var lastTrackId by remember { mutableStateOf(state.currentTrackId) }
    var splashColor by remember { mutableStateOf(state.palette.accentColor) }
    var splashColorSecondary by remember { mutableStateOf(state.palette.artBgColor) }
    LaunchedEffect(state.currentTrackId, isPlayerOverlay, lite) {
        if (isPlayerOverlay && !lite && state.currentTrackId != null && state.currentTrackId != lastTrackId) {
            lastTrackId = state.currentTrackId
            splashColor = state.palette.fluidColors.firstOrNull() ?: state.palette.accentColor
            splashColorSecondary = state.palette.artBgColor
            splashProgress.snapTo(0f)
            splashProgress.animateTo(1f, tween(durationMillis = 720, easing = ColorOsEaseOut))
        } else {
            lastTrackId = state.currentTrackId
        }
    }
    // In Lite Mode, Fluid/Blur on the Player falls back to clean animated album-art gradient
    if (lite && isPlayerOverlay && (mode == HomeBgMode.FLUID || mode == HomeBgMode.BLUR)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            smoothArtBg.copy(alpha = 0.94f),
                            smoothArtBg.copy(alpha = 0.56f),
                            Color(0xFF000000)
                        )
                    )
                )
        )
        return
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sampler != null && sz.width > 0 && sz.height > 0) {
                    sampler.screenW = sz.width.toFloat()
                    sampler.screenH = sz.height.toFloat()
                }
            }
    ) {
        when (mode) {
            HomeBgMode.OLED -> Box(
                Modifier.fillMaxSize().background(if (!isPlayerOverlay && !colors.isDark) Color(0xFFF4F5F8) else Color(0xFF000000))
            )
            HomeBgMode.GRADIENT -> Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        colors = if (!isPlayerOverlay && !colors.isDark) {
                            listOf(Color(0xFFEDF0F6), Color(0xFFF4F5F8), Color(0xFFFFFFFF))
                        } else {
                            listOf(Color(0xFF0D0E14), Color(0xFF050508), Color(0xFF000000))
                        }
                    )
                )
            )
            else -> Box(Modifier.fillMaxSize().background(if (!isPlayerOverlay) colors.rootBg else Color(0xFF050508)))
        }
        if (mode == HomeBgMode.AMBIENT) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            smoothAccent.copy(alpha = if (isPlayerOverlay) 0.36f else if (colors.isDark) 0.16f else 0.14f),
                            smoothAccent.copy(alpha = if (isPlayerOverlay) 0.08f else 0.03f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, if (isPlayerOverlay) size.height * 0.24f else size.height * 0.02f),
                        radius = size.maxDimension * 0.72f
                    )
                )
            }
        }
        if (mode == HomeBgMode.BLUR && !lite && state.currentBlurredArtwork != null) {
            Image(
                bitmap = state.currentBlurredArtwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.18f)
                    .alpha(if (isPlayerOverlay) 0.80f else 0.42f)
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        if (!isPlayerOverlay && !colors.isDark) Color.White.copy(alpha = 0.62f)
                        else Color.Black.copy(alpha = if (isPlayerOverlay) 0.34f else 0.54f)
                    )
            )
        }
        // MORPHE-STYLE LIVE FLUID: 3-layer rotating album-art tiny-buffer blur + live pixel sampling for pill rims!
        if (mode == HomeBgMode.FLUID && !lite && isVisible) {
            FluidShaderCanvas(
                artwork = state.currentArtwork,
                colors = state.palette.fluidColors,
                baseColor = smoothArtBg,
                isPlaying = state.isPlaying,
                active = true,
                blurFactor = fluidBlur,
                // ColorOS 17 Dark Contrast: slightly darken the blurred fluid so frosted pills read brighter & cleaner!
                dimAlpha = if (isPlayerOverlay) 0.30f else if (!colors.isDark) 0.0f else 0.38f,
                sampler = sampler
            )
            if (!isPlayerOverlay && !colors.isDark) {
                Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.60f)))
            }
        }
        // Expanding radial Color Splash bloom on new song transition!
        val sp = splashProgress.value
        if (isPlayerOverlay && !lite && sp < 0.995f) {
            val splashAlpha = (1f - sp).coerceIn(0f, 1f) * 0.52f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (size.maxDimension * (0.14f + 1.25f * sp)).coerceAtLeast(16f)
                val ctr = Offset(size.width * 0.5f, size.height * 0.34f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            splashColor.copy(alpha = splashAlpha),
                            splashColorSecondary.copy(alpha = splashAlpha * 0.65f),
                            Color.Transparent
                        ),
                        center = ctr,
                        radius = r
                    ),
                    radius = r,
                    center = ctr
                )
            }
        }
    }
}
private fun buildMorphingBlobPath(
    cx: Float,
    cy: Float,
    baseRadiusX: Float,
    baseRadiusY: Float,
    phase: Float,
    seed: Float,
    points: Int = 18
): Path {
    val pts = Array(points) { i ->
        val angle = (i.toFloat() / points.toFloat()) * (2f * PI.toFloat())
        val wobble = 1f +
            0.22f * sin(angle * 2f + phase * 1.4f + seed) +
            0.14f * cos(angle * 3f - phase * 1.9f + seed * 1.7f) +
            0.08f * sin(angle * 4f + phase * 0.9f)
        val rotAngle = angle + phase * 0.35f * (if (seed > 2f) -1f else 1f)
        Offset(
            x = cx + cos(rotAngle) * baseRadiusX * wobble,
            y = cy + sin(rotAngle) * baseRadiusY * wobble
        )
    }
    val path = Path()
    val last = pts[points - 1]
    val first = pts[0]
    path.moveTo((last.x + first.x) * 0.5f, (last.y + first.y) * 0.5f)
    for (i in 0 until points) {
        val curr = pts[i]
        val next = pts[(i + 1) % points]
        val midX = (curr.x + next.x) * 0.5f
        val midY = (curr.y + next.y) * 0.5f
        path.quadraticBezierTo(curr.x, curr.y, midX, midY)
    }
    path.close()
    return path
}
private fun fastBufferBoxBlur(
    src: IntArray,
    tmp: IntArray,
    dst: IntArray,
    w: Int,
    h: Int,
    radiusX: Int,
    radiusY: Int
) {
    if (radiusX <= 0 && radiusY <= 0) {
        System.arraycopy(src, 0, dst, 0, src.size)
        return
    }
    val rx = radiusX.coerceIn(0, (w - 1).coerceAtLeast(0))
    val ry = radiusY.coerceIn(0, (h - 1).coerceAtLeast(0))
    // Copy src into dst as working buffer, run 2 passes for smooth Gaussian-like falloff
    System.arraycopy(src, 0, dst, 0, src.size)
    repeat(2) {
        // Horizontal pass: dst -> tmp
        if (rx > 0) {
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var cnt = 0
                    val x0 = (x - rx).coerceAtLeast(0)
                    val x1 = (x + rx).coerceAtMost(w - 1)
                    for (kx in x0..x1) {
                        val c = dst[row + kx]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                        cnt++
                    }
                    tmp[row + x] = (0xFF shl 24) or ((r / cnt) shl 16) or ((g / cnt) shl 8) or (b / cnt)
                }
            }
        } else {
            System.arraycopy(dst, 0, tmp, 0, dst.size)
        }
        // Vertical pass: tmp -> dst
        if (ry > 0) {
            for (x in 0 until w) {
                for (y in 0 until h) {
                    var r = 0
                    var g = 0
                    var b = 0
                    var cnt = 0
                    val y0 = (y - ry).coerceAtLeast(0)
                    val y1 = (y + ry).coerceAtMost(h - 1)
                    for (ky in y0..y1) {
                        val c = tmp[ky * w + x]
                        r += (c shr 16) and 0xFF
                        g += (c shr 8) and 0xFF
                        b += c and 0xFF
                        cnt++
                    }
                    dst[y * w + x] = (0xFF shl 24) or ((r / cnt) shl 16) or ((g / cnt) shl 8) or (b / cnt)
                }
            }
        } else {
            System.arraycopy(tmp, 0, dst, 0, tmp.size)
        }
    }
}
private class MorpheFluidBuffer {
    val w = 28
    val h = 42
    val bufferBmp: Bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val bufferCanvas = AndroidCanvas(bufferBmp)
    val blurBmps = arrayOf(
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888),
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    )
    var swapIdx = 0
    val srcPx = IntArray(w * h)
    val tmpPx = IntArray(w * h)
    val dstPx = IntArray(w * h)
    val matrix = AndroidMatrix()
    val paint = AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG or AndroidPaint.DITHER_FLAG).apply {
        val sat = ColorMatrix().apply { setSaturation(2.15f) }
        val contrast = 0.96f
        val brightness = 0.86f
        val s = brightness * contrast
        val t = 0.5f * (1f - contrast) * 255f
        val tone = ColorMatrix(
            floatArrayOf(
                s, 0f, 0f, 0f, t,
                0f, s, 0f, 0f, t,
                0f, 0f, s, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(tone)
        colorFilter = ColorMatrixColorFilter(sat)
    }
    private val rotSpeeds = floatArrayOf(-0.14f, 0.12f, 0.24f)
    private val initRot = floatArrayOf(0.3f, -2.1f, 2.4f)
    private val layerScales = floatArrayOf(1.48f, 1.32f, 1.32f)
    private val basePosX = floatArrayOf(0.0f, 0.68f, -0.68f)
    private val basePosY = floatArrayOf(0.0f, -0.68f, 0.68f)
    private val orbitSpeeds = floatArrayOf(0.26f, 0.18f, 0.22f)
    private val orbitDir = floatArrayOf(-1f, 1f, 1f)
    fun renderFrame(art: Bitmap, timeSec: Float, screenAspect: Float, blurFactor: Float): ImageBitmap {
        val aspectScaleX = if (screenAspect >= 1f) 1f else 1f / screenAspect
        val aspectScaleY = screenAspect.coerceAtLeast(1f)
        val aw = art.width.toFloat().coerceAtLeast(1f)
        val ah = art.height.toFloat().coerceAtLeast(1f)
        bufferCanvas.drawColor(0xFF14141C.toInt())
        for (i in 0 until 3) {
            val orbitAngle = timeSec * orbitSpeeds[i] * orbitDir[i] + i * 2.094f
            val posX = basePosX[i] * 0.72f + 0.26f * cos(orbitAngle)
            val posY = basePosY[i] * 0.72f + 0.26f * sin(orbitAngle)
            val reachX = 1.0f + abs(basePosX[i])
            val reachY = 1.0f + abs(basePosY[i])
            val layerSize = hypot(reachX * aspectScaleX, reachY * aspectScaleY) * layerScales[i]
            val deg = -Math.toDegrees((initRot[i] + rotSpeeds[i] * timeSec).toDouble()).toFloat()
            matrix.reset()
            matrix.postTranslate(-aw * 0.5f, -ah * 0.5f)
            matrix.postScale(1f / aw, 1f / ah)
            matrix.postRotate(deg)
            matrix.postScale(
                (layerSize / aspectScaleX) * w * 0.52f,
                (layerSize / aspectScaleY) * h * 0.52f
            )
            matrix.postTranslate((0.5f + 0.5f * posX) * w, (0.5f - 0.5f * posY) * h)
            paint.alpha = if (i == 0) 255 else 210
            bufferCanvas.drawBitmap(art, matrix, paint)
        }
        val rx = (blurFactor * 4.2f).roundToInt().coerceIn(0, 4)
        val ry = (blurFactor * 6.5f).roundToInt().coerceIn(0, 7)
        bufferBmp.getPixels(srcPx, 0, w, 0, 0, w, h)
        fastBufferBoxBlur(srcPx, tmpPx, dstPx, w, h, rx, ry)
        val targetBmp = blurBmps[swapIdx]
        swapIdx = 1 - swapIdx
        targetBmp.setPixels(dstPx, 0, w, 0, 0, w, h)
        return targetBmp.asImageBitmap()
    }
}
@Composable
fun FluidShaderCanvas(
    artwork: ImageBitmap?,
    colors: List<Color>,
    baseColor: Color = Color(0xFF1E202C),
    isPlaying: Boolean = true,
    active: Boolean,
    blurFactor: Float = 1.0f,
    dimAlpha: Float = 0.28f,
    sampler: LiveBackdropSampler? = null
) {
    // Downscale album art once to 48x48 so 3-layer rotating buffer is ultra-fast
    val smallArt = remember(artwork) {
        try {
            artwork?.asAndroidBitmap()?.let { src ->
                Bitmap.createScaledBitmap(src, 48, 48, true)
            }
        } catch (_: Exception) {
            null
        }
    }
    if (smallArt != null) {
        val buffer = remember { MorpheFluidBuffer() }
        var timeSec by remember { mutableFloatStateOf(0f) }
        var aspect by remember { mutableFloatStateOf(0.56f) }
        var renderedFrame by remember(smallArt) { mutableStateOf<ImageBitmap?>(null) }
        val latestAspect by rememberUpdatedState(aspect)
        val latestBlur by rememberUpdatedState(blurFactor)
        // Render 3-layer rotating album-art blur OFF the UI thread (zero main-thread draw jank!)
        LaunchedEffect(smallArt, active, isPlaying, sampler) {
            while (isActive && active) {
                val frame = withContext(Dispatchers.Default) {
                    val bmp = buffer.renderFrame(smallArt, timeSec, latestAspect, latestBlur)
                    sampler?.updateFromPixels(buffer.dstPx, buffer.w, buffer.h)
                    bmp
                }
                renderedFrame = frame
                delay(50L)
                timeSec += if (isPlaying) 0.055f else 0.015f
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { sz ->
                    if (sz.height > 0) aspect = (sz.width.toFloat() / sz.height.toFloat()).coerceIn(0.35f, 2.8f)
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val img = renderedFrame ?: return@Canvas
                drawImage(
                    image = img,
                    dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                    filterQuality = FilterQuality.Medium
                )
            }
            if (dimAlpha > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = dimAlpha * 1.15f),
                                    Color.Black.copy(alpha = dimAlpha * 0.72f),
                                    Color.Black.copy(alpha = dimAlpha * 1.25f)
                                )
                            )
                        )
                )
            }
        }
        return
    }
    // Fallback when track has no embedded cover art: full-bleed album-palette morphing mesh
    val c = if (colors.size >= 4) colors else DEFAULT_FLUID_COLORS
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active, c, sampler) {
        while (isActive && active) {
            sampler?.updateFromPalette(c, phase)
            delay(33L)
            phase = (phase + 0.022f) % (20f * PI).toFloat()
        }
    }
    val blurDp = (blurFactor * 54f).dp
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(c[0].copy(alpha = 0.92f), baseColor, c[2].copy(alpha = 0.92f))))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(1.16f)
                .let { if (blurDp > 0.dp) it.blur(blurDp) else it }
        ) {
            val w = size.width
            val h = size.height
            val baseR = size.maxDimension * (0.40f + blurFactor * 0.14f)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(c[0], c[1], c[2], c[3]),
                    start = Offset(w * (0.15f + 0.15f * cos(phase * 0.3f)), 0f),
                    end = Offset(w * (0.85f - 0.15f * sin(phase * 0.3f)), h)
                )
            )
            val centers = listOf(
                Offset(w * (0.28f + 0.24f * cos(phase * 0.7f)), h * (0.26f + 0.22f * sin(phase * 0.9f))),
                Offset(w * (0.74f + 0.22f * sin(-phase * 0.8f)), h * (0.66f + 0.22f * cos(-phase * 0.7f))),
                Offset(w * (0.36f + 0.26f * cos(phase * 0.6f + 1.8f)), h * (0.76f + 0.18f * sin(phase * 0.75f + 1.2f))),
                Offset(w * (0.70f + 0.22f * sin(phase * 0.65f + 2.5f)), h * (0.24f + 0.24f * cos(phase * 0.8f + 0.7f))),
                Offset(w * (0.50f + 0.20f * sin(phase * 0.5f + 3.4f)), h * (0.50f + 0.22f * cos(phase * 0.6f + 2.1f)))
            )
            val palette = listOf(c[0], c[1], c[2], c[3], baseColor)
            val radiiScale = listOf(1.12f to 0.94f, 0.96f to 1.14f, 1.08f to 0.90f, 0.94f to 1.08f, 0.90f to 0.90f)
            val seeds = listOf(0.4f, 1.6f, 2.7f, 3.8f, 5.1f)
            val shapeAlpha = 0.78f + (1f - blurFactor) * 0.16f
            for (i in 0 until 5) {
                val ctr = centers[i]
                val rx = baseR * radiiScale[i].first
                val ry = baseR * radiiScale[i].second
                val col = palette[i]
                val blob = buildMorphingBlobPath(ctr.x, ctr.y, rx, ry, phase, seeds[i])
                drawPath(
                    path = blob,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            col.copy(alpha = shapeAlpha.coerceAtMost(0.95f)),
                            col.copy(alpha = (shapeAlpha * 0.68f).coerceAtMost(0.76f)),
                            col.copy(alpha = if (blurFactor > 0.35f) 0.22f else 0.52f)
                        ),
                        center = ctr,
                        radius = maxOf(rx, ry) * 1.28f
                    )
                )
            }
        }
        if (dimAlpha > 0f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dimAlpha)))
        }
    }
}
// =========================================================
// 2. COLOROS 17 LIVING FLOW PRIMITIVES
//    - Zero drop shadows under pills (zero trail ghosts!)
//    - Touch-following localized light + directional contour glow
//    - Live underneath-color fluid rim tint on Player/Lyrics/Queue
//    - Unified fade with LocalGlassLeaving + full Lite Mode shutdown
// =========================================================
@Composable
fun Modifier.bouncyPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 460f),
        label = "colorOsPressScale"
    )
    return this.graphicsLayer {
        scaleX = s
        scaleY = s
    }
}
/**
 * ColorOS 17 Touch-Following Light & Contour Glow:
 * - Tracks exact finger (x, y) inside the pill/tile without consuming clicks or drags.
 * - Blooms a soft localized radial light directly under the finger, clipped cleanly inside the shape.
 * - Traces a directional contour highlight along the nearest edge (zero outer halo, zero drop shadow).
 * - Turns off completely in Lite Mode or while leaving.
 */
@Composable
fun Modifier.touchContourGlow(
    shape: Shape = CircleShape,
    glowColor: Color = Color.White,
    active: Boolean = false,
    liteMode: Boolean = false,
    strokeWidth: Dp = 0.75.dp
): Modifier {
    if (liteMode || LocalGlassLeaving.current) return this
    val colors = LocalAppColors.current
    val touchPosState = remember { mutableStateOf(Offset.Unspecified) }
    var isPressed by remember { mutableStateOf(false) }
    val pressGlowState = animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (isPressed) 85 else 240, easing = ColorOsEaseOut),
        label = "touchLightAlpha"
    )
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touchPosState.value = down.position
                isPressed = true
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed) {
                        isPressed = false
                        break
                    }
                    touchPosState.value = change.position
                }
            }
        }
        .drawWithContent {
            drawContent()
            val pressGlow = pressGlowState.value
            val touchPos = touchPosState.value
            if (pressGlow <= 0.01f || touchPos == Offset.Unspecified) return@drawWithContent
            val outline = shape.createOutline(size, layoutDirection, this)
            val radius = (size.minDimension * 0.95f).coerceIn(42.dp.toPx(), 84.dp.toPx())
            val innerAlpha = (if (colors.isDark) 0.11f else 0.07f) * pressGlow
            drawOutline(
                outline = outline,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = innerAlpha),
                        glowColor.copy(alpha = innerAlpha * 0.55f),
                        Color.Transparent
                    ),
                    center = touchPos,
                    radius = radius
                )
            )
            drawOutline(
                outline = outline,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.48f * pressGlow),
                        glowColor.copy(alpha = 0.24f * pressGlow),
                        Color.Transparent
                    ),
                    center = touchPos,
                    radius = radius * 1.15f
                ),
                style = Stroke(width = strokeWidth.toPx())
            )
        }
}
@Composable
fun Modifier.fluidRimBorder(
    shape: Shape = CircleShape,
    accentOverride: Color? = null,
    sampleLiveFluid: Boolean = LocalIsPlayerOverlay.current,
    liteMode: Boolean = false,
    isDark: Boolean = LocalAppColors.current.isDark,
    strokeWidth: Dp = 0.75.dp
): Modifier {
    if (LocalGlassLeaving.current) return this
    if (liteMode) {
        val fallbackCol = accentOverride?.copy(alpha = 0.55f)
            ?: if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.07f)
        return this.border(0.75.dp, fallbackCol, shape)
    }
    val sampler = if (sampleLiveFluid) LocalBackdropSampler.current else null
    val boundsRef = remember { arrayOf(Rect.Zero) }
    return this
        .let { m ->
            if (sampler != null) {
                m.onGloballyPositioned { coords ->
                    boundsRef[0] = coords.boundsInRoot()
                }
            } else m
        }
        .drawWithContent {
            drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            val brush = when {
                accentOverride != null -> Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.16f)
                    )
                )
                sampler != null && boundsRef[0] != Rect.Zero -> {
                    val sampled = sampler.sampleHorizontalRim(boundsRef[0], Color.White.copy(alpha = 0.34f))
                    Brush.horizontalGradient(
                        listOf(
                            sampled[0].copy(alpha = 0.50f),
                            sampled[1].copy(alpha = 0.30f),
                            sampled[2].copy(alpha = 0.50f)
                        )
                    )
                }
                isDark -> Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.14f)
                    )
                )
                else -> Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.90f),
                        Color.Black.copy(alpha = 0.04f),
                        Color.Black.copy(alpha = 0.08f)
                    )
                )
            }
            drawOutline(outline = outline, brush = brush, style = Stroke(width = strokeWidth.toPx()))
        }
}
/**
 * Luminpearl-style warm translucent underside tint inside the bottom edge of Mini Player & Player cards.
 */
@Composable
fun Modifier.luminpearlBottomTint(
    shape: Shape = CircleShape,
    tintColor: Color,
    liteMode: Boolean = false,
    intensity: Float = 0.34f
): Modifier {
    if (liteMode || LocalGlassLeaving.current) return this
    val smoothTint by animateColorAsState(
        targetValue = tintColor,
        animationSpec = tween(durationMillis = 560, easing = ColorOsEaseOut),
        label = "luminpearlTint"
    )
    return this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        drawOutline(
            outline = outline,
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.48f to Color.Transparent,
                0.84f to smoothTint.copy(alpha = intensity * 0.58f),
                1.0f to smoothTint.copy(alpha = intensity)
            )
        )
    }
}
fun Modifier.verticalEdgeFade(
    topFade: Float = 0.025f,
    bottomFade: Float = 0.11f
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val top = topFade.coerceIn(0f, 0.25f)
        val bot = (1f - bottomFade.coerceIn(0f, 0.30f)).coerceAtLeast(top + 0.05f)
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to if (top > 0f) Color.Transparent else Color.Black,
                top to Color.Black,
                bot to Color.Black,
                1.0f to if (bottomFade > 0f) Color.Transparent else Color.Black
            ),
            blendMode = BlendMode.DstIn
        )
    }
fun Modifier.horizontalEdgeFade(
    leftFade: Float = 0.05f,
    rightFade: Float = 0.06f
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val l = leftFade.coerceIn(0f, 0.25f)
        val r = (1f - rightFade.coerceIn(0f, 0.25f)).coerceAtLeast(l + 0.05f)
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to if (l > 0f) Color.Transparent else Color.Black,
                l to Color.Black,
                r to Color.Black,
                1.0f to if (rightFade > 0f) Color.Transparent else Color.Black
            ),
            blendMode = BlendMode.DstIn
        )
    }
fun Modifier.bannerEdgeFade(
    topFade: Float = 0.12f,
    bottomFade: Float = 0.36f,
    leftFade: Float = 0f,
    rightFade: Float = 0f
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        val t = topFade.coerceIn(0f, 0.35f)
        val b = (1f - bottomFade.coerceIn(0f, 0.55f)).coerceAtLeast(t + 0.05f)
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to if (t > 0f) Color.Transparent else Color.Black,
                t to Color.Black,
                b to Color.Black,
                1.0f to if (bottomFade > 0f) Color.Transparent else Color.Black
            ),
            blendMode = BlendMode.DstIn
        )
        if (leftFade > 0f || rightFade > 0f) {
            val l = leftFade.coerceIn(0f, 0.30f)
            val r = (1f - rightFade.coerceIn(0f, 0.30f)).coerceAtLeast(l + 0.05f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to if (l > 0f) Color.Transparent else Color.Black,
                    l to Color.Black,
                    r to Color.Black,
                    1.0f to if (rightFade > 0f) Color.Transparent else Color.Black
                ),
                blendMode = BlendMode.DstIn
            )
        }
    }
val LocalGlassLeaving = androidx.compose.runtime.compositionLocalOf { false }
@Composable
fun Modifier.appGlassBlur(
    shape: Shape,
    liteMode: Boolean,
    tint: Color = LocalAppColors.current.glassTint,
    blurRadius: Dp = 26.dp,
    liteBackground: Color = LocalAppColors.current.liteSurface,
    blurEnabled: Boolean = true
): Modifier {
    val blurState = LocalAppBlurState.current
    val colors = LocalAppColors.current
    val onPlayerOverlay = LocalIsPlayerOverlay.current
    if (onPlayerOverlay) {
        return this
            .clip(shape)
            .background(
                brush = if (liteMode) {
                    SolidColor(Color.White.copy(alpha = 0.10f))
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.07f)
                        )
                    )
                },
                shape = shape
            )
    }
    if (LocalGlassLeaving.current) return this.clip(shape).background(tint, shape)
    return if (!liteMode && blurEnabled && blurState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this
            .backdropBlurTarget(
                state = blurState,
                shape = shape,
                tint = tint,
                enabled = true
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (colors.isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.42f),
                        if (colors.isDark) Color.White.copy(alpha = 0.02f) else Color.White.copy(alpha = 0.18f)
                    )
                ),
                shape
            )
    } else {
        this
            .clip(shape)
            .background(
                if (liteMode) liteBackground else colors.cardBg,
                shape
            )
    }
}
@Composable
internal fun glassRimBrush(isDark: Boolean, accentOverride: Color? = null): Brush {
    if (accentOverride != null) {
        return Brush.linearGradient(
            listOf(
                accentOverride.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.36f),
                accentOverride.copy(alpha = 0.58f)
            )
        )
    }
    return if (isDark) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.92f),
                Color.Black.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.08f)
            )
        )
    }
}
@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    liteMode: Boolean = false,
    blurEnabled: Boolean = true,
    borderColor: Color = LocalAppColors.current.glassBorder,
    blurRadius: Dp = 26.dp,
    tint: Color = LocalAppColors.current.glassTint,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalAppColors.current
    val useCustomBorder = borderColor != colors.glassBorder
    Box(
        modifier = modifier
            .appGlassBlur(
                shape = shape,
                liteMode = liteMode,
                tint = tint,
                blurRadius = blurRadius,
                blurEnabled = blurEnabled
            )
            .let { mod ->
                when {
                    useCustomBorder -> mod.border(1.dp, borderColor, shape)
                    blurEnabled -> mod.fluidRimBorder(shape = shape, liteMode = liteMode, isDark = colors.isDark, strokeWidth = 0.8.dp)
                    // Borderless grouped ColorOS 17 cards when blurEnabled = false (no Vista outlines!)
                    else -> mod
                }
            },
        content = content
    )
}
@Composable
fun CircleGlassButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    liteMode: Boolean = false
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .bouncyPressScale(interaction, pressedScale = 0.88f)
            .appGlassBlur(
                shape = CircleShape,
                liteMode = liteMode,
                tint = if (colors.isDark) Color(0x46262938) else Color(0xCCFFFFFF),
                blurRadius = 26.dp,
                liteBackground = colors.liteSurface
            )
            .fluidRimBorder(shape = CircleShape, liteMode = liteMode, isDark = colors.isDark)
            .touchContourGlow(shape = CircleShape, glowColor = colors.textMain, liteMode = liteMode)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = colors.textMain, modifier = Modifier.size(iconSize))
    }
}
@Composable
fun LiquidPillButton(
    text: String,
    active: Boolean = false,
    accent: Color = Color.White,
    large: Boolean = true,
    liteMode: Boolean = false,
    blurEnabled: Boolean = true,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .bouncyPressScale(interaction, pressedScale = 0.93f)
            .appGlassBlur(
                shape = CircleShape,
                liteMode = liteMode,
                tint = Color.Transparent,
                blurRadius = 26.dp,
                liteBackground = Color.White.copy(alpha = 0.12f),
                blurEnabled = blurEnabled
            )
            .let { m -> if (active) m.background(accent.copy(alpha = 0.26f), CircleShape) else m }
            .touchContourGlow(
                shape = CircleShape,
                glowColor = accent,
                active = active,
                liteMode = liteMode,
                strokeWidth = 0.8.dp
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(
                horizontal = if (large) 26.dp else 17.dp,
                vertical = if (large) 10.dp else 7.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (large) 15.sp else 13.5.sp,
            maxLines = 1
        )
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FadingMarqueeCapsule(
    text: String,
    textColor: Color,
    fontSize: Dp = 18.dp,
    fontWeight: FontWeight = FontWeight.Bold,
    horizontalPad: Dp = 22.dp,
    verticalPad: Dp = 8.dp,
    liteMode: Boolean = false,
    blurEnabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickInteraction = remember { MutableInteractionSource() }
    val clickMod = if (onClick != null) {
        Modifier
            .bouncyPressScale(clickInteraction, pressedScale = 0.95f)
            .touchContourGlow(shape = CircleShape, glowColor = Color.White, liteMode = liteMode)
            .clickable(interactionSource = clickInteraction, indication = null, onClick = onClick)
    } else Modifier
    GlassBox(
        modifier = modifier.then(clickMod),
        shape = CircleShape,
        liteMode = liteMode,
        blurEnabled = blurEnabled,
        blurRadius = 28.dp,
        tint = Color(0x3C262938)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.14f to Color.Black,
                            0.86f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = textColor,
                fontWeight = fontWeight,
                fontSize = fontSize.value.sp,
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = horizontalPad, vertical = verticalPad)
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 1600
                    )
            )
        }
    }
}
@Composable
fun CapsuleTitle(
    text: String,
    modifier: Modifier = Modifier,
    liteMode: Boolean = false,
    blurEnabled: Boolean = true,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    FadingMarqueeCapsule(
        text = text,
        textColor = Color.White,
        fontSize = if (compact) 15.5.dp else 18.dp,
        fontWeight = FontWeight.Bold,
        horizontalPad = if (compact) 18.dp else 24.dp,
        verticalPad = if (compact) 6.dp else 9.dp,
        liteMode = liteMode,
        blurEnabled = blurEnabled,
        onClick = onClick,
        modifier = modifier
    )
}
@Composable
fun ArtworkBox(
    bitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    iconSize: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(listOf(Color(0xFF232533), Color(0xFF111218)))
            )
            .border(0.5.dp, Color.White.copy(alpha = 0.06f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
@Composable
fun BannerFadeOverlay(
    baseColor: Color = LocalAppColors.current.rootBg,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppColors.current.isDark
    val scrim = if (isDark) Color.Black else baseColor
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.22f to scrim.copy(alpha = 0.06f),
                    0.55f to scrim.copy(alpha = 0.34f),
                    0.82f to scrim.copy(alpha = 0.52f),
                    1.00f to Color.Transparent
                )
            )
    )
}
@Composable
fun AnimatedVisualizer(
    isPlaying: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "visualizer")
    val h1 by infinite.animateFloat(0.25f, 0.95f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "b1")
    val h2 by infinite.animateFloat(0.85f, 0.20f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "b2")
    val h3 by infinite.animateFloat(0.35f, 1.00f, infiniteRepeatable(tween(370), RepeatMode.Reverse), label = "b3")
    val h4 by infinite.animateFloat(0.90f, 0.30f, infiniteRepeatable(tween(470), RepeatMode.Reverse), label = "b4")
    val heights = if (isPlaying) listOf(h1, h2, h3, h4) else listOf(0.22f, 0.22f, 0.22f, 0.22f)
    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(frac)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
        }
    }
}
@Composable
fun ToastPill(
    message: String?,
    liteMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            initialOffsetY = { -it }
        ) + scaleIn(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            initialScale = 0.88f
        ) + fadeIn(tween(180)),
        exit = slideOutVertically(
            animationSpec = tween(180),
            targetOffsetY = { -it }
        ) + scaleOut(tween(180), targetScale = 0.90f) + fadeOut(tween(160)),
        modifier = modifier.zIndex(50f)
    ) {
        Box(
            modifier = Modifier
                .appGlassBlur(
                    shape = CircleShape,
                    liteMode = liteMode,
                    tint = if (colors.isDark) Color(0x78242736) else Color(0xD8FFFFFF),
                    blurRadius = 26.dp,
                    liteBackground = colors.popoverLiteBg
                )
                .fluidRimBorder(shape = CircleShape, liteMode = liteMode, isDark = colors.isDark)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.orEmpty(),
                color = colors.textMain,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
@Composable
fun BulkLoaderOverlay(
    loaderState: BulkLoaderState,
    accent: Color,
    liteMode: Boolean = false
) {
    AnimatedVisibility(
        visible = loaderState.active,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180)),
        modifier = Modifier.zIndex(100f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .appGlassBlur(
                    shape = RectangleShape,
                    liteMode = liteMode,
                    tint = Color(0xB808080C),
                    blurRadius = 22.dp,
                    liteBackground = Color(0xE808080C)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                CircularProgressIndicator(
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (loaderState.total > 0) {
                        "Adding tracks (${loaderState.current} / ${loaderState.total})"
                    } else "Preparing tracks...",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = loaderState.trackTitle,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 300.dp)
                )
            }
        }
    }
}
