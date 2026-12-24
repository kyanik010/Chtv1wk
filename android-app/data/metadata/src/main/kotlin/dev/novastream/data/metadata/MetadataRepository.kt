package dev.novastream.data.metadata

import dev.novastream.core.common.AppDispatchers
import dev.novastream.core.database.media.MediaContentDatabase
import dev.novastream.core.datastore.EncryptedCredentialStore
import dev.novastream.core.datastore.LocalPreferencesStore
import dev.novastream.core.model.Account
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CustomFolder
import dev.novastream.core.model.FavoriteItem
import dev.novastream.core.model.LiveChannel
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class UnifiedSearchResult(
    val liveChannels: List<LiveChannel> = emptyList(),
    val movies: List<VodMovie> = emptyList(),
    val series: List<VodSeries> = emptyList(),
)

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val preferences: AppPreferences = AppPreferences(),
    val accountTemplates: List<Account> = emptyList(),
    val profileNames: List<String> = emptyList(),
    val favorites: List<FavoriteItem> = emptyList(),
    val customFolders: List<CustomFolder> = emptyList(),
)

class MetadataRepository(
    mediaDb: MediaContentDatabase,
    private val prefsStore: LocalPreferencesStore,
    private val secretStore: EncryptedCredentialStore,
    private val dispatchers: AppDispatchers = AppDispatchers(),
) {
    private val dao = mediaDb.mediaContentDao()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    suspend fun searchLocalLibrary(query: String, hideAdult: Boolean): UnifiedSearchResult = withContext(dispatchers.io) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext UnifiedSearchResult()
        UnifiedSearchResult(
            liveChannels = dao.searchLiveStreams(trimmed, hideAdult).map { LiveChannel(it.streamId, it.serverId, it.name, it.categoryId, it.streamIcon, it.streamPlaybackUrl, it.streamEpgChannel, it.is4k, it.isAdult, it.catchupHoursAvailability, it.added, it.displayOrder) },
            movies = dao.searchVideos(trimmed).map { VodMovie(it.id, it.serverId, it.name, it.categoryId, it.streamExtension, it.playbackUrl, it.posterUrl, overview = it.overview, year = it.year, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, addedEpochMs = it.additionTimestamp) },
            series = dao.searchSeries(trimmed).map { VodSeries(it.id, it.serverId, it.name, it.categoryId, it.posterUrl, overview = it.overview, airYear = it.airYear, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, lastModifiedEpochMs = it.lastModified) },
        )
    }

    suspend fun saveOptionalApiKey(service: String, apiKey: String) = withContext(dispatchers.io) {
        if (apiKey.isBlank()) secretStore.removeSecret("meta_key_$service") else secretStore.putSecret("meta_key_$service", apiKey.trim())
    }

    suspend fun exportBackupJson(): String = withContext(dispatchers.io) {
        json.encodeToString(
            BackupPayload(
                preferences = prefsStore.appPreferences.first(),
                accountTemplates = prefsStore.accounts.first(),
                profileNames = prefsStore.profiles.first().map { it.name },
                favorites = prefsStore.favorites.first(),
                customFolders = prefsStore.customFolders.first(),
            ),
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupPayload> = withContext(dispatchers.io) {
        runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            prefsStore.updateAppPreferences { payload.preferences }
            if (payload.customFolders.isNotEmpty()) {
                prefsStore.updateCustomFolders { existing -> existing + payload.customFolders.filterNot { it.id in existing.map { f -> f.id }.toSet() } }
            }
            if (payload.favorites.isNotEmpty()) {
                prefsStore.updateFavorites { existing ->
                    val keys = existing.map { "${it.profileId}_${it.itemKey}" }.toSet()
                    existing + payload.favorites.filterNot { "${it.profileId}_${it.itemKey}" in keys }
                }
            }
            payload
        }
    }
}
