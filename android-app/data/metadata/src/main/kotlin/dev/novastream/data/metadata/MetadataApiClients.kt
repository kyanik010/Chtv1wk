package dev.novastream.data.metadata

import kotlinx.serialization.Serializable
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

private const val TMDB_BASE = "https://api.themoviedb.org/3"
private const val TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p"
private const val MDBLIST_BASE = "https://api.mdblist.com"
private const val OPENSUBTITLES_BASE = "https://api.opensubtitles.com/api/v1"
private const val TRAKT_BASE = "https://api.trakt.tv"
private const val PUTIO_BASE = "https://api.put.io/v2"
const val PUTIO_LINK_URL_PREFIX = "https://put.io/link?code="
private const val CLIENT_USER_AGENT = "Chillio/1.4.0 (Android)"

@Serializable
data class CastMember(
    val id: Int,
    val name: String,
    val character: String = "",
    val profileUrl: String? = null,
)

@Serializable
data class TrailerItem(
    val key: String,
    val name: String,
    val site: String = "YouTube",
    val url: String,
)

@Serializable
data class SimilarTitle(
    val tmdbId: Int,
    val title: String,
    val posterUrl: String? = null,
    val year: String = "",
    val rating: Double? = null,
)

@Serializable
data class ExternalRating(
    val source: String, // "imdb", "tmdb", "rt", "rotten", "popcorn_good", "popcorn_bad", "metascore"
    val scoreText: String,
    val rawValue: Double = 0.0,
)

@Serializable
data class EnrichedMediaDetails(
    val tmdbId: Int? = null,
    val imdbId: String? = null,
    val overview: String? = null,
    val backdropUrl: String? = null,
    val posterUrl: String? = null,
    val runtimeMinutes: Int? = null,
    val genres: List<String> = emptyList(),
    val directors: List<String> = emptyList(),
    val cast: List<CastMember> = emptyList(),
    val trailers: List<TrailerItem> = emptyList(),
    val similar: List<SimilarTitle> = emptyList(),
    val ratings: List<ExternalRating> = emptyList(),
)

@Serializable
data class OnlineSubtitleResult(
    val fileId: Long,
    val fileName: String,
    val language: String,
    val releaseName: String = "",
    val downloadCount: Int = 0,
    val hearingImpaired: Boolean = false,
)

@Serializable
data class TraktDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUrl: String,
    val expiresInSec: Int,
    val intervalSec: Int,
)

@Serializable
data class TraktToken(
    val accessToken: String,
    val refreshToken: String = "",
    val expiresInSec: Long = 0L,
    val createdAtSec: Long = 0L,
)


@Serializable
data class TmdbCollection(
    val id: Int,
    val name: String,
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val parts: List<SimilarTitle> = emptyList(),
)

@Serializable
data class OpenSubtitlesLanguage(
    val code: String,
    val name: String,
)

@Serializable
data class PutIoOobCode(
    val code: String,
    val verificationUrl: String,
)

@Serializable
data class PutIoAccountInfo(
    val username: String,
    val email: String = "",
    val diskSizeBytes: Long = 0L,
    val diskUsedBytes: Long = 0L,
)

@Serializable
data class PutIoFileItem(
    val id: Long,
    val name: String,
    val contentType: String = "",
    val sizeBytes: Long = 0L,
    val isFolder: Boolean = false,
    val parentId: Long = 0L,
    val screenshotUrl: String? = null,
)

/**
 * Pure-Kotlin parsers separated for deterministic unit testing with MockWebServer / raw JSON.
 */
