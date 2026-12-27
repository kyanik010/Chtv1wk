package dev.novastream.core.player.mpv

import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.PlayerEngineType
import dev.novastream.core.model.SubtitleStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionalMpvPlayerEngineTest {
    @Test
    fun withoutNativeLibraries_engineSafelyFallsBackToMedia3() {
        val engine = OptionalMpvPlayerEngine(context = null)
        assertEquals(PlayerEngineType.MPV, engine.engineType)
        assertFalse(engine.isAvailable)
        assertTrue(engine.state.value.shouldFallback)

        val req = PlaybackRequest("m_1", MediaItemType.MOVIE, "Sample", url = "https://example.com/video.mp4")
        engine.prepare(req, userAgent = "Chillio/1.4.0")
        assertTrue(engine.state.value.shouldFallback)

        // All lifecycle commands remain crash-free when uninitialized
        engine.play()
        engine.pause()
        engine.togglePlayPause()
        engine.seekTo(5000L)
        engine.seekBy(1000L)
        engine.setSpeed(1.5f)
        engine.setAudioDelayMs(100)
        engine.setAspectRatio(AspectRatioMode.RATIO_16_9)
        engine.setSubtitlesEnabled(false)
        engine.applySubtitleStyle(SubtitleStyle())
        engine.setExternalSubtitle(null, null)
        engine.release()
    }
}
