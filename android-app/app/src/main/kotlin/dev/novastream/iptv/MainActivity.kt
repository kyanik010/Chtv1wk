package dev.novastream.iptv

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.novastream.core.common.DeviceProfileDetector
import dev.novastream.core.designsystem.NovaStreamBackground
import dev.novastream.core.designsystem.NovaStreamLogo
import dev.novastream.core.designsystem.NovaStreamTheme
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.feature.epg.EpgScreen
import dev.novastream.feature.home.HomeScreen
import dev.novastream.feature.live.LiveScreen
import dev.novastream.feature.onboarding.AddAccountScreen
import dev.novastream.feature.onboarding.OnboardingScreen
import dev.novastream.feature.player.PlayerScreen
import dev.novastream.feature.profiles.ProfilesScreen
import dev.novastream.feature.search.SearchScreen
import dev.novastream.feature.settings.SettingsScreen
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
    ) : Route
}

private data class RailDestination(val route: Route, val icon: ImageVector, val labelRes: Int)

class MainActivity : AppCompatActivity() {
    private var pendingDeepLink by mutableStateOf<Route.Player?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink = parseDeepLink(intent)
        val container = (application as NovaStreamApplication).container

        setContent {
            val prefs by container.profileRepository.preferences.collectAsState(initial = AppPreferences())
            val configuration = LocalConfiguration.current
            val deviceProfile = remember(configuration.screenWidthDp, prefs.inputModePreference) {
                DeviceProfileDetector.detect(this@MainActivity, configuration.screenWidthDp, prefs.inputModePreference)
            }

            LaunchedEffect(Unit) {
                container.profileRepository.ensureDefaultProfile()
            }

            NovaStreamTheme(
                appTheme = prefs.theme,
                language = prefs.language,
                deviceProfile = deviceProfile,
            ) {
                NovaStreamBackground {
                    NovaStreamAppShell(
                        container = container,
                        onboardingCompleted = prefs.onboardingCompleted,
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseDeepLink(intent)?.let { pendingDeepLink = it }
    }

    private fun parseDeepLink(intent: Intent?): Route.Player? {
        val uri = intent?.data ?: return null
        if (uri.scheme != "novastream" || uri.host != "play") return null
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

@Composable
private fun NovaStreamAppShell(
    container: AppContainer,
    onboardingCompleted: Boolean,
    deepLinkPlayer: Route.Player?,
    onDeepLinkConsumed: () -> Unit,
    onApplyLanguage: (AppLanguage) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val railItems = remember {
        listOf(
            RailDestination(Route.Home, Icons.Rounded.Home, DsR.string.nav_home),
            RailDestination(Route.Live, Icons.Rounded.LiveTv, DsR.string.nav_live),
            RailDestination(Route.Movies, Icons.Rounded.Movie, DsR.string.nav_movies),
            RailDestination(Route.Series, Icons.Rounded.Tv, DsR.string.nav_series),
            RailDestination(Route.Epg, Icons.Rounded.CalendarMonth, DsR.string.nav_epg),
            RailDestination(Route.Search, Icons.Rounded.Search, DsR.string.nav_search),
            RailDestination(Route.Profiles, Icons.Rounded.Person, DsR.string.nav_profiles),
            RailDestination(Route.Settings, Icons.Rounded.Settings, DsR.string.nav_settings),
        )
    }

    val hideRail = destination?.let { d ->
        d.hasRoute<Route.Onboarding>() ||
            d.hasRoute<Route.AddAccount>() ||
            d.hasRoute<Route.Profiles>() ||
            d.hasRoute<Route.Player>()
    } ?: true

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
            ),
        )
    }

    LaunchedEffect(deepLinkPlayer) {
        if (deepLinkPlayer != null) {
            navController.navigate(deepLinkPlayer)
            onDeepLinkConsumed()
        }
    }

    val startRoute: Route = if (onboardingCompleted) Route.Home else Route.Onboarding

    Row(modifier = Modifier.fillMaxSize()) {
        if (!hideRail) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp),
            ) {
                NovaStreamLogo(compact = true, modifier = Modifier.padding(vertical = 8.dp))
                Spacer(Modifier.height(6.dp))
                railItems.forEach { item ->
                    val selected = destination?.hasRoute(item.route::class) == true
                    NavigationRailItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo<Route.Home> { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                        label = { Text(stringResource(item.labelRes), maxLines = 1) },
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            NavHost(navController = navController, startDestination = startRoute) {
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
                        onOpenLive = { navController.navigate(Route.Live) },
                        onOpenMovies = { navController.navigate(Route.Movies) },
                        onOpenSeries = { navController.navigate(Route.Series) },
                        onOpenEpg = { navController.navigate(Route.Epg) },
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
                        ),
                        okHttpClient = container.okHttpClient,
                        accountRepository = container.accountRepository,
                        profileRepository = container.profileRepository,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
