package dev.novastream.feature.onboarding

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dev.novastream.core.common.AppResult
import dev.novastream.core.designsystem.ChillioAccountIcon
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioOutlinedButton
import dev.novastream.core.designsystem.ChillioPrimaryButton
import dev.novastream.core.designsystem.ChillioSectionHeader
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AccountCredentials
import dev.novastream.core.model.AccountType
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

private fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    for (x in 0 until sizePx) {
        for (y in 0 until sizePx) {
            bmp.setPixel(x, y, if (matrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bmp
}

/**
 * Restored Chillio General Onboarding + Welcome Setup screen
 * (matches general_onboarding_* strings in resources.arsc & SCREEN_MAP #1, #2).
 */
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val qrBitmap = remember { generateQrBitmap("https://chillio.app") }
    val primaryCtaFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { primaryCtaFocus.requestFocus() } }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .adaptiveLandscapePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left column: Chillio logo + 3 exact onboarding info cards
        Column(
            modifier = Modifier.weight(1.35f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChillioBrandLogo(height = 46.dp)
            Text(
                text = stringResource(DsR.string.onboarding_title),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(DsR.string.onboarding_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = extended.mutedText,
            )
            Spacer(Modifier.height(4.dp))

            OnboardingInfoTile(
                iconRes = DsR.drawable.ic_warning_circle_bold,
                title = stringResource(DsR.string.onboarding_no_content_title),
                subtitle = stringResource(DsR.string.onboarding_no_content_sub),
            )
            OnboardingInfoTile(
                iconRes = DsR.drawable.ic_star_four_fill,
                title = stringResource(DsR.string.onboarding_premium_title),
                subtitle = stringResource(DsR.string.onboarding_premium_sub),
            )
            OnboardingInfoTile(
                iconRes = DsR.drawable.ic_user_circle_bold,
                title = stringResource(DsR.string.onboarding_manage_title),
                subtitle = stringResource(DsR.string.onboarding_manage_sub),
            )

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChillioPrimaryButton(
                    text = stringResource(DsR.string.action_add_account),
                    onClick = onAddAccount,
                    iconRes = DsR.drawable.ic_plus_bold,
                    modifier = Modifier.focusRequester(primaryCtaFocus),
                )
                ChillioOutlinedButton(
                    text = stringResource(DsR.string.action_get_started),
                    onClick = onGetStarted,
                )
            }
        }

        // Right column: QR card (matches general_onboarding_learn_more_*)
        Surface(
            modifier = Modifier.weight(0.65f),
            shape = RoundedCornerShape(22.dp),
            color = extended.glassSurface,
            border = BorderStroke(1.dp, extended.glassBorder),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_qr_code_bold),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(DsR.string.onboarding_learn_more_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Box(
                    modifier = Modifier.size(170.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = stringResource(DsR.string.qr_link_title),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Text(
                    text = stringResource(DsR.string.onboarding_learn_more_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                )
            }
        }
    }
}

@Composable
private fun OnboardingInfoTile(iconRes: Int, title: String, subtitle: String) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extended.glassSurface,
        border = BorderStroke(1.dp, extended.glassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp).padding(top = 2.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
            }
        }
    }
}

/**
 * Restored Chillio Add Account screen with original protocol tiles (account_*.png)
 * and grouped sections: IPTV Protocols, Cloud Protocols, Services, Link by QR.
 * Wired 100% to existing AccountRepository / EpgRepository / ProfileRepository.
 */
