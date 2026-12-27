package dev.novastream.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioOutlinedButton
import dev.novastream.core.designsystem.ChillioPremiumBadge
import dev.novastream.core.designsystem.ChillioPrimaryButton
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.Account
import dev.novastream.core.model.AppLanguage
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.AppTheme
import dev.novastream.core.model.CategoryMediaType
import dev.novastream.core.model.HomeTabId
import dev.novastream.core.model.MediaDetailsStylePreference
import dev.novastream.core.model.AccountRefreshFrequency
import dev.novastream.core.model.AudioChannelsMode
import dev.novastream.core.model.MediaSortOrder
import dev.novastream.core.model.MpvHwdecMode
import dev.novastream.core.model.ParentalRatingLevel
import dev.novastream.data.metadata.TraktDeviceCode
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
    val extended = LocalChillioExtendedColors.current
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())
    val accounts by accountRepository.accounts.collectAsState(initial = emptyList())
    val epgSources by epgRepository.sources.collectAsState(initial = emptyList())
    val folders by profileRepository.customFolders.collectAsState(initial = emptyList())
    val liveCategoriesFlow = remember { accountRepository.observeCategories(CategoryMediaType.LIVE) }
    val liveCategories by liveCategoriesFlow.collectAsState(initial = emptyList())
    val movieCategoriesFlow = remember { accountRepository.observeCategories(CategoryMediaType.MOVIE) }
    val movieCategories by movieCategoriesFlow.collectAsState(initial = emptyList())
    val seriesCategoriesFlow = remember { accountRepository.observeCategories(CategoryMediaType.SERIES) }
    val seriesCategories by seriesCategoriesFlow.collectAsState(initial = emptyList())

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var newFolderName by remember { mutableStateOf("") }
    var newEpgUrl by remember { mutableStateOf("") }
    var tmdbKey by remember { mutableStateOf("") }
    var mdbListKey by remember { mutableStateOf("") }
    var traktKey by remember { mutableStateOf("") }
    var traktSecret by remember { mutableStateOf("") }
    var openSubsKey by remember { mutableStateOf("") }
    var hasTmdb by remember { mutableStateOf(false) }
    var hasMdbList by remember { mutableStateOf(false) }
    var hasTrakt by remember { mutableStateOf(false) }
    var hasOpenSubs by remember { mutableStateOf(false) }
    var traktConnected by remember { mutableStateOf(false) }
    var traktDeviceCode by remember { mutableStateOf<TraktDeviceCode?>(null) }
    var traktAuthMsg by remember { mutableStateOf<String?>(null) }
    var showTraktDialog by remember { mutableStateOf(false) }
    var showClearWatchStatesDialog by remember { mutableStateOf(false) }
    val traktWaitingMsg = stringResource(DsR.string.settings_trakt_waiting)
    val traktConnectedMsg = stringResource(DsR.string.settings_trakt_connected)
    LaunchedEffect(Unit) {
        hasTmdb = metadataRepository.hasApiKey("tmdb")
        hasMdbList = metadataRepository.hasApiKey("mdblist")
        hasTrakt = metadataRepository.hasApiKey("trakt")
        hasOpenSubs = metadataRepository.hasApiKey("opensubtitles")
        traktConnected = metadataRepository.isTraktConnected()
    }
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
                        setRequestProperty("User-Agent", "Chillio/1.4.0 (Android)")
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item("hdr") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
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

        // 2. Tab Layout
        item("tab_layout") {
            SettingsCard(title = stringResource(DsR.string.settings_tab_layout), iconRes = DsR.drawable.ic_layout_bold) {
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

        // 4. Language & Input Mode
        item("lang_input") {
            SettingsCard(title = "${stringResource(DsR.string.settings_language)} • ${stringResource(DsR.string.settings_input_mode)}", iconRes = DsR.drawable.ic_translate_bold) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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

        // 5. Accounts (with Edit + metadata display) & EPG Sources (add / refresh / delete)
        item("accounts") {
            SettingsCard(title = stringResource(DsR.string.settings_accounts), iconRes = DsR.drawable.ic_plugs_connected_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    accounts.forEach { account ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${account.nickname} (${account.type.name})", color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(account.serverUrl, color = extended.mutedText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ChillioGlassPill(stringResource(DsR.string.settings_account_edit), iconRes = DsR.drawable.ic_pencil_simple_bold) {
                                        editingAccount = account
                                        editNick = account.nickname
                                        editUrl = account.serverUrl
                                        editEpg = account.epgUrl.orEmpty()
                                        editUa = account.userAgent.orEmpty()
                                    }
                                    ChillioGlassPill(stringResource(DsR.string.action_sync)) {
                                        scope.launch {
                                            val res = accountRepository.syncAccount(account)
                                            statusBanner = when (res) {
                                                is AppResult.Success -> "${account.nickname}: OK"
                                                is AppResult.Error -> res.message
                                                AppResult.Loading -> null
                                            }
                                        }
                                    }
                                    if (!account.epgUrl.isNullOrBlank()) {
                                        ChillioGlassPill(stringResource(DsR.string.nav_epg)) {
                                            scope.launch {
                                                val r = epgRepository.refreshFromXmltv(account.id, account.epgUrl.orEmpty())
                                                statusBanner = when (r) {
                                                    is AppResult.Success -> "${r.data}"
                                                    is AppResult.Error -> r.message
                                                    AppResult.Loading -> null
                                                }
                                            }
                                        }
                                    }
                                    ChillioGlassPill(stringResource(DsR.string.action_delete), accentColor = extended.liveRed) {
                                        scope.launch { accountRepository.deleteAccount(account.id) }
                                    }
                                }
                            }
                        }
                    }
                    ChillioPrimaryButton(
                        text = stringResource(DsR.string.action_add_account),
                        onClick = onAddAccount,
                        iconRes = DsR.drawable.ic_plus_bold,
                    )
                }
            }
        }

        // 5b. EPG Sources Management (add URL, refresh, delete)
        item("epg_sources") {
            SettingsCard(title = stringResource(DsR.string.settings_epg_sources), iconRes = DsR.drawable.ic_layout_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newEpgUrl,
                            onValueChange = { newEpgUrl = it },
                            label = { Text(stringResource(DsR.string.settings_epg_url)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        ChillioGlassPill(stringResource(DsR.string.settings_epg_add_source), iconRes = DsR.drawable.ic_plus_bold) {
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
                        }
                    }
                    epgSources.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                src.sourceUrl,
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ChillioGlassPill(stringResource(DsR.string.action_sync)) {
                                    scope.launch {
                                        val r = epgRepository.refreshFromXmltv("src_${src.id}", src.sourceUrl)
                                        statusBanner = when (r) {
                                            is AppResult.Success -> "${r.data}"
                                            is AppResult.Error -> r.message
                                            AppResult.Loading -> null
                                        }
                                    }
                                }
                                ChillioGlassPill(stringResource(DsR.string.action_delete), accentColor = extended.liveRed) {
                                    scope.launch { epgRepository.deleteSource(src.id) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5c. Manage Content (Hide / Show Categories)
        item("manage_content") {
            SettingsCard(title = stringResource(DsR.string.settings_manage_content), iconRes = DsR.drawable.ic_folder_bold) {
                val allCats = remember(liveCategories, movieCategories, seriesCategories) {
                    liveCategories.map { "live_${it.serverId}_${it.id}" to "${it.name} (LIVE)" } +
                        movieCategories.map { "movie_${it.serverId}_${it.id}" to "${it.name} (MOVIE)" } +
                        seriesCategories.map { "series_${it.serverId}_${it.id}" to "${it.name} (SERIES)" }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(DsR.string.settings_manage_content_hint), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    if (allCats.isEmpty()) {
                        Text(stringResource(DsR.string.settings_no_categories), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allCats, key = { it.first }) { (key, label) ->
                                val isVisible = key !in prefs.hiddenCategoryIds
                                ChillioGlassPill(
                                    label = label,
                                    selected = isVisible,
                                    onClick = { scope.launch { profileRepository.toggleHiddenCategory(key) } },
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Player, External Player Selector & Parental Preferences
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
                    Text(stringResource(DsR.string.settings_autoplay_countdown, prefs.player.autoPlayCountdownSeconds), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 20).forEach { sec ->
                            ChillioGlassPill(label = "${sec}s", selected = prefs.player.autoPlayCountdownSeconds == sec) {
                                scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(autoPlayCountdownSeconds = sec)) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_audio_delay_ms, prefs.player.audioDelayMs), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(-250, -100, 0, 100, 250).forEach { ms ->
                            ChillioGlassPill(label = "${ms}ms", selected = prefs.player.audioDelayMs == ms) {
                                scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(audioDelayMs = ms)) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_opensubtitles_lang), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en", "ar", "fr", "es", "de").forEach { code ->
                            ChillioGlassPill(label = code.uppercase(), selected = prefs.openSubtitlesLanguage == code) {
                                scope.launch { profileRepository.updatePreferences { it.copy(openSubtitlesLanguage = code) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_default_sort), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaSortOrder.entries.forEach { order ->
                            ChillioGlassPill(label = order.name.replace('_', ' '), selected = prefs.defaultSortOrder == order) {
                                scope.launch { profileRepository.updatePreferences { it.copy(defaultSortOrder = order) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_live_categories_sort), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaSortOrder.entries.forEach { order ->
                            ChillioGlassPill(label = order.name.replace('_', ' '), selected = prefs.liveCategoriesSortOrder == order) {
                                scope.launch { profileRepository.updatePreferences { it.copy(liveCategoriesSortOrder = order) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_live_channels_sort), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MediaSortOrder.entries.forEach { order ->
                            ChillioGlassPill(label = order.name.replace('_', ' '), selected = prefs.liveChannelsSortOrder == order) {
                                scope.launch { profileRepository.updatePreferences { it.copy(liveChannelsSortOrder = order) } }
                            }
                        }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_live_naming_cleanups), prefs.liveNamingCleanupsEnabled) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(liveNamingCleanupsEnabled = v) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_live_naming_emojis), prefs.liveNamingEmojisEnabled) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(liveNamingEmojisEnabled = v) } }
                    }
                    Text(stringResource(DsR.string.settings_parental_max_rating), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ParentalRatingLevel.entries.forEach { level ->
                            ChillioGlassPill(label = level.name.replace('_', ' '), selected = prefs.maxParentalRating == level) {
                                scope.launch { profileRepository.updatePreferences { it.copy(maxParentalRating = level) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_account_refresh_freq), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccountRefreshFrequency.entries.forEach { freq ->
                            ChillioGlassPill(label = freq.name.replace('_', ' '), selected = prefs.accountRefreshFrequency == freq) {
                                scope.launch { profileRepository.updatePreferences { it.copy(accountRefreshFrequency = freq) } }
                            }
                        }
                    }
                    Text(stringResource(DsR.string.settings_mpv_hwdec), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MpvHwdecMode.entries.forEach { mode ->
                            ChillioGlassPill(label = mode.name, selected = prefs.player.mpvHwdec == mode) {
                                scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(mpvHwdec = mode)) } }
                            }
                        }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_mpv_deinterlace), prefs.player.mpvDeinterlace) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(mpvDeinterlace = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_mpv_tone_mapping), prefs.player.mpvToneMapping) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(mpvToneMapping = v)) } }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_tunneled_playback), prefs.player.tunneledPlayback) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(tunneledPlayback = v)) } }
                    }
                    Text(stringResource(DsR.string.settings_audio_channels), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioChannelsMode.entries.forEach { chMode ->
                            ChillioGlassPill(label = chMode.name.replace('_', ' '), selected = prefs.player.audioChannels == chMode) {
                                scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(audioChannels = chMode)) } }
                            }
                        }
                    }
                    SettingSwitchRow(stringResource(DsR.string.settings_audio_spdif), prefs.player.audioSpdifPassthrough) { v ->
                        scope.launch { profileRepository.updatePreferences { it.copy(player = it.player.copy(audioSpdifPassthrough = v)) } }
                    }
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.settings_delete_all_watch_states),
                        onClick = { showClearWatchStatesDialog = true },
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(DsR.string.settings_external_player), color = extended.mutedText, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChillioGlassPill(
                            label = stringResource(DsR.string.settings_external_system_default),
                            selected = prefs.player.externalPlayerPackage.isNullOrBlank(),
                            onClick = {
                                scope.launch {
                                    profileRepository.updatePreferences { it.copy(player = it.player.copy(externalPlayerPackage = null)) }
                                }
                            },
                        )
                        ExternalPlayerLauncher.supportedTargets.forEach { target ->
                            ChillioGlassPill(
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
        }

        // 7. Connected Services Auth (transparent local config) + Optional API Keys
        item("connected_services") {
            SettingsCard(title = stringResource(DsR.string.settings_metadata_keys), iconRes = DsR.drawable.ic_lock_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val openSubsTitle = stringResource(DsR.string.settings_opensubtitles)
                        val traktTitle = stringResource(DsR.string.settings_trakt)
                        val putioTitle = stringResource(DsR.string.settings_putio)
                        ChillioGlassPill(
                            label = if (traktConnected) stringResource(DsR.string.settings_trakt_connected) else stringResource(DsR.string.settings_trakt_connect),
                            selected = traktConnected,
                        ) {
                            showTraktDialog = true
                            traktAuthMsg = null
                            if (!traktConnected) {
                                scope.launch {
                                    when (val res = metadataRepository.startTraktDeviceAuth()) {
                                        is AppResult.Success -> traktDeviceCode = res.data
                                        is AppResult.Error -> traktAuthMsg = res.message
                                        else -> Unit
                                    }
                                }
                            }
                        }
                        ChillioGlassPill(openSubsTitle, selected = hasOpenSubs) { showAuthDialog = openSubsTitle }
                        ChillioGlassPill(putioTitle) { showAuthDialog = putioTitle }
                        ChillioGlassPill(stringResource(DsR.string.settings_check_updates)) { showUpdateDialog = true }
                    }
                    val okLabel = stringResource(DsR.string.settings_api_key_configured)
                    val missLabel = stringResource(DsR.string.settings_api_key_missing)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChillioGlassPill("TMDB: ${if (hasTmdb) okLabel else missLabel}", selected = hasTmdb)
                        ChillioGlassPill("MDBList: ${if (hasMdbList) okLabel else missLabel}", selected = hasMdbList)
                        ChillioGlassPill("Trakt: ${if (hasTrakt) okLabel else missLabel}", selected = hasTrakt)
                        ChillioGlassPill("OpenSubtitles: ${if (hasOpenSubs) okLabel else missLabel}", selected = hasOpenSubs)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(tmdbKey, { tmdbKey = it }, label = { Text(stringResource(DsR.string.settings_tmdb_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(mdbListKey, { mdbListKey = it }, label = { Text(stringResource(DsR.string.settings_mdblist_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(openSubsKey, { openSubsKey = it }, label = { Text(stringResource(DsR.string.settings_opensubtitles_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(traktKey, { traktKey = it }, label = { Text(stringResource(DsR.string.settings_trakt_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                        OutlinedTextField(traktSecret, { traktSecret = it }, label = { Text(stringResource(DsR.string.settings_trakt_secret_label)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
                    }
                    ChillioGlassPill(stringResource(DsR.string.action_save)) {
                        scope.launch {
                            if (tmdbKey.isNotBlank()) metadataRepository.saveOptionalApiKey("tmdb", tmdbKey)
                            if (mdbListKey.isNotBlank()) metadataRepository.saveOptionalApiKey("mdblist", mdbListKey)
                            if (traktKey.isNotBlank()) metadataRepository.saveOptionalApiKey("trakt", traktKey)
                            if (traktSecret.isNotBlank()) metadataRepository.saveOptionalApiKey("trakt_secret", traktSecret)
                            if (openSubsKey.isNotBlank()) metadataRepository.saveOptionalApiKey("opensubtitles", openSubsKey)
                            hasTmdb = metadataRepository.hasApiKey("tmdb")
                            hasMdbList = metadataRepository.hasApiKey("mdblist")
                            hasTrakt = metadataRepository.hasApiKey("trakt")
                            hasOpenSubs = metadataRepository.hasApiKey("opensubtitles")
                            statusBanner = apiKeysSavedMsg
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
                    if (folders.isEmpty()) Text(stringResource(DsR.string.folder_empty), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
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

        // 9. Backup Export / Import (SAF file pickers + JSON box)
        item("backup") {
            SettingsCard(title = stringResource(DsR.string.settings_backup), iconRes = DsR.drawable.ic_cloud_bold) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(DsR.string.settings_backup_note), color = extended.mutedText, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        backupJsonInput,
                        { backupJsonInput = it },
                        label = { Text(stringResource(DsR.string.settings_json_label)) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ChillioGlassPill(stringResource(DsR.string.action_export_backup)) {
                            exportBackupLauncher.launch("chillio-backup.json")
                        }
                        ChillioGlassPill(stringResource(DsR.string.action_import_backup)) {
                            if (backupJsonInput.isNotBlank()) {
                                scope.launch {
                                    runCatching { metadataRepository.importBackupJson(backupJsonInput).getOrThrow() }
                                        .onSuccess { statusBanner = backupImportedMsg }
                                        .onFailure { statusBanner = it.message }
                                }
                            } else {
                                importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        }
                    }
                }
            }
        }

        // 10. About
        item("about") {
            SettingsCard(title = stringResource(DsR.string.settings_about), iconRes = DsR.drawable.ic_info_bold) {
                Text(stringResource(DsR.string.settings_about_body), color = extended.mutedText, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    // Account Edit Dialog
    editingAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { editingAccount = null },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.settings_account_edit), color = Color.White) },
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
                ChillioPrimaryButton(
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

    // Premium / Upsell info dialog
    if (showUpsellDialog) {
        AlertDialog(
            onDismissRequest = { showUpsellDialog = false },
            containerColor = extended.cardElevated,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChillioPremiumBadge()
                    Text(stringResource(DsR.string.upsell_title), color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                ChillioPrimaryButton(text = stringResource(DsR.string.action_close), onClick = { showUpsellDialog = false })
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

        if (showTraktDialog) {
        AlertDialog(
            onDismissRequest = { showTraktDialog = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.settings_trakt), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (traktConnected) {
                        Text(traktConnectedMsg, color = extended.successGreen)
                    } else {
                        traktDeviceCode?.let { dc ->
                            Text(
                                stringResource(DsR.string.settings_trakt_code_instructions, dc.verificationUrl, dc.userCode),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    traktAuthMsg?.let { Text(it, color = extended.mutedText, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                if (traktConnected) {
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.settings_trakt_disconnect),
                        onClick = {
                            scope.launch {
                                metadataRepository.disconnectTrakt()
                                traktConnected = false
                                traktDeviceCode = null
                                showTraktDialog = false
                            }
                        },
                    )
                } else {
                    ChillioPrimaryButton(
                        text = stringResource(DsR.string.settings_trakt_check_auth),
                        onClick = {
                            val code = traktDeviceCode?.deviceCode ?: return@ChillioPrimaryButton
                            scope.launch {
                                when (val res = metadataRepository.pollTraktDeviceToken(code)) {
                                    is AppResult.Success -> {
                                        if (res.data) {
                                            traktConnected = true
                                            traktAuthMsg = traktConnectedMsg
                                        } else {
                                            traktAuthMsg = traktWaitingMsg
                                        }
                                    }
                                    is AppResult.Error -> traktAuthMsg = res.message
                                    else -> Unit
                                }
                            }
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showTraktDialog = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.settings_check_updates), color = Color.White) },
            text = { Text(if (checkingUpdates) checkingUpdatesMsg else updateStatusText.orEmpty(), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
    if (showClearWatchStatesDialog) {
        val clearedMsg = stringResource(DsR.string.settings_watch_states_cleared)
        AlertDialog(
            onDismissRequest = { showClearWatchStatesDialog = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.settings_delete_all_watch_states), color = Color.White) },
            text = { Text(stringResource(DsR.string.settings_delete_all_watch_states_confirm), color = extended.mutedText) },
            confirmButton = {
                ChillioPrimaryButton(
                    text = stringResource(DsR.string.action_delete),
                    onClick = {
                        scope.launch {
                            metadataRepository.clearAllWatchStates()
                            showClearWatchStatesDialog = false
                            statusBanner = clearedMsg
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { showClearWatchStatesDialog = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    iconRes: Int,
    content: @Composable () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = extended.glassSurface,
        border = BorderStroke(1.dp, extended.glassBorder),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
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
