package dev.novastream.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChillioFormattersTest {
    @Test
    fun cleansLiveChannelNoiseAndStripsEmojis() {
        val raw = "AR | 🔥 [FHD] beIN Sports 1 | 4K"
        assertEquals("beIN Sports 1", LiveChannelNameFormatter.format(raw, cleanupEnabled = true, keepEmojis = false))
    }

    @Test
    fun keepsEmojisWhenEnabled() {
        val raw = "AR | ⚽ beIN Sports 1 HD"
        val cleaned = LiveChannelNameFormatter.format(raw, cleanupEnabled = true, keepEmojis = true)
        assertTrue(cleaned.contains("⚽"))
        assertTrue(cleaned.contains("beIN Sports 1"))
    }

    @Test
    fun neverReturnsBlankChannelName() {
        assertEquals("[HD]", LiveChannelNameFormatter.format("[HD]", cleanupEnabled = true, keepEmojis = false))
    }

    @Test
    fun formatsEpgRelativeTimesCorrectly() {
        val base = 1_000_000_000L
        assertEquals(
            "Ended 15 min ago",
            EpgRelativeTimeFormatter.formatEnglish(base - 3_600_000L, base - 900_000L, base),
        )
        assertEquals(
            "1 hr 20 min left",
            EpgRelativeTimeFormatter.formatEnglish(base - 600_000L, base + 4_800_000L, base),
        )
        assertEquals(
            "In 30 min",
            EpgRelativeTimeFormatter.formatEnglish(base + 1_800_000L, base + 5_400_000L, base),
        )
    }

    @Test
    fun mapsRatingSourceSubtitles() {
        assertEquals("Tomatometer®", RatingBadgeLabels.subtitleFor("rt"))
        assertEquals("Popcornmeter®", RatingBadgeLabels.subtitleFor("popcorn_good"))
        assertEquals("Metascore", RatingBadgeLabels.subtitleFor("metascore"))
    }
}
