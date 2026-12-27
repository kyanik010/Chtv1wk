package dev.novastream.feature.epg

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.EpgChannel
import dev.novastream.core.common.EpgRelativeTimeFormatter
import dev.novastream.core.common.Formatters
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import kotlinx.coroutines.launch

/**
 * Restored Chillio TV Guide / EPG screen:
 * - Preview thumbnail/details banner at top (matches TVGuide program -> thumbnail BackHandler)
 * - Horizontal timeline grid of channels and upcoming programs.
 */
@Composable
fun EpgScreen(
    accountRepository: AccountRepository,
    epgRepository: EpgRepository,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val liveChannelsFlow = remember { accountRepository.observeLiveChannels(null, hideAdult = true) }
    val liveChannels by liveChannelsFlow.collectAsState(initial = emptyList())
    val liveByEpgId = remember(liveChannels) {
        liveChannels.mapNotNull { ch -> ch.epgChannelId?.takeIf { it.isNotBlank() }?.lowercase()?.let { it to ch } }.toMap()
    }
    val liveByNameLower = remember(liveChannels) {
        liveChannels.associateBy { it.name.lowercase() }
    }

    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var epgChannels by remember { mutableStateOf<List<EpgChannel>>(emptyList()) }
    var programsMap by remember { mutableStateOf<Map<String, List<EpgProgram>>>(emptyMap()) }
    var selectedProgram by remember { mutableStateOf<Pair<EpgChannel, EpgProgram>?>(null) }

    var guideNowMs by remember { mutableStateOf(System.currentTimeMillis()) }

    suspend fun loadGrid() {
        loading = true
        val now = System.currentTimeMillis()
        guideNowMs = now
        val (ch, map) = epgRepository.getGuideGrid(now - 3600_000L, now + 12 * 3600_000L)
        epgChannels = ch
        programsMap = map
        loading = false
    }

    LaunchedEffect(Unit) { loadGrid() }
    BackHandler(enabled = selectedProgram != null) { selectedProgram = null }

    Column(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChillioSectionHeader(
                title = stringResource(DsR.string.epg_title),
                iconRes = DsR.drawable.ic_layout_bold,
                modifier = Modifier.weight(1f),
            )
            ChillioGlassPill(
                label = if (refreshing) stringResource(DsR.string.state_syncing) else stringResource(DsR.string.epg_load_action),
                iconRes = DsR.drawable.ic_arrow_counter_clockwise_bold,
                onClick = {
                    if (!refreshing) {
                        refreshing = true
                        scope.launch {
                            accounts.filter { !it.epgUrl.isNullOrBlank() }.forEach {
                                runCatching { epgRepository.refreshFromXmltv(it.id, it.epgUrl!!) }
                            }
                            loadGrid()
                            refreshing = false
                        }
                    }
                },
            )
        }

        // Restored Chillio TVGuide Preview Card (selected program -> Play channel)
        selectedProgram?.let { (ch, prog) ->
            val matchedLive = remember(ch, liveByEpgId, liveByNameLower) {
                liveByEpgId[ch.channelId.lowercase()]
                    ?: ch.displayNames.firstNotNullOfOrNull { dn -> liveByNameLower[dn.lowercase()] }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extended.glassSurface,
                border = BorderStroke(1.dp, extended.glassBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${ch.displayNames.firstOrNull() ?: ch.channelId}  •  ${Formatters.formatTimeEpochMs(prog.startEpochMs)} – ${Formatters.formatTimeEpochMs(prog.endEpochMs)}  •  ${EpgRelativeTimeFormatter.formatEnglish(prog.startEpochMs, prog.endEpochMs, guideNowMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(prog.title, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        if (prog.description.isNotBlank()) {
                            Text(prog.description, style = MaterialTheme.typography.bodySmall, color = extended.mutedText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    if (matchedLive != null) {
                        Spacer(Modifier.width(14.dp))
                        Button(
                            onClick = {
                                onPlay(PlaybackRequest("live_${matchedLive.serverId}_${matchedLive.id}", MediaItemType.LIVE, matchedLive.name, subtitle = prog.title, url = matchedLive.playbackUrl, posterUrl = matchedLive.logoUrl, isLive = true, serverId = matchedLive.serverId))
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) {
                            Icon(painterResource(DsR.drawable.ic_play_fill), contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(DsR.string.action_play), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when {
            loading -> LoadingStateView(stringResource(DsR.string.state_loading))
            epgChannels.isEmpty() -> EmptyStateView(
                title = stringResource(DsR.string.epg_empty_title),
                subtitle = stringResource(DsR.string.epg_empty_subtitle),
            )
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                    items(epgChannels, key = { it.uid }) { ch ->
                        val programs = programsMap[ch.uid].orEmpty()
                        val chName = ch.displayNames.firstOrNull() ?: ch.channelId
                        val matchedLive = remember(ch, liveByEpgId, liveByNameLower) {
                            liveByEpgId[ch.channelId.lowercase()]
                                ?: ch.displayNames.firstNotNullOfOrNull { dn -> liveByNameLower[dn.lowercase()] }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ChillioFocusCard(
                                onClick = {
                                    if (matchedLive != null) {
                                        onPlay(PlaybackRequest("live_${matchedLive.serverId}_${matchedLive.id}", MediaItemType.LIVE, matchedLive.name, url = matchedLive.playbackUrl, posterUrl = matchedLive.logoUrl, isLive = true, serverId = matchedLive.serverId))
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                containerColor = extended.cardElevated,
                                contentPadding = 10.dp,
                                modifier = Modifier.width(170.dp).height(64.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                                    Text(chName, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (programs.isEmpty()) {
                                Box(modifier = Modifier.weight(1f).height(64.dp), contentAlignment = Alignment.CenterStart) {
                                    Text(stringResource(DsR.string.epg_no_programs), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                                }
                            } else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                items(programs, key = { "${ch.uid}_${it.id}" }) { prog ->
                                    val isNow = guideNowMs in prog.startEpochMs..prog.endEpochMs
                                    val isSel = selectedProgram?.second?.id == prog.id && selectedProgram?.first?.uid == ch.uid
                                    ChillioFocusCard(
                                        onClick = { selectedProgram = ch to prog },
                                        shape = RoundedCornerShape(10.dp),
                                        containerColor = when {
                                            isSel -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                            isNow -> Color.White.copy(alpha = 0.16f)
                                            else -> extended.glassSurface
                                        },
                                        contentPadding = 10.dp,
                                        modifier = Modifier.width(210.dp).height(64.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxSize()) {
                                            Text(
                                                text = remember(prog.startEpochMs, prog.endEpochMs) { "${Formatters.formatTimeEpochMs(prog.startEpochMs)} – ${Formatters.formatTimeEpochMs(prog.endEpochMs)}" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isNow) extended.ratingGold else extended.mutedText,
                                            )
                                            Text(prog.title, style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
}