object MetadataJsonParsers {
    fun parseTmdbDetails(jsonText: String, isSeries: Boolean): EnrichedMediaDetails {
        val obj = JSONObject(jsonText)
        val tmdbId = obj.optInt("id", 0).takeIf { it > 0 }
        val overview = obj.optString("overview").takeIf { it.isNotBlank() }
        val backdrop = obj.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
            ?.let { "$TMDB_IMAGE_BASE/w780$it" }
        val poster = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
            ?.let { "$TMDB_IMAGE_BASE/w500$it" }
        val runtime = if (isSeries) {
            obj.optJSONArray("episode_run_time")?.optInt(0, 0)?.takeIf { it > 0 }
        } else {
            obj.optInt("runtime", 0).takeIf { it > 0 }
        }
        val imdbId = obj.optString("imdb_id").takeIf { it.isNotBlank() && it != "null" }
            ?: obj.optJSONObject("external_ids")?.optString("imdb_id")?.takeIf { it.isNotBlank() && it != "null" }

        val genres = mutableListOf<String>()
        obj.optJSONArray("genres")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { genres.add(it) }
            }
        }

        val ratings = mutableListOf<ExternalRating>()
        val voteAvg = obj.optDouble("vote_average", 0.0)
        if (voteAvg > 0.0) {
            ratings.add(ExternalRating("tmdb", String.format(java.util.Locale.US, "%.1f", voteAvg), voteAvg))
        }

        val credits = obj.optJSONObject("credits")
        val directors = mutableListOf<String>()
        credits?.optJSONArray("crew")?.let { crew ->
            for (i in 0 until crew.length()) {
                val c = crew.optJSONObject(i) ?: continue
                val job = c.optString("job")
                if (job.equals("Director", ignoreCase = true) || job.equals("Creator", ignoreCase = true)) {
                    c.optString("name").takeIf { it.isNotBlank() && it !in directors }?.let { directors.add(it) }
                }
            }
        }
        if (isSeries && directors.isEmpty()) {
            obj.optJSONArray("created_by")?.let { created ->
                for (i in 0 until created.length()) {
                    created.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }?.let { directors.add(it) }
                }
            }
        }

        val cast = mutableListOf<CastMember>()
        credits?.optJSONArray("cast")?.let { arr ->
            val max = minOf(arr.length(), 12)
            for (i in 0 until max) {
                val c = arr.optJSONObject(i) ?: continue
                val name = c.optString("name").takeIf { it.isNotBlank() } ?: continue
                val profile = c.optString("profile_path").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { "$TMDB_IMAGE_BASE/w185$it" }
                cast.add(
                    CastMember(
                        id = c.optInt("id", i),
                        name = name,
                        character = c.optString("character"),
                        profileUrl = profile,
                    ),
                )
            }
        }

        val trailers = mutableListOf<TrailerItem>()
        obj.optJSONObject("videos")?.optJSONArray("results")?.let { arr ->
            for (i in 0 until arr.length()) {
                val v = arr.optJSONObject(i) ?: continue
                val site = v.optString("site")
                val type = v.optString("type")
                val key = v.optString("key").takeIf { it.isNotBlank() } ?: continue
                if (site.equals("YouTube", ignoreCase = true) && (type.equals("Trailer", true) || type.equals("Teaser", true))) {
                    trailers.add(
                        TrailerItem(
                            key = key,
                            name = v.optString("name").ifBlank { "Trailer" },
                            site = site,
                            url = "https://www.youtube.com/watch?v=$key",
                        ),
                    )
                }
            }
        }

        val similar = mutableListOf<SimilarTitle>()
        obj.optJSONObject("similar")?.optJSONArray("results")?.let { arr ->
            val max = minOf(arr.length(), 10)
            for (i in 0 until max) {
                val s = arr.optJSONObject(i) ?: continue
                val sid = s.optInt("id", 0).takeIf { it > 0 } ?: continue
                val title = s.optString(if (isSeries) "name" else "title").takeIf { it.isNotBlank() } ?: continue
                val dateStr = s.optString(if (isSeries) "first_air_date" else "release_date")
                val sp = s.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { "$TMDB_IMAGE_BASE/w500$it" }
                val r = s.optDouble("vote_average", 0.0).takeIf { it > 0.0 }
                similar.add(SimilarTitle(sid, title, sp, dateStr.take(4), r))
            }
        }

        return EnrichedMediaDetails(
            tmdbId = tmdbId,
            imdbId = imdbId,
            overview = overview,
            backdropUrl = backdrop,
            posterUrl = poster,
            runtimeMinutes = runtime,
            genres = genres,
            directors = directors,
            cast = cast,
            trailers = trailers,
            similar = similar,
            ratings = ratings,
        )
    }

    fun parseTmdbSearchFirstId(jsonText: String): Int? {
        val results = JSONObject(jsonText).optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        return results.optJSONObject(0)?.optInt("id", 0)?.takeIf { it > 0 }
    }

    fun parseMdbListRatings(jsonText: String): List<ExternalRating> {
        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("ratings") ?: return emptyList()
        val out = mutableListOf<ExternalRating>()
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val src = r.optString("source").lowercase()
            val value = r.optDouble("value", -1.0)
            if (value <= 0.0) continue
            when {
                src == "imdb" -> out.add(ExternalRating("imdb", String.format(java.util.Locale.US, "%.1f", value), value))
                src == "tmdb" -> out.add(ExternalRating("tmdb", "${value.toInt()}%", value))
                src == "metacritic" -> out.add(ExternalRating("metascore", value.toInt().toString(), value))
                src == "tomatoes" -> {
                    val iconKey = if (value >= 60.0) "rt" else "rotten"
                    out.add(ExternalRating(iconKey, "${value.toInt()}%", value))
                }
                src == "tomatoesaudience" || src == "popcornmeter" -> {
                    val iconKey = if (value >= 60.0) "popcorn_good" else "popcorn_bad"
                    out.add(ExternalRating(iconKey, "${value.toInt()}%", value))
                }
            }
        }
        return out
    }

    fun parseOpenSubtitlesSearch(jsonText: String): List<OnlineSubtitleResult> {
        val data = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<OnlineSubtitleResult>()
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val attrs = item.optJSONObject("attributes") ?: continue
            val files = attrs.optJSONArray("files") ?: continue
            if (files.length() == 0) continue
            val firstFile = files.optJSONObject(0) ?: continue
            val fileId = firstFile.optLong("file_id", 0L)
            if (fileId <= 0L) continue
            out.add(
                OnlineSubtitleResult(
                    fileId = fileId,
                    fileName = firstFile.optString("file_name").ifBlank { "subtitle_$fileId.srt" },
                    language = attrs.optString("language").ifBlank { "en" },
                    releaseName = attrs.optString("release"),
                    downloadCount = attrs.optInt("download_count", 0),
                    hearingImpaired = attrs.optBoolean("hearing_impaired", false),
                ),
            )
        }
        return out
    }

    fun parseTraktDeviceCode(jsonText: String): TraktDeviceCode {
        val obj = JSONObject(jsonText)
        return TraktDeviceCode(
            deviceCode = obj.getString("device_code"),
            userCode = obj.getString("user_code"),
            verificationUrl = obj.getString("verification_url"),
            expiresInSec = obj.optInt("expires_in", 600),
            intervalSec = obj.optInt("interval", 5),
        )
    }

    fun parseTmdbCollection(jsonText: String): TmdbCollection {
        val obj = JSONObject(jsonText)
        val id = obj.optInt("id", 0)
        val name = obj.optString("name")
        val overview = obj.optString("overview")
        val poster = obj.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
            ?.let { "$TMDB_IMAGE_BASE/w500$it" }
        val backdrop = obj.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }
            ?.let { "$TMDB_IMAGE_BASE/w780$it" }
        val parts = mutableListOf<SimilarTitle>()
        obj.optJSONArray("parts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val pid = p.optInt("id", 0).takeIf { it > 0 } ?: continue
                val title = p.optString("title").ifBlank { p.optString("name") }
                if (title.isBlank()) continue
                val pPoster = p.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }
                    ?.let { "$TMDB_IMAGE_BASE/w342$it" }
                val date = p.optString("release_date").ifBlank { p.optString("first_air_date") }
                val vote = p.optDouble("vote_average", 0.0).takeIf { it > 0.0 }
                parts.add(SimilarTitle(pid, title, pPoster, date.take(4), vote))
            }
        }
        return TmdbCollection(id, name, overview, poster, backdrop, parts)
    }

    fun parseOpenSubtitlesLanguages(jsonText: String): List<OpenSubtitlesLanguage> {
        val arr = JSONObject(jsonText).optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<OpenSubtitlesLanguage>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val code = item.optString("language_code")
            val name = item.optString("language_name")
            if (code.isNotBlank() && name.isNotBlank()) {
                out.add(OpenSubtitlesLanguage(code, name))
            }
        }
        return out.sortedBy { it.name.lowercase() }
    }

    fun parsePutIoOobCode(jsonText: String): PutIoOobCode {
        val obj = JSONObject(jsonText)
        val code = obj.getString("code")
        return PutIoOobCode(code = code, verificationUrl = "$PUTIO_LINK_URL_PREFIX$code")
    }

    fun parsePutIoAccountInfo(jsonText: String): PutIoAccountInfo {
        val info = JSONObject(jsonText).getJSONObject("info")
        val disk = info.optJSONObject("disk")
        return PutIoAccountInfo(
            username = info.optString("username"),
            email = info.optString("mail"),
            diskSizeBytes = disk?.optLong("size", 0L) ?: 0L,
            diskUsedBytes = disk?.optLong("used", 0L) ?: 0L,
        )
    }

    fun parsePutIoFiles(jsonText: String): List<PutIoFileItem> {
        val arr = JSONObject(jsonText).optJSONArray("files") ?: return emptyList()
        val out = mutableListOf<PutIoFileItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val ctype = obj.optString("content_type")
            val screenshot = obj.optString("screenshot").takeIf { it.isNotBlank() && it != "null" }
            out.add(
                PutIoFileItem(
                    id = obj.getLong("id"),
                    name = obj.optString("name"),
                    contentType = ctype,
                    sizeBytes = obj.optLong("size", 0L),
                    isFolder = ctype.equals("application/x-directory", ignoreCase = true) ||
                        obj.optString("file_type").equals("FOLDER", ignoreCase = true),
                    parentId = obj.optLong("parent_id", 0L),
                    screenshotUrl = screenshot,
                ),
            )
        }
        return out
    }

    fun parseTraktToken(jsonText: String): TraktToken {
        val obj = JSONObject(jsonText)
        return TraktToken(
            accessToken = obj.getString("access_token"),
            refreshToken = obj.optString("refresh_token"),
            expiresInSec = obj.optLong("expires_in", 0L),
            createdAtSec = obj.optLong("created_at", 0L),
        )
    }
}

class TmdbApiClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = TMDB_BASE,
) {
    fun searchId(apiKey: String, title: String, isSeries: Boolean, year: Int? = null): Int? {
        if (apiKey.isBlank() || title.isBlank()) return null
        val endpoint = if (isSeries) "search/tv" else "search/movie"
        val encoded = URLEncoder.encode(title.trim(), "UTF-8")
        val yearParam = if (year != null && year > 1900) {
            if (isSeries) "&first_air_date_year=$year" else "&year=$year"
        } else {
            ""
        }
        val url = "$baseUrl/$endpoint?api_key=$apiKey&query=$encoded$yearParam"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("TMDB search HTTP ${res.code}")
            return MetadataJsonParsers.parseTmdbSearchFirstId(res.body?.string().orEmpty())
        }
    }

    fun fetchDetails(apiKey: String, tmdbId: Int, isSeries: Boolean, language: String = "en-US"): EnrichedMediaDetails {
        val endpoint = if (isSeries) "tv/$tmdbId" else "movie/$tmdbId"
        val url = "$baseUrl/$endpoint?api_key=$apiKey&language=$language&append_to_response=credits,videos,similar,external_ids"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("TMDB details HTTP ${res.code}")
            return MetadataJsonParsers.parseTmdbDetails(res.body?.string().orEmpty(), isSeries)
        }
    }

    fun fetchCollection(apiKey: String, collectionId: Int, language: String = "en-US"): TmdbCollection {
        val url = "$baseUrl/collection/$collectionId?api_key=$apiKey&language=$language"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("TMDB collection HTTP ${res.code}")
            return MetadataJsonParsers.parseTmdbCollection(res.body?.string().orEmpty())
        }
    }
}

class MdbListApiClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = MDBLIST_BASE,
) {
    fun fetchRatingsByImdbOrTmdb(
        apiKey: String,
        imdbId: String? = null,
        tmdbId: Int? = null,
        isSeries: Boolean = false,
    ): List<ExternalRating> {
        if (apiKey.isBlank()) return emptyList()
        val url = when {
            !imdbId.isNullOrBlank() -> "$baseUrl/?apikey=$apiKey&i=${URLEncoder.encode(imdbId, "UTF-8")}"
            tmdbId != null && tmdbId > 0 -> "$baseUrl/?apikey=$apiKey&tm=$tmdbId&m=${if (isSeries) "show" else "movie"}"
            else -> return emptyList()
        }
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("MDBList HTTP ${res.code}")
            return MetadataJsonParsers.parseMdbListRatings(res.body?.string().orEmpty())
        }
    }
}

class OpenSubtitlesApiClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = OPENSUBTITLES_BASE,
) {
    fun searchSubtitles(
        apiKey: String,
        query: String,
        language: String = "en",
        tmdbId: Int? = null,
    ): List<OnlineSubtitleResult> {
        if (apiKey.isBlank()) throw IllegalStateException("OpenSubtitles API key is required")
        val lang = language.trim().ifBlank { "en" }.lowercase()
        val params = buildString {
            append("languages=").append(URLEncoder.encode(lang, "UTF-8"))
            if (tmdbId != null && tmdbId > 0) {
                append("&tmdb_id=").append(tmdbId)
            } else {
                append("&query=").append(URLEncoder.encode(query.trim(), "UTF-8"))
            }
        }
        val req = Request.Builder()
            .url("$baseUrl/subtitles?$params")
            .header("Api-Key", apiKey)
            .header("User-Agent", CLIENT_USER_AGENT)
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("OpenSubtitles search HTTP ${res.code}")
            return MetadataJsonParsers.parseOpenSubtitlesSearch(res.body?.string().orEmpty())
        }
    }

    fun requestDownloadUrl(apiKey: String, fileId: Long): String {
        val body = JSONObject().put("file_id", fileId).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url("$baseUrl/download")
            .header("Api-Key", apiKey)
            .header("User-Agent", CLIENT_USER_AGENT)
            .header("Accept", "application/json")
            .post(body)
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("OpenSubtitles download HTTP ${res.code}")
            val obj = JSONObject(res.body?.string().orEmpty())
            return obj.optString("link").takeIf { it.isNotBlank() }
                ?: throw IOException("OpenSubtitles response missing download link")
        }
    }

    fun login(apiKey: String, username: String, password: String): String {
        val body = JSONObject()
            .put("username", username.trim())
            .put("password", password)
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url("$baseUrl/login")
            .header("Api-Key", apiKey)
            .header("User-Agent", CLIENT_USER_AGENT)
            .header("Accept", "application/json")
            .post(body)
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("OpenSubtitles login HTTP ${res.code}")
            return JSONObject(res.body?.string().orEmpty()).optString("token")
                .takeIf { it.isNotBlank() }
                ?: throw IOException("OpenSubtitles login response missing token")
        }
    }

    fun fetchLanguages(apiKey: String): List<OpenSubtitlesLanguage> {
        val req = Request.Builder()
            .url("$baseUrl/infos/languages")
            .header("Api-Key", apiKey)
            .header("User-Agent", CLIENT_USER_AGENT)
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("OpenSubtitles languages HTTP ${res.code}")
            return MetadataJsonParsers.parseOpenSubtitlesLanguages(res.body?.string().orEmpty())
        }
    }
}

class TraktApiClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = TRAKT_BASE,
) {
    fun requestDeviceCode(clientId: String): TraktDeviceCode {
        val body = JSONObject().put("client_id", clientId.trim()).toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url("$baseUrl/oauth/device/code")
            .header("Content-Type", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId.trim())
            .post(body)
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Trakt device code HTTP ${res.code}")
            return MetadataJsonParsers.parseTraktDeviceCode(res.body?.string().orEmpty())
        }
    }

    fun pollDeviceToken(clientId: String, clientSecret: String, deviceCode: String): TraktToken? {
        val body = JSONObject()
            .put("code", deviceCode)
            .put("client_id", clientId.trim())
            .put("client_secret", clientSecret.trim())
            .toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url("$baseUrl/oauth/device/token")
            .header("Content-Type", "application/json")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId.trim())
            .post(body)
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            return when (res.code) {
                200 -> MetadataJsonParsers.parseTraktToken(res.body?.string().orEmpty())
                400 -> null // authorization_pending
                else -> throw IOException("Trakt token HTTP ${res.code}")
            }
        }
    }

    fun syncWatched(clientId: String, accessToken: String, tmdbId: Int, isSeries: Boolean, remove: Boolean = false) {
        val ids = JSONObject().put("tmdb", tmdbId)
        val item = JSONObject().put("ids", ids)
        val payload = JSONObject().put(if (isSeries) "shows" else "movies", JSONArray().put(item))
        val path = if (remove) "sync/history/remove" else "sync/history"
        postAuthed(path, clientId, accessToken, payload)
    }

    fun syncWatchlist(clientId: String, accessToken: String, tmdbId: Int, isSeries: Boolean, remove: Boolean = false) {
        val ids = JSONObject().put("tmdb", tmdbId)
        val item = JSONObject().put("ids", ids)
        val payload = JSONObject().put(if (isSeries) "shows" else "movies", JSONArray().put(item))
        val path = if (remove) "sync/watchlist/remove" else "sync/watchlist"
        postAuthed(path, clientId, accessToken, payload)
    }

    private fun postAuthed(path: String, clientId: String, accessToken: String, payload: JSONObject) {
        val req = Request.Builder()
            .url("$baseUrl/$path")
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $accessToken")
            .header("trakt-api-version", "2")
            .header("trakt-api-key", clientId.trim())
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Trakt $path HTTP ${res.code}")
        }
    }
}


