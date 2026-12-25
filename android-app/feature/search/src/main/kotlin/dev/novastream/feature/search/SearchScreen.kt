package dev.novastream.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.UnifiedSearchResult
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.delay

/**
 * Restored Chillio Search screen with decoded ic_search and exact section labels:
 * Live / Movies / TV Shows / Now Playing (search_section_*).
 */
@Composable
fun SearchScreen(
    metadataRepository: MetadataRepository,
    epgRepository: EpgRepository,
    profileRepository: ProfileRepository,
    onOpenMovieDetail: (Long, String) -> Unit,
    onOpenSeriesDetail: (Long, String) -> Unit,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf(UnifiedSearchResult()) }
    var epgResults by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }

    LaunchedEffect(query, prefs.hideAdultContent) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            result = UnifiedSearchResult()
            epgResults = emptyList()
            return@LaunchedEffect
        }
        delay(220)
        result = metadataRepository.searchLocalLibrary(trimmed, prefs.hideAdultContent)
        epgResults = epgRepository.searchPrograms(trimmed)
    }

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(DsR.string.search_placeholder)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(DsR.drawable.ic_search),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        val empty = result.liveChannels.isEmpty() && result.movies.isEmpty() && result.series.isEmpty() && epgResults.isEmpty()
        when {
            query.trim().length < 2 -> EmptyStateView(stringResource(DsR.string.nav_search), stringResource(DsR.string.search_empty))
            empty -> EmptyStateView(stringResource(DsR.string.search_no_results), query)
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (result.liveChannels.isNotEmpty()) {
                    item("s_live") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChillioSectionHeader(stringResource(DsR.string.nav_live), iconRes = DsR.drawable.ic_broadcast_bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(result.liveChannels, key = { "${it.serverId}_${it.id}" }) { ch ->
                                    ChillioFocusCard(
                                        onClick = { onPlay(PlaybackRequest("live_${ch.serverId}_${ch.id}", MediaItemType.LIVE, ch.name, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true, serverId = ch.serverId)) },
                                        modifier = Modifier.width(190.dp).height(64.dp),
                                    ) {
                                        Text(ch.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (result.movies.isNotEmpty()) {
                    item("s_movies") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChillioSectionHeader(stringResource(DsR.string.nav_movies), iconRes = DsR.drawable.ic_play_fill)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(result.movies, key = { "${it.serverId}_${it.id}" }) { m ->
                                    ChillioFocusCard(onClick = { onOpenMovieDetail(m.serverId, m.id) }, modifier = Modifier.width(190.dp).height(64.dp)) {
                                        Text(m.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (result.series.isNotEmpty()) {
                    item("s_series") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChillioSectionHeader(stringResource(DsR.string.nav_series), iconRes = DsR.drawable.ic_television_bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(result.series, key = { "${it.serverId}_${it.id}" }) { sr ->
                                    ChillioFocusCard(onClick = { onOpenSeriesDetail(sr.serverId, sr.id) }, modifier = Modifier.width(190.dp).height(64.dp)) {
                                        Text(sr.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (epgResults.isNotEmpty()) {
                    item("s_epg") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChillioSectionHeader(stringResource(DsR.string.search_epg_results), iconRes = DsR.drawable.ic_clock_bold)
                            epgResults.take(12).forEach { prog ->
                                Row {
                                    Text(prog.title, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.width(8.dp))
                                    Text(prog.channelUid, color = extended.mutedText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
