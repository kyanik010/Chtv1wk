package dev.novastream.feature.profiles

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChillioFocusCard
import dev.novastream.core.designsystem.ChillioGlassPill
import dev.novastream.core.designsystem.ChillioOutlinedButton
import dev.novastream.core.designsystem.ChillioPrimaryButton
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.model.AppPreferences
import dev.novastream.core.model.Profile
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

private val ChillioAvatarPresets = listOf(
    "orbit" to Color(0xFF0A84FF),
    "aurora" to Color(0xFFAC92B4),
    "watchio" to Color(0xFFFACD6E),
    "forest" to Color(0xFF84A98C),
    "coral" to Color(0xFFFF7A5B),
    "berry" to Color(0xFFFF3E6A),
    "teal" to Color(0xFF5BFFCC),
    "gold" to Color(0xFF918253),
)

/**
 * Restored Chillio "Who's Watching?" screen + GridAvatarsScreen picker +
 * Auto Select toggle + 4-digit Passcode dialog (SCREEN_MAP #5, #6, #22).
 */
@Composable
fun ProfilesScreen(
    profileRepository: ProfileRepository,
    onProfileSelected: (Profile) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val profiles by profileRepository.profiles.collectAsState(initial = emptyList())
    val prefs by profileRepository.preferences.collectAsState(initial = AppPreferences())

    var showCreate by remember { mutableStateOf(false) }
    var showAvatarGrid by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<Profile?>(null) }
    var editName by remember { mutableStateOf("") }
    var editAvatar by remember { mutableStateOf("orbit") }
    var editPinProfile by remember { mutableStateOf<Profile?>(null) }
    var editPinValue by remember { mutableStateOf("") }
    var deletingProfile by remember { mutableStateOf<Profile?>(null) }
    var profileNotice by remember { mutableStateOf<String?>(null) }
    val firstFocus = remember { FocusRequester() }
    val cannotDeleteLastMsg = stringResource(DsR.string.profile_cannot_delete_last)
    var newName by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var newAvatar by remember { mutableStateOf("orbit") }

    var pendingPinProfile by remember { mutableStateOf<Profile?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var attemptsLeft by remember { mutableIntStateOf(5) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = 36.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ChillioBrandLogo(height = 38.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(DsR.string.profiles_title),
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(28.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(profiles, key = { it.id }) { profile ->
                val accent = ChillioAvatarPresets.firstOrNull { it.first == profile.avatarKey }?.second ?: MaterialTheme.colorScheme.primary
                val isAuto = prefs.autoSelectProfileId == profile.id
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChillioFocusCard(
                        onClick = {
                            if (profile.passcodeHash != null) {
                                pendingPinProfile = profile
                                pinInput = ""
                                pinError = false
                                attemptsLeft = 5
                            } else {
                                scope.launch {
                                    profileRepository.setActiveProfile(profile.id)
                                    onProfileSelected(profile)
                                }
                            }
                        },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = accent.copy(alpha = 0.24f),
                        contentPadding = 12.dp,
                    ) {
                        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(DsR.drawable.sample_avatar),
                                contentDescription = profile.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                            )
                            if (profile.passcodeHash != null) {
                                Surface(
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    color = Color.Black.copy(alpha = 0.8f),
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_lock_fill),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.padding(5.dp).size(14.dp),
                                    )
                                }
                            }
                            if (isAuto) {
                                Surface(
                                    modifier = Modifier.align(Alignment.TopEnd),
                                    color = extended.ratingGold,
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_push_pin_fill),
                                        contentDescription = stringResource(DsR.string.profile_auto_select),
                                        tint = Color.Black,
                                        modifier = Modifier.padding(5.dp).size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(profile.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                    ChillioGlassPill(
                        label = stringResource(if (isAuto) DsR.string.profile_remove_auto_select else DsR.string.profile_auto_select),
                        selected = isAuto,
                        onClick = {
                            scope.launch {
                                profileRepository.updatePreferences {
                                    it.copy(autoSelectProfileId = if (isAuto) null else profile.id)
                                }
                            }
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChillioGlassPill(
                            label = stringResource(DsR.string.profile_edit),
                            iconRes = DsR.drawable.ic_pencil_simple_bold,
                            onClick = {
                                editingProfile = profile
                                editName = profile.name
                                editAvatar = profile.avatarKey
                            },
                        )
                        ChillioGlassPill(
                            label = stringResource(DsR.string.profile_change_pin),
                            iconRes = DsR.drawable.ic_lock_fill,
                            onClick = {
                                editPinProfile = profile
                                editPinValue = ""
                            },
                        )
                        ChillioGlassPill(
                            label = stringResource(DsR.string.action_delete),
                            iconRes = DsR.drawable.ic_trash_bold,
                            onClick = {
                                if (profiles.size <= 1) {
                                    profileNotice = cannotDeleteLastMsg
                                } else {
                                    deletingProfile = profile
                                }
                            },
                        )
                    }
                }
            }

            item("add_profile") {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChillioFocusCard(
                        onClick = { showCreate = true },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = extended.glassSurface,
                        contentPadding = 12.dp,
                    ) {
                        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(DsR.drawable.ic_user_circle_plus_bold),
                                contentDescription = stringResource(DsR.string.profiles_add),
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(56.dp),
                            )
                        }
                    }
                    Text(stringResource(DsR.string.profiles_add), style = MaterialTheme.typography.titleMedium, color = extended.mutedText)
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.profiles_add), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(DsR.string.profile_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { newPin = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(DsR.string.passcode_set)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = { showAvatarGrid = true },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, extended.glassBorder),
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 44.dp),
                    ) {
                        Icon(painterResource(DsR.drawable.ic_grid_four_bold), contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(Modifier.size(8.dp))
                        Text("${stringResource(DsR.string.profile_choose_avatar)}: $newAvatar", color = Color.White)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val created = profileRepository.createProfile(newName, newAvatar, newPin.ifBlank { null })
                            profileRepository.setActiveProfile(created.id)
                            newName = ""
                            newPin = ""
                            showCreate = false
                            onProfileSelected(created)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) { Text(stringResource(DsR.string.action_create), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text(stringResource(DsR.string.action_cancel), color = Color.White) }
            },
        )
    }

    // Restored GridAvatarsScreen modal picker
    if (showAvatarGrid) {
        AlertDialog(
            onDismissRequest = { showAvatarGrid = false },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.profile_choose_avatar), color = Color.White) },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(210.dp),
                ) {
                    items(ChillioAvatarPresets) { (key, tint) ->
                        ChillioFocusCard(
                            onClick = {
                                newAvatar = key
                                showAvatarGrid = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = tint.copy(alpha = if (newAvatar == key) 0.55f else 0.25f),
                            contentPadding = 8.dp,
                        ) {
                            Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(DsR.drawable.sample_avatar),
                                    contentDescription = key,
                                    modifier = Modifier.size(52.dp).clip(CircleShape),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarGrid = false }) { Text(stringResource(DsR.string.action_close), color = Color.White) }
            },
        )
    }

    // Restored Passcode Dialog with remaining attempt counter
    pendingPinProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPinProfile = null },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.passcode_enter), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it.filter(Char::isDigit).take(6); pinError = false },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = pinError,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pinError) {
                        Text(
                            text = "${stringResource(DsR.string.passcode_wrong)} ($attemptsLeft)",
                            color = extended.liveRed,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = attemptsLeft > 0,
                    onClick = {
                        if (profileRepository.verifyPin(target, pinInput)) {
                            pendingPinProfile = null
                            scope.launch {
                                profileRepository.setActiveProfile(target.id)
                                onProfileSelected(target)
                            }
                        } else {
                            pinError = true
                            attemptsLeft = (attemptsLeft - 1).coerceAtLeast(0)
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                ) { Text(stringResource(DsR.string.action_save), fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPinProfile = null }) { Text(stringResource(DsR.string.action_cancel), color = Color.White) }
            },
        )
    }

    profileNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { profileNotice = null },
            containerColor = extended.cardElevated,
            text = { Text(msg, color = Color.White) },
            confirmButton = {
                TextButton(onClick = { profileNotice = null }) {
                    Text(stringResource(DsR.string.action_close), color = Color.White)
                }
            },
        )
    }

    editingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { editingProfile = null },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.profile_edit), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(stringResource(DsR.string.profile_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ChillioAvatarPresets) { (key, color) ->
                            ChillioGlassPill(
                                label = key,
                                selected = editAvatar == key,
                                accentColor = color,
                                onClick = { editAvatar = key },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ChillioPrimaryButton(
                    text = stringResource(DsR.string.action_save),
                    onClick = {
                        scope.launch {
                            profileRepository.updateProfile(target.id, editName, editAvatar)
                            editingProfile = null
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { editingProfile = null }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }

    editPinProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { editPinProfile = null },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.profile_change_pin), color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(DsR.string.profile_pin_clear_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                    )
                    OutlinedTextField(
                        value = editPinValue,
                        onValueChange = { editPinValue = it.filter(Char::isDigit).take(6) },
                        label = { Text(stringResource(DsR.string.passcode_set)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                ChillioPrimaryButton(
                    text = stringResource(DsR.string.action_save),
                    onClick = {
                        scope.launch {
                            profileRepository.changeProfilePin(target.id, editPinValue.ifBlank { null })
                            editPinProfile = null
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { editPinProfile = null }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }

    deletingProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProfile = null },
            containerColor = extended.cardElevated,
            title = { Text(stringResource(DsR.string.action_delete), color = Color.White) },
            text = { Text(stringResource(DsR.string.profile_delete_confirm, target.name), color = Color.White) },
            confirmButton = {
                ChillioPrimaryButton(
                    text = stringResource(DsR.string.action_delete),
                    onClick = {
                        scope.launch {
                            val deleted = profileRepository.deleteProfile(target.id)
                            if (!deleted) profileNotice = cannotDeleteLastMsg
                            deletingProfile = null
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { deletingProfile = null }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }
}