class PutIoApiClient(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = PUTIO_BASE,
) {
    fun requestOobCode(appId: String): PutIoOobCode {
        val url = "$baseUrl/oauth2/oob/code?app_id=${URLEncoder.encode(appId.trim(), "UTF-8")}"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Put.io OOB code HTTP ${res.code}")
            return MetadataJsonParsers.parsePutIoOobCode(res.body?.string().orEmpty())
        }
    }

    fun pollOobToken(code: String): String? {
        val url = "$baseUrl/oauth2/oob/code/${URLEncoder.encode(code.trim(), "UTF-8")}"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        okHttpClient.newCall(req).execute().use { res ->
            if (res.code == 404 || res.code == 400) return null
            if (!res.isSuccessful) throw IOException("Put.io poll HTTP ${res.code}")
            val token = JSONObject(res.body?.string().orEmpty()).optString("oauth_token")
            return token.takeIf { it.isNotBlank() && it != "null" }
        }
    }

    fun fetchAccountInfo(oauthToken: String): PutIoAccountInfo {
        val req = Request.Builder()
            .url("$baseUrl/account/info")
            .header("Authorization", "Bearer $oauthToken")
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Put.io account HTTP ${res.code}")
            return MetadataJsonParsers.parsePutIoAccountInfo(res.body?.string().orEmpty())
        }
    }

    fun listFiles(oauthToken: String, parentId: Long = 0L): List<PutIoFileItem> {
        val req = Request.Builder()
            .url("$baseUrl/files/list?parent_id=$parentId")
            .header("Authorization", "Bearer $oauthToken")
            .header("Accept", "application/json")
            .build()
        okHttpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) throw IOException("Put.io files HTTP ${res.code}")
            return MetadataJsonParsers.parsePutIoFiles(res.body?.string().orEmpty())
        }
    }

    fun buildStreamUrl(fileId: Long, oauthToken: String): String =
        "$baseUrl/files/$fileId/stream?oauth_token=${URLEncoder.encode(oauthToken, "UTF-8")}"
}
