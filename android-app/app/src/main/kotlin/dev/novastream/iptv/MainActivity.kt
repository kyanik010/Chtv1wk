package dev.novastream.iptv

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.novastream.core.common.DeviceProfileDetector
import dev.novastream.core.designsystem.ChilphoneBottomNavBar
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneTopHeader
import dev.novastream.core.designsystem.ChillioBackground
import dev.novastream.core.designsystem.ChillioTheme
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.HomeTabId
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.Profile
import dev.novastream.feature.epg.EpgScreen
import dev.novastream.feature.home.HomeScreen
import dev.novastream.feature.live.LiveScreen
import dev.novastream.feature.onboarding.AddAccountScreen
import dev.novastream.feature.onboarding.OnboardingScreen
import dev.novastream.feature.player.PlayerScreen
import dev.novastream.feature.profiles.ProfilesScreen
import dev.novastream.feature.search.SearchScreen
import dev.novastream.feature.settings.SettingsScreen
import dev.novastream.feature.vod.FavoritesScreen
import dev.novastream.feature.vod.MovieDetailScreen
import dev.novastream.feature.vod.MoviesScreen
import dev.novastream.feature.vod.SeriesDetailScreen
import dev.novastream.feature.vod.SeriesScreen
import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable data object Onboarding : Route
    @Serializable data object AddAccount : Route
    @Serializable data object Profiles : Route
    @Serializable data object Home : Route
    @Serializable data object Live : Route
    @Serializable data object Movies : Route
    @Serializable data object Series : Route
    @Serializable data object Favorites : Route
    @Serializable data class MovieDetail(val serverId: Long, val movieId: String) : Route
    @Serializable data class SeriesDetail(val serverId: Long, val seriesId: String) : Route
    @Serializable data object Epg : Route
    @Serializable data object Search : Route
    @Serializable data object Settings : Route
    @Serializable data class Player(
        val itemKey: String,
        val itemTypeName: String,
        val title: String,
        val url: String,
        val subtitle: String? = null,
        val posterUrl: String? = null,
        val startPositionMs: Long = 0L,
        val isLive: Boolean = false,
        val userAgent: String? = null,
        val serverId: Long? = null,
        val seriesId: String? = null,
        val currentEpisodeId: String? = null,
    ) : Route
}

class MainActivity : AppCompatActivity() {
    private var pendingDeepLink by mutableStateOf<Route.Player?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val obsidian = ChilphoneColors.Obsidian.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(obsidian),
            navigationBarStyle = SystemBarStyle.dark(obsidian),
        )
        pendingDeepLink = parseDeepLink(intent)
        val container = (application as NovaStreamApplication).container

        setContent {
            val loadedPrefs by container.profileRepository.preferences.collectAsState(initial = null)
            val loadedProfiles by container.profileRepository.profiles.collectAsState(initial = null)
            val effectivePrefs = loadedPrefs ?: AppPreferences()
            val configuration = LocalConfiguration.current
            val deviceProfile = remember(configuration.screenWidthDp, effectivePrefs.inputModePreference) {
                DeviceProfileDetector.detect(
                    this@MainActivity,
                    configuration.screenWidthDp,
                    effectivePrefs.inputModePreference,
                )
            }

            LaunchedEffect(Unit) {
                container.profileRepository.ensureDefaultProfile()
                container.profileRepository.clearAutoSelectIfInvalid()
            }

            ChillioTheme(
                appTheme = effectivePrefs.theme,
                language = effectivePrefs.language,
                deviceProfile = deviceProfile,
            ) {
                ChillioBackground {
                    val readyPrefs = loadedPrefs
                    val readyProfiles = loadedProfiles
                    if (readyPrefs == null || readyProfiles == null) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            LoadingStateView(stringResource(DsR.string.onboarding_loading))
                        }
                    } else {
                        ChilphoneAppShell(
                            container = container,
                            prefs = readyPrefs,
                            profiles = readyProfiles,
                            deepLinkPlayer = pendingDeepLink,
                            onDeepLinkConsumed = { pendingDeepLink = null },
                            onApplyLanguage = { lang: AppLanguage ->
                                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang.tag))
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)?.let { pendingDeepLink = it }
    }

    private fun parseDeepLink(intent: Intent?): Route.Player? {
        val uri = intent?.data ?: return null
        val schemeOk = uri.scheme == "chilphone" || uri.scheme == "chillio" || uri.scheme == "novastream"
        if (!schemeOk || uri.host != "play") return null
        val streamUrl = uri.getQueryParameter("url")?.trim().orEmpty()
        if (streamUrl.isBlank()) return null
        val isLive = uri.getQueryParameter("live")?.toBooleanStrictOrNull() ?: true
        val title = uri.getQueryParameter("title")?.takeIf { it.isNotBlank() } ?: "Stream"
        return Route.Player(
            itemKey = "deeplink_${streamUrl.hashCode()}",
            itemTypeName = if (isLive) MediaItemType.LIVE.name else MediaItemType.MOVIE.name,
            title = title,
            url = streamUrl,
            isLive = isLive,
        )
    }
}

