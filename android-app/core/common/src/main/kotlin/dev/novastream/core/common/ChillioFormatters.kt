package dev.novastream.core.common

/**
 * Pure-Kotlin helpers for channel name cleanup, EPG relative timing, and rating labels.
 */
object LiveChannelNameFormatter {
    private val prefixNoiseRegex = Regex("""^(?:VIP|RAW|BACKUP|BK)\s*[:|\-]+\s*""", RegexOption.IGNORE_CASE)
    private val regionPrefixRegex = Regex("""^[A-Z]{2,3}\s*[|:\-]\s*""")
    private val bracketTagRegex = Regex("""[\[(]\s*(?:4K|UHD|FHD|HD|SD|HEVC|H\.?265|H\.?264|50FPS|60FPS|RAW|BACKUP|MULTI(?:\s*SUB)?|VIP)\s*[\])]""", RegexOption.IGNORE_CASE)
    private val pipeTagRegex = Regex("""\s*\|\s*(?:4K|UHD|FHD|HD|SD|HEVC|50FPS|60FPS|RAW|BACKUP|VIP)(?=\s*\||\s*$)""", RegexOption.IGNORE_CASE)
    private val trailingQualityRegex = Regex("""(?:\s+)(?:UHD|FHD|HD|SD|HEVC|50FPS|60FPS)\s*$""", RegexOption.IGNORE_CASE)
    private val multiSpaceRegex = Regex("""\s{2,}""")

    fun format(
        rawName: String,
        cleanupEnabled: Boolean = true,
        keepEmojis: Boolean = false,
    ): String {
        var result = rawName.trim()
        if (result.isEmpty()) return rawName

        if (!keepEmojis) {
            result = stripEmojis(result)
        }

        if (cleanupEnabled) {
            result = result
                .replace(prefixNoiseRegex, "")
                .replace(regionPrefixRegex, "")
                .replace(bracketTagRegex, " ")
                .replace(pipeTagRegex, "")
                .replace(trailingQualityRegex, "")
                .replace('|', ' ')
                .replace(multiSpaceRegex, " ")
                .trim(' ', '-', ':', '|')
        }

        return result.ifBlank { rawName.trim() }
    }

    fun stripEmojis(input: String): String {
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val cp = input.codePointAt(i)
            val charCount = Character.charCount(cp)
            val isEmojiOrSymbol =
                cp in 0x1F000..0x1FAFF || // Emoticons, pictographs, flags, symbols
                    cp in 0x2600..0x27BF || // Misc symbols & dingbats
                    cp in 0xFE00..0xFE0F || // Variation selectors
                    cp == 0x200D || // Zero-width joiner
                    cp in 0x1F1E6..0x1F1FF // Regional indicator flags
            if (!isEmojiOrSymbol) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString().replace(multiSpaceRegex, " ").trim()
    }
}

sealed interface EpgRelativeTime {
    data class Ended(val hours: Long, val minutes: Long) : EpgRelativeTime
    data class LiveNow(val hoursLeft: Long, val minutesLeft: Long) : EpgRelativeTime
    data class Upcoming(val hoursUntil: Long, val minutesUntil: Long) : EpgRelativeTime
}

object EpgRelativeTimeFormatter {
    fun compute(startEpochMs: Long, endEpochMs: Long, nowEpochMs: Long): EpgRelativeTime {
        return when {
            nowEpochMs >= endEpochMs -> {
                val totalMin = ((nowEpochMs - endEpochMs) / 60_000L).coerceAtLeast(1L)
                EpgRelativeTime.Ended(hours = totalMin / 60L, minutes = totalMin % 60L)
            }
            nowEpochMs >= startEpochMs -> {
                val totalMin = ((endEpochMs - nowEpochMs) / 60_000L).coerceAtLeast(1L)
                EpgRelativeTime.LiveNow(hoursLeft = totalMin / 60L, minutesLeft = totalMin % 60L)
            }
            else -> {
                val totalMin = ((startEpochMs - nowEpochMs) / 60_000L).coerceAtLeast(1L)
                EpgRelativeTime.Upcoming(hoursUntil = totalMin / 60L, minutesUntil = totalMin % 60L)
            }
        }
    }

    fun formatEnglish(startEpochMs: Long, endEpochMs: Long, nowEpochMs: Long): String {
        return when (val status = compute(startEpochMs, endEpochMs, nowEpochMs)) {
            is EpgRelativeTime.Ended -> if (status.hours > 0) {
                "Ended ${status.hours} hr ${status.minutes} min ago"
            } else {
                "Ended ${status.minutes} min ago"
            }
            is EpgRelativeTime.LiveNow -> if (status.hoursLeft > 0) {
                "${status.hoursLeft} hr ${status.minutesLeft} min left"
            } else {
                "${status.minutesLeft} min left"
            }
            is EpgRelativeTime.Upcoming -> if (status.hoursUntil > 0) {
                "In ${status.hoursUntil} hr ${status.minutesUntil} min"
            } else {
                "In ${status.minutesUntil} min"
            }
        }
    }
}

object RatingBadgeLabels {
    fun subtitleFor(source: String): String = when (source.lowercase()) {
        "rt", "rotten" -> "Tomatometer®"
        "popcorn_good", "popcorn_bad" -> "Popcornmeter®"
        "metascore" -> "Metascore"
        "imdb" -> "IMDb"
        "tmdb" -> "TMDB Votes"
        else -> source.uppercase()
    }
}
