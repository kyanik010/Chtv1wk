package dev.novastream.core.network

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

enum class M3uEntryType { LIVE, MOVIE }

data class M3uEntry(
    val name: String, val url: String, val groupTitle: String, val tvgId: String?,
    val tvgName: String?, val tvgLogo: String?, val catchupHours: Int,
    val is4k: Boolean, val isAdult: Boolean, val index: Int,
    val entryType: M3uEntryType = M3uEntryType.LIVE,
)

data class M3uParseStats(val totalParsed: Int, val skippedInvalid: Int, val epgUrl: String?)

object M3uStreamingParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val adultRegex = Regex("""(?i)\b(adult|xxx|18\+|nsfw|porn)\b""")
    private val fourKRegex = Regex("""(?i)\b(4k|uhd|2160p|hdr10|dolby\s*vision)\b""")
    private val movieGroupRegex = Regex("""(?i)\b(movies?|films?|vod|cinema|أفلام|افلام)\b""")
    private val movieExtRegex = Regex("""(?i)\.(mp4|mkv|avi|mov|webm|m4v)(\?.*)?$""")

    fun parse(inputStream: InputStream, batchSize: Int = 500, onBatch: suspend (List<M3uEntry>) -> Unit = {}): M3uParseStats {
        val buffer = ArrayList<M3uEntry>(batchSize)
        val scratchAttrs = HashMap<String, String>(8)
        var skipped = 0; var total = 0; var epgUrl: String? = null
        var pendingExtInf: String? = null; var pendingGroup: String? = null
        BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8), 64 * 1024).use { reader ->
            var line: String? = reader.readLine()
            while (line != null) {
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> Unit
                    trimmed[0] == '#' -> when {
                        trimmed.startsWith("#EXTINF:", ignoreCase = true) -> pendingExtInf = trimmed
                        trimmed.startsWith("#EXTGRP:", ignoreCase = true) -> pendingGroup = trimmed.substringAfter(":").trim()
                        trimmed.startsWith("#EXTM3U", ignoreCase = true) -> {
                            parseAttrsInto(trimmed, scratchAttrs)
                            epgUrl = scratchAttrs["url-tvg"] ?: scratchAttrs["x-tvg-url"]
                        }
                    }
                    isSupportedStreamUrl(trimmed) -> {
                        val entry = buildEntry(pendingExtInf, pendingGroup, trimmed, total, scratchAttrs)
                        if (entry != null) {
                            buffer.add(entry); total++
                            if (buffer.size >= batchSize) {
                                kotlinx.coroutines.runBlocking { onBatch(buffer) }
                                buffer.clear()
                            }
                        } else skipped++
                        pendingExtInf = null; pendingGroup = null
                    }
                    else -> { skipped++; pendingExtInf = null; pendingGroup = null }
                }
                line = reader.readLine()
            }
        }
        if (buffer.isNotEmpty()) {
            kotlinx.coroutines.runBlocking { onBatch(buffer) }
            buffer.clear()
        }
        return M3uParseStats(total, skipped, epgUrl)
    }

    fun parseToList(inputStream: InputStream): Pair<List<M3uEntry>, M3uParseStats> {
        val out = ArrayList<M3uEntry>()
        return out to parse(inputStream, batchSize = 1000) { out.addAll(it) }
    }

    private fun parseAttrsInto(header: String, target: HashMap<String, String>) {
        target.clear()
        var match = attrRegex.find(header)
        while (match != null) {
            val k = match.groupValues[1]
            val lowerKey = if (k.any { it.isUpperCase() }) k.lowercase() else k
            target[lowerKey] = match.groupValues[2].trim()
            match = match.next()
        }
    }

    private fun buildEntry(extInf: String?, fallbackGroup: String?, url: String, index: Int, attrs: HashMap<String, String>): M3uEntry? {
        if (extInf != null) parseAttrsInto(extInf, attrs) else attrs.clear()
        val displayTitle = extInf?.substringAfterLast(",", "")?.trim().orEmpty()
        val tvgName = attrs["tvg-name"]?.takeIf { it.isNotBlank() }
        val finalName = displayTitle.ifBlank { tvgName ?: url.substringAfterLast("/").ifBlank { "Channel ${index + 1}" } }
        val group = attrs["group-title"]?.takeIf { it.isNotBlank() } ?: fallbackGroup?.takeIf { it.isNotBlank() } ?: "Uncategorized"
        val catchupHours = attrs["catchup-days"]?.toIntOrNull()?.times(24) ?: attrs["catchup-hours"]?.toIntOrNull() ?: 0
        val combined = "$finalName $group"
        return M3uEntry(
            name = finalName, url = url, groupTitle = group,
            tvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }, tvgName = tvgName,
            tvgLogo = attrs["tvg-logo"]?.takeIf { it.startsWith("http://") || it.startsWith("https://") },
            catchupHours = catchupHours.coerceAtLeast(0),
            is4k = fourKRegex.containsMatchIn(combined), isAdult = adultRegex.containsMatchIn(combined), index = index,
            entryType = if (isMovieEntry(url, group)) M3uEntryType.MOVIE else M3uEntryType.LIVE,
        )
    }

    private fun isMovieEntry(url: String, group: String): Boolean {
        val lower = url.lowercase()
        if (lower.contains("/movie/") || lower.contains("/vod/")) return true
        if (movieExtRegex.containsMatchIn(lower)) return true
        return movieGroupRegex.containsMatchIn(group) && !lower.endsWith(".m3u8") && !lower.endsWith(".ts")
    }

    private fun isSupportedStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("rtsp://") ||
            lower.startsWith("rtmp://") || lower.startsWith("udp://") || lower.startsWith("rtp://")
    }
}
