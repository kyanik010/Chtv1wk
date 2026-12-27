package dev.novastream.core.network

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import java.io.BufferedInputStream
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient

@Serializable data class XtreamAuthResponse(@SerialName("user_info") val userInfo: XtreamUserInfo? = null, @SerialName("server_info") val serverInfo: XtreamServerInfo? = null)
@Serializable data class XtreamUserInfo(val username: String? = null, val status: String? = null, val auth: Int = 0, @SerialName("exp_date") val expDate: String? = null, @SerialName("active_cons") val activeConnections: String? = null, @SerialName("max_connections") val maxConnections: String? = null)
@Serializable data class XtreamServerInfo(val url: String? = null, val port: String? = null, @SerialName("server_protocol") val serverProtocol: String? = null)
@Serializable data class XtreamCategoryDto(@SerialName("category_id") val categoryId: String = "", @SerialName("category_name") val categoryName: String = "")
@Serializable data class XtreamLiveStreamDto(val num: Int = 0, val name: String = "", @SerialName("stream_id") val streamId: Int = 0, @SerialName("stream_icon") val streamIcon: String? = null, @SerialName("epg_channel_id") val epgChannelId: String? = null, val added: String? = null, @SerialName("category_id") val categoryId: String? = null, @SerialName("tv_archive") val tvArchive: Int = 0, @SerialName("tv_archive_duration") val tvArchiveDuration: Int = 0)
@Serializable data class XtreamVodStreamDto(val num: Int = 0, val name: String = "", @SerialName("stream_id") val streamId: Int = 0, @SerialName("stream_icon") val streamIcon: String? = null, val rating: String? = null, val added: String? = null, @SerialName("category_id") val categoryId: String? = null, @SerialName("container_extension") val containerExtension: String? = "mp4")
@Serializable data class XtreamSeriesDto(val num: Int = 0, val name: String = "", @SerialName("series_id") val seriesId: Int = 0, val cover: String? = null, val plot: String? = null, val genre: String? = null, val releaseDate: String? = null, @SerialName("last_modified") val lastModified: String? = null, val rating: String? = null, @SerialName("category_id") val categoryId: String? = null)
data class XtreamEpisodeDto(val id: String, val seasonNumber: Int, val episodeNumber: Int, val title: String, val containerExtension: String, val plot: String = "", val stillUrl: String? = null, val runtimeMinutes: Int? = null)

class XtreamApiClient(private val client: OkHttpClient, private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }) {
    private fun baseUrl(serverUrl: String): String = serverUrl.trim().trimEnd('/')
    private fun apiUrl(serverUrl: String, username: String, password: String, action: String? = null, extra: Map<String, String> = emptyMap()): String {
        val url = "${baseUrl(serverUrl)}/player_api.php".toHttpUrlOrNull() ?: throw IllegalArgumentException("Invalid Xtream server URL")
        val builder = url.newBuilder().addQueryParameter("username", username).addQueryParameter("password", password)
        if (action != null) builder.addQueryParameter("action", action)
        extra.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    fun buildLiveStreamUrl(serverUrl: String, username: String, password: String, streamId: Int, ext: String = "m3u8"): String = "${baseUrl(serverUrl)}/live/$username/$password/$streamId.$ext"
    fun buildMovieStreamUrl(serverUrl: String, username: String, password: String, streamId: Int, ext: String = "mp4"): String = "${baseUrl(serverUrl)}/movie/$username/$password/$streamId.$ext"
    fun buildEpisodeStreamUrl(serverUrl: String, username: String, password: String, episodeId: String, ext: String = "mp4"): String = "${baseUrl(serverUrl)}/series/$username/$password/$episodeId.$ext"
    fun buildXmltvUrl(serverUrl: String, username: String, password: String): String {
        val url = "${baseUrl(serverUrl)}/xmltv.php".toHttpUrlOrNull() ?: throw IllegalArgumentException("Invalid Xtream server URL")
        return url.newBuilder().addQueryParameter("username", username).addQueryParameter("password", password).build().toString()
    }

    fun authenticate(serverUrl: String, username: String, password: String, userAgent: String? = null): XtreamAuthResponse =
        HttpClientFactory.streamGet(client, apiUrl(serverUrl, username, password), userAgent) { s -> json.decodeFromString(s.bufferedReader(Charsets.UTF_8).use { it.readText() }) }

    fun getLiveCategories(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamCategoryDto> = fetchList(apiUrl(serverUrl, username, password, "get_live_categories"), userAgent)
    fun getLiveStreams(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamLiveStreamDto> = fetchList(apiUrl(serverUrl, username, password, "get_live_streams"), userAgent)
    fun getVodCategories(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamCategoryDto> = fetchList(apiUrl(serverUrl, username, password, "get_vod_categories"), userAgent)
    fun getVodStreams(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamVodStreamDto> = fetchList(apiUrl(serverUrl, username, password, "get_vod_streams"), userAgent)
    fun getSeriesCategories(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamCategoryDto> = fetchList(apiUrl(serverUrl, username, password, "get_series_categories"), userAgent)
    fun getSeries(serverUrl: String, username: String, password: String, userAgent: String? = null): List<XtreamSeriesDto> = fetchList(apiUrl(serverUrl, username, password, "get_series"), userAgent)

    fun getSeriesEpisodes(serverUrl: String, username: String, password: String, seriesId: String, userAgent: String? = null): List<XtreamEpisodeDto> {
        val url = apiUrl(serverUrl, username, password, "get_series_info", mapOf("series_id" to seriesId))
        return HttpClientFactory.streamGet(client, url, userAgent) { stream ->
            val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = runCatching { json.decodeFromString<JsonObject>(raw) }.getOrNull() ?: return@streamGet emptyList()
            val episodesNode = root["episodes"] as? JsonObject ?: return@streamGet emptyList()
            val results = mutableListOf<XtreamEpisodeDto>()
            episodesNode.entries.forEach { (seasonKey, value) ->
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                runCatching { value.jsonArray }.getOrNull()?.forEach { elem ->
                    val obj = runCatching { elem.jsonObject }.getOrNull() ?: return@forEach
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@forEach
                    val epNum = obj["episode_num"]?.jsonPrimitive?.content?.toIntOrNull() ?: 1
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty().ifBlank { "Episode $epNum" }
                    val ext = obj["container_extension"]?.jsonPrimitive?.content.orEmpty().ifBlank { "mp4" }
                    val info = obj["info"] as? JsonObject
                    results += XtreamEpisodeDto(
                        id = id, seasonNumber = seasonNum, episodeNumber = epNum, title = title, containerExtension = ext,
                        plot = info?.get("plot")?.jsonPrimitive?.content.orEmpty(),
                        stillUrl = info?.get("movie_image")?.jsonPrimitive?.content,
                        runtimeMinutes = info?.get("duration_secs")?.jsonPrimitive?.content?.toIntOrNull()?.div(60),
                    )
                }
            }
            results.sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private inline fun <reified T> fetchList(url: String, userAgent: String?): List<T> =
        HttpClientFactory.streamGet(client, url, userAgent) { stream ->
            val buffered = BufferedInputStream(stream, 64 * 1024)
            buffered.mark(1024)
            var b = buffered.read()
            while (b != -1 && (b == ' '.code || b == '\t'.code || b == '\r'.code || b == '\n'.code)) {
                b = buffered.read()
            }
            if (b == -1 || b != '['.code) {
                emptyList()
            } else {
                buffered.reset()
                json.decodeFromStream<List<T>>(buffered)
            }
        }
}
