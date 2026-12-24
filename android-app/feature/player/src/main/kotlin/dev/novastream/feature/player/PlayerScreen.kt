package dev.novastream.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.novastream.core.common.Formatters
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.LocalNovaExtendedColors
import dev.novastream.core.designsystem.PulsingWaveLoader
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.LiveChannel
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.WatchState
import dev.novastream.core.player.api.ExternalPlayerLauncher
import dev.novastream.core.player.media3.Media3PlayerEngine
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import kotlin.math.abs

private enum class PlayerDialog { NONE, AUDIO, SUBTITLES, ASPECT, SPEED, EXTERNAL, MULTIVIEW }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    request: PlaybackRequest,
    okHttpClient: OkHttpClient,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val liveChannels by accountRepository.observeLiveChannels("ALL", prefs.hideAdultContent).collectAsState(initial = emptyList())
    val activeProfileId = prefs.activeProfileId ?: "default_profile"

    var currentRequest by remember(request.itemKey, request.url) { mutableStateOf(request) }
    val primaryEngine = remember {
        Media3PlayerEngine(
            context = context,
            okHttpClient = okHttpClient,
            maxReconnectAttempts = prefs.player.reconnectAttempts.coerceIn(1, 5),
            hardwareDecoding = prefs.player.hardwareDecoding,
        )
    }
    var secondaryEngine by remember { mutableStateOf<Media3PlayerEngine?>(null) }
    var secondaryTitle by remember { mutableStateOf<String?>(null) }

    val snapshot by primaryEngine.state.collectAsState()
    var showOsd by remember { mutableStateOf(true) }
    var osdInteractionTick by remember { mutableIntStateOf(0) }
    var showGuideDrawer by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf(PlayerDialog.NONE) }
    var showStats by remember { mutableStateOf(prefs.player.showPlaybackStats) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    // Touch gesture feedback
    var gestureHudLabel by remember { mutableStateOf<String?>(null) }
    var gestureHudValue by remember { mutableFloatStateOf(0f) }
    var brightnessLevel by remember {
        mutableFloatStateOf(
            (activity?.window?.attributes?.screenBrightness ?: 0.5f).takeIf { it in 0.01f..1f } ?: 0.5f,
        )
    }
    var lastSavedPos by remember { mutableLongStateOf(0L) }
    val rootFocusRequester = remember { FocusRequester() }
    val playPauseFocusRequester = remember { FocusRequester() }

    val externalMissingMsg = stringResource(DsR.string.player_external_missing)
    val brightnessLabel = stringResource(DsR.string.player_brightness)
    val volumeLabel = stringResource(DsR.string.player_volume)

    fun saveWatchProgress(positionMs: Long, durationMs: Long) {
        if (currentRequest.isLive || currentRequest.url.isBlank()) return
        val completed = durationMs > 0L && positionMs >= (durationMs * 0.92f).toLong()
        scope.launch {
            profileRepository.saveWatchState(
                WatchState(
                    profileId = activeProfileId,
                    itemKey = currentRequest.itemKey,
                    itemType = currentRequest.itemType,
                    title = currentRequest.title,
                    posterUrl = currentRequest.posterUrl,
                    playbackUrl = currentRequest.url,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    updatedEpochMs = System.currentTimeMillis(),
                    isCompleted = completed,
                ),
            )
        }
    }

    fun zapChannel(offset: Int) {
        if (liveChannels.isEmpty()) return
        val currentIdx = liveChannels.indexOfFirst { it.playbackUrl == currentRequest.url }
        val nextIdx = if (currentIdx < 0) 0 else (currentIdx + offset + liveChannels.size) % liveChannels.size
        val target = liveChannels[nextIdx]
        currentRequest = PlaybackRequest(
            itemKey = "live_${target.serverId}_${target.id}",
            itemType = MediaItemType.LIVE,
            title = target.name,
            url = target.playbackUrl,
            posterUrl = target.logoUrl,
            isLive = true,
        )
        showOsd = true
        osdInteractionTick++
    }

    fun playChannelInPrimary(ch: LiveChannel) {
        currentRequest = PlaybackRequest(
            itemKey = "live_${ch.serverId}_${ch.id}",
            itemType = MediaItemType.LIVE,
            title = ch.name,
            url = ch.playbackUrl,
            posterUrl = ch.logoUrl,
            isLive = true,
        )
        showGuideDrawer = false
        showOsd = true
        osdInteractionTick++
    }

    fun openSecondaryStream(ch: LiveChannel) {
        secondaryEngine?.release()
        val eng = Media3PlayerEngine(
            context = context,
            okHttpClient = okHttpClient,
            maxReconnectAttempts = 2,
            hardwareDecoding = prefs.player.hardwareDecoding,
        )
        eng.prepare(
            PlaybackRequest(
                itemKey = "live_${ch.serverId}_${ch.id}",
                itemType = MediaItemType.LIVE,
                title = ch.name,
                url = ch.playbackUrl,
                posterUrl = ch.logoUrl,
                isLive = true,
            ),
        )
        eng.exoPlayer.volume = 0f
        secondaryEngine = eng
        secondaryTitle = ch.name
        activeDialog = PlayerDialog.NONE
    }

    fun closeSecondaryStream() {
        secondaryEngine?.release()
        secondaryEngine = null
        secondaryTitle = null
    }

    LaunchedEffect(currentRequest.url, currentRequest.itemKey) {
        val effectiveStart = if (prefs.player.resumeLastPosition && !currentRequest.isLive) currentRequest.startPositionMs else 0L
        primaryEngine.prepare(currentRequest.copy(startPositionMs = effectiveStart), currentRequest.userAgent)
        primaryEngine.setAspectRatio(prefs.player.aspectRatioMode)
        primaryEngine.setSubtitlesEnabled(prefs.player.subtitlesEnabled)
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    LaunchedEffect(showOsd, osdInteractionTick, snapshot.isPlaying, showGuideDrawer, activeDialog) {
        if (showOsd && snapshot.isPlaying && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
            delay(5_000L)
            showOsd = false
        }
    }

    LaunchedEffect(snapshot.positionMs, snapshot.durationMs) {
        if (!currentRequest.isLive && abs(snapshot.positionMs - lastSavedPos) >= 10_000L) {
            lastSavedPos = snapshot.positionMs
            saveWatchProgress(snapshot.positionMs, snapshot.durationMs)
        }
    }

    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(1_100L)
            gestureHudLabel = null
        }
    }

    DisposableEffect(Unit) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            val snap = primaryEngine.state.value
            saveWatchProgress(snap.positionMs, snap.durationMs)
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            secondaryEngine?.release()
            secondaryEngine = null
            primaryEngine.release()
        }
    }

    BackHandler {
        when {
            activeDialog != PlayerDialog.NONE -> activeDialog = PlayerDialog.NONE
            showGuideDrawer -> showGuideDrawer = false
            showOsd -> showOsd = false
            else -> onBack()
        }
    }

    val resizeMode = when (snapshot.aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    val videoAspectModifier = when (snapshot.aspectRatioMode) {
        AspectRatioMode.RATIO_16_9 -> Modifier.aspectRatio(16f / 9f)
        AspectRatioMode.RATIO_4_3 -> Modifier.aspectRatio(4f / 3f)
        else -> Modifier.fillMaxSize()
    }
    val seekDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1L else 1L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged { containerSize = it }
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaPlayPause -> {
                        primaryEngine.togglePlayPause(); showOsd = true; osdInteractionTick++; true
                    }
                    Key.MediaFastForward -> {
                        primaryEngine.seekBy(10_000L); showOsd = true; osdInteractionTick++; true
                    }
                    Key.MediaRewind -> {
                        primaryEngine.seekBy(-10_000L); showOsd = true; osdInteractionTick++; true
                    }
                    Key.ChannelUp -> {
                        if (currentRequest.isLive) { zapChannel(1); true } else false
                    }
                    Key.ChannelDown -> {
                        if (currentRequest.isLive) { zapChannel(-1); true } else false
                    }
                    Key.DirectionLeft -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        if (!currentRequest.isLive) primaryEngine.seekBy(-10_000L * seekDirectionSign)
                        showOsd = true; osdInteractionTick++; true
                    } else false
                    Key.DirectionRight -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        if (!currentRequest.isLive) primaryEngine.seekBy(10_000L * seekDirectionSign)
                        showOsd = true; osdInteractionTick++; true
                    } else false
                    Key.DirectionUp, Key.DirectionDown -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        showOsd = true; osdInteractionTick++
                        runCatching { playPauseFocusRequester.requestFocus() }
                        true
                    } else false
                    Key.DirectionCenter, Key.Enter -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        showOsd = true; osdInteractionTick++; true
                    } else false
                    else -> false
                }
            }
            .pointerInput(currentRequest.isLive, layoutDirection, containerSize) {
                detectTapGestures(
                    onTap = {
                        showOsd = !showOsd
                        if (showOsd) osdInteractionTick++
                    },
                    onDoubleTap = { offset ->
                        if (!currentRequest.isLive && containerSize.width > 0) {
                            val isRight = offset.x > containerSize.width / 2f
                            val delta = (if (isRight) 10_000L else -10_000L) * seekDirectionSign
                            primaryEngine.seekBy(delta)
                            gestureHudLabel = if (delta > 0) "+10s" else "-10s"
                            gestureHudValue = 1f
                        } else {
                            primaryEngine.togglePlayPause()
                        }
                        osdInteractionTick++
                    },
                )
            }
            .pointerInput(currentRequest.isLive, containerSize, maxVolume) {
                var accumX = 0f
                var isHorizontal: Boolean? = null
                detectDragGestures(
                    onDragStart = { accumX = 0f; isHorizontal = null },
                    onDragEnd = {
                        if (isHorizontal == true && !currentRequest.isLive && abs(accumX) > 40f) {
                            val deltaMs = (accumX * 150f).toLong() * seekDirectionSign
                            primaryEngine.seekBy(deltaMs)
                        }
                        isHorizontal = null
                    },
                    onDrag = { change, dragAmount ->
                        if (containerSize.width == 0 || containerSize.height == 0) return@detectDragGestures
                        if (isHorizontal == null) isHorizontal = abs(dragAmount.x) > abs(dragAmount.y)
                        if (isHorizontal == true && !currentRequest.isLive) {
                            change.consume()
                            accumX += dragAmount.x
                            val sec = ((accumX * 150f).toLong() * seekDirectionSign) / 1000L
                            gestureHudLabel = if (sec >= 0) "+${sec}s" else "${sec}s"
                            gestureHudValue = 0.5f
                        } else if (isHorizontal == false) {
                            change.consume()
                            val deltaNorm = -dragAmount.y / containerSize.height.toFloat()
                            val onStartSide = if (layoutDirection == LayoutDirection.Rtl) {
                                change.position.x > containerSize.width / 2f
                            } else {
                                change.position.x < containerSize.width / 2f
                            }
                            if (onStartSide && activity != null) {
                                brightnessLevel = (brightnessLevel + deltaNorm * 1.4f).coerceIn(0.05f, 1f)
                                val lp = activity.window.attributes
                                lp.screenBrightness = brightnessLevel
                                activity.window.attributes = lp
                                gestureHudLabel = "$brightnessLabel ${(brightnessLevel * 100).toInt()}%"
                                gestureHudValue = brightnessLevel
                            } else {
                                val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val nextFloat = (cur.toFloat() / maxVolume + deltaNorm * 1.6f).coerceIn(0f, 1f)
                                val nextVol = (nextFloat * maxVolume).toInt().coerceIn(0, maxVolume)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                gestureHudLabel = "$volumeLabel ${(nextFloat * 100).toInt()}%"
                                gestureHudValue = nextFloat
                            }
                        }
                    },
                )
            },
    ) {
        // Video Surface: single or side-by-side Multi-View (max 2 hardware-safe streams)
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            keepScreenOn = true
                            player = primaryEngine.exoPlayer
                        }
                    },
                    update = { view ->
                        view.player = primaryEngine.exoPlayer
                        view.resizeMode = resizeMode
                    },
                    modifier = videoAspectModifier,
                )
            }
            val sec = secondaryEngine
            if (sec != null) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Black), contentAlignment = Alignment.Center) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                player = sec.exoPlayer
                            }
                        },
                        update = { view -> view.player = sec.exoPlayer },
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(secondaryTitle.orEmpty(), color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { closeSecondaryStream() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(DsR.string.action_close), tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (snapshot.isBuffering && snapshot.errorMessage == null) {
            PulsingWaveLoader(modifier = Modifier.align(Alignment.Center))
        }

        // Gesture HUD
        AnimatedVisibility(
            visible = gestureHudLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(color = Color.Black.copy(alpha = 0.72f), shape = RoundedCornerShape(14.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val label = gestureHudLabel.orEmpty()
                    Icon(
                        imageVector = if (label.startsWith(brightnessLabel)) Icons.Rounded.BrightnessHigh else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White,
                    )
                    Text(label, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { gestureHudValue.coerceIn(0f, 1f) }, modifier = Modifier.width(120.dp))
                }
            }
        }

        // Playback Stats Overlay
        if (showStats) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 74.dp, end = 20.dp),
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val st = snapshot.stats
                    Text("${st.videoWidth}x${st.videoHeight} · ${st.videoBitrateKbps} kbps", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    if (st.codecName.isNotBlank()) Text("Codec: ${st.codecName}", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                    Text("Buffer: ${st.bufferHealthMs / 1000L}s · ${snapshot.engineType.name}", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Error + External Fallback Overlay
        if (snapshot.errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(DsR.string.player_error_fallback), style = MaterialTheme.typography.titleMedium)
                    Text(snapshot.errorMessage.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { primaryEngine.retry() }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                            Text(stringResource(DsR.string.action_retry))
                        }
                        OutlinedButton(
                            onClick = {
                                if (!ExternalPlayerLauncher.launch(context, currentRequest.url, currentRequest.title, prefs.player.externalPlayerPackage)) {
                                    statusBanner = externalMissingMsg
                                }
                            },
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) {
                            Text(stringResource(DsR.string.action_play_external))
                        }
                    }
                }
            }
        }

        if (statusBanner != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
            ) {
                Text(statusBanner.orEmpty(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }

        // Top & Bottom OSD Controls
        AnimatedVisibility(visible = showOsd, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)))
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(DsR.string.action_back), tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(currentRequest.title, color = Color.White, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (currentRequest.isLive) {
                                Surface(color = LocalNovaExtendedColors.current.liveRed, shape = RoundedCornerShape(4.dp)) {
                                    Text("LIVE", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                        }
                        if (!currentRequest.subtitle.isNullOrBlank()) {
                            Text(currentRequest.subtitle.orEmpty(), color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (currentRequest.isLive && liveChannels.isNotEmpty()) {
                        OutlinedButton(onClick = { showGuideDrawer = !showGuideDrawer; osdInteractionTick++ }, modifier = Modifier.sizeIn(minHeight = 44.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(DsR.string.player_guide_drawer))
                        }
                    }
                    IconButton(onClick = { showStats = !showStats; osdInteractionTick++ }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                        Icon(Icons.Rounded.Info, contentDescription = stringResource(DsR.string.player_stats), tint = if (showStats) MaterialTheme.colorScheme.primary else Color.White)
                    }
                }

                // Bottom Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f))))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!currentRequest.isLive && snapshot.durationMs > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(Formatters.formatDurationMs(snapshot.positionMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            Slider(
                                value = (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = { frac ->
                                    primaryEngine.seekTo((frac * snapshot.durationMs).toLong())
                                    osdInteractionTick++
                                },
                                modifier = Modifier.weight(1f),
                            )
                            Text(Formatters.formatDurationMs(snapshot.durationMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!currentRequest.isLive) {
                                IconButton(onClick = { primaryEngine.seekBy(-10_000L); osdInteractionTick++ }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                    Icon(Icons.Rounded.Replay10, contentDescription = "-10s", tint = Color.White)
                                }
                            }
                            IconButton(
                                onClick = { primaryEngine.togglePlayPause(); osdInteractionTick++ },
                                modifier = Modifier.focusRequester(playPauseFocusRequester).sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(DsR.string.action_play),
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                            if (!currentRequest.isLive) {
                                IconButton(onClick = { primaryEngine.seekBy(10_000L); osdInteractionTick++ }, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                                    Icon(Icons.Rounded.Forward10, contentDescription = "+10s", tint = Color.White)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PlayerChipAction(Icons.Rounded.Audiotrack, stringResource(DsR.string.player_audio_tracks)) { activeDialog = PlayerDialog.AUDIO }
                            PlayerChipAction(Icons.Rounded.Subtitles, stringResource(DsR.string.player_subtitles)) { activeDialog = PlayerDialog.SUBTITLES }
                            PlayerChipAction(Icons.Rounded.AspectRatio, stringResource(DsR.string.player_aspect_ratio)) { activeDialog = PlayerDialog.ASPECT }
                            if (!currentRequest.isLive) {
                                PlayerChipAction(Icons.Rounded.Speed, "${snapshot.playbackSpeed}x") { activeDialog = PlayerDialog.SPEED }
                            } else {
                                PlayerChipAction(Icons.Rounded.GridView, stringResource(DsR.string.player_multiview)) { activeDialog = PlayerDialog.MULTIVIEW }
                            }
                            PlayerChipAction(Icons.Rounded.OpenInNew, stringResource(DsR.string.action_play_external)) { activeDialog = PlayerDialog.EXTERNAL }
                        }
                    }
                }
            }
        }

        // Live Quick Guide Drawer
        AnimatedVisibility(
            visible = showGuideDrawer,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                modifier = Modifier.width(320.dp).fillMaxHeight(),
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(DsR.string.player_guide_drawer), style = MaterialTheme.typography.headlineSmall)
                        IconButton(onClick = { showGuideDrawer = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(DsR.string.action_close))
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(liveChannels, key = { "${it.serverId}_${it.id}" }) { ch ->
                            val isCurrent = ch.playbackUrl == currentRequest.url
                            FocusableCard(
                                onClick = { playChannelInPrimary(ch) },
                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else LocalNovaExtendedColors.current.cardElevated,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(ch.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    // Action Dialogs
    when (activeDialog) {
        PlayerDialog.AUDIO -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_audio_tracks)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (snapshot.audioTracks.isEmpty()) Text("Default", style = MaterialTheme.typography.bodyMedium)
                    snapshot.audioTracks.forEach { track ->
                        TextButton(
                            onClick = { primaryEngine.selectAudioTrack(track); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text((if (track.isSelected) "• " else "") + track.label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.SUBTITLES -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_subtitles)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { primaryEngine.setSubtitlesEnabled(false); activeDialog = PlayerDialog.NONE }, modifier = Modifier.fillMaxWidth()) {
                        Text((if (!snapshot.subtitlesEnabled) "• " else "") + stringResource(DsR.string.player_off))
                    }
                    snapshot.subtitleTracks.forEach { track ->
                        TextButton(
                            onClick = { primaryEngine.selectSubtitleTrack(track); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text((if (snapshot.subtitlesEnabled && track.isSelected) "• " else "") + track.label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.ASPECT -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_aspect_ratio)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioMode.entries.forEach { mode ->
                        TextButton(
                            onClick = { primaryEngine.setAspectRatio(mode); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text((if (snapshot.aspectRatioMode == mode) "• " else "") + mode.name.replace("RATIO_", "").replace("_", ":")) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.SPEED -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_speed)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        TextButton(
                            onClick = { primaryEngine.setSpeed(speed); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text((if (snapshot.playbackSpeed == speed) "• " else "") + "${speed}x") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.MULTIVIEW -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_multiview)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(DsR.string.player_multiview_limit), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (secondaryEngine != null) {
                        OutlinedButton(onClick = { closeSecondaryStream(); activeDialog = PlayerDialog.NONE }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(DsR.string.action_close) + " (${secondaryTitle.orEmpty()})")
                        }
                    }
                    LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(liveChannels.take(50), key = { "${it.serverId}_${it.id}" }) { ch ->
                            TextButton(onClick = { openSecondaryStream(ch) }, modifier = Modifier.fillMaxWidth()) {
                                Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.EXTERNAL -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.action_play_external)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExternalPlayerLauncher.supportedTargets.forEach { target ->
                        TextButton(
                            onClick = {
                                if (!ExternalPlayerLauncher.launch(context, currentRequest.url, currentRequest.title, target.packageName)) {
                                    statusBanner = externalMissingMsg
                                }
                                activeDialog = PlayerDialog.NONE
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(target.displayName) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { activeDialog = PlayerDialog.NONE }) { Text(stringResource(DsR.string.action_close)) } },
        )
        PlayerDialog.NONE -> Unit
    }
}

@Composable
private fun PlayerChipAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.sizeIn(minHeight = 44.dp).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
            Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
