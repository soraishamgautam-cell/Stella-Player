package com.stella.player

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@Composable
fun StellaIntroSplashOverlay(
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val latestOnFinished by rememberUpdatedState(onFinished)
    var videoReady by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!dismissed) {
            dismissed = true
            latestOnFinished()
        }
    }

    // Safety timeout so splash can never hang even on weird codecs
    LaunchedEffect(Unit) {
        delay(4_600L)
        finishOnce()
    }

    val rawUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.stella_intro}")
    }
    val exoPlayer = remember(rawUri) {
        ExoPlayer.Builder(context).build().apply {
            volume = 0f
            repeatMode = Player.REPEAT_MODE_OFF
            setMediaItem(MediaItem.fromUri(rawUri))
            playWhenReady = true
            prepare()
        }
    }
    val tvRef = remember { arrayOfNulls<TextureView>(1) }
    val videoDimRef = remember { intArrayOf(0, 0) }

    fun applyCenterFit(tv: TextureView?, vw: Int, vh: Int) {
        if (tv == null || vw <= 0 || vh <= 0 || tv.width <= 0 || tv.height <= 0) return
        val viewW = tv.width.toFloat()
        val viewH = tv.height.toFloat()
        val sx = vw.toFloat() / viewW
        val sy = vh.toFloat() / viewH
        val sc = minOf(1f / sx, 1f / sy)
        val m = Matrix()
        m.setScale(sx * sc, sy * sc, viewW * 0.5f, viewH * 0.5f)
        tv.setTransform(m)
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                videoDimRef[0] = videoSize.width
                videoDimRef[1] = videoSize.height
                applyCenterFit(tvRef[0], videoSize.width, videoSize.height)
            }
            override fun onRenderedFirstFrame() {
                videoReady = true
                applyCenterFit(tvRef[0], videoDimRef[0], videoDimRef[1])
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    finishOnce()
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                finishOnce()
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.clearVideoTextureView(tvRef[0]) }
            runCatching { exoPlayer.release() }
            tvRef[0] = null
        }
    }

    val videoAlpha by animateFloatAsState(
        targetValue = if (videoReady) 1f else 0f,
        animationSpec = tween(160),
        label = "introSplashVideoAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(200f)
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { finishOnce() },
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    tvRef[0] = this
                    addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                        applyCenterFit(this, videoDimRef[0], videoDimRef[1])
                    }
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                tvRef[0] = tv
                applyCenterFit(tv, videoDimRef[0], videoDimRef[1])
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = videoAlpha }
        )
    }
}

@Composable
fun FirstRunSetupOverlay(
    state: PlayerUiState,
    accent: Color,
    onImportMusic: () -> Unit,
    onSelectAppearance: (PlayerAppearance) -> Unit,
    onAudioPermGranted: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var audioGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioGranted = granted
        if (granted) onAudioPermGranted()
    }

    val cardShape = RoundedCornerShape(30.dp)
    val rimBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(150f)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A0B10),
                        Color(0xFF050508),
                        Color(0xFF000000)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
        ) {
            // Top step indicator pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                for (i in 0..2) {
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (i == step) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (i <= step) accent else Color.White.copy(alpha = 0.20f))
                    )
                }
            }

            // Center step card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(Color(0xE014151D))
                    .border(0.8.dp, rimBrush, cardShape)
                    .padding(horizontal = 22.dp, vertical = 26.dp)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(180)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(140)))
                    },
                    label = "onboardingStep"
                ) { curStep ->
                    when (curStep) {
                        0 -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.18f))
                                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                            }
                            Text(
                                text = "Welcome to Stella",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Local Hi-Fi music with ColorOS 17 living glass, word-synced lyrics, and beat-matched AutoMix.",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        1 -> Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Library & Permissions",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Grant playback permissions and import your audio or .LRC files to get started.",
                                color = Color.White.copy(alpha = 0.66f),
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                SetupActionTile(
                                    icon = Icons.Rounded.Notifications,
                                    title = "Playback Notifications",
                                    subtitle = if (notifGranted) "Granted" else "Needed for lockscreen controls & lyrics",
                                    done = notifGranted,
                                    accent = accent,
                                    onClick = {
                                        if (!notifGranted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                )
                            }
                            SetupActionTile(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Live Audio Visualizer",
                                subtitle = if (audioGranted) "Granted" else "Optional • Powers vocal-reactive seekbar",
                                done = audioGranted,
                                accent = accent,
                                onClick = {
                                    if (!audioGranted) audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            )
                            SetupActionTile(
                                icon = Icons.Rounded.FolderOpen,
                                title = if (state.playlist.isEmpty()) "Import Audio / .LRC Files" else "${state.playlist.size} Tracks Imported",
                                subtitle = "MP3, FLAC, WAV, M4A, and synced .LRC",
                                done = state.playlist.isNotEmpty(),
                                accent = accent,
                                onClick = onImportMusic
                            )
                        }

                        else -> Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Choose Player Style",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "You can switch anytime in Settings → Appearance & Player.",
                                color = Color.White.copy(alpha = 0.66f),
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp
                            )
                            SetupLayoutOption(
                                icon = Icons.Rounded.Layers,
                                title = "CO17 Lockscreen",
                                subtitle = "Edge-to-edge mirrored cover, glass title & dark clear blur card",
                                selected = state.settings.playerAppearance == PlayerAppearance.CO17_LOCKSCREEN,
                                accent = accent,
                                onClick = { onSelectAppearance(PlayerAppearance.CO17_LOCKSCREEN) }
                            )
                            SetupLayoutOption(
                                icon = Icons.Rounded.MusicNote,
                                title = "Classic Stella",
                                subtitle = "Live fluid backdrop, swipeable cover card & floating pills",
                                selected = state.settings.playerAppearance == PlayerAppearance.CLASSIC,
                                accent = accent,
                                onClick = { onSelectAppearance(PlayerAppearance.CLASSIC) }
                            )
                        }
                    }
                }
            }

            // Bottom action buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                if (step > 0) {
                    val backInt = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .height(50.dp)
                            .bouncyPressScale(backInt, pressedScale = 0.94f)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable(interactionSource = backInt, indication = null) { step -= 1 }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Back", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                val nextInt = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .bouncyPressScale(nextInt, pressedScale = 0.96f)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable(interactionSource = nextInt, indication = null) {
                            if (step < 2) step += 1 else onFinish()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Get Started"
                            1 -> if (state.playlist.isEmpty()) "Skip for Now" else "Continue"
                            else -> "Start Listening"
                        },
                        color = Color.Black,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    done: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPressScale(interaction, pressedScale = 0.97f)
            .clip(shape)
            .background(if (done) accent.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.06f))
            .border(0.75.dp, if (done) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (done) accent else Color.White, modifier = Modifier.size(22.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
        }
        if (done) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SetupLayoutOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPressScale(interaction, pressedScale = 0.97f)
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.10f), shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else Color.White, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (selected) accent else Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Color.White.copy(alpha = 0.64f), fontSize = 12.sp, lineHeight = 16.sp)
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
    }
}
