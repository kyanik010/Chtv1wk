package dev.novastream.core.model

import dev.novastream.core.common.InputModePreference
import kotlinx.serialization.Serializable

@Serializable enum class AccountType { XTREAM, M3U_URL, M3U_FILE, WEBDAV, FTP }

@Serializable
data class Account(
    val id: String,
    val nickname: String,
    val type: AccountType,
    val serverUrl: String,
    val epgUrl: String? = null,
    val userAgent: String? = null,
    val lastSyncEpochMs: Long = 0L,
    val expiresEpochMs: Long? = null,
    val maxConnections: Int? = null,
    val activeConnections: Int? = null,
    val statusText: String = "Active",
    val isEnabled: Boolean = true,
)

data class AccountCredentials(val username: String = "", val password: String = "", val bearerToken: String = "")

@Serializable enum class CategoryMediaType { LIVE, MOVIE, SERIES }

data class MediaCategory(val id: String, val serverId: Long, val name: String, val displayOrder: Int, val type: CategoryMediaType)

data class LiveChannel(
    val id: String, val serverId: Long, val name: String, val categoryId: String,
    val logoUrl: String?, val playbackUrl: String, val epgChannelId: String?,
    val is4k: Boolean, val isAdult: Boolean, val catchupHours: Int,
    val addedEpochMs: Long, val displayOrder: Int,
)

data class VodMovie(
    val id: String, val serverId: Long, val name: String, val categoryId: String,
    val streamExtension: String, val playbackUrl: String, val posterUrl: String?,
    val backdropUrl: String? = null, val overview: String = "", val year: Int? = null,
    val rating: Double? = null, val genre: String = "", val language: String = "",
    val tmdbId: Int? = null, val runtimeMinutes: Int? = null, val addedEpochMs: Long = 0L,
)

data class VodSeries(
    val id: String, val serverId: Long, val name: String, val categoryId: String,
    val posterUrl: String?, val backdropUrl: String? = null, val overview: String = "",
    val airYear: String = "", val rating: Double? = null, val genre: String = "",
    val language: String = "", val tmdbId: Int? = null, val lastModifiedEpochMs: Long = 0L,
)

data class VodEpisode(
    val id: String, val serverId: Long, val seriesId: String, val seasonNumber: Int,
    val episodeNumber: Int, val title: String, val overview: String = "",
    val stillUrl: String? = null, val streamExtension: String, val playbackUrl: String,
    val runtimeMinutes: Int? = null,
)

data class EpgChannel(val uid: String, val channelId: String, val sourceId: Long, val displayNames: List<String>)
data class EpgProgram(val id: Long, val channelUid: String, val title: String, val description: String, val startEpochMs: Long, val endEpochMs: Long, val imageUrl: String? = null)

@Serializable enum class MediaItemType { LIVE, MOVIE, SERIES, EPISODE }

@Serializable
data class Profile(
    val id: String, val name: String, val avatarKey: String = "orbit",
    val passcodeHash: String? = null, val passcodeSalt: String? = null,
    val isKidsRestricted: Boolean = false, val isPinnedAutoSelect: Boolean = false,
    val createdEpochMs: Long = 0L,
)

@Serializable
data class FavoriteItem(
    val profileId: String, val itemKey: String, val itemType: MediaItemType,
    val title: String, val posterUrl: String? = null, val playbackUrl: String? = null,
    val addedEpochMs: Long = 0L,
)

@Serializable
data class WatchState(
    val profileId: String, val itemKey: String, val itemType: MediaItemType,
    val title: String, val posterUrl: String? = null, val playbackUrl: String,
    val positionMs: Long, val durationMs: Long, val updatedEpochMs: Long,
    val isCompleted: Boolean = false,
)

@Serializable
data class CustomFolder(val id: String, val profileId: String, val name: String, val sortOrder: Int = 0, val itemKeys: List<String> = emptyList())

@Serializable
enum class AppTheme(val wireKey: String, val displayLabel: String) {
    LUMINARA("luminara", "Luminara"),
    SYSTEM_DARK("systemDark", "System Dark"),
    MIDNIGHT("midnight", "Midnight"),
    BLURISH("blurish", "Blurish"),
    ORIGINAL("original", "Chillio Original"),
    ORIGINAL_LIGHT("originalLight", "Chillio Original Light"),
    WATCHIO("watchio", "Watchio"),
    LAVENDER_DREAM("lavenderDream", "Lavender Dream"),
    FOREST("forest", "Forest"),
    BAMBOO("bamboo", "Bamboo"),
    GOLDMEMBER("goldmember", "Goldmember"),
}

@Serializable
enum class HomeTabId { LIVE, MOVIES, SHOWS, TV_GUIDE }

@Serializable
data class TabBarLayoutPreference(
    val order: List<HomeTabId> = listOf(HomeTabId.LIVE, HomeTabId.MOVIES, HomeTabId.SHOWS, HomeTabId.TV_GUIDE),
    val hidden: Set<HomeTabId> = emptySet(),
) {
    val visibleTabs: List<HomeTabId>
        get() = order.filterNot { it in hidden }.ifEmpty { listOf(HomeTabId.LIVE) }
}

@Serializable
data class PosterLayoutPreference(
    val showTitles: Boolean = true,
    val showWatched: Boolean = true,
    val showYear: Boolean = true,
)

