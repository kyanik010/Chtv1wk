package dev.novastream.feature.onboarding

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dev.novastream.core.common.AppResult
import dev.novastream.core.designsystem.NovaStreamLogo
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.StreamingProviderChip
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.AccountCredentials
import dev.novastream.core.model.AccountType
import dev.novastream.data.accounts.AccountRepository
import dev.novastream.data.epg.EpgRepository
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

private fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap? = runCatching {
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
    Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until sizePx) for (y in 0 until sizePx) {
            setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
        }
    }
}.getOrNull()

@Composable
fun OnboardingScreen(onGetStarted: () -> Unit, onAddAccount: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NovaStreamLogo()
            Text(stringResource(DsR.string.onboarding_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(stringResource(DsR.string.onboarding_subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(DsR.string.onboarding_disclaimer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onAddAccount, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Text(stringResource(DsR.string.action_add_account))
                }
                OutlinedButton(onClick = onGetStarted, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                    Text(stringResource(DsR.string.action_get_started))
                }
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.weight(0.9f),
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Xtream Codes · M3U / M3U8 · XMLTV · WebDAV · FTP", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Android TV (D-Pad) + Mobile & Tablet Landscape (Touch)", style = MaterialTheme.typography.bodyMedium)
                Text("English (LTR) + العربية (RTL) · AES-256-GCM Keystore", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun AddAccountScreen(
    accountRepository: AccountRepository,
    epgRepository: EpgRepository,
    profileRepository: ProfileRepository,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(AccountType.XTREAM) }
    var nickname by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("") }
    var epgUrl by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }
    var inlineM3u by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showQr by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(DsR.string.action_add_account), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StreamingProviderChip(stringResource(DsR.string.account_type_xtream), selected = type == AccountType.XTREAM) { type = AccountType.XTREAM }
            StreamingProviderChip(stringResource(DsR.string.account_type_m3u_url), selected = type == AccountType.M3U_URL) { type = AccountType.M3U_URL }
            StreamingProviderChip(stringResource(DsR.string.account_type_m3u_file), selected = type == AccountType.M3U_FILE) { type = AccountType.M3U_FILE }
            StreamingProviderChip(stringResource(DsR.string.account_type_webdav), selected = type == AccountType.WEBDAV) { type = AccountType.WEBDAV }
            StreamingProviderChip(stringResource(DsR.string.account_type_ftp), selected = type == AccountType.FTP) { type = AccountType.FTP }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(nickname, { nickname = it }, label = { Text(stringResource(DsR.string.label_nickname)) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(serverUrl, { serverUrl = it }, label = { Text(stringResource(DsR.string.label_server_url)) }, singleLine = true, modifier = Modifier.weight(1.5f))
        }
        if (type == AccountType.XTREAM || type == AccountType.WEBDAV || type == AccountType.FTP) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(username, { username = it }, label = { Text(stringResource(DsR.string.label_username)) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(password, { password = it }, label = { Text(stringResource(DsR.string.label_password)) }, singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.weight(1f))
            }
        }
        if (type == AccountType.M3U_FILE) {
            OutlinedTextField(inlineM3u, { inlineM3u = it }, label = { Text("#EXTM3U...") }, modifier = Modifier.fillMaxWidth().height(110.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(epgUrl, { epgUrl = it }, label = { Text(stringResource(DsR.string.label_epg_url)) }, singleLine = true, modifier = Modifier.weight(1.4f))
            OutlinedTextField(userAgent, { userAgent = it }, label = { Text(stringResource(DsR.string.label_user_agent)) }, singleLine = true, modifier = Modifier.weight(1f))
        }
        if (message != null) {
            Text(message.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                enabled = !busy && (serverUrl.isNotBlank() || (type == AccountType.M3U_FILE && inlineM3u.isNotBlank())),
                onClick = {
                    scope.launch {
                        busy = true; message = null
                        val res = accountRepository.addOrUpdateAccount(
                            existingId = null,
                            nickname = nickname,
                            type = type,
                            serverUrl = serverUrl.ifBlank { "local://m3u" },
                            epgUrl = epgUrl,
                            userAgent = userAgent,
                            credentials = AccountCredentials(username, password),
                            inlineM3uContent = inlineM3u.takeIf { type == AccountType.M3U_FILE },
                        )
                        when (res) {
                            is AppResult.Success -> {
                                profileRepository.updatePreferences { it.copy(onboardingCompleted = true) }
                                if (!res.data.epgUrl.isNullOrBlank()) {
                                    epgRepository.refreshFromXmltv(res.data.id, res.data.epgUrl!!)
                                }
                                onDone()
                            }
                            is AppResult.Error -> message = res.message
                            AppResult.Loading -> Unit
                        }
                        busy = false
                    }
                },
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            ) { Text(if (busy) stringResource(DsR.string.state_syncing) else stringResource(DsR.string.action_save)) }
            OutlinedButton(onClick = { showQr = true }, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                Text(stringResource(DsR.string.action_link_qr))
            }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onCancel, modifier = Modifier.sizeIn(minHeight = 48.dp)) {
                Text(stringResource(DsR.string.action_cancel))
            }
        }
    }

    if (showQr) {
        // Password is NEVER encoded inside the QR template
        val qrContent = "novastream://template?type=${type.name}&name=${nickname.trim()}&url=${serverUrl.trim()}"
        val bitmap = remember(qrContent) { generateQrBitmap(qrContent) }
        AlertDialog(
            onDismissRequest = { showQr = false },
            title = { Text(stringResource(DsR.string.qr_link_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (bitmap != null) Image(bitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(200.dp))
                    Text(stringResource(DsR.string.qr_link_hint), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showQr = false }) { Text(stringResource(DsR.string.action_close)) } },
        )
    }
}
