package dev.novastream.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.novastream.core.model.HomeTabId
import java.util.Locale

/**
 * Responsive horizontal padding for portrait phones (small < 340dp, medium, large/foldable).
 */
@Composable
fun phoneHorizontalPadding(): Dp {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 340 -> 12.dp
        widthDp >= 600 -> 24.dp
        else -> 16.dp
    }
}

@Composable
fun Modifier.adaptivePhonePadding(): Modifier = padding(horizontal = phoneHorizontalPadding())

/**
 * Responsive poster card width tuned for portrait shelves so 2.5–3 cards peek naturally
 * across small (320–360dp), medium (361–420dp), and large phones (421dp+).
 */
@Composable
fun phonePosterWidth(): Dp {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 340 -> 108.dp
        widthDp < 390 -> 118.dp
        widthDp < 440 -> 128.dp
        else -> 140.dp
    }
}

/**
 * Responsive wide (16:9) card width for Continue Watching & Live TV shelves.
 */
@Composable
fun phoneWideCardWidth(): Dp {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 340 -> 208.dp
        widthDp < 420 -> 236.dp
        else -> 264.dp
    }
}

/**
 * Responsive column count for portrait movie/series poster grids.
 */
@Composable
fun phonePosterGridColumns(): Int {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp < 330 -> 2
        widthDp >= 600 -> 4
        else -> 3
    }
}

/**
 * Gradient brush for progress bars & active highlights.
 */
@Composable
fun chilphoneAccentGradient(): Brush {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    return Brush.horizontalGradient(listOf(primary, secondary))
}

/**
 * Portrait Top Header:
 * - Chillio logo wordmark with accent dot on start
 * - Clean compact circular Search, Profile Avatar, and Settings actions on end
 * - Soft downward fade into scrolling content
 */
@Composable
fun ChilphoneTopHeader(
    searchActive: Boolean,
    settingsActive: Boolean,
    profileName: String?,
    onLogoClick: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extended.baseBackground.copy(alpha = 0.96f))
                .padding(horizontal = hPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onLogoClick,
                    )
                    .padding(vertical = 4.dp, horizontal = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
                ChillioBrandLogo(height = 24.dp)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChilphoneHeaderIconButton(
                    iconRes = R.drawable.ic_search,
                    contentDescription = stringResource(R.string.nav_search),
                    selected = searchActive,
                    onClick = onOpenSearch,
                )
                ChilphoneHeaderIconButton(
                    iconRes = R.drawable.ic_settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    selected = settingsActive,
                    onClick = onOpenSettings,
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(onClick = onOpenProfiles),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.sample_avatar),
                        contentDescription = profileName ?: stringResource(R.string.nav_profiles),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(extended.baseBackground.copy(alpha = 0.90f), Color.Transparent),
                    ),
                ),
        )
    }
}

