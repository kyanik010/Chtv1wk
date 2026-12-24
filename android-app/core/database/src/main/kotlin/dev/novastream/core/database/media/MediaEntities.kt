package dev.novastream.core.database.media

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "server", indices = [Index(value = ["identifier"], unique = true)])
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val identifier: String,
    @ColumnInfo(name = "load_time") val loadTime: Long = 0L,
)

@Entity(
    tableName = "server_content",
    primaryKeys = ["server_id", "content_type"],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class ServerContentEntity(
    @ColumnInfo(name = "server_id") val serverId: Long,
    @ColumnInfo(name = "content_type") val contentType: String,
    @ColumnInfo(name = "last_sync_ms") val lastSyncMs: Long,
    @ColumnInfo(name = "next_sync_ms") val nextSyncMs: Long,
)

@Entity(
    tableName = "iptv_category",
    primaryKeys = ["id", "server_id", "type"],
    indices = [Index("server_id"), Index("type")],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class IptvCategoryEntity(
    val id: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    val name: String,
    @ColumnInfo(name = "display_order") val displayOrder: Int = 0,
    val type: String,
)

@Entity(
    tableName = "iptv_content_category",
    primaryKeys = ["server_id", "category_id", "content_id", "type"],
    indices = [Index("category_id"), Index("content_id")],
)
data class IptvContentCategoryEntity(
    @ColumnInfo(name = "server_id") val serverId: Long,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "content_id") val contentId: String,
    val type: String,
)

@Entity(
    tableName = "iptv_live_stream",
    primaryKeys = ["server_id", "stream_id"],
    indices = [Index("category_id"), Index("name"), Index("is_4k"), Index("is_adult")],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class IptvLiveStreamEntity(
    @ColumnInfo(name = "stream_id") val streamId: String,
    val name: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    @ColumnInfo(name = "is_adult") val isAdult: Boolean = false,
    @ColumnInfo(name = "is_4k") val is4k: Boolean = false,
    val added: Long = 0L,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "stream_icon") val streamIcon: String? = null,
    @ColumnInfo(name = "stream_playback_url") val streamPlaybackUrl: String,
    @ColumnInfo(name = "stream_epg_channel") val streamEpgChannel: String? = null,
    @ColumnInfo(name = "display_order") val displayOrder: Int = 0,
    @ColumnInfo(name = "unique_id") val uniqueId: String,
    @ColumnInfo(name = "catchup_hours_availability") val catchupHoursAvailability: Int = 0,
)

@Entity(
    tableName = "iptv_video",
    primaryKeys = ["server_id", "id"],
    indices = [Index("category_id"), Index("name"), Index("addition_timestamp")],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class IptvVideoEntity(
    val id: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    val name: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "stream_extension") val streamExtension: String,
    @ColumnInfo(name = "playback_url") val playbackUrl: String,
    @ColumnInfo(name = "poster_url") val posterUrl: String? = null,
    val overview: String = "",
    val year: Int? = null,
    val rating: Double? = null,
    val genre: String = "",
    val language: String = "",
    @ColumnInfo(name = "tmdb_id") val tmdbId: Int? = null,
    @ColumnInfo(name = "addition_timestamp") val additionTimestamp: Long = 0L,
)

@Entity(
    tableName = "iptv_series",
    primaryKeys = ["server_id", "id"],
    indices = [Index("category_id"), Index("name"), Index("last_modified")],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class IptvSeriesEntity(
    val id: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    val name: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "poster_url") val posterUrl: String? = null,
    @ColumnInfo(name = "last_modified") val lastModified: Long = 0L,
    @ColumnInfo(name = "air_year") val airYear: String = "",
    val overview: String = "",
    val genre: String = "",
    val language: String = "",
    val rating: Double? = null,
    @ColumnInfo(name = "tmdb_id") val tmdbId: Int? = null,
)

@Entity(
    tableName = "iptv_series_episode",
    primaryKeys = ["server_id", "series_id", "id"],
    indices = [Index("series_id")],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class IptvSeriesEpisodeEntity(
    val id: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    @ColumnInfo(name = "series_id") val seriesId: String,
    @ColumnInfo(name = "season_number") val seasonNumber: Int,
    @ColumnInfo(name = "episode_number") val episodeNumber: Int,
    @ColumnInfo(name = "stream_extension") val streamExtension: String,
    val title: String,
    val overview: String = "",
    @ColumnInfo(name = "playback_url") val playbackUrl: String,
    @ColumnInfo(name = "still_url") val stillUrl: String? = null,
    @ColumnInfo(name = "runtime_minutes") val runtimeMinutes: Int? = null,
)

@Entity(tableName = "movie")
data class MovieEntity(@PrimaryKey val tmdbId: Int, val title: String, val overview: String = "", val posterPath: String? = null, val rating: Double? = null, val year: Int? = null)

@Entity(tableName = "tv_show")
data class TvShowEntity(@PrimaryKey val tmdbId: Int, val title: String, val overview: String = "", val posterPath: String? = null, val rating: Double? = null, val airYear: String = "")

@Entity(tableName = "season", primaryKeys = ["tvShowTmdbId", "seasonNumber"])
data class SeasonEntity(val tvShowTmdbId: Int, val seasonNumber: Int, val name: String, val episodeCount: Int)

@Entity(tableName = "episode", primaryKeys = ["tvShowTmdbId", "seasonNumber", "episodeNumber"])
data class EpisodeEntity(val tvShowTmdbId: Int, val seasonNumber: Int, val episodeNumber: Int, val name: String, val overview: String = "", val stillPath: String? = null)

@Entity(
    tableName = "file",
    primaryKeys = ["server_id", "id"],
    foreignKeys = [ForeignKey(entity = ServerEntity::class, parentColumns = ["id"], childColumns = ["server_id"], onDelete = ForeignKey.CASCADE)],
)
data class FileEntity(
    val id: String,
    val name: String,
    @ColumnInfo(name = "server_id") val serverId: Long,
    val path: String,
    val size: Long = 0L,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L,
)
