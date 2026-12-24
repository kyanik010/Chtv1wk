package dev.novastream.feature.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.novastream.core.designsystem.EmptyStateView
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.MediaItemType
import dev.novastream.core.model.PlaybackRequest
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun LiveScreen(accountRepository: AccountRepository, profileRepository: ProfileRepository, onPlay: (PlaybackRequest) -> Unit) {
    val scope = rememberCoroutineScope()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val categories by accountRepository.observeCategories(CategoryMediaType.LIVE).collectAsState(initial = emptyList())
    val favorites by profileRepository.favorites.collectAsState(initial = emptyList())
    var selectedCat by remember { mutableStateOf("ALL") }
    val activeProfileId = prefs.activeProfileId ?: "default_profile"
    val favKeys = remember(favorites, activeProfileId) { favorites.filter { it.profileId == activeProfileId }.map { it.itemKey }.toSet() }
    val channels by accountRepository.observeLiveChannels(if (selectedCat == "FAV") "ALL" else selectedCat, prefs.hideAdultContent).collectAsState(initial = emptyList())
    val visible = remember(channels, selectedCat, favKeys) { if (selectedCat == "FAV") channels.filter { "live_${it.serverId}_${it.id}" in favKeys } else channels }

    Row(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LazyColumn(modifier = Modifier.width(210.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { Text(stringResource(DsR.string.live_categories), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp)) }
            item { CategoryRow(stringResource(DsR.string.live_all_channels), selectedCat == "ALL") { selectedCat = "ALL" } }
            item { CategoryRow(stringResource(DsR.string.live_4k_channels), selectedCat == "4K") { selectedCat = "4K" } }
            item { CategoryRow(stringResource(DsR.string.live_favorites), selectedCat == "FAV") { selectedCat = "FAV" } }
            items(categories, key = { "${it.serverId}_${it.id}" }) { cat -> CategoryRow(cat.name, selectedCat == cat.id) { selectedCat = cat.id } }
        }
        if (visible.isEmpty()) {
            EmptyStateView(stringResource(DsR.string.live_no_channels), stringResource(DsR.string.home_empty_subtitle), modifier = Modifier.weight(1f).fillMaxHeight())
        } else {
            LazyVerticalGrid(columns = GridCells.Adaptive(minSize = 190.dp), modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(visible, key = { "${it.serverId}_${it.id}" }) { ch ->
                    val key = "live_${ch.serverId}_${ch.id}"
                    val isFav = key in favKeys
                    FocusableCard(onClick = { onPlay(PlaybackRequest(key, MediaItemType.LIVE, ch.name, url = ch.playbackUrl, posterUrl = ch.logoUrl, isLive = true)) }, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(ch.logoUrl, ch.name, contentScale = ContentScale.Fit, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ch.name, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                                if (ch.is4k) Text("4K UHD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            }
                            IconButton(onClick = { scope.launch { profileRepository.toggleFavorite(activeProfileId, key, MediaItemType.LIVE, ch.name, ch.logoUrl, ch.playbackUrl) } }) {
                                Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = stringResource(if (isFav) DsR.string.action_unfavorite else DsR.string.action_favorite), tint = if (isFav) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryRow(title: String, selected: Boolean, onClick: () -> Unit) {
    FocusableCard(onClick = onClick, containerColor = if (selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}
