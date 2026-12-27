package dev.novastream.core.player.mpv

import android.content.Context
import android.view.Surface
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.PlayerEngineType
import dev.novastream.core.model.SubtitleStyle
import dev.novastream.core.player.api.MediaTrackInfo
import dev.novastream.core.player.api.PlaybackStats
import dev.novastream.core.player.api.PlaybackUiSnapshot
import dev.novastream.core.player.api.VideoPlayerEngine
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray

/**
 * Real libmpv VideoPlayerEngine implementation backed by [MPVLib].
 *
 * When native libmpv/libplayer binaries are NOT packaged (default in this repo due to GPLv3
 * licensing of the extracted FFmpeg/x264 build), [isAvailable] returns false and playback
 * cleanly falls back to Media3 without crashing. When compliant 16 KB-aligned dual-ABI
 * binaries are supplied in jniLibs, full MPV playback activates automatically.
 */
class OptionalMpvPlayerEngine(
    private val context: Context? = null,
    private val hwdecMode: String = "auto-safe",
) : VideoPlayerEngine, MPVLib.EventObserver {

    override val engineType: PlayerEngineType = PlayerEngineType.MPV

    override val isAvailable: Boolean
        get() = context != null && MPVLib.ensureNativeLoaded()

    private val _state = MutableStateFlow(
        if (isAvailable) {
            PlaybackUiSnapshot(engineType = PlayerEngineType.MPV)
        } else {
            PlaybackUiSnapshot(
                engineType = PlayerEngineType.MPV,
                errorMessage = "Native libmpv libraries are not bundled (using Media3)",
                shouldFallback = true,
            )
        },
    )
    override val state: StateFlow<PlaybackUiSnapshot> = _state.asStateFlow()

    private var initialized = false
    private var lastRequest: PlaybackRequest? = null
    private var lastUserAgent: String? = null
    private var ftpUsername: String = ""
    private var ftpPassword: String = ""

    private fun ensureInitialized(): Boolean {
        val ctx = context ?: return false
        if (!MPVLib.ensureNativeLoaded()) return false
        if (initialized) return true
        return try {
            MPVLib.create(ctx.applicationContext)
            MPVLib.setOptionString("profile", "fast")
            MPVLib.setOptionString("vo", "gpu")
            MPVLib.setOptionString("gpu-context", "android")
            MPVLib.setOptionString("ao", "audiotrack,opensles")
            MPVLib.setOptionString("hwdec", hwdecMode)
            MPVLib.setOptionString("hwdec-codecs", "all")
            MPVLib.setOptionString("keep-open", "no")
            MPVLib.setOptionString("network-timeout", "15")
            MPVLib.setOptionString("demuxer-max-bytes", "67108864")
            MPVLib.setOptionString("demuxer-max-back-bytes", "16777216")
            MPVLib.setOptionString("sub-auto", "fuzzy")
            MPVLib.init()
            MPVLib.addObserver(this)
            MPVLib.observeProperty("pause", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
            MPVLib.observeProperty("paused-for-cache", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
            MPVLib.observeProperty("time-pos", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
            MPVLib.observeProperty("duration", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
            MPVLib.observeProperty("video-codec", MPVLib.MpvFormat.MPV_FORMAT_STRING)
            MPVLib.observeProperty("audio-codec-name", MPVLib.MpvFormat.MPV_FORMAT_STRING)
            MPVLib.observeProperty("video-params/w", MPVLib.MpvFormat.MPV_FORMAT_INT64)
            MPVLib.observeProperty("video-params/h", MPVLib.MpvFormat.MPV_FORMAT_INT64)
            MPVLib.observeProperty("estimated-vf-fps", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
            MPVLib.observeProperty("video-bitrate", MPVLib.MpvFormat.MPV_FORMAT_INT64)
            MPVLib.observeProperty("frame-drop-count", MPVLib.MpvFormat.MPV_FORMAT_INT64)
            initialized = true
            true
        } catch (t: Throwable) {
            _state.update { it.copy(errorMessage = "MPV init failed: ${t.message}", shouldFallback = true) }
            false
        }
    }

    fun attachSurface(surface: Surface) {
        if (ensureInitialized()) {
            MPVLib.attachSurface(surface)
            MPVLib.setPropertyString("vo", "gpu")
        }
    }

    fun detachSurface() {
        if (initialized) {
            runCatching {
                MPVLib.setPropertyString("vo", "null")
                MPVLib.detachSurface()
            }
        }
    }

    override fun setFtpCredentials(username: String, password: String) {
        ftpUsername = username
        ftpPassword = password
    }

    override fun prepare(request: PlaybackRequest, userAgent: String?) {
        lastRequest = request
        lastUserAgent = userAgent
        if (!ensureInitialized()) {
            _state.update {
                it.copy(
                    errorMessage = "Native libmpv libraries are not bundled (falling back to Media3)",
                    shouldFallback = true,
                )
            }
            return
        }
        val ua = userAgent?.takeIf { it.isNotBlank() } ?: request.userAgent ?: "Chillio/1.4.0 (Android; MPV)"
        MPVLib.setPropertyString("user-agent", ua)
        if (request.headers.isNotEmpty()) {
            val headerList = request.headers.entries.joinToString(",") { "${it.key}: ${it.value}" }
            MPVLib.setPropertyString("http-header-fields", headerList)
        }
        val targetUrl = if (request.url.startsWith("ftp://", ignoreCase = true) && ftpUsername.isNotBlank() && !request.url.contains("@")) {
            val encodedUser = java.net.URLEncoder.encode(ftpUsername, "UTF-8")
            val encodedPass = java.net.URLEncoder.encode(ftpPassword, "UTF-8")
            request.url.replaceFirst("ftp://", "ftp://$encodedUser:$encodedPass@", ignoreCase = true)
        } else {
            request.url
        }
        if (request.startPositionMs > 0L && !request.isLive) {
            MPVLib.setOptionString("start", "+${request.startPositionMs / 1000.0}")
        }
        _state.update { it.copy(isBuffering = true, isEnded = false, errorMessage = null, shouldFallback = false) }
        MPVLib.command(arrayOf("loadfile", targetUrl, "replace"))
    }

    override fun play() {
        if (initialized) MPVLib.setPropertyBoolean("pause", false)
    }

    override fun pause() {
        if (initialized) MPVLib.setPropertyBoolean("pause", true)
    }

    override fun togglePlayPause() {
        if (!initialized) return
        val paused = MPVLib.getPropertyBoolean("pause") ?: false
        MPVLib.setPropertyBoolean("pause", !paused)
    }

    override fun seekTo(positionMs: Long) {
        if (initialized) {
            MPVLib.command(arrayOf("seek", (positionMs.coerceAtLeast(0L) / 1000.0).toString(), "absolute"))
        }
    }

    override fun seekBy(deltaMs: Long) {
        if (initialized) {
            MPVLib.command(arrayOf("seek", (deltaMs / 1000.0).toString(), "relative"))
        }
    }

    override fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        if (initialized) MPVLib.setPropertyDouble("speed", clamped.toDouble())
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setAudioDelayMs(delayMs: Int) {
        if (initialized) {
            MPVLib.setPropertyDouble("audio-delay", delayMs / 1000.0)
        }
    }

    fun applyAdvancedPreferences(prefs: dev.novastream.core.model.PlayerPreferences) {
        if (!initialized) return
        MPVLib.setPropertyString("hwdec", prefs.mpvHwdec.mpvOption)
        MPVLib.setPropertyBoolean("deinterlace", prefs.mpvDeinterlace)
        MPVLib.setPropertyString("tone-mapping", if (prefs.mpvToneMapping) "auto" else "clip")
        MPVLib.setPropertyString("audio-channels", prefs.audioChannels.mpvOption)
        if (prefs.audioSpdifPassthrough) {
            MPVLib.setPropertyString("audio-spdif", "ac3,eac3,dts,dts-hd,truehd")
        } else {
            MPVLib.setPropertyString("audio-spdif", "")
        }
    }

    override fun setAspectRatio(mode: AspectRatioMode) {
        if (initialized) {
            val ratio = when (mode) {
                AspectRatioMode.FIT -> "-1"
                AspectRatioMode.FILL -> "-1"
                AspectRatioMode.ZOOM -> "-1"
                AspectRatioMode.RATIO_16_9 -> "16:9"
                AspectRatioMode.RATIO_4_3 -> "4:3"
            }
            MPVLib.setPropertyString("video-aspect-override", ratio)
            MPVLib.setPropertyDouble("panscan", if (mode == AspectRatioMode.ZOOM) 1.0 else 0.0)
        }
        _state.update { it.copy(aspectRatioMode = mode) }
    }

    override fun setSubtitlesEnabled(enabled: Boolean) {
        if (initialized) MPVLib.setPropertyBoolean("sub-visibility", enabled)
        _state.update { it.copy(subtitlesEnabled = enabled) }
    }

    override fun applySubtitleStyle(style: SubtitleStyle) {
        if (initialized) {
            MPVLib.setPropertyInt("sub-font-size", (style.fontSizeSp * 2.2f).toInt().coerceIn(18, 96))
            MPVLib.setPropertyBoolean("sub-bold", style.bold)
            val rgbHex = String.format(java.util.Locale.US, "#%06X", style.textColorArgb and 0xFFFFFFL)
            MPVLib.setPropertyString("sub-color", rgbHex)
            val bgAlphaHex = String.format(java.util.Locale.US, "%02X", (style.backgroundAlpha.coerceIn(0f, 1f) * 255).toInt())
            MPVLib.setPropertyString("sub-back-color", "#${bgAlphaHex}000000")
            MPVLib.setPropertyInt("sub-margin-y", (style.bottomPaddingFraction * 400).toInt().coerceIn(10, 120))
        }
        _state.update { it.copy(subtitleStyle = style) }
    }

    override fun setExternalSubtitle(uri: String?, mimeType: String?) {
        if (initialized && !uri.isNullOrBlank()) {
            MPVLib.command(arrayOf("sub-add", uri, "select"))
            _state.update { it.copy(externalSubtitleUri = uri, subtitlesEnabled = true) }
        }
    }

    override fun selectAudioTrack(track: MediaTrackInfo) {
        if (initialized) {
            track.id.toIntOrNull()?.let { MPVLib.setPropertyInt("aid", it) }
        }
    }

    override fun selectSubtitleTrack(track: MediaTrackInfo) {
        if (initialized) {
            val id = track.id.toIntOrNull()
            if (id != null) MPVLib.setPropertyInt("sid", id)
        }
    }

    override fun retry() {
        val req = lastRequest ?: return
        prepare(req, lastUserAgent)
    }

    override fun release() {
        if (initialized) {
            initialized = false
            runCatching {
                MPVLib.removeObserver(this)
                MPVLib.destroy()
            }
        }
    }

    private fun refreshTracks() {
        if (!initialized) return
        val raw = MPVLib.getPropertyString("track-list") ?: return
        runCatching {
            val arr = JSONArray(raw)
            val audio = mutableListOf<MediaTrackInfo>()
            val subs = mutableListOf<MediaTrackInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val type = obj.optString("type")
                val id = obj.optInt("id", i).toString()
                val title = obj.optString("title").ifBlank { obj.optString("lang").ifBlank { "Track $id" } }
                val lang = obj.optString("lang").ifBlank { null }
                val selected = obj.optBoolean("selected", false)
                val info = MediaTrackInfo(id = id, groupIndex = i, trackIndex = i, label = title, language = lang, isSelected = selected)
                when (type) {
                    "audio" -> audio.add(info)
                    "sub" -> subs.add(info)
                }
            }
            _state.update { it.copy(audioTracks = audio, subtitleTracks = subs) }
        }
    }

    override fun eventProperty(property: String, value: Boolean) {
        when (property) {
            "pause" -> _state.update { it.copy(isPlaying = !value) }
            "paused-for-cache" -> _state.update { it.copy(isBuffering = value) }
        }
    }

    override fun eventProperty(property: String, value: Double) {
        when (property) {
            "time-pos" -> _state.update { it.copy(positionMs = (value * 1000.0).toLong().coerceAtLeast(0L)) }
            "duration" -> _state.update { it.copy(durationMs = (value * 1000.0).toLong().coerceAtLeast(0L)) }
            "estimated-vf-fps" -> _state.update { it.copy(stats = it.stats.copy(videoFps = value.toFloat())) }
        }
    }

    override fun eventProperty(property: String, value: Long) {
        when (property) {
            "video-params/w" -> _state.update { it.copy(stats = it.stats.copy(videoWidth = value.toInt())) }
            "video-params/h" -> _state.update { it.copy(stats = it.stats.copy(videoHeight = value.toInt())) }
            "video-bitrate" -> _state.update { it.copy(stats = it.stats.copy(videoBitrateKbps = (value / 1000L).toInt())) }
            "frame-drop-count" -> _state.update { it.copy(stats = it.stats.copy(droppedFrames = value.toInt())) }
        }
    }

    override fun eventProperty(property: String, value: String) {
        when (property) {
            "video-codec" -> _state.update { it.copy(stats = it.stats.copy(codecName = value)) }
            "audio-codec-name" -> _state.update { it.copy(stats = it.stats.copy(audioCodecName = value)) }
        }
    }

    override fun event(eventId: Int) {
        when (eventId) {
            MPVLib.MpvEvent.MPV_EVENT_FILE_LOADED -> {
                _state.update { it.copy(isBuffering = false, isPlaying = true, isEnded = false) }
                refreshTracks()
            }
            MPVLib.MpvEvent.MPV_EVENT_END_FILE -> _state.update { it.copy(isPlaying = false, isEnded = true) }
        }
    }
}
