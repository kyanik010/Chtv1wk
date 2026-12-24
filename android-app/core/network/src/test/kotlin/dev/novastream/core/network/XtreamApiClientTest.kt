package dev.novastream.core.network

import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class XtreamApiClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: XtreamApiClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = XtreamApiClient(OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun authenticateAndBuildUrls_succeedWithExpectedPaths() {
        server.enqueue(
            MockResponse().setBody(
                """{"user_info":{"username":"demo","status":"Active","auth":1,"exp_date":"1893456000","active_cons":"1","max_connections":"2"},"server_info":{"url":"example.com","port":"8080"}}""",
            ),
        )
        val baseUrl = server.url("/").toString().trimEnd('/')
        val auth = client.authenticate(baseUrl, "demo", "secret")
        assertEquals("Active", auth.userInfo?.status)
        assertEquals(1, auth.userInfo?.auth)
        assertEquals("2", auth.userInfo?.maxConnections)

        val request = server.takeRequest()
        assertTrue(request.path!!.contains("player_api.php"))
        assertTrue(request.path!!.contains("username=demo"))
        assertTrue(request.path!!.contains("password=secret"))

        assertEquals("$baseUrl/live/demo/secret/101.m3u8", client.buildLiveStreamUrl(baseUrl, "demo", "secret", 101))
        assertEquals("$baseUrl/movie/demo/secret/202.mkv", client.buildMovieStreamUrl(baseUrl, "demo", "secret", 202, "mkv"))
        assertEquals("$baseUrl/series/demo/secret/ep9.mp4", client.buildEpisodeStreamUrl(baseUrl, "demo", "secret", "ep9", "mp4"))
        assertTrue(client.buildXmltvUrl(baseUrl, "demo", "secret").contains("/xmltv.php"))
    }

    @Test
    fun getSeriesEpisodes_parsesSeasonsInSortedOrder() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "episodes": {
                    "2": [{"id":"201","episode_num":1,"title":"S2E1","container_extension":"mkv","info":{"plot":"Second","duration_secs":"2700"}}],
                    "1": [
                      {"id":"102","episode_num":2,"title":"S1E2","container_extension":"mp4"},
                      {"id":"101","episode_num":1,"title":"S1E1","container_extension":"mp4","info":{"plot":"Pilot","duration_secs":"3000"}}
                    ]
                  }
                }
                """.trimIndent(),
            ),
        )
        val baseUrl = server.url("/").toString().trimEnd('/')
        val episodes = client.getSeriesEpisodes(baseUrl, "u", "p", "55")
        assertEquals(listOf("101", "102", "201"), episodes.map { it.id })
        assertEquals(50, episodes[0].runtimeMinutes)
        assertEquals("Pilot", episodes[0].plot)
        assertEquals(45, episodes[2].runtimeMinutes)
    }
}
