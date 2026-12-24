package dev.novastream.testing

import dev.novastream.core.model.AspectRatioMode
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeVideoPlayerEngineTest {

    @Test
    fun fakeEngine_transitionsThroughPlaybackLifecycle() {
        val engine = FakeVideoPlayerEngine()
        val req = PlaybackRequest("k1", MediaItemType.MOVIE, "Sample", url = "https://example.com/movie.mp4")

        engine.prepare(req)
        assertTrue(engine.state.value.isPlaying)
        assertEquals(1, engine.preparedRequests.size)

        engine.seekTo(30_000L)
        engine.seekBy(-5_000L)
        assertEquals(25_000L, engine.state.value.positionMs)

        engine.setSpeed(1.5f)
        engine.setAspectRatio(AspectRatioMode.ZOOM)
        engine.setSubtitlesEnabled(false)
        assertEquals(1.5f, engine.state.value.playbackSpeed)
        assertEquals(AspectRatioMode.ZOOM, engine.state.value.aspectRatioMode)
        assertFalse(engine.state.value.subtitlesEnabled)

        engine.emitError("DECODER_ERROR")
        assertTrue(engine.state.value.shouldFallback)
        assertFalse(engine.state.value.isPlaying)

        engine.retry()
        assertNull(engine.state.value.errorMessage)
        assertTrue(engine.state.value.isPlaying)

        engine.release()
        assertTrue(engine.released)
    }
}
