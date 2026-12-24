package dev.novastream.core.network

import android.util.Xml
import dev.novastream.core.common.Formatters
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

data class XmltvChannel(val id: String, val displayNames: List<String>)
data class XmltvProgram(val channelId: String, val title: String, val description: String, val startEpochMs: Long, val endEpochMs: Long, val imageUrl: String? = null)
data class XmltvParseResult(val channels: List<XmltvChannel>, val programs: List<XmltvProgram>)

object XmltvStreamingParser {
    private val basicFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")

    fun parse(inputStream: InputStream, parser: XmlPullParser = Xml.newPullParser()): XmltvParseResult {
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(inputStream, "UTF-8")
        val channels = ArrayList<XmltvChannel>()
        val programs = ArrayList<XmltvProgram>()
        var event = parser.eventType
        var chId: String? = null; var chNames: MutableList<String>? = null
        var pCh: String? = null; var pStart = 0L; var pEnd = 0L
        var pTitle = ""; var pDesc = ""; var pIcon: String? = null

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "channel" -> { chId = parser.getAttributeValue(null, "id")?.trim(); chNames = mutableListOf() }
                    "display-name" -> if (chId != null) parser.nextText().trim().takeIf { it.isNotEmpty() }?.let { chNames?.add(it) }
                    "programme" -> {
                        pCh = parser.getAttributeValue(null, "channel")?.trim()
                        pStart = parseXmltvDateEpochMs(parser.getAttributeValue(null, "start")) ?: 0L
                        pEnd = parseXmltvDateEpochMs(parser.getAttributeValue(null, "stop")) ?: (pStart + 3600_000L)
                        pTitle = ""; pDesc = ""; pIcon = null
                    }
                    "title" -> if (pCh != null) pTitle = parser.nextText().trim()
                    "desc" -> if (pCh != null) pDesc = parser.nextText().trim()
                    "icon" -> if (pCh != null) pIcon = parser.getAttributeValue(null, "src")?.trim()
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "channel" -> {
                        if (!chId.isNullOrBlank()) channels.add(XmltvChannel(chId, chNames.orEmpty()))
                        chId = null; chNames = null
                    }
                    "programme" -> {
                        if (!pCh.isNullOrBlank() && pStart > 0L && pEnd >= pStart) {
                            programs.add(XmltvProgram(pCh, pTitle.ifBlank { "Untitled" }, pDesc, pStart, pEnd, pIcon))
                        }
                        pCh = null
                    }
                }
            }
            event = parser.next()
        }
        return XmltvParseResult(channels, programs)
    }

    fun parseXmltvDateEpochMs(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.trim().split(Regex("\\s+"), limit = 2)
        val dtPart = parts[0].padEnd(14, '0').take(14)
        val offset = if (parts.size > 1) {
            val z = parts[1].uppercase()
            if (z == "Z" || z == "UTC" || z == "GMT") ZoneOffset.UTC
            else runCatching { ZoneOffset.of(z) }.getOrDefault(ZoneOffset.UTC)
        } else ZoneOffset.UTC
        return runCatching {
            OffsetDateTime.of(java.time.LocalDateTime.parse(dtPart, basicFormatter), offset).toInstant().toEpochMilli()
        }.getOrNull()
    }
}

object EpgChannelMatcher {
    fun normalize(name: String): String = Formatters.normalizeTitle(name)
        .replace(Regex("\\b(hd|fhd|uhd|4k|sd|hevc|raw|tv)\\b"), "")
        .trim()
        .replace(Regex("\\s+"), " ")

    fun matchChannelId(streamEpgId: String?, streamName: String, availableById: Set<String>, availableByNormalizedName: Map<String, String>): String? {
        if (!streamEpgId.isNullOrBlank() && streamEpgId in availableById) return streamEpgId
        return availableByNormalizedName[normalize(streamName)]
    }
}