/**
 * Chilphone Portrait-First Navigation Shell:
 * - Compact obsidian top header (Chillio logo + Search / Settings / Profile Avatar)
 * - Thumb-reachable bottom navigation bar (Home / Live / Movies / Shows / Guide)
 * - Automatically hides chrome on full-bleed flows (Onboarding, AddAccount, Profiles, Details, Player)
 * - Preserves TabBarLayoutPreference customization, deep links, and saved state.
 */
@Composable
private fun ChilphoneAppShell(
    container: AppContainer,
    prefs: AppPreferences,
    profiles: List<Profile>,
    deepLinkPlayer: Route.Player?,
    onDeepLinkConsumed: () -> Unit,
    onApplyLanguage: (AppLanguage) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val activeProfile = profiles.firstOrNull { it.id == prefs.activeProfileId } ?: profiles.firstOrNull()

    val isFullScreenRoute = destination?.let { d ->
        d.hasRoute<Route.Onboarding>() ||
            d.hasRoute<Route.AddAccount>() ||
            d.hasRoute<Route.Profiles>() ||
            d.hasRoute<Route.Player>() ||
            d.hasRoute<Route.MovieDetail>() ||
            d.hasRoute<Route.SeriesDetail>()
    } ?: true

    val hideTopBar = isFullScreenRoute || destination?.hasRoute<Route.Settings>() == true || destination?.hasRoute<Route.Favorites>() == true
    val hideBottomBar = isFullScreenRoute

    val homeActive = destination?.hasRoute<Route.Home>() == true
    val activeTab: HomeTabId? = when {
        destination?.hasRoute<Route.Live>() == true -> HomeTabId.LIVE
        destination?.hasRoute<Route.Movies>() == true -> HomeTabId.MOVIES
        destination?.hasRoute<Route.Series>() == true -> HomeTabId.SHOWS
        destination?.hasRoute<Route.Epg>() == true -> HomeTabId.TV_GUIDE
        else -> null
    }

    val searchActive = destination?.hasRoute<Route.Search>() == true
    val settingsActive = destination?.hasRoute<Route.Settings>() == true

    val navigateToPlayer: (PlaybackRequest) -> Unit = { req ->
        navController.navigate(
            Route.Player(
                itemKey = req.itemKey,
                itemTypeName = req.itemType.name,
                title = req.title,
                url = req.url,
                subtitle = req.subtitle,
                posterUrl = req.posterUrl,
                startPositionMs = req.startPositionMs,
                isLive = req.isLive,
                userAgent = req.userAgent,
                serverId = req.serverId,
                seriesId = req.seriesId,
                currentEpisodeId = req.currentEpisodeId,
            ),
        )
    }

    val navigateHome: () -> Unit = {
        navController.navigate(Route.Home) {
            popUpTo<Route.Home> { inclusive = false }
            launchSingleTop = true
        }
    }

    val navigateTopTab: (HomeTabId) -> Unit = { tab ->
        val target: Route = when (tab) {
            HomeTabId.LIVE -> Route.Live
            HomeTabId.MOVIES -> Route.Movies
            HomeTabId.SHOWS -> Route.Series
            HomeTabId.TV_GUIDE -> Route.Epg
        }
        navController.navigate(target) {
            popUpTo<Route.Home> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(deepLinkPlayer) {
        if (deepLinkPlayer != null) {
            navController.navigate(deepLinkPlayer)
            onDeepLinkConsumed()
        }
    }

    val autoSelectProfile = remember {
        prefs.autoSelectProfileId?.let { id -> profiles.firstOrNull { it.id == id } }
    }
    LaunchedEffect(Unit) {
        if (autoSelectProfile != null && autoSelectProfile.passcodeHash == null) {
            container.profileRepository.setActiveProfile(autoSelectProfile.id)
        }
    }
    val startRoute: Route = remember {
        when {
            !prefs.onboardingCompleted -> Route.Onboarding
            autoSelectProfile != null && autoSelectProfile.passcodeHash != null -> Route.Profiles
            else -> Route.Home
        }
    }

    val isPlayerRoute = destination?.hasRoute<Route.Player>() == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (!isPlayerRoute) Modifier.statusBarsPadding() else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isPlayerRoute) Modifier.navigationBarsPadding() else Modifier),
        ) {
            if (!hideTopBar) {
                ChilphoneTopHeader(
                    searchActive = searchActive,
                    settingsActive = settingsActive,
                    profileName = activeProfile?.name,
                    onLogoClick = navigateHome,
                    onOpenSearch = {
                        navController.navigate(Route.Search) {
                            popUpTo<Route.Home> { saveState = true }
                            launchSingleTop = true
                        }
                    },
                    onOpenProfiles = {
                        navController.navigate(Route.Profiles) {
                            launchSingleTop = true
                        }
                    },
                    onOpenSettings = {
                        navController.navigate(Route.Settings) {
                            popUpTo<Route.Home> { saveState = true }
                            launchSingleTop = true
                        }
                    },
                )
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                NavHost(
                    navController = navController,
                    startDestination = startRoute,
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(140)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(160)) },
                    popExitTransition = { fadeOut(animationSpec = tween(120)) },
                ) {
                    composable<Route.Onboarding> {
                        OnboardingScreen(
                            onGetStarted = {
                                navController.navigate(Route.Home) {
                                    popUpTo<Route.Onboarding> { inclusive = true }
                                }
                            },
                            onAddAccount = { navController.navigate(Route.AddAccount) },
                        )
                    }
                    composable<Route.AddAccount> {
                        AddAccountScreen(
                            accountRepository = container.accountRepository,
                            epgRepository = container.epgRepository,
                            profileRepository = container.profileRepository,
                            onDone = {
                                navController.navigate(Route.Home) {
                                    popUpTo(navController.graph.id) { inclusive = true }
                                }
                            },
                            onCancel = { navController.popBackStack() },
                        )
                    }
                    composable<Route.Profiles> {
                        ProfilesScreen(
                            profileRepository = container.profileRepository,
                            onProfileSelected = {
                                navController.navigate(Route.Home) {
                                    popUpTo<Route.Profiles> { inclusive = true }
                                }
                            },
                        )
                    }
                    composable<Route.Home> {
                        HomeScreen(
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onAddAccount = { navController.navigate(Route.AddAccount) },
                            onOpenLive = { navigateTopTab(HomeTabId.LIVE) },
                            onOpenMovies = { navigateTopTab(HomeTabId.MOVIES) },
                            onOpenSeries = { navigateTopTab(HomeTabId.SHOWS) },
                            onOpenEpg = { navigateTopTab(HomeTabId.TV_GUIDE) },
                            onOpenFavorites = { navController.navigate(Route.Favorites) },
                            onOpenMovieDetail = { sId, mId -> navController.navigate(Route.MovieDetail(sId, mId)) },
                            onOpenSeriesDetail = { sId, srId -> navController.navigate(Route.SeriesDetail(sId, srId)) },
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.Live> {
                        LiveScreen(
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.Movies> {
                        MoviesScreen(
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onOpenMovieDetail = { sId, mId -> navController.navigate(Route.MovieDetail(sId, mId)) },
                        )
                    }
                    composable<Route.Series> {
                        SeriesScreen(
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onOpenSeriesDetail = { sId, srId -> navController.navigate(Route.SeriesDetail(sId, srId)) },
                        )
                    }
                    composable<Route.Favorites> {
                        FavoritesScreen(
                            profileRepository = container.profileRepository,
                            onBack = { navController.popBackStack() },
                            onOpenMovieDetail = { sId, mId -> navController.navigate(Route.MovieDetail(sId, mId)) },
                            onOpenSeriesDetail = { sId, srId -> navController.navigate(Route.SeriesDetail(sId, srId)) },
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.MovieDetail> { entry ->
                        val args = entry.toRoute<Route.MovieDetail>()
                        MovieDetailScreen(
                            serverId = args.serverId,
                            movieId = args.movieId,
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onBack = { navController.popBackStack() },
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.SeriesDetail> { entry ->
                        val args = entry.toRoute<Route.SeriesDetail>()
                        SeriesDetailScreen(
                            serverId = args.serverId,
                            seriesId = args.seriesId,
                            accountRepository = container.accountRepository,
                            profileRepository = container.profileRepository,
                            onBack = { navController.popBackStack() },
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.Epg> {
                        EpgScreen(
                            accountRepository = container.accountRepository,
                            epgRepository = container.epgRepository,
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.Search> {
                        SearchScreen(
                            metadataRepository = container.metadataRepository,
                            epgRepository = container.epgRepository,
                            profileRepository = container.profileRepository,
                            onOpenMovieDetail = { sId, mId -> navController.navigate(Route.MovieDetail(sId, mId)) },
                            onOpenSeriesDetail = { sId, srId -> navController.navigate(Route.SeriesDetail(sId, srId)) },
                            onPlay = navigateToPlayer,
                        )
                    }
                    composable<Route.Settings> {
                        SettingsScreen(
                            accountRepository = container.accountRepository,
                            epgRepository = container.epgRepository,
                            metadataRepository = container.metadataRepository,
                            profileRepository = container.profileRepository,
                            onAddAccount = { navController.navigate(Route.AddAccount) },
                            onApplyLanguage = onApplyLanguage,
                            onOpenProfiles = { navController.navigate(Route.Profiles) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable<Route.Player> { entry ->
                        val args = entry.toRoute<Route.Player>()
                        val itemType = runCatching { MediaItemType.valueOf(args.itemTypeName) }.getOrDefault(MediaItemType.LIVE)
                        PlayerScreen(
                            request = PlaybackRequest(
                                itemKey = args.itemKey,
                                itemType = itemType,
                                title = args.title,
                                subtitle = args.subtitle,
                                url = args.url,
                                posterUrl = args.posterUrl,
                                startPositionMs = args.startPositionMs,
                                isLive = args.isLive,
                                userAgent = args.userAgent,
                                serverId = args.serverId,
                                seriesId = args.seriesId,
                                currentEpisodeId = args.currentEpisodeId,
                            ),
                            okHttpClient = container.okHttpClient,
                            accountRepository = container.accountRepository,
                            epgRepository = container.epgRepository,
                            profileRepository = container.profileRepository,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }

            if (!hideBottomBar) {
                ChilphoneBottomNavBar(
                    visibleTabs = prefs.tabBarLayout.visibleTabs,
                    homeActive = homeActive,
                    activeTab = activeTab,
                    onSelectHome = navigateHome,
                    onSelectTab = navigateTopTab,
                )
            }
        }
    }
}
