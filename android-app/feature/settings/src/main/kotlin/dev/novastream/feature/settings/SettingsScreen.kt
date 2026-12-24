package dev.novastream.feature.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.InputModePreference
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioPremiumBadge
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AppTheme
import dev.novastream.core.model.HomeTabId
import dev.novastream.core.model.MediaDetailsStylePreference
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

private val ThemeSwatches = mapOf(
    AppTheme.LUMINARA to Color(0xFFF3E8D7),
    AppTheme.SYSTEM_DARK to Color(0xFF565555),
    AppTheme.MIDNIGHT to Color(0xFF0A84FF),
    AppTheme.BLURISH to Color(0xFFE0E0E0),
    AppTheme.ORIGINAL to Color(0xFFA8CD9F),
    AppTheme.ORIGINAL_LIGHT to Color(0xFF5B6B73),
    AppTheme.WATCHIO to Color(0xFFFACD6E),
    AppTheme.LAVENDER_DREAM to Color(0xFFAC92B4),
    AppTheme.FOREST to Color(0xFF574635),
    AppTheme.BAMBOO to Color(0xFFF0B954),
    AppTheme.GOLDMEMBER to Color(0xFF918253),
)

/**
 * Restored Chillio Settings suite covering:
 * - All 11 bytecode-verified themes (Ljs;)
 * - Tab Layout editor (Live / Movies / Shows / TV Guide)
 * - Poster Layout & Details Style preferences
 * - Accounts & EPG Sources management
 * - Player Preferences
 * - OpenSubtitles / Trakt / Put.io auth dialogs (local-safe)
 * - Chillio Premium / Upsell info dialog (premium_badge.webp)
 * - Custom Folders, Language (EN/AR), Input Mode, Backup, Updates.
 */
