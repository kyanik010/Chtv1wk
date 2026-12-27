package dev.novastream.data.accounts

import dev.novastream.core.common.AppDispatchers
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.DetectedStreamingProvider
import dev.novastream.core.common.IptvMediaHint
import dev.novastream.core.common.IptvProviderCatalog
import dev.novastream.core.common.SafeLogger
import dev.novastream.core.database.media.FileEntity
import dev.novastream.core.database.media.IptvCategoryEntity
import dev.novastream.core.database.media.IptvLiveStreamEntity
import dev.novastream.core.database.media.IptvSeriesEntity
import dev.novastream.core.database.media.IptvSeriesEpisodeEntity
import dev.novastream.core.database.media.IptvVideoEntity
import dev.novastream.core.database.media.MediaContentDatabase
import dev.novastream.core.database.media.ServerContentEntity
import dev.novastream.core.datastore.EncryptedCredentialStore
import dev.novastream.core.datastore.LocalPreferencesStore
import dev.novastream.core.model.Account
import dev.novastream.core.model.AccountCredentials
import dev.novastream.core.model.AccountType
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.LiveChannel
import dev.novastream.core.model.MediaCategory
import dev.novastream.core.model.VodEpisode
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import dev.novastream.core.network.FtpClientWrapper
import dev.novastream.core.network.HttpClientFactory
import dev.novastream.core.network.M3uStreamingParser
import dev.novastream.core.network.WebDavClient
import dev.novastream.core.network.XtreamApiClient
import android.util.Base64
import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PlaybackAuth(
    val headers: Map<String, String> = emptyMap(),
    val ftpUsername: String = "",
    val ftpPassword: String = "",
    val userAgent: String? = null,
)

data class ProviderContentBundle(
    val providerId: String,
    val displayName: String,
    val channels: List<LiveChannel> = emptyList(),
    val movies: List<VodMovie> = emptyList(),
    val series: List<VodSeries> = emptyList(),
)

