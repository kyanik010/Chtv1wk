package dev.novastream.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSectionTitle
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.metadata.UnifiedSearchResult
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SearchScope { ALL, LIVE, MOVIES, SERIES, EPG }

/**
 * Chilphone portrait-first Search screen:
 * - Rounded obsidian search field with instant clear button
 * - Single-row scope filter chips (All / Live / Movies / Shows / Guide) with counts
 * - Rich thumbnail result cards (Coil AsyncImage) for Live, Movies, Shows, and EPG rows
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
    val hPad = phoneHorizontalPadding()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var query by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf(SearchScope.ALL) }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf(UnifiedSearchResult()) }
    var epgResults by remember { mutableStateOf<List<EpgProgram>>(emptyList()) }

    LaunchedEffect(query, prefs.hideAdultContent) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            result = UnifiedSearchResult()
            epgResults = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(220)
        result = metadataRepository.searchLocalLibrary(trimmed, prefs.hideAdultContent)
        epgResults = epgRepository.searchPrograms(trimmed)
        searching = false
    }

    val totalCount = result.liveChannels.size + result.movies.size + result.series.size + epgResults.size
    val showLive = (scopeFilter == SearchScope.ALL || scopeFilter == SearchScope.LIVE) && result.liveChannels.isNotEmpty()
    val showMovies = (scopeFilter == SearchScope.ALL || scopeFilter == SearchScope.MOVIES) && result.movies.isNotEmpty()
    val showSeries = (scopeFilter == SearchScope.ALL || scopeFilter == SearchScope.SERIES) && result.series.isNotEmpty()
    val showEpg = (scopeFilter == SearchScope.ALL || scopeFilter == SearchScope.EPG) && epgResults.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground),
    ) {
        // Header + Search Input
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(DsR.string.nav_search),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(DsR.string.search_placeholder),
                        color = extended.mutedText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                painter = painterResource(DsR.drawable.ic_x_bold),
                                contentDescription = stringResource(DsR.string.clear_search),
                                tint = extended.mutedText,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = extended.cardElevated,
                    unfocusedContainerColor = extended.cardElevated,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Scope filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item("all") {
                val label = stringResource(DsR.string.search_scope_all) + if (totalCount > 0) " ($totalCount)" else ""
                ChilphoneFilterChip(
                    label = label,
                    selected = scopeFilter == SearchScope.ALL,
                    onClick = { scopeFilter = SearchScope.ALL },
                )
            }
            item("live") {
                val label = stringResource(DsR.string.nav_live) + if (result.liveChannels.isNotEmpty()) " (${result.liveChannels.size})" else ""
                ChilphoneFilterChip(
                    label = label,
                    selected = scopeFilter == SearchScope.LIVE,
                    iconRes = DsR.drawable.ic_broadcast_bold,
                    onClick = { scopeFilter = SearchScope.LIVE },
                )
            }
            item("movies") {
                val label = stringResource(DsR.string.nav_movies) + if (result.movies.isNotEmpty()) " (${result.movies.size})" else ""
                ChilphoneFilterChip(
                    label = label,
                    selected = scopeFilter == SearchScope.MOVIES,
                    iconRes = DsR.drawable.ic_play_fill,
                    onClick = { scopeFilter = SearchScope.MOVIES },
                )
            }
            item("series") {
                val label = stringResource(DsR.string.nav_series) + if (result.series.isNotEmpty()) " (${result.series.size})" else ""
                ChilphoneFilterChip(
                    label = label,
                    selected = scopeFilter == SearchScope.SERIES,
                    iconRes = DsR.drawable.ic_television_bold,
                    onClick = { scopeFilter = SearchScope.SERIES },
                )
            }
            item("epg") {
                val label = stringResource(DsR.string.nav_epg_short) + if (epgResults.isNotEmpty()) " (${epgResults.size})" else ""
                ChilphoneFilterChip(
                    label = label,
                    selected = scopeFilter == SearchScope.EPG,
                    iconRes = DsR.drawable.ic_clock_bold,
                    onClick = { scopeFilter = SearchScope.EPG },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        when {
            query.trim().length < 2 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateView(
                    title = stringResource(DsR.string.nav_search),
                    subtitle = stringResource(DsR.string.search_empty),
                )
            }
            searching -> LoadingStateView(stringResource(DsR.string.state_loading))
            !showLive && !showMovies && !showSeries && !showEpg -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateView(
                    title = stringResource(DsR.string.search_no_results),
                    subtitle = query.trim(),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (showLive) {
                    item("hdr_live") {
                        ChilphoneSectionTitle(
                            title = stringResource(DsR.string.nav_live),
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                        )
                    }
                    items(result.liveChannels, key = { "l_${it.serverId}_${it.id}" }) { ch ->
                        SearchResultRow(
                            title = ch.name,
                            subtitle = if (ch.is4k) "${stringResource(DsR.string.player_live_badge)} • 4K" else stringResource(DsR.string.player_live_badge),
                            imageUrl = ch.logoUrl,
                            isWideLogo = true,
                            isLive = true,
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
                        )
                    }
                }

                if (showMovies) {
                    item("hdr_movies") {
                        ChilphoneSectionTitle(
                            title = stringResource(DsR.string.nav_movies),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(result.movies, key = { "m_${it.serverId}_${it.id}" }) { m ->
                        val meta = listOfNotNull(m.year?.toString(), m.genre.takeIf { it.isNotBlank() }).joinToString(" • ")
                        SearchResultRow(
                            title = m.name,
                            subtitle = meta.ifBlank { stringResource(DsR.string.nav_movies) },
                            imageUrl = m.posterUrl,
                            rating = m.rating,
                            onClick = { onOpenMovieDetail(m.serverId, m.id) },
                        )
                    }
                }

                if (showSeries) {
                    item("hdr_series") {
                        ChilphoneSectionTitle(
                            title = stringResource(DsR.string.nav_series),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(result.series, key = { "s_${it.serverId}_${it.id}" }) { sr ->
                        val meta = listOfNotNull(sr.airYear.takeIf { it.isNotBlank() }, sr.genre.takeIf { it.isNotBlank() }).joinToString(" • ")
                        SearchResultRow(
                            title = sr.name,
                            subtitle = meta.ifBlank { stringResource(DsR.string.nav_series) },
                            imageUrl = sr.posterUrl,
                            rating = sr.rating,
                            onClick = { onOpenSeriesDetail(sr.serverId, sr.id) },
                        )
                    }
                }

                if (showEpg) {
                    item("hdr_epg") {
                        ChilphoneSectionTitle(
                            title = stringResource(DsR.string.search_epg_results),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }
                    items(epgResults.take(20), key = { "e_${it.id}_${it.channelUid}" }) { prog ->
                        val isNow = System.currentTimeMillis() in prog.startEpochMs..prog.endEpochMs
                        Surface(
                            shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                            color = extended.cardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = 34.dp)
                                        .clip(CircleShape)
                                        .background(if (isNow) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.2f)),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = prog.title,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${timeFmt.format(Date(prog.startEpochMs))} – ${timeFmt.format(Date(prog.endEpochMs))} • ${prog.channelUid}",
                                        color = if (isNow) MaterialTheme.colorScheme.primary else extended.mutedText,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit,
    isWideLogo: Boolean = false,
    isLive: Boolean = false,
    rating: Double? = null,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = extended.cardElevated,
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 68.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(
                        width = if (isWideLogo) 62.dp else 46.dp,
                        height = if (isWideLogo) 44.dp else 66.dp,
                    )
                    .clip(RoundedCornerShape(ChilphoneRadii.Badge.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        contentScale = if (isWideLogo) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(if (isWideLogo) 4.dp else 0.dp),
                    )
                } else {
                    ChillioPlaceholderBox(title)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isLive) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(ChilphoneColors.LiveRed),
                        )
                    }
                    Text(
                        text = subtitle,
                        color = if (isLive) ChilphoneColors.LiveRed else extended.mutedText,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (rating != null && rating > 0.0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_star_fill),
                        contentDescription = null,
                        tint = ChilphoneColors.StarGold,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", rating),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Icon(
                painter = painterResource(DsR.drawable.ic_caret_right_bold),
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
