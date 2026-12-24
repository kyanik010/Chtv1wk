package dev.novastream.core.player.media3

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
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

@OptIn(UnstableApi::class)
class Media3PlayerEngine(
    context: Context,
    okHttpClient: OkHttpClient,
    private val maxReconnectAttempts: Int = 3,
    private val hardwareDecoding: Boolean = true,
) : VideoPlayerEngine {
    override val engineType: PlayerEngineType = PlayerEngineType.MEDIA3
    override val isAvailable: Boolean = true

    private val appContext = context.applicationContext
    private val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
        .setUserAgent("NovaStreamIPTV/1.0 (Android; Media3)")

    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(15_000, 50_000, 2_000, 4_000)
        .build()

    private val renderersFactory = DefaultRenderersFactory(appContext)
        .setExtensionRendererMode(
            if (hardwareDecoding) DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
            else DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER,
        )
        .setEnableDecoderFallback(true)

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(appContext, renderersFactory)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
        .setLoadControl(loadControl)
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            true,
        )
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(PlaybackUiSnapshot(engineType = PlayerEngineType.MEDIA3))
    override val state: StateFlow<PlaybackUiSnapshot> = _state.asStateFlow()

    private var lastRequest: PlaybackRequest? = null
    private var reconnectCount = 0
    private val handler = Handler(Looper.getMainLooper())
    private val progressTicker = object : Runnable {
        override fun run() {
            val bufferedAhead = (exoPlayer.bufferedPosition - exoPlayer.currentPosition).coerceAtLeast(0L)
            val format = exoPlayer.videoFormat
            _state.update {
                it.copy(
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    durationMs = exoPlayer.duration.takeIf { d -> d != C.TIME_UNSET } ?: 0L,
                    stats = it.stats.copy(
                        videoBitrateKbps = ((format?.bitrate ?: 0) / 1000).coerceAtLeast(0),
                        codecName = format?.codecs.orEmpty(),
                        bufferHealthMs = bufferedAhead,
                    ),
                )
            }
            handler.postDelayed(this, 500L)
        }
    }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { _state.update { it.copy(isPlaying = isPlaying) } }
        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(isBuffering = playbackState == Player.STATE_BUFFERING, isEnded = playbackState == Player.STATE_ENDED) }
            if (playbackState == Player.STATE_READY) reconnectCount = 0
        }
        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update { it.copy(stats = it.stats.copy(videoWidth = videoSize.width, videoHeight = videoSize.height)) }
        }
        override fun onTracksChanged(tracks: Tracks) {
            val audio = mutableListOf<MediaTrackInfo>()
            val subs = mutableListOf<MediaTrackInfo>()
            tracks.groups.forEachIndexed { groupIndex, group ->
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        audio += MediaTrackInfo("${groupIndex}_$i", fmt.label ?: fmt.language?.uppercase() ?: "Audio ${audio.size + 1}", fmt.language, group.isTrackSelected(i), groupIndex, i)
                    }
                    C.TRACK_TYPE_TEXT -> for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        subs += MediaTrackInfo("${groupIndex}_$i", fmt.label ?: fmt.language?.uppercase() ?: "Sub ${subs.size + 1}", fmt.language, group.isTrackSelected(i), groupIndex, i)
                    }
                }
            }
            _state.update { it.copy(audioTracks = audio, subtitleTracks = subs) }
        }
        override fun onPlayerError(error: PlaybackException) {
            SafeLogger.w("Media3Player", "Playback error: ${error.errorCodeName}")
            if (reconnectCount < maxReconnectAttempts && lastRequest != null) {
                reconnectCount++
                handler.postDelayed({ retry() }, 1500L)
            } else {
                _state.update { it.copy(errorMessage = error.errorCodeName, shouldFallback = true, isBuffering = false, isPlaying = false) }
            }
        }
    }

    init { exoPlayer.addListener(listener); handler.post(progressTicker) }

    override fun prepare(request: PlaybackRequest, userAgent: String?) {
        lastRequest = request; reconnectCount = 0
        if (!userAgent.isNullOrBlank()) dataSourceFactory.setUserAgent(userAgent)
        _state.update { it.copy(errorMessage = null, shouldFallback = false, isBuffering = true) }
        exoPlayer.setMediaItem(MediaItem.fromUri(request.url))
        if (!request.isLive && request.startPositionMs > 0L) exoPlayer.seekTo(request.startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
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
        val clamped = speed.coerceIn(0.25f, 3.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }
    override fun setAspectRatio(mode: AspectRatioMode) { _state.update { it.copy(aspectRatioMode = mode) } }
    override fun setSubtitlesEnabled(enabled: Boolean) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enabled).build()
        _state.update { it.copy(subtitlesEnabled = enabled) }
    }
    override fun applySubtitleStyle(style: SubtitleStyle) = Unit
    override fun selectAudioTrack(track: MediaTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex)).build()
    }
    override fun selectSubtitleTrack(track: MediaTrackInfo) {
        val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex)).build()
        _state.update { it.copy(subtitlesEnabled = true) }
    }
    override fun retry() { lastRequest?.let { prepare(it, it.userAgent) } }
    override fun release() {
        handler.removeCallbacks(progressTicker)
        handler.removeCallbacksAndMessages(null)
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }
}
