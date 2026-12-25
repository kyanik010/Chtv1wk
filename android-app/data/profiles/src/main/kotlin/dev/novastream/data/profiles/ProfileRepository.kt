package dev.novastream.data.profiles

import dev.novastream.core.datastore.LocalPreferencesStore
import dev.novastream.core.datastore.PasscodeHasher
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CustomFolder
import dev.novastream.core.model.FavoriteItem
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.Profile
import dev.novastream.core.model.WatchState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class ProfileRepository(private val prefsStore: LocalPreferencesStore) {
    val preferences: Flow<AppPreferences> = prefsStore.appPreferences
    val profiles: Flow<List<Profile>> = prefsStore.profiles
    val favorites: Flow<List<FavoriteItem>> = prefsStore.favorites
    val watchStates: Flow<List<WatchState>> = prefsStore.watchStates
    val customFolders: Flow<List<CustomFolder>> = prefsStore.customFolders

    suspend fun ensureDefaultProfile(): Profile {
        val current = prefsStore.profiles.first()
        if (current.isNotEmpty()) {
            val activeId = prefsStore.appPreferences.first().activeProfileId
            return current.firstOrNull { it.id == activeId } ?: current.first()
        }
        val def = Profile("default_profile", "Main", "orbit", createdEpochMs = System.currentTimeMillis())
        prefsStore.updateProfiles { listOf(def) }
        prefsStore.updateAppPreferences { it.copy(activeProfileId = def.id) }
        return def
    }

    suspend fun createProfile(name: String, avatarKey: String, optionalPin: String?): Profile {
        val hashed = optionalPin?.takeIf { it.length >= 4 }?.let { PasscodeHasher.hash(it) }
        val profile = Profile(UUID.randomUUID().toString(), name.trim().ifBlank { "Profile" }, avatarKey, hashed?.hashHex, hashed?.saltHex, createdEpochMs = System.currentTimeMillis())
        prefsStore.updateProfiles { it + profile }
        return profile
    }

    fun verifyPin(profile: Profile, candidatePin: String): Boolean {
        val hash = profile.passcodeHash ?: return true
        val salt = profile.passcodeSalt ?: return false
        return PasscodeHasher.verify(candidatePin, hash, salt)
    }

    suspend fun setActiveProfile(profileId: String) = prefsStore.updateAppPreferences { it.copy(activeProfileId = profileId) }

    suspend fun updateProfile(profileId: String, name: String, avatarKey: String) {
        val cleanName = name.trim()
        prefsStore.updateProfiles { list ->
            list.map {
                if (it.id == profileId) it.copy(name = cleanName.ifBlank { it.name }, avatarKey = avatarKey) else it
            }
        }
    }

    suspend fun changeProfilePin(profileId: String, newPin: String?) {
        val clean = newPin?.trim().orEmpty()
        val hashed = if (clean.length >= 4) PasscodeHasher.hash(clean) else null
        prefsStore.updateProfiles { list ->
            list.map {
                if (it.id == profileId) it.copy(passcodeHash = hashed?.hashHex, passcodeSalt = hashed?.saltHex) else it
            }
        }
    }

    suspend fun deleteProfile(profileId: String): Boolean {
        val current = prefsStore.profiles.first()
        if (current.size <= 1) return false
        val remaining = current.filterNot { it.id == profileId }
        if (remaining.size == current.size) return false
        prefsStore.updateProfiles { remaining }
        prefsStore.updateAppPreferences { prefs ->
            prefs.copy(
                activeProfileId = if (prefs.activeProfileId == profileId) remaining.firstOrNull()?.id else prefs.activeProfileId,
                autoSelectProfileId = if (prefs.autoSelectProfileId == profileId) null else prefs.autoSelectProfileId,
            )
        }
        prefsStore.updateFavorites { list -> list.filterNot { it.profileId == profileId } }
        prefsStore.updateWatchStates { list -> list.filterNot { it.profileId == profileId } }
        prefsStore.updateCustomFolders { list -> list.filterNot { it.profileId == profileId } }
        return true
    }

    suspend fun clearAutoSelectIfInvalid() {
        val prefs = prefsStore.appPreferences.first()
        val autoId = prefs.autoSelectProfileId ?: return
        val profiles = prefsStore.profiles.first()
        if (profiles.none { it.id == autoId }) {
            prefsStore.updateAppPreferences { it.copy(autoSelectProfileId = null) }
        }
    }

    suspend fun toggleHiddenCategory(categoryKey: String) {
        prefsStore.updateAppPreferences { prefs ->
            val updated = if (categoryKey in prefs.hiddenCategoryIds) prefs.hiddenCategoryIds - categoryKey else prefs.hiddenCategoryIds + categoryKey
            prefs.copy(hiddenCategoryIds = updated)
        }
    }
    suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) = prefsStore.updateAppPreferences(transform)

    suspend fun toggleFavorite(profileId: String, itemKey: String, itemType: MediaItemType, title: String, posterUrl: String? = null, playbackUrl: String? = null) {
        prefsStore.updateFavorites { current ->
            if (current.any { it.profileId == profileId && it.itemKey == itemKey }) current.filterNot { it.profileId == profileId && it.itemKey == itemKey }
            else current + FavoriteItem(profileId, itemKey, itemType, title, posterUrl, playbackUrl, System.currentTimeMillis())
        }
    }

    suspend fun saveWatchState(state: WatchState) {
        prefsStore.updateWatchStates { current -> (listOf(state) + current.filterNot { it.profileId == state.profileId && it.itemKey == state.itemKey }).take(100) }
    }

    suspend fun createFolder(profileId: String, name: String) {
        prefsStore.updateCustomFolders { it + CustomFolder(UUID.randomUUID().toString(), profileId, name.trim().ifBlank { "Folder" }) }
    }

    suspend fun deleteFolder(folderId: String) = prefsStore.updateCustomFolders { list -> list.filterNot { it.id == folderId } }

    suspend fun addItemToFolder(folderId: String, itemKey: String) {
        prefsStore.updateCustomFolders { list ->
            list.map { if (it.id == folderId && itemKey !in it.itemKeys) it.copy(itemKeys = it.itemKeys + itemKey) else it }
        }
    }

    suspend fun toggleItemInFolder(folderId: String, itemKey: String) {
        prefsStore.updateCustomFolders { list ->
            list.map {
                if (it.id != folderId) it
                else if (itemKey in it.itemKeys) it.copy(itemKeys = it.itemKeys - itemKey)
                else it.copy(itemKeys = it.itemKeys + itemKey)
            }
        }
    }
}
