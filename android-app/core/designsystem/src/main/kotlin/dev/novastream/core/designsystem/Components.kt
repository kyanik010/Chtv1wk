package dev.novastream.core.designsystem

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import android.os.Build
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.EffectiveInputMode
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import dev.novastream.core.model.AppTheme
import dev.novastream.core.model.HomeTabId

@Composable
fun Modifier.adaptiveLandscapePadding(): Modifier =
    if (LocalDeviceProfile.current.applyOverscanPadding) padding(horizontal = 36.dp, vertical = 20.dp)
    else padding(horizontal = 16.dp, vertical = 10.dp)

@Composable
fun ChillioBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val extended = LocalChillioExtendedColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (extended.gradientStart == extended.gradientEnd) {
                    Brush.verticalGradient(listOf(extended.baseBackground, extended.baseBackground))
                } else {
                    Brush.verticalGradient(listOf(extended.gradientStart, extended.gradientEnd))
                },
            ),
        content = content,
    )
}

@Composable
fun NovaStreamBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    ChillioBackground(modifier = modifier, content = content)

@Composable
fun ChillioBrandLogo(modifier: Modifier = Modifier, height: Dp = 28.dp) {
    Image(
        painter = painterResource(R.drawable.chillio_logo),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Fit,
        modifier = modifier.height(height),
    )
}

@Composable
fun NovaStreamLogo(modifier: Modifier = Modifier, compact: Boolean = false) {
    ChillioBrandLogo(modifier = modifier, height = if (compact) 26.dp else 44.dp)
}

/**
 * Chillio 1.4.0 Top Tab Bar — matches HomeScreen ("HomeScreen back to top bar",
 * "HomeScreen initial tabs", TabBarLayoutPreference: Live / Movies / Shows / TV Guide)
 * with glassmorphic pill container (#1AFFFFFF), white active pill, D-Pad focus highlight,
 * and right-side Search (ic_search), Profile avatar (sample_avatar), Settings (ic_settings).
 */
@Composable
fun ChillioTopTabBar(
    tabs: List<HomeTabId>,
    activeTab: HomeTabId?,
    searchActive: Boolean,
    settingsActive: Boolean,
    profileName: String?,
    onSelectTab: (HomeTabId) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onLogoClick: () -> Unit = {},
) {
    val extended = LocalChillioExtendedColors.current
    val isDpad = LocalDeviceProfile.current.effectiveInputMode == EffectiveInputMode.DPAD
    val horizontalPad = if (LocalDeviceProfile.current.applyOverscanPadding) 36.dp else 16.dp
    var logoFocused by remember { mutableStateOf(false) }
    val logoScale by animateFloatAsState(
        targetValue = if (logoFocused && isDpad) 1.06f else 1f,
        animationSpec = tween(120),
        label = "logo_scale",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPad, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Left: Focusable original Chillio white wordmark/logo (returns to Home)
        Surface(
            modifier = Modifier
                .scale(logoScale)
                .onFocusChanged { logoFocused = it.isFocused }
                .focusable()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onLogoClick,
                ),
            shape = RoundedCornerShape(10.dp),
            color = if (logoFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent,
            border = if (logoFocused) BorderStroke(2.dp, extended.focusRing) else null,
        ) {
            ChillioBrandLogo(
                height = 28.dp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }

        // Center: Translucent glass pill tab bar (scrollable on narrow 20:9 / 21:9 & RTL)
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = extended.glassSurface,
                border = BorderStroke(1.dp, extended.glassBorder),
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                tabs.forEach { tab ->
                    val label = when (tab) {
                        HomeTabId.LIVE -> stringResource(R.string.nav_live)
                        HomeTabId.MOVIES -> stringResource(R.string.nav_movies)
                        HomeTabId.SHOWS -> stringResource(R.string.nav_series)
                        HomeTabId.TV_GUIDE -> stringResource(R.string.nav_epg)
                    }
                    val iconRes = when (tab) {
                        HomeTabId.LIVE -> R.drawable.ic_broadcast_bold
                        HomeTabId.MOVIES -> R.drawable.ic_play_fill
                        HomeTabId.SHOWS -> R.drawable.ic_television_bold
                        HomeTabId.TV_GUIDE -> R.drawable.ic_layout_bold
                    }
                    ChillioTopBarTabPill(
                        label = label,
                        iconRes = iconRes,
                        selected = activeTab == tab && !searchActive && !settingsActive,
                        onClick = { onSelectTab(tab) },
                    )
                }
            }
            }
        }

        // Right: Search, Profile Avatar, Settings (using decoded original vector icons)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChillioIconActionButton(
                iconRes = R.drawable.ic_search,
                contentDescription = stringResource(R.string.nav_search),
                selected = searchActive,
                onClick = onOpenSearch,
            )
            ChillioProfileAvatarButton(
                profileName = profileName,
                onClick = onOpenProfiles,
            )
            ChillioIconActionButton(
                iconRes = R.drawable.ic_settings,
                contentDescription = stringResource(R.string.nav_settings),
                selected = settingsActive,
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun ChillioTopBarTabPill(
    label: String,
    @DrawableRes iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val isDpad = LocalDeviceProfile.current.effectiveInputMode == EffectiveInputMode.DPAD
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && isDpad) 1.06f else 1f,
        animationSpec = tween(120),
        label = "tab_scale",
    )
    val bg = when {
        focused -> Color.White
        selected -> Color.White.copy(alpha = 0.22f)
        else -> Color.Transparent
    }
    val fg = when {
        focused -> Color.Black
        selected -> Color.White
        else -> Color.White.copy(alpha = 0.78f)
    }
    val border = when {
        focused -> BorderStroke(2.dp, extended.focusRing)
        selected -> BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
        else -> null
    }
    Surface(
        modifier = Modifier
            .scale(scale)
            .sizeIn(minHeight = 40.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        shape = CircleShape,
        color = bg,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ChillioIconActionButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.1f else 1f,
        animationSpec = tween(120),
        label = "icon_btn_scale",
    )
    val bg = when {
        focused -> Color.White
        selected -> Color.White.copy(alpha = 0.24f)
        else -> extended.glassSurface
    }
    val tint = if (focused) Color.Black else Color.White
    Surface(
        modifier = modifier
            .size(42.dp)
            .scale(scale)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) Color.White else extended.glassBorder),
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

