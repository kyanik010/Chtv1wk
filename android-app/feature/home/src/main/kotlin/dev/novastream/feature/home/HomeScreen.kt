package dev.novastream.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository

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
    onPlay: (PlaybackRequest) -> Unit,
) {
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val liveChannels by accountRepository.observeLiveChannels("ALL", prefs.hideAdultContent).collectAsState(initial = emptyList())
    val movies by accountRepository.observeMovies().collectAsState(initial = emptyList())
    val series by accountRepository.observeSeries().collectAsState(initial = emptyList())
    val watchStates by profileRepository.watchStates.collectAsState(initial = emptyList())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    val activeProfileId = prefs.activeProfileId ?: "default_profile"
    val myWatch = watchStates.filter { it.profileId == activeProfileId && !it.isCompleted }
    val myFavs = favorites.filter { it.profileId == activeProfileId }

    LazyColumn(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HubCard(stringResource(DsR.string.nav_live), "${liveChannels.size}", Modifier.weight(1f), onOpenLive)
                HubCard(stringResource(DsR.string.nav_movies), "${movies.size}", Modifier.weight(1f), onOpenMovies)
                HubCard(stringResource(DsR.string.nav_series), "${series.size}", Modifier.weight(1f), onOpenSeries)
                HubCard(stringResource(DsR.string.nav_epg), stringResource(DsR.string.epg_now), Modifier.weight(1f), onOpenEpg)
            }
        }
        if (accounts.isEmpty() && liveChannels.isEmpty() && movies.isEmpty() && series.isEmpty()) {
            item {
                EmptyStateView(
                    stringResource(DsR.string.home_empty_title),
                    stringResource(DsR.string.home_empty_subtitle),
                    actionLabel = stringResource(DsR.string.action_add_account),
                    onAction = onAddAccount,
                )
            }
        }
        if (myWatch.isNotEmpty()) {
            item { SectionHeader(stringResource(DsR.string.home_continue_watching)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(myWatch, key = { it.itemKey }) { w ->
                        FocusableCard(
                            onClick = { onPlay(PlaybackRequest(w.itemKey, w.itemType, w.title, url = w.playbackUrl, posterUrl = w.posterUrl, startPositionMs = w.positionMs, isLive = w.itemType == MediaItemType.LIVE)) },
                            modifier = Modifier.width(200.dp),
                        ) {
                            Column {
                                AsyncImage(w.posterUrl, w.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.height(6.dp))
                                Text(w.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        if (myFavs.isNotEmpty()) {
            item { SectionHeader(stringResource(DsR.string.home_favorites)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(myFavs, key = { "${it.profileId}_${it.itemKey}" }) { fav ->
                        FocusableCard(
                            onClick = {
                                val url = fav.playbackUrl
                                if (url != null) onPlay(PlaybackRequest(fav.itemKey, fav.itemType, fav.title, url = url, posterUrl = fav.posterUrl, isLive = fav.itemType == MediaItemType.LIVE))
                            },
                            modifier = Modifier.width(170.dp),
                        ) {
                            Text(fav.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
        if (liveChannels.isNotEmpty()) {
            item { SectionHeader(stringResource(DsR.string.home_live_highlights)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(liveChannels.take(15), key = { "${it.serverId}_${it.id}" }) { ch ->
                        FocusableCard(
                            onClick = { onPlay(PlaybackRequest("live_${ch.serverId}_${ch.id}", MediaItemType.LIVE, ch.name, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true)) },
                            modifier = Modifier.width(170.dp),
                        ) {
                            Column {
                                AsyncImage(ch.logoUrl, ch.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().height(72.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        if (movies.isNotEmpty()) {
            item { SectionHeader(stringResource(DsR.string.home_movies_recent)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(movies.take(15), key = { "${it.serverId}_${it.id}" }) { mv ->
                        FocusableCard(onClick = { onOpenMovieDetail(mv.serverId, mv.id) }, modifier = Modifier.width(140.dp)) {
                            Column {
                                AsyncImage(mv.posterUrl, mv.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.height(6.dp))
                                Text(mv.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        if (series.isNotEmpty()) {
            item { SectionHeader(stringResource(DsR.string.home_series_recent)) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(series.take(15), key = { "${it.serverId}_${it.id}" }) { sr ->
                        FocusableCard(onClick = { onOpenSeriesDetail(sr.serverId, sr.id) }, modifier = Modifier.width(140.dp)) {
                            Column {
                                AsyncImage(sr.posterUrl, sr.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)))
                                Spacer(Modifier.height(6.dp))
                                Text(sr.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubCard(title: String, badge: String, modifier: Modifier, onClick: () -> Unit) {
    FocusableCard(onClick = onClick, modifier = modifier.height(78.dp)) {
        Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(badge, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
}
