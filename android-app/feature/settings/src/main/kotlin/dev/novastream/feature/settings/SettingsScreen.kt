package dev.novastream.feature.settings

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.common.AppResult
import dev.novastream.core.common.InputModePreference
import dev.novastream.core.designsystem.ChillioPremiumBadge
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSoftButton
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
import dev.novastream.core.model.Account
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AppTheme
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.HomeTabId
import dev.novastream.core.model.MediaDetailsStylePreference
import dev.novastream.core.player.api.ExternalPlayerLauncher
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.metadata.MetadataRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.DateFormat
import java.util.Date

private const val CURRENT_VERSION_TAG = "1.4.0"
private const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/kyanik010/Chtv1wk/releases/latest"

private val ThemeSwatches = mapOf(
    AppTheme.LUMINARA to Color(0xFFF3E8D7),
    AppTheme.SYSTEM_DARK to Color(0xFF565555),
    AppTheme.MIDNIGHT to Color(0xFF00D6CA),
    AppTheme.BLURISH to Color(0xFF00D6CA),
    AppTheme.ORIGINAL to Color(0xFFA8CD9F),
    AppTheme.ORIGINAL_LIGHT to Color(0xFF5B6B73),
    AppTheme.WATCHIO to Color(0xFFFACD6E),
    AppTheme.LAVENDER_DREAM to Color(0xFFAC92B4),
    AppTheme.FOREST to Color(0xFF574635),
    AppTheme.BAMBOO to Color(0xFFF0B954),
    AppTheme.GOLDMEMBER to Color(0xFF918253),
)

private enum class SettingsSection {
    APPEARANCE,
    GENERAL,
    ACCOUNTS,
    EPG,
    CONTENT,
    PLAYBACK,
    SERVICES,
    FOLDERS,
    BACKUP,
    ABOUT,
}