@Composable
private fun ChillioProfileAvatarButton(profileName: String?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.1f else 1f,
        animationSpec = tween(120),
        label = "avatar_scale",
    )
    Box(
        modifier = Modifier
            .size(42.dp)
            .scale(scale)
            .clip(CircleShape)
            .border(
                width = if (focused) 2.5.dp else 1.dp,
                color = if (focused) Color.White else ChillioGlassBorder,
                shape = CircleShape,
            )
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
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

/**
 * Collapsible DrawerSplitView inspired directly by Chillio's DrawerSplitView
 * ("DrawerSplitView drawer enter", "DrawerSplitView restore after navigation").
 */
@Composable
fun ChillioDrawerSplitView(
    drawerOpen: Boolean,
    drawerWidth: Dp = 250.dp,
    drawerContent: @Composable BoxScope.() -> Unit,
    mainContent: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val extended = LocalChillioExtendedColors.current
    val animatedWidth by animateDpAsState(
        targetValue = if (drawerOpen) drawerWidth else 0.dp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "drawer_split_width",
    )
    Row(modifier = modifier.fillMaxSize()) {
        if (animatedWidth > 1.dp) {
            ChillioDrawerPanel(
                drawerOpen = drawerOpen,
                width = animatedWidth,
                backgroundColor = extended.cardElevated.copy(alpha = 0.85f),
                borderColor = extended.glassBorder,
                drawerContent = drawerContent,
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight(), content = mainContent)
    }
}

@Composable
fun ChillioFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = LocalChillioExtendedColors.current.glassSurface,
    contentPadding: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val isDpad = LocalDeviceProfile.current.effectiveInputMode == EffectiveInputMode.DPAD
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && isDpad) 1.055f else 1.0f,
        animationSpec = tween(durationMillis = 130),
        label = "chillio_focus_scale",
    )
    val borderColor = if (isFocused) extended.focusRing else extended.glassBorder
    val borderWidth = if (isFocused) 2.5.dp else 1.dp
    Surface(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clip(shape)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .focusable()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        tonalElevation = if (isFocused) 6.dp else 0.dp,
    ) {
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun FocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = LocalChillioExtendedColors.current.glassSurface,
    contentPadding: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) = ChillioFocusCard(onClick, modifier, shape, containerColor, contentPadding, content)