class AccountRepository(
    private val mediaDb: MediaContentDatabase,
    private val prefsStore: LocalPreferencesStore,
    private val secretStore: EncryptedCredentialStore,
    private val okHttpClient: OkHttpClient,
    private val dispatchers: AppDispatchers = AppDispatchers(),
) {
    private val dao = mediaDb.mediaContentDao()
    private val xtreamClient = XtreamApiClient(okHttpClient)
    private val webDavClient = WebDavClient(okHttpClient)
    private val ftpClient = FtpClientWrapper()
    private val playbackAuthCache = ConcurrentHashMap<Long, PlaybackAuth>()

    val accounts: Flow<List<Account>> = prefsStore.accounts

    fun observeCategories(type: CategoryMediaType): Flow<List<MediaCategory>> =
        dao.observeCategories(type.name)
            .distinctUntilChanged()
            .map { list -> list.map { MediaCategory(it.id, it.serverId, it.name, it.displayOrder, type) } }
            .flowOn(dispatchers.io)

    fun observeLiveChannels(categoryId: String?, hideAdult: Boolean, limit: Int = 5000): Flow<List<LiveChannel>> {
        val src = when (categoryId) {
            null, "ALL" -> dao.observeLiveStreams(hideAdult, limit)
            "4K" -> dao.observe4kLiveStreams(hideAdult)
            else -> dao.observeLiveStreamsByCategory(categoryId, hideAdult)
        }
        return src
            .distinctUntilChanged()
            .map { list -> list.map { LiveChannel(it.streamId, it.serverId, it.name, it.categoryId, it.streamIcon, it.streamPlaybackUrl, it.streamEpgChannel, it.is4k, it.isAdult, it.catchupHoursAvailability, it.added, it.displayOrder) } }
            .flowOn(dispatchers.io)
    }

    fun observeMovies(categoryId: String? = null, limit: Int = 3000): Flow<List<VodMovie>> {
        val src = if (categoryId.isNullOrBlank()) dao.observeVideos(limit) else dao.observeVideosByCategory(categoryId, limit)
        return src
            .distinctUntilChanged()
            .map { list -> list.map { VodMovie(it.id, it.serverId, it.name, it.categoryId, it.streamExtension, it.playbackUrl, it.posterUrl, overview = it.overview, year = it.year, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, addedEpochMs = it.additionTimestamp) } }
            .flowOn(dispatchers.io)
    }

    fun observeSeries(categoryId: String? = null, limit: Int = 3000): Flow<List<VodSeries>> {
        val src = if (categoryId.isNullOrBlank()) dao.observeSeries(limit) else dao.observeSeriesByCategory(categoryId, limit)
        return src
            .distinctUntilChanged()
            .map { list -> list.map { VodSeries(it.id, it.serverId, it.name, it.categoryId, it.posterUrl, overview = it.overview, airYear = it.airYear, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, lastModifiedEpochMs = it.lastModified) } }
            .flowOn(dispatchers.io)
    }

    /**
     * Detects deduplicated streaming platforms strictly from the user's IPTV subscription.
     * Runs entirely on background IO/Default dispatcher — zero Main Thread blocking.
     */
    fun observeDetectedProviders(hideAdult: Boolean): Flow<List<DetectedStreamingProvider>> {
        val liveCatsFlow = dao.observeCategories(CategoryMediaType.LIVE.name)
        val movieCatsFlow = dao.observeCategories(CategoryMediaType.MOVIE.name)
        val seriesCatsFlow = dao.observeCategories(CategoryMediaType.SERIES.name)
        val liveFlow = dao.observeLiveStreams(hideAdult, 5000)
        val moviesFlow = dao.observeVideos(3000)
        val seriesFlow = dao.observeSeries(3000)

        return combine(
            combine(liveCatsFlow, movieCatsFlow, seriesCatsFlow) { lc, mc, sc -> Triple(lc, mc, sc) },
            combine(liveFlow, moviesFlow, seriesFlow) { l, m, s -> Triple(l, m, s) },
        ) { cats, items ->
            val liveCatNames = cats.first.associate { (it.serverId to it.id) to it.name }
            val movieCatNames = cats.second.associate { (it.serverId to it.id) to it.name }
            val seriesCatNames = cats.third.associate { (it.serverId to it.id) to it.name }

            val chHints = items.first.map { IptvMediaHint(it.serverId, it.streamId, it.name, liveCatNames[it.serverId to it.categoryId].orEmpty()) }
            val mvHints = items.second.map { IptvMediaHint(it.serverId, it.id, it.name, movieCatNames[it.serverId to it.categoryId].orEmpty()) }
            val srHints = items.third.map { IptvMediaHint(it.serverId, it.id, it.name, seriesCatNames[it.serverId to it.categoryId].orEmpty()) }

            IptvProviderCatalog.detectProviders(chHints, mvHints, srHints)
        }.flowOn(dispatchers.io)
    }

    /**
     * Strictly filters the user's IPTV subscription for a single canonical provider ID.
     * Returns ordered content: Channels -> Movies -> Series.
     */
    fun observeProviderContent(providerId: String, hideAdult: Boolean): Flow<ProviderContentBundle> {
        val spec = IptvProviderCatalog.findSpec(providerId)
        val label = spec?.displayName ?: providerId
        val liveCatsFlow = dao.observeCategories(CategoryMediaType.LIVE.name)
        val movieCatsFlow = dao.observeCategories(CategoryMediaType.MOVIE.name)
        val seriesCatsFlow = dao.observeCategories(CategoryMediaType.SERIES.name)
        val liveFlow = dao.observeLiveStreams(hideAdult, 5000)
        val moviesFlow = dao.observeVideos(3000)
        val seriesFlow = dao.observeSeries(3000)

        return combine(
            combine(liveCatsFlow, movieCatsFlow, seriesCatsFlow) { lc, mc, sc -> Triple(lc, mc, sc) },
            combine(liveFlow, moviesFlow, seriesFlow) { l, m, s -> Triple(l, m, s) },
        ) { cats, items ->
            val liveCatNames = cats.first.associate { (it.serverId to it.id) to it.name }
            val movieCatNames = cats.second.associate { (it.serverId to it.id) to it.name }
            val seriesCatNames = cats.third.associate { (it.serverId to it.id) to it.name }

            val matchedChannels = items.first
                .filter { IptvProviderCatalog.matchesProvider(providerId, it.name, liveCatNames[it.serverId to it.categoryId].orEmpty()) }
                .map { LiveChannel(it.streamId, it.serverId, it.name, it.categoryId, it.streamIcon, it.streamPlaybackUrl, it.streamEpgChannel, it.is4k, it.isAdult, it.catchupHoursAvailability, it.added, it.displayOrder) }

            val matchedMovies = items.second
                .filter { IptvProviderCatalog.matchesProvider(providerId, it.name, movieCatNames[it.serverId to it.categoryId].orEmpty()) }
                .map { VodMovie(it.id, it.serverId, it.name, it.categoryId, it.streamExtension, it.playbackUrl, it.posterUrl, overview = it.overview, year = it.year, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, addedEpochMs = it.additionTimestamp) }

            val matchedSeries = items.third
                .filter { IptvProviderCatalog.matchesProvider(providerId, it.name, seriesCatNames[it.serverId to it.categoryId].orEmpty()) }
                .map { VodSeries(it.id, it.serverId, it.name, it.categoryId, it.posterUrl, overview = it.overview, airYear = it.airYear, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, lastModifiedEpochMs = it.lastModified) }

            ProviderContentBundle(
                providerId = providerId,
                displayName = label,
                channels = matchedChannels,
                movies = matchedMovies,
                series = matchedSeries,
            )
        }.flowOn(dispatchers.io)
    }

    suspend fun getMovie(serverId: Long, movieId: String): VodMovie? = withContext(dispatchers.io) {
        dao.getVideoById(serverId, movieId)?.let { VodMovie(it.id, it.serverId, it.name, it.categoryId, it.streamExtension, it.playbackUrl, it.posterUrl, overview = it.overview, year = it.year, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, addedEpochMs = it.additionTimestamp) }
    }

    suspend fun getSeries(serverId: Long, seriesId: String): VodSeries? = withContext(dispatchers.io) {
        dao.getSeriesById(serverId, seriesId)?.let { VodSeries(it.id, it.serverId, it.name, it.categoryId, it.posterUrl, overview = it.overview, airYear = it.airYear, rating = it.rating, genre = it.genre, language = it.language, tmdbId = it.tmdbId, lastModifiedEpochMs = it.lastModified) }
    }

    fun observeSeriesEpisodes(serverId: Long, seriesId: String): Flow<List<VodEpisode>> =
        dao.observeSeriesEpisodes(serverId, seriesId).map { list ->
            list.map { VodEpisode(it.id, it.serverId, it.seriesId, it.seasonNumber, it.episodeNumber, it.title, it.overview, it.stillUrl, it.streamExtension, it.playbackUrl, it.runtimeMinutes) }
        }.flowOn(dispatchers.io)

    suspend fun buildPlaybackAuth(serverId: Long): PlaybackAuth = withContext(dispatchers.io) {
        playbackAuthCache[serverId]?.let { return@withContext it }
        val server = dao.observeServers().first().firstOrNull { it.id == serverId } ?: return@withContext PlaybackAuth()
        val account = prefsStore.accounts.first().firstOrNull { it.id == server.identifier } ?: return@withContext PlaybackAuth()
        val auth = when (account.type) {
            AccountType.WEBDAV -> {
                val creds = loadCredentials(account.id)
                val headers = if (creds.username.isNotBlank()) {
                    val raw = "${creds.username}:${creds.password}".toByteArray(Charsets.UTF_8)
                    val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
                    mapOf("Authorization" to "Basic $encoded")
                } else emptyMap()
                PlaybackAuth(headers = headers, userAgent = account.userAgent)
            }
            AccountType.FTP -> {
                val creds = loadCredentials(account.id)
                PlaybackAuth(
                    ftpUsername = creds.username.ifBlank { "anonymous" },
                    ftpPassword = creds.password,
                    userAgent = account.userAgent,
                )
            }
            else -> PlaybackAuth(userAgent = account.userAgent)
        }
        playbackAuthCache[serverId] = auth
        auth
    }

    suspend fun updateAccountMetadata(
        accountId: String,
        nickname: String,
        serverUrl: String,
        epgUrl: String?,
        userAgent: String?,
    ) = withContext(dispatchers.io) {
        prefsStore.updateAccounts { list ->
            list.map {
                if (it.id == accountId) it.copy(
                    nickname = nickname.trim().ifBlank { it.nickname },
                    serverUrl = serverUrl.trim().ifBlank { it.serverUrl },
                    epgUrl = epgUrl?.trim()?.takeIf { u -> u.isNotBlank() },
                    userAgent = userAgent?.trim()?.takeIf { ua -> ua.isNotBlank() },
                ) else it
            }
        }
    }

    suspend fun loadCredentials(accountId: String): AccountCredentials = withContext(dispatchers.io) {
        AccountCredentials(secretStore.getSecret("acct_${accountId}_user").orEmpty(), secretStore.getSecret("acct_${accountId}_pass").orEmpty())
    }

    suspend fun addOrUpdateAccount(
        existingId: String?, nickname: String, type: AccountType, serverUrl: String, epgUrl: String?,
        userAgent: String?, credentials: AccountCredentials, inlineM3uContent: String? = null,
    ): AppResult<Account> = withContext(dispatchers.io) {
        val id = existingId ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val cleanUrl = serverUrl.trim()
        val effectiveEpg = epgUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: if (type == AccountType.XTREAM && credentials.username.isNotBlank()) runCatching { xtreamClient.buildXmltvUrl(cleanUrl, credentials.username, credentials.password) }.getOrNull() else null
        val account = Account(id, nickname.trim().ifBlank { type.name }, type, cleanUrl, effectiveEpg, userAgent?.trim()?.takeIf { it.isNotBlank() }, now, statusText = "Saved")
        secretStore.putSecret("acct_${id}_user", credentials.username)
        secretStore.putSecret("acct_${id}_pass", credentials.password)
        prefsStore.updateAccounts { current -> current.filterNot { it.id == id } + account }
        playbackAuthCache.clear()
        syncAccount(account, credentials, inlineM3uContent)
    }

    suspend fun deleteAccount(accountId: String) = withContext(dispatchers.io) {
        secretStore.removeSecret("acct_${accountId}_user")
        secretStore.removeSecret("acct_${accountId}_pass")
        dao.deleteServerByIdentifier(accountId)
        prefsStore.updateAccounts { list -> list.filterNot { it.id == accountId } }
        playbackAuthCache.clear()
    }

    suspend fun syncAccount(account: Account, providedCredentials: AccountCredentials? = null, inlineM3uContent: String? = null): AppResult<Account> = withContext(dispatchers.io) {
        val creds = providedCredentials ?: loadCredentials(account.id)
        val now = System.currentTimeMillis()
        try {
            val serverId = dao.getOrCreateServerId(account.id, now)
            var updated = account.copy(lastSyncEpochMs = now, statusText = "Active")
            when (account.type) {
                AccountType.XTREAM -> {
                    val auth = xtreamClient.authenticate(account.serverUrl, creds.username, creds.password, account.userAgent)
                    updated = updated.copy(
                        expiresEpochMs = auth.userInfo?.expDate?.toLongOrNull()?.times(1000L),
                        maxConnections = auth.userInfo?.maxConnections?.toIntOrNull(),
                        activeConnections = auth.userInfo?.activeConnections?.toIntOrNull(),
                        statusText = auth.userInfo?.status ?: "Active",
                    )
                    val liveCats = xtreamClient.getLiveCategories(account.serverUrl, creds.username, creds.password, account.userAgent)
                    val liveStreams = xtreamClient.getLiveStreams(account.serverUrl, creds.username, creds.password, account.userAgent)
                    mediaDb.withTransaction {
                        dao.clearCategories(serverId, CategoryMediaType.LIVE.name); dao.clearLiveStreams(serverId)
                        dao.insertCategories(liveCats.mapIndexed { idx, c -> IptvCategoryEntity(c.categoryId, serverId, c.categoryName, idx, CategoryMediaType.LIVE.name) })
                        liveStreams.chunked(500).forEach { batch ->
                            dao.insertLiveStreams(batch.map { s ->
                                IptvLiveStreamEntity(s.streamId.toString(), s.name, serverId, s.name.contains("XXX", true) || s.name.contains("18+", true), s.name.contains("4K", true) || s.name.contains("UHD", true), s.added?.toLongOrNull()?.times(1000L) ?: now, s.categoryId.orEmpty(), s.streamIcon, xtreamClient.buildLiveStreamUrl(account.serverUrl, creds.username, creds.password, s.streamId), s.epgChannelId, s.num, "${serverId}_${s.streamId}", if (s.tvArchive == 1) s.tvArchiveDuration * 24 else 0)
                            })
                        }
                    }
                    val vodCats = xtreamClient.getVodCategories(account.serverUrl, creds.username, creds.password, account.userAgent)
                    val vodStreams = xtreamClient.getVodStreams(account.serverUrl, creds.username, creds.password, account.userAgent)
                    mediaDb.withTransaction {
                        dao.clearCategories(serverId, CategoryMediaType.MOVIE.name); dao.clearVideos(serverId)
                        dao.insertCategories(vodCats.mapIndexed { idx, c -> IptvCategoryEntity(c.categoryId, serverId, c.categoryName, idx, CategoryMediaType.MOVIE.name) })
                        vodStreams.chunked(500).forEach { batch ->
                            dao.insertVideos(batch.map { m ->
                                val ext = m.containerExtension.orEmpty().ifBlank { "mp4" }
                                IptvVideoEntity(m.streamId.toString(), serverId, m.name, m.categoryId.orEmpty(), ext, xtreamClient.buildMovieStreamUrl(account.serverUrl, creds.username, creds.password, m.streamId, ext), posterUrl = m.streamIcon, additionTimestamp = m.added?.toLongOrNull()?.times(1000L) ?: now, rating = m.rating?.toDoubleOrNull())
                            })
                        }
                    }
                    val seriesCats = xtreamClient.getSeriesCategories(account.serverUrl, creds.username, creds.password, account.userAgent)
                    val seriesList = xtreamClient.getSeries(account.serverUrl, creds.username, creds.password, account.userAgent)
                    mediaDb.withTransaction {
                        dao.clearCategories(serverId, CategoryMediaType.SERIES.name); dao.clearSeries(serverId)
                        dao.insertCategories(seriesCats.mapIndexed { idx, c -> IptvCategoryEntity(c.categoryId, serverId, c.categoryName, idx, CategoryMediaType.SERIES.name) })
                        seriesList.chunked(500).forEach { batch ->
                            dao.insertSeries(batch.map { sr ->
                                IptvSeriesEntity(sr.seriesId.toString(), serverId, sr.name, sr.categoryId.orEmpty(), posterUrl = sr.cover, lastModified = sr.lastModified?.toLongOrNull()?.times(1000L) ?: now, airYear = sr.releaseDate.orEmpty().take(4), overview = sr.plot.orEmpty(), genre = sr.genre.orEmpty(), rating = sr.rating?.toDoubleOrNull())
                            })
                        }
                    }
                    dao.upsertServerContent(ServerContentEntity(serverId, "ALL", now, 0L))
                }
                AccountType.M3U_URL, AccountType.M3U_FILE -> {
                    dao.clearCategories(serverId, CategoryMediaType.LIVE.name)
                    dao.clearCategories(serverId, CategoryMediaType.MOVIE.name)
                    dao.clearLiveStreams(serverId)
                    dao.clearVideos(serverId)
                    val seenLiveGroups = linkedMapOf<String, Int>()
                    val seenMovieGroups = linkedMapOf<String, Int>()
                    val stats = if (account.type == AccountType.M3U_FILE && !inlineM3uContent.isNullOrBlank()) {
                        M3uStreamingParser.parse(ByteArrayInputStream(inlineM3uContent.toByteArray(Charsets.UTF_8))) { persistM3uBatch(serverId, now, it, seenLiveGroups, seenMovieGroups) }
                    } else {
                        HttpClientFactory.streamGet(okHttpClient, account.serverUrl, account.userAgent) { s -> M3uStreamingParser.parse(s) { persistM3uBatch(serverId, now, it, seenLiveGroups, seenMovieGroups) } }
                    }
                    if (seenLiveGroups.isNotEmpty()) {
                        dao.insertCategories(seenLiveGroups.entries.map { (name, order) -> IptvCategoryEntity(name, serverId, name, order, CategoryMediaType.LIVE.name) })
                    }
                    if (seenMovieGroups.isNotEmpty()) {
                        dao.insertCategories(seenMovieGroups.entries.map { (name, order) -> IptvCategoryEntity(name, serverId, name, order, CategoryMediaType.MOVIE.name) })
                    }
                    if (updated.epgUrl.isNullOrBlank() && !stats.epgUrl.isNullOrBlank()) updated = updated.copy(epgUrl = stats.epgUrl)
                    dao.upsertServerContent(ServerContentEntity(serverId, if (seenMovieGroups.isNotEmpty()) "ALL" else "LIVE", now, 0L))
                }
                AccountType.WEBDAV -> {
                    val files = webDavClient.listVideoFiles(account.serverUrl, creds.username, creds.password)
                    dao.clearFiles(serverId); dao.clearVideos(serverId)
                    dao.insertFiles(files.mapIndexed { idx, f -> FileEntity("dav_$idx", f.name, serverId, f.path, size = f.sizeBytes, updatedAt = now) })
                    dao.insertVideos(files.mapIndexed { idx, f -> IptvVideoEntity("dav_$idx", serverId, f.name.substringBeforeLast("."), "WebDAV", f.name.substringAfterLast(".", "mp4"), f.playbackUrl, additionTimestamp = now) })
                }
                AccountType.FTP -> {
                    val files = ftpClient.listVideoFiles(account.serverUrl, creds.username, creds.password)
                    dao.clearFiles(serverId); dao.clearVideos(serverId)
                    dao.insertFiles(files.mapIndexed { idx, f -> FileEntity("ftp_$idx", f.name, serverId, f.path, size = f.sizeBytes, updatedAt = now) })
                    dao.insertVideos(files.mapIndexed { idx, f -> IptvVideoEntity("ftp_$idx", serverId, f.name.substringBeforeLast("."), "FTP", f.name.substringAfterLast(".", "mp4"), f.playbackUrl, additionTimestamp = now) })
                }
            }
            prefsStore.updateAccounts { list -> list.map { if (it.id == updated.id) updated else it } }
            playbackAuthCache.clear()
            AppResult.Success(updated)
        } catch (io: IOException) {
            SafeLogger.w("AccountRepo", "Network error during sync", io)
            AppResult.Error(io.message ?: "Network error", io, isOffline = true)
        } catch (e: Exception) {
            SafeLogger.e("AccountRepo", "Sync failed", e)
            AppResult.Error(e.message ?: "Sync failed", e)
        }
    }

    suspend fun fetchAndCacheSeriesEpisodes(account: Account, serverId: Long, seriesId: String): AppResult<Int> = withContext(dispatchers.io) {
        if (account.type != AccountType.XTREAM) return@withContext AppResult.Success(0)
        try {
            val creds = loadCredentials(account.id)
            val dtos = xtreamClient.getSeriesEpisodes(account.serverUrl, creds.username, creds.password, seriesId, account.userAgent)
            dao.clearSeriesEpisodes(serverId, seriesId)
            dao.insertSeriesEpisodes(dtos.map { ep ->
                IptvSeriesEpisodeEntity(ep.id, serverId, seriesId, ep.seasonNumber, ep.episodeNumber, ep.containerExtension, ep.title, ep.plot, xtreamClient.buildEpisodeStreamUrl(account.serverUrl, creds.username, creds.password, ep.id, ep.containerExtension), ep.stillUrl, ep.runtimeMinutes)
            })
            AppResult.Success(dtos.size)
        } catch (e: Exception) {
            SafeLogger.w("AccountRepo", "Failed to fetch episodes", e)
            AppResult.Error(e.message ?: "Failed to load episodes", e)
        }
    }

    private suspend fun persistM3uBatch(
        serverId: Long,
        now: Long,
        batch: List<dev.novastream.core.network.M3uEntry>,
        seenLiveGroups: LinkedHashMap<String, Int>,
        seenMovieGroups: LinkedHashMap<String, Int>,
    ) {
        val liveEntities = ArrayList<IptvLiveStreamEntity>(batch.size)
        val movieEntities = ArrayList<IptvVideoEntity>()
        for (e in batch) {
            if (e.entryType == dev.novastream.core.network.M3uEntryType.LIVE) {
                seenLiveGroups.putIfAbsent(e.groupTitle, seenLiveGroups.size)
                liveEntities.add(
                    IptvLiveStreamEntity("m3u_${e.index}", e.name, serverId, e.isAdult, e.is4k, now, e.groupTitle, e.tvgLogo, e.url, e.tvgId, e.index, "${serverId}_m3u_${e.index}", e.catchupHours),
                )
            } else {
                seenMovieGroups.putIfAbsent(e.groupTitle, seenMovieGroups.size)
                val ext = e.url.substringBefore("?").substringAfterLast(".", "mp4").take(6).ifBlank { "mp4" }
                movieEntities.add(
                    IptvVideoEntity("m3u_mov_${e.index}", serverId, e.name, e.groupTitle, ext, e.url, posterUrl = e.tvgLogo, additionTimestamp = now),
                )
            }
        }
        mediaDb.withTransaction {
            if (liveEntities.isNotEmpty()) dao.insertLiveStreams(liveEntities)
            if (movieEntities.isNotEmpty()) dao.insertVideos(movieEntities)
        }
    }
}
