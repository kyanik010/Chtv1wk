package dev.novastream.feature.epg

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LoadingStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.model.EpgChannel
import dev.novastream.core.model.EpgProgram
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class GuideTimeWindow { NOW, TONIGHT, TOMORROW }

/**
 * Chilphone portrait-first TV Guide / EPG screen:
 * - Header with compact Refresh button
 * - Single-row time jump chips (Now / Tonight / Tomorrow)
 * - Selected program detail card with Watch Live action
 * - Vertical channel-grouped schedule cards with active-now teal accent bar
 */
@Composable
fun EpgScreen(
    accountRepository: AccountRepository,
    epgRepository: EpgRepository,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val liveChannels by accountRepository.observeLiveChannels(null, hideAdult = true).collectAsState(initial = emptyList())

    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var timeWindow by remember { mutableStateOf(GuideTimeWindow.NOW) }
    var epgChannels by remember { mutableStateOf<List<EpgChannel>>(emptyList()) }
    var programsMap by remember { mutableStateOf<Map<String, List<EpgProgram>>>(emptyMap()) }
    var selectedProgram by remember { mutableStateOf<Pair<EpgChannel, EpgProgram>?>(null) }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    suspend fun loadGrid(window: GuideTimeWindow) {
        loading = true
        val now = System.currentTimeMillis()
        val (fromMs, toMs) = when (window) {
            GuideTimeWindow.NOW -> (now - 30 * 60_000L) to (now + 8 * 3600_000L)
            GuideTimeWindow.TONIGHT -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 18)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = maxOf(now - 30 * 60_000L, cal.timeInMillis)
                val end = cal.timeInMillis + 6 * 3600_000L
                start to maxOf(start + 6 * 3600_000L, end)
            }
            GuideTimeWindow.TOMORROW -> {
                val cal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                cal.timeInMillis to (cal.timeInMillis + 24 * 3600_000L)
            }
        }
        val (ch, map) = epgRepository.getGuideGrid(fromMs, toMs)
        epgChannels = ch
        programsMap = map
        loading = false
    }

    LaunchedEffect(timeWindow) { loadGrid(timeWindow) }
    BackHandler(enabled = selectedProgram != null) { selectedProgram = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground),
    ) {
        // Header + Refresh action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(DsR.string.epg_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = {
                    if (!refreshing) {
                        refreshing = true
                        scope.launch {
                            accounts.filter { !it.epgUrl.isNullOrBlank() }.forEach {
                                runCatching { epgRepository.refreshFromXmltv(it.id, it.epgUrl!!) }
                            }
                            loadGrid(timeWindow)
                            refreshing = false
                        }
                    }
                },
                shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
                color = Color.White.copy(alpha = 0.11f),
                modifier = Modifier.sizeIn(minHeight = 40.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_arrow_counter_clockwise_bold),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(if (refreshing) DsR.string.state_syncing else DsR.string.epg_load_action),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Single-line time jump chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item("now") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.epg_now),
                    selected = timeWindow == GuideTimeWindow.NOW,
                    iconRes = DsR.drawable.ic_clock_bold,
                    onClick = { timeWindow = GuideTimeWindow.NOW },
                )
            }
            item("tonight") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.epg_tonight),
                    selected = timeWindow == GuideTimeWindow.TONIGHT,
                    onClick = { timeWindow = GuideTimeWindow.TONIGHT },
                )
            }
            item("tomorrow") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.epg_tomorrow),
                    selected = timeWindow == GuideTimeWindow.TOMORROW,
                    onClick = { timeWindow = GuideTimeWindow.TOMORROW },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Selected Program Detail Card
        selectedProgram?.let { (ch, prog) ->
            val matchedLive = liveChannels.firstOrNull {
                it.epgChannelId.equals(ch.channelId, ignoreCase = true) ||
                    ch.displayNames.any { dn -> dn.equals(it.name, ignoreCase = true) }
            }
            Surface(
                shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                color = extended.cardElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad)
                    .padding(bottom = 12.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${ch.displayNames.firstOrNull() ?: ch.channelId}  •  ${timeFmt.format(Date(prog.startEpochMs))} – ${timeFmt.format(Date(prog.endEpochMs))}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            painter = painterResource(DsR.drawable.ic_x_bold),
                            contentDescription = stringResource(DsR.string.action_close),
                            tint = extended.mutedText,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { selectedProgram = null }
                                .padding(4.dp),
                        )
                    }
                    Text(
                        text = prog.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    if (prog.description.isNotBlank()) {
                        Text(
                            text = prog.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = extended.mutedText,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (matchedLive != null) {
                        Spacer(Modifier.height(4.dp))
                        ChilphoneAccentButton(
                            text = stringResource(DsR.string.epg_watch_live),
                            iconRes = DsR.drawable.ic_play_fill,
                            onClick = {
                                onPlay(
                                    PlaybackRequest(
                                        itemKey = "live_${matchedLive.serverId}_${matchedLive.id}",
                                        itemType = MediaItemType.LIVE,
                                        title = matchedLive.name,
                                        subtitle = prog.title,
                                        url = matchedLive.playbackUrl,
                                        posterUrl = matchedLive.logoUrl,
                                        isLive = true,
                                        serverId = matchedLive.serverId,
                                    ),
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Vertical channel-grouped program schedule
        when {
            loading -> LoadingStateView(stringResource(DsR.string.state_loading))
            epgChannels.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateView(
                    title = stringResource(DsR.string.epg_empty_title),
                    subtitle = stringResource(DsR.string.epg_empty_subtitle),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(epgChannels, key = { it.uid }) { ch ->
                    val programs = programsMap[ch.uid].orEmpty()
                    val chName = ch.displayNames.firstOrNull() ?: ch.channelId
                    val matchedLive = liveChannels.firstOrNull {
                        it.epgChannelId.equals(ch.channelId, ignoreCase = true) ||
                            ch.displayNames.any { dn -> dn.equals(it.name, ignoreCase = true) }
                    }
                    Surface(
                        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                        color = extended.cardElevated,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Channel header row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = matchedLive != null) {
                                        if (matchedLive != null) {
                                            onPlay(
                                                PlaybackRequest(
                                                    itemKey = "live_${matchedLive.serverId}_${matchedLive.id}",
                                                    itemType = MediaItemType.LIVE,
                                                    title = matchedLive.name,
                                                    url = matchedLive.playbackUrl,
                                                    posterUrl = matchedLive.logoUrl,
                                                    isLive = true,
                                                    serverId = matchedLive.serverId,
                                                ),
                                            )
                                        }
                                    }
                                    .padding(vertical = 2.dp),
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
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (matchedLive != null) ChilphoneColors.LiveRed else extended.mutedText.copy(alpha = 0.5f)),
                                    )
                                    Text(
                                        text = chName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (matchedLive != null) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_play_fill),
                                        contentDescription = stringResource(DsR.string.epg_watch_live),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            if (programs.isEmpty()) {
                                Text(
                                    text = stringResource(DsR.string.epg_no_programs),
                                    color = extended.mutedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    programs.take(6).forEach { prog ->
                                        val isNow = System.currentTimeMillis() in prog.startEpochMs..prog.endEpochMs
                                        val isSel = selectedProgram?.second?.id == prog.id && selectedProgram?.first?.uid == ch.uid
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(ChilphoneRadii.Control.dp))
                                                .background(
                                                    when {
                                                        isSel -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                        isNow -> Color.White.copy(alpha = 0.08f)
                                                        else -> Color.White.copy(alpha = 0.03f)
                                                    },
                                                )
                                                .clickable { selectedProgram = ch to prog }
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            // Active-now vertical accent bar
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isNow -> MaterialTheme.colorScheme.primary
                                                            isSel -> Color.White
                                                            else -> Color.White.copy(alpha = 0.16f)
                                                        },
                                                    ),
                                            )
                                            Column(modifier = Modifier.width(48.dp)) {
                                                Text(
                                                    text = timeFmt.format(Date(prog.startEpochMs)),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isNow) MaterialTheme.colorScheme.primary else Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Text(
                                                    text = timeFmt.format(Date(prog.endEpochMs)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extended.mutedText,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prog.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White,
                                                    fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (prog.description.isNotBlank()) {
                                                    Text(
                                                        text = prog.description,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = extended.mutedText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (isNow) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = stringResource(DsR.string.epg_now),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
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
            }
        }
    }
}