/**
 * Chilphone two-level mobile Settings screen (VodMax-inspired grouped list -> section detail):
 * - Level 1: Clean grouped overview rows with icon, title, subtitle, and chevron
 * - Level 2: Focused detail screen with back button & BackHandler
 * - Preserves ALL 10 sections and every single setting from Chillio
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
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()

    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val epgSources by epgRepository.sources.collectAsState(initial = emptyList())
    val folders by profileRepository.customFolders.collectAsState(initial = emptyList())
    val liveCategories by accountRepository.observeCategories(CategoryMediaType.LIVE).collectAsState(initial = emptyList())
    val movieCategories by accountRepository.observeCategories(CategoryMediaType.MOVIE).collectAsState(initial = emptyList())
    val seriesCategories by accountRepository.observeCategories(CategoryMediaType.SERIES).collectAsState(initial = emptyList())

    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var newEpgUrl by remember { mutableStateOf("") }
    var tmdbKey by remember { mutableStateOf("") }
    var traktKey by remember { mutableStateOf("") }
    var openSubsKey by remember { mutableStateOf("") }
    var backupJsonInput by remember { mutableStateOf("") }
    var showUpsellDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatusText by remember { mutableStateOf<String?>(null) }
    var checkingUpdates by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var editNick by remember { mutableStateOf("") }
    var editUrl by remember { mutableStateOf("") }
    var editEpg by remember { mutableStateOf("") }
    var editUa by remember { mutableStateOf("") }

    val apiKeysSavedMsg = stringResource(DsR.string.settings_api_keys_saved)
    val backupExportedMsg = stringResource(DsR.string.settings_backup_exported)
    val backupImportedMsg = stringResource(DsR.string.settings_backup_imported)
    val checkingUpdatesMsg = stringResource(DsR.string.settings_checking_updates)
    val updateCheckFailedMsg = stringResource(DsR.string.settings_update_check_failed)
    val upToDateMsg = stringResource(DsR.string.update_up_to_date)

    BackHandler(enabled = activeSection != null) { activeSection = null }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = metadataRepository.exportBackupJson()
                backupJsonInput = json
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    }
                }.onSuccess { statusBanner = backupExportedMsg }
                    .onFailure { statusBanner = it.message }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val content = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (!content.isNullOrBlank()) {
                    backupJsonInput = content
                    runCatching { metadataRepository.importBackupJson(content).getOrThrow() }
                        .onSuccess { statusBanner = backupImportedMsg }
                        .onFailure { statusBanner = it.message }
                }
            }
        }
    }

    LaunchedEffect(showUpdateDialog) {
        if (showUpdateDialog) {
            checkingUpdates = true
            updateStatusText = checkingUpdatesMsg
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 6_000
                        readTimeout = 6_000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty("User-Agent", "Chilphone/1.4.0 (Android)")
                    }
                    try {
                        val code = conn.responseCode
                        if (code in 200..299) {
                            val body = conn.inputStream.bufferedReader().use { it.readText() }
                            JSONObject(body).optString("tag_name").trim()
                        } else {
                            throw IllegalStateException("HTTP $code")
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            checkingUpdates = false
            updateStatusText = result.fold(
                onSuccess = { tag ->
                    val normalized = tag.removePrefix("v").removePrefix("V")
                    if (tag.isBlank() || normalized == CURRENT_VERSION_TAG) {
                        upToDateMsg
                    } else {
                        context.getString(DsR.string.settings_update_available, tag)
                    }
                },
                onFailure = { err ->
                    "$updateCheckFailedMsg (${err.message.orEmpty()})"
                },
            )
        }
    }

    val currentTitle = when (activeSection) {
        null -> stringResource(DsR.string.settings_title)
        SettingsSection.APPEARANCE -> stringResource(DsR.string.settings_appearance)
        SettingsSection.GENERAL -> "${stringResource(DsR.string.settings_language)} • ${stringResource(DsR.string.settings_input_mode)}"
        SettingsSection.ACCOUNTS -> stringResource(DsR.string.settings_accounts)
        SettingsSection.EPG -> stringResource(DsR.string.settings_epg_sources)
        SettingsSection.CONTENT -> stringResource(DsR.string.settings_manage_content)
        SettingsSection.PLAYBACK -> stringResource(DsR.string.settings_player)
        SettingsSection.SERVICES -> stringResource(DsR.string.settings_metadata_keys)
        SettingsSection.FOLDERS -> stringResource(DsR.string.settings_folders)
        SettingsSection.BACKUP -> stringResource(DsR.string.settings_backup)
        SettingsSection.ABOUT -> stringResource(DsR.string.settings_about)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground),
    ) {
        // Persistent Settings Header with Back navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(
                onClick = { if (activeSection != null) activeSection = null else onBack() },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_arrow_left_bold),
                    contentDescription = stringResource(DsR.string.action_back),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = currentTitle,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        statusBanner?.let { msg ->
            Surface(
                color = ChilphoneColors.Success.copy(alpha = 0.16f),
                shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad)
                    .padding(bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = msg,
                        color = ChilphoneColors.Success,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(DsR.drawable.ic_x_bold),
                        contentDescription = stringResource(DsR.string.action_close),
                        tint = ChilphoneColors.Success,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { statusBanner = null },
                    )
                }
            }
        }

        if (activeSection == null) {
            // Level 1: Grouped Mobile Overview
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item("quick_actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChilphoneSoftButton(
                            text = stringResource(DsR.string.nav_profiles),
                            iconRes = DsR.drawable.ic_user_switch_bold,
                            onClick = onOpenProfiles,
                            modifier = Modifier.weight(1f),
                        )
                        ChilphoneSoftButton(
                            text = stringResource(DsR.string.settings_premium_upsell),
                            iconRes = DsR.drawable.ic_star_four_fill,
                            onClick = { showUpsellDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item("grp_personalize") {
                    SettingsGroupLabel(stringResource(DsR.string.settings_group_personalize))
                }
                item("row_appearance") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_paint_brush_bold,
                        title = stringResource(DsR.string.settings_appearance),
                        subtitle = stringResource(DsR.string.settings_subtitle_appearance),
                        onClick = { activeSection = SettingsSection.APPEARANCE },
                    )
                }
                item("row_general") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_translate_bold,
                        title = "${stringResource(DsR.string.settings_language)} • ${stringResource(DsR.string.settings_input_mode)}",
                        subtitle = stringResource(DsR.string.settings_subtitle_general),
                        onClick = { activeSection = SettingsSection.GENERAL },
                    )
                }

                item("grp_library") {
                    SettingsGroupLabel(stringResource(DsR.string.settings_group_library))
                }
                item("row_accounts") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_plugs_connected_bold,
                        title = stringResource(DsR.string.settings_accounts),
                        subtitle = "${accounts.size} • ${stringResource(DsR.string.settings_subtitle_accounts)}",
                        onClick = { activeSection = SettingsSection.ACCOUNTS },
                    )
                }
                item("row_epg") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_layout_bold,
                        title = stringResource(DsR.string.settings_epg_sources),
                        subtitle = stringResource(DsR.string.settings_subtitle_epg),
                        onClick = { activeSection = SettingsSection.EPG },
                    )
                }
                item("row_content") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_folder_bold,
                        title = stringResource(DsR.string.settings_manage_content),
                        subtitle = stringResource(DsR.string.settings_subtitle_content),
                        onClick = { activeSection = SettingsSection.CONTENT },
                    )
                }
                item("row_folders") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_folder_plus_bold,
                        title = stringResource(DsR.string.settings_folders),
                        subtitle = "${folders.size} • ${stringResource(DsR.string.settings_subtitle_folders)}",
                        onClick = { activeSection = SettingsSection.FOLDERS },
                    )
                }

                item("grp_playback") {
                    SettingsGroupLabel(stringResource(DsR.string.settings_group_playback))
                }
                item("row_playback") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_sliders_horizontal_bold,
                        title = stringResource(DsR.string.settings_player),
                        subtitle = stringResource(DsR.string.settings_subtitle_playback),
                        onClick = { activeSection = SettingsSection.PLAYBACK },
                    )
                }
                item("row_services") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_lock_bold,
                        title = stringResource(DsR.string.settings_metadata_keys),
                        subtitle = stringResource(DsR.string.settings_subtitle_services),
                        onClick = { activeSection = SettingsSection.SERVICES },
                    )
                }

                item("grp_system") {
                    SettingsGroupLabel(stringResource(DsR.string.settings_group_system))
                }
                item("row_backup") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_cloud_bold,
                        title = stringResource(DsR.string.settings_backup),
                        subtitle = stringResource(DsR.string.settings_subtitle_backup),
                        onClick = { activeSection = SettingsSection.BACKUP },
                    )
                }
                item("row_about") {
                    SettingsMenuRow(
                        iconRes = DsR.drawable.ic_info_bold,
                        title = stringResource(DsR.string.settings_about),
                        subtitle = stringResource(DsR.string.settings_subtitle_about),
                        onClick = { activeSection = SettingsSection.ABOUT },
                    )
                }
            }
        } else {
            // Level 2: Focused Section Detail View
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = hPad)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (activeSection) {
                    SettingsSection.APPEARANCE -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_appearance)) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AppTheme.entries) { theme ->
                                    val selected = prefs.theme == theme
                                    val swatch = ThemeSwatches[theme] ?: Color.White
                                    Surface(
                                        onClick = { scope.launch { profileRepository.updatePreferences { it.copy(theme = theme) } } },
                                        shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
                                        color = if (selected) swatch.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                                        modifier = Modifier.sizeIn(minHeight = 42.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch),
                                            )
                                            Text(
                                                text = theme.displayLabel,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                            if (selected) {
                                                Icon(
                                                    painterResource(DsR.drawable.ic_check_circle_fill),
                                                    contentDescription = null,
                                                    tint = swatch,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSectionCard(stringResource(DsR.string.settings_tab_layout)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HomeTabId.entries.forEach { tab ->
                                    val visible = tab !in prefs.tabBarLayout.hidden
                                    val label = when (tab) {
                                        HomeTabId.LIVE -> stringResource(DsR.string.nav_live)
                                        HomeTabId.MOVIES -> stringResource(DsR.string.nav_movies)
                                        HomeTabId.SHOWS -> stringResource(DsR.string.nav_series)
                                        HomeTabId.TV_GUIDE -> stringResource(DsR.string.nav_epg)
                                    }
                                    ChilphoneFilterChip(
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

                        SettingsSectionCard(stringResource(DsR.string.settings_poster_layout)) {
                            SettingSwitchRow(stringResource(DsR.string.settings_poster_titles), prefs.posterLayout.showTitles) { v ->
                                scope.launch { profileRepository.updatePreferences { it.copy(posterLayout = it.posterLayout.copy(showTitles = v)) } }
                            }
                            SettingSwitchRow(stringResource(DsR.string.settings_poster_year), prefs.posterLayout.showYear) { v ->
                                scope.launch { profileRepository.updatePreferences { it.copy(posterLayout = it.posterLayout.copy(showYear = v)) } }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(DsR.string.settings_details_style), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.details_immersive),
                                    selected = prefs.mediaDetailsStyle == MediaDetailsStylePreference.IMMERSIVE,
                                    onClick = { scope.launch { profileRepository.updatePreferences { it.copy(mediaDetailsStyle = MediaDetailsStylePreference.IMMERSIVE) } } },
                                )
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.details_compact),
                                    selected = prefs.mediaDetailsStyle == MediaDetailsStylePreference.COMPACT,
                                    onClick = { scope.launch { profileRepository.updatePreferences { it.copy(mediaDetailsStyle = MediaDetailsStylePreference.COMPACT) } } },
                                )
                            }
                        }
                    }

                    SettingsSection.GENERAL -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_language)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.lang_english),
                                    selected = prefs.language == AppLanguage.ENGLISH,
                                    onClick = {
                                        scope.launch {
                                            profileRepository.updatePreferences { it.copy(language = AppLanguage.ENGLISH) }
                                            onApplyLanguage(AppLanguage.ENGLISH)
                                        }
                                    },
                                )
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.lang_arabic),
                                    selected = prefs.language == AppLanguage.ARABIC,
                                    onClick = {
                                        scope.launch {
                                            profileRepository.updatePreferences { it.copy(language = AppLanguage.ARABIC) }
                                            onApplyLanguage(AppLanguage.ARABIC)
                                        }
                                    },
                                )
                            }
                        }

                        SettingsSectionCard(stringResource(DsR.string.settings_input_mode)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.input_auto),
                                    selected = prefs.inputModePreference == InputModePreference.AUTO,
                                    onClick = { scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.AUTO) } } },
                                )
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.input_dpad),
                                    selected = prefs.inputModePreference == InputModePreference.DPAD,
                                    onClick = { scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.DPAD) } } },
                                )
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.input_touch),
                                    selected = prefs.inputModePreference == InputModePreference.TOUCH,
                                    onClick = { scope.launch { profileRepository.updatePreferences { it.copy(inputModePreference = InputModePreference.TOUCH) } } },
                                )
                            }
                        }
                    }

                    SettingsSection.ACCOUNTS -> {
                        accounts.forEach { account ->
                            SettingsSectionCard("${account.nickname} (${account.type.name})") {
                                Text(
                                    account.serverUrl,
                                    color = extended.mutedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val metaParts = buildList {
                                    add("${stringResource(DsR.string.settings_account_status)}: ${account.statusText}")
                                    account.expiresEpochMs?.takeIf { it > 0L }?.let { ms ->
                                        val formatted = remember(ms) { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ms)) }
                                        add("${stringResource(DsR.string.settings_account_expires)}: $formatted")
                                    }
                                    if (account.maxConnections != null) {
                                        add("${stringResource(DsR.string.settings_account_connections)}: ${account.activeConnections ?: 0}/${account.maxConnections}")
                                    }
                                }
                                Text(metaParts.joinToString(" · "), color = extended.mutedText, style = MaterialTheme.typography.labelSmall)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ChilphoneSoftButton(
                                        text = stringResource(DsR.string.settings_account_edit),
                                        iconRes = DsR.drawable.ic_pencil_simple_bold,
                                        onClick = {
                                            editingAccount = account
                                            editNick = account.nickname
                                            editUrl = account.serverUrl
                                            editEpg = account.epgUrl.orEmpty()
                                            editUa = account.userAgent.orEmpty()
                                        },
                                    )
                                    ChilphoneSoftButton(
                                        text = stringResource(DsR.string.action_sync),
                                        onClick = {
                                            scope.launch {
                                                val res = accountRepository.syncAccount(account)
                                                statusBanner = when (res) {
                                                    is AppResult.Success -> "${account.nickname}: OK"
                                                    is AppResult.Error -> res.message
                                                    AppResult.Loading -> null
                                                }
                                            }
                                        },
                                    )
                                    if (!account.epgUrl.isNullOrBlank()) {
                                        ChilphoneSoftButton(
                                            text = stringResource(DsR.string.nav_epg_short),
                                            onClick = {
                                                scope.launch {
                                                    val r = epgRepository.refreshFromXmltv(account.id, account.epgUrl.orEmpty())
                                                    statusBanner = when (r) {
                                                        is AppResult.Success -> "${r.data}"
                                                        is AppResult.Error -> r.message
                                                        AppResult.Loading -> null
                                                    }
                                                }
                                            },
                                        )
                                    }
                                    ChilphoneSoftButton(
                                        text = stringResource(DsR.string.action_delete),
                                        tint = ChilphoneColors.LiveRed,
                                        onClick = { scope.launch { accountRepository.deleteAccount(account.id) } },
                                    )
                                }
                            }
                        }
                        ChilphoneAccentButton(
                            text = stringResource(DsR.string.action_add_account),
                            iconRes = DsR.drawable.ic_plus_bold,
                            onClick = onAddAccount,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    SettingsSection.EPG -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_epg_add_source)) {
                            OutlinedTextField(
                                value = newEpgUrl,
                                onValueChange = { newEpgUrl = it },
                                label = { Text(stringResource(DsR.string.settings_epg_url)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ChilphoneAccentButton(
                                text = stringResource(DsR.string.settings_epg_add_source),
                                iconRes = DsR.drawable.ic_plus_bold,
                                onClick = {
                                    val trimmed = newEpgUrl.trim()
                                    if (trimmed.isNotBlank()) {
                                        scope.launch {
                                            val r = epgRepository.refreshFromXmltv("custom_${trimmed.hashCode()}", trimmed)
                                            statusBanner = when (r) {
                                                is AppResult.Success -> "${r.data}"
                                                is AppResult.Error -> r.message
                                                AppResult.Loading -> null
                                            }
                                            if (r is AppResult.Success) newEpgUrl = ""
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        epgSources.forEach { src ->
                            SettingsSectionCard(src.sourceUrl) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChilphoneSoftButton(
                                        text = stringResource(DsR.string.action_sync),
                                        onClick = {
                                            scope.launch {
                                                val r = epgRepository.refreshFromXmltv("src_${src.id}", src.sourceUrl)
                                                statusBanner = when (r) {
                                                    is AppResult.Success -> "${r.data}"
                                                    is AppResult.Error -> r.message
                                                    AppResult.Loading -> null
                                                }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    ChilphoneSoftButton(
                                        text = stringResource(DsR.string.action_delete),
                                        tint = ChilphoneColors.LiveRed,
                                        onClick = { scope.launch { epgRepository.deleteSource(src.id) } },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    SettingsSection.CONTENT -> {
                        val allCats = remember(liveCategories, movieCategories, seriesCategories) {
                            liveCategories.map { "live_${it.serverId}_${it.id}" to "${it.name} (LIVE)" } +
                                movieCategories.map { "movie_${it.serverId}_${it.id}" to "${it.name} (MOVIE)" } +
                                seriesCategories.map { "series_${it.serverId}_${it.id}" to "${it.name} (SERIES)" }
                        }
                        SettingsSectionCard(stringResource(DsR.string.settings_manage_content)) {
                            Text(
                                stringResource(DsR.string.settings_manage_content_hint),
                                color = extended.mutedText,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (allCats.isEmpty()) {
                                Text(
                                    stringResource(DsR.string.settings_no_categories),
                                    color = extended.mutedText,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    allCats.forEach { (key, label) ->
                                        val isVisible = key !in prefs.hiddenCategoryIds
                                        SettingSwitchRow(
                                            label = label,
                                            checked = isVisible,
                                            onChange = { scope.launch { profileRepository.toggleHiddenCategory(key) } },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.PLAYBACK -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_player)) {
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
                        SettingsSectionCard(stringResource(DsR.string.settings_external_player)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ChilphoneFilterChip(
                                    label = stringResource(DsR.string.settings_external_system_default),
                                    selected = prefs.player.externalPlayerPackage.isNullOrBlank(),
                                    onClick = {
                                        scope.launch {
                                            profileRepository.updatePreferences { it.copy(player = it.player.copy(externalPlayerPackage = null)) }
                                        }
                                    },
                                )
                                ExternalPlayerLauncher.supportedTargets.forEach { target ->
                                    ChilphoneFilterChip(
                                        label = target.displayName,
                                        selected = prefs.player.externalPlayerPackage == target.packageName,
                                        onClick = {
                                            scope.launch {
                                                profileRepository.updatePreferences { it.copy(player = it.player.copy(externalPlayerPackage = target.packageName)) }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    SettingsSection.SERVICES -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_metadata_keys)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val openSubsTitle = stringResource(DsR.string.settings_opensubtitles)
                                val traktTitle = stringResource(DsR.string.settings_trakt)
                                val putioTitle = stringResource(DsR.string.settings_putio)
                                ChilphoneSoftButton(openSubsTitle, onClick = { showAuthDialog = openSubsTitle })
                                ChilphoneSoftButton(traktTitle, onClick = { showAuthDialog = traktTitle })
                                ChilphoneSoftButton(putioTitle, onClick = { showAuthDialog = putioTitle })
                                ChilphoneSoftButton(stringResource(DsR.string.settings_check_updates), onClick = { showUpdateDialog = true })
                            }
                            OutlinedTextField(tmdbKey, { tmdbKey = it }, label = { Text(stringResource(DsR.string.settings_tmdb_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(traktKey, { traktKey = it }, label = { Text(stringResource(DsR.string.settings_trakt_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(openSubsKey, { openSubsKey = it }, label = { Text(stringResource(DsR.string.settings_opensubtitles_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
                            ChilphoneAccentButton(
                                text = stringResource(DsR.string.action_save),
                                onClick = {
                                    scope.launch {
                                        if (tmdbKey.isNotBlank()) metadataRepository.saveOptionalApiKey("tmdb", tmdbKey)
                                        if (traktKey.isNotBlank()) metadataRepository.saveOptionalApiKey("trakt", traktKey)
                                        if (openSubsKey.isNotBlank()) metadataRepository.saveOptionalApiKey("opensubtitles", openSubsKey)
                                        statusBanner = apiKeysSavedMsg
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    SettingsSection.FOLDERS -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_folders)) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text(stringResource(DsR.string.folder_new_name)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ChilphoneAccentButton(
                                text = stringResource(DsR.string.action_create),
                                iconRes = DsR.drawable.ic_plus_bold,
                                onClick = {
                                    if (newFolderName.isNotBlank()) {
                                        scope.launch {
                                            profileRepository.createFolder(prefs.activeProfileId ?: "default_profile", newFolderName.trim())
                                            newFolderName = ""
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (folders.isEmpty()) {
                                Text(stringResource(DsR.string.folder_empty), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                            } else {
                                folders.forEach { folder ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(folder.name, color = Color.White, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { scope.launch { profileRepository.deleteFolder(folder.id) } }) {
                                            Icon(
                                                painter = painterResource(DsR.drawable.ic_trash_bold),
                                                contentDescription = stringResource(DsR.string.action_delete),
                                                tint = ChilphoneColors.LiveRed,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.BACKUP -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_backup)) {
                            Text(stringResource(DsR.string.settings_backup_note), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(
                                backupJsonInput,
                                { backupJsonInput = it },
                                label = { Text(stringResource(DsR.string.settings_json_label)) },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ChilphoneAccentButton(
                                text = stringResource(DsR.string.action_export_backup),
                                onClick = { exportBackupLauncher.launch("chilphone-backup.json") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ChilphoneSoftButton(
                                text = stringResource(DsR.string.action_import_backup),
                                onClick = {
                                    if (backupJsonInput.isNotBlank()) {
                                        scope.launch {
                                            runCatching { metadataRepository.importBackupJson(backupJsonInput).getOrThrow() }
                                                .onSuccess { statusBanner = backupImportedMsg }
                                                .onFailure { statusBanner = it.message }
                                        }
                                    } else {
                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    SettingsSection.ABOUT -> {
                        SettingsSectionCard(stringResource(DsR.string.settings_about)) {
                            Text(
                                stringResource(DsR.string.settings_about_chilphone),
                                color = extended.mutedText,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    null -> Unit
                }
            }
        }
    }

    // Account Edit Dialog
    editingAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.settings_account_edit), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(editNick, { editNick = it }, label = { Text(stringResource(DsR.string.label_nickname)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editUrl, { editUrl = it }, label = { Text(stringResource(DsR.string.label_server_url)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editEpg, { editEpg = it }, label = { Text(stringResource(DsR.string.label_epg_url)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(editUa, { editUa = it }, label = { Text(stringResource(DsR.string.label_user_agent)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.action_save),
                    onClick = {
                        scope.launch {
                            accountRepository.updateAccountMetadata(
                                accountId = acc.id,
                                nickname = editNick,
                                serverUrl = editUrl,
                                epgUrl = editEpg.ifBlank { null },
                                userAgent = editUa.ifBlank { null },
                            )
                            editingAccount = null
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { editingAccount = null }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }

    if (showUpsellDialog) {
        AlertDialog(
            onDismissRequest = { showUpsellDialog = false },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChillioPremiumBadge()
                    Text(stringResource(DsR.string.upsell_title), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(DsR.string.upsell_benefit_custom_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_custom_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(DsR.string.upsell_benefit_discovery_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_discovery_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(DsR.string.upsell_benefit_endless_title), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(stringResource(DsR.string.upsell_benefit_endless_sub), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(DsR.string.upsell_local_notice), color = ChilphoneColors.StarGold, style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                ChilphoneAccentButton(text = stringResource(DsR.string.action_close), onClick = { showUpsellDialog = false })
            },
        )
    }

    showAuthDialog?.let { svc ->
        AlertDialog(
            onDismissRequest = { showAuthDialog = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(svc, color = Color.White, fontWeight = FontWeight.Bold) },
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
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.settings_check_updates), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(if (checkingUpdates) checkingUpdatesMsg else updateStatusText.orEmpty(), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    val extended = LocalChillioExtendedColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = extended.mutedText,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp),
    )
}

@Composable
private fun SettingsMenuRow(
    iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = extended.cardElevated,
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 64.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(ChilphoneRadii.Control.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    color = extended.mutedText,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(DsR.drawable.ic_caret_right_bold),
                contentDescription = null,
                tint = extended.mutedText,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = extended.cardElevated,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        )
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
