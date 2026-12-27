package dev.novastream.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import coil3.compose.AsyncImage
import dev.novastream.core.common.Formatters
import dev.novastream.core.designsystem.ChillioExternalPlaybackDialog
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioOutlinedButton
import dev.novastream.core.designsystem.ChillioPrimaryButton
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.PulsingWaveLoader
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.LiveChannel
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.SubtitleStyle
import dev.novastream.core.model.VodEpisode
import dev.novastream.core.model.WatchState
import dev.novastream.core.player.api.ExternalPlayerLauncher
import dev.novastream.core.player.api.PlaybackStats
import dev.novastream.core.player.media3.Media3PlayerEngine
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.core.common.AppResult
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.metadata.OnlineSubtitleResult
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PlayerDialog {
    NONE, AUDIO, SUBTITLES, SUBTITLE_STYLE, OPENSUBTITLES, ASPECT, SPEED, MULTIVIEW, EXTERNAL
}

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
    epgRepository: EpgRepository,
    profileRepository: ProfileRepository,
    metadataRepository: MetadataRepository? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val localView = LocalView.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    var openSubResults by remember { mutableStateOf<List<OnlineSubtitleResult>>(emptyList()) }
    var openSubStatus by remember { mutableStateOf<String?>(null) }
    var openSubSearching by remember { mutableStateOf(false) }
    val openSubNeedKeyMsg = stringResource(DsR.string.player_opensubtitles_need_key)
    val openSubEmptyMsg = stringResource(DsR.string.player_opensubtitles_empty)
    val openSubLoadedMsg = stringResource(DsR.string.player_subtitle_loaded)
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    val activeProfileId = prefs.activeProfileId ?: "default_profile"
    val favoriteKeys = remember(favorites, activeProfileId) {
        favorites.filter { it.profileId == activeProfileId }.map { it.itemKey }.toSet()
    }

    var currentRequest by remember(request.itemKey, request.url) { mutableStateOf(request) }
    var showGuideDrawer by remember { mutableStateOf(false) }
    val needLiveCatalog = currentRequest.isLive || showGuideDrawer
    val liveCategoriesFlow = remember(needLiveCatalog) {
        if (needLiveCatalog) accountRepository.observeCategories(CategoryMediaType.LIVE) else flowOf(emptyList())
    }
    val rawLiveChannelsFlow = remember(needLiveCatalog, prefs.hideAdultContent) {
        if (needLiveCatalog) accountRepository.observeLiveChannels("ALL", prefs.hideAdultContent) else flowOf(emptyList())
    }
    val liveCategories by liveCategoriesFlow.collectAsState(initial = emptyList())
    val rawLiveChannels by rawLiveChannelsFlow.collectAsState(initial = emptyList())
    val liveChannels = remember(rawLiveChannels, prefs.hiddenCategoryIds) {
        if (prefs.hiddenCategoryIds.isEmpty()) rawLiveChannels
        else rawLiveChannels.filter { ch -> "live_${ch.serverId}_${ch.categoryId}" !in prefs.hiddenCategoryIds }
    }

    val primaryEngine = remember {
        Media3PlayerEngine(
            context = context,
            okHttpClient = okHttpClient,
            maxReconnectAttempts = prefs.player.reconnectAttempts.coerceIn(0, 5),
            hardwareDecoding = prefs.player.hardwareDecoding,
        )
    }
    var secondaryEngine by remember { mutableStateOf<Media3PlayerEngine?>(null) }
    var secondaryChannel by remember { mutableStateOf<LiveChannel?>(null) }
    var multiViewQueue by remember { mutableStateOf<List<LiveChannel>>(emptyList()) }

    // Split high-frequency progress/stats out of root PlayerScreen state to avoid 2x/sec full-screen recomposition!
    val coreSnapshotFlow = remember(primaryEngine) {
        primaryEngine.state
            .map { it.copy(positionMs = 0L, durationMs = 0L, stats = PlaybackStats()) }
            .distinctUntilChanged()
    }
    val progressFlow = remember(primaryEngine) {
        primaryEngine.state
            .map { it.positionMs to it.durationMs }
            .distinctUntilChanged()
    }
    val statsFlow = remember(primaryEngine) {
        primaryEngine.state
            .map { it.stats }
            .distinctUntilChanged()
    }
    val initialCoreSnapshot = remember(primaryEngine) {
        primaryEngine.state.value.copy(positionMs = 0L, durationMs = 0L, stats = PlaybackStats())
    }
    val snapshot by coreSnapshotFlow.collectAsState(initial = initialCoreSnapshot)
    var showOsd by remember { mutableStateOf(true) }
    var osdInteractionTick by remember { mutableIntStateOf(0) }
    var guideCategoryFilter by remember { mutableStateOf("ALL") }
    var nowNextMap by remember { mutableStateOf<Map<String, Pair<EpgProgram?, EpgProgram?>>>(emptyMap()) }
    var activeDialog by remember { mutableStateOf(PlayerDialog.NONE) }
    var showStats by remember { mutableStateOf(prefs.player.showPlaybackStats) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    // Next-episode overlay state
    val seriesEpisodesFlow = remember(currentRequest.serverId, currentRequest.seriesId) {
        val sId = currentRequest.serverId
        val srId = currentRequest.seriesId
        if (sId != null && !srId.isNullOrBlank()) {
            accountRepository.observeSeriesEpisodes(sId, srId)
        } else {
            flowOf(emptyList())
        }
    }
    val seriesEpisodes by seriesEpisodesFlow.collectAsState(initial = emptyList())
    val nextEpisode: VodEpisode? = remember(seriesEpisodes, currentRequest.currentEpisodeId) {
        val curId = currentRequest.currentEpisodeId
        if (curId.isNullOrBlank() || seriesEpisodes.isEmpty()) {
            null
        } else {
            val sorted = seriesEpisodes.sortedWith(compareBy<VodEpisode>({ it.seasonNumber }, { it.episodeNumber }))
            val idx = sorted.indexOfFirst { it.id == curId }
            if (idx >= 0 && idx + 1 < sorted.size) sorted[idx + 1] else null
        }
    }
    var nextEpisodeDismissedFor by remember { mutableStateOf<String?>(null) }
    var nextEpisodeCountdown by remember { mutableIntStateOf(0) }
    val nearEndFlow = remember(primaryEngine, currentRequest.isLive, nextEpisode != null) {
        if (currentRequest.isLive || nextEpisode == null) {
            flowOf(false)
        } else {
            primaryEngine.state
                .map { s -> s.durationMs > 30_000L && s.durationMs - s.positionMs in 1L..25_000L }
                .distinctUntilChanged()
        }
    }
    val isNearEnd by nearEndFlow.collectAsState(initial = false)
    val showNextEpisodeOverlay = !currentRequest.isLive &&
        nextEpisode != null &&
        nextEpisodeDismissedFor != currentRequest.itemKey &&
        (snapshot.isEnded || isNearEnd)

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
    val guideCloseFocusRequester = remember { FocusRequester() }
    val nextPlayFocusRequester = remember { FocusRequester() }

    val brightnessLabel = stringResource(DsR.string.player_brightness)
    val volumeLabel = stringResource(DsR.string.player_volume)
    val externalMissingMsg = stringResource(DsR.string.player_external_missing)
    val seekDirectionSign = if (layoutDirection == LayoutDirection.Rtl) -1L else 1L

    // External subtitle file picker (SRT / ASS / VTT)
    val subtitleFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            primaryEngine.setExternalSubtitle(uri.toString(), null)
            primaryEngine.setSubtitlesEnabled(true)
            osdInteractionTick++
        }
    }

    fun saveWatchProgress(positionMs: Long, durationMs: Long) {
        if (currentRequest.isLive || durationMs <= 0L) return
        val completed = (positionMs.toFloat() / durationMs.toFloat()) >= 0.92f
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

    fun playNextEpisode() {
        val next = nextEpisode ?: return
        primaryEngine.state.value.durationMs.let { dur -> saveWatchProgress(dur, dur) }
        nextEpisodeDismissedFor = null
        currentRequest = PlaybackRequest(
            itemKey = "ep_${next.serverId}_${next.seriesId}_${next.id}",
            itemType = MediaItemType.EPISODE,
            title = "S${next.seasonNumber}E${next.episodeNumber} · ${next.title}",
            subtitle = currentRequest.subtitle,
            url = next.playbackUrl,
            posterUrl = next.stillUrl ?: currentRequest.posterUrl,
            startPositionMs = 0L,
            isLive = false,
            userAgent = currentRequest.userAgent,
            serverId = next.serverId,
            seriesId = next.seriesId,
            currentEpisodeId = next.id,
        )
        showOsd = true
        osdInteractionTick++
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
            serverId = target.serverId,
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
            serverId = ch.serverId,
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
        secondaryEngine = eng
        secondaryChannel = ch
        if (multiViewQueue.none { it.serverId == ch.serverId && it.id == ch.id }) {
            multiViewQueue = multiViewQueue + ch
        }
        scope.launch {
            val auth = accountRepository.buildPlaybackAuth(ch.serverId)
            eng.setFtpCredentials(auth.ftpUsername, auth.ftpPassword)
            eng.prepare(
                PlaybackRequest(
                    itemKey = "live_${ch.serverId}_${ch.id}",
                    itemType = MediaItemType.LIVE,
                    title = ch.name,
                    url = ch.playbackUrl,
                    posterUrl = ch.logoUrl,
                    isLive = true,
                    serverId = ch.serverId,
                    headers = auth.headers,
                    userAgent = auth.userAgent,
                ),
                auth.userAgent,
            )
            eng.exoPlayer.volume = 0f
        }
    }

    fun closeSecondaryStream() {
        secondaryEngine?.release()
        secondaryEngine = null
        secondaryChannel = null
    }

    fun swapPrimaryAndSecondary() {
        val secCh = secondaryChannel ?: return
        val oldPrimaryCh = liveChannels.firstOrNull { it.playbackUrl == currentRequest.url }
        currentRequest = PlaybackRequest(
            itemKey = "live_${secCh.serverId}_${secCh.id}",
            itemType = MediaItemType.LIVE,
            title = secCh.name,
            url = secCh.playbackUrl,
            posterUrl = secCh.logoUrl,
            isLive = true,
            serverId = secCh.serverId,
        )
        if (oldPrimaryCh != null) {
            openSecondaryStream(oldPrimaryCh)
        } else {
            closeSecondaryStream()
        }
    }

    // Prepare primary stream with real WebDAV / FTP auth from EncryptedCredentialStore
    LaunchedEffect(currentRequest.url, currentRequest.itemKey) {
        val effectiveStart = if (prefs.player.resumeLastPosition && !currentRequest.isLive) currentRequest.startPositionMs else 0L
        val auth = currentRequest.serverId?.let { accountRepository.buildPlaybackAuth(it) }
        val mergedHeaders = buildMap {
            putAll(auth?.headers.orEmpty())
            putAll(currentRequest.headers)
        }
        val effectiveUa = currentRequest.userAgent?.takeIf { it.isNotBlank() } ?: auth?.userAgent
        primaryEngine.setFtpCredentials(auth?.ftpUsername.orEmpty(), auth?.ftpPassword.orEmpty())
        primaryEngine.setAutoFrameRateEnabled(prefs.player.autoFrameRateOnTv)
        primaryEngine.prepare(
            currentRequest.copy(
                startPositionMs = effectiveStart,
                headers = mergedHeaders,
                userAgent = effectiveUa,
            ),
            effectiveUa,
        )
        primaryEngine.setAspectRatio(prefs.player.aspectRatioMode)
        primaryEngine.setSubtitlesEnabled(prefs.player.subtitlesEnabled)
        primaryEngine.applySubtitleStyle(prefs.player.subtitleStyle)
    }

    // Keep subtitle style & AFR synced with preferences
    LaunchedEffect(prefs.player.subtitleStyle) {
        primaryEngine.applySubtitleStyle(prefs.player.subtitleStyle)
    }
    LaunchedEffect(prefs.player.autoFrameRateOnTv) {
        primaryEngine.setAutoFrameRateEnabled(prefs.player.autoFrameRateOnTv)
    }

    // Load EPG now/next whenever Live Guide drawer opens
    LaunchedEffect(showGuideDrawer) {
        if (showGuideDrawer) {
            nowNextMap = runCatching { epgRepository.getNowAndNextMap() }.getOrDefault(emptyMap())
            runCatching { guideCloseFocusRequester.requestFocus() }
        }
    }

    // Focus management for OSD reveal and Next Episode overlay
    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }
    LaunchedEffect(showOsd, activeDialog, showGuideDrawer) {
        if (showOsd && activeDialog == PlayerDialog.NONE && !showGuideDrawer) {
            delay(60L)
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(showNextEpisodeOverlay, nextEpisode?.id, prefs.player.autoPlayNextEpisode) {
        if (showNextEpisodeOverlay) {
            runCatching { nextPlayFocusRequester.requestFocus() }
            if (prefs.player.autoPlayNextEpisode) {
                nextEpisodeCountdown = prefs.player.autoPlayCountdownSeconds.coerceIn(3, 30)
                while (nextEpisodeCountdown > 0 && showNextEpisodeOverlay) {
                    delay(1_000L)
                    nextEpisodeCountdown--
                }
                if (nextEpisodeCountdown == 0 && showNextEpisodeOverlay) {
                    playNextEpisode()
                }
            } else {
                nextEpisodeCountdown = 0
            }
        }
    }

    // Auto-hide OSD
    LaunchedEffect(showOsd, osdInteractionTick, snapshot.isPlaying, showGuideDrawer, activeDialog, showNextEpisodeOverlay) {
        if (showOsd && snapshot.isPlaying && !showGuideDrawer && activeDialog == PlayerDialog.NONE && !showNextEpisodeOverlay) {
            delay(5_000L)
            showOsd = false
        }
    }
    LaunchedEffect(currentRequest.itemKey, currentRequest.isLive) {
        if (!currentRequest.isLive) {
            progressFlow.collect { (posMs, durMs) ->
                if (abs(posMs - lastSavedPos) >= 10_000L) {
                    lastSavedPos = posMs
                    saveWatchProgress(posMs, durMs)
                }
            }
        }
    }
    LaunchedEffect(gestureHudLabel) {
        if (gestureHudLabel != null) {
            delay(1_100L)
            gestureHudLabel = null
        }
    }
    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            delay(3_000L)
            statusBanner = null
        }
    }

    var isExiting by remember { mutableStateOf(false) }

    fun exitPlayer() {
        if (isExiting) return
        isExiting = true
        val snap = primaryEngine.state.value
        saveWatchProgress(snap.positionMs, snap.durationMs)
        secondaryEngine?.clearSurface()
        primaryEngine.clearSurface()
        secondaryEngine?.release()
        secondaryEngine = null
        primaryEngine.release()
        onBack()
    }

    DisposableEffect(activity, localView) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, localView) }
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (insetsController != null) {
            insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            val snap = primaryEngine.state.value
            saveWatchProgress(snap.positionMs, snap.durationMs)
            if (insetsController != null) {
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            secondaryEngine?.release()
            secondaryEngine = null
            primaryEngine.release()
        }
    }

    BackHandler {
        when {
            activeDialog != PlayerDialog.NONE -> activeDialog = PlayerDialog.NONE
            showGuideDrawer -> showGuideDrawer = false
            else -> exitPlayer()
        }
    }

    val resizeMode = when (snapshot.aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    val videoAspectModifier = when (snapshot.aspectRatioMode) {
        AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        AspectRatioMode.RATIO_4_3 -> Modifier.fillMaxHeight().aspectRatio(4f / 3f)
        else -> Modifier.fillMaxSize()
    }

    val filteredGuideChannels = remember(liveChannels, guideCategoryFilter, favoriteKeys) {
        when (guideCategoryFilter) {
            "ALL" -> liveChannels
            "4K" -> liveChannels.filter { it.is4k }
            "FAV" -> liveChannels.filter { "live_${it.serverId}_${it.id}" in favoriteKeys }
            else -> liveChannels.filter { "${it.serverId}_${it.categoryId}" == guideCategoryFilter }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable()
            .onSizeChanged { containerSize = it }
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.MediaPlayPause, Key.Spacebar -> {
                        primaryEngine.togglePlayPause()
                        showOsd = true
                        osdInteractionTick++
                        true
                    }
                    Key.MediaPlay -> {
                        primaryEngine.play(); showOsd = true; osdInteractionTick++; true
                    }
                    Key.MediaPause -> {
                        primaryEngine.pause(); showOsd = true; osdInteractionTick++; true
                    }
                    Key.ChannelUp -> if (currentRequest.isLive) { zapChannel(1); true } else false
                    Key.ChannelDown -> if (currentRequest.isLive) { zapChannel(-1); true } else false
                    Key.DirectionRight -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        if (!currentRequest.isLive) {
                            val delta = 10_000L * seekDirectionSign
                            primaryEngine.seekBy(delta)
                            gestureHudLabel = if (delta > 0) "+10s" else "-10s"
                            gestureHudValue = 1f
                        }
                        showOsd = true; osdInteractionTick++
                        true
                    } else false
                    Key.DirectionLeft -> if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                        if (!currentRequest.isLive) {
                            val delta = -10_000L * seekDirectionSign
                            primaryEngine.seekBy(delta)
                            gestureHudLabel = if (delta > 0) "+10s" else "-10s"
                            gestureHudValue = 1f
                        }
                        showOsd = true; osdInteractionTick++
                        true
                    } else false
                    Key.DirectionUp, Key.DirectionDown, Key.DirectionCenter, Key.Enter -> {
                        if (!showOsd && !showGuideDrawer && activeDialog == PlayerDialog.NONE) {
                            showOsd = true; osdInteractionTick++
                            true
                        } else false
                    }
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
                if (!isExiting) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                useController = false
                                keepScreenOn = true
                                setKeepContentOnPlayerReset(false)
                                setShutterBackgroundColor(android.graphics.Color.BLACK)
                                player = primaryEngine.exoPlayer
                            }
                        },
                        update = { view ->
                            view.player = primaryEngine.exoPlayer
                            view.resizeMode = resizeMode
                            applySubtitleStyleToView(view.subtitleView, snapshot.subtitleStyle)
                        },
                        onRelease = { view ->
                            view.player = null
                        },
                        modifier = videoAspectModifier,
                    )
                }
            }
            val sec = secondaryEngine
            val secCh = secondaryChannel
            if (sec != null && secCh != null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight().background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!isExiting) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    useController = false
                                    setKeepContentOnPlayerReset(false)
                                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                                    player = sec.exoPlayer
                                }
                            },
                            update = { view -> view.player = sec.exoPlayer },
                            onRelease = { view -> view.player = null },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                secCh.name,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            OsdIconButton(
                                iconRes = DsR.drawable.ic_arrows_left_right_bold,
                                contentDescription = stringResource(DsR.string.player_multiview_swap),
                                onClick = { swapPrimaryAndSecondary() },
                                minSizeDp = 32,
                                iconSizeDp = 16,
                            )
                            OsdIconButton(
                                iconRes = DsR.drawable.ic_x_bold,
                                contentDescription = stringResource(DsR.string.action_close),
                                onClick = { closeSecondaryStream() },
                                minSizeDp = 32,
                                iconSizeDp = 16,
                            )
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
            Surface(color = Color.Black.copy(alpha = 0.80f), shape = RoundedCornerShape(14.dp)) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp).width(170.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(gestureHudLabel.orEmpty(), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LinearProgressIndicator(progress = { gestureHudValue }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Stats Overlay isolated in leaf composable (zero root recomposition on stats updates)
        if (showStats) {
            PlayerStatsOverlay(
                statsFlow = statsFlow,
                engineTypeName = snapshot.engineType.name,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 74.dp, end = 20.dp),
            )
        }

        // Next Episode Overlay + Auto-play Countdown
        AnimatedVisibility(
            visible = showNextEpisodeOverlay && nextEpisode != null && snapshot.errorMessage == null,
            enter = fadeIn() + slideInHorizontally { it / 2 },
            exit = fadeOut() + slideOutHorizontally { it / 2 },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 96.dp),
        ) {
            val ep = nextEpisode
            if (ep != null) {
                Surface(
                    color = Color.Black.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LocalChillioExtendedColors.current.glassBorder),
                    modifier = Modifier.width(310.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val headerText = if (prefs.player.autoPlayNextEpisode && nextEpisodeCountdown > 0) {
                            "${stringResource(DsR.string.player_next_episode)} · ${stringResource(DsR.string.player_next_in, nextEpisodeCountdown)}"
                        } else {
                            stringResource(DsR.string.player_next_episode)
                        }
                        Text(
                            text = headerText,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "S${ep.seasonNumber}E${ep.episodeNumber} · ${ep.title}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChillioPrimaryButton(
                                text = stringResource(DsR.string.action_play),
                                onClick = { playNextEpisode() },
                                iconRes = DsR.drawable.ic_play_fill,
                                modifier = Modifier.weight(1f).focusRequester(nextPlayFocusRequester),
                            )
                            ChillioOutlinedButton(
                                text = stringResource(DsR.string.action_cancel),
                                onClick = { nextEpisodeDismissedFor = currentRequest.itemKey },
                            )
                        }
                    }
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
                        ChillioPrimaryButton(
                            text = stringResource(DsR.string.action_retry),
                            onClick = { primaryEngine.retry() },
                        )
                        ChillioOutlinedButton(
                            text = stringResource(DsR.string.action_play_external),
                            onClick = {
                                if (!ExternalPlayerLauncher.launch(context, currentRequest.url, currentRequest.title, prefs.player.externalPlayerPackage)) {
                                    statusBanner = externalMissingMsg
                                }
                            },
                        )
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
                Text(
                    statusBanner.orEmpty(),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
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
                        .background(remember { Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)) })
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OsdIconButton(
                        iconRes = DsR.drawable.ic_arrow_left_bold,
                        contentDescription = stringResource(DsR.string.action_back),
                        onClick = { exitPlayer() },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                currentRequest.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (currentRequest.isLive) {
                                Surface(color = LocalChillioExtendedColors.current.liveRed, shape = RoundedCornerShape(4.dp)) {
                                    Text(
                                        stringResource(DsR.string.player_live_badge),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (!currentRequest.subtitle.isNullOrBlank()) {
                            Text(
                                currentRequest.subtitle.orEmpty(),
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (currentRequest.isLive && liveChannels.isNotEmpty()) {
                        PlayerChipAction(
                            iconRes = DsR.drawable.ic_layout_bold,
                            label = stringResource(DsR.string.player_guide_drawer),
                        ) {
                            showGuideDrawer = !showGuideDrawer
                            osdInteractionTick++
                        }
                    }
                    OsdIconButton(
                        iconRes = DsR.drawable.ic_info_bold,
                        contentDescription = stringResource(DsR.string.player_stats),
                        tint = if (showStats) MaterialTheme.colorScheme.primary else Color.White,
                        onClick = { showStats = !showStats; osdInteractionTick++ },
                    )
                }

                // Bottom Bar (horizontally scrollable chips so 20:9 / 21:9 & Arabic RTL never clip)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.92f))) })
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!currentRequest.isLive) {
                        PlayerSeekBarRow(
                            progressFlow = progressFlow,
                            primaryEngine = primaryEngine,
                            seekDirectionSign = seekDirectionSign,
                            onInteract = { osdInteractionTick++ },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!currentRequest.isLive) {
                                OsdIconButton(
                                    iconRes = DsR.drawable.ic_arrow_counter_clockwise_bold,
                                    contentDescription = "-10s",
                                    onClick = { primaryEngine.seekBy(-10_000L); osdInteractionTick++ },
                                )
                            }
                            OsdIconButton(
                                iconRes = if (snapshot.isPlaying) DsR.drawable.ic_pause_fill else DsR.drawable.ic_play_fill,
                                contentDescription = stringResource(DsR.string.action_play),
                                onClick = { primaryEngine.togglePlayPause(); osdInteractionTick++ },
                                iconSizeDp = 30,
                                modifier = Modifier.focusRequester(playPauseFocusRequester),
                            )
                            if (!currentRequest.isLive) {
                                OsdIconButton(
                                    iconRes = DsR.drawable.ic_fast_forward_circle_bold,
                                    contentDescription = "+10s",
                                    onClick = { primaryEngine.seekBy(10_000L); osdInteractionTick++ },
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PlayerChipAction(DsR.drawable.ic_waveform_bold, stringResource(DsR.string.player_audio_tracks)) {
                                activeDialog = PlayerDialog.AUDIO
                            }
                            PlayerChipAction(DsR.drawable.ic_closed_captioning_bold, stringResource(DsR.string.player_subtitles)) {
                                activeDialog = PlayerDialog.SUBTITLES
                            }
                            PlayerChipAction(DsR.drawable.ic_frame_corners_bold, stringResource(DsR.string.player_aspect_ratio)) {
                                activeDialog = PlayerDialog.ASPECT
                            }
                            if (!currentRequest.isLive) {
                                PlayerChipAction(DsR.drawable.ic_clock_bold, "${snapshot.playbackSpeed}x") {
                                    activeDialog = PlayerDialog.SPEED
                                }
                            } else {
                                PlayerChipAction(DsR.drawable.ic_grid_four_bold, stringResource(DsR.string.player_multiview)) {
                                    activeDialog = PlayerDialog.MULTIVIEW
                                }
                            }
                            PlayerChipAction(DsR.drawable.ic_arrow_line_right_bold, stringResource(DsR.string.action_play_external)) {
                                activeDialog = PlayerDialog.EXTERNAL
                            }
                        }
                    }
                }
            }
        }

        // Live Quick Guide Drawer with EPG Now/Next, Category Chips & Channel Logos
        AnimatedVisibility(
            visible = showGuideDrawer,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                modifier = Modifier.width(360.dp).fillMaxHeight(),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(DsR.string.player_guide_drawer), style = MaterialTheme.typography.headlineSmall)
                        OsdIconButton(
                            iconRes = DsR.drawable.ic_x_bold,
                            contentDescription = stringResource(DsR.string.action_close),
                            onClick = { showGuideDrawer = false },
                            minSizeDp = 40,
                            modifier = Modifier.focusRequester(guideCloseFocusRequester),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ChillioGlassPill(
                            label = stringResource(DsR.string.player_guide_all),
                            selected = guideCategoryFilter == "ALL",
                            onClick = { guideCategoryFilter = "ALL" },
                        )
                        ChillioGlassPill(
                            label = "4K",
                            selected = guideCategoryFilter == "4K",
                            onClick = { guideCategoryFilter = "4K" },
                        )
                        ChillioGlassPill(
                            label = stringResource(DsR.string.action_favorite),
                            selected = guideCategoryFilter == "FAV",
                            onClick = { guideCategoryFilter = "FAV" },
                        )
                        liveCategories.forEach { cat ->
                            val key = "${cat.serverId}_${cat.id}"
                            if ("live_${cat.serverId}_${cat.id}" !in prefs.hiddenCategoryIds) {
                                ChillioGlassPill(
                                    label = cat.name,
                                    selected = guideCategoryFilter == key,
                                    onClick = { guideCategoryFilter = key },
                                )
                            }
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filteredGuideChannels, key = { "${it.serverId}_${it.id}" }) { ch ->
                            val isCurrent = ch.playbackUrl == currentRequest.url
                            val epgPair = ch.epgChannelId?.let { nowNextMap[it] } ?: nowNextMap[ch.id]
                            FocusableCard(
                                onClick = { playChannelInPrimary(ch) },
                                containerColor = if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    LocalChillioExtendedColors.current.cardElevated
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AsyncImage(
                                        model = ch.logoUrl,
                                        placeholder = painterResource(DsR.drawable.ic_channel_placeholder),
                                        error = painterResource(DsR.drawable.ic_channel_placeholder),
                                        contentDescription = ch.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.25f)),
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                ch.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (isCurrent) {
                                                Surface(
                                                    color = LocalChillioExtendedColors.current.liveRed,
                                                    shape = RoundedCornerShape(4.dp),
                                                ) {
                                                    Text(
                                                        stringResource(DsR.string.player_live_badge),
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                        epgPair?.first?.let { nowProg ->
                                            Text(
                                                "${stringResource(DsR.string.player_guide_now)}: ${nowProg.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        epgPair?.second?.let { nextProg ->
                                            Text(
                                                "${stringResource(DsR.string.player_guide_next)}: ${nextProg.title}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LocalChillioExtendedColors.current.mutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

    // Action Dialogs
    when (activeDialog) {
        PlayerDialog.AUDIO -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_audio_tracks)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (snapshot.audioTracks.isEmpty()) {
                        Text(stringResource(DsR.string.player_no_audio_tracks), style = MaterialTheme.typography.bodyMedium)
                    }
                    snapshot.audioTracks.forEach { track ->
                        TextButton(
                            onClick = { primaryEngine.selectAudioTrack(track); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text((if (track.isSelected) "• " else "") + track.label)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(DsR.string.player_audio_delay, prefs.player.audioDelayMs),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-100, -50, 0, 50, 100).forEach { delta ->
                            ChillioGlassPill(if (delta == 0) "0ms" else if (delta > 0) "+${delta}" else "$delta") {
                                val nextDelay = if (delta == 0) 0 else (prefs.player.audioDelayMs + delta).coerceIn(-2000, 2000)
                                scope.launch {
                                    profileRepository.updatePreferences { p -> p.copy(player = p.player.copy(audioDelayMs = nextDelay)) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = PlayerDialog.NONE }) {
                    Text(stringResource(DsR.string.action_close))
                }
            },
        )
        PlayerDialog.SUBTITLES -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_subtitles)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TextButton(
                        onClick = { primaryEngine.setSubtitlesEnabled(false); activeDialog = PlayerDialog.NONE },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text((if (!snapshot.subtitlesEnabled) "• " else "") + stringResource(DsR.string.player_off))
                    }
                    if (snapshot.subtitleTracks.isEmpty()) {
                        Text(
                            stringResource(DsR.string.player_no_subtitle_tracks),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    snapshot.subtitleTracks.forEach { track ->
                        TextButton(
                            onClick = { primaryEngine.selectSubtitleTrack(track); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text((if (snapshot.subtitlesEnabled && track.isSelected) "• " else "") + track.label)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.player_subtitle_external),
                        onClick = {
                            subtitleFilePicker.launch(arrayOf("*/*"))
                            activeDialog = PlayerDialog.NONE
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.player_search_opensubtitles),
                        onClick = {
                            activeDialog = PlayerDialog.OPENSUBTITLES
                            val repo = metadataRepository
                            if (repo == null) {
                                openSubStatus = openSubNeedKeyMsg
                            } else {
                                openSubSearching = true
                                openSubStatus = null
                                scope.launch {
                                    when (val res = repo.searchOnlineSubtitles(request.title, prefs.openSubtitlesLanguage)) {
                                        is AppResult.Success -> {
                                            openSubResults = res.data
                                            if (res.data.isEmpty()) openSubStatus = openSubEmptyMsg
                                        }
                                        is AppResult.Error -> openSubStatus = res.message
                                        else -> Unit
                                    }
                                    openSubSearching = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.player_subtitle_style),
                        onClick = { activeDialog = PlayerDialog.SUBTITLE_STYLE },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = PlayerDialog.NONE }) {
                    Text(stringResource(DsR.string.action_close))
                }
            },
        )
        PlayerDialog.OPENSUBTITLES -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_search_opensubtitles)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (openSubSearching) {
                        PulsingWaveLoader()
                    }
                    openSubStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    openSubResults.take(12).forEach { item ->
                        TextButton(
                            onClick = {
                                val repo = metadataRepository ?: return@TextButton
                                scope.launch {
                                    when (val dl = repo.downloadOnlineSubtitleUrl(item.fileId)) {
                                        is AppResult.Success -> {
                                            primaryEngine.setExternalSubtitle(dl.data, "application/x-subrip")
                                            openSubStatus = openSubLoadedMsg
                                            activeDialog = PlayerDialog.NONE
                                        }
                                        is AppResult.Error -> openSubStatus = dl.message
                                        else -> Unit
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${item.language.uppercase()} • ${item.releaseName.ifBlank { item.fileName }}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = PlayerDialog.NONE }) {
                    Text(stringResource(DsR.string.action_close))
                }
            },
        )
        PlayerDialog.SUBTITLE_STYLE -> {
            SubtitleStyleDialog(
                initialStyle = snapshot.subtitleStyle,
                onSave = { updated ->
                    primaryEngine.applySubtitleStyle(updated)
                    scope.launch {
                        profileRepository.updatePreferences { p ->
                            p.copy(player = p.player.copy(subtitleStyle = updated))
                        }
                    }
                    activeDialog = PlayerDialog.NONE
                },
                onDismiss = { activeDialog = PlayerDialog.NONE },
            )
        }
        PlayerDialog.ASPECT -> AlertDialog(
            onDismissRequest = { activeDialog = PlayerDialog.NONE },
            title = { Text(stringResource(DsR.string.player_aspect_ratio)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AspectRatioMode.entries.forEach { mode ->
                        TextButton(
                            onClick = { primaryEngine.setAspectRatio(mode); activeDialog = PlayerDialog.NONE },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text((if (snapshot.aspectRatioMode == mode) "• " else "") + mode.name.replace("RATIO_", "").replace("_", ":"))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = PlayerDialog.NONE }) {
                    Text(stringResource(DsR.string.action_close))
                }
            },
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
                        ) {
                            Text((if (snapshot.playbackSpeed == speed) "• " else "") + "${speed}x")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = PlayerDialog.NONE }) {
                    Text(stringResource(DsR.string.action_close))
                }
            },
        )
        PlayerDialog.MULTIVIEW -> MultiViewQueueDialog(
            queue = multiViewQueue,
            activeSecondary = secondaryChannel,
            allChannels = liveChannels,
            onOpenSecondary = { openSecondaryStream(it) },
            onSwapWithPrimary = { swapPrimaryAndSecondary() },
            onMoveItem = { from, to ->
                if (from in multiViewQueue.indices && to in multiViewQueue.indices && from != to) {
                    val mutable = multiViewQueue.toMutableList()
                    val item = mutable.removeAt(from)
                    mutable.add(to, item)
                    multiViewQueue = mutable
                }
            },
            onRemoveItem = { ch ->
                multiViewQueue = multiViewQueue.filterNot { it.serverId == ch.serverId && it.id == ch.id }
                if (secondaryChannel?.serverId == ch.serverId && secondaryChannel?.id == ch.id) {
                    closeSecondaryStream()
                }
            },
            onRemoveAll = {
                multiViewQueue = emptyList()
                closeSecondaryStream()
            },
            onCloseSecondary = {
                closeSecondaryStream()
                activeDialog = PlayerDialog.NONE
            },
            onDismiss = { activeDialog = PlayerDialog.NONE },
        )
        PlayerDialog.EXTERNAL -> ChillioExternalPlaybackDialog(
            targets = ExternalPlayerLauncher.supportedTargets.map { it.packageName to it.displayName },
            onSelectTarget = { pkg ->
                if (!ExternalPlayerLauncher.launch(context, currentRequest.url, currentRequest.title, pkg)) {
                    statusBanner = externalMissingMsg
                }
                activeDialog = PlayerDialog.NONE
            },
            onDismiss = { activeDialog = PlayerDialog.NONE },
        )
        PlayerDialog.NONE -> Unit
    }
}

@OptIn(UnstableApi::class)
private fun applySubtitleStyleToView(subtitleView: SubtitleView?, style: SubtitleStyle) {
    val view = subtitleView ?: return
    val bgAlpha = (style.backgroundAlpha.coerceIn(0f, 1f) * 255).roundToInt()
    val bgColor = AndroidColor.argb(bgAlpha, 0, 0, 0)
    val fgColor = style.textColorArgb.toInt()
    val typeface = if (style.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    view.setStyle(
        CaptionStyleCompat(
            fgColor,
            bgColor,
            AndroidColor.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
            AndroidColor.BLACK,
            typeface,
        ),
    )
    val sizeFraction = (SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (style.fontSizeSp / 18f)).coerceIn(0.03f, 0.11f)
    view.setFractionalTextSize(sizeFraction)
    view.setBottomPaddingFraction(style.bottomPaddingFraction.coerceIn(0.02f, 0.30f))
}

@Composable
private fun SubtitleStyleDialog(
    initialStyle: SubtitleStyle,
    onSave: (SubtitleStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    var fontSize by remember { mutableFloatStateOf(initialStyle.fontSizeSp) }
    var textColor by remember { mutableStateOf(initialStyle.textColorArgb) }
    var bgAlpha by remember { mutableFloatStateOf(initialStyle.backgroundAlpha) }
    var bold by remember { mutableStateOf(initialStyle.bold) }
    var bottomPad by remember { mutableFloatStateOf(initialStyle.bottomPaddingFraction) }

    val colorPresets = listOf(
        0xFFFFFFFFL to Color.White,
        0xFFFFEB3BL to Color(0xFFFFEB3B),
        0xFF00E5FFL to Color(0xFF00E5FF),
        0xFF69F0AEL to Color(0xFF69F0AE),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(DsR.string.player_subtitle_style)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${stringResource(DsR.string.player_subtitle_size)}: ${fontSize.roundToInt()}sp")
                Slider(value = fontSize, onValueChange = { fontSize = it }, valueRange = 12f..34f)

                Text(stringResource(DsR.string.player_subtitle_color))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorPresets.forEach { (argb, composeColor) ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(composeColor)
                                .border(
                                    width = if (textColor == argb) 3.dp else 1.dp,
                                    color = if (textColor == argb) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = CircleShape,
                                )
                                .clickable { textColor = argb },
                        )
                    }
                }

                Text("${stringResource(DsR.string.player_subtitle_bg)}: ${(bgAlpha * 100).roundToInt()}%")
                Slider(value = bgAlpha, onValueChange = { bgAlpha = it }, valueRange = 0f..0.95f)

                Text("${stringResource(DsR.string.player_subtitle_position)}: ${(bottomPad * 100).roundToInt()}%")
                Slider(value = bottomPad, onValueChange = { bottomPad = it }, valueRange = 0.02f..0.28f)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bold, onCheckedChange = { bold = it })
                    Text(stringResource(DsR.string.player_subtitle_bold))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        SubtitleStyle(
                            fontSizeSp = fontSize,
                            textColorArgb = textColor,
                            backgroundAlpha = bgAlpha,
                            bold = bold,
                            bottomPaddingFraction = bottomPad,
                        ),
                    )
                },
            ) {
                Text(stringResource(DsR.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(DsR.string.action_cancel))
            }
        },
    )
}

@Composable
private fun MultiViewQueueDialog(
    queue: List<LiveChannel>,
    activeSecondary: LiveChannel?,
    allChannels: List<LiveChannel>,
    onOpenSecondary: (LiveChannel) -> Unit,
    onSwapWithPrimary: () -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (LiveChannel) -> Unit,
    onRemoveAll: () -> Unit,
    onCloseSecondary: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(DsR.string.player_multiview)) },
        text = {
            Column(
                modifier = Modifier.height(340.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(DsR.string.player_multiview_limit),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (activeSecondary != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ChillioOutlinedButton(
                            text = stringResource(DsR.string.player_multiview_swap),
                            onClick = onSwapWithPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        ChillioOutlinedButton(
                            text = stringResource(DsR.string.action_close),
                            onClick = onCloseSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    stringResource(DsR.string.player_multiview_queue),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (queue.isEmpty()) {
                    Text(
                        stringResource(DsR.string.player_multiview_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    queue.forEachIndexed { idx, ch ->
                        val isActive = activeSecondary?.serverId == ch.serverId && activeSecondary.id == ch.id
                        Surface(
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    ch.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { onOpenSecondary(ch) },
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    TextButton(onClick = { onMoveItem(idx, 0) }, enabled = idx > 0) {
                                        Text(stringResource(DsR.string.multiview_move_first), style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onMoveItem(idx, idx - 1) }, enabled = idx > 0) {
                                        Text(stringResource(DsR.string.multiview_move_up), style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onMoveItem(idx, idx + 1) }, enabled = idx < queue.lastIndex) {
                                        Text(stringResource(DsR.string.multiview_move_down), style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onMoveItem(idx, queue.lastIndex) }, enabled = idx < queue.lastIndex) {
                                        Text(stringResource(DsR.string.multiview_move_last), style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { onRemoveItem(ch) }) {
                                        Text(stringResource(DsR.string.multiview_remove_channel), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = onRemoveAll) {
                        Text(stringResource(DsR.string.multiview_remove_all))
                    }
                }
                Text(
                    stringResource(DsR.string.player_multiview_add),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                allChannels.take(40).forEach { ch ->
                    TextButton(
                        onClick = { onOpenSecondary(ch) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(DsR.string.action_close))
            }
        },
    )
}

@Composable
private fun OsdIconButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    minSizeDp: Int = 48,
    iconSizeDp: Int = 22,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.1f else 1f,
        animationSpec = tween(110),
        label = "osd_icon_scale",
    )
    Surface(
        shape = CircleShape,
        color = if (focused) Color.White.copy(alpha = 0.24f) else Color.Transparent,
        border = if (focused) BorderStroke(2.dp, LocalChillioExtendedColors.current.focusRing) else null,
        modifier = modifier
            .scale(scale)
            .sizeIn(minWidth = minSizeDp.dp, minHeight = minSizeDp.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSizeDp.dp),
            )
        }
    }
}

@Composable
private fun PlayerChipAction(iconRes: Int, label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.07f else 1f,
        animationSpec = tween(110),
        label = "player_chip_scale",
    )
    Surface(
        color = if (focused) Color.White else LocalChillioExtendedColors.current.glassSurface,
        shape = CircleShape,
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) LocalChillioExtendedColors.current.focusRing else LocalChillioExtendedColors.current.glassBorder,
        ),
        modifier = Modifier
            .scale(scale)
            .sizeIn(minHeight = 44.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = if (focused) Color.Black else Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                label,
                color = if (focused) Color.Black else Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (focused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PlayerStatsOverlay(
    statsFlow: Flow<PlaybackStats>,
    engineTypeName: String,
    modifier: Modifier = Modifier,
) {
    val st by statsFlow.collectAsState(initial = PlaybackStats())
    Surface(
        color = Color.Black.copy(alpha = 0.78f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, LocalChillioExtendedColors.current.glassBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${st.videoWidth}x${st.videoHeight} · ${st.videoBitrateKbps} kbps",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            if (st.codecName.isNotBlank()) {
                Text("Video: ${st.codecName}", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium)
            }
            if (st.audioCodecName.isNotBlank()) {
                Text(
                    "${stringResource(DsR.string.player_audio_codec)}: ${st.audioCodecName}",
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            if (st.videoFps > 0f) {
                val fpsText = String.format(Locale.US, "%.2f", st.videoFps)
                Text(
                    "${stringResource(DsR.string.player_video_fps)}: $fpsText",
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Text(
                "${stringResource(DsR.string.player_dropped_frames)}: ${st.droppedFrames}",
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                "Buffer: ${st.bufferHealthMs / 1000L}s · $engineTypeName",
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun PlayerSeekBarRow(
    progressFlow: Flow<Pair<Long, Long>>,
    primaryEngine: Media3PlayerEngine,
    seekDirectionSign: Long,
    onInteract: () -> Unit,
) {
    val progress by progressFlow.collectAsState(initial = 0L to 0L)
    val posMs = progress.first
    val durMs = progress.second
    if (durMs <= 0L) return
    var seekbarFocused by remember { mutableStateOf(false) }
    val focusRing = LocalChillioExtendedColors.current.focusRing
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(Formatters.formatDurationMs(posMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
        Slider(
            value = (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f),
            onValueChange = { frac ->
                primaryEngine.seekTo((frac * durMs).toLong())
                onInteract()
            },
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { seekbarFocused = it.isFocused }
                .then(
                    if (seekbarFocused) {
                        Modifier.border(1.dp, focusRing, RoundedCornerShape(8.dp))
                    } else {
                        Modifier
                    },
                )
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (ev.key) {
                        Key.DirectionRight -> {
                            primaryEngine.seekBy(10_000L * seekDirectionSign)
                            onInteract()
                            true
                        }
                        Key.DirectionLeft -> {
                            primaryEngine.seekBy(-10_000L * seekDirectionSign)
                            onInteract()
                            true
                        }
                        else -> false
                    }
                },
        )
        Text(Formatters.formatDurationMs(durMs), color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}
