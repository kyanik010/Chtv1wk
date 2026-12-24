package dev.novastream.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.Formatters
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.metadata.UnifiedSearchResult
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.delay

@Composable
fun SearchScreen(
    metadataRepository: MetadataRepository,
    epgRepository: EpgRepository,
    profileRepository: ProfileRepository,
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf(UnifiedSearchResult()) }
    var epgResults by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }

    LaunchedEffect(query, prefs.hideAdultContent) {
        val trimmed = query.trim()
        if (trimmed.length < 2) { result = UnifiedSearchResult(); epgResults = emptyList(); searching = false; return@LaunchedEffect }
        searching = true; delay(280L)
        result = metadataRepository.searchLocalLibrary(trimmed, prefs.hideAdultContent)
        epgResults = epgRepository.searchPrograms(trimmed)
        searching = false
    }
    val hasAny = result.liveChannels.isNotEmpty() || result.movies.isNotEmpty() || result.series.isNotEmpty() || epgResults.isNotEmpty()

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(DsR.string.search_placeholder)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            query.trim().length < 2 -> EmptyStateView(stringResource(DsR.string.nav_search), stringResource(DsR.string.search_empty), modifier = Modifier.weight(1f))
            searching -> LoadingStateView(stringResource(DsR.string.state_loading), modifier = Modifier.weight(1f))
            !hasAny -> EmptyStateView(stringResource(DsR.string.nav_search), stringResource(DsR.string.search_no_results), modifier = Modifier.weight(1f))
            else -> LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (result.liveChannels.isNotEmpty()) {
                    item { Text(stringResource(DsR.string.nav_live), style = MaterialTheme.typography.titleMedium) }
                    items(result.liveChannels, key = { "l_${it.serverId}_${it.id}" }) { ch ->
                        FocusableCard(onClick = { onPlay(PlaybackRequest("live_${ch.serverId}_${ch.id}", MediaItemType.LIVE, ch.name, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true)) }, modifier = Modifier.fillMaxWidth()) { Text(ch.name) }
                    }
                }
                if (result.movies.isNotEmpty()) {
                    item { Spacer(Modifier.height(6.dp)); Text(stringResource(DsR.string.nav_movies), style = MaterialTheme.typography.titleMedium) }
                    items(result.movies, key = { "m_${it.serverId}_${it.id}" }) { mv ->
                        FocusableCard(onClick = { onOpenMovieDetail(mv.serverId, mv.id) }, modifier = Modifier.fillMaxWidth()) { Text(mv.name) }
                    }
                }
                if (result.series.isNotEmpty()) {
                    item { Spacer(Modifier.height(6.dp)); Text(stringResource(DsR.string.nav_series), style = MaterialTheme.typography.titleMedium) }
                    items(result.series, key = { "s_${it.serverId}_${it.id}" }) { sr ->
                        FocusableCard(onClick = { onOpenSeriesDetail(sr.serverId, sr.id) }, modifier = Modifier.fillMaxWidth()) { Text(sr.name) }
                    }
                }
                if (epgResults.isNotEmpty()) {
                    item { Spacer(Modifier.height(6.dp)); Text(stringResource(DsR.string.nav_epg), style = MaterialTheme.typography.titleMedium) }
                    items(epgResults, key = { "e_${it.id}" }) { prog ->
                        FocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Text(prog.title, style = MaterialTheme.typography.titleSmall)
                                Text(Formatters.formatTimeEpochMs(prog.startEpochMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
