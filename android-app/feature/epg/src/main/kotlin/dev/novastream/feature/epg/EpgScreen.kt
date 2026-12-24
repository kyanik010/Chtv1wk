package dev.novastream.feature.epg

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.Formatters
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.EpgChannel
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import kotlinx.coroutines.launch

@Composable
fun EpgScreen(accountRepository: AccountRepository, epgRepository: EpgRepository, onPlay: (PlaybackRequest) -> Unit) {
    val scope = rememberCoroutineScope()
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val liveChannels by accountRepository.observeLiveChannels("ALL", true).collectAsState(initial = emptyList())
    var loading by remember { mutableStateOf(true) }
    var channels by remember { mutableStateOf<List<EpgChannel>>(emptyList()) }
    var programsMap by remember { mutableStateOf<Map<String, List<EpgProgram>>>(emptyMap()) }
    var reloadTick by remember { mutableStateOf(0) }

    LaunchedEffect(reloadTick) {
        loading = true
        val now = System.currentTimeMillis()
        val (ch, map) = epgRepository.getGuideGrid(now - 3600_000L, now + 12 * 3600_000L)
        channels = ch; programsMap = map; loading = false
    }

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(DsR.string.epg_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Button(
                enabled = !loading && accounts.any { !it.epgUrl.isNullOrBlank() },
                onClick = {
                    scope.launch {
                        loading = true
                        accounts.filter { !it.epgUrl.isNullOrBlank() }.forEach { epgRepository.refreshFromXmltv(it.id, it.epgUrl!!) }
                        reloadTick++
                    }
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text(stringResource(DsR.string.epg_load_action)) }
        }
        when {
            loading -> LoadingStateView(stringResource(DsR.string.state_loading), modifier = Modifier.weight(1f))
            channels.isEmpty() -> EmptyStateView(stringResource(DsR.string.epg_empty_title), stringResource(DsR.string.epg_empty_subtitle), modifier = Modifier.weight(1f))
            else -> LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(channels, key = { it.uid }) { ch ->
                    val label = ch.displayNames.firstOrNull() ?: ch.channelId
                    val matchedLive = liveChannels.firstOrNull { it.epgChannelId == ch.channelId }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FocusableCard(
                            onClick = {
                                if (matchedLive != null) onPlay(PlaybackRequest("live_${matchedLive.serverId}_${matchedLive.id}", MediaItemType.LIVE, matchedLive.name, url = matchedLive.playbackUrl, posterUrl = matchedLive.logoUrl, isLive = true))
                            },
                            modifier = Modifier.width(190.dp),
                        ) {
                            Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            items(programsMap[ch.uid].orEmpty(), key = { it.id }) { prog ->
                                FocusableCard(
                                    onClick = {
                                        if (matchedLive != null) onPlay(PlaybackRequest("live_${matchedLive.serverId}_${matchedLive.id}", MediaItemType.LIVE, matchedLive.name, subtitle = prog.title, url = matchedLive.playbackUrl, posterUrl = matchedLive.logoUrl, isLive = true))
                                    },
                                    modifier = Modifier.width(230.dp),
                                ) {
                                    Column(modifier = Modifier.padding(2.dp)) {
                                        Text("${Formatters.formatTimeEpochMs(prog.startEpochMs)} – ${Formatters.formatTimeEpochMs(prog.endEpochMs)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.height(2.dp))
                                        Text(prog.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
