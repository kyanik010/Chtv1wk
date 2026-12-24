package dev.novastream.feature.vod

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.RatingPill
import dev.novastream.core.designsystem.StreamingProviderChip
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.MediaSortOrder
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun MoviesScreen(accountRepository: AccountRepository, profileRepository: ProfileRepository, onOpenMovieDetail: (Long, String) -> Unit) {
    val categories by accountRepository.observeCategories(CategoryMediaType.MOVIE).collectAsState(initial = emptyList())
    val allMovies by accountRepository.observeMovies().collectAsState(initial = emptyList())
    var selectedCat by remember { mutableStateOf("ALL") }
    var sort by remember { mutableStateOf(MediaSortOrder.PROVIDER) }
    val movies = remember(allMovies, selectedCat, sort) {
        val filtered = if (selectedCat == "ALL") allMovies else allMovies.filter { it.categoryId == selectedCat }
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> filtered.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.addedEpochMs }
            MediaSortOrder.RATING -> filtered.sortedByDescending { it.rating ?: 0.0 }
            else -> filtered
        }
    }
    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(DsR.string.vod_movies_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        CategoryFilterStrip(categories.map { it.id to it.name }, selectedCat) { selectedCat = it }
        SortSelectorRow(sort) { sort = it }
        if (movies.isEmpty()) EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle), modifier = Modifier.weight(1f))
        else LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 140.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(movies, key = { "${it.serverId}_${it.id}" }) { mv ->
                PosterGridCard(mv.name, mv.posterUrl, mv.rating?.let { "★ $it" }.orEmpty()) { onOpenMovieDetail(mv.serverId, mv.id) }
            }
        }
    }
}

@Composable
fun SeriesScreen(accountRepository: AccountRepository, profileRepository: ProfileRepository, onOpenSeriesDetail: (Long, String) -> Unit) {
    val categories by accountRepository.observeCategories(CategoryMediaType.SERIES).collectAsState(initial = emptyList())
    val allSeries by accountRepository.observeSeries().collectAsState(initial = emptyList())
    var selectedCat by remember { mutableStateOf("ALL") }
    var sort by remember { mutableStateOf(MediaSortOrder.PROVIDER) }
    val series = remember(allSeries, selectedCat, sort) {
        val filtered = if (selectedCat == "ALL") allSeries else allSeries.filter { it.categoryId == selectedCat }
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> filtered.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.lastModifiedEpochMs }
            MediaSortOrder.RATING -> filtered.sortedByDescending { it.rating ?: 0.0 }
            else -> filtered
        }
    }
    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(DsR.string.vod_series_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        CategoryFilterStrip(categories.map { it.id to it.name }, selectedCat) { selectedCat = it }
        SortSelectorRow(sort) { sort = it }
        if (series.isEmpty()) EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle), modifier = Modifier.weight(1f))
        else LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 140.dp), modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(series, key = { "${it.serverId}_${it.id}" }) { sr ->
                PosterGridCard(sr.name, sr.posterUrl, sr.airYear) { onOpenSeriesDetail(sr.serverId, sr.id) }
            }
        }
    }
}

@Composable
fun MovieDetailScreen(serverId: Long, movieId: String, accountRepository: AccountRepository, profileRepository: ProfileRepository, onBack: () -> Unit, onPlay: (PlaybackRequest) -> Unit) {
    val scope = rememberCoroutineScope()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    val activeProfileId = prefs.activeProfileId ?: "default_profile"
    var movie by remember(serverId, movieId) { mutableStateOf<VodMovie?>(null) }
    LaunchedEffect(serverId, movieId) { movie = accountRepository.getMovie(serverId, movieId) }
    val item = movie ?: return
    val key = "movie_${item.serverId}_${item.id}"
    val isFav = favorites.any { it.profileId == activeProfileId && it.itemKey == key }

    Row(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        AsyncImage(item.posterUrl, item.name, contentScale = ContentScale.Crop, modifier = Modifier.width(240.dp).fillMaxHeight(0.92f).clip(RoundedCornerShape(14.dp)))
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(DsR.string.action_back))
            }
            Text(item.name, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (item.rating != null) RatingPill("IMDb", "${item.rating}")
                if (item.year != null) Text("${item.year}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (item.genre.isNotBlank()) Text(item.genre, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (item.overview.isNotBlank()) Text(item.overview, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onPlay(PlaybackRequest(key, MediaItemType.MOVIE, item.name, url = item.playbackUrl, posterUrl = item.posterUrl, isLive = false)) }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(DsR.string.action_play))
                }
                OutlinedButton(onClick = { scope.launch { profileRepository.toggleFavorite(activeProfileId, key, MediaItemType.MOVIE, item.name, item.posterUrl, item.playbackUrl) } }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite))
                }
            }
        }
    }
}

