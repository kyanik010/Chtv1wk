package dev.novastream.iptv

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.novastream.core.common.AppDispatchers
import dev.novastream.core.database.epg.EpgDatabase
import dev.novastream.core.database.media.MediaContentDatabase
import dev.novastream.core.datastore.EncryptedCredentialStore
import dev.novastream.core.datastore.LocalPreferencesStore
import dev.novastream.core.network.HttpClientFactory
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import okhttp3.OkHttpClient

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val dispatchers = AppDispatchers()
    val okHttpClient: OkHttpClient = HttpClientFactory.create(appContext)
    val prefsStore = LocalPreferencesStore(appContext)
    val secretStore = EncryptedCredentialStore(appContext)

    val mediaDatabase: MediaContentDatabase = Room.databaseBuilder(
        appContext,
        MediaContentDatabase::class.java,
        MediaContentDatabase.DB_NAME,
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .fallbackToDestructiveMigration(dropAllTables = false)
        .build()

    val epgDatabase: EpgDatabase = Room.databaseBuilder(
        appContext,
        EpgDatabase::class.java,
        EpgDatabase.DB_NAME,
    )
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .fallbackToDestructiveMigration(dropAllTables = false)
        .build()

    val accountRepository = AccountRepository(
        mediaDb = mediaDatabase,
        prefsStore = prefsStore,
        secretStore = secretStore,
        okHttpClient = okHttpClient,
        dispatchers = dispatchers,
    )

    val epgRepository = EpgRepository(
        epgDatabase = epgDatabase,
        okHttpClient = okHttpClient,
        dispatchers = dispatchers,
    )

    val metadataRepository = MetadataRepository(
        mediaDb = mediaDatabase,
        prefsStore = prefsStore,
        secretStore = secretStore,
        okHttpClient = okHttpClient,
        dispatchers = dispatchers,
    )

    val profileRepository = ProfileRepository(prefsStore = prefsStore)
}
