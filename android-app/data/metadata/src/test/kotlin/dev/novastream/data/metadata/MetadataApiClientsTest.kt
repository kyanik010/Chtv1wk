package dev.novastream.data.metadata

import dev.novastream.core.model.Account
import dev.novastream.core.model.AccountType
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.Profile
import dev.novastream.core.model.WatchState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MetadataApiClientsTest {
    @Test
    fun parseTmdbDetails_extractsCreditsTrailersSimilarAndImdb() {
        val sample = """
        {
          "id": 603,
          "imdb_id": "tt0133093",
          "overview": "A computer hacker learns about reality.",
          "backdrop_path": "/back.jpg",
          "poster_path": "/post.jpg",
          "runtime": 136,
          "vote_average": 8.7,
          "genres": [{"id": 28, "name": "Action"}],
          "credits": {
            "crew": [{"name": "Lana Wachowski", "job": "Director"}],
            "cast": [{"id": 6384, "name": "Keanu Reeves", "character": "Neo", "profile_path": "/neo.jpg"}]
          },
          "videos": {
            "results": [{"key": "vKQi3bBA1y8", "name": "Official Trailer", "site": "YouTube", "type": "Trailer"}]
          },
          "similar": {
            "results": [{"id": 604, "title": "The Matrix Reloaded", "release_date": "2003-05-15", "poster_path": "/m2.jpg", "vote_average": 7.0}]
          }
        }
        """.trimIndent()
        val d = MetadataJsonParsers.parseTmdbDetails(sample, isSeries = false)
        assertEquals(603, d.tmdbId)
        assertEquals("tt0133093", d.imdbId)
        assertEquals(136, d.runtimeMinutes)
        assertEquals(listOf("Action"), d.genres)
        assertEquals(listOf("Lana Wachowski"), d.directors)
        assertEquals("Keanu Reeves", d.cast.first().name)
        assertEquals("https://www.youtube.com/watch?v=vKQi3bBA1y8", d.trailers.first().url)
        assertEquals(604, d.similar.first().tmdbId)
    }

    @Test
    fun parseMdbListRatings_mapsAllSourcesToBadgeKeys() {
        val sample = """
        {
          "ratings": [
            {"source": "imdb", "value": 8.7},
            {"source": "metacritic", "value": 73},
            {"source": "tomatoes", "value": 83},
            {"source": "tomatoesaudience", "value": 55}
          ]
        }
        """.trimIndent()
        val ratings = MetadataJsonParsers.parseMdbListRatings(sample)
        assertEquals("imdb", ratings[0].source)
        assertEquals("metascore", ratings[1].source)
        assertEquals("rt", ratings[2].source)
        assertEquals("popcorn_bad", ratings[3].source)
    }

    @Test
    fun parseOpenSubtitlesSearch_extractsFileIdAndLanguage() {
        val sample = """
        {
          "data": [{
            "attributes": {
              "language": "ar",
              "release": "Matrix.1080p",
              "download_count": 420,
              "hearing_impaired": false,
              "files": [{"file_id": 98765, "file_name": "matrix.ar.srt"}]
            }
          }]
        }
        """.trimIndent()
        val list = MetadataJsonParsers.parseOpenSubtitlesSearch(sample)
        assertEquals(1, list.size)
        assertEquals(98765L, list[0].fileId)
        assertEquals("ar", list[0].language)
    }

    @Test
    fun parseTraktDeviceCode_andToken_work() {
        val dc = MetadataJsonParsers.parseTraktDeviceCode(
            """{"device_code":"abc","user_code":"1234-ABCD","verification_url":"https://trakt.tv/activate","expires_in":600,"interval":5}""",
        )
        assertEquals("1234-ABCD", dc.userCode)
        val tk = MetadataJsonParsers.parseTraktToken(
            """{"access_token":"tok","refresh_token":"ref","expires_in":7776000,"created_at":1700000000}""",
        )
        assertEquals("tok", tk.accessToken)
    }

    @Test
    fun backupPayloadV2_preservesProfilesAccountsAndWatchStates() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val payload = BackupPayload(
            version = 2,
            preferences = AppPreferences(mdbListEnabled = true),
            accountTemplates = listOf(Account("a1", "Home IPTV", AccountType.M3U_URL, "https://example.com/list.m3u")),
            profiles = listOf(Profile("p1", "Main", avatarKey = "orbit")),
            watchStates = listOf(WatchState("p1", "movie_1_10", MediaItemType.MOVIE, "Matrix", null, "https://example.com/1.mp4", 12000L, 60000L, 1700000000L, isCompleted = false)),
        )
        val encoded = json.encodeToString(payload)
        val decoded = json.decodeFromString<BackupPayload>(encoded)
        assertEquals(2, decoded.version)
        assertEquals(1, decoded.profiles.size)
        assertEquals("p1", decoded.profiles[0].id)
        assertEquals(1, decoded.accountTemplates.size)
        assertEquals(1, decoded.watchStates.size)
        assertTrue(decoded.preferences.mdbListEnabled)
        assertNotNull(decoded.watchStates[0].itemKey)
    }
}