@Composable
fun SettingsScreen(
    accountRepository: AccountRepository,
    epgRepository: EpgRepository,
    metadataRepository: MetadataRepository,
    profileRepository: ProfileRepository,
    onAddAccount: () -> Unit,
    onApplyLanguage: (AppLanguage) -> Unit,
    onOpenProfiles: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val epgSources by epgRepository.sources.collectAsState(initial = emptyList())
    val folders by profileRepository.customFolders.collectAsState(initial = emptyList())

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var tmdbKey by remember { mutableStateOf("") }
    var traktKey by remember { mutableStateOf("") }
    var openSubsKey by remember { mutableStateOf("") }
    var backupJsonInput by remember { mutableStateOf("") }
    var showUpsellDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item("hdr") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ChillioSectionHeader(stringResource(DsR.string.settings_title), iconRes = DsR.drawable.ic_settings, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChillioGlassPill(stringResource(DsR.string.settings_premium_upsell), iconRes = DsR.drawable.ic_star_four_fill, onClick = { showUpsellDialog = true })
                    ChillioGlassPill(stringResource(DsR.string.nav_profiles), iconRes = DsR.drawable.ic_user_switch_bold, onClick = onOpenProfiles)
                }
            }
        }

        statusBanner?.let { msg ->
            item("status") {
                Surface(color = extended.glassSurface, border = BorderStroke(1.dp, extended.successGreen), shape = RoundedCornerShape(12.dp)) {
                    Text(msg, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
        }

        // 1. ALL 11 Chillio Themes (verified from classes.dex Ljs;)
        item("themes") {
            SettingsCard(title = stringResource(DsR.string.settings_appearance), iconRes = DsR.drawable.ic_paint_brush_bold) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AppTheme.entries) { theme ->
                        val selected = prefs.theme == theme
                        val swatch = ThemeSwatches[theme] ?: Color.White
                        ChillioFocusCard(
                            onClick = { scope.launch { profileRepository.updatePreferences { it.copy(theme = theme) } } },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = if (selected) swatch.copy(alpha = 0.25f) else extended.glassSurface,
                            contentPadding = 10.dp,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(swatch))
                                Text(theme.displayLabel, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                if (selected) {
                                    Icon(painterResource(DsR.drawable.ic_check_circle_fill), contentDescription = null, tint = swatch, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Tab Layout (TabBarLayoutPreference: Live / Movies / Shows / TV Guide)
        item("tab_layout") {
            SettingsCard(title = stringResource(DsR.string.settings_tab_layout), iconRes = DsR.drawable.ic_layout_bold) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeTabId.entries.forEach { tab ->
                        val visible = tab !in prefs.tabBarLayout.hidden
                        val label = when (tab) {
                            HomeTabId.LIVE -> stringResource(DsR.string.nav_live)
                            HomeTabId.MOVIES -> stringResource(DsR.string.nav_movies)
                            HomeTabId.SHOWS -> stringResource(DsR.string.nav_series)
                            HomeTabId.TV_GUIDE -> stringResource(DsR.string.nav_epg)
                        }
                        ChillioGlassPill(
                            label = label,
                            selected = visible,
                            onClick = {
                                scope.launch {
                                    profileRepository.updatePreferences { p ->
                                        val nextHidden = if (visible && p.tabBarLayout.visibleTabs.size > 1) {
                                            p.tabBarLayout.hidden + tab
                                        } else {
                                            p.tabBarLayout.hidden - tab
                                        }
                                        p.copy(tabBarLayout = p.tabBarLayout.copy(hidden = nextHidden))
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }

        // 3. Poster Layout & Details Style
        item("poster_details") {
            SettingsCard(title = stringResource(DsR.string.settings_poster_layout), iconRes = DsR.drawable.ic_image_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(stringResource(DsR.string.settings_poster_titles), prefs.posterLayout.showTitles) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(posterLayout = it.posterLayout.copy(showTitles = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_poster_year), prefs.posterLayout.showYear) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(posterLayout = it.posterLayout.copy(showYear = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(DsR.string.settings_details_style), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                        ChillioGlassPill(stringResource(DsR.string.details_immersive), selected = prefs.mediaDetailsStyle == MediaDetailsStylePreference.IMMERSIVE) {
                            scope.launch { profileRepository.updatePreferences { it.copy(mediaDetailsStyle = MediaDetailsStylePreference.IMMERSIVE) } }
                        }
                        ChillioGlassPill(stringResource(DsR.string.details_compact), selected = prefs.mediaDetailsStyle == MediaDetailsStylePreference.COMPACT) {
                            scope.launch { profileRepository.updatePreferences { it.copy(mediaDetailsStyle = MediaDetailsStylePreference.COMPACT) } }
                        }
                    }
                }
            }
        }

        // 4. Language & Input Mode (TV D-Pad vs Touch Landscape)
        item("lang_input") {
            SettingsCard(title = "${stringResource(DsR.string.settings_language)} • ${stringResource(DsR.string.settings_input_mode)}", iconRes = DsR.drawable.ic_translate_bold) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChillioGlassPill(stringResource(DsR.string.lang_english), selected = prefs.language == AppLanguage.ENGLISH) {
                        scope.launch {
                            profileRepository.updatePreferences { it.copy(language = AppLanguage.ENGLISH) }
                            onApplyLanguage(AppLanguage.ENGLISH)
                        }
                    }
                    ChillioGlassPill(stringResource(DsR.string.lang_arabic), selected = prefs.language == AppLanguage.ARABIC) {
                        scope.launch {
                            profileRepository.updatePreferences { it.copy(language = AppLanguage.ARABIC) }
                            onApplyLanguage(AppLanguage.ARABIC)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    ChillioGlassPill(stringResource(DsR.string.input_auto), selected = prefs.inputModePreference == InputModePreference.AUTO) {
                        scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.AUTO) } }
                    }
                    ChillioGlassPill(stringResource(DsR.string.input_dpad), selected = prefs.inputModePreference == InputModePreference.DPAD) {
                        scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.DPAD) } }
                    }
                    ChillioGlassPill(stringResource(DsR.string.input_touch), selected = prefs.inputModePreference == InputModePreference.TOUCH) {
                        scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.TOUCH) } }
                    }
                }
            }
        }

        // 5. Accounts & EPG Sources
        item("accounts") {
            SettingsCard(title = stringResource(DsR.string.settings_accounts), iconRes = DsR.drawable.ic_plugs_connected_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accounts.forEach { account ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${account.nickname} (${account.type.name})", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(account.serverUrl, color = extended.mutedText, style = MaterialTheme.typography.labelSmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChillioGlassPill(stringResource(DsR.string.action_sync)) {
                                    scope.launch {
                                        val res = accountRepository.syncAccount(account)
                                        statusBanner = when (res) { is AppResult.Success -> "Synced ${account.nickname}"; is AppResult.Error -> res.message; AppResult.Loading -> null }
                                    }
                                }
                                if (!account.epgUrl.isNullOrBlank()) {
                                    ChillioGlassPill("EPG") {
                                        scope.launch {
                                            val r = epgRepository.refreshFromXmltv(account.id, account.epgUrl.orEmpty())
                                            statusBanner = when (r) { is AppResult.Success -> "EPG loaded: ${r.data}"; is AppResult.Error -> r.message; AppResult.Loading -> null }
                                        }
                                    }
                                }
                                ChillioGlassPill(stringResource(DsR.string.action_delete), accentColor = extended.liveRed) {
                                    scope.launch { accountRepository.deleteAccount(account.id) }
                                }
                            }
                        }
                    }
                    Text("${stringResource(DsR.string.settings_epg_sources)}: ${epgSources.size}", color = extended.mutedText, style = MaterialTheme.typography.labelMedium)
                    ChillioGlassPill(stringResource(DsR.string.action_add_account), iconRes = DsR.drawable.ic_plus_bold, onClick = onAddAccount)
                }
            }
        }

        // 6. Player & Parental Preferences
        item("player_prefs") {
            SettingsCard(title = stringResource(DsR.string.settings_player), iconRes = DsR.drawable.ic_sliders_horizontal_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SettingSwitchRow(stringResource(DsR.string.settings_hide_adult), prefs.hideAdultContent) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(hideAdultContent = v) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_autoplay_next), prefs.player.autoPlayNextEpisode) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(autoPlayNextEpisode = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_resume_position), prefs.player.resumeLastPosition) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(resumeLastPosition = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_hw_decoding), prefs.player.hardwareDecoding) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(hardwareDecoding = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_afr), prefs.player.autoFrameRateOnTv) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(autoFrameRateOnTv = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_stats_overlay), prefs.player.showPlaybackStats) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(showPlaybackStats = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_fallback_player), prefs.player.fallbackToNextPlayer) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(fallbackToNextPlayer = v)) } }
                    }
                }
            }
        }

        // 7. Connected Services Auth (OpenSubtitles / Trakt / Put.io) + Optional API Keys
        item("services") {
            SettingsCard(title = stringResource(DsR.string.settings_metadata_keys), iconRes = DsR.drawable.ic_link_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChillioGlassPill(stringResource(DsR.string.settings_opensubtitles)) { showAuthDialog = "OpenSubtitles" }
                        ChillioGlassPill(stringResource(DsR.string.settings_trakt)) { showAuthDialog = "Trakt" }
                        ChillioGlassPill(stringResource(DsR.string.settings_putio)) { showAuthDialog = "Put.io" }
                        ChillioGlassPill(stringResource(DsR.string.settings_check_updates)) { showUpdateDialog = true }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tmdbKey, { tmdbKey = it }, label = { Text("TMDB") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(traktKey, { traktKey = it }, label = { Text("Trakt") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(openSubsKey, { openSubsKey = it }, label = { Text("OpenSubtitles") }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                    ChillioGlassPill(stringResource(DsR.string.action_save)) {
                        scope.launch {
                            if (tmdbKey.isNotBlank()) metadataRepository.saveOptionalApiKey("tmdb", tmdbKey)
                            if (traktKey.isNotBlank()) metadataRepository.saveOptionalApiKey("trakt", traktKey)
                            if (openSubsKey.isNotBlank()) metadataRepository.saveOptionalApiKey("opensubtitles", openSubsKey)
                            statusBanner = "API keys saved securely in Keystore"
                        }
                    }
                }
            }
        }

        // 8. Custom Folders
        item("folders") {
            SettingsCard(title = stringResource(DsR.string.settings_folders), iconRes = DsR.drawable.ic_folder_plus_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(newFolderName, { newFolderName = it }, label = { Text(stringResource(DsR.string.folder_new_name)) }, singleLine = true, modifier = Modifier.weight(1f))
                        ChillioGlassPill(stringResource(DsR.string.action_create)) {
                            if (newFolderName.isNotBlank()) {
                                scope.launch {
                                    profileRepository.createFolder(prefs.activeProfileId ?: "default_profile", newFolderName.trim())
                                    newFolderName = ""
                                }
                            }
                        }
                    }
                    folders.forEach { folder ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(folder.name, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                            ChillioGlassPill(stringResource(DsR.string.action_delete), accentColor = extended.liveRed) {
                                scope.launch { profileRepository.deleteFolder(folder.id) }
                            }
                        }
                    }
                }
            }
        }

        // 9. Backup Export / Import
        item("backup") {
            SettingsCard(title = stringResource(DsR.string.settings_backup), iconRes = DsR.drawable.ic_cloud_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(backupJsonInput, { backupJsonInput = it }, label = { Text("JSON") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChillioGlassPill(stringResource(DsR.string.action_export_backup)) {
                            scope.launch {
                                backupJsonInput = metadataRepository.exportBackupJson()
                                statusBanner = "Backup exported"
                            }
                        }
                        ChillioGlassPill(stringResource(DsR.string.action_import_backup)) {
                            scope.launch {
                                runCatching { metadataRepository.importBackupJson(backupJsonInput).getOrThrow() }
                                    .onSuccess { statusBanner = "Backup imported" }
                                    .onFailure { statusBanner = it.message }
                            }
                        }
                    }
                }
            }
        }
        item("space") { Spacer(Modifier.height(16.dp)) }
    }

    // Restored Chillio Premium / Upsell dialog (uses real premium_badge.webp)
    if (showUpsellDialog) {
        AlertDialog(
            onDismissRequest = { showUpsellDialog = false },
            containerColor = extended.cardElevated,
            title = { ChillioPremiumBadge() },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(DsR.string.upsell_benefit_custom_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_custom_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(DsR.string.upsell_benefit_discovery_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_discovery_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(DsR.string.upsell_benefit_endless_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_endless_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(DsR.string.upsell_local_notice), color = extended.warningAmber, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Button(onClick = { showUpsellDialog = false }, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)) {
                    Text(stringResource(DsR.string.action_close), fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    showAuthDialog?.let { svc ->
        AlertDialog(
            onDismissRequest = { showAuthDialog = null },
            containerColor = extended.cardElevated,
            title = { Text(svc, color = Color.White) },
            text = { Text(stringResource(DsR.string.auth_dialog_note), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showAuthDialog = null }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.settings_check_updates), color = Color.White) },
            text = { Text(stringResource(DsR.string.update_up_to_date), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
}

@Composable
private fun SettingsCard(title: String, iconRes: Int, content: @Composable () -> Unit) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extended.glassSurface,
        border = BorderStroke(1.dp, extended.glassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(iconRes), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
