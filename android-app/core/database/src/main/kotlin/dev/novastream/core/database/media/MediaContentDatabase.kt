package dev.novastream.core.database.media

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaContentDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertServer(server: ServerEntity): Long
    @Query("SELECT * FROM server WHERE identifier = :identifier LIMIT 1")
    suspend fun findServerByIdentifier(identifier: String): ServerEntity?
    @Query("SELECT * FROM server ORDER BY id ASC")
    fun observeServers(): Flow<List<ServerEntity>>
    @Query("DELETE FROM server WHERE identifier = :identifier")
    suspend fun deleteServerByIdentifier(identifier: String)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServerContent(content: ServerContentEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(items: List<IptvCategoryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContentCategories(items: List<IptvContentCategoryEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiveStreams(items: List<IptvLiveStreamEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(items: List<IptvVideoEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeries(items: List<IptvSeriesEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSeriesEpisodes(items: List<IptvSeriesEpisodeEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFiles(items: List<FileEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovies(items: List<MovieEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTvShows(items: List<TvShowEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeasons(items: List<SeasonEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodes(items: List<EpisodeEntity>)
    @Query("DELETE FROM iptv_category WHERE server_id = :serverId AND type = :type")
    suspend fun clearCategories(serverId: Long, type: String)
    @Query("DELETE FROM iptv_live_stream WHERE server_id = :serverId")
    suspend fun clearLiveStreams(serverId: Long)
    @Query("DELETE FROM iptv_video WHERE server_id = :serverId")
    suspend fun clearVideos(serverId: Long)
    @Query("DELETE FROM iptv_series WHERE server_id = :serverId")
    suspend fun clearSeries(serverId: Long)
    @Query("DELETE FROM iptv_series_episode WHERE server_id = :serverId AND series_id = :seriesId")
    suspend fun clearSeriesEpisodes(serverId: Long, seriesId: String)
    @Query("DELETE FROM file WHERE server_id = :serverId")
    suspend fun clearFiles(serverId: Long)
    @Query("SELECT * FROM iptv_category WHERE type = :type ORDER BY display_order ASC, name ASC")
    fun observeCategories(type: String): Flow<List<IptvCategoryEntity>>
    @Query("SELECT * FROM iptv_live_stream WHERE (:hideAdult = 0 OR is_adult = 0) ORDER BY display_order ASC, name ASC LIMIT :limit")
    fun observeLiveStreams(hideAdult: Boolean, limit: Int = 5000): Flow<List<IptvLiveStreamEntity>>
    @Query("SELECT * FROM iptv_live_stream WHERE category_id = :categoryId AND (:hideAdult = 0 OR is_adult = 0) ORDER BY display_order ASC, name ASC")
    fun observeLiveStreamsByCategory(categoryId: String, hideAdult: Boolean): Flow<List<IptvLiveStreamEntity>>
    @Query("SELECT * FROM iptv_live_stream WHERE is_4k = 1 AND (:hideAdult = 0 OR is_adult = 0) ORDER BY name ASC")
    fun observe4kLiveStreams(hideAdult: Boolean): Flow<List<IptvLiveStreamEntity>>
    @Query("SELECT * FROM iptv_video ORDER BY addition_timestamp DESC LIMIT :limit")
    fun observeVideos(limit: Int = 3000): Flow<List<IptvVideoEntity>>
    @Query("SELECT * FROM iptv_video WHERE category_id = :categoryId ORDER BY addition_timestamp DESC LIMIT :limit")
    fun observeVideosByCategory(categoryId: String, limit: Int = 3000): Flow<List<IptvVideoEntity>>
    @Query("SELECT * FROM iptv_video WHERE server_id = :serverId AND id = :movieId LIMIT 1")
    suspend fun getVideoById(serverId: Long, movieId: String): IptvVideoEntity?
    @Query("SELECT * FROM iptv_series ORDER BY last_modified DESC LIMIT :limit")
    fun observeSeries(limit: Int = 3000): Flow<List<IptvSeriesEntity>>
    @Query("SELECT * FROM iptv_series WHERE category_id = :categoryId ORDER BY last_modified DESC LIMIT :limit")
    fun observeSeriesByCategory(categoryId: String, limit: Int = 3000): Flow<List<IptvSeriesEntity>>
    @Query("SELECT * FROM iptv_series WHERE server_id = :serverId AND id = :seriesId LIMIT 1")
    suspend fun getSeriesById(serverId: Long, seriesId: String): IptvSeriesEntity?
    @Query("SELECT * FROM iptv_series_episode WHERE server_id = :serverId AND series_id = :seriesId ORDER BY season_number ASC, episode_number ASC")
    fun observeSeriesEpisodes(serverId: Long, seriesId: String): Flow<List<IptvSeriesEpisodeEntity>>
    @Query("SELECT * FROM iptv_live_stream WHERE name LIKE '%' || :query || '%' AND (:hideAdult = 0 OR is_adult = 0) LIMIT 100")
    suspend fun searchLiveStreams(query: String, hideAdult: Boolean): List<IptvLiveStreamEntity>
    @Query("SELECT * FROM iptv_video WHERE name LIKE '%' || :query || '%' LIMIT 100")
    suspend fun searchVideos(query: String): List<IptvVideoEntity>
    @Query("SELECT * FROM iptv_series WHERE name LIKE '%' || :query || '%' LIMIT 100")
    suspend fun searchSeries(query: String): List<IptvSeriesEntity>
    @Query("SELECT * FROM file WHERE server_id = :serverId ORDER BY path ASC")
    fun observeFiles(serverId: Long): Flow<List<FileEntity>>

    @Transaction
    suspend fun getOrCreateServerId(identifier: String, nowMs: Long): Long {
        findServerByIdentifier(identifier)?.let { return it.id }
        val inserted = insertServer(ServerEntity(identifier = identifier, loadTime = nowMs))
        return if (inserted > 0L) inserted else findServerByIdentifier(identifier)!!.id
    }
}

@Database(
    entities = [
        ServerEntity::class, ServerContentEntity::class, IptvCategoryEntity::class, IptvContentCategoryEntity::class,
        IptvLiveStreamEntity::class, IptvVideoEntity::class, IptvSeriesEntity::class, IptvSeriesEpisodeEntity::class,
        MovieEntity::class, TvShowEntity::class, SeasonEntity::class, EpisodeEntity::class, FileEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MediaContentDatabase : RoomDatabase() {
    abstract fun mediaContentDao(): MediaContentDao
    companion object { const val DB_NAME = "novastream_media_content.db" }
}