@Composable
private fun ChilphoneHeaderIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f)
    val tint = if (selected) MaterialTheme.colorScheme.primary else Color.White
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier.size(38.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Portrait Bottom Navigation Bar (5 clean thumb-reachable tabs on obsidian canvas)
 * with upward fade lip so scrolling shelves blend softly underneath.
 */
@Composable
fun ChilphoneBottomNavBar(
    visibleTabs: List<HomeTabId>,
    homeActive: Boolean,
    activeTab: HomeTabId?,
    onSelectHome: () -> Unit,
    onSelectTab: (HomeTabId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, extended.baseBackground.copy(alpha = 0.96f)),
                    ),
                ),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extended.baseBackground)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChilphoneBottomNavItem(
                label = stringResource(R.string.nav_home),
                iconRes = if (homeActive) R.drawable.ic_squares_four_fill else R.drawable.ic_squares_four_bold,
                selected = homeActive,
                onClick = onSelectHome,
                modifier = Modifier.weight(1f),
            )
            visibleTabs.forEach { tab ->
                val selected = !homeActive && activeTab == tab
                val label = when (tab) {
                    HomeTabId.LIVE -> stringResource(R.string.nav_live)
                    HomeTabId.MOVIES -> stringResource(R.string.nav_movies)
                    HomeTabId.SHOWS -> stringResource(R.string.nav_series)
                    HomeTabId.TV_GUIDE -> stringResource(R.string.nav_epg_short)
                }
                val iconRes = when (tab) {
                    HomeTabId.LIVE -> if (selected) R.drawable.ic_broadcast_fill else R.drawable.ic_broadcast_bold
                    HomeTabId.MOVIES -> if (selected) R.drawable.ic_play_fill else R.drawable.ic_play_bold
                    HomeTabId.SHOWS -> if (selected) R.drawable.ic_television_fill else R.drawable.ic_television_bold
                    HomeTabId.TV_GUIDE -> if (selected) R.drawable.ic_layout_fill else R.drawable.ic_layout_bold
                }
                ChilphoneBottomNavItem(
                    label = label,
                    iconRes = iconRes,
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ChilphoneBottomNavItem(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    val iconColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else extended.mutedText,
        animationSpec = tween(150),
        label = "bnav_icon",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else extended.mutedText,
        animationSpec = tween(150),
        label = "bnav_label",
    )
    Column(
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = iconColor,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = labelColor,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Clean mobile section header with bold title, optional subtitle, and subtle accent action.
 */
@Composable
fun ChilphoneSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val extended = LocalChillioExtendedColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            ) {
                Text(
                    text = actionLabel,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_caret_right_bold),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/**
 * Flat borderless filter chip (10dp corners) matching the portrait mobile system.
 */
@Composable
fun ChilphoneFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.11f)
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.90f)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
        color = bg,
        modifier = modifier.sizeIn(minHeight = 36.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Signature 2:3 Poster Card (14dp corners, no heavy border, overlaid top badges & optional
 * 4dp progress bar at bottom edge of poster, clean 2-line title + optional subtitle below).
 */
@Composable
fun ChilphonePosterCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    rating: Double? = null,
    badgeText: String? = null,
    progressFraction: Float? = null,
    showTitle: Boolean = true,
    artwork: @Composable BoxScope.() -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                .background(extended.cardElevated),
        ) {
            artwork()

            // Top corner badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(ChilphoneRadii.Badge.dp),
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (rating != null && rating > 0.0) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(ChilphoneRadii.Badge.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_star_fill),
                                contentDescription = null,
                                tint = ChilphoneColors.StarGold,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (progressFraction != null && progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(chilphoneAccentGradient()),
                    )
                }
            }
        }

        if (showTitle) {
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.94f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = extended.mutedText,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Wide 16:9 card (14dp corners) for Continue Watching, Live Highlights, and Featured rows.
 */
@Composable
fun ChilphoneWideCard(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progressFraction: Float? = null,
    topStartBadge: @Composable (() -> Unit)? = null,
    topEndBadge: @Composable (() -> Unit)? = null,
    artwork: @Composable BoxScope.() -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                .background(extended.cardElevated),
        ) {
            artwork()

            if (topStartBadge != null || topEndBadge != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box { topStartBadge?.invoke() }
                    Box { topEndBadge?.invoke() }
                }
            }

            if (progressFraction != null && progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(chilphoneAccentGradient()),
                    )
                }
            }
        }
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = extended.mutedText,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Clean translucent dark action button for mobile portrait surfaces.
 */
@Composable
fun ChilphoneSoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    active: Boolean = false,
    tint: Color? = null,
) {
    val bg = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.12f)
    val contentTint = tint ?: Color.White
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
        color = bg,
        modifier = modifier.sizeIn(minHeight = 46.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = contentTint,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Primary flat accent CTA button matching mobile portrait system (no heavy outlines).
 */
@Composable
fun ChilphoneAccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
        color = if (enabled) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
        modifier = modifier.sizeIn(minHeight = 46.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val fg = if (enabled) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.45f)
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = fg,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Drag grip indicator for bottom sheets.
 */
@Composable
fun ChilphoneSheetGrip(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(vertical = 8.dp)
            .width(42.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.24f)),
    )
}
