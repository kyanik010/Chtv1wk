package dev.novastream.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.novastream.core.model.Account
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CustomFolder
import dev.novastream.core.model.FavoriteItem
import dev.novastream.core.model.Profile
import dev.novastream.core.model.WatchState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "novastream_prefs")

class LocalPreferencesStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val keyPrefs = stringPreferencesKey("app_preferences_json")
    private val keyAccounts = stringPreferencesKey("accounts_json")
    private val keyProfiles = stringPreferencesKey("profiles_json")
    private val keyFavorites = stringPreferencesKey("favorites_json")
    private val keyWatchStates = stringPreferencesKey("watch_states_json")
    private val keyFolders = stringPreferencesKey("custom_folders_json")

    val appPreferences: Flow<AppPreferences> = decodeFlow(keyPrefs, AppPreferences())
    val accounts: Flow<List<Account>> = decodeFlow(keyAccounts, emptyList())
    val profiles: Flow<List<Profile>> = decodeFlow(keyProfiles, emptyList())
    val favorites: Flow<List<FavoriteItem>> = decodeFlow(keyFavorites, emptyList())
    val watchStates: Flow<List<WatchState>> = decodeFlow(keyWatchStates, emptyList())
    val customFolders: Flow<List<CustomFolder>> = decodeFlow(keyFolders, emptyList())

    suspend fun updateAppPreferences(transform: (AppPreferences) -> AppPreferences) = updateKey(keyPrefs, AppPreferences(), transform)
    suspend fun updateAccounts(transform: (List<Account>) -> List<Account>) = updateKey(keyAccounts, emptyList(), transform)
    suspend fun updateProfiles(transform: (List<Profile>) -> List<Profile>) = updateKey(keyProfiles, emptyList(), transform)
    suspend fun updateFavorites(transform: (List<FavoriteItem>) -> List<FavoriteItem>) = updateKey(keyFavorites, emptyList(), transform)
    suspend fun updateWatchStates(transform: (List<WatchState>) -> List<WatchState>) = updateKey(keyWatchStates, emptyList(), transform)
    suspend fun updateCustomFolders(transform: (List<CustomFolder>) -> List<CustomFolder>) = updateKey(keyFolders, emptyList(), transform)

    private inline fun <reified T> decodeFlow(key: Preferences.Key<String>, default: T): Flow<T> =
        context.appDataStore.data
            .map { prefs -> prefs[key] }
            .distinctUntilChanged()
            .map { raw ->
                if (raw == null) default
                else runCatching { json.decodeFromString<T>(raw) }.getOrNull() ?: default
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    private suspend inline fun <reified T> updateKey(key: Preferences.Key<String>, default: T, crossinline transform: (T) -> T) {
        context.appDataStore.edit { prefs ->
            val current = prefs[key]?.let { raw -> runCatching { json.decodeFromString<T>(raw) }.getOrNull() } ?: default
            val updated = transform(current)
            if (updated != current) {
                prefs[key] = json.encodeToString(updated)
            }
        }
    }
}
