package dev.novastream.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.Formatters
import dev.novastream.core.common.InputModePreference
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.LocalNovaExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.StreamingProviderChip
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AppTheme
import dev.novastream.core.model.AspectRatioMode
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

private enum class SettingsSection {
    ACCOUNTS, EPG, APPEARANCE, PLAYER, PARENTAL, FOLDERS, BACKUP, ABOUT,
}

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val epgSources by epgRepository.sources.collectAsState(initial = emptyList())
    val folders by profileRepository.customFolders.collectAsState(initial = emptyList())
    val activeProfileId = prefs.activeProfileId ?: "default_profile"

    var selectedSection by remember { mutableStateOf(SettingsSection.ACCOUNTS) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var tmdbKey by remember { mutableStateOf("") }
    var traktKey by remember { mutableStateOf("") }
    var openSubsKey by remember { mutableStateOf("") }

    val savedLabel = stringResource(DsR.string.status_saved)
    val syncedLabel = stringResource(DsR.string.status_synced)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = metadataRepository.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }.onSuccess { statusText = savedLabel }.onFailure { statusText = it.message }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    metadataRepository.importBackupJson(raw).getOrThrow()
                }.onSuccess {
                    onApplyLanguage(it.preferences.language)
                    statusText = savedLabel
                }.onFailure { statusText = it.message }
            }
        }
    }

    Row(modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        // Left category list (landscape unified D-Pad & Touch)
        Column(modifier = Modifier.width(230.dp).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(DsR.string.settings_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            SettingsNavItem(stringResource(DsR.string.settings_accounts), selectedSection == SettingsSection.ACCOUNTS) { selectedSection = SettingsSection.ACCOUNTS }
            SettingsNavItem(stringResource(DsR.string.settings_epg), selectedSection == SettingsSection.EPG) { selectedSection = SettingsSection.EPG }
            SettingsNavItem(stringResource(DsR.string.settings_appearance), selectedSection == SettingsSection.APPEARANCE) { selectedSection = SettingsSection.APPEARANCE }
            SettingsNavItem(stringResource(DsR.string.settings_player), selectedSection == SettingsSection.PLAYER) { selectedSection = SettingsSection.PLAYER }
            SettingsNavItem(stringResource(DsR.string.settings_parental), selectedSection == SettingsSection.PARENTAL) { selectedSection = SettingsSection.PARENTAL }
            SettingsNavItem(stringResource(DsR.string.settings_folders), selectedSection == SettingsSection.FOLDERS) { selectedSection = SettingsSection.FOLDERS }
            SettingsNavItem(stringResource(DsR.string.settings_backup), selectedSection == SettingsSection.BACKUP) { selectedSection = SettingsSection.BACKUP }
            SettingsNavItem(stringResource(DsR.string.settings_about), selectedSection == SettingsSection.ABOUT) { selectedSection = SettingsSection.ABOUT }
        }

        // Right detail panel
        Column(modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (statusText != null) {
                Text(statusText.orEmpty(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
            }
            when (selectedSection) {
                SettingsSection.ACCOUNTS -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(DsR.string.settings_accounts), style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = onAddAccount, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(stringResource(DsR.string.action_add_account)) }
                    }
                    accounts.forEach { account ->
                        FocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${account.nickname} (${account.type.name})", style = MaterialTheme.typography.titleMedium)
                                    Text(Formatters.sanitizeDisplayUrl(account.serverUrl), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = {
                                        scope.launch {
                                            when (val res = accountRepository.syncAccount(account)) {
                                                is AppResult.Success -> statusText = syncedLabel
                                                is AppResult.Error -> statusText = res.message
                                                AppResult.Loading -> Unit
                                            }
                                        }
                                    }) { Icon(Icons.Rounded.Refresh, contentDescription = stringResource(DsR.string.action_sync)) }
                                    IconButton(onClick = { scope.launch { accountRepository.deleteAccount(account.id) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(DsR.string.action_delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.EPG -> {
                    Text(stringResource(DsR.string.settings_epg), style = MaterialTheme.typography.headlineSmall)
                    accounts.filter { !it.epgUrl.isNullOrBlank() }.forEach { account ->
                        FocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(account.nickname, style = MaterialTheme.typography.titleMedium)
                                    Text(Formatters.sanitizeDisplayUrl(account.epgUrl.orEmpty()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(onClick = {
                                    scope.launch {
                                        when (val res = epgRepository.refreshFromXmltv(account.id, account.epgUrl.orEmpty())) {
                                            is AppResult.Success -> statusText = "$syncedLabel (${res.data})"
                                            is AppResult.Error -> statusText = res.message
                                            AppResult.Loading -> Unit
                                        }
                                    }
                                }, modifier = Modifier.sizeIn(minHeight = 44.dp)) { Text(stringResource(DsR.string.epg_load_action)) }
                            }
                        }
                    }
                    if (epgSources.isNotEmpty()) {
                        HorizontalDivider()
                        epgSources.forEach { src ->
                            Text("${Formatters.sanitizeDisplayUrl(src.sourceUrl)} · ${Formatters.formatTimeEpochMs(src.loadedAtEpochMs)}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                SettingsSection.APPEARANCE -> {
                    Text(stringResource(DsR.string.settings_appearance), style = MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamingProviderChip(stringResource(DsR.string.theme_midnight), selected = prefs.theme == AppTheme.MIDNIGHT) {
                            scope.launch { profileRepository.updatePreferences { it.copy(theme = AppTheme.MIDNIGHT) } }
                        }
                        StreamingProviderChip(stringResource(DsR.string.theme_forest), selected = prefs.theme == AppTheme.FOREST) {
                            scope.launch { profileRepository.updatePreferences { it.copy(theme = AppTheme.FOREST) } }
                        }
                        StreamingProviderChip(stringResource(DsR.string.theme_lavender), selected = prefs.theme == AppTheme.LAVENDER_DREAM) {
                            scope.launch { profileRepository.updatePreferences { it.copy(theme = AppTheme.LAVENDER_DREAM) } }
                        }
                    }
                    Text(stringResource(DsR.string.settings_language), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamingProviderChip(stringResource(DsR.string.lang_english), selected = prefs.language == AppLanguage.ENGLISH) {
                            scope.launch { profileRepository.updatePreferences { it.copy(language = AppLanguage.ENGLISH) } }
                            onApplyLanguage(AppLanguage.ENGLISH)
                        }
                        StreamingProviderChip(stringResource(DsR.string.lang_arabic), selected = prefs.language == AppLanguage.ARABIC) {
                            scope.launch { profileRepository.updatePreferences { it.copy(language = AppLanguage.ARABIC) } }
                            onApplyLanguage(AppLanguage.ARABIC)
                        }
                    }
                    Text(stringResource(DsR.string.settings_input_mode), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StreamingProviderChip(stringResource(DsR.string.input_auto), selected = prefs.inputModePreference == InputModePreference.AUTO) {
                            scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.AUTO) } }
                        }
                        StreamingProviderChip(stringResource(DsR.string.input_dpad), selected = prefs.inputModePreference == InputModePreference.DPAD) {
                            scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.DPAD) } }
                        }
                        StreamingProviderChip(stringResource(DsR.string.input_touch), selected = prefs.inputModePreference == InputModePreference.TOUCH) {
                            scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.TOUCH) } }
                        }
                    }
                }

                SettingsSection.PLAYER -> {
                    Text(stringResource(DsR.string.settings_player), style = MaterialTheme.typography.headlineSmall)
                    SettingsToggleRow(stringResource(DsR.string.settings_autoplay_next), prefs.player.autoPlayNextEpisode) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(autoPlayNextEpisode = v)) } }
                    }
                    SettingsToggleRow(stringResource(DsR.string.settings_resume_position), prefs.player.resumeLastPosition) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(resumeLastPosition = v)) } }
                    }
                    SettingsToggleRow(stringResource(DsR.string.settings_hw_decoding), prefs.player.hardwareDecoding) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(hardwareDecoding = v)) } }
                    }
                    SettingsToggleRow(stringResource(DsR.string.settings_afr), prefs.player.autoFrameRateOnTv) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(autoFrameRateOnTv = v)) } }
                    }
                    SettingsToggleRow(stringResource(DsR.string.settings_stats_overlay), prefs.player.showPlaybackStats) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(showPlaybackStats = v)) } }
                    }
                    SettingsToggleRow(stringResource(DsR.string.settings_fallback_player), prefs.player.fallbackToNextPlayer) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(fallbackToNextPlayer = v)) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioMode.entries.forEach { mode ->
                            StreamingProviderChip(mode.name.replace("RATIO_", "").replace("_", ":"), selected = prefs.player.aspectRatioMode == mode) {
                                scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(aspectRatioMode = mode)) } }
                            }
                        }
                    }
                }

                SettingsSection.PARENTAL -> {
                    Text(stringResource(DsR.string.settings_parental), style = MaterialTheme.typography.headlineSmall)
                    SettingsToggleRow(stringResource(DsR.string.settings_hide_adult), prefs.hideAdultContent) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(hideAdultContent = v) } }
                    }
                    OutlinedButton(onClick = onOpenProfiles, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                        Text(stringResource(DsR.string.action_switch_profile))
                    }
                }

                SettingsSection.FOLDERS -> {
                    Text(stringResource(DsR.string.settings_folders), style = MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(newFolderName, { newFolderName = it }, label = { Text(stringResource(DsR.string.folder_new_name)) }, singleLine = true, modifier = Modifier.weight(1f))
                        Button(
                            enabled = newFolderName.isNotBlank(),
                            onClick = {
                                scope.launch {
                                    profileRepository.createFolder(activeProfileId, newFolderName)
                                    newFolderName = ""
                                    statusText = savedLabel
                                }
                            },
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        ) { Text(stringResource(DsR.string.action_create)) }
                    }
                    val myFolders = folders.filter { it.profileId == activeProfileId }
                    if (myFolders.isEmpty()) Text(stringResource(DsR.string.folder_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    myFolders.forEach { folder ->
                        FocusableCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${folder.name} (${folder.itemKeys.size})", style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { scope.launch { profileRepository.deleteFolder(folder.id) } }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(DsR.string.action_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                SettingsSection.BACKUP -> {
                    Text(stringResource(DsR.string.settings_backup), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(DsR.string.settings_backup_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { exportLauncher.launch("novastream_backup.json") }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                            Text(stringResource(DsR.string.action_export_backup))
                        }
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                            Text(stringResource(DsR.string.action_import_backup))
                        }
                    }
                    HorizontalDivider()
                    Text(stringResource(DsR.string.settings_metadata_keys), style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(tmdbKey, { tmdbKey = it }, label = { Text("TMDB") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(traktKey, { traktKey = it }, label = { Text("Trakt") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(openSubsKey, { openSubsKey = it }, label = { Text("OpenSubtitles") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        scope.launch {
                            metadataRepository.saveOptionalApiKey("tmdb", tmdbKey)
                            metadataRepository.saveOptionalApiKey("trakt", traktKey)
                            metadataRepository.saveOptionalApiKey("opensubtitles", openSubsKey)
                            tmdbKey = ""; traktKey = ""; openSubsKey = ""
                            statusText = savedLabel
                        }
                    }, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(stringResource(DsR.string.action_save)) }
                }

                SettingsSection.ABOUT -> {
                    Text(stringResource(DsR.string.settings_about), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(DsR.string.settings_about_body), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingsNavItem(label: String, selected: Boolean, onClick: () -> Unit) {
    FocusableCard(
        onClick = onClick,
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else LocalNovaExtendedColors.current.cardElevated,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
