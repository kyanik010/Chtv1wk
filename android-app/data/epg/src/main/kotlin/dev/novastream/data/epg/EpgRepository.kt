package dev.novastream.data.epg

import dev.novastream.core.common.AppDispatchers
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.SafeLogger
import dev.novastream.core.database.epg.EpgChannelDisplayNameEntity
import dev.novastream.core.database.epg.EpgChannelEntity
import dev.novastream.core.database.epg.EpgDatabase
import dev.novastream.core.database.epg.EpgProgramEntity
import dev.novastream.core.model.EpgChannel
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.network.EpgChannelMatcher
import dev.novastream.core.network.HttpClientFactory
import dev.novastream.core.network.XmltvStreamingParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.IOException

data class EpgSourceSummary(val id: Long, val sourceUrl: String, val loadedAtEpochMs: Long)

class EpgRepository(epgDatabase: EpgDatabase, private val okHttpClient: OkHttpClient, private val dispatchers: AppDispatchers = AppDispatchers()) {
    private val dao = epgDatabase.epgDao()
    val sources: Flow<List<EpgSourceSummary>> = dao.observeSources().map { list -> list.map { EpgSourceSummary(it.id, it.sourceUrl, it.loadDate) } }

    suspend fun refreshFromXmltv(serverIdentifier: String, xmltvUrl: String): AppResult<Int> = withContext(dispatchers.io) {
        try {
            val parsed = HttpClientFactory.streamGet(okHttpClient, xmltvUrl) { XmltvStreamingParser.parse(it) }
            val channelEntities = parsed.channels.map { EpgChannelEntity("${serverIdentifier}_${it.id}", it.id, 0L) }
            val displayNames = parsed.channels.flatMap { ch ->
                val uid = "${serverIdentifier}_${ch.id}"
                ch.displayNames.map { EpgChannelDisplayNameEntity(channelUid = uid, serverId = 0L, name = it, normalizedName = EpgChannelMatcher.normalize(it)) }
            }
            val validUids = channelEntities.map { it.uid }.toSet()
            val programs = parsed.programs.mapNotNull { prog ->
                val uid = "${serverIdentifier}_${prog.channelId}"
                if (uid !in validUids) null else EpgProgramEntity(channelUid = uid, title = prog.title, description = prog.description, startDate = prog.startEpochMs, endDate = prog.endEpochMs, imageUrl = prog.imageUrl)
            }
            dao.replaceSourceAtomically(serverIdentifier, xmltvUrl, System.currentTimeMillis(), channelEntities, displayNames, programs)
            AppResult.Success(programs.size)
        } catch (io: IOException) {
            SafeLogger.w("EpgRepo", "EPG network error", io)
            AppResult.Error(io.message ?: "EPG download failed", io, isOffline = true)
        } catch (e: Exception) {
            SafeLogger.e("EpgRepo", "EPG refresh failed", e)
            AppResult.Error(e.message ?: "EPG parse failed", e)
        }
    }

    suspend fun getGuideGrid(windowStartMs: Long, windowEndMs: Long): Pair<List<EpgChannel>, Map<String, List<EpgProgram>>> = withContext(dispatchers.io) {
        val grouped = dao.getProgramsInWindow(windowStartMs, windowEndMs).groupBy { it.channelUid }.mapValues { (_, list) ->
            list.map { EpgProgram(it.id, it.channelUid, it.title, it.description, it.startDate, it.endDate, it.imageUrl) }
        }
        val uids = grouped.keys.toList()
        val names = if (uids.isEmpty()) emptyMap() else dao.getDisplayNames(uids).groupBy { it.channelUid }
        val channels = uids.map { uid -> EpgChannel(uid, uid.substringAfter("_"), 0L, names[uid]?.map { it.name }.orEmpty().ifEmpty { listOf(uid.substringAfter("_")) }) }
        channels to grouped
    }

    suspend fun deleteSource(sourceId: Long) = withContext(dispatchers.io) {
        dao.deleteSourceById(sourceId)
    }

    suspend fun getNowAndNextMap(nowMs: Long = System.currentTimeMillis()): Map<String, Pair<EpgProgram?, EpgProgram?>> = withContext(dispatchers.io) {
        val window = dao.getProgramsInWindow(nowMs - 60_000L, nowMs + 6 * 3600_000L, limit = 4000)
        window.groupBy { it.channelUid }.mapValues { (_, list) ->
            val mapped = list.sortedBy { it.startDate }.map {
                EpgProgram(it.id, it.channelUid, it.title, it.description, it.startDate, it.endDate, it.imageUrl)
            }
            val current = mapped.firstOrNull { nowMs in it.startEpochMs..it.endEpochMs }
            val next = if (current != null) {
                mapped.firstOrNull { it.startEpochMs >= current.endEpochMs }
            } else {
                mapped.firstOrNull { it.startEpochMs > nowMs }
            }
            current to next
        }
    }

    suspend fun searchPrograms(query: String): List<EpgProgram> = withContext(dispatchers.io) {
        if (query.trim().length < 2) emptyList()
        else dao.searchPrograms(query.trim(), System.currentTimeMillis()).map { EpgProgram(it.id, it.channelUid, it.title, it.description, it.startDate, it.endDate, it.imageUrl) }
    }
}
