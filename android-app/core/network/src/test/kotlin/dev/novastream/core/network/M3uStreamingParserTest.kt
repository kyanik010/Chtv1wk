package dev.novastream.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class M3uStreamingParserTest {

    @Test
    fun parseToList_extractsMetadataGroupsFlagsAndEpgUrl() {
        val m3u = """
            #EXTM3U url-tvg="https://epg.example.com/guide.xml"
            #EXTINF:-1 tvg-id="news.1" tvg-name="World News" tvg-logo="https://cdn.example.com/news.png" group-title="News" catchup-days="3",World News HD
            https://stream.example.com/news.m3u8
            #EXTINF:-1 group-title="Sports",Ultra Match 4K UHD
            http://stream.example.com/sports4k.ts
            #EXTGRP:Late Night
            #EXTINF:-1,Adult Channel 18+
            https://stream.example.com/adult.m3u8
            not-a-valid-stream-url
            #EXTINF:-1,Fallback Channel
            rtsp://stream.example.com/live/ch4
        """.trimIndent()

        val (entries, stats) = M3uStreamingParser.parseToList(ByteArrayInputStream(m3u.toByteArray(Charsets.UTF_8)))
        assertEquals("https://epg.example.com/guide.xml", stats.epgUrl)
        assertEquals(4, stats.totalParsed)
        assertEquals(1, stats.skippedInvalid)

        val first = entries[0]
        assertEquals("World News HD", first.name)
        assertEquals("News", first.groupTitle)
        assertEquals("news.1", first.tvgId)
        assertEquals("https://cdn.example.com/news.png", first.tvgLogo)
        assertEquals(72, first.catchupHours)
        assertFalse(first.is4k)
        assertFalse(first.isAdult)

        assertTrue(entries[1].is4k)
        assertTrue(entries[2].isAdult)
        assertEquals("Late Night", entries[2].groupTitle)
        assertEquals("rtsp://stream.example.com/live/ch4", entries[3].url)
    }

    @Test
    fun parse_streamsLargePlaylistInBatches() {
        val builder = StringBuilder("#EXTM3U\n")
        repeat(1200) { i ->
            builder.append("#EXTINF:-1 group-title=\"General\",Channel $i\n")
            builder.append("https://stream.example.com/ch/$i.m3u8\n")
        }
        val batchSizes = mutableListOf<Int>()
        val stats = M3uStreamingParser.parse(
            ByteArrayInputStream(builder.toString().toByteArray(Charsets.UTF_8)),
            batchSize = 500,
        ) { batch -> batchSizes.add(batch.size) }

        assertEquals(1200, stats.totalParsed)
        assertEquals(listOf(500, 500, 200), batchSizes)
    }

    @Test
    fun parseToList_classifiesMovieEntriesAndLiveEntries() {
        val m3u = """
            #EXTM3U
            #EXTINF:-1 group-title="Movies HD",Inception (2010)
            https://vod.example.com/movies/inception.mp4
            #EXTINF:-1 group-title="أفلام عربية",Arabic Film
            https://vod.example.com/movies/arabic.mkv?token=abc
            #EXTINF:-1 group-title="General",Classic Feature
            https://vod.example.com/movie/12345.m3u8
            #EXTINF:-1 group-title="News",Live Breaking News
            https://live.example.com/news.m3u8
        """.trimIndent()
        val (entries, stats) = M3uStreamingParser.parseToList(ByteArrayInputStream(m3u.toByteArray(Charsets.UTF_8)))
        assertEquals(4, stats.totalParsed)
        assertEquals(M3uEntryType.MOVIE, entries[0].entryType)
        assertEquals(M3uEntryType.MOVIE, entries[1].entryType)
        assertEquals(M3uEntryType.MOVIE, entries[2].entryType)
        assertEquals(M3uEntryType.LIVE, entries[3].entryType)
    }
}