@Composable
fun AddAccountScreen(
    accountRepository: AccountRepository,
    epgRepository: EpgRepository,
    profileRepository: ProfileRepository,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current

    var selectedType by remember { mutableStateOf(AccountType.XTREAM) }
    var nickname by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var inlineM3u by remember { mutableStateOf("") }
    val context = LocalContext.current
    val m3uFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { text ->
                inlineM3u = text
                if (nickname.isBlank()) nickname = "Local M3U"
            }
        }
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }
    var showLocalServiceNotice by remember { mutableStateOf<String?>(null) }

    val qrPayload = remember(serverUrl, selectedType) {
        if (serverUrl.isNotBlank()) "chillio://link?type=${selectedType.name}&url=${serverUrl.trim()}"
        else "chillio://link?code=LOCAL-${System.currentTimeMillis() % 10000}"
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .adaptiveLandscapePadding(),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Left: Grouped Chillio Account Type Picker with original account_*.png icons
        Column(
            modifier = Modifier.weight(0.95f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ChillioSectionHeader(
                title = stringResource(DsR.string.action_add_account),
                iconRes = DsR.drawable.ic_plugs_connected_bold,
            )

            Text(stringResource(DsR.string.account_group_iptv), style = MaterialTheme.typography.labelLarge, color = extended.mutedText)
            AccountTypeTile(
                iconRes = DsR.drawable.account_xtream,
                title = stringResource(DsR.string.account_type_xtream),
                selected = selectedType == AccountType.XTREAM,
                onClick = { selectedType = AccountType.XTREAM },
            )
            AccountTypeTile(
                iconRes = DsR.drawable.account_m3u,
                title = stringResource(DsR.string.account_type_m3u_url),
                selected = selectedType == AccountType.M3U_URL,
                onClick = { selectedType = AccountType.M3U_URL },
            )
            AccountTypeTile(
                iconRes = DsR.drawable.account_m3u,
                title = stringResource(DsR.string.account_type_m3u_file),
                selected = selectedType == AccountType.M3U_FILE,
                onClick = { selectedType = AccountType.M3U_FILE },
            )

            Spacer(Modifier.height(4.dp))
            Text(stringResource(DsR.string.account_group_cloud), style = MaterialTheme.typography.labelLarge, color = extended.mutedText)
            AccountTypeTile(
                iconRes = DsR.drawable.account_dav,
                title = stringResource(DsR.string.account_type_webdav),
                selected = selectedType == AccountType.WEBDAV,
                onClick = { selectedType = AccountType.WEBDAV },
            )
            AccountTypeTile(
                iconRes = DsR.drawable.account_ftp,
                title = stringResource(DsR.string.account_type_ftp),
                selected = selectedType == AccountType.FTP,
                onClick = { selectedType = AccountType.FTP },
            )

            Spacer(Modifier.height(4.dp))
            Text(stringResource(DsR.string.account_group_services), style = MaterialTheme.typography.labelLarge, color = extended.mutedText)
            AccountTypeTile(
                iconRes = DsR.drawable.account_putio,
                title = stringResource(DsR.string.account_type_putio),
                selected = false,
                onClick = { showLocalServiceNotice = "Put.io" },
            )
            AccountTypeTile(
                iconRes = DsR.drawable.account_clp,
                title = stringResource(DsR.string.account_type_clp),
                selected = false,
                onClick = { showLocalServiceNotice = "ChillLink (CLP)" },
            )

            Spacer(Modifier.height(6.dp))
            ChillioGlassPill(
                label = stringResource(DsR.string.action_link_qr),
                iconRes = DsR.drawable.ic_qr_code_bold,
                onClick = { showQr = true },
            )
        }

        // Right: Form fields wired to AccountRepository.addOrUpdateAccount
        Surface(
            modifier = Modifier.weight(1.35f),
            shape = RoundedCornerShape(18.dp),
            color = extended.glassSurface,
            border = BorderStroke(1.dp, extended.glassBorder),
        ) {
            Column(
                modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text(stringResource(DsR.string.label_nickname)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (selectedType == AccountType.M3U_FILE) {
                    ChillioOutlinedButton(
                        text = stringResource(DsR.string.vod_m3u_pick_file),
                        onClick = { m3uFileLauncher.launch(arrayOf("*/*")) },
                        iconRes = DsR.drawable.ic_folder_bold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = inlineM3u,
                        onValueChange = { inlineM3u = it },
                        label = { Text(stringResource(DsR.string.vod_m3u_paste_hint)) },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text(stringResource(DsR.string.label_server_url)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (selectedType in listOf(AccountType.XTREAM, AccountType.WEBDAV, AccountType.FTP)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(stringResource(DsR.string.label_username)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(DsR.string.label_password)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                OutlinedTextField(
                    value = epgUrl,
                    onValueChange = { epgUrl = it },
                    label = { Text(stringResource(DsR.string.label_epg_url)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = userAgent,
                    onValueChange = { userAgent = it },
                    label = { Text(stringResource(DsR.string.label_user_agent)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = if (isError) extended.liveRed else extended.successGreen,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(
                        enabled = !saving,
                        onClick = {
                            saving = true
                            isError = false
                            statusMessage = null
                            scope.launch {
                                val res = accountRepository.addOrUpdateAccount(
                                    existingId = null,
                                    nickname = nickname,
                                    type = selectedType,
                                    serverUrl = if (selectedType == AccountType.M3U_FILE) "local://inline.m3u" else serverUrl,
                                    epgUrl = epgUrl.ifBlank { null },
                                    userAgent = userAgent.ifBlank { null },
                                    credentials = AccountCredentials(username = username.trim(), password = password),
                                    inlineM3uContent = inlineM3u.ifBlank { null },
                                )
                                when (res) {
                                    is AppResult.Success -> {
                                        profileRepository.updatePreferences { it.copy(onboardingCompleted = true) }
                                        res.data.epgUrl?.let { epg ->
                                            runCatching { epgRepository.refreshFromXmltv(res.data.id, epg) }
                                        }
                                        saving = false
                                        onDone()
                                    }
                                    is AppResult.Error -> {
                                        saving = false
                                        isError = true
                                        statusMessage = res.message
                                    }
                                    AppResult.Loading -> Unit
                                }
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                    ) {
                        Text(if (saving) stringResource(DsR.string.state_syncing) else stringResource(DsR.string.action_save), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, extended.glassBorder),
                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                    ) {
                        Text(stringResource(DsR.string.action_cancel), color = Color.White)
                    }
                }
            }
        }
    }

    if (showQr) {
        val qrBmp = remember(qrPayload) { generateQrBitmap(qrPayload, 380) }
        AlertDialog(
            onDismissRequest = { showQr = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.qr_link_title), color = Color.White) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.size(200.dp).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(8.dp)) {
                        Image(bitmap = qrBmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
                    }
                    Text(stringResource(DsR.string.qr_link_hint), style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
                }
            },
            confirmButton = {
                TextButton(onClick = { showQr = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }

    showLocalServiceNotice?.let { svc ->
        AlertDialog(
            onDismissRequest = { showLocalServiceNotice = null },
            containerColor = extended.cardElevated,
            title = { Text(svc, color = Color.White) },
            text = { Text(stringResource(DsR.string.auth_dialog_note), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showLocalServiceNotice = null }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }
}

@Composable
private fun AccountTypeTile(
    iconRes: Int,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    ChillioFocusCard(
        onClick = onClick,
        containerColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else extended.glassSurface,
        contentPadding = 10.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            ChillioAccountIcon(iconRes = iconRes, label = title, modifier = Modifier.size(36.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_check_circle_fill),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
