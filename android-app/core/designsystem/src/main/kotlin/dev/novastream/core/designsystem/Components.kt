package dev.novastream.core.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.EffectiveInputMode

@Composable
fun Modifier.adaptiveLandscapePadding(): Modifier =
    if (LocalDeviceProfile.current.applyOverscanPadding) padding(horizontal = 24.dp, vertical = 16.dp)
    else padding(horizontal = 12.dp, vertical = 8.dp)

@Composable
fun FocusableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = LocalNovaExtendedColors.current.cardElevated,
    contentPadding: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val profile = LocalDeviceProfile.current
    val extended = LocalNovaExtendedColors.current
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused && profile.effectiveInputMode == EffectiveInputMode.DPAD) 1.06f else 1.0f,
        animationSpec = tween(durationMillis = 140),
        label = "focus_scale",
    )
    val borderColor = if (isFocused) extended.focusRing else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val borderWidth = if (isFocused) 2.5.dp else 1.dp

    Surface(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .scale(scale)
            .onFocusChanged { isFocused = it.isFocused }
            .clip(shape)
            .border(BorderStroke(borderWidth, borderColor), shape)
            .focusable()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        shape = shape,
        color = containerColor,
        tonalElevation = if (isFocused) 6.dp else 1.dp,
    ) {
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun NovaStreamBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val extended = LocalNovaExtendedColors.current
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(extended.gradientStart, extended.gradientEnd, MaterialTheme.colorScheme.background)),
        ),
        content = content,
    )
}

@Composable
fun NovaStreamLogo(modifier: Modifier = Modifier, compact: Boolean = false) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(if (compact) 32.dp else 40.dp).clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (compact) 20.dp else 26.dp))
        }
        if (!compact) {
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun PulsingWaveLoader(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "wave_loader")
    val barHeights = listOf(0, 180, 360, 540).map { delay ->
        transition.animateFloat(
            initialValue = 12f, targetValue = 38f,
            animationSpec = infiniteRepeatable(tween(650, delayMillis = delay, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bar_$delay",
        )
    }
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        barHeights.forEachIndexed { idx, h ->
            Box(
                modifier = Modifier.width(7.dp).height(h.value.dp).clip(CircleShape)
                    .background(if (idx % 2 == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
            )
        }
    }
}

@Composable
fun StreamingProviderChip(label: String, accentColor: Color = MaterialTheme.colorScheme.primary, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val bg = if (selected) accentColor else accentColor.copy(alpha = 0.16f)
    val fg = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = if (onClick != null) Modifier.sizeIn(minHeight = 40.dp).clickable(onClick = onClick) else Modifier,
        color = bg, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
fun RatingPill(sourceLabel: String, scoreText: String, modifier: Modifier = Modifier) {
    val gold = LocalNovaExtendedColors.current.ratingGold
    Surface(modifier = modifier, color = gold.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, gold.copy(alpha = 0.5f))) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(sourceLabel, style = MaterialTheme.typography.labelMedium, color = gold, fontWeight = FontWeight.Bold)
            Text(scoreText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun LoadingStateView(message: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        PulsingWaveLoader()
        Spacer(Modifier.height(14.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyStateView(title: String, subtitle: String, actionLabel: String? = null, onAction: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Outlined.Inbox, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(actionLabel) }
        }
    }
}

@Composable
fun ErrorStateView(message: String, retryLabel: String, onRetry: () -> Unit, isOffline: Boolean = false, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onRetry, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(retryLabel) }
    }
}
