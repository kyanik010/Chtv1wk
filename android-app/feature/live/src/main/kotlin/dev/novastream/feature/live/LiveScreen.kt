package dev.novastream.feature.live

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import dev.novastream.core.designsystem.ChillioDrawerSplitView
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.common.LiveChannelNameFormatter
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.MediaSortOrder
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

/**
 * Restored Chillio LiveScreen using ChillioDrawerSplitView
 * ("DrawerSplitView drawer enter", "LiveScreen navigate to drawer", "LiveScreen restore focus").
 * Sections: All Live Streams, 4K HDR, Favorites, IPTV Categories.
 */
@Composable
fun LiveScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val liveCategoriesFlow = remember { accountRepository.observeCategories(CategoryMediaType.LIVE) }
    val rawCategories by liveCategoriesFlow.collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds, prefs.liveCategoriesSortOrder) {
        val visible = rawCategories.filter { cat -> "live_${cat.serverId}_${cat.id}" !in prefs.hiddenCategoryIds }
        when (prefs.liveCategoriesSortOrder) {
            MediaSortOrder.ALPHABETICAL -> visible.sortedBy { it.name.lowercase() }
            else -> visible.sortedBy { it.displayOrder }
        }
    }
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())

    var drawerOpen by rememberSaveable { mutableStateOf(true) }
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyFavorites by rememberSaveable { mutableStateOf(false) }
    var lastSelectedChannelKey by rememberSaveable { mutableStateOf<String?>(null) }
    val drawerListState = rememberLazyListState()
    val channelGridState = rememberLazyGridState()

    val rawChannelsFlow = remember(selectedCategory, prefs.hideAdultContent) { accountRepository.observeLiveChannels(selectedCategory, prefs.hideAdultContent) }
    val rawChannels by rawChannelsFlow.collectAsState(initial = emptyList())
    val favKeys = remember(favorites) { favorites.filter { it.itemType == MediaItemType.LIVE }.map { it.itemKey }.toSet() }
    val channels = remember(rawChannels, onlyFavorites, favKeys, prefs.hiddenCategoryIds, prefs.liveChannelsSortOrder) {
        val visible = if (prefs.hiddenCategoryIds.isEmpty()) rawChannels else rawChannels.filter { ch -> "live_${ch.serverId}_${ch.categoryId}" !in prefs.hiddenCategoryIds }
        val filtered = if (onlyFavorites) visible.filter { "live_${it.serverId}_${it.id}" in favKeys } else visible
        when (prefs.liveChannelsSortOrder) {
            MediaSortOrder.ALPHABETICAL -> filtered.sortedBy { it.name.lowercase() }
            MediaSortOrder.DATE_ADDED -> filtered.sortedByDescending { it.addedEpochMs }
            else -> filtered.sortedBy { it.displayOrder }
        }
    }

    // BackHandler toggles drawer like Chillio ("LiveScreen navigate to drawer")
    BackHandler(enabled = !drawerOpen) { drawerOpen = true }

    ChillioDrawerSplitView(
        drawerOpen = drawerOpen,
        drawerWidth = 250.dp,
        drawerContent = {
            LazyColumn(
                state = drawerListState,
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    ChillioSectionHeader(
                        title = stringResource(DsR.string.nav_live),
                        iconRes = DsR.drawable.ic_broadcast_bold,
                    )
                }
                item {
                    DrawerSectionItem(
                        title = stringResource(DsR.string.live_all_channels),
                        iconRes = DsR.drawable.ic_squares_four_bold,
                        selected = !onlyFavorites && selectedCategory == null,
                        onClick = { onlyFavorites = false; selectedCategory = null },
                    )
                }
                item {
                    DrawerSectionItem(
                        title = stringResource(DsR.string.live_4k_channels),
                        iconRes = DsR.drawable.ic_star_four_fill,
                        selected = !onlyFavorites && selectedCategory == "4K",
                        onClick = { onlyFavorites = false; selectedCategory = "4K" },
                    )
                }
                item {
                    DrawerSectionItem(
                        title = stringResource(DsR.string.live_favorites),
                        iconRes = DsR.drawable.ic_heart_fill,
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = true; selectedCategory = null },
                    )
                }
                if (categories.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(DsR.string.live_categories),
                            style = MaterialTheme.typography.labelLarge,
                            color = extended.mutedText,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                    items(categories, key = { "${it.serverId}_${it.id}" }) { cat ->
                        DrawerSectionItem(
                            title = cat.name,
                            iconRes = DsR.drawable.ic_folder_regular,
                            selected = !onlyFavorites && selectedCategory == cat.id,
                            onClick = { onlyFavorites = false; selectedCategory = cat.id },
                        )
                    }
                }
            }
        },
        mainContent = {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ChillioGlassPill(
                        label = stringResource(if (drawerOpen) DsR.string.action_close else DsR.string.live_categories),
                        iconRes = DsR.drawable.ic_layout_bold,
                        onClick = { drawerOpen = !drawerOpen },
                    )
                    Text(
                        text = "${channels.size} ${stringResource(DsR.string.nav_live)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = extended.mutedText,
                    )
                }

                if (channels.isEmpty()) {
                    EmptyStateView(
                        title = stringResource(DsR.string.live_no_channels),
                        subtitle = stringResource(DsR.string.home_empty_subtitle),
                    )
                } else {
                    LazyVerticalGrid(
                        state = channelGridState,
                        columns = GridCells.Adaptive(minSize = 185.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(channels, key = { "${it.serverId}_${it.id}" }) { ch ->
                            val itemKey = "live_${ch.serverId}_${ch.id}"
                            val displayName = remember(ch.name, prefs.liveNamingCleanupsEnabled, prefs.liveNamingEmojisEnabled) {
                                LiveChannelNameFormatter.format(
                                    ch.name,
                                    cleanupEnabled = prefs.liveNamingCleanupsEnabled,
                                    keepEmojis = prefs.liveNamingEmojisEnabled,
                                )
                            }
                            val isFav = itemKey in favKeys
                            ChillioFocusCard(
                                onClick = {
                                    lastSelectedChannelKey = itemKey
                                    onPlay(PlaybackRequest(itemKey, MediaItemType.LIVE, displayName, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true, serverId = ch.serverId))
                                },
                                containerColor = if (lastSelectedChannelKey == itemKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else extended.glassSurface,
                                contentPadding = 8.dp,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp))) {
                                        if (!ch.logoUrl.isNullOrBlank()) {
                                            AsyncImage(model = ch.logoUrl, contentDescription = ch.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
                                        } else {
                                            ChillioPlaceholderBox(ch.name)
                                        }
                                        // Live indicator pill
                                        Surface(
                                            color = extended.liveRed,
                                            shape = CircleShape,
                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                        ) {
                                            Box(modifier = Modifier.size(8.dp))
                                        }
                                        if (ch.is4k) {
                                            Surface(
                                                color = extended.ratingGold,
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                                            ) {
                                                Text("4K", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    profileRepository.toggleFavorite(
                                                        prefs.activeProfileId ?: "default_profile",
                                                        itemKey, MediaItemType.LIVE, ch.name, ch.logoUrl, ch.playbackUrl,
                                                    )
                                                }
                                            },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular),
                                                contentDescription = null,
                                                tint = if (isFav) extended.brandPink else Color.White.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun DrawerSectionItem(title: String, iconRes: Int, selected: Boolean, onClick: () -> Unit) {
    val extended = LocalChillioExtendedColors.current
    ChillioFocusCard(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        containerColor = if (selected) Color.White.copy(alpha = 0.2f) else Color.Transparent,
        contentPadding = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) Color.White else extended.mutedText,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = title,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
