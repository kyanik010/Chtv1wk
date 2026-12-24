package dev.novastream.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import dev.novastream.core.database.epg.EpgChannelDisplayNameEntity
import dev.novastream.core.database.epg.EpgChannelEntity
import dev.novastream.core.database.epg.EpgDatabase
import dev.novastream.core.database.epg.EpgProgramEntity
import dev.novastream.core.database.media.IptvCategoryEntity
import dev.novastream.core.database.media.IptvLiveStreamEntity
import dev.novastream.core.database.media.MediaContentDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDatabasesTest {
    private lateinit var mediaDb: MediaContentDatabase
    private lateinit var epgDb: EpgDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        mediaDb = Room.inMemoryDatabaseBuilder(context, MediaContentDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        epgDb = Room.inMemoryDatabaseBuilder(context, EpgDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        mediaDb.close()
        epgDb.close()
    }

    @Test
    fun mediaDatabase_filtersAdultAnd4kAndCascadesOnServerDelete() = runTest {
        val dao = mediaDb.mediaContentDao()
        val serverId = dao.getOrCreateServerId("acct_1", 1000L)
        assertEquals(serverId, dao.getOrCreateServerId("acct_1", 2000L))

        dao.insertCategories(listOf(IptvCategoryEntity("cat_1", serverId, "Sports", 0, "LIVE")))
        dao.insertLiveStreams(
            listOf(
                IptvLiveStreamEntity("s1", "Sports 4K", serverId, isAdult = false, is4k = true, added = 100L, categoryId = "cat_1", streamIcon = null, streamPlaybackUrl = "https://example.com/1.m3u8", streamEpgChannel = null, displayOrder = 0, uniqueId = "${serverId}_s1", catchupHoursAvailability = 0),
                IptvLiveStreamEntity("s2", "Adult Late", serverId, isAdult = true, is4k = false, added = 100L, categoryId = "cat_1", streamIcon = null, streamPlaybackUrl = "https://example.com/2.m3u8", streamEpgChannel = null, displayOrder = 1, uniqueId = "${serverId}_s2", catchupHoursAvailability = 0),
            ),
        )

        assertEquals(1, dao.observeLiveStreams(hideAdult = true).first().size)
        assertEquals(2, dao.observeLiveStreams(hideAdult = false).first().size)
        assertEquals(1, dao.observe4kLiveStreams(hideAdult = true).first().size)
        assertEquals(1, dao.searchLiveStreams("Sports", hideAdult = true).size)

        dao.deleteServerByIdentifier("acct_1")
        assertEquals(0, dao.observeLiveStreams(hideAdult = false).first().size)
    }

    @Test
    fun epgDatabase_replaceSourceAtomicallySwapsOldPrograms() = runTest {
        val dao = epgDb.epgDao()
        dao.replaceSourceAtomically(
            serverIdentifier = "acct_1",
            sourceUrl = "https://example.com/old.xml",
            loadedAtMs = 1000L,
            channels = listOf(EpgChannelEntity("acct_1_ch1", "ch1", 0L)),
            displayNames = listOf(EpgChannelDisplayNameEntity(channelUid = "acct_1_ch1", serverId = 0L, name = "Old Ch", normalizedName = "old ch")),
            programs = listOf(EpgProgramEntity(channelUid = "acct_1_ch1", title = "Old Show", startDate = 100L, endDate = 500L)),
        )
        dao.replaceSourceAtomically(
            serverIdentifier = "acct_1",
            sourceUrl = "https://example.com/new.xml",
            loadedAtMs = 2000L,
            channels = listOf(EpgChannelEntity("acct_1_ch1", "ch1", 0L)),
            displayNames = listOf(EpgChannelDisplayNameEntity(channelUid = "acct_1_ch1", serverId = 0L, name = "New Ch", normalizedName = "new ch")),
            programs = listOf(EpgProgramEntity(channelUid = "acct_1_ch1", title = "New Show", startDate = 100L, endDate = 500L)),
        )

        val programs = dao.getProgramsInWindow(0L, 600L)
        assertEquals(1, programs.size)
        assertEquals("New Show", programs[0].title)
    }
}
