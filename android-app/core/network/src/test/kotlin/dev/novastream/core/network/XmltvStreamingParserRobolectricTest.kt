package dev.novastream.core.network

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class XmltvStreamingParserRobolectricTest {

    @Test
    fun parse_readsChannelsAndProgramsFromXmltvStream() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="ch1">
                <display-name lang="en">Nova News</display-name>
                <display-name lang="ar">نوفا الإخبارية</display-name>
              </channel>
              <programme start="20260601100000 +0000" stop="20260601110000 +0000" channel="ch1">
                <title>Evening Bulletin</title>
                <desc>Top stories from around the world.</desc>
                <icon src="https://cdn.example.com/prog.png" />
              </programme>
            </tv>
        """.trimIndent()

        val result = XmltvStreamingParser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals(1, result.channels.size)
        assertEquals("ch1", result.channels[0].id)
        assertEquals(listOf("Nova News", "نوفا الإخبارية"), result.channels[0].displayNames)

        assertEquals(1, result.programs.size)
        val prog = result.programs[0]
        assertEquals("Evening Bulletin", prog.title)
        assertEquals("https://cdn.example.com/prog.png", prog.imageUrl)
        assertEquals(3_600_000L, prog.endEpochMs - prog.startEpochMs)
    }
}
