package dev.novastream.feature.vod

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.ChillioExternalPlaybackDialog
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioOutlinedButton
import dev.novastream.core.designsystem.ChillioPrimaryButton
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChillioRatingBadge
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaDetailsStylePreference
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.MediaSortOrder
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.player.api.ExternalPlayerLauncher
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import java.util.Locale
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.core.common.AppResult
import dev.novastream.core.model.WatchState
import dev.novastream.data.metadata.EnrichedMediaDetails
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun MoviesScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onOpenMovieDetail: (Long, String) -> Unit,
) {
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val movieCatsFlow = remember { accountRepository.observeCategories(CategoryMediaType.MOVIE) }
    val rawCategories by movieCatsFlow.collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds) { rawCategories.filter { "movie_${it.serverId}_${it.id}" !in prefs.hiddenCategoryIds } }
    var selectedCat by rememberSaveable { mutableStateOf<String?>(null) }
    var sortName by rememberSaveable { mutableStateOf(prefs.defaultSortOrder.name) }
    var lastSelectedMovieKey by rememberSaveable { mutableStateOf<String?>(null) }
    val sort = remember(sortName) { runCatching { MediaSortOrder.valueOf(sortName) }.getOrDefault(MediaSortOrder.PROVIDER) }
    val moviesFlow = remember(selectedCat) { accountRepository.observeMovies(categoryId = selectedCat) }
    val rawMovies by moviesFlow.collectAsState(initial = emptyList())
    val allMovies = remember(rawMovies, prefs.hiddenCategoryIds) { if (prefs.hiddenCategoryIds.isEmpty()) rawMovies else rawMovies.filter { "movie_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds } }
    val gridState = rememberLazyGridState()
    val categoryRowState = rememberLazyListState()

    val movies = remember(allMovies, sort) {
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> allMovies.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> allMovies.sortedByDescending { it.addedEpochMs }
            MediaSortOrder.DATE_RELEASED -> allMovies.sortedByDescending { it.year ?: 0 }
            MediaSortOrder.RATING -> allMovies.sortedByDescending { it.rating ?: 0.0 }
            MediaSortOrder.PROVIDER -> allMovies
        }
    }

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChillioSectionHeader(stringResource(DsR.string.vod_movies_title), iconRes = DsR.drawable.ic_play_fill)
        VodFilterBar(
            categories = remember(categories) { categories.map { Triple("${it.serverId}_${it.id}", it.id, it.name) } },
            selectedCat = selectedCat,
            onSelectCat = { selectedCat = it },
            sort = sort,
            onSelectSort = { sortName = it.name },
            categoryListState = categoryRowState,
        )
        if (movies.isEmpty()) {
            EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle))
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(movies, key = { "${it.serverId}_${it.id}" }) { m ->
                    val itemKey = "${m.serverId}_${m.id}"
                    ChillioPosterTile(
                        title = m.name,
                        posterUrl = m.posterUrl,
                        year = m.year?.toString(),
                        rating = m.rating,
                        showTitles = prefs.posterLayout.showTitles,
                        showYear = prefs.posterLayout.showYear,
                        highlighted = lastSelectedMovieKey == itemKey,
                        onClick = {
                            lastSelectedMovieKey = itemKey
                            onOpenMovieDetail(m.serverId, m.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun SeriesScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onOpenSeriesDetail: (Long, String) -> Unit,
) {
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val seriesCatsFlow = remember { accountRepository.observeCategories(CategoryMediaType.SERIES) }
    val rawCategories by seriesCatsFlow.collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds) { rawCategories.filter { "series_${it.serverId}_${it.id}" !in prefs.hiddenCategoryIds } }
    var selectedCat by rememberSaveable { mutableStateOf<String?>(null) }
    var sortName by rememberSaveable { mutableStateOf(prefs.defaultSortOrder.name) }
    var lastSelectedSeriesKey by rememberSaveable { mutableStateOf<String?>(null) }
    val sort = remember(sortName) { runCatching { MediaSortOrder.valueOf(sortName) }.getOrDefault(MediaSortOrder.PROVIDER) }
    val seriesFlow = remember(selectedCat) { accountRepository.observeSeries(categoryId = selectedCat) }
    val rawSeries by seriesFlow.collectAsState(initial = emptyList())
    val allSeries = remember(rawSeries, prefs.hiddenCategoryIds) { if (prefs.hiddenCategoryIds.isEmpty()) rawSeries else rawSeries.filter { "series_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds } }
    val gridState = rememberLazyGridState()
    val categoryRowState = rememberLazyListState()

    val seriesList = remember(allSeries, sort) {
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> allSeries.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> allSeries.sortedByDescending { it.lastModifiedEpochMs }
            MediaSortOrder.DATE_RELEASED -> allSeries.sortedByDescending { it.airYear }
            MediaSortOrder.RATING -> allSeries.sortedByDescending { it.rating ?: 0.0 }
            MediaSortOrder.PROVIDER -> allSeries
        }
    }

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ChillioSectionHeader(stringResource(DsR.string.vod_series_title), iconRes = DsR.drawable.ic_television_bold)
        VodFilterBar(
            categories = remember(categories) { categories.map { Triple("${it.serverId}_${it.id}", it.id, it.name) } },
            selectedCat = selectedCat,
            onSelectCat = { selectedCat = it },
            sort = sort,
            onSelectSort = { sortName = it.name },
            categoryListState = categoryRowState,
        )
        if (seriesList.isEmpty()) {
            EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle))
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 140.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(seriesList, key = { "${it.serverId}_${it.id}" }) { s ->
                    val itemKey = "${s.serverId}_${s.id}"
                    ChillioPosterTile(
                        title = s.name,
                        posterUrl = s.posterUrl,
                        year = s.airYear.ifBlank { null },
                        rating = s.rating,
                        showTitles = prefs.posterLayout.showTitles,
                        showYear = prefs.posterLayout.showYear,
                        highlighted = lastSelectedSeriesKey == itemKey,
                        onClick = {
                            lastSelectedSeriesKey = itemKey
                            onOpenSeriesDetail(s.serverId, s.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VodFilterBar(
    categories: List<Triple<String, String, String>>,
    selectedCat: String?,
    onSelectCat: (String?) -> Unit,
    sort: MediaSortOrder,
    onSelectSort: (MediaSortOrder) -> Unit,
    categoryListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(state = categoryListState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item("all") {
                ChillioGlassPill(stringResource(DsR.string.vod_filter_all), selected = selectedCat == null, onClick = { onSelectCat(null) })
            }
            items(categories, key = { it.first }) { (_, id, name) ->
                ChillioGlassPill(name, selected = selectedCat == id, onClick = { onSelectCat(id) })
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { ChillioGlassPill(stringResource(DsR.string.vod_sort_provider), selected = sort == MediaSortOrder.PROVIDER, onClick = { onSelectSort(MediaSortOrder.PROVIDER) }) }
            item { ChillioGlassPill(stringResource(DsR.string.vod_sort_alpha), selected = sort == MediaSortOrder.ALPHABETICAL, onClick = { onSelectSort(MediaSortOrder.ALPHABETICAL) }) }
            item { ChillioGlassPill(stringResource(DsR.string.vod_sort_recent), selected = sort == MediaSortOrder.DATE_ADDED, onClick = { onSelectSort(MediaSortOrder.DATE_ADDED) }) }
            item { ChillioGlassPill(stringResource(DsR.string.vod_sort_rating), selected = sort == MediaSortOrder.RATING, onClick = { onSelectSort(MediaSortOrder.RATING) }) }
        }
    }
}

@Composable
private fun ChillioPosterTile(
    title: String,
    posterUrl: String?,
    year: String?,
    rating: Double?,
    showTitles: Boolean,
    showYear: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    ChillioFocusCard(
        onClick = onClick,
        contentPadding = 6.dp,
        containerColor = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else extended.glassSurface,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp))) {
                if (!posterUrl.isNullOrBlank()) {
                    AsyncImage(model = posterUrl, contentDescription = title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    ChillioPlaceholderBox(title)
                }
                if (rating != null && rating > 0.0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                    ) {
                        Text(
                            String.format(Locale.US, "%.1f", rating),
                            color = extended.ratingGold,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            if (showTitles) {
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
            }
            if (showYear && !year.isNullOrBlank()) {
                Text(year, style = MaterialTheme.typography.labelSmall, color = extended.mutedText)
            }
        }
    }
}

@Composable
fun MovieDetailScreen(
    serverId: Long,
    movieId: String,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    metadataRepository: MetadataRepository? = null,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    val watchStates by profileRepository.watchStates.collectAsState(initial = emptyList())
    var movie by remember { mutableStateOf<VodMovie?>(null) }
    var enriched by remember { mutableStateOf<EnrichedMediaDetails?>(null) }
    var showExternalPicker by remember { mutableStateOf(false) }

    LaunchedEffect(serverId, movieId) {
        val loaded = accountRepository.getMovie(serverId, movieId)
        movie = loaded
        if (loaded != null && metadataRepository != null) {
            val lang = if (prefs.language.tag == "ar") "ar-SA" else "en-US"
            val res = metadataRepository.fetchEnrichedDetails(loaded.name, isSeries = false, knownTmdbId = loaded.tmdbId, year = loaded.year, languageTag = lang)
            if (res is AppResult.Success) enriched = res.data
        }
    }
    val m = movie ?: return

    val itemKey = "movie_${m.serverId}_${m.id}"
    val profileId = prefs.activeProfileId ?: "default_profile"
    val isFav = favorites.any { it.itemKey == itemKey }
    val isWatched = watchStates.any { it.itemKey == itemKey && it.isCompleted }
    val displayBackdrop = enriched?.backdropUrl ?: m.backdropUrl ?: m.posterUrl
    val displayOverview = enriched?.overview?.takeIf { it.isNotBlank() } ?: m.overview
    val resolvedTmdbId = enriched?.tmdbId ?: m.tmdbId
    val isImmersive = prefs.mediaDetailsStyle == MediaDetailsStylePreference.IMMERSIVE

    Box(modifier = Modifier.fillMaxSize()) {
        if (isImmersive && !displayBackdrop.isNullOrBlank()) {
            AsyncImage(
                model = displayBackdrop,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier.fillMaxSize().background(
                    remember(extended.baseBackground) { Brush.horizontalGradient(listOf(extended.baseBackground.copy(alpha = 0.96f), extended.baseBackground.copy(alpha = 0.78f), extended.baseBackground.copy(alpha = 0.4f))) },
                ),
            )
        }

        Row(
            modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(190.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(16.dp))) {
                if (!m.posterUrl.isNullOrBlank()) {
                    AsyncImage(model = m.posterUrl, contentDescription = m.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    ChillioPlaceholderBox(m.name)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(m.name, style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val liveRatings = enriched?.ratings.orEmpty()
                    if (liveRatings.isNotEmpty()) {
                        liveRatings.forEach { r -> ChillioRatingBadge(r.source, r.scoreText) }
                    } else {
                        m.rating?.let { ChillioRatingBadge("tmdb", String.format(Locale.US, "%.1f", it)) }
                    }
                    m.year?.let { ChillioGlassPill(it.toString()) }
                    enriched?.runtimeMinutes?.let { ChillioGlassPill("${it}m") }
                    val genreText = enriched?.genres?.take(2)?.joinToString(" • ")?.ifBlank { null } ?: m.genre
                    if (genreText.isNotBlank()) ChillioGlassPill(genreText)
                }
                if (!enriched?.directors.isNullOrEmpty()) {
                    Text(
                        "${stringResource(DsR.string.details_directors)}: ${enriched!!.directors.take(3).joinToString(", ")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.mutedText,
                    )
                }
                if (displayOverview.isNotBlank()) {
                    Text(displayOverview, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    Button(
                        onClick = { onPlay(PlaybackRequest(itemKey, MediaItemType.MOVIE, m.name, url = m.playbackUrl, posterUrl = m.posterUrl, serverId = m.serverId)) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.sizeIn(minHeight = 46.dp),
                    ) {
                        Icon(painterResource(DsR.drawable.ic_play_fill), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(DsR.string.action_play), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                profileRepository.toggleFavorite(prefs.activeProfileId ?: "default_profile", itemKey, MediaItemType.MOVIE, m.name, m.posterUrl, m.playbackUrl)
                            }
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, extended.glassBorder),
                        modifier = Modifier.sizeIn(minHeight = 46.dp),
                    ) {
                        Icon(painterResource(if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular), contentDescription = null, tint = if (isFav) extended.brandPink else Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite), color = Color.White)
                    }
                    ChillioGlassPill(
                        label = stringResource(if (isWatched) DsR.string.details_mark_unwatched else DsR.string.details_mark_watched),
                        iconRes = if (isWatched) DsR.drawable.ic_check_circle_fill else DsR.drawable.ic_check_bold,
                        onClick = {
                            scope.launch {
                                profileRepository.saveWatchState(
                                    WatchState(profileId, itemKey, MediaItemType.MOVIE, m.name, m.posterUrl, m.playbackUrl, positionMs = 0L, durationMs = 0L, updatedEpochMs = System.currentTimeMillis(), isCompleted = !isWatched),
                                )
                                if (resolvedTmdbId != null && metadataRepository != null) {
                                    metadataRepository.syncTraktWatched(resolvedTmdbId, isSeries = false, remove = isWatched)
                                }
                            }
                        },
                    )
                    enriched?.trailers?.firstOrNull()?.let { trailer ->
                        ChillioGlassPill(
                            label = stringResource(DsR.string.details_watch_trailer),
                            iconRes = DsR.drawable.ic_play_bold,
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(trailer.url))) }
                            },
                        )
                    }
                    ChillioGlassPill(
                        label = stringResource(DsR.string.action_play_external),
                        iconRes = DsR.drawable.ic_frame_corners_bold,
                        onClick = { showExternalPicker = true },
                    )
                    ChillioGlassPill(label = stringResource(DsR.string.action_back), iconRes = DsR.drawable.ic_arrow_left_bold, onClick = onBack)
                }
                if (!enriched?.cast.isNullOrEmpty()) {
                    Text(stringResource(DsR.string.details_cast), style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(enriched!!.cast.take(8), key = { it.id }) { member ->
                            Column(modifier = Modifier.width(72.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(extended.glassSurface)) {
                                    if (!member.profileUrl.isNullOrBlank()) {
                                        AsyncImage(model = member.profileUrl, contentDescription = member.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                }
                                Text(member.name, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExternalPicker) {
        ChillioExternalPlaybackDialog(
            targets = ExternalPlayerLauncher.supportedTargets.map { it.packageName to it.displayName },
            onSelectTarget = { pkg ->
                ExternalPlayerLauncher.launch(context, m.playbackUrl, m.name, pkg)
                showExternalPicker = false
            },
            onDismiss = { showExternalPicker = false },
        )
    }
}

@Composable
fun SeriesDetailScreen(
    serverId: Long,
    seriesId: String,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    metadataRepository: MetadataRepository? = null,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val episodesFlow = remember(serverId, seriesId) { accountRepository.observeSeriesEpisodes(serverId, seriesId) }
    val episodes by episodesFlow.collectAsState(initial = emptyList())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    var series by remember { mutableStateOf<VodSeries?>(null) }
    var selectedSeason by remember { mutableIntStateOf(1) }

    LaunchedEffect(serverId, seriesId) {
        series = accountRepository.getSeries(serverId, seriesId)
        val acct = accounts.firstOrNull()
        if (acct != null && episodes.isEmpty()) {
            runCatching { accountRepository.fetchAndCacheSeriesEpisodes(acct, serverId, seriesId) }
        }
    }
    val sr = series ?: return
    val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted().ifEmpty { listOf(1) } }
    val seasonEps = remember(episodes, selectedSeason) { episodes.filter { it.seasonNumber == selectedSeason } }
    val itemKey = "series_${sr.serverId}_${sr.id}"
    val isFav = favorites.any { it.itemKey == itemKey }

    LazyColumn(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item("hdr") {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(150.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp))) {
                    if (!sr.posterUrl.isNullOrBlank()) {
                        AsyncImage(model = sr.posterUrl, contentDescription = sr.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        ChillioPlaceholderBox(sr.name)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(sr.name, style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        sr.rating?.let { ChillioRatingBadge("tmdb", String.format(Locale.US, "%.1f", it)) }
                        if (sr.airYear.isNotBlank()) ChillioGlassPill(sr.airYear)
                        if (sr.genre.isNotBlank()) ChillioGlassPill(sr.genre)
                    }
                    if (sr.overview.isNotBlank()) {
                        Text(sr.overview, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChillioGlassPill(
                            label = stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite),
                            iconRes = if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular,
                            selected = isFav,
                            onClick = {
                                scope.launch {
                                    profileRepository.toggleFavorite(prefs.activeProfileId ?: "default_profile", itemKey, MediaItemType.SERIES, sr.name, sr.posterUrl, null)
                                }
                            },
                        )
                        ChillioGlassPill(label = stringResource(DsR.string.action_back), iconRes = DsR.drawable.ic_arrow_left_bold, onClick = onBack)
                    }
                }
            }
        }
        item("seasons") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(seasons) { sNum ->
                    ChillioGlassPill("S$sNum", selected = selectedSeason == sNum, onClick = { selectedSeason = sNum })
                }
            }
        }
        items(seasonEps, key = { it.id }) { ep ->
            ChillioFocusCard(
                onClick = {
                    onPlay(PlaybackRequest("ep_${ep.serverId}_${ep.seriesId}_${ep.id}", MediaItemType.EPISODE, "${sr.name} • S${ep.seasonNumber}E${ep.episodeNumber}", subtitle = ep.title, url = ep.playbackUrl, posterUrl = ep.stillUrl ?: sr.posterUrl, serverId = ep.serverId, seriesId = ep.seriesId, currentEpisodeId = ep.id))
                },
                contentPadding = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(painterResource(DsR.drawable.ic_play_fill), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("E${ep.episodeNumber} — ${ep.title}", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                        if (ep.overview.isNotBlank()) {
                            Text(ep.overview, style = MaterialTheme.typography.bodySmall, color = extended.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
