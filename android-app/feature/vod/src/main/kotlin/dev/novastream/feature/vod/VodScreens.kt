package dev.novastream.feature.vod

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphonePosterCard
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSectionTitle
import dev.novastream.core.designsystem.ChilphoneSoftButton
import dev.novastream.core.designsystem.ChillioExternalPlaybackDialog
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChillioRatingBadge
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.designsystem.phonePosterGridColumns
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaDetailsStylePreference
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.MediaSortOrder
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.VodMovie
import dev.novastream.core.model.VodSeries
import dev.novastream.core.player.api.ExternalPlayerLauncher
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MoviesScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onOpenMovieDetail: (Long, String) -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val cols = phonePosterGridColumns()

    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val rawCategories by accountRepository.observeCategories(CategoryMediaType.MOVIE).collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds) {
        rawCategories.filter { "movie_${it.serverId}_${it.id}" !in prefs.hiddenCategoryIds }
    }
    val rawMovies by accountRepository.observeMovies().collectAsState(initial = emptyList())
    val allMovies = remember(rawMovies, prefs.hiddenCategoryIds) {
        rawMovies.filter { "movie_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    var selectedCat by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(prefs.defaultSortOrder) }

    val movies = remember(allMovies, selectedCat, sort) {
        val f = if (selectedCat == null) allMovies else allMovies.filter { it.categoryId == selectedCat }
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> f.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> f.sortedByDescending { it.addedEpochMs }
            MediaSortOrder.DATE_RELEASED -> f.sortedByDescending { it.year ?: 0 }
            MediaSortOrder.RATING -> f.sortedByDescending { it.rating ?: 0.0 }
            MediaSortOrder.PROVIDER -> f
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(DsR.string.vod_movies_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${movies.size}",
                style = MaterialTheme.typography.labelLarge,
                color = extended.mutedText,
            )
        }

        VodFilterBar(
            categories = categories.map { it.id to it.name },
            selectedCat = selectedCat,
            onSelectCat = { selectedCat = it },
            sort = sort,
            onSelectSort = { sort = it },
        )

        if (movies.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(horizontal = hPad, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(movies, key = { "${it.serverId}_${it.id}" }) { m ->
                    ChilphonePosterCard(
                        title = m.name,
                        subtitle = if (prefs.posterLayout.showYear) m.year?.toString() else null,
                        rating = m.rating,
                        showTitle = prefs.posterLayout.showTitles,
                        onClick = { onOpenMovieDetail(m.serverId, m.id) },
                    ) {
                        if (!m.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = m.posterUrl,
                                contentDescription = m.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            ChillioPlaceholderBox(m.name)
                        }
                    }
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
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val cols = phonePosterGridColumns()

    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val rawCategories by accountRepository.observeCategories(CategoryMediaType.SERIES).collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds) {
        rawCategories.filter { "series_${it.serverId}_${it.id}" !in prefs.hiddenCategoryIds }
    }
    val rawSeries by accountRepository.observeSeries().collectAsState(initial = emptyList())
    val allSeries = remember(rawSeries, prefs.hiddenCategoryIds) {
        rawSeries.filter { "series_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    var selectedCat by remember { mutableStateOf<String?>(null) }
    var sort by remember { mutableStateOf(prefs.defaultSortOrder) }

    val seriesList = remember(allSeries, selectedCat, sort) {
        val f = if (selectedCat == null) allSeries else allSeries.filter { it.categoryId == selectedCat }
        when (sort) {
            MediaSortOrder.ALPHABETICAL -> f.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> f.sortedByDescending { it.lastModifiedEpochMs }
            MediaSortOrder.DATE_RELEASED -> f.sortedByDescending { it.airYear }
            MediaSortOrder.RATING -> f.sortedByDescending { it.rating ?: 0.0 }
            MediaSortOrder.PROVIDER -> f
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(DsR.string.vod_series_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${seriesList.size}",
                style = MaterialTheme.typography.labelLarge,
                color = extended.mutedText,
            )
        }

        VodFilterBar(
            categories = categories.map { it.id to it.name },
            selectedCat = selectedCat,
            onSelectCat = { selectedCat = it },
            sort = sort,
            onSelectSort = { sort = it },
        )

        if (seriesList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateView(stringResource(DsR.string.vod_empty), stringResource(DsR.string.home_empty_subtitle))
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(horizontal = hPad, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(seriesList, key = { "${it.serverId}_${it.id}" }) { s ->
                    ChilphonePosterCard(
                        title = s.name,
                        subtitle = if (prefs.posterLayout.showYear) s.airYear.ifBlank { null } else null,
                        rating = s.rating,
                        showTitle = prefs.posterLayout.showTitles,
                        onClick = { onOpenSeriesDetail(s.serverId, s.id) },
                    ) {
                        if (!s.posterUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = s.posterUrl,
                                contentDescription = s.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            ChillioPlaceholderBox(s.name)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VodFilterBar(
    categories: List<Pair<String, String>>,
    selectedCat: String?,
    onSelectCat: (String?) -> Unit,
    sort: MediaSortOrder,
    onSelectSort: (MediaSortOrder) -> Unit,
) {
    val hPad = phoneHorizontalPadding()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item("all") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.vod_filter_all),
                    selected = selectedCat == null,
                    onClick = { onSelectCat(null) },
                )
            }
            items(categories, key = { it.first }) { (id, name) ->
                ChilphoneFilterChip(
                    label = name,
                    selected = selectedCat == id,
                    onClick = { onSelectCat(id) },
                )
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                ChilphoneFilterChip(stringResource(DsR.string.vod_sort_provider), sort == MediaSortOrder.PROVIDER, { onSelectSort(MediaSortOrder.PROVIDER) })
            }
            item {
                ChilphoneFilterChip(stringResource(DsR.string.vod_sort_recent), sort == MediaSortOrder.DATE_ADDED, { onSelectSort(MediaSortOrder.DATE_ADDED) })
            }
            item {
                ChilphoneFilterChip(stringResource(DsR.string.vod_sort_rating), sort == MediaSortOrder.RATING, { onSelectSort(MediaSortOrder.RATING) })
            }
            item {
                ChilphoneFilterChip(stringResource(DsR.string.vod_sort_alpha), sort == MediaSortOrder.ALPHABETICAL, { onSelectSort(MediaSortOrder.ALPHABETICAL) })
            }
        }
    }
}

/**
 * Unified Favorites Screen for Portrait Phone UX:
 * Filterable across All / Live / Movies / Shows with quick removal and empty state.
 */
@Composable
fun FavoritesScreen(
    profileRepository: ProfileRepository,
    onBack: () -> Unit,
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val hPad = phoneHorizontalPadding()
    val cols = phonePosterGridColumns()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    var filterType by remember { mutableStateOf<MediaItemType?>(null) }

    val filtered = remember(favorites, filterType) {
        if (filterType == null) favorites else favorites.filter { it.itemType == filterType }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = hPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FloatingBackButton(onClick = onBack)
            Text(
                text = stringResource(DsR.string.home_favorites),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { ChilphoneFilterChip(stringResource(DsR.string.search_scope_all), filterType == null, { filterType = null }) }
            item { ChilphoneFilterChip(stringResource(DsR.string.nav_live), filterType == MediaItemType.LIVE, { filterType = MediaItemType.LIVE }) }
            item { ChilphoneFilterChip(stringResource(DsR.string.nav_movies), filterType == MediaItemType.MOVIE, { filterType = MediaItemType.MOVIE }) }
            item { ChilphoneFilterChip(stringResource(DsR.string.nav_series), filterType == MediaItemType.SERIES, { filterType = MediaItemType.SERIES }) }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    title = stringResource(DsR.string.favorites_empty_title),
                    subtitle = stringResource(DsR.string.favorites_empty_subtitle),
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                contentPadding = PaddingValues(horizontal = hPad, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(filtered, key = { "${it.profileId}_${it.itemKey}" }) { fav ->
                    Box {
                        ChilphonePosterCard(
                            title = fav.title,
                            badgeText = if (fav.itemType == MediaItemType.LIVE) stringResource(DsR.string.player_live_badge) else null,
                            onClick = {
                                when (fav.itemType) {
                                    MediaItemType.MOVIE -> {
                                        val parts = fav.itemKey.split("_")
                                        if (parts.size >= 3) onOpenMovieDetail(parts[1].toLongOrNull() ?: 0L, parts.drop(2).joinToString("_"))
                                        else fav.playbackUrl?.let { url -> onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = false)) }
                                    }
                                    MediaItemType.SERIES -> {
                                        val parts = fav.itemKey.split("_")
                                        if (parts.size >= 3) onOpenSeriesDetail(parts[1].toLongOrNull() ?: 0L, parts.drop(2).joinToString("_"))
                                    }
                                    else -> fav.playbackUrl?.let { url ->
                                        onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = fav.itemType == MediaItemType.LIVE))
                                    }
                                }
                            },
                        ) {
                            if (!fav.posterUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = fav.posterUrl,
                                    contentDescription = fav.title,
                                    contentScale = if (fav.itemType == MediaItemType.LIVE) ContentScale.Fit else ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().then(if (fav.itemType == MediaItemType.LIVE) Modifier.padding(10.dp) else Modifier),
                                )
                            } else {
                                ChillioPlaceholderBox(fav.title)
                            }
                        }
                        Surface(
                            onClick = {
                                scope.launch {
                                    profileRepository.toggleFavorite(
                                        prefs.activeProfileId ?: "default_profile",
                                        fav.itemKey, fav.itemType, fav.title, fav.posterUrl, fav.playbackUrl,
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(DsR.drawable.ic_x_bold),
                                    contentDescription = stringResource(DsR.string.action_remove),
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Portrait Movie Detail Screen (VodMax mobile rule):
 * Full-bleed top backdrop blending into obsidian background, floating back button,
 * inset poster + title + metadata + rating badges, full-width Play button + soft actions, plot.
 */
@Composable
fun MovieDetailScreen(
    serverId: Long,
    movieId: String,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    var movie by remember { mutableStateOf<VodMovie?>(null) }
    var showExternalPicker by remember { mutableStateOf(false) }

    LaunchedEffect(serverId, movieId) { movie = accountRepository.getMovie(serverId, movieId) }
    val m = movie ?: return

    val itemKey = "movie_${m.serverId}_${m.id}"
    val isFav = favorites.any { it.itemKey == itemKey }
    val isImmersive = prefs.mediaDetailsStyle == MediaDetailsStylePreference.IMMERSIVE

    Box(modifier = Modifier.fillMaxSize().background(extended.baseBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(if (isImmersive) 300.dp else 210.dp)) {
                val heroUrl = m.backdropUrl ?: m.posterUrl
                if (!heroUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = heroUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(extended.cardElevated))
                }
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent,
                                extended.baseBackground.copy(alpha = 0.85f),
                                extended.baseBackground,
                            ),
                        ),
                    ),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = hPad),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .width(106.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                            .background(extended.cardElevated),
                    ) {
                        if (!m.posterUrl.isNullOrBlank()) {
                            AsyncImage(model = m.posterUrl, contentDescription = m.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            ChillioPlaceholderBox(m.name)
                        }
                    }
                    Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = m.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            m.year?.let { add(it.toString()) }
                            m.runtimeMinutes?.takeIf { it > 0 }?.let { add(stringResource(DsR.string.vod_runtime_min, it)) }
                            if (m.genre.isNotBlank()) add(m.genre)
                        }
                        if (meta.isNotEmpty()) {
                            Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = extended.mutedText, maxLines = 2)
                        }
                        m.rating?.takeIf { it > 0.0 }?.let {
                            ChillioRatingBadge("tmdb", String.format(Locale.US, "%.1f", it))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = hPad).padding(top = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.action_play),
                    iconRes = DsR.drawable.ic_play_fill,
                    onClick = {
                        onPlay(
                            PlaybackRequest(itemKey, MediaItemType.MOVIE, m.name, url = m.playbackUrl, posterUrl = m.posterUrl, serverId = m.serverId),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSoftButton(
                        text = stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite),
                        iconRes = if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular,
                        active = isFav,
                        tint = if (isFav) extended.brandPink else Color.White,
                        onClick = {
                            scope.launch {
                                profileRepository.toggleFavorite(
                                    prefs.activeProfileId ?: "default_profile",
                                    itemKey, MediaItemType.MOVIE, m.name, m.posterUrl, m.playbackUrl,
                                )
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    ChilphoneSoftButton(
                        text = stringResource(DsR.string.action_play_external),
                        iconRes = DsR.drawable.ic_frame_corners_bold,
                        onClick = { showExternalPicker = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (m.overview.isNotBlank()) {
                    Text(
                        text = m.overview,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }

        FloatingBackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = hPad, vertical = 12.dp),
        )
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

/**
 * Portrait Series Detail Screen:
 * Full-bleed backdrop + inset poster + metadata + primary Play first episode + Favorite,
 * horizontal Season selector, and vertical full-width Episode cards with thumbnail stills.
 */
@Composable
fun SeriesDetailScreen(
    serverId: Long,
    seriesId: String,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val episodes by accountRepository.observeSeriesEpisodes(serverId, seriesId).collectAsState(initial = emptyList())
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
    LaunchedEffect(seasons) {
        if (selectedSeason !in seasons) selectedSeason = seasons.first()
    }
    val seasonEps = remember(episodes, selectedSeason) { episodes.filter { it.seasonNumber == selectedSeason } }
    val firstPlayable = seasonEps.firstOrNull() ?: episodes.firstOrNull()
    val itemKey = "series_${sr.serverId}_${sr.id}"
    val isFav = favorites.any { it.itemKey == itemKey }

    Box(modifier = Modifier.fillMaxSize().background(extended.baseBackground)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item("hero") {
                Box(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                    val heroUrl = sr.backdropUrl ?: sr.posterUrl
                    if (!heroUrl.isNullOrBlank()) {
                        AsyncImage(model = heroUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(extended.cardElevated))
                    }
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    extended.baseBackground.copy(alpha = 0.85f),
                                    extended.baseBackground,
                                ),
                            ),
                        ),
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(102.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                                .background(extended.cardElevated),
                        ) {
                            if (!sr.posterUrl.isNullOrBlank()) {
                                AsyncImage(model = sr.posterUrl, contentDescription = sr.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                ChillioPlaceholderBox(sr.name)
                            }
                        }
                        Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = sr.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val meta = buildList {
                                if (sr.airYear.isNotBlank()) add(sr.airYear)
                                if (sr.genre.isNotBlank()) add(sr.genre)
                            }
                            if (meta.isNotEmpty()) {
                                Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = extended.mutedText, maxLines = 2)
                            }
                            sr.rating?.takeIf { it > 0.0 }?.let {
                                ChillioRatingBadge("tmdb", String.format(Locale.US, "%.1f", it))
                            }
                        }
                    }
                }
            }

            item("actions") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = hPad),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChilphoneAccentButton(
                            text = stringResource(DsR.string.action_play),
                            iconRes = DsR.drawable.ic_play_fill,
                            enabled = firstPlayable != null,
                            onClick = {
                                firstPlayable?.let { ep ->
                                    onPlay(
                                        PlaybackRequest(
                                            "ep_${ep.serverId}_${ep.seriesId}_${ep.id}",
                                            MediaItemType.EPISODE,
                                            "${sr.name} • S${ep.seasonNumber}E${ep.episodeNumber}",
                                            subtitle = ep.title,
                                            url = ep.playbackUrl,
                                            posterUrl = ep.stillUrl ?: sr.posterUrl,
                                            serverId = ep.serverId,
                                            seriesId = ep.seriesId,
                                            currentEpisodeId = ep.id,
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1.2f),
                        )
                        ChilphoneSoftButton(
                            text = stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite),
                            iconRes = if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular,
                            active = isFav,
                            tint = if (isFav) extended.brandPink else Color.White,
                            onClick = {
                                scope.launch {
                                    profileRepository.toggleFavorite(
                                        prefs.activeProfileId ?: "default_profile",
                                        itemKey, MediaItemType.SERIES, sr.name, sr.posterUrl, null,
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (sr.overview.isNotBlank()) {
                        Text(
                            text = sr.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                }
            }

            item("seasons") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.vod_episodes),
                        subtitle = stringResource(DsR.string.vod_episodes_count, seasonEps.size),
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(seasons) { sNum ->
                            ChilphoneFilterChip(
                                label = stringResource(DsR.string.vod_season_label, sNum),
                                selected = selectedSeason == sNum,
                                onClick = { selectedSeason = sNum },
                            )
                        }
                    }
                }
            }

            if (seasonEps.isEmpty()) {
                item("no_eps") {
                    Text(
                        text = stringResource(DsR.string.vod_no_episodes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = extended.mutedText,
                        modifier = Modifier.padding(horizontal = hPad, vertical = 12.dp),
                    )
                }
            } else {
                items(seasonEps, key = { it.id }) { ep ->
                    Surface(
                        onClick = {
                            onPlay(
                                PlaybackRequest(
                                    "ep_${ep.serverId}_${ep.seriesId}_${ep.id}",
                                    MediaItemType.EPISODE,
                                    "${sr.name} • S${ep.seasonNumber}E${ep.episodeNumber}",
                                    subtitle = ep.title,
                                    url = ep.playbackUrl,
                                    posterUrl = ep.stillUrl ?: sr.posterUrl,
                                    serverId = ep.serverId,
                                    seriesId = ep.seriesId,
                                    currentEpisodeId = ep.id,
                                ),
                            )
                        },
                        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                        color = extended.cardElevated,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = hPad),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(112.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                val thumb = ep.stillUrl ?: sr.backdropUrl ?: sr.posterUrl
                                if (!thumb.isNullOrBlank()) {
                                    AsyncImage(
                                        model = thumb,
                                        contentDescription = ep.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_play_fill),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "E${ep.episodeNumber} · ${ep.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                ep.runtimeMinutes?.takeIf { it > 0 }?.let { min ->
                                    Text(
                                        text = stringResource(DsR.string.vod_runtime_min, min),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        text = ep.overview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extended.mutedText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingBackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart).padding(horizontal = hPad, vertical = 12.dp),
        )
    }
}

@Composable
private fun FloatingBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.62f),
        modifier = modifier.size(42.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(DsR.drawable.ic_arrow_left_bold),
                contentDescription = stringResource(DsR.string.action_back),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
