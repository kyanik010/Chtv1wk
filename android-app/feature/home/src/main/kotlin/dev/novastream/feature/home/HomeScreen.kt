package dev.novastream.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import dev.novastream.core.common.DetectedStreamingProvider
import dev.novastream.core.common.IptvMediaHint
import dev.novastream.core.common.IptvProviderCatalog
import dev.novastream.core.model.CategoryMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChillioFocusCard
import androidx.compose.foundation.lazy.rememberLazyListState
import dev.novastream.core.designsystem.ChillioDefaultProviders
import dev.novastream.core.designsystem.ChillioMediaProviderStrip
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChillioRatingBadge
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.WatchState
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository

/**
 * Restored Chillio HomeScreen layout:
 * - Pure black/theme backdrop with immersive featured hero card
 * - Horizontal content rows matching resources.arsc section_* names:
 *   Continue Watching (with resume vs start-over prompt!), Favorites,
 *   All Live Streams, Recently Added (Movies), Popular Shows (Series).
 */
@Composable
fun HomeScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onAddAccount: () -> Unit,
    onOpenLive: () -> Unit,
    onOpenMovies: () -> Unit,
    onOpenSeries: () -> Unit,
    onOpenEpg: () -> Unit,
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
    onOpenProvider: (String) -> Unit = {},
    onPlay: (PlaybackRequest) -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val liveCatsFlow = remember { accountRepository.observeCategories(CategoryMediaType.LIVE) }
    val movieCatsFlow = remember { accountRepository.observeCategories(CategoryMediaType.MOVIE) }
    val seriesCatsFlow = remember { accountRepository.observeCategories(CategoryMediaType.SERIES) }
    val rawChannelsFlow = remember(prefs.hideAdultContent) { accountRepository.observeLiveChannels(null, prefs.hideAdultContent) }
    val rawMoviesFlow = remember { accountRepository.observeMovies() }
    val rawSeriesFlow = remember { accountRepository.observeSeries() }

    val liveCats by liveCatsFlow.collectAsState(initial = emptyList())
    val movieCats by movieCatsFlow.collectAsState(initial = emptyList())
    val seriesCats by seriesCatsFlow.collectAsState(initial = emptyList())
    val rawChannels by rawChannelsFlow.collectAsState(initial = emptyList())
    val rawMovies by rawMoviesFlow.collectAsState(initial = emptyList())
    val rawSeries by rawSeriesFlow.collectAsState(initial = emptyList())

    val channels = remember(rawChannels, prefs.hiddenCategoryIds) {
        if (prefs.hiddenCategoryIds.isEmpty()) rawChannels
        else rawChannels.filter { "live_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val movies = remember(rawMovies, prefs.hiddenCategoryIds) {
        if (prefs.hiddenCategoryIds.isEmpty()) rawMovies
        else rawMovies.filter { "movie_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val series = remember(rawSeries, prefs.hiddenCategoryIds) {
        if (prefs.hiddenCategoryIds.isEmpty()) rawSeries
        else rawSeries.filter { "series_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val detectedProviders by produceState<List<DetectedStreamingProvider>>(
        initialValue = emptyList(),
        rawChannels, rawMovies, rawSeries, liveCats, movieCats, seriesCats,
    ) {
        value = if (rawChannels.isEmpty() && rawMovies.isEmpty() && rawSeries.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                val liveCatNames = liveCats.associate { (it.serverId to it.id) to it.name }
                val movieCatNames = movieCats.associate { (it.serverId to it.id) to it.name }
                val seriesCatNames = seriesCats.associate { (it.serverId to it.id) to it.name }
                IptvProviderCatalog.detectProviders(
                    channels = rawChannels.map { IptvMediaHint(it.serverId, it.id, it.name, liveCatNames[it.serverId to it.categoryId].orEmpty()) },
                    movies = rawMovies.map { IptvMediaHint(it.serverId, it.id, it.name, movieCatNames[it.serverId to it.categoryId].orEmpty()) },
                    series = rawSeries.map { IptvMediaHint(it.serverId, it.id, it.name, seriesCatNames[it.serverId to it.categoryId].orEmpty()) },
                )
            }
        }
    }
    val providerBrands = remember(detectedProviders) {
        val byId = ChillioDefaultProviders.associateBy { it.id }
        detectedProviders.mapNotNull { det -> byId[det.id] }.distinctBy { it.id }
    }
    val providerCounts = remember(detectedProviders) {
        detectedProviders.associate { it.id to it.totalCount }
    }
    val homeListState = rememberLazyListState()
    val watchStates by profileRepository.watchStates.collectAsState(initial = emptyList())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())

    val continueItems = remember(watchStates) { watchStates.filter { !it.isCompleted && it.positionMs > 5_000L }.take(12) }
    var resumePrompt by remember { mutableStateOf<WatchState?>(null) }

    if (accounts.isEmpty() && channels.isEmpty() && movies.isEmpty() && series.isEmpty()) {
        // Exact Chillio Welcome Setup screen when no accounts exist
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(32.dp),
            ) {
                ChillioBrandLogo(height = 56.dp)
                Text(
                    text = stringResource(DsR.string.onboarding_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(DsR.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = extended.mutedText,
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onAddAccount,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    modifier = Modifier.sizeIn(minHeight = 50.dp),
                ) {
                    Icon(painterResource(DsR.drawable.ic_plus_bold), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(DsR.string.action_add_account), fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val featuredMovie = remember(movies) { movies.firstOrNull { !it.backdropUrl.isNullOrBlank() || !it.posterUrl.isNullOrBlank() } }
    val favoritesPreview = remember(favorites) { favorites.take(16) }
    val liveHighlights = remember(channels) { channels.take(16) }
    val moviesPreview = remember(movies) { movies.take(18) }
    val seriesPreview = remember(series) { series.take(18) }
    val heroGradient = remember(extended.baseBackground) {
        Brush.horizontalGradient(listOf(extended.baseBackground.copy(alpha = 0.94f), extended.baseBackground.copy(alpha = 0.52f), Color.Transparent))
    }

    LazyColumn(
        state = homeListState,
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (providerBrands.isNotEmpty()) {
            item("providers_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(
                        title = stringResource(DsR.string.home_providers_title),
                        iconRes = DsR.drawable.ic_compass_bold,
                    )
                    ChillioMediaProviderStrip(
                        selectedId = null,
                        providers = providerBrands,
                        countsById = providerCounts,
                        onSelect = { provider -> onOpenProvider(provider.id) },
                    )
                }
            }
        }
        // Featured Hero Banner (Chillio immersive widescreen header)
        if (featuredMovie != null) {
            item("hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (LocalConfiguration.current.screenHeightDp < 460) 168.dp else 210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(extended.cardElevated),
                ) {
                    AsyncImage(
                        model = featuredMovie.backdropUrl ?: featuredMovie.posterUrl,
                        contentDescription = featuredMovie.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            heroGradient,
                        ),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).padding(24.dp).fillMaxWidth(0.62f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            featuredMovie.rating?.let { r ->
                                ChillioRatingBadge("tmdb", String.format(Locale.US, "%.1f", r))
                            }
                            featuredMovie.year?.let { y ->
                                Surface(color = extended.glassSurface, shape = RoundedCornerShape(6.dp)) {
                                    Text(y.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                        Text(
                            text = featuredMovie.name,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (featuredMovie.overview.isNotBlank()) {
                            Text(
                                text = featuredMovie.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Button(
                                onClick = {
                                    onPlay(PlaybackRequest("movie_${featuredMovie.serverId}_${featuredMovie.id}", MediaItemType.MOVIE, featuredMovie.name, url = featuredMovie.playbackUrl, posterUrl = featuredMovie.posterUrl, serverId = featuredMovie.serverId))
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier.sizeIn(minHeight = 42.dp),
                            ) {
                                Icon(painterResource(DsR.drawable.ic_play_fill), contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(DsR.string.action_play), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenMovieDetail(featuredMovie.serverId, featuredMovie.id) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, extended.glassBorder),
                                modifier = Modifier.sizeIn(minHeight = 42.dp),
                            ) {
                                Icon(painterResource(DsR.drawable.ic_info_bold), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(DsR.string.details_ratings), color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Quick Hub Row (Direct shortcuts matching Chillio home_live/movies/shows/tv_guide)
        item("hubs") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChillioHubTile(stringResource(DsR.string.nav_live), "${channels.size}", DsR.drawable.ic_broadcast_bold, Modifier.weight(1f), onOpenLive)
                ChillioHubTile(stringResource(DsR.string.nav_movies), "${movies.size}", DsR.drawable.ic_play_fill, Modifier.weight(1f), onOpenMovies)
                ChillioHubTile(stringResource(DsR.string.nav_series), "${series.size}", DsR.drawable.ic_television_bold, Modifier.weight(1f), onOpenSeries)
                ChillioHubTile(stringResource(DsR.string.nav_epg), stringResource(DsR.string.epg_now), DsR.drawable.ic_layout_bold, Modifier.weight(1f), onOpenEpg)
            }
        }

        // Continue Watching row with progress bar + Resume / Start Over dialog
        if (continueItems.isNotEmpty()) {
            item("continue") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(stringResource(DsR.string.home_continue_watching), iconRes = DsR.drawable.ic_clock_bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(continueItems, key = { it.itemKey }) { item ->
                            val frac = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f) else 0f
                            ChillioFocusCard(
                                onClick = { resumePrompt = item },
                                contentPadding = 6.dp,
                                modifier = Modifier.width(210.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
                                        if (!item.posterUrl.isNullOrBlank()) {
                                            AsyncImage(model = item.posterUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            ChillioPlaceholderBox(item.title)
                                        }
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = Color.Black.copy(alpha = 0.6f),
                                        )
                                    }
                                    Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Favorites row
        if (favorites.isNotEmpty()) {
            item("favorites") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(stringResource(DsR.string.home_favorites), iconRes = DsR.drawable.ic_heart_fill)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(favoritesPreview, key = { "${it.profileId}_${it.itemKey}" }) { fav ->
                            ChillioFocusCard(
                                onClick = {
                                    fav.playbackUrl?.let { url ->
                                        onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = fav.itemType == MediaItemType.LIVE))
                                    }
                                },
                                contentPadding = 6.dp,
                                modifier = Modifier.width(170.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp))) {
                                        if (!fav.posterUrl.isNullOrBlank()) {
                                            AsyncImage(model = fav.posterUrl, contentDescription = fav.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            ChillioPlaceholderBox(fav.title)
                                        }
                                    }
                                    Text(fav.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Live Highlights
        if (channels.isNotEmpty()) {
            item("live_highlights") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(stringResource(DsR.string.home_live_highlights), iconRes = DsR.drawable.ic_broadcast_bold, actionLabel = stringResource(DsR.string.nav_live), onAction = onOpenLive)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(liveHighlights, key = { "${it.serverId}_${it.id}" }) { ch ->
                            ChillioFocusCard(
                                onClick = { onPlay(PlaybackRequest("live_${ch.serverId}_${ch.id}", MediaItemType.LIVE, ch.name, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true, serverId = ch.serverId)) },
                                contentPadding = 8.dp,
                                modifier = Modifier.width(156.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp))) {
                                        if (!ch.logoUrl.isNullOrBlank()) {
                                            AsyncImage(model = ch.logoUrl, contentDescription = ch.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
                                        } else {
                                            ChillioPlaceholderBox(ch.name)
                                        }
                                        if (ch.is4k) {
                                            Surface(color = extended.ratingGold, shape = RoundedCornerShape(4.dp), modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                                Text("4K", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                    Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Movies row
        if (movies.isNotEmpty()) {
            item("movies_row") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(stringResource(DsR.string.home_movies_recent), iconRes = DsR.drawable.ic_play_fill, actionLabel = stringResource(DsR.string.nav_movies), onAction = onOpenMovies)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(moviesPreview, key = { "${it.serverId}_${it.id}" }) { m ->
                            ChillioFocusCard(onClick = { onOpenMovieDetail(m.serverId, m.id) }, contentPadding = 6.dp, modifier = Modifier.width(136.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))) {
                                        if (!m.posterUrl.isNullOrBlank()) {
                                            AsyncImage(model = m.posterUrl, contentDescription = m.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            ChillioPlaceholderBox(m.name)
                                        }
                                    }
                                    if (prefs.posterLayout.showTitles) {
                                        Text(m.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                    if (prefs.posterLayout.showYear && m.year != null) {
                                        Text(m.year.toString(), style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Series row
        if (series.isNotEmpty()) {
            item("series_row") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(stringResource(DsR.string.home_series_recent), iconRes = DsR.drawable.ic_television_bold, actionLabel = stringResource(DsR.string.nav_series), onAction = onOpenSeries)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(seriesPreview, key = { "${it.serverId}_${it.id}" }) { sr ->
                            ChillioFocusCard(onClick = { onOpenSeriesDetail(sr.serverId, sr.id) }, contentPadding = 6.dp, modifier = Modifier.width(136.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))) {
                                        if (!sr.posterUrl.isNullOrBlank()) {
                                            AsyncImage(model = sr.posterUrl, contentDescription = sr.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            ChillioPlaceholderBox(sr.name)
                                        }
                                    }
                                    if (prefs.posterLayout.showTitles) {
                                        Text(sr.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item("bottom_space") { Spacer(Modifier.height(16.dp)) }
    }

    // Restored ContinueWatching resume/start-over dialog (player_continue_watching_*)
    resumePrompt?.let { ws ->
        AlertDialog(
            onDismissRequest = { resumePrompt = null },
            containerColor = extended.cardElevated,
            title = { Text(ws.title, color = Color.White) },
            text = { Text(stringResource(DsR.string.home_continue_watching), color = extended.mutedText) },
            confirmButton = {
                Button(
                    onClick = {
                        resumePrompt = null
                        onPlay(PlaybackRequest(ws.itemKey, ws.itemType, ws.title, url = ws.playbackUrl, posterUrl = ws.posterUrl, startPositionMs = ws.positionMs, isLive = ws.itemType == MediaItemType.LIVE))
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) { Text(stringResource(DsR.string.continue_watching_resume), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resumePrompt = null
                        onPlay(PlaybackRequest(ws.itemKey, ws.itemType, ws.title, url = ws.playbackUrl, posterUrl = ws.posterUrl, startPositionMs = 0L, isLive = ws.itemType == MediaItemType.LIVE))
                    },
                ) { Text(stringResource(DsR.string.continue_watching_start_over), color = Color.White) }
            },
        )
    }
}

@Composable
private fun ChillioHubTile(title: String, badge: String, iconRes: Int, modifier: Modifier, onClick: () -> Unit) {
    val extended = LocalChillioExtendedColors.current
    ChillioFocusCard(onClick = onClick, modifier = modifier.height(74.dp), contentPadding = 14.dp) {
        Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Surface(color = extended.glassSurface, shape = CircleShape) {
                Text(badge, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp))
            }
        }
    }
}
