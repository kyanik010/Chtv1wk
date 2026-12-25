package dev.novastream.core.player.api

import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.SubtitleStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackModelsDefaultsTest {
    @Test
    fun subtitleStyle_hasExpectedDefaults() {
        val style = SubtitleStyle()
        assertEquals(18f, style.fontSizeSp, 0.01f)
        assertEquals(0xFFFFFFFFL, style.textColorArgb)
        assertEquals(0.55f, style.backgroundAlpha, 0.01f)
        assertEquals(0.08f, style.bottomPaddingFraction, 0.01f)
    }

    @Test
    fun playbackRequest_supportsOptionalAuthAndSeriesContext() {
        val req = PlaybackRequest(
            itemKey = "ep_1_s_2_e_3",
            itemType = MediaItemType.EPISODE,
            title = "Show S1E1",
            url = "https://example.com/e1.mp4",
            serverId = 7L,
            seriesId = "s_2",
            currentEpisodeId = "e_3",
            headers = mapOf("Authorization" to "Basic abc"),
        )
        assertEquals(7L, req.serverId)
        assertEquals("s_2", req.seriesId)
        assertEquals("e_3", req.currentEpisodeId)
        assertEquals("Basic abc", req.headers["Authorization"])
    }

    @Test
    fun appPreferences_startsWithEmptyHiddenCategories() {
        val prefs = AppPreferences()
        assertTrue(prefs.hiddenCategoryIds.isEmpty())
        assertNull(prefs.autoSelectProfileId)
    }

    @Test
    fun playbackStats_includesAudioCodecAndVideoFpsDefaults() {
        val stats = PlaybackStats()
        assertEquals("", stats.audioCodecName)
        assertEquals(0f, stats.videoFps, 0.001f)
    }
}