@Composable
fun SeriesDetailScreen(serverId: Long, seriesId: String, accountRepository: AccountRepository, profileRepository: ProfileRepository, onBack: () -> Unit, onPlay: (PlaybackRequest) -> Unit) {
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val episodes by accountRepository.observeSeriesEpisodes(serverId, seriesId).collectAsState(initial = emptyList())
    var series by remember(serverId, seriesId) { mutableStateOf<VodSeries?>(null) }
    var selectedSeason by remember { mutableStateOf(1) }
    LaunchedEffect(serverId, seriesId, accounts.size) {
        series = accountRepository.getSeries(serverId, seriesId)
        val firstAcct = accounts.firstOrNull()
        if (firstAcct != null && episodes.isEmpty()) {
            accountRepository.fetchAndCacheSeriesEpisodes(firstAcct, serverId, seriesId)
        }
    }
    val item = series ?: return
    val seasons = remember(episodes) { episodes.map { it.seasonNumber }.distinct().sorted().ifEmpty { listOf(1) } }
    val seasonEps = remember(episodes, selectedSeason) { episodes.filter { it.seasonNumber == selectedSeason } }

    Row(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(modifier = Modifier.width(240.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(DsR.string.action_back))
            }
            AsyncImage(item.posterUrl, item.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(12.dp)))
            Text(item.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (item.overview.isNotBlank()) Text(item.overview, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(seasons) { sn -> StreamingProviderChip("${stringResource(DsR.string.vod_seasons)} $sn", selected = selectedSeason == sn) { selectedSeason = sn } }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                items(seasonEps, key = { it.id }) { ep ->
                    FocusableCard(
                        onClick = { onPlay(PlaybackRequest("ep_${ep.serverId}_${ep.id}", MediaItemType.EPISODE, "${item.name} · S${ep.seasonNumber}E${ep.episodeNumber}", subtitle = ep.title, url = ep.playbackUrl, posterUrl = ep.stillUrl ?: item.posterUrl, isLive = false)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("E${ep.episodeNumber} · ${ep.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (ep.overview.isNotBlank()) Text(ep.overview, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(DsR.string.action_play), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterStrip(categories: List<Pair<String, String>>, selectedId: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { StreamingProviderChip(stringResource(DsR.string.vod_filter_all), selected = selectedId == "ALL") { onSelect("ALL") } }
        items(categories, key = { it.first }) { (id, name) -> StreamingProviderChip(name, selected = selectedId == id) { onSelect(id) } }
    }
}

@Composable
private fun SortSelectorRow(selected: MediaSortOrder, onSelect: (MediaSortOrder) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item { StreamingProviderChip(stringResource(DsR.string.vod_sort_provider), selected = selected == MediaSortOrder.PROVIDER) { onSelect(MediaSortOrder.PROVIDER) } }
        item { StreamingProviderChip(stringResource(DsR.string.vod_sort_alpha), selected = selected == MediaSortOrder.ALPHABETICAL) { onSelect(MediaSortOrder.ALPHABETICAL) } }
        item { StreamingProviderChip(stringResource(DsR.string.vod_sort_recent), selected = selected == MediaSortOrder.DATE_ADDED) { onSelect(MediaSortOrder.DATE_ADDED) } }
        item { StreamingProviderChip(stringResource(DsR.string.vod_sort_rating), selected = selected == MediaSortOrder.RATING) { onSelect(MediaSortOrder.RATING) } }
    }
}

@Composable
private fun PosterGridCard(title: String, posterUrl: String?, metaText: String, onClick: () -> Unit) {
    FocusableCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column {
            AsyncImage(posterUrl, title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.height(6.dp))
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
            if (metaText.isNotBlank()) Text(metaText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
