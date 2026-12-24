package dev.novastream.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class XmltvAndMatcherTest {

    @Test
    fun parseXmltvDateEpochMs_parsesUtcAndOffsetTimestamps() {
        val utc = XmltvStreamingParser.parseXmltvDateEpochMs("20260101120000 +0000")
        assertEquals(Instant.parse("2026-01-01T12:00:00Z").toEpochMilli(), utc)

        val plusThree = XmltvStreamingParser.parseXmltvDateEpochMs("20260101150000 +0300")
        assertEquals(Instant.parse("2026-01-01T12:00:00Z").toEpochMilli(), plusThree)

        val zSuffix = XmltvStreamingParser.parseXmltvDateEpochMs("20260101120000 Z")
        assertNotNull(zSuffix)
        assertEquals(utc, zSuffix)

        assertNull(XmltvStreamingParser.parseXmltvDateEpochMs(""))
        assertNull(XmltvStreamingParser.parseXmltvDateEpochMs("invalid"))
    }

    @Test
    fun epgChannelMatcher_matchesByIdFirstThenNormalizedName() {
        assertEquals("sports", EpgChannelMatcher.normalize("Sports HD 4K [AR]"))

        val ids = setOf("ch.sports.1", "ch.news.1")
        val byName = mapOf("sports" to "ch.sports.1", "news" to "ch.news.1")

        assertEquals("ch.news.1", EpgChannelMatcher.matchChannelId("ch.news.1", "Wrong Name", ids, byName))
        assertEquals("ch.sports.1", EpgChannelMatcher.matchChannelId(null, "Sports FHD (EN)", ids, byName))
        assertNull(EpgChannelMatcher.matchChannelId("missing", "Unknown Channel", ids, byName))
    }
}
