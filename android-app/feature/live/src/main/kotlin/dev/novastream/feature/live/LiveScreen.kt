package dev.novastream.feature.live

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.ChillioPlaceholderBox
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSheetGrip
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

/**
 * Chilphone portrait-first Live TV screen:
 * - Header with channel count & modal category picker sheet
 * - Inline live filter search field
 * - Single-line horizontally scrollable filter chips (All / 4K HDR / Favorites / Categories)
 * - Clean 1-column channel rows (number | logo box | name & badges | favorite heart)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(
    accountRepository: AccountRepository,
    profileRepository: ProfileRepository,
    onPlay: (PlaybackRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()

    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val rawCategories by accountRepository.observeCategories(CategoryMediaType.LIVE).collectAsState(initial = emptyList())
    val categories = remember(rawCategories, prefs.hiddenCategoryIds) {
        rawCategories.filter { cat -> "live_${cat.serverId}_${cat.id}" !in prefs.hiddenCategoryIds }
    }
    val categoryNameMap = remember(categories) {
        categories.associate { "${it.serverId}_${it.id}" to it.name }
    }
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())

    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var filterQuery by remember { mutableStateOf("") }
    var showCategorySheet by remember { mutableStateOf(false) }

    val rawChannels by accountRepository.observeLiveChannels(selectedCategory, prefs.hideAdultContent).collectAsState(initial = emptyList())
    val favKeys = remember(favorites) {
        favorites.filter { it.itemType == MediaItemType.LIVE }.map { it.itemKey }.toSet()
    }
    val channels = remember(rawChannels, onlyFavorites, favKeys, prefs.hiddenCategoryIds, filterQuery) {
        val visible = rawChannels.filter { ch -> "live_${ch.serverId}_${ch.categoryId}" !in prefs.hiddenCategoryIds }
        val favFiltered = if (onlyFavorites) visible.filter { "live_${it.serverId}_${it.id}" in favKeys } else visible
        val q = filterQuery.trim()
        if (q.isBlank()) favFiltered else favFiltered.filter { it.name.contains(q, ignoreCase = true) }
    }

    val activeScopeLabel = when {
        onlyFavorites -> stringResource(DsR.string.live_favorites)
        selectedCategory == "4K" -> stringResource(DsR.string.live_4k_channels)
        selectedCategory != null -> categories.firstOrNull { it.id == selectedCategory }?.name ?: stringResource(DsR.string.live_categories)
        else -> stringResource(DsR.string.live_all_channels)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground),
    ) {
        // Header row: Title + count + Categories sheet trigger
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(DsR.string.nav_live),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$activeScopeLabel • ${channels.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (categories.isNotEmpty()) {
                Surface(
                    onClick = { showCategorySheet = true },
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
                            painter = painterResource(DsR.drawable.ic_layout_bold),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(DsR.string.live_categories),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Inline channel search bar
        TextField(
            value = filterQuery,
            onValueChange = { filterQuery = it },
            placeholder = {
                Text(
                    text = stringResource(DsR.string.live_search_hint),
                    color = extended.mutedText,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    painter = painterResource(DsR.drawable.ic_search),
                    contentDescription = null,
                    tint = extended.mutedText,
                    modifier = Modifier.size(18.dp),
                )
            },
            trailingIcon = {
                if (filterQuery.isNotEmpty()) {
                    IconButton(onClick = { filterQuery = "" }) {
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
            shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad),
        )

        Spacer(Modifier.height(10.dp))

        // Single-line scrollable filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            item("all") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.vod_filter_all),
                    selected = !onlyFavorites && selectedCategory == null,
                    iconRes = DsR.drawable.ic_squares_four_bold,
                    onClick = {
                        onlyFavorites = false
                        selectedCategory = null
                    },
                )
            }
            item("4k") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.live_4k_channels),
                    selected = !onlyFavorites && selectedCategory == "4K",
                    iconRes = DsR.drawable.ic_star_four_fill,
                    onClick = {
                        onlyFavorites = false
                        selectedCategory = "4K"
                    },
                )
            }
            item("fav") {
                ChilphoneFilterChip(
                    label = stringResource(DsR.string.live_favorites),
                    selected = onlyFavorites,
                    iconRes = DsR.drawable.ic_heart_fill,
                    onClick = {
                        onlyFavorites = true
                        selectedCategory = null
                    },
                )
            }
            items(categories, key = { "chip_${it.serverId}_${it.id}" }) { cat ->
                ChilphoneFilterChip(
                    label = cat.name,
                    selected = !onlyFavorites && selectedCategory == cat.id,
                    onClick = {
                        onlyFavorites = false
                        selectedCategory = cat.id
                    },
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // 1-Column mobile channel list
        if (channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad),
                contentAlignment = Alignment.Center,
            ) {
                EmptyStateView(
                    title = stringResource(DsR.string.live_no_channels),
                    subtitle = stringResource(DsR.string.home_empty_subtitle),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(channels, key = { _, ch -> "${ch.serverId}_${ch.id}" }) { index, ch ->
                    val itemKey = "live_${ch.serverId}_${ch.id}"
                    val isFav = itemKey in favKeys
                    val categoryLabel = categoryNameMap["${ch.serverId}_${ch.categoryId}"].orEmpty()

                    Surface(
                        onClick = {
                            onPlay(
                                PlaybackRequest(
                                    itemKey = itemKey,
                                    itemType = MediaItemType.LIVE,
                                    title = ch.name,
                                    url = ch.playbackUrl,
                                    posterUrl = ch.logoUrl,
                                    isLive = true,
                                    serverId = ch.serverId,
                                ),
                            )
                        },
                        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                        color = extended.cardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 68.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            // Channel number
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.mutedText,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(26.dp),
                            )

                            // Logo box
                            Box(
                                modifier = Modifier
                                    .size(width = 58.dp, height = 42.dp)
                                    .clip(RoundedCornerShape(ChilphoneRadii.Badge.dp))
                                    .background(Color.White.copy(alpha = 0.06f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!ch.logoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ch.logoUrl,
                                        contentDescription = ch.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                    )
                                } else {
                                    ChillioPlaceholderBox(ch.name)
                                }
                            }

                            // Name + live dot / 4K / category
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ChilphoneColors.LiveRed),
                                    )
                                    Text(
                                        text = stringResource(DsR.string.player_live_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChilphoneColors.LiveRed,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (ch.is4k) {
                                        Surface(
                                            color = ChilphoneColors.StarGold.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(4.dp),
                                        ) {
                                            Text(
                                                text = "4K",
                                                color = ChilphoneColors.StarGold,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    if (categoryLabel.isNotBlank()) {
                                        Text(
                                            text = categoryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                }
                            }

                            // Favorite heart button
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        profileRepository.toggleFavorite(
                                            prefs.activeProfileId ?: "default_profile",
                                            itemKey,
                                            MediaItemType.LIVE,
                                            ch.name,
                                            ch.logoUrl,
                                            ch.playbackUrl,
                                        )
                                    }
                                },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isFav) DsR.drawable.ic_heart_fill else DsR.drawable.ic_heart_regular,
                                    ),
                                    contentDescription = stringResource(
                                        if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite,
                                    ),
                                    tint = if (isFav) extended.brandPink else Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet category picker for fast browsing across large IPTV lists
    if (showCategorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
            sheetState = sheetState,
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(topStart = ChilphoneRadii.Panel.dp, topEnd = ChilphoneRadii.Panel.dp),
            dragHandle = { ChilphoneSheetGrip() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = stringResource(DsR.string.live_categories),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item("sheet_all") {
                        CategorySheetRow(
                            title = stringResource(DsR.string.live_all_channels),
                            iconRes = DsR.drawable.ic_squares_four_bold,
                            selected = !onlyFavorites && selectedCategory == null,
                            onClick = {
                                onlyFavorites = false
                                selectedCategory = null
                                showCategorySheet = false
                            },
                        )
                    }
                    item("sheet_4k") {
                        CategorySheetRow(
                            title = stringResource(DsR.string.live_4k_channels),
                            iconRes = DsR.drawable.ic_star_four_fill,
                            selected = !onlyFavorites && selectedCategory == "4K",
                            onClick = {
                                onlyFavorites = false
                                selectedCategory = "4K"
                                showCategorySheet = false
                            },
                        )
                    }
                    item("sheet_fav") {
                        CategorySheetRow(
                            title = stringResource(DsR.string.live_favorites),
                            iconRes = DsR.drawable.ic_heart_fill,
                            selected = onlyFavorites,
                            onClick = {
                                onlyFavorites = true
                                selectedCategory = null
                                showCategorySheet = false
                            },
                        )
                    }
                    items(categories, key = { "sheet_${it.serverId}_${it.id}" }) { cat ->
                        CategorySheetRow(
                            title = cat.name,
                            iconRes = DsR.drawable.ic_folder_regular,
                            selected = !onlyFavorites && selectedCategory == cat.id,
                            onClick = {
                                onlyFavorites = false
                                selectedCategory = cat.id
                                showCategorySheet = false
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySheetRow(
    title: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f)
    val tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(ChilphoneRadii.Control.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = title,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(DsR.drawable.ic_check_circle_fill),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
