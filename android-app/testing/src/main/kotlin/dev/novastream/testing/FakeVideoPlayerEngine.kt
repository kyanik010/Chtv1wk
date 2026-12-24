package dev.novastream.testing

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

class FakeVideoPlayerEngine(
    override val engineType: PlayerEngineType = PlayerEngineType.MEDIA3,
    override val isAvailable: Boolean = true,
) : VideoPlayerEngine {
    private val _state = MutableStateFlow(PlaybackUiSnapshot(engineType = engineType))
    override val state: StateFlow<PlaybackUiSnapshot> = _state.asStateFlow()
    var preparedRequests = mutableListOf<PlaybackRequest>()
    var released = false

    override fun prepare(request: PlaybackRequest, userAgent: String?) {
        preparedRequests.add(request)
        _state.update { it.copy(isPlaying = true, isBuffering = false, errorMessage = null, shouldFallback = false) }
    }
    override fun play() { _state.update { it.copy(isPlaying = true) } }
    override fun pause() { _state.update { it.copy(isPlaying = false) } }
    override fun togglePlayPause() { _state.update { it.copy(isPlaying = !it.isPlaying) } }
    override fun seekTo(positionMs: Long) { _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) } }
    override fun seekBy(deltaMs: Long) { _state.update { it.copy(positionMs = (it.positionMs + deltaMs).coerceAtLeast(0L)) } }
    override fun setSpeed(speed: Float) { _state.update { it.copy(playbackSpeed = speed) } }
    override fun setAspectRatio(mode: AspectRatioMode) { _state.update { it.copy(aspectRatioMode = mode) } }
    override fun setSubtitlesEnabled(enabled: Boolean) { _state.update { it.copy(subtitlesEnabled = enabled) } }
    override fun applySubtitleStyle(style: SubtitleStyle) = Unit
    override fun selectAudioTrack(track: MediaTrackInfo) = Unit
    override fun selectSubtitleTrack(track: MediaTrackInfo) = Unit
    override fun retry() { _state.update { it.copy(errorMessage = null, shouldFallback = false, isPlaying = true) } }
    override fun release() { released = true }
    fun emitError(message: String) { _state.update { it.copy(isPlaying = false, errorMessage = message, shouldFallback = true) } }
}
