package dev.novastream.core.common

/**
 * Canonical streaming platform definition used to detect and filter
 * content strictly from the user's own IPTV subscription data.
 * No external API (TMDB/IMDb) or mock content is ever used here.
 */
data class StreamingProviderSpec(
    val id: String,
    val displayName: String,
    val categoryPatterns: List<Regex>,
    val titlePatterns: List<Regex>,
)

data class IptvMediaHint(
    val serverId: Long,
    val itemId: String,
    val name: String,
    val categoryName: String,
)

data class DetectedStreamingProvider(
    val id: String,
    val displayName: String,
    val channelCount: Int = 0,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
) {
    val totalCount: Int get() = channelCount + movieCount + seriesCount
}

/**
 * Normalizes, deduplicates, and matches IPTV categories/channels/movies/series
 * to canonical streaming provider IDs using strict word-boundary rules.
 *
 * Distinct services are never merged (e.g., Hulu != Peacock != Paramount+ != Apple TV+ != Disney+ != Prime Video != Netflix),
 * while known spelling/branding variants of the same platform map to one stable ID (e.g., "HBO Max" / "Max" -> "hbo").
 */
object IptvProviderCatalog {
    val specs: List<StreamingProviderSpec> = listOf(
        StreamingProviderSpec(
            id = "netflix",
            displayName = "Netflix",
            categoryPatterns = listOf(Regex("""\bnetflix\b|\bnf\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bnetflix\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "hulu",
            displayName = "Hulu",
            categoryPatterns = listOf(Regex("""\bhulu\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bhulu\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "peacock",
            displayName = "Peacock",
            categoryPatterns = listOf(Regex("""\bpeacock\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bpeacock\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "paramount",
            displayName = "Paramount+",
            categoryPatterns = listOf(Regex("""\bparamount(?:\s*(?:\+|plus))?\b|\bparamount\+""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bparamount\s*(?:\+|plus)|\bparamount\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "apple",
            displayName = "Apple TV+",
            categoryPatterns = listOf(Regex("""\bapple\s*tv\s*(?:\+|plus)?|\bappletv\s*(?:\+|plus)?""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bapple\s*tv\s*(?:\+|plus)?|\bappletv\s*(?:\+|plus)?""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "hbo",
            displayName = "Max",
            categoryPatterns = listOf(Regex("""\bhbo\s*max\b|\bhbo\b|\bmax\s+originals?\b|\bwarner\s*max\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bhbo\s*max\b|\bhbo\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "disney",
            displayName = "Disney+",
            categoryPatterns = listOf(Regex("""\bdisney\s*(?:\+|plus)?|\bdisneyplus\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bdisney\s*(?:\+|plus)|\bdisneyplus\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "prime",
            displayName = "Prime Video",
            categoryPatterns = listOf(Regex("""\bprime\s*video\b|\bamazon\s*prime\b|\bamazon\s*video\b|\bprime\s*originals?\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bprime\s*video\b|\bamazon\s*prime\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "showtime",
            displayName = "Showtime",
            categoryPatterns = listOf(Regex("""\bshowtime\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bshowtime\b""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "shahid",
            displayName = "Shahid",
            categoryPatterns = listOf(Regex("""\bshahid\b|شاهد""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bshahid\b|شاهد""", RegexOption.IGNORE_CASE)),
        ),
        StreamingProviderSpec(
            id = "watchit",
            displayName = "WatchIt",
            categoryPatterns = listOf(Regex("""\bwatch\s*it\b""", RegexOption.IGNORE_CASE)),
            titlePatterns = listOf(Regex("""\bwatch\s*it\b""", RegexOption.IGNORE_CASE)),
        ),
    )

    private val specsById: Map<String, StreamingProviderSpec> = specs.associateBy { it.id }
    private val separatorRegex = Regex("""[|:\-_/()\[\],.;]+""")
    private val multiSpaceRegex = Regex("""\s{2,}""")

    fun normalizeForMatch(raw: String): String =
        if (raw.isEmpty()) ""
        else multiSpaceRegex.replace(separatorRegex.replace(raw, " "), " ").trim()

    fun findSpec(providerId: String): StreamingProviderSpec? =
        specsById[providerId.trim().lowercase()]

    fun matchesProvider(
        providerId: String,
        itemName: String,
        categoryName: String,
    ): Boolean {
        val spec = findSpec(providerId) ?: return false
        return matchesSpec(spec, itemName, categoryName)
    }

    private fun matchesSpec(
        spec: StreamingProviderSpec,
        itemName: String,
        categoryName: String,
    ): Boolean {
        val normCat = normalizeForMatch(categoryName)
        if (normCat.isNotEmpty() && spec.categoryPatterns.any { it.containsMatchIn(normCat) }) {
            return true
        }
        val normTitle = normalizeForMatch(itemName)
        if (normTitle.isNotEmpty() && spec.titlePatterns.any { it.containsMatchIn(normTitle) }) {
            return true
        }
        return false
    }

    fun detectProviders(
        channels: List<IptvMediaHint>,
        movies: List<IptvMediaHint>,
        series: List<IptvMediaHint>,
    ): List<DetectedStreamingProvider> {
        val channelCounts = HashMap<String, Int>()
        val movieCounts = HashMap<String, Int>()
        val seriesCounts = HashMap<String, Int>()

        val catCache = HashMap<String, List<String>>()
        fun matchedIdsFor(itemName: String, categoryName: String): List<String> {
            val normCat = normalizeForMatch(categoryName)
            val catHits = catCache.getOrPut(normCat) {
                if (normCat.isEmpty()) {
                    emptyList()
                } else {
                    specs.filter { s -> s.categoryPatterns.any { it.containsMatchIn(normCat) } }.map { it.id }
                }
            }
            if (catHits.isNotEmpty()) return catHits
            val normTitle = normalizeForMatch(itemName)
            if (normTitle.isEmpty()) return emptyList()
            return specs.filter { s -> s.titlePatterns.any { it.containsMatchIn(normTitle) } }.map { it.id }
        }

        for (ch in channels) {
            for (pid in matchedIdsFor(ch.name, ch.categoryName)) {
                channelCounts[pid] = (channelCounts[pid] ?: 0) + 1
            }
        }
        for (m in movies) {
            for (pid in matchedIdsFor(m.name, m.categoryName)) {
                movieCounts[pid] = (movieCounts[pid] ?: 0) + 1
            }
        }
        for (sr in series) {
            for (pid in matchedIdsFor(sr.name, sr.categoryName)) {
                seriesCounts[pid] = (seriesCounts[pid] ?: 0) + 1
            }
        }

        return specs.mapNotNull { spec ->
            val ch = channelCounts[spec.id] ?: 0
            val mv = movieCounts[spec.id] ?: 0
            val sr = seriesCounts[spec.id] ?: 0
            if (ch + mv + sr > 0) {
                DetectedStreamingProvider(
                    id = spec.id,
                    displayName = spec.displayName,
                    channelCount = ch,
                    movieCount = mv,
                    seriesCount = sr,
                )
            } else {
                null
            }
        }
    }
}
