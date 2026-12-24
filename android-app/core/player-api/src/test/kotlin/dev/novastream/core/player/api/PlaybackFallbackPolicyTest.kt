package dev.novastream.core.player.api

import dev.novastream.core.model.PlayerEngineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackFallbackPolicyTest {

    @Test
    fun nextEngine_followsAvailabilityFallbackChain() {
        assertEquals(PlayerEngineType.MPV, PlaybackFallbackPolicy.nextEngine(PlayerEngineType.MEDIA3, mpvAvailable = true))
        assertEquals(PlayerEngineType.EXTERNAL, PlaybackFallbackPolicy.nextEngine(PlayerEngineType.MEDIA3, mpvAvailable = false))
        assertEquals(PlayerEngineType.MEDIA3, PlaybackFallbackPolicy.nextEngine(PlayerEngineType.MPV, mpvAvailable = true))
        assertNull(PlaybackFallbackPolicy.nextEngine(PlayerEngineType.EXTERNAL, mpvAvailable = false))
    }
}
