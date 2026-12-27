package dev.novastream.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvProviderCatalogTest {
    @Test
    fun deduplicatesCaseVariantsAndUnifiesHboMaxWithMax() {
        val detected = IptvProviderCatalog.detectProviders(
            channels = listOf(
                IptvMediaHint(1L, "1", "HBO Max HD", "US | Entertainment"),
                IptvMediaHint(1L, "2", "Hulu Live 1", "hulu"),
                IptvMediaHint(1L, "3", "Peacock Sports", "PEACOCK"),
            ),
            movies = listOf(
                IptvMediaHint(1L, "10", "Movie A", "NETFLIX MOVIES"),
                IptvMediaHint(1L, "11", "Movie B", "netflix 4k"),
                IptvMediaHint(1L, "12", "Movie C", "Prime Video"),
                IptvMediaHint(1L, "13", "Movie D", "Disney+"),
                IptvMediaHint(1L, "14", "Movie E", "Apple TV+"),
                IptvMediaHint(1L, "15", "Movie F", "Paramount+"),
            ),
            series = listOf(
                IptvMediaHint(1L, "20", "Series A", "Max Originals"),
            ),
        )
        val ids = detected.map { it.id }
        assertEquals(ids.distinct(), ids) // zero duplicates
        assertEquals(8, detected.size)
        val netflix = detected.first { it.id == "netflix" }
        assertEquals(2, netflix.movieCount)
        assertEquals(0, netflix.channelCount)
        val max = detected.first { it.id == "hbo" }
        assertEquals(1, max.channelCount)
        assertEquals(1, max.seriesCount)
    }

    @Test
    fun neverMatchesUnrelatedPlatformContentOrLooseWords() {
        assertTrue(IptvProviderCatalog.matchesProvider("netflix", "Random Title", "AR | Netflix Movies"))
        assertFalse(IptvProviderCatalog.matchesProvider("netflix", "The Maximum Force", "Action Movies"))
        assertFalse(IptvProviderCatalog.matchesProvider("hbo", "Maximum Risk", "Action Movies"))
        assertFalse(IptvProviderCatalog.matchesProvider("prime", "Prime Time News", "News"))
        assertFalse(IptvProviderCatalog.matchesProvider("apple", "The Apple Orchard", "Drama"))
        assertFalse(IptvProviderCatalog.matchesProvider("disney", "Netflix Originals", "Netflix"))
    }

    @Test
    fun returnsEmptyWhenSubscriptionHasNoRecognizedPlatforms() {
        val detected = IptvProviderCatalog.detectProviders(
            channels = listOf(IptvMediaHint(1L, "1", "Local News 1", "News")),
            movies = listOf(IptvMediaHint(1L, "2", "Classic Film", "Drama")),
            series = emptyList(),
        )
        assertTrue(detected.isEmpty())
    }
}
