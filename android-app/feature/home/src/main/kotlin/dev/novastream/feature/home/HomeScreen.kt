package dev.novastream.feature.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphonePosterCard
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSectionTitle
import dev.novastream.core.designsystem.ChilphoneSoftButton
import dev.novastream.core.designsystem.ChilphoneWideCard
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.designsystem.phonePosterWidth
import dev.novastream.core.designsystem.phoneWideCardWidth
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.core.model.WatchState
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import java.util.Locale

/**
 * Chilphone Portrait-First Home Screen (VodMax-inspired mobile vertical flow):
 * - Stacked hero card: full-width 16:9 framed backdrop blending smoothly into obsidian canvas,
 *   metadata line, concise 2-line overview, thumb-friendly Play + Details buttons.
 * - Clean compact quick-access row with live counts.
 * - Horizontal Continue Watching (16:9 + gradient progress bar), Favorites, Live Highlights,
 *   Recently Added Movies (2:3), and Popular Shows (2:3).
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
    onOpenFavorites: () -> Unit = {},
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val posterWidth = phonePosterWidth()
    val wideWidth = phoneWideCardWidth()

    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val rawChannels by accountRepository.observeLiveChannels(null, prefs.hideAdultContent).collectAsState(initial = emptyList())
    val rawMovies by accountRepository.observeMovies().collectAsState(initial = emptyList())
    val rawSeries by accountRepository.observeSeries().collectAsState(initial = emptyList())
    val channels = remember(rawChannels, prefs.hiddenCategoryIds) {
        rawChannels.filter { "live_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val movies = remember(rawMovies, prefs.hiddenCategoryIds) {
        rawMovies.filter { "movie_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val series = remember(rawSeries, prefs.hiddenCategoryIds) {
        rawSeries.filter { "series_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val watchStates by profileRepository.watchStates.collectAsState(initial = emptyList())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())

    val continueItems = remember(watchStates) {
        watchStates.filter { !it.isCompleted && it.positionMs > 5_000L }.take(12)
    }
    var resumePrompt by remember { mutableStateOf<WatchState?>(null) }

    if (accounts.isEmpty() && channels.isEmpty() && movies.isEmpty() && series.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ChillioBrandLogo(height = 48.dp)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(DsR.string.onboarding_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(DsR.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.mutedText,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.action_add_account),
                    iconRes = DsR.drawable.ic_plus_bold,
                    onClick = onAddAccount,
                    modifier = Modifier.fillMaxWidth(0.85f),
                )
            }
        }
        return
    }

    val featuredMovie = remember(movies) {
        movies.firstOrNull { !it.backdropUrl.isNullOrBlank() } ?: movies.firstOrNull { !it.posterUrl.isNullOrBlank() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        // 1. Stacked Portrait Hero (VodMax mobile rule: picture above, details & CTAs below)
        if (featuredMovie != null) {
            item("hero") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(extended.cardElevated)
                            .clickable { onOpenMovieDetail(featuredMovie.serverId, featuredMovie.id) },
                    ) {
                        AsyncImage(
                            model = featuredMovie.backdropUrl ?: featuredMovie.posterUrl,
                            contentDescription = featuredMovie.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            Color.Transparent,
                                            extended.baseBackground.copy(alpha = 0.85f),
                                        ),
                                    ),
                                ),
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(ChilphoneRadii.Badge.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                        ) {
                            Text(
                                text = stringResource(DsR.string.home_featured),
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        featuredMovie.rating?.takeIf { it > 0.0 }?.let { r ->
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(ChilphoneRadii.Badge.dp),
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(
                                        painterResource(DsR.drawable.ic_star_fill),
                                        contentDescription = null,
                                        tint = ChilphoneColors.StarGold,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        String.format(Locale.US, "%.1f", r),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad)
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = featuredMovie.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            featuredMovie.year?.let { add(it.toString()) }
                            if (featuredMovie.genre.isNotBlank()) add(featuredMovie.genre)
                            featuredMovie.runtimeMinutes?.takeIf { it > 0 }?.let {
                                add(stringResource(DsR.string.vod_runtime_min, it))
                            }
                        }
                        if (meta.isNotEmpty()) {
                            Text(
                                text = meta.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (featuredMovie.overview.isNotBlank()) {
                            Text(
                                text = featuredMovie.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChilphoneAccentButton(
                                text = stringResource(DsR.string.action_play),
                                iconRes = DsR.drawable.ic_play_fill,
                                onClick = {
                                    onPlay(
                                        PlaybackRequest(
                                            itemKey = "movie_${featuredMovie.serverId}_${featuredMovie.id}",
                                            itemType = MediaItemType.MOVIE,
                                            title = featuredMovie.name,
                                            url = featuredMovie.playbackUrl,
                                            posterUrl = featuredMovie.posterUrl,
                                            serverId = featuredMovie.serverId,
                                        ),
                                    )
                                },
                                modifier = Modifier.weight(1.2f),
                            )
                            ChilphoneSoftButton(
                                text = stringResource(DsR.string.action_details),
                                iconRes = DsR.drawable.ic_info_bold,
                                onClick = { onOpenMovieDetail(featuredMovie.serverId, featuredMovie.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 2. Compact Mobile Quick Access Grid (2x2 clean obsidian tiles)
        item("quick_hubs") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = hPad),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickHubCard(stringResource(DsR.string.nav_live), "${channels.size}", DsR.drawable.ic_broadcast_bold, onOpenLive, Modifier.weight(1f))
                    QuickHubCard(stringResource(DsR.string.nav_movies), "${movies.size}", DsR.drawable.ic_play_fill, onOpenMovies, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickHubCard(stringResource(DsR.string.nav_series), "${series.size}", DsR.drawable.ic_television_bold, onOpenSeries, Modifier.weight(1f))
                    QuickHubCard(stringResource(DsR.string.nav_epg), stringResource(DsR.string.epg_now), DsR.drawable.ic_layout_bold, onOpenEpg, Modifier.weight(1f))
                }
            }
        }

        // 3. Continue Watching shelf (16:9 + gradient progress bar)
        if (continueItems.isNotEmpty()) {
            item("continue") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.home_continue_watching),
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(continueItems, key = { it.itemKey }) { item ->
                            val frac = if (item.durationMs > 0L) (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f) else 0f
                            ChilphoneWideCard(
                                title = item.title,
                                progressFraction = frac,
                                onClick = { resumePrompt = item },
                                modifier = Modifier.width(wideWidth),
                            ) {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    ChillioPlaceholderBox(item.title)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Favorites shelf
        if (favorites.isNotEmpty()) {
            item("favorites") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.home_favorites),
                        actionLabel = stringResource(DsR.string.action_see_all),
                        onAction = onOpenFavorites,
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(favorites.take(16), key = { "${it.profileId}_${it.itemKey}" }) { fav ->
                            ChilphonePosterCard(
                                title = fav.title,
                                badgeText = if (fav.itemType == MediaItemType.LIVE) stringResource(DsR.string.player_live_badge) else null,
                                onClick = {
                                    when (fav.itemType) {
                                        MediaItemType.MOVIE -> {
                                            val parts = fav.itemKey.split("_")
                                            if (parts.size >= 3) {
                                                onOpenMovieDetail(parts[1].toLongOrNull() ?: 0L, parts.drop(2).joinToString("_"))
                                            } else {
                                                fav.playbackUrl?.let { url ->
                                                    onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = false))
                                                }
                                            }
                                        }
                                        MediaItemType.SERIES -> {
                                            val parts = fav.itemKey.split("_")
                                            if (parts.size >= 3) {
                                                onOpenSeriesDetail(parts[1].toLongOrNull() ?: 0L, parts.drop(2).joinToString("_"))
                                            }
                                        }
                                        else -> {
                                            fav.playbackUrl?.let { url ->
                                                onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = fav.itemType == MediaItemType.LIVE))
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.width(posterWidth),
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
                        }
                    }
                }
            }
        }

        // 5. Live Highlights shelf
        if (channels.isNotEmpty()) {
            item("live_highlights") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.home_live_highlights),
                        actionLabel = stringResource(DsR.string.action_see_all),
                        onAction = onOpenLive,
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(channels.take(16), key = { "${it.serverId}_${it.id}" }) { ch ->
                            ChilphoneWideCard(
                                title = ch.name,
                                onClick = {
                                    onPlay(
                                        PlaybackRequest(
                                            itemKey = "live_${ch.serverId}_${ch.id}",
                                            itemType = MediaItemType.LIVE,
                                            title = ch.name,
                                            url = ch.playbackUrl,
                                            posterUrl = ch.logoUrl,
                                            isLive = true,
                                            serverId = ch.serverId,
                                        ),
                                    )
                                },
                                topStartBadge = {
                                    Surface(color = ChilphoneColors.LiveRed, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            stringResource(DsR.string.player_live_badge),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                },
                                topEndBadge = if (ch.is4k) {
                                    {
                                        Surface(color = ChilphoneColors.StarGold, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "4K",
                                                color = Color.Black,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                } else null,
                                modifier = Modifier.width(172.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF1F222B), Color(0xFF13151B)),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!ch.logoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ch.logoUrl,
                                            contentDescription = ch.name,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().padding(18.dp),
                                        )
                                    } else {
                                        ChillioPlaceholderBox(ch.name)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Recently Added Movies shelf (2:3 posters)
        if (movies.isNotEmpty()) {
            item("movies_row") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.home_movies_recent),
                        actionLabel = stringResource(DsR.string.action_see_all),
                        onAction = onOpenMovies,
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(movies.take(18), key = { "${it.serverId}_${it.id}" }) { m ->
                            ChilphonePosterCard(
                                title = m.name,
                                subtitle = if (prefs.posterLayout.showYear) m.year?.toString() else null,
                                rating = m.rating,
                                showTitle = prefs.posterLayout.showTitles,
                                onClick = { onOpenMovieDetail(m.serverId, m.id) },
                                modifier = Modifier.width(posterWidth),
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

        // 7. Popular Shows shelf (2:3 posters)
        if (series.isNotEmpty()) {
            item("series_row") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChilphoneSectionTitle(
                        title = stringResource(DsR.string.home_series_recent),
                        actionLabel = stringResource(DsR.string.action_see_all),
                        onAction = onOpenSeries,
                        modifier = Modifier.padding(horizontal = hPad),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = hPad),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(series.take(18), key = { "${it.serverId}_${it.id}" }) { sr ->
                            ChilphonePosterCard(
                                title = sr.name,
                                subtitle = if (prefs.posterLayout.showYear) sr.airYear.ifBlank { null } else null,
                                rating = sr.rating,
                                showTitle = prefs.posterLayout.showTitles,
                                onClick = { onOpenSeriesDetail(sr.serverId, sr.id) },
                                modifier = Modifier.width(posterWidth),
                            ) {
                                if (!sr.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = sr.posterUrl,
                                        contentDescription = sr.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    ChillioPlaceholderBox(sr.name)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    resumePrompt?.let { ws ->
        AlertDialog(
            onDismissRequest = { resumePrompt = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(ws.title, color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(DsR.string.home_continue_watching), color = extended.mutedText) },
            confirmButton = {
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.continue_watching_resume),
                    onClick = {
                        resumePrompt = null
                        onPlay(
                            PlaybackRequest(
                                ws.itemKey, ws.itemType, ws.title,
                                url = ws.playbackUrl, posterUrl = ws.posterUrl,
                                startPositionMs = ws.positionMs, isLive = ws.itemType == MediaItemType.LIVE,
                            ),
                        )
                    },
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resumePrompt = null
                        onPlay(
                            PlaybackRequest(
                                ws.itemKey, ws.itemType, ws.title,
                                url = ws.playbackUrl, posterUrl = ws.posterUrl,
                                startPositionMs = 0L, isLive = ws.itemType == MediaItemType.LIVE,
                            ),
                        )
                    },
                ) {
                    Text(stringResource(DsR.string.continue_watching_start_over), color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun QuickHubCard(
    title: String,
    badge: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = extended.cardElevated,
        modifier = modifier.height(54.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                badge,
                style = MaterialTheme.typography.labelSmall,
                color = extended.mutedText,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