@Serializable
enum class MediaDetailsStylePreference { IMMERSIVE, COMPACT }
@Serializable enum class AppLanguage(val tag: String) { ENGLISH("en"), ARABIC("ar") }
@Serializable enum class AspectRatioMode { FIT, FILL, ZOOM, RATIO_16_9, RATIO_4_3 }
@Serializable enum class PlayerEngineType { MEDIA3, MPV, EXTERNAL }
@Serializable enum class MediaSortOrder { PROVIDER, ALPHABETICAL, DATE_ADDED, DATE_RELEASED, RATING }

@Serializable
enum class ParentalRatingLevel(val maxAge: Int) {
    PRESCHOOL(3),
    GENERAL(6),
    PARENTAL_GUIDANCE(10),
    OLDER_CHILDREN(12),
    TEENS(14),
    MATURE(17),
    ADULTS_ONLY(21),
}

@Serializable
enum class AccountRefreshFrequency(val hours: Int) {
    EVERY_HOUR(1),
    EVERY_6_HOURS(6),
    EVERY_12_HOURS(12),
    DAILY(24),
    MANUAL(0),
}

@Serializable
enum class MpvHwdecMode(val mpvOption: String) {
    AUTO("auto-safe"),
    COPY("mediacodec-copy"),
    DIRECT("mediacodec"),
    NO("no"),
}

@Serializable
enum class AudioChannelsMode(val mpvOption: String) {
    AUTO("auto-safe"),
    STEREO("stereo"),
    SURROUND_5_1("5.1"),
    SURROUND_7_1("7.1"),
}

@Serializable
data class SubtitleStyle(
    val fontSizeSp: Float = 18f,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val backgroundAlpha: Float = 0.55f,
    val bold: Boolean = false,
    val bottomPaddingFraction: Float = 0.08f,
)

@Serializable
data class PlayerPreferences(
    val engineType: PlayerEngineType = PlayerEngineType.MEDIA3,
    val fallbackToNextPlayer: Boolean = true,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val playbackSpeed: Float = 1.0f,
    val autoPlayNextEpisode: Boolean = true,
    val autoPlayCountdownSeconds: Int = 10,
    val resumeLastPosition: Boolean = true,
    val autoFrameRateOnTv: Boolean = false,
    val hardwareDecoding: Boolean = true,
    val audioDelayMs: Int = 0,
    val preferredAudioLang: String = "en",
    val preferredSubtitleLang: String = "ar",
    val subtitlesEnabled: Boolean = true,
    val subtitleStyle: SubtitleStyle = SubtitleStyle(),
    val showPlaybackStats: Boolean = false,
    val externalPlayerPackage: String? = null,
    val reconnectAttempts: Int = 3,
    val bufferModeBalanced: Boolean = true,
    val mpvHwdec: MpvHwdecMode = MpvHwdecMode.AUTO,
    val mpvDeinterlace: Boolean = false,
    val mpvToneMapping: Boolean = true,
    val tunneledPlayback: Boolean = false,
    val audioChannels: AudioChannelsMode = AudioChannelsMode.AUTO,
    val audioSpdifPassthrough: Boolean = false,
)

@Serializable
data class AppPreferences(
    val theme: AppTheme = AppTheme.BLURISH,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val inputModePreference: InputModePreference = InputModePreference.AUTO,
    val onboardingCompleted: Boolean = false,
    val activeProfileId: String? = null,
    val hideAdultContent: Boolean = true,
    val parentalPinEnabled: Boolean = false,
    val epgAutoLoadOnStartup: Boolean = true,
    val defaultSortOrder: MediaSortOrder = MediaSortOrder.PROVIDER,
    val liveSortOrder: MediaSortOrder = MediaSortOrder.PROVIDER,
    val player: PlayerPreferences = PlayerPreferences(),
    val tmdbBaseUrlEnabled: Boolean = false,
    val traktEnabled: Boolean = false,
    val openSubtitlesEnabled: Boolean = false,
    val mdbListEnabled: Boolean = false,
    val tabBarLayout: TabBarLayoutPreference = TabBarLayoutPreference(),
    val posterLayout: PosterLayoutPreference = PosterLayoutPreference(),
    val mediaDetailsStyle: MediaDetailsStylePreference = MediaDetailsStylePreference.IMMERSIVE,
    val autoSelectProfileId: String? = null,
    val openSubtitlesLanguage: String = "en",
    val hiddenCategoryIds: Set<String> = emptySet(),
    val liveNamingCleanupsEnabled: Boolean = true,
    val liveNamingEmojisEnabled: Boolean = false,
    val maxParentalRating: ParentalRatingLevel = ParentalRatingLevel.ADULTS_ONLY,
    val liveCategoriesSortOrder: MediaSortOrder = MediaSortOrder.PROVIDER,
    val liveChannelsSortOrder: MediaSortOrder = MediaSortOrder.PROVIDER,
    val accountRefreshFrequency: AccountRefreshFrequency = AccountRefreshFrequency.DAILY,
)

data class PlaybackRequest(
    val itemKey: String, val itemType: MediaItemType, val title: String,
    val subtitle: String? = null, val url: String, val posterUrl: String? = null,
    val startPositionMs: Long = 0L, val isLive: Boolean = false, val userAgent: String? = null,
    val serverId: Long? = null,
    val seriesId: String? = null,
    val currentEpisodeId: String? = null,
    val headers: Map<String, String> = emptyMap(),
)