@Composable
fun ChillioSectionHeader(
    title: String,
    subtitle: String? = null,
    @DrawableRes iconRes: Int? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalChillioExtendedColors.current.mutedText,
                    )
                }
            }
        }
        if (actionLabel != null && onAction != null) {
            ChillioGlassPill(label = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun ChillioGlassPill(
    label: String,
    selected: Boolean = false,
    @DrawableRes iconRes: Int? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
) {
    val extended = LocalChillioExtendedColors.current
    var focused by remember { mutableStateOf(false) }
    val bg = when {
        focused -> Color.White
        selected -> accentColor
        else -> extended.glassSurface
    }
    val fg = when {
        focused -> Color.Black
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val mod = if (onClick != null) {
        Modifier
            .sizeIn(minHeight = 40.dp)
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    } else Modifier
    Surface(
        modifier = mod,
        color = bg,
        shape = CircleShape,
        border = BorderStroke(
            width = if (focused) 2.dp else 1.dp,
            color = if (focused) Color.White else if (selected) accentColor else extended.glassBorder,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(label, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun StreamingProviderChip(
    label: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) = ChillioGlassPill(label = label, selected = selected, accentColor = accentColor, onClick = onClick)

@Composable
fun ChillioRatingBadge(source: String, scoreText: String, modifier: Modifier = Modifier) {
    val iconRes = when (source.lowercase()) {
        "imdb" -> R.drawable.rating_imdb
        "tmdb" -> R.drawable.rating_tmdb
        "meta", "metascore" -> R.drawable.rating_metascore
        "rotten" -> R.drawable.rating_rottentomatoes_rotten
        "rt", "fresh" -> R.drawable.rating_rottentomatoes_fresh
        "popcorn_good" -> R.drawable.rating_rottentomatoes_popcorn_good
        "popcorn_bad" -> R.drawable.rating_rottentomatoes_popcorn_bad
        else -> R.drawable.rating_tmdb
    }
    Surface(
        modifier = modifier,
        color = LocalChillioExtendedColors.current.glassSurface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, LocalChillioExtendedColors.current.glassBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = source,
                modifier = Modifier.size(16.dp),
                contentScale = ContentScale.Fit,
            )
            Text(
                text = scoreText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun RatingPill(sourceLabel: String, scoreText: String, modifier: Modifier = Modifier) =
    ChillioRatingBadge(source = sourceLabel, scoreText = scoreText, modifier = modifier)

@Composable
fun ChillioAccountIcon(@DrawableRes iconRes: Int, label: String, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(iconRes),
        contentDescription = label,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
    )
}

@Composable
fun ChillioPremiumBadge(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.premium_badge),
        contentDescription = stringResource(R.string.upsell_title),
        contentScale = ContentScale.Fit,
        modifier = modifier.height(34.dp),
    )
}

@Composable
fun PulsingWaveLoader(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val rawRes = if (LocalChillioAppTheme.current == AppTheme.WATCHIO) {
        R.raw.loading_animation_watchio
    } else {
        R.raw.loading_animation
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))
    if (composition != null) {
        LottieAnimation(
            composition = composition,
            iterations = LottieConstants.IterateForever,
            modifier = modifier.size(size),
        )
    } else {
        val transition = rememberInfiniteTransition(label = "chillio_loader")
        val barHeights = listOf(0, 140, 280, 420).map { delay ->
            transition.animateFloat(
                initialValue = 10f,
                targetValue = 36f,
                animationSpec = infiniteRepeatable(
                    tween(600, delayMillis = delay, easing = FastOutSlowInEasing),
                    RepeatMode.Reverse,
                ),
                label = "bar_$delay",
            )
        }
        Row(
            modifier = modifier.height(size),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            barHeights.forEachIndexed { idx, h ->
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(h.value.dp)
                        .clip(CircleShape)
                        .background(if (idx % 2 == 0) MaterialTheme.colorScheme.primary else Color(0xFFBD10E0)),
                )
            }
        }
    }
}

@Composable
fun LoadingStateView(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PulsingWaveLoader()
        Spacer(Modifier.height(14.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = LocalChillioExtendedColors.current.mutedText)
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_folder_regular),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = LocalChillioExtendedColors.current.mutedText,
        )
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalChillioExtendedColors.current.mutedText,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    isOffline: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(if (isOffline) R.drawable.ic_wifi_slash_bold else R.drawable.ic_warning_circle_bold),
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = LocalChillioExtendedColors.current.liveRed,
        )
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
            modifier = Modifier.sizeIn(minHeight = 48.dp),
        ) {
            Text(retryLabel, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ChillioPlaceholderBox(
    label: String,
    @DrawableRes iconRes: Int = R.drawable.ic_channel_placeholder,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LocalChillioExtendedColors.current.cardElevated),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.5f),
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

@Composable
private fun ChillioDrawerPanel(
    drawerOpen: Boolean,
    width: Dp,
    backgroundColor: Color,
    borderColor: Color,
    drawerContent: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(backgroundColor)
            .border(BorderStroke(1.dp, borderColor)),
    ) {
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(100)),
        ) {
            Box(modifier = Modifier.fillMaxSize(), content = drawerContent)
        }
    }
}


/**
 * Safe glassmorphic surface: applies real RenderEffect blur only on a decorative background
 * layer on API 31+ (never blurring live video or foreground text). Falls back to translucent
 * glass tint on API 24–30.
 */
