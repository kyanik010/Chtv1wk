package dev.novastream.feature.onboarding

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dev.novastream.core.common.AppResult
import dev.novastream.core.designsystem.ChillioAccountIcon
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSoftButton
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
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
 * Chilphone portrait-first Onboarding screen:
 * - Single-column vertical scroll layout tailored for smartphones
 * - Preserves Chillio logo, 3 legal/setup info cards, primary CTAs, and QR pairing card
 */
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onAddAccount: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
    val qrBitmap = remember { generateQrBitmap("https://chillio.app") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = hPad, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        ChillioBrandLogo(height = 42.dp)
        Text(
            text = stringResource(DsR.string.onboarding_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(DsR.string.onboarding_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = extended.mutedText,
            textAlign = TextAlign.Center,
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

        ChilphoneAccentButton(
            text = stringResource(DsR.string.action_add_account),
            iconRes = DsR.drawable.ic_plus_bold,
            onClick = onAddAccount,
            modifier = Modifier.fillMaxWidth(),
        )
        ChilphoneSoftButton(
            text = stringResource(DsR.string.action_get_started),
            onClick = onGetStarted,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(8.dp))

        // Compact mobile QR card
        Surface(
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            color = extended.cardElevated,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                        .background(Color.White)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = stringResource(DsR.string.qr_link_title),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(DsR.drawable.ic_qr_code_bold),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(DsR.string.onboarding_learn_more_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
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
}

@Composable
private fun OnboardingInfoTile(iconRes: Int, title: String, subtitle: String) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = extended.cardElevated,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(ChilphoneRadii.Control.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText,
                )
            }
        }
    }
}

/**
 * Chilphone portrait-first Add Account screen:
 * - Compact mobile header with back arrow + QR quick link action
 * - Horizontally scrollable protocol picker tiles (preserving all account types & icons)
 * - Stacked full-width form inputs wired to AccountRepository / EpgRepository / ProfileRepository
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
    val hPad = phoneHorizontalPadding()
    val context = LocalContext.current

    var selectedType by remember { mutableStateOf(AccountType.XTREAM) }
    var nickname by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var inlineM3u by remember { mutableStateOf("") }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extended.baseBackground)
            .safeDrawingPadding(),
    ) {
        // Mobile top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = hPad, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = onCancel,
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
                    text = stringResource(DsR.string.action_add_account),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = { showQr = true },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f)),
            ) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_qr_code_bold),
                    contentDescription = stringResource(DsR.string.action_link_qr),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Protocol picker strip
            Text(
                text = "${stringResource(DsR.string.account_group_iptv)} • ${stringResource(DsR.string.account_group_cloud)}",
                style = MaterialTheme.typography.labelLarge,
                color = extended.mutedText,
                modifier = Modifier.padding(horizontal = hPad),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = hPad),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item("xtream") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_xtream,
                        title = stringResource(DsR.string.account_type_xtream),
                        selected = selectedType == AccountType.XTREAM,
                        onClick = { selectedType = AccountType.XTREAM },
                    )
                }
                item("m3u_url") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_m3u,
                        title = stringResource(DsR.string.account_type_m3u_url),
                        selected = selectedType == AccountType.M3U_URL,
                        onClick = { selectedType = AccountType.M3U_URL },
                    )
                }
                item("m3u_file") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_m3u,
                        title = stringResource(DsR.string.account_type_m3u_file),
                        selected = selectedType == AccountType.M3U_FILE,
                        onClick = { selectedType = AccountType.M3U_FILE },
                    )
                }
                item("webdav") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_dav,
                        title = stringResource(DsR.string.account_type_webdav),
                        selected = selectedType == AccountType.WEBDAV,
                        onClick = { selectedType = AccountType.WEBDAV },
                    )
                }
                item("ftp") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_ftp,
                        title = stringResource(DsR.string.account_type_ftp),
                        selected = selectedType == AccountType.FTP,
                        onClick = { selectedType = AccountType.FTP },
                    )
                }
                item("putio") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_putio,
                        title = stringResource(DsR.string.account_type_putio),
                        selected = false,
                        onClick = { showLocalServiceNotice = "Put.io" },
                    )
                }
                item("clp") {
                    AccountTypeChipCard(
                        iconRes = DsR.drawable.account_clp,
                        title = stringResource(DsR.string.account_type_clp),
                        selected = false,
                        onClick = { showLocalServiceNotice = "ChillLink (CLP)" },
                    )
                }
            }

            // Stacked portrait form card
            Surface(
                shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
                color = extended.cardElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it },
                        label = { Text(stringResource(DsR.string.label_nickname)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (selectedType == AccountType.M3U_FILE) {
                        ChilphoneSoftButton(
                            text = stringResource(DsR.string.vod_m3u_pick_file),
                            iconRes = DsR.drawable.ic_folder_bold,
                            onClick = { m3uFileLauncher.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = inlineM3u,
                            onValueChange = { inlineM3u = it },
                            label = { Text(stringResource(DsR.string.vod_m3u_paste_hint)) },
                            minLines = 4,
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
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(stringResource(DsR.string.label_username)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(DsR.string.label_password)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                        Surface(
                            shape = RoundedCornerShape(ChilphoneRadii.Control.dp),
                            color = (if (isError) ChilphoneColors.LiveRed else ChilphoneColors.Success).copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                color = if (isError) ChilphoneColors.LiveRed else ChilphoneColors.Success,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    ChilphoneAccentButton(
                        text = stringResource(if (saving) DsR.string.state_syncing else DsR.string.action_save),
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
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ChilphoneSoftButton(
                        text = stringResource(DsR.string.action_cancel),
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showQr) {
        val qrBmp = remember(qrPayload) { generateQrBitmap(qrPayload, 380) }
        AlertDialog(
            onDismissRequest = { showQr = false },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.qr_link_title), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                            .background(Color.White)
                            .padding(8.dp),
                    ) {
                        Image(
                            bitmap = qrBmp.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Text(
                        stringResource(DsR.string.qr_link_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQr = false }) {
                    Text(stringResource(DsR.string.action_close), color = Color.White)
                }
            },
        )
    }

    showLocalServiceNotice?.let { svc ->
        AlertDialog(
            onDismissRequest = { showLocalServiceNotice = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(svc, color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(DsR.string.auth_dialog_note), color = extended.mutedText) },
            confirmButton = {
                TextButton(onClick = { showLocalServiceNotice = null }) {
                    Text(stringResource(DsR.string.action_close), color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun AccountTypeChipCard(
    iconRes: Int,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val extended = LocalChillioExtendedColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else extended.cardElevated,
        modifier = Modifier
            .width(126.dp)
            .sizeIn(minHeight = 92.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ChillioAccountIcon(
                    iconRes = iconRes,
                    label = title,
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.Center),
                )
                if (selected) {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_check_circle_fill),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.TopEnd),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}
