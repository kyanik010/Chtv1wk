package dev.novastream.core.database.epg

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "epg_server", indices = [Index(value = ["identifier"], unique = true)])
data class EpgServerEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val identifier: String)

@Entity(
    tableName = "epg_source",
    indices = [Index("server_id")],
    foreignKeys = [ForeignKey(entity = EpgServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class EpgSourceEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, @ColumnInfo(name = "server_id") val serverId: Long, @ColumnInfo(name = "source_url") val sourceUrl: String, @ColumnInfo(name = "load_date") val loadDate: Long = 0L)

@Entity(
    tableName = "epg_channel",
    indices = [Index("id"), Index("source_id")],
    foreignKeys = [ForeignKey(entity = EpgSourceEntity::class, parentColumns = ["id"], childColumns = ["source_id"], onDelete = ForeignKey.CASCADE)],
)
data class EpgChannelEntity(@PrimaryKey val uid: String, val id: String, @ColumnInfo(name = "source_id") val sourceId: Long)

@Entity(
    tableName = "epg_channel_displayname",
    indices = [Index("channel_uid"), Index("normalized_name"), Index("server_id")],
    foreignKeys = [ForeignKey(entity = EpgChannelEntity::class, parentColumns = ["uid"], childColumns = ["channel_uid"], onDelete = ForeignKey.CASCADE)],
)
data class EpgChannelDisplayNameEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, @ColumnInfo(name = "channel_uid") val channelUid: String, @ColumnInfo(name = "server_id") val serverId: Long, val name: String, @ColumnInfo(name = "normalized_name") val normalizedName: String)

@Entity(
    tableName = "epg_program",
    indices = [Index("channel_uid"), Index("start_date"), Index("end_date"), Index("title")],
    foreignKeys = [ForeignKey(entity = EpgChannelEntity::class, parentColumns = ["uid"], childColumns = ["channel_uid"], onDelete = ForeignKey.CASCADE)],
)
data class EpgProgramEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, @ColumnInfo(name = "channel_uid") val channelUid: String, val title: String, val description: String = "", @ColumnInfo(name = "start_date") val startDate: Long, @ColumnInfo(name = "end_date") val endDate: Long, @ColumnInfo(name = "image_url") val imageUrl: String? = null)

@Dao
interface EpgDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertServer(server: EpgServerEntity): Long
    @Query("SELECT * FROM epg_server WHERE identifier = :identifier LIMIT 1")
    suspend fun findServer(identifier: String): EpgServerEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: EpgSourceEntity): Long
    @Query("SELECT * FROM epg_source ORDER BY load_date DESC")
    fun observeSources(): Flow<List<EpgSourceEntity>>
    @Query("DELETE FROM epg_source WHERE server_id = :serverId")
    suspend fun deleteSourcesForServer(serverId: Long)

    @Query("DELETE FROM epg_source WHERE id = :sourceId")
    suspend fun deleteSourceById(sourceId: Long)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<EpgChannelEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDisplayNames(names: List<EpgChannelDisplayNameEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrograms(programs: List<EpgProgramEntity>)
    @Query("SELECT * FROM epg_channel_displayname WHERE channel_uid IN (:uids)")
    suspend fun getDisplayNames(uids: List<String>): List<EpgChannelDisplayNameEntity>
    @Query("SELECT * FROM epg_program WHERE start_date <= :windowEndMs AND end_date >= :windowStartMs ORDER BY start_date ASC LIMIT :limit")
    suspend fun getProgramsInWindow(windowStartMs: Long, windowEndMs: Long, limit: Int = 4000): List<EpgProgramEntity>
    @Query("SELECT * FROM epg_program WHERE title LIKE '%' || :query || '%' AND end_date >= :nowMs ORDER BY start_date ASC LIMIT 50")
    suspend fun searchPrograms(query: String, nowMs: Long): List<EpgProgramEntity>

    @Transaction
    suspend fun replaceSourceAtomically(
        serverIdentifier: String, sourceUrl: String, loadedAtMs: Long,
        channels: List<EpgChannelEntity>, displayNames: List<EpgChannelDisplayNameEntity>, programs: List<EpgProgramEntity>,
    ): Long {
        val serverId = findServer(serverIdentifier)?.id
            ?: insertServer(EpgServerEntity(identifier = serverIdentifier)).let { if (it > 0L) it else findServer(serverIdentifier)!!.id }
        deleteSourcesForServer(serverId)
        val sourceId = insertSource(EpgSourceEntity(serverId = serverId, sourceUrl = sourceUrl, loadDate = loadedAtMs))
        if (channels.isNotEmpty()) insertChannels(channels.map { it.copy(sourceId = sourceId) })
        if (displayNames.isNotEmpty()) insertDisplayNames(displayNames.map { it.copy(serverId = serverId) })
        if (programs.isNotEmpty()) programs.chunked(500).forEach { insertPrograms(it) }
        return sourceId
    }
}

@Database(
    entities = [EpgServerEntity::class, EpgSourceEntity::class, EpgChannelEntity::class, EpgChannelDisplayNameEntity::class, EpgProgramEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class EpgDatabase : RoomDatabase() {
    abstract fun epgDao(): EpgDao
    companion object { const val DB_NAME = "novastream_epg_info.db" }
}