@Composable
fun ChillioGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    blurRadius: Dp = 18.dp,
    tintAlpha: Float = 0.72f,
    content: @Composable BoxScope.() -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val backdropColor = extended.glassSurface.copy(alpha = tintAlpha.coerceIn(0.25f, 0.92f))
    Box(
        modifier = modifier
            .clip(shape)
            .border(BorderStroke(1.dp, extended.glassBorder), shape),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) {
                        Modifier.blur(blurRadius)
                    } else {
                        Modifier
                    },
                )
                .background(backdropColor),
        )
        Box(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
fun ChillioPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
) {
    val extended = LocalChillioExtendedColors.current
    val isDpad = LocalDeviceProfile.current.effectiveInputMode == EffectiveInputMode.DPAD
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && isDpad && enabled) 1.05f else 1f,
        animationSpec = tween(120),
        label = "primary_btn_scale",
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = if (focused && enabled) BorderStroke(2.dp, extended.focusRing) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) Color.White else MaterialTheme.colorScheme.primary,
            contentColor = if (focused) Color.Black else MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = Color.White.copy(alpha = 0.16f),
            disabledContentColor = Color.White.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .scale(scale)
            .sizeIn(minHeight = 48.dp)
            .onFocusChanged { focused = it.isFocused },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ChillioOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
) {
    val extended = LocalChillioExtendedColors.current
    val isDpad = LocalDeviceProfile.current.effectiveInputMode == EffectiveInputMode.DPAD
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && isDpad && enabled) 1.05f else 1f,
        animationSpec = tween(120),
        label = "outlined_btn_scale",
    )
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(
            width = if (focused && enabled) 2.dp else 1.dp,
            color = if (focused && enabled) extended.focusRing else Color.White.copy(alpha = 0.35f),
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (focused) Color.White.copy(alpha = 0.18f) else Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.4f),
        ),
        modifier = modifier
            .scale(scale)
            .sizeIn(minHeight = 48.dp)
            .onFocusChanged { focused = it.isFocused },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(text = text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Shared external player chooser dialog reused by VOD detail screens and the player screen.
 * [targets] holds (packageName, displayName) pairs from ExternalPlayerLauncher.supportedTargets.
 */
@Composable
fun ChillioExternalPlaybackDialog(
    targets: List<Pair<String, String>>,
    onSelectTarget: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_play_external)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChillioOutlinedButton(
                    text = stringResource(R.string.settings_external_system_default),
                    onClick = { onSelectTarget(null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                targets.forEach { (pkg, name) ->
                    ChillioOutlinedButton(
                        text = name,
                        onClick = { onSelectTarget(pkg) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}


data class MediaProviderBrand(val id: String, val label: String, val iconRes: Int)

val ChillioDefaultProviders: List<MediaProviderBrand> = listOf(
    MediaProviderBrand("netflix", "Netflix", R.drawable.media_provider_netflix),
    MediaProviderBrand("prime", "Prime Video", R.drawable.media_provider_prime),
    MediaProviderBrand("disney", "Disney+", R.drawable.media_provider_disney),
    MediaProviderBrand("hbo", "Max", R.drawable.media_provider_hbo),
    MediaProviderBrand("apple", "Apple TV+", R.drawable.media_provider_apple),
    MediaProviderBrand("paramount", "Paramount+", R.drawable.media_provider_paramount),
    MediaProviderBrand("peacock", "Peacock", R.drawable.media_provider_peacock),
    MediaProviderBrand("hulu", "Hulu", R.drawable.media_provider_hulu),
    MediaProviderBrand("showtime", "Showtime", R.drawable.media_provider_showtime),
    MediaProviderBrand("shahid", "Shahid", R.drawable.media_provider_shahid),
    MediaProviderBrand("watchit", "WatchIt", R.drawable.media_provider_watchit),
)

@Composable
fun ChillioMediaProviderStrip(
    selectedId: String? = null,
    onSelect: (MediaProviderBrand) -> Unit,
    modifier: Modifier = Modifier,
    providers: List<MediaProviderBrand> = ChillioDefaultProviders,
    countsById: Map<String, Int> = emptyMap(),
) {
    val uniqueProviders = remember(providers) { providers.distinctBy { it.id } }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(uniqueProviders, key = { it.id }) { provider ->
            val isSelected = selectedId == provider.id
            val count = countsById[provider.id]
            Surface(
                onClick = { onSelect(provider) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else LocalChillioExtendedColors.current.glassSurface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else LocalChillioExtendedColors.current.glassBorder,
                ),
                modifier = Modifier.sizeIn(minWidth = 112.dp, minHeight = 46.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(provider.iconRes),
                        contentDescription = provider.label,
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Fit,
                    )
                    Text(
                        text = provider.label,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (count != null && count > 0) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = count.toString(),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
