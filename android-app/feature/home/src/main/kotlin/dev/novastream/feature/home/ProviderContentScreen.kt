package dev.novastream.feature.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.common.LiveChannelNameFormatter
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.accounts.ProviderContentBundle
import dev.novastream.data.profiles.ProfileRepository

/**
 * Dedicated screen displaying IPTV-only content belonging strictly to the selected platform.
 * Section order (mandatory): 1. Channels -> 2. Movies -> 3. Series.
 * Never mixes content from other platforms or external metadata APIs.
 */
@Composable
fun ProviderContentScreen(
    providerId: String,
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onBack: () -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val bundleFlow = remember(providerId, prefs.hideAdultContent) {
        accountRepository.observeProviderContent(providerId, prefs.hideAdultContent)
    }
    val bundle by bundleFlow.collectAsState(
        initial = ProviderContentBundle(providerId = providerId, displayName = providerId),
    )
    val listState = rememberLazyListState()

    val visibleChannels = remember(bundle.channels, prefs.hiddenCategoryIds) {
        bundle.channels.filter { "live_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val visibleMovies = remember(bundle.movies, prefs.hiddenCategoryIds) {
        bundle.movies.filter { "movie_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }
    val visibleSeries = remember(bundle.series, prefs.hiddenCategoryIds) {
        bundle.series.filter { "series_${it.serverId}_${it.categoryId}" !in prefs.hiddenCategoryIds }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item("header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_arrow_left_bold),
                        contentDescription = stringResource(DsR.string.action_back),
                        tint = Color.White,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bundle.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            DsR.string.provider_counts_summary,
                            visibleChannels.size,
                            visibleMovies.size,
                            visibleSeries.size,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.mutedText,
                    )
                }
            }
        }

        if (visibleChannels.isEmpty() && visibleMovies.isEmpty() && visibleSeries.isEmpty()) {
            item("empty_all") {
                EmptyStateView(
                    title = stringResource(DsR.string.provider_empty_title, bundle.displayName),
                    subtitle = stringResource(DsR.string.provider_empty_subtitle),
                )
            }
        } else {
            // 1. Platform Channels
            item("provider_channels") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(
                        title = stringResource(DsR.string.provider_section_channels, bundle.displayName),
                        iconRes = DsR.drawable.ic_broadcast_bold,
                    )
                    if (visibleChannels.isEmpty()) {
                        Text(
                            text = stringResource(DsR.string.provider_section_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(visibleChannels, key = { "${it.serverId}_${it.id}" }) { ch ->
                                val displayName = remember(ch.name, prefs.liveNamingCleanupsEnabled, prefs.liveNamingEmojisEnabled) {
                                    LiveChannelNameFormatter.format(
                                        ch.name,
                                        cleanupEnabled = prefs.liveNamingCleanupsEnabled,
                                        keepEmojis = prefs.liveNamingEmojisEnabled,
                                    )
                                }
                                ChillioFocusCard(
                                    onClick = {
                                        onPlay(
                                            PlaybackRequest(
                                                itemKey = "live_${ch.serverId}_${ch.id}",
                                                itemType = MediaItemType.LIVE,
                                                title = displayName,
                                                url = ch.playbackUrl,
                                                posterUrl = ch.logoUrl,
                                                isLive = true,
                                                serverId = ch.serverId,
                                            ),
                                        )
                                    },
                                    contentPadding = 8.dp,
                                    modifier = Modifier.width(164.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp))) {
                                            if (!ch.logoUrl.isNullOrBlank()) {
                                                AsyncImage(model = ch.logoUrl, contentDescription = displayName, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
                                            } else {
                                                ChillioPlaceholderBox(displayName)
                                            }
                                            if (ch.is4k) {
                                                Surface(color = extended.ratingGold, shape = RoundedCornerShape(4.dp), modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                                                    Text("4K", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                                }
                                            }
                                        }
                                        Text(displayName, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Platform Movies
            item("provider_movies") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(
                        title = stringResource(DsR.string.provider_section_movies, bundle.displayName),
                        iconRes = DsR.drawable.ic_play_fill,
                    )
                    if (visibleMovies.isEmpty()) {
                        Text(
                            text = stringResource(DsR.string.provider_section_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(visibleMovies, key = { "${it.serverId}_${it.id}" }) { m ->
                                ChillioFocusCard(
                                    onClick = { onOpenMovieDetail(m.serverId, m.id) },
                                    contentPadding = 6.dp,
                                    modifier = Modifier.width(136.dp),
                                ) {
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

            // 3. Platform Series
            item("provider_series") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioSectionHeader(
                        title = stringResource(DsR.string.provider_section_series, bundle.displayName),
                        iconRes = DsR.drawable.ic_television_bold,
                    )
                    if (visibleSeries.isEmpty()) {
                        Text(
                            text = stringResource(DsR.string.provider_section_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extended.mutedText,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(visibleSeries, key = { "${it.serverId}_${it.id}" }) { sr ->
                                ChillioFocusCard(
                                    onClick = { onOpenSeriesDetail(sr.serverId, sr.id) },
                                    contentPadding = 6.dp,
                                    modifier = Modifier.width(136.dp),
                                ) {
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
        }

        item("bottom_space") { Spacer(Modifier.height(16.dp)) }
    }
}
