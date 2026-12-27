package dev.novastream.data.metadata

import dev.novastream.core.common.AppDispatchers
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.SafeLogger
import dev.novastream.core.database.media.MediaContentDatabase
import dev.novastream.core.datastore.EncryptedCredentialStore
import dev.novastream.core.datastore.LocalPreferencesStore
import dev.novastream.core.model.Account
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CustomFolder
import dev.novastream.core.model.FavoriteItem
import dev.novastream.core.model.LiveChannel
import dev.novastream.core.model.Profile
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import dev.novastream.core.model.WatchState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

data class UnifiedSearchResult(
    val liveChannels: List<LiveChannel> = emptyList(),
    val movies: List<VodMovie> = emptyList(),
    val series: List<VodSeries> = emptyList(),
)

@Serializable
data class BackupPayload(
    val version: Int = 2,
    val preferences: AppPreferences = AppPreferences(),
    val accountTemplates: List<Account> = emptyList(),
    val profileNames: List<String> = emptyList(),
    val profiles: List<Profile> = emptyList(),
    val favorites: List<FavoriteItem> = emptyList(),
    val watchStates: List<WatchState> = emptyList(),
    val customFolders: List<CustomFolder> = emptyList(),
)

class MetadataRepository(
    mediaDb: MediaContentDatabase,
    private val prefsStore: LocalPreferencesStore,
    private val secretStore: EncryptedCredentialStore,
    private val okHttpClient: OkHttpClient,
    private val dispatchers: AppDispatchers = AppDispatchers(),
) {
    private val dao = mediaDb.mediaContentDao()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    private val tmdbClient = TmdbApiClient(okHttpClient)
    private val mdbListClient = MdbListApiClient(okHttpClient)
    private val openSubtitlesClient = OpenSubtitlesApiClient(okHttpClient)
    private val traktClient = TraktApiClient(okHttpClient)

    suspend fun searchLocalLibrary(query: String, hideAdult: Boolean): UnifiedSearchResult = withContext(dispatchers.io) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext UnifiedSearchResult()
        UnifiedSearchResult(
            liveChannels = dao.searchLiveStreams(trimmed, hideAdult).map {
                LiveChannel(
                    it.streamId,
                    it.serverId,
                    it.name,
                    it.categoryId,
                    it.streamIcon,
                    it.streamPlaybackUrl,
                    it.streamEpgChannel,
                    it.is4k,
                    it.isAdult,
                    it.catchupHoursAvailability,
                    it.added,
                    it.displayOrder,
                )
            },
            movies = dao.searchVideos(trimmed).map {
                VodMovie(
                    it.id,
                    it.serverId,
                    it.name,
                    it.categoryId,
                    it.streamExtension,
                    it.playbackUrl,
                    it.posterUrl,
                    overview = it.overview,
                    year = it.year,
                    rating = it.rating,
                    genre = it.genre,
                    language = it.language,
                    tmdbId = it.tmdbId,
                    addedEpochMs = it.additionTimestamp,
                )
            },
            series = dao.searchSeries(trimmed).map {
                VodSeries(
                    it.id,
                    it.serverId,
                    it.name,
                    it.categoryId,
                    it.posterUrl,
                    overview = it.overview,
                    airYear = it.airYear,
                    rating = it.rating,
                    genre = it.genre,
                    language = it.language,
                    tmdbId = it.tmdbId,
                    lastModifiedEpochMs = it.lastModified,
                )
            },
        )
    }

    suspend fun saveOptionalApiKey(service: String, apiKey: String) = withContext(dispatchers.io) {
        val key = "meta_key_${service.lowercase()}"
        if (apiKey.isBlank()) secretStore.removeSecret(key) else secretStore.putSecret(key, apiKey.trim())
    }

    suspend fun hasApiKey(service: String): Boolean = withContext(dispatchers.io) {
        !secretStore.getSecret("meta_key_${service.lowercase()}").isNullOrBlank()
    }

    suspend fun isTraktConnected(): Boolean = withContext(dispatchers.io) {
        !secretStore.getSecret("trakt_access_token").isNullOrBlank()
    }

    suspend fun disconnectTrakt() = withContext(dispatchers.io) {
        secretStore.removeSecret("trakt_access_token")
        secretStore.removeSecret("trakt_refresh_token")
    }

    suspend fun fetchEnrichedDetails(
        title: String,
        isSeries: Boolean,
        knownTmdbId: Int? = null,
        year: Int? = null,
        languageTag: String = "en-US",
    ): AppResult<EnrichedMediaDetails> = withContext(dispatchers.io) {
        val tmdbKey = secretStore.getSecret("meta_key_tmdb")
        val mdbKey = secretStore.getSecret("meta_key_mdblist")
        if (tmdbKey.isNullOrBlank() && mdbKey.isNullOrBlank()) {
            return@withContext AppResult.Error("No TMDB or MDBList API key configured")
        }
        try {
            var details = EnrichedMediaDetails(tmdbId = knownTmdbId)
            if (!tmdbKey.isNullOrBlank()) {
                val resolvedId = knownTmdbId?.takeIf { it > 0 }
                    ?: tmdbClient.searchId(tmdbKey, title, isSeries, year)
                if (resolvedId != null && resolvedId > 0) {
                    details = tmdbClient.fetchDetails(tmdbKey, resolvedId, isSeries, languageTag)
                }
            }
            if (!mdbKey.isNullOrBlank()) {
                val extraRatings = runCatching {
                    mdbListClient.fetchRatingsByImdbOrTmdb(
                        apiKey = mdbKey,
                        imdbId = details.imdbId,
                        tmdbId = details.tmdbId ?: knownTmdbId,
                        isSeries = isSeries,
                    )
                }.getOrDefault(emptyList())
                if (extraRatings.isNotEmpty()) {
                    val existingSources = extraRatings.map { it.source }.toSet()
                    val merged = details.ratings.filterNot { it.source in existingSources } + extraRatings
                    details = details.copy(ratings = merged)
                }
            }
            AppResult.Success(details)
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "Failed to enrich metadata for $title", e)
            AppResult.Error(e.message ?: "Metadata fetch failed", e)
        }
    }

    suspend fun searchOnlineSubtitles(
        query: String,
        language: String = "en",
        tmdbId: Int? = null,
    ): AppResult<List<OnlineSubtitleResult>> = withContext(dispatchers.io) {
        val key = secretStore.getSecret("meta_key_opensubtitles")
        if (key.isNullOrBlank()) {
            return@withContext AppResult.Error("OpenSubtitles API key not configured")
        }
        try {
            AppResult.Success(openSubtitlesClient.searchSubtitles(key, query, language, tmdbId))
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "OpenSubtitles search failed", e)
            AppResult.Error(e.message ?: "Subtitle search failed", e)
        }
    }

    suspend fun downloadOnlineSubtitleUrl(fileId: Long): AppResult<String> = withContext(dispatchers.io) {
        val key = secretStore.getSecret("meta_key_opensubtitles")
        if (key.isNullOrBlank()) {
            return@withContext AppResult.Error("OpenSubtitles API key not configured")
        }
        try {
            AppResult.Success(openSubtitlesClient.requestDownloadUrl(key, fileId))
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "OpenSubtitles download failed", e)
            AppResult.Error(e.message ?: "Subtitle download failed", e)
        }
    }

    suspend fun startTraktDeviceAuth(): AppResult<TraktDeviceCode> = withContext(dispatchers.io) {
        val clientId = secretStore.getSecret("meta_key_trakt")
        if (clientId.isNullOrBlank()) {
            return@withContext AppResult.Error("Trakt Client ID not configured")
        }
        try {
            AppResult.Success(traktClient.requestDeviceCode(clientId))
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "Trakt device auth failed", e)
            AppResult.Error(e.message ?: "Trakt auth failed", e)
        }
    }

    suspend fun pollTraktDeviceToken(deviceCode: String): AppResult<Boolean> = withContext(dispatchers.io) {
        val clientId = secretStore.getSecret("meta_key_trakt")
        val clientSecret = secretStore.getSecret("meta_key_trakt_secret").orEmpty()
        if (clientId.isNullOrBlank()) {
            return@withContext AppResult.Error("Trakt Client ID not configured")
        }
        try {
            val token = traktClient.pollDeviceToken(clientId, clientSecret, deviceCode)
                ?: return@withContext AppResult.Success(false)
            secretStore.putSecret("trakt_access_token", token.accessToken)
            if (token.refreshToken.isNotBlank()) {
                secretStore.putSecret("trakt_refresh_token", token.refreshToken)
            }
            prefsStore.updateAppPreferences { it.copy(traktEnabled = true) }
            AppResult.Success(true)
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "Trakt poll failed", e)
            AppResult.Error(e.message ?: "Trakt token error", e)
        }
    }

    suspend fun syncTraktWatched(tmdbId: Int, isSeries: Boolean, remove: Boolean = false): AppResult<Unit> = withContext(dispatchers.io) {
        val clientId = secretStore.getSecret("meta_key_trakt")
        val accessToken = secretStore.getSecret("trakt_access_token")
        if (clientId.isNullOrBlank() || accessToken.isNullOrBlank()) {
            return@withContext AppResult.Error("Trakt not connected")
        }
        try {
            traktClient.syncWatched(clientId, accessToken, tmdbId, isSeries, remove)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "Trakt sync watched failed", e)
            AppResult.Error(e.message ?: "Trakt sync failed", e)
        }
    }

    suspend fun syncTraktWatchlist(tmdbId: Int, isSeries: Boolean, remove: Boolean = false): AppResult<Unit> = withContext(dispatchers.io) {
        val clientId = secretStore.getSecret("meta_key_trakt")
        val accessToken = secretStore.getSecret("trakt_access_token")
        if (clientId.isNullOrBlank() || accessToken.isNullOrBlank()) {
            return@withContext AppResult.Error("Trakt not connected")
        }
        try {
            traktClient.syncWatchlist(clientId, accessToken, tmdbId, isSeries, remove)
            AppResult.Success(Unit)
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "Trakt watchlist sync failed", e)
            AppResult.Error(e.message ?: "Trakt watchlist sync failed", e)
        }
    }

    suspend fun fetchTmdbCollection(collectionId: Int, language: String = "en-US"): AppResult<TmdbCollection> = withContext(dispatchers.io) {
        val key = secretStore.getSecret("meta_key_tmdb")
        if (key.isNullOrBlank()) return@withContext AppResult.Error("TMDB API key not configured")
        try {
            AppResult.Success(tmdbClient.fetchCollection(key, collectionId, language))
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "TMDB collection fetch failed", e)
            AppResult.Error(e.message ?: "TMDB collection fetch failed", e)
        }
    }

    suspend fun loginOpenSubtitles(username: String, password: String): AppResult<Boolean> = withContext(dispatchers.io) {
        val key = secretStore.getSecret("meta_key_opensubtitles")
        if (key.isNullOrBlank()) return@withContext AppResult.Error("OpenSubtitles API key not configured")
        try {
            val token = openSubtitlesClient.login(key, username, password)
            secretStore.putSecret("opensubtitles_jwt_token", token)
            AppResult.Success(true)
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "OpenSubtitles login failed", e)
            AppResult.Error(e.message ?: "OpenSubtitles login failed", e)
        }
    }

    suspend fun fetchOpenSubtitlesLanguages(): AppResult<List<OpenSubtitlesLanguage>> = withContext(dispatchers.io) {
        val key = secretStore.getSecret("meta_key_opensubtitles")
        if (key.isNullOrBlank()) return@withContext AppResult.Error("OpenSubtitles API key not configured")
        try {
            AppResult.Success(openSubtitlesClient.fetchLanguages(key))
        } catch (e: Exception) {
            SafeLogger.w("MetadataRepo", "OpenSubtitles languages fetch failed", e)
            AppResult.Error(e.message ?: "OpenSubtitles languages fetch failed", e)
        }
    }

    suspend fun clearAllWatchStates() = withContext(dispatchers.io) {
        prefsStore.updateWatchStates { emptyList() }
    }

    suspend fun exportBackupJson(): String = withContext(dispatchers.io) {
        val profiles = prefsStore.profiles.first()
        json.encodeToString(
            BackupPayload(
                version = 2,
                preferences = prefsStore.appPreferences.first(),
                accountTemplates = prefsStore.accounts.first(),
                profileNames = profiles.map { it.name },
                profiles = profiles,
                favorites = prefsStore.favorites.first(),
                watchStates = prefsStore.watchStates.first(),
                customFolders = prefsStore.customFolders.first(),
            ),
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupPayload> = withContext(dispatchers.io) {
        runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            prefsStore.updateAppPreferences { payload.preferences }
            if (payload.profiles.isNotEmpty()) {
                prefsStore.updateProfiles { existing ->
                    val existingIds = existing.map { it.id }.toSet()
                    existing + payload.profiles.filterNot { it.id in existingIds }
                }
            }
            if (payload.accountTemplates.isNotEmpty()) {
                prefsStore.updateAccounts { existing ->
                    val existingIds = existing.map { it.id }.toSet()
                    existing + payload.accountTemplates.filterNot { it.id in existingIds }
                }
            }
            if (payload.customFolders.isNotEmpty()) {
                prefsStore.updateCustomFolders { existing ->
                    val existingIds = existing.map { it.id }.toSet()
                    existing + payload.customFolders.filterNot { it.id in existingIds }
                }
            }
            if (payload.favorites.isNotEmpty()) {
                prefsStore.updateFavorites { existing ->
                    val keys = existing.map { "${it.profileId}_${it.itemKey}" }.toSet()
                    existing + payload.favorites.filterNot { "${it.profileId}_${it.itemKey}" in keys }
                }
            }
            if (payload.watchStates.isNotEmpty()) {
                prefsStore.updateWatchStates { existing ->
                    val keys = existing.map { "${it.profileId}_${it.itemKey}" }.toSet()
                    (existing + payload.watchStates.filterNot { "${it.profileId}_${it.itemKey}" in keys }).take(200)
                }
            }
            payload
        }
    }
}
