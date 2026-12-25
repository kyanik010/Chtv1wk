package dev.novastream.feature.profiles

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.ChillioBrandLogo
import dev.novastream.core.designsystem.ChilphoneAccentButton
import dev.novastream.core.designsystem.ChilphoneColors
import dev.novastream.core.designsystem.ChilphoneFilterChip
import dev.novastream.core.designsystem.ChilphoneRadii
import dev.novastream.core.designsystem.ChilphoneSoftButton
import dev.novastream.core.designsystem.LocalChillioExtendedColors
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.phoneHorizontalPadding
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
    "teal" to Color(0xFF00D6CA),
    "gold" to Color(0xFF918253),
)

/**
 * Chilphone portrait-first Profiles ("Who's Watching?") screen:
 * - Scrollable 2-column vertical grid of profile cards (never clips off-screen)
 * - Compact Edit / PIN / Delete icon actions + Auto Select toggle
 * - Preserves Avatar Picker grid, 4-digit PIN lock + attempt counter, Edit, and Delete dialogs
 */
@Composable
fun ProfilesScreen(
    profileRepository: ProfileRepository,
    onProfileSelected: (Profile) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val extended = LocalChillioExtendedColors.current
    val hPad = phoneHorizontalPadding()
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
            .background(extended.baseBackground)
            .safeDrawingPadding()
            .padding(horizontal = hPad, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        ChillioBrandLogo(height = 32.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(DsR.string.profiles_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(profiles, key = { it.id }) { profile ->
                val accent = ChillioAvatarPresets.firstOrNull { it.first == profile.avatarKey }?.second
                    ?: MaterialTheme.colorScheme.primary
                val isAuto = prefs.autoSelectProfileId == profile.id

                Surface(
                    shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
                    color = extended.cardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .clickable {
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
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(3.dp, accent, CircleShape)
                                    .padding(4.dp),
                            ) {
                                Image(
                                    painter = painterResource(DsR.drawable.sample_avatar),
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }
                            if (profile.passcodeHash != null) {
                                Surface(
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    color = extended.baseBackground,
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_lock_fill),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(14.dp),
                                    )
                                }
                            }
                            if (isAuto) {
                                Surface(
                                    modifier = Modifier.align(Alignment.TopEnd),
                                    color = ChilphoneColors.StarGold,
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        painter = painterResource(DsR.drawable.ic_push_pin_fill),
                                        contentDescription = stringResource(DsR.string.profile_auto_select),
                                        tint = Color.Black,
                                        modifier = Modifier
                                            .padding(4.dp)
                                            .size(13.dp),
                                    )
                                }
                            }
                        }

                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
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
                        )

                        ChilphoneFilterChip(
                            label = stringResource(
                                if (isAuto) DsR.string.profile_remove_auto_select else DsR.string.profile_auto_select,
                            ),
                            selected = isAuto,
                            onClick = {
                                scope.launch {
                                    profileRepository.updatePreferences {
                                        it.copy(autoSelectProfileId = if (isAuto) null else profile.id)
                                    }
                                }
                            },
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    editingProfile = profile
                                    editName = profile.name
                                    editAvatar = profile.avatarKey
                                },
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    painter = painterResource(DsR.drawable.ic_pencil_simple_bold),
                                    contentDescription = stringResource(DsR.string.profile_edit),
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    editPinProfile = profile
                                    editPinValue = ""
                                },
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    painter = painterResource(DsR.drawable.ic_lock_fill),
                                    contentDescription = stringResource(DsR.string.profile_change_pin),
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (profiles.size <= 1) {
                                        profileNotice = cannotDeleteLastMsg
                                    } else {
                                        deletingProfile = profile
                                    }
                                },
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    painter = painterResource(DsR.drawable.ic_trash_bold),
                                    contentDescription = stringResource(DsR.string.action_delete),
                                    tint = ChilphoneColors.LiveRed,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }

            item("add_profile") {
                Surface(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 200.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(DsR.drawable.ic_plus_bold),
                                contentDescription = stringResource(DsR.string.profiles_add),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(DsR.string.profiles_add),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.profiles_add), color = Color.White, fontWeight = FontWeight.Bold) },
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
                    ChilphoneSoftButton(
                        text = "${stringResource(DsR.string.profile_choose_avatar)}: $newAvatar",
                        iconRes = DsR.drawable.ic_grid_four_bold,
                        onClick = { showAvatarGrid = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.action_create),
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
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }

    if (showAvatarGrid) {
        AlertDialog(
            onDismissRequest = { showAvatarGrid = false },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.profile_choose_avatar), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(170.dp),
                ) {
                    items(ChillioAvatarPresets) { (key, tint) ->
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(ChilphoneRadii.Card.dp))
                                .background(tint.copy(alpha = if (newAvatar == key) 0.55f else 0.24f))
                                .border(
                                    width = if (newAvatar == key) 2.dp else 0.dp,
                                    color = if (newAvatar == key) tint else Color.Transparent,
                                    shape = RoundedCornerShape(ChilphoneRadii.Card.dp),
                                )
                                .clickable {
                                    newAvatar = key
                                    showAvatarGrid = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(DsR.drawable.sample_avatar),
                                contentDescription = key,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarGrid = false }) {
                    Text(stringResource(DsR.string.action_close), color = Color.White)
                }
            },
        )
    }

    pendingPinProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingPinProfile = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.passcode_enter), color = Color.White, fontWeight = FontWeight.Bold) },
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
                            color = ChilphoneColors.LiveRed,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            confirmButton = {
                ChilphoneAccentButton(
                    text = stringResource(DsR.string.action_save),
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
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingPinProfile = null }) {
                    Text(stringResource(DsR.string.action_cancel), color = Color.White)
                }
            },
        )
    }

    profileNotice?.let { msg ->
        AlertDialog(
            onDismissRequest = { profileNotice = null },
            containerColor = extended.cardElevated,
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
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
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.profile_edit), color = Color.White, fontWeight = FontWeight.Bold) },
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
                        items(ChillioAvatarPresets) { (key, _) ->
                            ChilphoneFilterChip(
                                label = key,
                                selected = editAvatar == key,
                                onClick = { editAvatar = key },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                ChilphoneAccentButton(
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
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.profile_change_pin), color = Color.White, fontWeight = FontWeight.Bold) },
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
                ChilphoneAccentButton(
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
            shape = RoundedCornerShape(ChilphoneRadii.Panel.dp),
            title = { Text(stringResource(DsR.string.action_delete), color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(DsR.string.profile_delete_confirm, target.name), color = Color.White) },
            confirmButton = {
                ChilphoneAccentButton(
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
