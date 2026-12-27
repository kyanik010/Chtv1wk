package dev.novastream.core.player.media3

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import dev.novastream.core.common.SafeLogger
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.PlayerEngineType
import dev.novastream.core.model.SubtitleStyle
import dev.novastream.core.player.api.MediaTrackInfo
import dev.novastream.core.player.api.PlaybackUiSnapshot
import dev.novastream.core.player.api.VideoPlayerEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient

/**
 * Primary Chillio player engine backed by AndroidX Media3 / ExoPlayer.
 * Routes http/https via OkHttp (with WebDAV Authorization headers) and ftp:// via pure-Kotlin FtpDataSource.
 * Does NOT bundle or depend on libmpv or FFmpeg.
 */
@OptIn(UnstableApi::class)
class Media3PlayerEngine(
    context: Context,
    okHttpClient: OkHttpClient,
    maxReconnectAttempts: Int = 3,
    hardwareDecoding: Boolean = true,
) : VideoPlayerEngine {

    override val engineType: PlayerEngineType = PlayerEngineType.MEDIA3
    override val isAvailable: Boolean = true

    private val clampedMaxReconnects = maxReconnectAttempts.coerceIn(0, 5)
    private val appContext = context.applicationContext

    @Volatile
    private var activeHeaders: Map<String, String> = emptyMap()

    @Volatile
    private var ftpUser: String = "anonymous"

    @Volatile
    private var ftpPass: String = ""

    private var activeUserAgent: String = DEFAULT_USER_AGENT
    private var externalSubUri: String? = null
    private var externalSubMime: String? = null

    private val okHttpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent(DEFAULT_USER_AGENT)

    private val defaultDataSourceFactory = DefaultDataSource.Factory(appContext, okHttpDataSourceFactory)
    private val ftpDataSourceFactory = FtpDataSource.Factory { ftpUser to ftpPass }

    private val routingDataSourceFactory = DataSource.Factory {
        SchemeRoutingDataSource(
            httpFactory = okHttpDataSourceFactory,
            ftpFactory = ftpDataSourceFactory,
            fallbackFactory = defaultDataSourceFactory,
            headersProvider = { activeHeaders },
        )
    }

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(12_000, 45_000, 1_000, 2_000)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    private val renderersFactory = DefaultRenderersFactory(appContext)
        .setExtensionRendererMode(
            if (hardwareDecoding) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
        )
        .setEnableDecoderFallback(true)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setMediaSourceFactory(DefaultMediaSourceFactory(routingDataSourceFactory))
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true,
        )
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiSnapshot(engineType = PlayerEngineType.MEDIA3))
    override val state: StateFlow<PlaybackUiSnapshot> = _state.asStateFlow()

    private var lastRequest: PlaybackRequest? = null
    private var reconnectCount = 0
    private var released = false
    private val handler = Handler(Looper.getMainLooper())

    private val progressTicker = object : Runnable {
        override fun run() {
            if (released) return
            val posMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val durMs = exoPlayer.duration.takeIf { d -> d != C.TIME_UNSET } ?: 0L
            val bufferedAhead = (exoPlayer.bufferedPosition - posMs).coerceAtLeast(0L)
            val vFormat = exoPlayer.videoFormat
            val aFormat = exoPlayer.audioFormat
            val bitrateKbps = ((vFormat?.bitrate ?: 0) / 1000).coerceAtLeast(0)
            val videoCodec = vFormat?.codecs.orEmpty()
            val audioCodec = aFormat?.codecs.orEmpty()
            val dropped = exoPlayer.videoDecoderCounters?.droppedBufferCount ?: 0
            val fps = vFormat?.frameRate?.takeIf { it > 0f } ?: 0f
            _state.update { prev ->
                val prevStats = prev.stats
                val statsChanged =
                    prevStats.videoBitrateKbps != bitrateKbps ||
                        prevStats.codecName != videoCodec ||
                        prevStats.audioCodecName != audioCodec ||
                        prevStats.videoFps != fps ||
                        prevStats.droppedFrames != dropped ||
                        prevStats.bufferHealthMs != bufferedAhead
                if (prev.positionMs == posMs && prev.durationMs == durMs && !statsChanged) {
                    prev
                } else {
                    prev.copy(
                        positionMs = posMs,
                        durationMs = durMs,
                        stats = if (statsChanged) {
                            prevStats.copy(
                                videoBitrateKbps = bitrateKbps,
                                codecName = videoCodec,
                                audioCodecName = audioCodec,
                                videoFps = fps,
                                droppedFrames = dropped,
                                bufferHealthMs = bufferedAhead,
                            )
                        } else prevStats,
                    )
                }
            }
            val nextDelay = if (exoPlayer.isPlaying) 500L else 1_000L
            handler.postDelayed(this, nextDelay)
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { prev -> if (prev.isPlaying == isPlaying) prev else prev.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val ended = playbackState == Player.STATE_ENDED
            _state.update { prev ->
                if (prev.isBuffering == buffering && prev.isEnded == ended) prev
                else prev.copy(isBuffering = buffering, isEnded = ended)
            }
            if (playbackState == Player.STATE_READY) reconnectCount = 0
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update { prev ->
                if (prev.stats.videoWidth == videoSize.width && prev.stats.videoHeight == videoSize.height) prev
                else prev.copy(stats = prev.stats.copy(videoWidth = videoSize.width, videoHeight = videoSize.height))
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            val audio = mutableListOf<MediaTrackInfo>()
            val subs = mutableListOf<MediaTrackInfo>()
            tracks.groups.forEachIndexed { groupIndex, group ->
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        audio += MediaTrackInfo(
                            id = "${groupIndex}_$i",
                            label = fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audio.size + 1}",
                            language = fmt.language,
                            isSelected = group.isTrackSelected(i),
                            groupIndex = groupIndex,
                            trackIndex = i,
                        )
                    }
                    C.TRACK_TYPE_TEXT -> for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        subs += MediaTrackInfo(
                            id = "${groupIndex}_$i",
                            label = fmt.label ?: fmt.language?.uppercase() ?: "Sub ${subs.size + 1}",
                            language = fmt.language,
                            isSelected = group.isTrackSelected(i),
                            groupIndex = groupIndex,
                            trackIndex = i,
                        )
                    }
                }
            }
            _state.update { it.copy(audioTracks = audio, subtitleTracks = subs) }
        }

        override fun onPlayerError(error: PlaybackException) {
            SafeLogger.w("Media3Player", "Playback error: ${error.errorCodeName}")
            val isFtpError = lastRequest?.url?.startsWith("ftp://", ignoreCase = true) == true
            if (!isFtpError && reconnectCount < clampedMaxReconnects && lastRequest != null && !released) {
                reconnectCount++
                handler.postDelayed({ if (!released) retry() }, 1500L)
            } else {
                _state.update {
                    it.copy(
                        errorMessage = error.errorCodeName,
                        shouldFallback = true,
                        isBuffering = false,
                        isPlaying = false,
                    )
                }
            }
        }
    }

    init {
        exoPlayer.addListener(listener)
        handler.post(progressTicker)
    }

    override fun setFtpCredentials(username: String, password: String) {
        ftpUser = username.ifBlank { "anonymous" }
        ftpPass = password
    }

    override fun setAutoFrameRateEnabled(enabled: Boolean) {
        exoPlayer.videoChangeFrameRateStrategy = if (enabled) {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS
        } else {
            C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF
        }
    }

    override fun prepare(request: PlaybackRequest, userAgent: String?) {
        lastRequest = request
        reconnectCount = 0
        activeHeaders = request.headers
        activeUserAgent = userAgent?.takeIf { it.isNotBlank() }
            ?: request.userAgent?.takeIf { it.isNotBlank() }
            ?: DEFAULT_USER_AGENT
        okHttpDataSourceFactory.setUserAgent(activeUserAgent)
        okHttpDataSourceFactory.setDefaultRequestProperties(activeHeaders)
        externalSubUri = null
        externalSubMime = null

        _state.update {
            it.copy(
                errorMessage = null,
                shouldFallback = false,
                isBuffering = true,
                isEnded = false,
                externalSubtitleUri = null,
                playbackSpeed = if (request.isLive) 1.0f else it.playbackSpeed,
            )
        }
        if (request.isLive) {
            exoPlayer.playbackParameters = PlaybackParameters(1.0f)
        }
        exoPlayer.setMediaItem(buildMediaItem(request.url, null, null))
        if (!request.isLive && request.startPositionMs > 0L) {
            exoPlayer.seekTo(request.startPositionMs)
        }
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun buildMediaItem(url: String, subUri: String?, subMime: String?): MediaItem {
        val builder = MediaItem.Builder().setUri(url)
        if (!subUri.isNullOrBlank()) {
            val mime = subMime ?: guessSubtitleMime(subUri)
            val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUri))
                .setMimeType(mime)
                .setLanguage("ext")
                .setLabel("External")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }
        return builder.build()
    }

    private fun guessSubtitleMime(uriStr: String): String {
        val lower = uriStr.substringBefore("?").lowercase()
        return when {
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    override fun setExternalSubtitle(uri: String?, mimeType: String?) {
        val req = lastRequest ?: return
        externalSubUri = uri
        externalSubMime = mimeType
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exoPlayer.playWhenReady
        exoPlayer.setMediaItem(buildMediaItem(req.url, uri, mimeType), pos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
        if (!uri.isNullOrBlank()) {
            setSubtitlesEnabled(true)
        }
        _state.update { it.copy(externalSubtitleUri = uri) }
    }

    override fun play() = exoPlayer.play()
    override fun pause() = exoPlayer.pause()
    override fun togglePlayPause() = if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    override fun seekTo(positionMs: Long) = exoPlayer.seekTo(positionMs.coerceAtLeast(0L))

    override fun seekBy(deltaMs: Long) {
        val dur = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        exoPlayer.seekTo((exoPlayer.currentPosition + deltaMs).coerceIn(0L, dur))
    }

    override fun setSpeed(speed: Float) {
        if (lastRequest?.isLive == true) return
        val clamped = speed.coerceIn(0.25f, 3.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    override fun setAspectRatio(mode: AspectRatioMode) {
        _state.update { it.copy(aspectRatioMode = mode) }
    }

    override fun setSubtitlesEnabled(enabled: Boolean) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled)
            .build()
        _state.update { it.copy(subtitlesEnabled = enabled) }
    }

    override fun applySubtitleStyle(style: SubtitleStyle) {
        _state.update { it.copy(subtitleStyle = style) }
    }

    override fun selectAudioTrack(track: MediaTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
    }

    override fun selectSubtitleTrack(track: MediaTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
        _state.update { it.copy(subtitlesEnabled = true) }
    }

    override fun retry() {
        val req = lastRequest ?: return
        activeHeaders = req.headers
        okHttpDataSourceFactory.setDefaultRequestProperties(activeHeaders)
        val resumePos = if (!req.isLive && exoPlayer.currentPosition > 0L) exoPlayer.currentPosition else req.startPositionMs
        _state.update { it.copy(errorMessage = null, shouldFallback = false, isBuffering = true) }
        exoPlayer.setMediaItem(buildMediaItem(req.url, externalSubUri, externalSubMime))
        if (!req.isLive && resumePos > 0L) exoPlayer.seekTo(resumePos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun clearSurface() {
        if (released) return
        runCatching {
            exoPlayer.stop()
            exoPlayer.clearVideoSurface()
        }
    }

    override fun release() {
        if (released) return
        released = true
        handler.removeCallbacks(progressTicker)
        handler.removeCallbacksAndMessages(null)
        runCatching {
            exoPlayer.stop()
            exoPlayer.clearVideoSurface()
        }
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }

    companion object {
        const val DEFAULT_USER_AGENT = "Chillio/1.4.0 (Android; Media3)"
    }
}

@OptIn(UnstableApi::class)
private class SchemeRoutingDataSource(
    private val httpFactory: OkHttpDataSource.Factory,
    private val ftpFactory: FtpDataSource.Factory,
    private val fallbackFactory: DefaultDataSource.Factory,
    private val headersProvider: () -> Map<String, String>,
) : DataSource {
    private var delegate: DataSource? = null
    private val listeners = mutableListOf<TransferListener>()

    override fun addTransferListener(transferListener: TransferListener) {
        listeners += transferListener
        delegate?.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val scheme = dataSpec.uri.scheme?.lowercase().orEmpty()
        val chosen = when (scheme) {
            "ftp" -> ftpFactory.createDataSource()
            "http", "https" -> {
                httpFactory.setDefaultRequestProperties(headersProvider())
                httpFactory.createDataSource()
            }
            else -> fallbackFactory.createDataSource()
        }
        listeners.forEach { chosen.addTransferListener(it) }
        delegate = chosen
        return chosen.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        delegate?.read(buffer, offset, length) ?: C.RESULT_END_OF_INPUT

    override fun getUri(): Uri? = delegate?.uri

    override fun getResponseHeaders(): Map<String, List<String>> =
        delegate?.responseHeaders.orEmpty()

    override fun close() {
        try {
            delegate?.close()
        } finally {
            delegate = null
        }
    }
}
