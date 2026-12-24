package dev.novastream.feature.profiles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dev.novastream.core.designsystem.FocusableCard
import dev.novastream.core.designsystem.R as DsR
import dev.novastream.core.designsystem.adaptiveLandscapePadding
import dev.novastream.core.model.Profile
import dev.novastream.data.profiles.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun ProfilesScreen(profileRepository: ProfileRepository, onProfileSelected: (Profile) -> Unit) {
    val scope = rememberCoroutineScope()
    val profiles by profileRepository.profiles.collectAsState(initial = emptyList())
    var showCreate by remember { mutableStateOf(false) }
    var pinTarget by remember { mutableStateOf<Profile?>(null) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().adaptiveLandscapePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(DsR.string.profiles_title), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            items(profiles, key = { it.id }) { profile ->
                FocusableCard(
                    onClick = {
                        if (profile.passcodeHash != null) {
                            pinTarget = profile; pinInput = ""; pinError = false
                        } else {
                            scope.launch { profileRepository.setActiveProfile(profile.id); onProfileSelected(profile) }
                        }
                    },
                    modifier = Modifier.width(150.dp).height(150.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(if (profile.passcodeHash != null) Icons.Rounded.Lock else Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text(profile.name, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            item {
                FocusableCard(onClick = { newName = ""; newPin = ""; showCreate = true }, modifier = Modifier.width(150.dp).height(150.dp)) {
                    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(10.dp))
                        Text(stringResource(DsR.string.profiles_add), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(stringResource(DsR.string.profiles_add)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text(stringResource(DsR.string.profile_name_label)) }, singleLine = true)
                    OutlinedTextField(newPin, { newPin = it.filter { c -> c.isDigit() }.take(6) }, label = { Text(stringResource(DsR.string.passcode_set)) }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(enabled = newName.isNotBlank(), onClick = {
                    scope.launch {
                        val created = profileRepository.createProfile(newName, "orbit", newPin.takeIf { it.length >= 4 })
                        profileRepository.setActiveProfile(created.id)
                        showCreate = false
                        onProfileSelected(created)
                    }
                }, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(stringResource(DsR.string.action_create)) }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(stringResource(DsR.string.action_cancel)) } },
        )
    }

    val target = pinTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            title = { Text(stringResource(DsR.string.passcode_enter)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pinInput, { pinInput = it.filter { c -> c.isDigit() }.take(6); pinError = false }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    if (pinError) Text(stringResource(DsR.string.passcode_wrong), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (profileRepository.verifyPin(target, pinInput)) {
                        scope.launch { profileRepository.setActiveProfile(target.id); pinTarget = null; onProfileSelected(target) }
                    } else pinError = true
                }, modifier = Modifier.sizeIn(minHeight = 48.dp)) { Text(stringResource(DsR.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { pinTarget = null }) { Text(stringResource(DsR.string.action_cancel)) } },
        )
    }
}
