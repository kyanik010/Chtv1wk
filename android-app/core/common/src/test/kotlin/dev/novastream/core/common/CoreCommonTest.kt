package dev.novastream.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class CoreCommonTest {

    @Test
    fun safeLogger_redactsQuerySecretsAndBasicAuth() {
        val raw = "https://user:s3cr3t@example.com/player_api.php?username=alice&password=MyPassword!&token=xyz123&action=get_live"
        val redacted = SafeLogger.redact(raw)
        assertFalse(redacted.contains("s3cr3t"))
        assertFalse(redacted.contains("MyPassword!"))
        assertFalse(redacted.contains("xyz123"))
        assertFalse(redacted.contains("alice"))
        assertTrue(redacted.contains("://***:***@"))
        assertTrue(redacted.contains("password=***"))
        assertTrue(redacted.contains("token=***"))
    }

    @Test
    fun formatters_formatsDurationsAndDisplayUrl() {
        assertEquals("01:05", Formatters.formatDurationMs(65_000L))
        assertEquals("1:02:03", Formatters.formatDurationMs(3_723_000L))
        assertEquals("00:00", Formatters.formatDurationMs(-500L))
        assertEquals("https://iptv.example.com:8443", Formatters.sanitizeDisplayUrl("https://iptv.example.com:8443/live/u/p/1.m3u8?token=abc"))
        assertEquals("00:00", Formatters.formatTimeEpochMs(0L, ZoneOffset.UTC))
    }

    @Test
    fun formatters_normalizesTitleRemovingBracketsAndPunctuation() {
        assertEquals("beinsports 1", Formatters.normalizeTitle("beINSPORTS 1 [AR] (1080p)"))
    }

    @Test
    fun deviceProfileDetector_resolvesTvAndMobileLandscape() {
        val tv = DeviceProfileDetector.resolve(
            isTelevision = true,
            hasTouchscreen = false,
            widthDp = 1280,
            preference = InputModePreference.AUTO,
        )
        assertEquals(EffectiveInputMode.DPAD, tv.effectiveInputMode)
        assertEquals(LandscapeWidthClass.EXPANDED, tv.widthClass)
        assertTrue(tv.applyOverscanPadding)

        val phoneLandscape = DeviceProfileDetector.resolve(
            isTelevision = false,
            hasTouchscreen = true,
            widthDp = 844,
            preference = InputModePreference.AUTO,
        )
        assertEquals(EffectiveInputMode.TOUCH, phoneLandscape.effectiveInputMode)
        assertEquals(LandscapeWidthClass.MEDIUM, phoneLandscape.widthClass)
        assertFalse(phoneLandscape.applyOverscanPadding)

        val forcedDpad = DeviceProfileDetector.resolve(
            isTelevision = false,
            hasTouchscreen = true,
            widthDp = 640,
            preference = InputModePreference.DPAD,
        )
        assertEquals(EffectiveInputMode.DPAD, forcedDpad.effectiveInputMode)
        assertEquals(LandscapeWidthClass.COMPACT, forcedDpad.widthClass)
        assertTrue(forcedDpad.applyOverscanPadding)
    }
}
