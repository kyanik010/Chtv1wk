package dev.novastream.core.player.api

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.PlayerEngineType
import dev.novastream.core.model.SubtitleStyle
import kotlinx.coroutines.flow.StateFlow

data class MediaTrackInfo(val id: String, val label: String, val language: String?, val isSelected: Boolean, val groupIndex: Int, val trackIndex: Int)

data class PlaybackStats(
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoBitrateKbps: Int = 0,
    val droppedFrames: Int = 0,
    val codecName: String = "",
    val audioCodecName: String = "",
    val videoFps: Float = 0f,
    val bufferHealthMs: Long = 0L,
)

data class PlaybackUiSnapshot(
    val engineType: PlayerEngineType = PlayerEngineType.MEDIA3,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isEnded: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val audioTracks: List<MediaTrackInfo> = emptyList(),
    val subtitleTracks: List<MediaTrackInfo> = emptyList(),
    val subtitlesEnabled: Boolean = true,
    val subtitleStyle: SubtitleStyle = SubtitleStyle(),
    val externalSubtitleUri: String? = null,
    val stats: PlaybackStats = PlaybackStats(),
    val errorMessage: String? = null,
    val shouldFallback: Boolean = false,
)

interface VideoPlayerEngine {
    val engineType: PlayerEngineType
    val state: StateFlow<PlaybackUiSnapshot>
    val isAvailable: Boolean

    fun prepare(request: PlaybackRequest, userAgent: String? = null)
    fun play()
    fun pause()
    fun togglePlayPause()
    fun seekTo(positionMs: Long)
    fun seekBy(deltaMs: Long)
    fun setSpeed(speed: Float)
    fun setAspectRatio(mode: AspectRatioMode)
    fun setSubtitlesEnabled(enabled: Boolean)
    fun applySubtitleStyle(style: SubtitleStyle)
    fun setExternalSubtitle(uri: String?, mimeType: String?) = Unit
    fun setAutoFrameRateEnabled(enabled: Boolean) = Unit
    fun setFtpCredentials(username: String, password: String) = Unit
    fun selectAudioTrack(track: MediaTrackInfo)
    fun selectSubtitleTrack(track: MediaTrackInfo)
    fun retry()
    fun release()
}

data class ExternalPlayerTarget(val packageName: String, val displayName: String)

object ExternalPlayerLauncher {
    val supportedTargets = listOf(
        ExternalPlayerTarget("org.videolan.vlc", "VLC"),
        ExternalPlayerTarget("com.mxtech.videoplayer.ad", "MX Player"),
        ExternalPlayerTarget("com.mxtech.videoplayer.pro", "MX Player Pro"),
        ExternalPlayerTarget("com.brouken.player", "Just Player"),
        ExternalPlayerTarget("is.xyz.mpv", "mpv-android"),
    )

    fun launch(context: Context, streamUrl: String, title: String, targetPackage: String? = null): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(streamUrl), "video/*")
            putExtra("title", title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!targetPackage.isNullOrBlank()) setPackage(targetPackage)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

object PlaybackFallbackPolicy {
    fun nextEngine(current: PlayerEngineType, mpvAvailable: Boolean): PlayerEngineType? = when (current) {
        PlayerEngineType.MEDIA3 -> if (mpvAvailable) PlayerEngineType.MPV else PlayerEngineType.EXTERNAL
        PlayerEngineType.MPV -> PlayerEngineType.MEDIA3
        PlayerEngineType.EXTERNAL -> null
    }
}
