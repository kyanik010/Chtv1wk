package dev.novastream.core.player.mpv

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

/**
 * Optional libmpv backend stub kept behind enableMpv=false.
 * No legacy .so binaries are bundled; enable only when compiling clean dual-ABI 16 KB-aligned libmpv artifacts.
 */
class OptionalMpvPlayerEngine : VideoPlayerEngine {
    override val engineType: PlayerEngineType = PlayerEngineType.MPV
    override val isAvailable: Boolean = false
    private val _state = MutableStateFlow(PlaybackUiSnapshot(engineType = PlayerEngineType.MPV, errorMessage = "libmpv disabled", shouldFallback = true))
    override val state: StateFlow<PlaybackUiSnapshot> = _state.asStateFlow()

    override fun prepare(request: PlaybackRequest, userAgent: String?) = Unit
    override fun play() = Unit
    override fun pause() = Unit
    override fun togglePlayPause() = Unit
    override fun seekTo(positionMs: Long) = Unit
    override fun seekBy(deltaMs: Long) = Unit
    override fun setSpeed(speed: Float) = Unit
    override fun setAspectRatio(mode: AspectRatioMode) = Unit
    override fun setSubtitlesEnabled(enabled: Boolean) = Unit
    override fun applySubtitleStyle(style: SubtitleStyle) = Unit
    override fun selectAudioTrack(track: MediaTrackInfo) = Unit
    override fun selectSubtitleTrack(track: MediaTrackInfo) = Unit
    override fun retry() = Unit
    override fun release() = Unit
}
